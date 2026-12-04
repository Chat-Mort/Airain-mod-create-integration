package fr.chatmort.airain.fonderie;

import com.mojang.serialization.MapCodec;
import fr.chatmort.airain.AirainMod;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;

import java.util.List;

/**
 * 1.74 : salle de contrôle et atelier. Pupitre de commande (3 blocs, 6 curseurs analogiques 0-15), récepteur analogique
 * (appairé à un curseur, rend sa puissance à 128 blocs au plus), interrupteur à couteau (levier mural), panneau à outils
 * (3 places, silhouettes peintes, se raccorde), tabouret d'atelier.
 */
public final class Controle {
	private Controle() {}

	private static final net.minecraft.world.level.block.state.properties.DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
	public static final IntegerProperty PARTIE = IntegerProperty.create("part", 0, 2);
	public static final IntegerProperty PUISSANCE = BlockStateProperties.POWER;
	public static final net.minecraft.world.level.block.state.properties.EnumProperty<net.minecraft.world.level.block.state.properties.AttachFace> POSE = BlockStateProperties.ATTACH_FACE;
	public static final BooleanProperty ALLUME = BlockStateProperties.POWERED;
	public static final BooleanProperty GAUCHE = BooleanProperty.create("left"), DROITE = BooleanProperty.create("right");
	public static final int CURSEURS = 6, PORTEE = 128;

	private static BlockBehaviour.Properties metal() { return BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(2.5f, 6f).sound(SoundType.COPPER).noOcclusion().requiresCorrectToolForDrops(); }
	private static BlockBehaviour.Properties bois() { return BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BROWN).strength(2f, 3f).sound(SoundType.WOOD).noOcclusion(); }

	public static final DeferredBlock<Pupitre> PUPITRE = AirainMod.BLOCKS.register("control_desk", () -> new Pupitre(metal().lightLevel(s -> 5)));
	public static final DeferredBlock<Recepteur> RECEPTEUR = AirainMod.BLOCKS.register("analog_receiver", () -> new Recepteur(metal().lightLevel(s -> s.getValue(PUISSANCE) > 0 ? 4 : 0)));
	public static final DeferredBlock<Couteau> COUTEAU = AirainMod.BLOCKS.register("knife_switch", () -> new Couteau(metal().strength(1.5f, 3f)));
	public static final DeferredBlock<Panneau> PANNEAU = AirainMod.BLOCKS.register("tool_board", () -> new Panneau(bois()));
	public static final DeferredBlock<Tabouret> TABOURET = AirainMod.BLOCKS.register("workshop_stool", () -> new Tabouret(bois()));

	@SuppressWarnings("DataFlowIssue")
	public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<PupitreBE>> PUPITRE_BE = AirainMod.BLOCK_ENTITIES.register("control_desk",
		() -> BlockEntityType.Builder.of(PupitreBE::new, PUPITRE.get()).build(null));
	@SuppressWarnings("DataFlowIssue")
	public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<RecepteurBE>> RECEPTEUR_BE = AirainMod.BLOCK_ENTITIES.register("analog_receiver",
		() -> BlockEntityType.Builder.of(RecepteurBE::new, RECEPTEUR.get()).build(null));
	@SuppressWarnings("DataFlowIssue")
	public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<PanneauBE>> PANNEAU_BE = AirainMod.BLOCK_ENTITIES.register("tool_board",
		() -> BlockEntityType.Builder.of(PanneauBE::new, PANNEAU.get()).build(null));

	public static void charger() {
		AirainMod.ITEMS.register("control_desk", () -> new BlockItem(PUPITRE.get(), new Item.Properties()));
		AirainMod.ITEMS.register("analog_receiver", () -> new RecepteurItem(RECEPTEUR.get(), new Item.Properties()));
		AirainMod.ITEMS.register("knife_switch", () -> new BlockItem(COUTEAU.get(), new Item.Properties()));
		AirainMod.ITEMS.register("tool_board", () -> new BlockItem(PANNEAU.get(), new Item.Properties()));
		AirainMod.ITEMS.register("workshop_stool", () -> new BlockItem(TABOURET.get(), new Item.Properties()));
	}

	// ------------------------------------------------------------------ repères : modèle dessiné face au nord, tourné selon l'orientation
	/** Point du monde -> repère du modèle (pixels), depuis l'origine du bloc maître (partie 0). */
	static double[] versModele(Direction f, BlockPos maitre, Vec3 p) {
		double wx = p.x - maitre.getX() - 0.5, wz = p.z - maitre.getZ() - 0.5, x, z;
		switch (f) {
			case EAST -> { x = wz; z = -wx; }
			case SOUTH -> { x = -wx; z = -wz; }
			case WEST -> { x = -wz; z = wx; }
			default -> { x = wx; z = wz; }
		}
		return new double[] {(x + 0.5) * 16, (p.y - maitre.getY()) * 16, (z + 0.5) * 16};
	}
	private static VoxelShape tourne(Direction f, double[]... boites) {
		VoxelShape v = Shapes.empty();
		for (double[] b : boites) {
			double x1 = b[0], z1 = b[2], x2 = b[3], z2 = b[5], ax, az, bx, bz;
			switch (f) {
				case EAST -> { ax = 16 - z2; az = x1; bx = 16 - z1; bz = x2; }
				case SOUTH -> { ax = 16 - x2; az = 16 - z2; bx = 16 - x1; bz = 16 - z1; }
				case WEST -> { ax = z1; az = 16 - x2; bx = z2; bz = 16 - x1; }
				default -> { ax = x1; az = z1; bx = x2; bz = z2; }
			}
			v = Shapes.or(v, Block.box(ax, b[1], az, bx, b[4], bz));
		}
		return v;
	}
	private static java.util.Map<Direction, VoxelShape> formes(double[]... b) {
		java.util.Map<Direction, VoxelShape> m = new java.util.EnumMap<>(Direction.class);
		for (Direction d : Direction.Plane.HORIZONTAL) m.put(d, tourne(d, b));
		return m;
	}

	// ------------------------------------------------------------------ pupitre de commande
	public static class Pupitre extends BaseEntityBlock {
		public static final MapCodec<Pupitre> CODEC = simpleCodec(Pupitre::new);
		private static final java.util.Map<Direction, VoxelShape> F = formes(new double[] {0, 0, 2, 16, 13, 16}, new double[] {0, 13, 9, 16, 16, 16});
		public Pupitre(Properties p) { super(p); registerDefaultState(defaultBlockState().setValue(FACING, Direction.NORTH).setValue(PARTIE, 0)); }
		@Override protected MapCodec<? extends BaseEntityBlock> codec() { return CODEC; }
		@Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(FACING, PARTIE); }
		@Override protected RenderShape getRenderShape(BlockState s) { return RenderShape.MODEL; }
		@Override public BlockEntity newBlockEntity(BlockPos p, BlockState s) { return s.getValue(PARTIE) == 0 ? new PupitreBE(p, s) : null; }
		@Override protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) { return F.get(s.getValue(FACING)); }

		static Direction droite(BlockState s) { return s.getValue(FACING).getClockWise(); }
		static BlockPos maitre(BlockState s, BlockPos p) { return p.relative(droite(s), -s.getValue(PARTIE)); }

		@Override
		public BlockState getStateForPlacement(BlockPlaceContext c) {
			// trois blocs, centrés sur la case visée
			Direction f = c.getHorizontalDirection().getOpposite(), dr = f.getClockWise();
			BlockPos p = c.getClickedPos();
			for (int k = -1; k <= 1; k++) if (k != 0 && !c.getLevel().getBlockState(p.relative(dr, k)).canBeReplaced(c)) return null;
			return defaultBlockState().setValue(FACING, f).setValue(PARTIE, 1);
		}
		@Override
		public void setPlacedBy(Level l, BlockPos p, BlockState s, LivingEntity e, ItemStack st) {
			Direction dr = droite(s);
			l.setBlock(p.relative(dr, -1), s.setValue(PARTIE, 0), 3);
			l.setBlock(p.relative(dr, 1), s.setValue(PARTIE, 2), 3);
		}
		@Override
		protected BlockState updateShape(BlockState s, Direction d, BlockState n, LevelAccessor l, BlockPos p, BlockPos np) {
			// une partie qui perd une voisine du pupitre disparaît (comme un lit)
			int k = s.getValue(PARTIE); Direction dr = droite(s);
			if ((d == dr && k < 2) || (d == dr.getOpposite() && k > 0)) {
				int attendu = d == dr ? k + 1 : k - 1;
				if (!n.is(this) || n.getValue(PARTIE) != attendu || n.getValue(FACING) != s.getValue(FACING)) return Blocks.AIR.defaultBlockState();
			}
			return s;
		}
		@Override
		public BlockState playerWillDestroy(Level l, BlockPos p, BlockState s, Player j) {
			// l'objet tombe une seule fois (par la partie du milieu) ; en créatif, rien
			if (!l.isClientSide && s.getValue(PARTIE) != 1) {
				BlockPos m = p.relative(droite(s), 1 - s.getValue(PARTIE));
				BlockState ms = l.getBlockState(m);
				if (ms.is(this)) { if (!j.isCreative()) Block.dropResources(ms, l, m, null, j, j.getMainHandItem()); l.setBlock(m, Blocks.AIR.defaultBlockState(), 35); }
			}
			return super.playerWillDestroy(l, p, s, j);
		}

		/** Curseur visé (0-5) et valeur à cet endroit (0-15), ou null hors des glissières. */
		static int[] vise(BlockState s, BlockPos p, Vec3 hit) {
			double[] m = versModele(s.getValue(FACING), maitre(s, p), hit);
			// défait la pente du plan incliné (22,5° autour de l'axe x, en y 10, z 0,5)
			double a = Math.toRadians(22.5), y = m[1] - 10, z = m[2] - 0.5;
			double zr = z * Math.cos(a) + y * Math.sin(a) + 0.5;   // rotation inverse (+22,5°)
			for (int i = 0; i < CURSEURS; i++) {
				double x0 = 2.5 + i * 8;
				if (m[0] >= x0 - .5 && m[0] <= x0 + 5.5 && zr >= 2.2 && zr <= 13) {
					int v = (int) Math.round((11.5 - Math.max(3.5, Math.min(11.5, zr))) * 15 / 8);
					return new int[] {i, Math.max(0, Math.min(15, v))};
				}
			}
			return null;
		}

		@Override
		protected InteractionResult useWithoutItem(BlockState s, Level l, BlockPos p, Player j, BlockHitResult h) {
			int[] v = vise(s, p, h.getLocation());
			if (v == null) return InteractionResult.PASS;
			// accroupi : le curseur visé est libéré, ses récepteurs et voyants se délient (retour de Liam, 3 déc. 2026)
			if (!l.isClientSide && l.getBlockEntity(maitre(s, p)) instanceof PupitreBE be) { if (j.isShiftKeyDown()) be.liberer(v[0], j); else be.regler(v[0], v[1], j); }
			return InteractionResult.sidedSuccess(l.isClientSide);
		}
		@Override
		protected ItemInteractionResult useItemOn(ItemStack st, BlockState s, Level l, BlockPos p, Player j, InteractionHand m, BlockHitResult h) {
			// 1.76 : le voyant d'alerte se lie à un curseur comme le récepteur
			boolean voyant = st.is(Voyant.BLOC.get().asItem());
			if (!st.is(RECEPTEUR.get().asItem()) && !voyant) return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
			if (l.isClientSide) return ItemInteractionResult.SUCCESS;
			if (!(l.getBlockEntity(maitre(s, p)) instanceof PupitreBE be)) return ItemInteractionResult.FAIL;
			int[] v = vise(s, p, h.getLocation());
			int i = v != null ? v[0] : be.libre();
			if (i < 0) { j.displayClientMessage(Component.translatable("airain.pupitre.plein").withStyle(ChatFormatting.RED), true); return ItemInteractionResult.FAIL; }
			String nom = st.has(DataComponents.CUSTOM_NAME) ? st.getHoverName().getString() : "";
			be.noms[i] = nom; be.pris[i] = true; be.maj();
			CompoundTag t = new CompoundTag();
			t.putLong("pupitre", be.getBlockPos().asLong()); t.putString("dim", l.dimension().location().toString()); t.putInt("curseur", i);
			t.putInt("gen", be.gen[i]);
			CompoundTag racine = st.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag(); racine.put("airain_lien", t);
			if (voyant) racine.putInt("airain_source", Voyant.CURSEUR);
			st.set(DataComponents.CUSTOM_DATA, CustomData.of(racine));
			j.displayClientMessage(Component.translatable("airain.pupitre.appaire", i + 1).withStyle(ChatFormatting.GOLD), true);
			l.playSound(null, p, SoundEvents.NOTE_BLOCK_CHIME.value(), SoundSource.BLOCKS, 0.6f, 1.6f);
			return ItemInteractionResult.SUCCESS;
		}
	}

	public static class PupitreBE extends BlockEntity {
		public final int[] valeurs = new int[CURSEURS];
		public final String[] noms = new String[CURSEURS];
		public final boolean[] pris = new boolean[CURSEURS];
		/** Génération de chaque curseur : elle change quand on le libère, les anciens liens ne répondent plus. */
		public final int[] gen = new int[CURSEURS];
		public PupitreBE(BlockPos p, BlockState s) { super(PUPITRE_BE.get(), p, s); java.util.Arrays.fill(noms, ""); }
		int libre() { for (int i = 0; i < CURSEURS; i++) if (!pris[i]) return i; return -1; }
		void regler(int i, int v, Player j) {
			if (valeurs[i] != v) {
				valeurs[i] = v; maj();
				level.playSound(null, worldPosition, SoundEvents.STONE_BUTTON_CLICK_ON, SoundSource.BLOCKS, 0.4f, 0.8f + v * 0.04f);
			}
			if (j != null) j.displayClientMessage(Component.translatable("airain.pupitre.curseur", i + 1, noms[i].isEmpty() ? "" : " (" + noms[i] + ")", v).withStyle(ChatFormatting.GOLD), true);
		}
		void liberer(int i, Player j) {
			pris[i] = false; noms[i] = ""; gen[i]++; maj();
			level.playSound(null, worldPosition, SoundEvents.COPPER_HIT, SoundSource.BLOCKS, 0.6f, 0.7f);
			if (j != null) j.displayClientMessage(Component.translatable("airain.pupitre.libere", i + 1).withStyle(ChatFormatting.GOLD), true);
		}
		/** Le lien vise-t-il toujours ce curseur (pas libéré depuis) ? */
		public boolean valide(CompoundTag lien) { int i = lien.getInt("curseur"); return i >= 0 && i < CURSEURS && lien.getInt("gen") == gen[i]; }
		void maj() { setChanged(); if (level != null) level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3); }
		@Override protected void saveAdditional(CompoundTag t, HolderLookup.Provider r) {
			super.saveAdditional(t, r); t.putIntArray("valeurs", valeurs); t.putIntArray("gen", gen);
			for (int i = 0; i < CURSEURS; i++) { t.putString("nom" + i, noms[i]); t.putBoolean("pris" + i, pris[i]); }
		}
		@Override protected void loadAdditional(CompoundTag t, HolderLookup.Provider r) {
			super.loadAdditional(t, r); int[] v = t.getIntArray("valeurs"), g = t.getIntArray("gen");
			for (int i = 0; i < CURSEURS; i++) gen[i] = i < g.length ? g[i] : 0;
			for (int i = 0; i < CURSEURS; i++) { valeurs[i] = i < v.length ? v[i] : 0; noms[i] = t.getString("nom" + i); pris[i] = t.getBoolean("pris" + i); }
		}
		@Override public CompoundTag getUpdateTag(HolderLookup.Provider r) { return saveWithoutMetadata(r); }
		@Override public Packet<ClientGamePacketListener> getUpdatePacket() { return ClientboundBlockEntityDataPacket.create(this); }
	}

	/** Molette sur une glissière (client -> serveur). */
	public record Molette(BlockPos pos, int curseur, int pas) implements CustomPacketPayload {
		public static final Type<Molette> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath("airain", "pupitre_molette"));
		public static final StreamCodec<FriendlyByteBuf, Molette> CODEC = StreamCodec.composite(BlockPos.STREAM_CODEC, Molette::pos,
			ByteBufCodecs.VAR_INT, Molette::curseur, ByteBufCodecs.VAR_INT, Molette::pas, Molette::new);
		@Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
		public static void traiter(Molette m, IPayloadContext ctx) {
			ctx.enqueueWork(() -> {
				if (!(ctx.player() instanceof ServerPlayer p) || m.curseur() < 0 || m.curseur() >= CURSEURS) return;
				if (p.distanceToSqr(m.pos().getCenter()) > 64) return;
				BlockState s = p.level().getBlockState(m.pos());
				if (!s.is(PUPITRE.get()) || !(p.level().getBlockEntity(Pupitre.maitre(s, m.pos())) instanceof PupitreBE be)) return;
				be.regler(m.curseur(), Math.max(0, Math.min(15, be.valeurs[m.curseur()] + Integer.signum(m.pas()))), p);
			});
		}
	}

	// ------------------------------------------------------------------ récepteur analogique
	public static class RecepteurItem extends BlockItem {
		public RecepteurItem(Block b, Properties p) { super(b, p); }
		@Override
		public void appendHoverText(ItemStack s, TooltipContext c, List<Component> l, TooltipFlag f) {
			CompoundTag t = s.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
			l.add((t.contains("airain_lien") ? Component.translatable("airain.recepteur.lien", t.getCompound("airain_lien").getInt("curseur") + 1)
				: Component.translatable("airain.recepteur.libre")).withStyle(ChatFormatting.GRAY));
		}
		// accroupi + clic droit dans le vide : l'objet oublie son curseur
		@Override
		public net.minecraft.world.InteractionResultHolder<ItemStack> use(Level l, Player j, InteractionHand m) {
			ItemStack st = j.getItemInHand(m);
			CompoundTag t = st.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
			if (!j.isShiftKeyDown() || !t.contains("airain_lien")) return super.use(l, j, m);
			if (!l.isClientSide) {
				t.remove("airain_lien");
				if (t.isEmpty()) st.remove(DataComponents.CUSTOM_DATA); else st.set(DataComponents.CUSTOM_DATA, CustomData.of(t));
				j.displayClientMessage(Component.translatable("airain.recepteur.delie").withStyle(ChatFormatting.GOLD), true);
			}
			return net.minecraft.world.InteractionResultHolder.sidedSuccess(st, l.isClientSide);
		}
	}
	public static class Recepteur extends BaseEntityBlock {
		public static final MapCodec<Recepteur> CODEC = simpleCodec(Recepteur::new);
		// 1.74.3 : plus discret ; dalle au sol (hauteur d'un comparateur) ou plaque murale, selon la face où on le pose
		private static final VoxelShape SOL = Block.box(0, 0, 0, 16, 3, 16);
		private static final java.util.Map<Direction, VoxelShape> MUR = formes(new double[] {2.5, 1.5, 12.3, 13.5, 16, 16});
		public Recepteur(Properties p) {
			super(p);
			registerDefaultState(defaultBlockState().setValue(FACING, Direction.NORTH).setValue(PUISSANCE, 0).setValue(POSE, net.minecraft.world.level.block.state.properties.AttachFace.FLOOR));
		}
		@Override protected MapCodec<? extends BaseEntityBlock> codec() { return CODEC; }
		@Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(FACING, PUISSANCE, POSE); }
		static boolean mural(BlockState s) { return s.getValue(POSE) == net.minecraft.world.level.block.state.properties.AttachFace.WALL; }
		/** Côté du bloc qui le porte. */
		static Direction support(BlockState s) { return mural(s) ? s.getValue(FACING).getOpposite() : Direction.DOWN; }
		// clic droit main vide : à quel curseur il répond (et son nom) ; accroupi : il se délie
		@Override
		protected InteractionResult useWithoutItem(BlockState s, Level l, BlockPos p, Player j, BlockHitResult h) {
			if (l.isClientSide || !(l.getBlockEntity(p) instanceof RecepteurBE be)) return InteractionResult.sidedSuccess(l.isClientSide);
			if (j.isShiftKeyDown()) {
				if (be.lien != null) { be.lien = null; be.maj(); l.playSound(null, p, SoundEvents.COPPER_HIT, SoundSource.BLOCKS, 0.6f, 0.7f); }
				j.displayClientMessage(Component.translatable("airain.recepteur.delie").withStyle(ChatFormatting.GOLD), true);
			} else if (be.lien == null) {
				j.displayClientMessage(Component.translatable("airain.recepteur.libre").withStyle(ChatFormatting.GRAY), true);
			} else {
				int i = be.lien.getInt("curseur");
				String nom = l.getBlockEntity(BlockPos.of(be.lien.getLong("pupitre"))) instanceof PupitreBE pb && i >= 0 && i < CURSEURS && !pb.noms[i].isEmpty() ? " (" + pb.noms[i] + ")" : "";
				j.displayClientMessage(Component.translatable("airain.recepteur.lien", (i + 1) + nom).withStyle(ChatFormatting.GOLD), true);
			}
			return InteractionResult.SUCCESS;
		}
		@Override
		public BlockState getStateForPlacement(BlockPlaceContext c) {
			Direction f = c.getClickedFace();
			BlockState s = f.getAxis().isHorizontal()
				? defaultBlockState().setValue(POSE, net.minecraft.world.level.block.state.properties.AttachFace.WALL).setValue(FACING, f)
				: defaultBlockState().setValue(FACING, c.getHorizontalDirection().getOpposite());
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
		@Override public BlockEntity newBlockEntity(BlockPos p, BlockState s) { return new RecepteurBE(p, s); }
		@Override protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) { return mural(s) ? MUR.get(s.getValue(FACING)) : SOL; }
		@Override protected boolean isSignalSource(BlockState s) { return true; }
		@Override protected int getSignal(BlockState s, BlockGetter l, BlockPos p, Direction d) { return s.getValue(PUISSANCE); }
		/** Comme un levier : alimente aussi le bloc qui le porte. */
		@Override protected int getDirectSignal(BlockState s, BlockGetter l, BlockPos p, Direction d) { return d == support(s).getOpposite() ? s.getValue(PUISSANCE) : 0; }
		@Override
		public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level l, BlockState s, BlockEntityType<T> t) {
			return l.isClientSide ? null : createTickerHelper(t, RECEPTEUR_BE.get(), (lv, p, st, be) -> be.tick());
		}
		@Override
		public void setPlacedBy(Level l, BlockPos p, BlockState s, LivingEntity e, ItemStack st) {
			CompoundTag t = st.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
			if (l.getBlockEntity(p) instanceof RecepteurBE be && t.contains("airain_lien")) { be.lien = t.getCompound("airain_lien"); be.maj(); }
		}
	}
	public static class RecepteurBE extends BlockEntity {
		CompoundTag lien;
		public RecepteurBE(BlockPos p, BlockState s) { super(RECEPTEUR_BE.get(), p, s); }
		/** Toutes les 4 ticks : la puissance du curseur appairé, si le pupitre est chargé, dans la même dimension, à 128 blocs au plus. */
		void tick() {
			if (level == null || level.getGameTime() % 4 != 0) return;
			int v = 0;
			if (lien != null && level.dimension().location().toString().equals(lien.getString("dim"))) {
				BlockPos m = BlockPos.of(lien.getLong("pupitre"));
				if (m.distSqr(worldPosition) <= (double) PORTEE * PORTEE && level.isLoaded(m) && level.getBlockEntity(m) instanceof PupitreBE be) {
					int i = lien.getInt("curseur");
					if (!be.valide(lien)) { lien = null; maj(); }                       // curseur libéré depuis : on se délie
					else v = be.valeurs[i];
				}
			}
			BlockState s = getBlockState();
			if (s.getValue(PUISSANCE) != v) {
				level.setBlock(worldPosition, s.setValue(PUISSANCE, v), 3);
				level.updateNeighborsAt(worldPosition, s.getBlock());
				level.updateNeighborsAt(worldPosition.relative(Recepteur.support(s)), s.getBlock());   // le bloc porteur aussi
			}
		}
		/** 1.89 : le client voit le lien (pastille de couleur du curseur). */
		void maj() { setChanged(); if (level != null) level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3); }
		/** Numéro du curseur lié (0 à 5), ou -1. */
		public int curseurLie() { return lien == null ? -1 : lien.getInt("curseur"); }
		@Override public CompoundTag getUpdateTag(HolderLookup.Provider r) { return saveWithoutMetadata(r); }
		@Override public Packet<ClientGamePacketListener> getUpdatePacket() { return ClientboundBlockEntityDataPacket.create(this); }
		@Override protected void saveAdditional(CompoundTag t, HolderLookup.Provider r) { super.saveAdditional(t, r); if (lien != null) t.put("lien", lien); }
		@Override protected void loadAdditional(CompoundTag t, HolderLookup.Provider r) { super.loadAdditional(t, r); lien = t.contains("lien") ? t.getCompound("lien") : null; }
		// l'objet cassé garde son appairage
		@Override protected void collectImplicitComponents(DataComponentMap.Builder b) {
			super.collectImplicitComponents(b);
			if (lien != null) { CompoundTag t = new CompoundTag(); t.put("airain_lien", lien); b.set(DataComponents.CUSTOM_DATA, CustomData.of(t)); }
		}
		@Override public void removeComponentsFromTag(CompoundTag t) { t.remove("lien"); }
	}

	// ------------------------------------------------------------------ interrupteur à couteau (mural, comme un levier)
	public static class Couteau extends HorizontalDirectionalBlock {
		public static final MapCodec<Couteau> CODEC = simpleCodec(Couteau::new);
		private static final java.util.Map<Direction, VoxelShape> F = formes(new double[] {1.5, 0.5, 11, 14.5, 15.5, 16});
		public Couteau(Properties p) { super(p); registerDefaultState(defaultBlockState().setValue(FACING, Direction.NORTH).setValue(ALLUME, false)); }
		@Override protected MapCodec<? extends HorizontalDirectionalBlock> codec() { return CODEC; }
		@Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(FACING, ALLUME); }
		@Override protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) { return F.get(s.getValue(FACING)); }
		@Override
		public BlockState getStateForPlacement(BlockPlaceContext c) {
			Direction f = c.getClickedFace();
			if (f.getAxis().isVertical()) f = c.getHorizontalDirection().getOpposite();
			BlockState s = defaultBlockState().setValue(FACING, f);
			return s.canSurvive(c.getLevel(), c.getClickedPos()) ? s : null;
		}
		@Override
		protected boolean canSurvive(BlockState s, LevelReader l, BlockPos p) {
			Direction derriere = s.getValue(FACING).getOpposite();
			return l.getBlockState(p.relative(derriere)).isFaceSturdy(l, p.relative(derriere), s.getValue(FACING));
		}
		@Override
		protected BlockState updateShape(BlockState s, Direction d, BlockState n, LevelAccessor l, BlockPos p, BlockPos np) {
			return d == s.getValue(FACING).getOpposite() && !s.canSurvive(l, p) ? Blocks.AIR.defaultBlockState() : s;
		}
		@Override
		protected InteractionResult useWithoutItem(BlockState s, Level l, BlockPos p, Player j, BlockHitResult h) {
			if (l.isClientSide) return InteractionResult.SUCCESS;
			BlockState n = s.cycle(ALLUME);
			l.setBlock(p, n, 3);
			boolean on = n.getValue(ALLUME);
			// seul le claquement métallique (retour de Liam : plus de déclic de levier vanilla)
			l.playSound(null, p, on ? SoundEvents.IRON_DOOR_CLOSE : SoundEvents.IRON_DOOR_OPEN, SoundSource.BLOCKS, 0.6f, 1.6f);
			if (on && l instanceof ServerLevel sl) {
				Vec3 c = p.getCenter().add(Vec3.atLowerCornerOf(s.getValue(FACING).getOpposite().getNormal()).scale(0.2)).add(0, 0.2, 0);
				sl.sendParticles(ParticleTypes.ELECTRIC_SPARK, c.x, c.y, c.z, 12, 0.2, 0.1, 0.2, 0.25);
			}
			l.updateNeighborsAt(p, this);
			l.updateNeighborsAt(p.relative(s.getValue(FACING).getOpposite()), this);
			return InteractionResult.CONSUME;
		}
		@Override protected boolean isSignalSource(BlockState s) { return true; }
		@Override protected int getSignal(BlockState s, BlockGetter l, BlockPos p, Direction d) { return s.getValue(ALLUME) ? 15 : 0; }
		@Override protected int getDirectSignal(BlockState s, BlockGetter l, BlockPos p, Direction d) { return s.getValue(ALLUME) && d == s.getValue(FACING) ? 15 : 0; }
		@Override
		protected void onRemove(BlockState s, Level l, BlockPos p, BlockState n, boolean deplace) {
			if (!deplace && !s.is(n.getBlock()) && s.getValue(ALLUME)) { l.updateNeighborsAt(p, this); l.updateNeighborsAt(p.relative(s.getValue(FACING).getOpposite()), this); }
			super.onRemove(s, l, p, n, deplace);
		}
	}

	// ------------------------------------------------------------------ panneau à outils (mural, 3 places, se raccorde)
	public static class Panneau extends BaseEntityBlock {
		public static final MapCodec<Panneau> CODEC = simpleCodec(Panneau::new);
		private static final java.util.Map<Direction, VoxelShape> F = formes(new double[] {0, 0, 14, 16, 16, 16});
		public Panneau(Properties p) { super(p); registerDefaultState(defaultBlockState().setValue(FACING, Direction.NORTH).setValue(GAUCHE, false).setValue(DROITE, false)); }
		@Override protected MapCodec<? extends BaseEntityBlock> codec() { return CODEC; }
		@Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(FACING, GAUCHE, DROITE); }
		@Override protected RenderShape getRenderShape(BlockState s) { return RenderShape.MODEL; }
		@Override public BlockEntity newBlockEntity(BlockPos p, BlockState s) { return new PanneauBE(p, s); }
		@Override protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) { return F.get(s.getValue(FACING)); }
		private BlockState relier(BlockState s, LevelAccessor l, BlockPos p) {
			Direction g = s.getValue(FACING).getCounterClockWise();   // x bas du modèle
			BlockState a = l.getBlockState(p.relative(g)), b = l.getBlockState(p.relative(g.getOpposite()));
			return s.setValue(GAUCHE, a.is(this) && a.getValue(FACING) == s.getValue(FACING)).setValue(DROITE, b.is(this) && b.getValue(FACING) == s.getValue(FACING));
		}
		@Override
		public BlockState getStateForPlacement(BlockPlaceContext c) {
			Direction f = c.getClickedFace();
			if (f.getAxis().isVertical()) f = c.getHorizontalDirection().getOpposite();
			return relier(defaultBlockState().setValue(FACING, f), c.getLevel(), c.getClickedPos());
		}
		@Override protected BlockState updateShape(BlockState s, Direction d, BlockState n, LevelAccessor l, BlockPos p, BlockPos np) { return d.getAxis().isHorizontal() ? relier(s, l, p) : s; }
		static int place(BlockState s, BlockPos p, Vec3 hit) {
			double x = versModele(s.getValue(FACING), p, hit)[0];
			return x < 0 || x > 16 ? -1 : Math.min(2, (int) (x / (16 / 3.0)));
		}
		@Override
		protected ItemInteractionResult useItemOn(ItemStack st, BlockState s, Level l, BlockPos p, Player j, InteractionHand m, BlockHitResult h) {
			if (!(l.getBlockEntity(p) instanceof PanneauBE be)) return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
			int i = place(s, p, h.getLocation());
			if (i < 0 || !be.outils.get(i).isEmpty()) return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
			if (!l.isClientSide) {
				be.outils.set(i, st.copyWithCount(1)); be.traces[i] = BuiltInRegistries.ITEM.getKey(st.getItem()).toString();
				if (!j.isCreative()) st.shrink(1);
				be.maj(); l.playSound(null, p, SoundEvents.ITEM_FRAME_ADD_ITEM, SoundSource.BLOCKS, 0.8f, 1f);
			}
			return ItemInteractionResult.sidedSuccess(l.isClientSide);
		}
		@Override
		protected InteractionResult useWithoutItem(BlockState s, Level l, BlockPos p, Player j, BlockHitResult h) {
			if (!(l.getBlockEntity(p) instanceof PanneauBE be)) return InteractionResult.PASS;
			int i = place(s, p, h.getLocation());
			if (i < 0 || be.outils.get(i).isEmpty()) return InteractionResult.PASS;
			if (!l.isClientSide) {
				j.getInventory().placeItemBackInInventory(be.outils.get(i).copy()); be.outils.set(i, ItemStack.EMPTY);
				be.maj(); l.playSound(null, p, SoundEvents.ITEM_FRAME_REMOVE_ITEM, SoundSource.BLOCKS, 0.8f, 1f);
			}
			return InteractionResult.sidedSuccess(l.isClientSide);
		}
		@Override
		protected void onRemove(BlockState s, Level l, BlockPos p, BlockState n, boolean deplace) {
			if (!s.is(n.getBlock()) && l.getBlockEntity(p) instanceof PanneauBE be)
				for (ItemStack st : be.outils) Containers.dropItemStack(l, p.getX() + .5, p.getY() + .5, p.getZ() + .5, st);
			super.onRemove(s, l, p, n, deplace);
		}
	}
	public static class PanneauBE extends BlockEntity {
		public final NonNullList<ItemStack> outils = NonNullList.withSize(3, ItemStack.EMPTY);
		/** Dernier outil accroché à chaque place : sa silhouette reste peinte quand il est décroché. */
		public final String[] traces = {"", "", ""};
		public PanneauBE(BlockPos p, BlockState s) { super(PANNEAU_BE.get(), p, s); }
		void maj() { setChanged(); if (level != null) level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3); }
		@Override protected void saveAdditional(CompoundTag t, HolderLookup.Provider r) {
			super.saveAdditional(t, r); ContainerHelper.saveAllItems(t, outils, true, r); for (int i = 0; i < 3; i++) t.putString("trace" + i, traces[i]);
		}
		@Override protected void loadAdditional(CompoundTag t, HolderLookup.Provider r) {
			super.loadAdditional(t, r); java.util.Collections.fill(outils, ItemStack.EMPTY); ContainerHelper.loadAllItems(t, outils, r);
			for (int i = 0; i < 3; i++) traces[i] = t.getString("trace" + i);
		}
		@Override public CompoundTag getUpdateTag(HolderLookup.Provider r) { return saveWithoutMetadata(r); }
		@Override public Packet<ClientGamePacketListener> getUpdatePacket() { return ClientboundBlockEntityDataPacket.create(this); }
	}

	// ------------------------------------------------------------------ tabouret d'atelier
	public static class Tabouret extends HorizontalDirectionalBlock implements Mobilier.Assisable {
		public static final MapCodec<Tabouret> CODEC = simpleCodec(Tabouret::new);
		private static final VoxelShape F = Block.box(2.5, 0, 2.5, 13.5, 11, 13.5);
		public Tabouret(Properties p) { super(p); registerDefaultState(defaultBlockState().setValue(FACING, Direction.NORTH)); }
		@Override protected MapCodec<? extends HorizontalDirectionalBlock> codec() { return CODEC; }
		@Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(FACING); }
		@Override public BlockState getStateForPlacement(BlockPlaceContext c) { return defaultBlockState().setValue(FACING, c.getHorizontalDirection().getOpposite()); }
		@Override protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) { return F; }
		@Override protected InteractionResult useWithoutItem(BlockState s, Level l, BlockPos p, Player j, BlockHitResult h) { return Mobilier.asseoir(s, l, p, j); }
	}
}
