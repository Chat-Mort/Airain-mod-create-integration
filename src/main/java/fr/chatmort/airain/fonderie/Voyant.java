package fr.chatmort.airain.fonderie;

import com.mojang.serialization.MapCodec;
import com.simibubi.create.api.behaviour.display.DisplayTarget;
import com.simibubi.create.api.equipment.goggles.IHaveGoggleInformation;
import com.simibubi.create.content.redstone.displayLink.DisplayLinkContext;
import com.simibubi.create.content.redstone.displayLink.target.DisplayTargetStats;
import fr.chatmort.airain.AirainMod;
import fr.chatmort.airain.affichage.EmailBlock;
import fr.chatmort.airain.affichage.EmailBlockEntity;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;

import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 1.76 : voyant d'alerte. Il lit une valeur (liaison d'affichage de Create, ligne d'un tableau émaillé, signal de redstone
 * ou curseur du pupitre), la compare à deux seuils (attention, alarme) dans le sens choisi, et prend l'un de trois états,
 * chacun avec sa couleur (16) et son effet (éteint, fixe, lent, rapide, pulsé). Sans valeur pendant le délai réglé : alarme.
 * Comparateur : 0, 7 ou 15 selon l'état ; son d'alarme facultatif ; lunettes de Create : valeur et état.
 */
public final class Voyant {
	private Voyant() {}

	private static final net.minecraft.world.level.block.state.properties.DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
	public static final net.minecraft.world.level.block.state.properties.EnumProperty<AttachFace> POSE = BlockStateProperties.ATTACH_FACE;
	public static final IntegerProperty LUMIERE = IntegerProperty.create("light", 0, 15);
	/** Sources. */
	public static final int LIAISON = 0, TABLEAU = 1, REDSTONE = 2, CURSEUR = 3;
	/** Effets. */
	public static final int ETEINT = 0, FIXE = 1, LENT = 2, RAPIDE = 3, PULSE = 4;
	/** Couleurs des globes allumés, dans l'ordre des colorants (blanc … noir). */
	public static final int[] COULEURS = {0xF9FFFE, 0xF9801D, 0xC74EBD, 0x3AB3DA, 0xFED83D, 0x80C71F, 0xF38BAA, 0x6A7478,
		0xB8B8B2, 0x169C9C, 0x8932B8, 0x3C44AA, 0x835432, 0x5E7C16, 0xD0362C, 0x3A2F4A};

	public static final DeferredBlock<Bloc> BLOC = AirainMod.BLOCKS.register("indicator_light", () -> new Bloc(BlockBehaviour.Properties.of()
		.mapColor(MapColor.METAL).strength(1.5f, 6f).sound(SoundType.COPPER).noOcclusion().lightLevel(s -> s.getValue(LUMIERE))));
	@SuppressWarnings("DataFlowIssue")
	public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<BE>> BE_TYPE = AirainMod.BLOCK_ENTITIES.register("indicator_light",
		() -> BlockEntityType.Builder.of(BE::new, BLOC.get()).build(null));
	public static net.neoforged.neoforge.registries.DeferredItem<Objet> OBJET;

	public static void charger() { OBJET = AirainMod.ITEMS.register("indicator_light", () -> new Objet(BLOC.get(), new Item.Properties())); }

	// ------------------------------------------------------------------ lecture d'un nombre dans un texte (« 1,024 RPM », « 45 % »)
	private static final Pattern NOMBRE = Pattern.compile("(-?\\d[\\d,.\\u00A0\\u202F ]*)\\s*([^\\d\\s]{0,6})");
	/** {valeur, unité} ou null si le texte ne contient aucun nombre. */
	public static Object[] lire(String t) {
		if (t == null) return null;
		Matcher m = NOMBRE.matcher(t);
		if (!m.find()) return null;
		String n = m.group(1).replaceAll("[\\u00A0\\u202F ]", "").strip();
		while (n.endsWith(",") || n.endsWith(".")) n = n.substring(0, n.length() - 1);
		if (n.contains(",") && n.contains(".")) n = n.replace(",", "");               // 1,024.5
		else if (n.contains(",")) {                                                    // 1,024 (milliers) ou 12,5 (décimale)
			String fin = n.substring(n.lastIndexOf(',') + 1);
			n = fin.length() == 3 ? n.replace(",", "") : n.replace(',', '.');
		}
		try { return new Object[] {Double.parseDouble(n), m.group(2).strip()}; } catch (NumberFormatException e) { return null; }
	}
	public static String format(double v) { return v == Math.rint(v) && Math.abs(v) < 1e9 ? String.valueOf((long) v) : String.format(java.util.Locale.ROOT, "%.1f", v); }

	// ------------------------------------------------------------------ objet : se lie à un tableau émaillé (clic droit dessus)
	public static class Objet extends BlockItem {
		public Objet(Block b, Properties p) { super(b, p); }
		@Override
		public InteractionResult useOn(UseOnContext c) {
			Level l = c.getLevel(); BlockPos p = c.getClickedPos();
			if (!(l.getBlockState(p).getBlock() instanceof EmailBlock)) return super.useOn(c);
			if (l.isClientSide) return InteractionResult.SUCCESS;
			BlockPos ctl = l.getBlockEntity(p) instanceof EmailBlockEntity e ? e.controleur() : p;
			CompoundTag t = new CompoundTag();
			t.putLong("pos", ctl.asLong()); t.putString("dim", l.dimension().location().toString()); t.putInt("ligne", 0);
			ItemStack st = c.getItemInHand();
			CompoundTag r = st.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
			r.put("airain_tableau", t); r.putInt("airain_source", TABLEAU);
			st.set(DataComponents.CUSTOM_DATA, CustomData.of(r));
			if (c.getPlayer() != null) c.getPlayer().displayClientMessage(Component.translatable("airain.voyant.lie_tableau").withStyle(ChatFormatting.GOLD), true);
			l.playSound(null, p, SoundEvents.NOTE_BLOCK_CHIME.value(), SoundSource.BLOCKS, 0.6f, 1.6f);
			return InteractionResult.SUCCESS;
		}
		@Override
		public void appendHoverText(ItemStack s, TooltipContext c, List<Component> l, TooltipFlag f) {
			CompoundTag t = s.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
			int src = t.contains("airain_source") ? t.getInt("airain_source") : LIAISON;
			l.add(Component.translatable(src == TABLEAU ? "airain.voyant.aide_tableau" : src == CURSEUR ? "airain.voyant.aide_curseur" : "airain.voyant.aide").withStyle(ChatFormatting.GRAY));
		}
	}

	// ------------------------------------------------------------------ bloc : au mur ou au sol, comme le récepteur
	public static class Bloc extends BaseEntityBlock {
		public static final MapCodec<Bloc> CODEC = simpleCodec(Bloc::new);
		private static final VoxelShape SOL = Block.box(4, 0, 4, 12, 6, 12);
		private static final java.util.Map<Direction, VoxelShape> MUR = new java.util.EnumMap<>(Direction.class);
		static {
			MUR.put(Direction.NORTH, Block.box(4, 4, 10, 12, 12, 16)); MUR.put(Direction.SOUTH, Block.box(4, 4, 0, 12, 12, 6));
			MUR.put(Direction.WEST, Block.box(10, 4, 4, 16, 12, 12)); MUR.put(Direction.EAST, Block.box(0, 4, 4, 6, 12, 12));
		}
		public Bloc(Properties p) {
			super(p);
			registerDefaultState(defaultBlockState().setValue(FACING, Direction.NORTH).setValue(POSE, AttachFace.WALL).setValue(LUMIERE, 0));
		}
		@Override protected MapCodec<? extends BaseEntityBlock> codec() { return CODEC; }
		@Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(FACING, POSE, LUMIERE); }
		static boolean mural(BlockState s) { return s.getValue(POSE) == AttachFace.WALL; }
		static Direction support(BlockState s) { return mural(s) ? s.getValue(FACING).getOpposite() : Direction.DOWN; }
		@Override
		public BlockState getStateForPlacement(BlockPlaceContext c) {
			Direction f = c.getClickedFace();
			BlockState s = f.getAxis().isHorizontal() ? defaultBlockState().setValue(FACING, f)
				: defaultBlockState().setValue(POSE, AttachFace.FLOOR).setValue(FACING, c.getHorizontalDirection().getOpposite());
			return s.canSurvive(c.getLevel(), c.getClickedPos()) ? s : null;
		}
		@Override
		protected boolean canSurvive(BlockState s, LevelReader l, BlockPos p) {
			Direction d = support(s);
			return l.getBlockState(p.relative(d)).isFaceSturdy(l, p.relative(d), d.getOpposite());
		}
		@Override
		protected BlockState updateShape(BlockState s, Direction d, BlockState n, LevelAccessor l, BlockPos p, BlockPos np) {
			return d == support(s) && !s.canSurvive(l, p) ? Blocks.AIR.defaultBlockState() : s;
		}
		@Override protected RenderShape getRenderShape(BlockState s) { return RenderShape.MODEL; }
		@Override public BlockEntity newBlockEntity(BlockPos p, BlockState s) { return new BE(p, s); }
		@Override protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) { return mural(s) ? MUR.get(s.getValue(FACING)) : SOL; }
		@Override protected boolean hasAnalogOutputSignal(BlockState s) { return true; }
		@Override protected int getAnalogOutputSignal(BlockState s, Level l, BlockPos p) { return l.getBlockEntity(p) instanceof BE be ? new int[] {0, 7, 15}[be.etat] : 0; }
		@Override
		public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level l, BlockState s, BlockEntityType<T> t) {
			return l.isClientSide ? null : createTickerHelper(t, BE_TYPE.get(), (lv, p, st, be) -> be.tick());
		}
		@Override
		public void setPlacedBy(Level l, BlockPos p, BlockState s, LivingEntity e, ItemStack st) {
			if (l.getBlockEntity(p) instanceof BE be) be.depuisObjet(st.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag());
		}
		@Override
		protected InteractionResult useWithoutItem(BlockState s, Level l, BlockPos p, Player j, BlockHitResult h) {
			if (l.isClientSide) VoyantClient.ouvrir(p);
			return InteractionResult.sidedSuccess(l.isClientSide);
		}
	}

	// ------------------------------------------------------------------ entité
	public static class BE extends BlockEntity implements IHaveGoggleInformation {
		// réglages
		public int source = LIAISON;
		public CompoundTag lienPupitre, lienTableau;
		public boolean haut;                                   // « trop haut » est mauvais
		public double attention = 96, alarme = 64;
		public final int[] couleur = {13, 1, 14}, effet = {FIXE, FIXE, RAPIDE};
		public int fige = 10;                                  // secondes sans valeur avant l'alarme (0 : jamais)
		public boolean son;
		// mesure
		public String texte = "";                              // dernier texte lu (liaison ou ligne du tableau)
		public double valeur; public boolean aValeur;
		public int etat, test;
		private String recu; private long recuLe = -1, dernier = -1, dernierSon = -1000;

		public BE(BlockPos p, BlockState s) { super(BE_TYPE.get(), p, s); }

		void depuisObjet(CompoundTag t) {
			if (t.contains("airain_lien")) lienPupitre = t.getCompound("airain_lien");
			if (t.contains("airain_tableau")) lienTableau = t.getCompound("airain_tableau");
			if (t.contains("airain_source")) source = t.getInt("airain_source");
			if (t.contains("airain_voyant")) lireReglages(t.getCompound("airain_voyant"));
			setChanged();
		}
		/** Une liaison d'affichage écrit sur le voyant. */
		void recevoir(String t) { recu = t; if (level != null) recuLe = level.getGameTime(); }

		void tick() {
			if (level == null || level.getGameTime() % 5 != 0) return;
			long now = level.getGameTime();
			if (dernier < 0) dernier = now;                    // délai de grâce au chargement
			String t = texte; Object[] v = null;
			switch (source) {
				case LIAISON -> { if (recu != null) { t = recu; v = lire(recu); if (v != null) dernier = recuLe; } }
				case TABLEAU -> {
					EmailBlockEntity e = tableau();
					if (e != null) { int i = lienTableau.getInt("ligne"); t = e.valeur(i); v = lire(t); if (v != null) dernier = now; }
				}
				case REDSTONE -> { int r = level.getBestNeighborSignal(worldPosition); t = String.valueOf(r); v = new Object[] {(double) r, ""}; dernier = now; }
				default -> {
					int[] c = curseur();
					if (c != null) { t = String.valueOf(c[0]); v = new Object[] {(double) c[0], ""}; dernier = now; }
				}
			}
			if (v != null) { valeur = (double) v[0]; aValeur = true; }
			boolean frais = aValeur && (fige <= 0 || now - dernier <= fige * 20L);
			int e;
			if (test > 0) { e = Math.min(2, (60 - test) / 20); test -= 5; }
			else if (!frais) e = fige > 0 ? 2 : 0;
			else if (haut) e = valeur >= alarme ? 2 : valeur >= attention ? 1 : 0;
			else e = valeur <= alarme ? 2 : valeur <= attention ? 1 : 0;
			if (son && e == 2 && (etat != 2 || now - dernierSon >= 60)) {
				dernierSon = now;
				level.playSound(null, worldPosition, SoundEvents.NOTE_BLOCK_BELL.value(), SoundSource.BLOCKS, 1f, 1.4f);
			}
			boolean change = e != etat || !t.equals(texte);
			if (e != etat) { etat = e; level.updateNeighbourForOutputSignal(worldPosition, getBlockState().getBlock()); }
			texte = t == null ? "" : t;
			int lum = effet[etat] == ETEINT ? 0 : 10;
			if (getBlockState().getValue(LUMIERE) != lum) level.setBlock(worldPosition, getBlockState().setValue(LUMIERE, lum), 3);
			if (change) maj();
		}
		EmailBlockEntity tableau() {
			if (lienTableau == null || !level.dimension().location().toString().equals(lienTableau.getString("dim"))) return null;
			BlockPos p = BlockPos.of(lienTableau.getLong("pos"));
			if (p.distSqr(worldPosition) > (double) Controle.PORTEE * Controle.PORTEE || !level.isLoaded(p)) return null;
			return level.getBlockEntity(p) instanceof EmailBlockEntity e ? (level.getBlockEntity(e.controleur()) instanceof EmailBlockEntity c ? c : e) : null;
		}
		/** {valeur, n° du curseur} du pupitre lié, ou null. */
		int[] curseur() {
			if (lienPupitre == null || !level.dimension().location().toString().equals(lienPupitre.getString("dim"))) return null;
			BlockPos m = BlockPos.of(lienPupitre.getLong("pupitre"));
			if (m.distSqr(worldPosition) > (double) Controle.PORTEE * Controle.PORTEE || !level.isLoaded(m) || !(level.getBlockEntity(m) instanceof Controle.PupitreBE be)) return null;
			int i = lienPupitre.getInt("curseur");
			if (!be.valide(lienPupitre)) { lienPupitre = null; maj(); return null; }          // curseur libéré sur le pupitre
			return new int[] {be.valeurs[i], i};
		}
		void maj() { setChanged(); if (level != null) level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3); }

		// réglages : écrits par l'écran, gardés dans l'objet cassé
		CompoundTag reglages() {
			CompoundTag t = new CompoundTag();
			t.putInt("source", source); t.putBoolean("haut", haut); t.putDouble("attention", attention); t.putDouble("alarme", alarme);
			t.putIntArray("couleur", couleur); t.putIntArray("effet", effet); t.putInt("fige", fige); t.putBoolean("son", son);
			if (lienTableau != null) t.putInt("ligne", lienTableau.getInt("ligne"));
			return t;
		}
		void lireReglages(CompoundTag t) {
			source = Math.max(0, Math.min(3, t.getInt("source"))); haut = t.getBoolean("haut");
			attention = t.getDouble("attention"); alarme = t.getDouble("alarme");
			int[] c = t.getIntArray("couleur"), f = t.getIntArray("effet");
			for (int i = 0; i < 3; i++) {
				if (i < c.length) couleur[i] = Math.max(0, Math.min(15, c[i]));
				if (i < f.length) effet[i] = Math.max(0, Math.min(4, f[i]));
			}
			fige = Math.max(0, Math.min(600, t.getInt("fige"))); son = t.getBoolean("son");
			if (lienTableau != null && t.contains("ligne")) lienTableau.putInt("ligne", Math.max(0, Math.min(31, t.getInt("ligne"))));
		}
		@Override
		protected void saveAdditional(CompoundTag t, HolderLookup.Provider r) {
			super.saveAdditional(t, r); t.put("reglages", reglages());
			if (lienPupitre != null) t.put("pupitre", lienPupitre);
			if (lienTableau != null) t.put("tableau", lienTableau);
		}
		@Override
		protected void loadAdditional(CompoundTag t, HolderLookup.Provider r) {
			super.loadAdditional(t, r);
			lienPupitre = t.contains("pupitre") ? t.getCompound("pupitre") : null;
			lienTableau = t.contains("tableau") ? t.getCompound("tableau") : null;
			if (t.contains("reglages")) lireReglages(t.getCompound("reglages"));
			if (t.contains("etat")) { etat = t.getInt("etat"); texte = t.getString("texte"); aValeur = t.getBoolean("a"); valeur = t.getDouble("v"); test = t.getInt("test"); }
		}
		@Override public CompoundTag getUpdateTag(HolderLookup.Provider r) {
			CompoundTag t = saveWithoutMetadata(r);
			t.putInt("etat", etat); t.putString("texte", texte); t.putBoolean("a", aValeur); t.putDouble("v", valeur); t.putInt("test", test);
			return t;
		}
		@Override public Packet<ClientGamePacketListener> getUpdatePacket() { return ClientboundBlockEntityDataPacket.create(this); }
		@Override protected void collectImplicitComponents(DataComponentMap.Builder b) {
			super.collectImplicitComponents(b);
			CompoundTag t = new CompoundTag(); t.put("airain_voyant", reglages()); t.putInt("airain_source", source);
			if (lienPupitre != null) t.put("airain_lien", lienPupitre);
			if (lienTableau != null) t.put("airain_tableau", lienTableau);
			b.set(DataComponents.CUSTOM_DATA, CustomData.of(t));
		}
		@Override public void removeComponentsFromTag(CompoundTag t) { t.remove("reglages"); t.remove("pupitre"); t.remove("tableau"); }

		@Override
		public boolean addToGoggleTooltip(List<Component> tip, boolean accroupi) {
			tip.add(Component.literal("    ").append(Component.translatable("block.airain.indicator_light")));
			tip.add(Component.literal("     ").append(Component.translatable("airain.voyant.lunettes.valeur",
				texte.isEmpty() ? Component.translatable("airain.voyant.aucune") : Component.literal(texte)).withStyle(ChatFormatting.GRAY)));
			ChatFormatting c = etat == 2 ? ChatFormatting.RED : etat == 1 ? ChatFormatting.GOLD : ChatFormatting.GREEN;
			tip.add(Component.literal("     ").append(Component.translatable("airain.voyant.lunettes.etat", Component.translatable("airain.voyant.etat." + etat)).withStyle(c)));
			return true;
		}
	}

	// ------------------------------------------------------------------ cible de la liaison d'affichage de Create
	public static class Cible extends DisplayTarget {
		@Override
		public void acceptText(int ligne, List<MutableComponent> texte, DisplayLinkContext ctx) {
			if (ctx.getTargetBlockEntity() instanceof BE be) be.recevoir(texte.isEmpty() ? "" : texte.get(0).getString().strip().replaceAll(" {2,}", " "));
		}
		@Override public DisplayTargetStats provideStats(DisplayLinkContext ctx) { return new DisplayTargetStats(1, 32, this); }
	}

	// ------------------------------------------------------------------ réglages envoyés par l'écran (client -> serveur)
	public record Reglages(BlockPos pos, CompoundTag reglages, boolean test) implements CustomPacketPayload {
		public static final Type<Reglages> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath("airain", "configurer_voyant"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Reglages> CODEC = StreamCodec.composite(BlockPos.STREAM_CODEC, Reglages::pos,
			ByteBufCodecs.COMPOUND_TAG, Reglages::reglages, ByteBufCodecs.BOOL, Reglages::test, Reglages::new);
		@Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
		public static void traiter(Reglages m, IPayloadContext ctx) {
			ctx.enqueueWork(() -> {
				if (!(ctx.player() instanceof ServerPlayer p) || p.distanceToSqr(m.pos().getCenter()) > 32 * 32) return;
				if (!(p.level().getBlockEntity(m.pos()) instanceof BE be)) return;
				be.lireReglages(m.reglages());
				if (m.test()) be.test = 60;
				be.maj();
			});
		}
	}
}
