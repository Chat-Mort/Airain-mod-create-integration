package fr.chatmort.airain.fonderie;

import com.mojang.serialization.MapCodec;
import fr.chatmort.airain.AirainMod;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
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
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;

import java.util.List;

/**
 * 1.73 : grands vitraux et table du vitrier. Le vitrail se compose à la table (couches ou scène, taille 1 × 1 à 6 × 6),
 * sort comme un seul objet qui garde son dessin, et se pose d'un coup sur toute la baie face au joueur.
 * Chaque bloc posé porte le dessin et sa place dans la baie ; casser un bloc retire toute la baie et rend l'objet.
 */
public final class GrandVitrail {
	private GrandVitrail() {}

	public static final String CLE = "airain_vitrail";
	private static final net.minecraft.world.level.block.state.properties.DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;

	// ------------------------------------------------------------------ enregistrements
	public static final DeferredBlock<Bloc> BLOC = AirainMod.BLOCKS.register("stained_glass_window", () -> new Bloc(BlockBehaviour.Properties.of()
		.mapColor(MapColor.NONE).strength(0.4f).sound(SoundType.GLASS).noOcclusion().noLootTable()
		.isValidSpawn((s, l, p, t) -> false).isRedstoneConductor((s, l, p) -> false).isSuffocating((s, l, p) -> false).isViewBlocking((s, l, p) -> false)));
	@SuppressWarnings("DataFlowIssue")
	public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<BE>> BE_TYPE = AirainMod.BLOCK_ENTITIES.register("stained_glass_window",
		() -> BlockEntityType.Builder.of(BE::new, BLOC.get()).build(null));
	public static final DeferredItem<Objet> OBJET = AirainMod.ITEMS.register("stained_glass_window", () -> new Objet(new Item.Properties().stacksTo(16)));

	public static final DeferredBlock<Table> TABLE = AirainMod.BLOCKS.register("glaziers_table", () -> new Table(BlockBehaviour.Properties.of()
		.mapColor(MapColor.COLOR_BROWN).strength(2.5f, 3f).sound(SoundType.WOOD).noOcclusion().lightLevel(s -> 7)));
	@SuppressWarnings("DataFlowIssue")
	public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<TableBE>> TABLE_BE = AirainMod.BLOCK_ENTITIES.register("glaziers_table",
		() -> BlockEntityType.Builder.of(TableBE::new, TABLE.get()).build(null));
	public static final DeferredHolder<MenuType<?>, MenuType<VitrierMenu>> MENU = AirainMod.MENUS.register("glaziers_table",
		() -> IMenuTypeExtension.create(VitrierMenu::new));

	public static void charger() {
		AirainMod.ITEMS.register("glaziers_table", () -> new BlockItem(TABLE.get(), new Item.Properties()));
	}

	public static CompoundTag dessin(ItemStack s) {
		CustomData d = s.get(DataComponents.CUSTOM_DATA);
		return d == null ? null : d.copyTag().contains(CLE) ? d.copyTag().getCompound(CLE) : null;
	}
	public static ItemStack objet(CompoundTag dessin) {
		ItemStack s = new ItemStack(OBJET.get());
		CompoundTag t = new CompoundTag(); t.put(CLE, VitrailDessin.borne(dessin));
		s.set(DataComponents.CUSTOM_DATA, CustomData.of(t));
		return s;
	}

	// ------------------------------------------------------------------ l'objet : se pose sur toute la baie
	public static class Objet extends Item {
		public Objet(Properties p) { super(p); }
		@Override
		public InteractionResult useOn(UseOnContext c) {
			CompoundTag d = dessin(c.getItemInHand());
			Player j = c.getPlayer();
			if (d == null || j == null) return InteractionResult.PASS;
			Level l = c.getLevel();
			Direction vue = j.getDirection(), droite = vue.getClockWise();
			int w = VitrailDessin.largeur(d), h = VitrailDessin.hauteur(d);
			BlockPos o = c.getClickedPos().relative(c.getClickedFace());
			BlockPlaceContext pc = new BlockPlaceContext(c);
			// toute la baie doit être libre : le coin bas gauche est la case visée
			for (int i = 0; i < w; i++)
				for (int k = 0; k < h; k++) {
					BlockPos p = o.relative(droite, i).above(k);
					if (!l.getBlockState(p).canBeReplaced(pc) || !l.isInWorldBounds(p)) {
						if (!l.isClientSide) j.displayClientMessage(Component.translatable("airain.vitrail.place", w, h).withStyle(ChatFormatting.RED), true);
						return InteractionResult.FAIL;
					}
				}
			if (!l.isClientSide) {
				for (int i = 0; i < w; i++)
					for (int k = 0; k < h; k++) {
						BlockPos p = o.relative(droite, i).above(k);
						l.setBlock(p, BLOC.get().defaultBlockState().setValue(FACING, vue), 2);
						if (l.getBlockEntity(p) instanceof BE be) be.regler(d, i, k);
					}
				for (int i = 0; i < w; i++) for (int k = 0; k < h; k++) l.blockUpdated(o.relative(droite, i).above(k), BLOC.get());
				l.playSound(null, o, SoundEvents.GLASS_PLACE, SoundSource.BLOCKS, 1f, 0.9f);
				if (!j.isCreative()) c.getItemInHand().shrink(1);
			}
			return InteractionResult.sidedSuccess(l.isClientSide);
		}
		@Override
		public void appendHoverText(ItemStack s, TooltipContext c, List<Component> l, TooltipFlag f) {
			CompoundTag d = dessin(s);
			if (d == null) { l.add(Component.translatable("airain.vitrail.vierge").withStyle(ChatFormatting.GRAY)); return; }
			l.add(Component.translatable("airain.vitrail.taille", VitrailDessin.largeur(d), VitrailDessin.hauteur(d)).withStyle(ChatFormatting.GOLD));
			int sc = d.getInt("scene");
			l.add((sc >= 0 ? Component.translatable("airain.vitrail.scene." + VitrailDessin.SCENES[sc])
				: Component.translatable("airain.vitrail.couches", d.getIntArray("couches").length / 2)).withStyle(ChatFormatting.GRAY));
		}
	}

	// ------------------------------------------------------------------ un bloc de la baie (dessiné par son entité)
	public static class Bloc extends BaseEntityBlock {
		public static final MapCodec<Bloc> CODEC = simpleCodec(Bloc::new);
		private static final VoxelShape Z = Block.box(0, 0, 7, 16, 16, 9), X = Block.box(7, 0, 0, 9, 16, 16);
		private static boolean retrait;   // pendant qu'on retire la baie : pas de nouvel objet ni de récursion
		public Bloc(Properties p) { super(p); registerDefaultState(defaultBlockState().setValue(FACING, Direction.NORTH)); }
		@Override protected MapCodec<? extends BaseEntityBlock> codec() { return CODEC; }
		@Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(FACING); }
		@Override protected RenderShape getRenderShape(BlockState s) { return RenderShape.ENTITYBLOCK_ANIMATED; }
		@Override public BlockEntity newBlockEntity(BlockPos p, BlockState s) { return new BE(p, s); }
		@Override protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) { return s.getValue(FACING).getAxis() == Direction.Axis.Z ? Z : X; }
		@Override protected boolean propagatesSkylightDown(BlockState s, BlockGetter l, BlockPos p) { return true; }
		@Override
		public ItemStack getCloneItemStack(net.minecraft.world.level.LevelReader l, BlockPos p, BlockState s) {
			return l.getBlockEntity(p) instanceof BE be && be.dessin != null ? objet(be.dessin) : new ItemStack(OBJET.get());
		}
		@Override
		public BlockState playerWillDestroy(Level l, BlockPos p, BlockState s, Player j) {
			if (!l.isClientSide && j.isCreative() && l.getBlockEntity(p) instanceof BE be) be.sansObjet = true;
			return super.playerWillDestroy(l, p, s, j);
		}
		@Override
		protected void onRemove(BlockState s, Level l, BlockPos p, BlockState n, boolean deplace) {
			if (!s.is(n.getBlock()) && !retrait && l.getBlockEntity(p) instanceof BE be && be.dessin != null) {
				retrait = true;
				try {
					Direction droite = s.getValue(FACING).getClockWise();
					BlockPos o = p.relative(droite, -be.i).below(be.k);
					int w = VitrailDessin.largeur(be.dessin), h = VitrailDessin.hauteur(be.dessin);
					for (int i = 0; i < w; i++)
						for (int k = 0; k < h; k++) {
							BlockPos q = o.relative(droite, i).above(k);
							if (!q.equals(p) && l.getBlockState(q).is(this) && l.getBlockEntity(q) instanceof BE autre && autre.i == i && autre.k == k)
								l.setBlock(q, Blocks.AIR.defaultBlockState(), 35);
						}
					if (!be.sansObjet) Containers.dropItemStack(l, p.getX() + .5, p.getY() + .5, p.getZ() + .5, objet(be.dessin));
					l.playSound(null, p, SoundEvents.GLASS_BREAK, SoundSource.BLOCKS, 1f, 1f);
				} finally { retrait = false; }
			}
			super.onRemove(s, l, p, n, deplace);
		}
	}

	public static class BE extends BlockEntity {
		public CompoundTag dessin; public int i, k; boolean sansObjet;
		public BE(BlockPos p, BlockState s) { super(BE_TYPE.get(), p, s); }
		void regler(CompoundTag d, int i, int k) { dessin = VitrailDessin.borne(d); this.i = i; this.k = k; setChanged(); }
		@Override protected void saveAdditional(CompoundTag t, HolderLookup.Provider r) {
			super.saveAdditional(t, r); if (dessin != null) t.put("dessin", dessin); t.putInt("i", i); t.putInt("k", k);
		}
		@Override protected void loadAdditional(CompoundTag t, HolderLookup.Provider r) {
			super.loadAdditional(t, r); dessin = t.contains("dessin") ? t.getCompound("dessin") : null; i = t.getInt("i"); k = t.getInt("k");
		}
		@Override public CompoundTag getUpdateTag(HolderLookup.Provider r) { return saveWithoutMetadata(r); }
		@Override public Packet<ClientGamePacketListener> getUpdatePacket() { return ClientboundBlockEntityDataPacket.create(this); }
		@Override public net.minecraft.world.phys.AABB getRenderBoundingBox() { return new net.minecraft.world.phys.AABB(worldPosition); }
	}

	// ------------------------------------------------------------------ la table du vitrier
	public static class Table extends BaseEntityBlock {
		public static final MapCodec<Table> CODEC = simpleCodec(Table::new);
		private static final VoxelShape FORME = Block.box(0, 0, 0, 16, 15, 16);
		public Table(Properties p) { super(p); registerDefaultState(defaultBlockState().setValue(FACING, Direction.NORTH)); }
		@Override protected MapCodec<? extends BaseEntityBlock> codec() { return CODEC; }
		@Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(FACING); }
		@Override public BlockState getStateForPlacement(BlockPlaceContext c) { return defaultBlockState().setValue(FACING, c.getHorizontalDirection().getOpposite()); }
		@Override protected RenderShape getRenderShape(BlockState s) { return RenderShape.MODEL; }
		@Override public BlockEntity newBlockEntity(BlockPos p, BlockState s) { return new TableBE(p, s); }
		@Override protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) { return FORME; }
		@Override
		protected InteractionResult useWithoutItem(BlockState s, Level l, BlockPos p, Player j, BlockHitResult h) {
			if (!l.isClientSide && j instanceof ServerPlayer sp && l.getBlockEntity(p) instanceof TableBE be)
				sp.openMenu(new SimpleMenuProvider((id, inv, pl) -> new VitrierMenu(id, inv, be.matieres, p), Component.translatable("block.airain.glaziers_table")), buf -> buf.writeBlockPos(p));
			return InteractionResult.sidedSuccess(l.isClientSide);
		}
		@Override
		protected void onRemove(BlockState s, Level l, BlockPos p, BlockState n, boolean deplace) {
			if (!s.is(n.getBlock()) && l.getBlockEntity(p) instanceof TableBE be) Containers.dropContents(l, p, be.matieres);
			super.onRemove(s, l, p, n, deplace);
		}
	}

	/** Les matières posées sur la table (vitres, pépites) y restent entre deux visites. */
	public static class TableBE extends BlockEntity {
		public final SimpleContainer matieres = new SimpleContainer(2) {
			@Override public void setChanged() { super.setChanged(); TableBE.this.setChanged(); }
		};
		public TableBE(BlockPos p, BlockState s) { super(TABLE_BE.get(), p, s); }
		@Override protected void saveAdditional(CompoundTag t, HolderLookup.Provider r) { super.saveAdditional(t, r); t.put("matieres", matieres.createTag(r)); }
		@Override protected void loadAdditional(CompoundTag t, HolderLookup.Provider r) {
			super.loadAdditional(t, r); matieres.clearContent(); matieres.fromTag(t.getList("matieres", 10), r);
		}
	}

	// ------------------------------------------------------------------ dessin choisi à l'écran (client -> serveur)
	public record Choix(CompoundTag dessin) implements CustomPacketPayload {
		public static final Type<Choix> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath("airain", "vitrier_dessin"));
		public static final StreamCodec<FriendlyByteBuf, Choix> CODEC = StreamCodec.composite(ByteBufCodecs.COMPOUND_TAG, Choix::dessin, Choix::new);
		@Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
		public static void traiter(Choix m, IPayloadContext ctx) {
			ctx.enqueueWork(() -> {
				if (ctx.player() instanceof ServerPlayer p && p.containerMenu instanceof VitrierMenu menu && menu.stillValid(p))
					menu.choisir(VitrailDessin.borne(m.dessin()));
			});
		}
	}
}
