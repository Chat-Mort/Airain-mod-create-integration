package fr.chatmort.airain.fonderie;

import com.mojang.serialization.MapCodec;
import fr.chatmort.airain.AirainMod;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.BlockPlaceContext;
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
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;

/**
 * 1.76 : plaque de dédicace. Au mur ; les plaques voisines (même mur) forment une seule plaque de 4 blocs au plus,
 * réglée et dessinée par celle de gauche (vue de face) : deux lignes gravées, finition (neuve, ternie, vieillie, rouge),
 * lettres nues ou émaillées (noir, rouge), filet double, simple ou aucun, rivets aux coins ou non.
 */
public final class Plaque {
	private Plaque() {}

	private static final net.minecraft.world.level.block.state.properties.DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
	public static final int LARGEUR_MAX = 4;

	public static final DeferredBlock<Bloc> BLOC = AirainMod.BLOCKS.register("dedication_plaque", () -> new Bloc(BlockBehaviour.Properties.of()
		.mapColor(MapColor.GOLD).strength(1.5f, 6f).sound(SoundType.COPPER).noOcclusion().noCollission()));
	@SuppressWarnings("DataFlowIssue")
	public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<BE>> BE_TYPE = AirainMod.BLOCK_ENTITIES.register("dedication_plaque",
		() -> BlockEntityType.Builder.of(BE::new, BLOC.get()).build(null));

	public static void charger() { AirainMod.ITEMS.register("dedication_plaque", () -> new BlockItem(BLOC.get(), new Item.Properties())); }

	/** La droite de celui qui regarde la plaque (comme le tableau émaillé). */
	public static Direction droite(Direction face) { return face.getCounterClockWise(); }
	private static boolean pareil(BlockGetter l, BlockPos p, Direction f) {
		BlockState s = l.getBlockState(p);
		return s.is(BLOC.get()) && s.getValue(FACING) == f;
	}
	/** Le bloc de tête du groupe (celui de gauche), par tranches de quatre depuis le bout gauche de la rangée. */
	public static BlockPos tete(BlockGetter l, BlockPos p, BlockState s) {
		Direction f = s.getValue(FACING), g = droite(f).getOpposite();
		int k = 0;
		while (k < 64 && pareil(l, p.relative(g, k + 1), f)) k++;
		return p.relative(g, k % LARGEUR_MAX);
	}
	/** Largeur du groupe dont p est la tête. */
	public static int largeur(BlockGetter l, BlockPos tete, BlockState s) {
		Direction f = s.getValue(FACING), d = droite(f);
		int n = 1;
		while (n < LARGEUR_MAX && pareil(l, tete.relative(d, n), f)) n++;
		return n;
	}
	/** Lettres par ligne selon la largeur. */
	public static int lettres(int nb) { return nb * 9 - 1; }

	public static class Bloc extends BaseEntityBlock {
		public static final MapCodec<Bloc> CODEC = simpleCodec(Bloc::new);
		private static final java.util.Map<Direction, VoxelShape> F = new java.util.EnumMap<>(Direction.class);
		static {
			F.put(Direction.NORTH, Block.box(0, 2, 15, 16, 14, 16)); F.put(Direction.SOUTH, Block.box(0, 2, 0, 16, 14, 1));
			F.put(Direction.WEST, Block.box(15, 2, 0, 16, 14, 16)); F.put(Direction.EAST, Block.box(0, 2, 0, 1, 14, 16));
		}
		public Bloc(Properties p) { super(p); registerDefaultState(defaultBlockState().setValue(FACING, Direction.NORTH)); }
		@Override protected MapCodec<? extends BaseEntityBlock> codec() { return CODEC; }
		@Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(FACING); }
		@Override protected RenderShape getRenderShape(BlockState s) { return RenderShape.MODEL; }
		@Override public BlockEntity newBlockEntity(BlockPos p, BlockState s) { return new BE(p, s); }
		@Override protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) { return F.get(s.getValue(FACING)); }
		@Override
		public BlockState getStateForPlacement(BlockPlaceContext c) {
			Direction f = c.getClickedFace();
			if (!f.getAxis().isHorizontal()) return null;          // seulement au mur
			BlockState s = defaultBlockState().setValue(FACING, f);
			return s.canSurvive(c.getLevel(), c.getClickedPos()) ? s : null;
		}
		@Override
		protected boolean canSurvive(BlockState s, LevelReader l, BlockPos p) {
			Direction d = s.getValue(FACING).getOpposite();
			return l.getBlockState(p.relative(d)).isFaceSturdy(l, p.relative(d), s.getValue(FACING));
		}
		@Override
		protected BlockState updateShape(BlockState s, Direction d, BlockState n, LevelAccessor l, BlockPos p, BlockPos np) {
			return d == s.getValue(FACING).getOpposite() && !s.canSurvive(l, p) ? Blocks.AIR.defaultBlockState() : s;
		}
		@Override
		protected InteractionResult useWithoutItem(BlockState s, Level l, BlockPos p, Player j, BlockHitResult h) {
			if (l.isClientSide) { BlockPos t = tete(l, p, s); PlaqueClient.ouvrir(t, largeur(l, t, s)); }
			return InteractionResult.sidedSuccess(l.isClientSide);
		}
	}

	public static class BE extends BlockEntity {
		public String ligne1 = "", ligne2 = "";
		public int fini, lettres = 1, bord = 2, coins = 1;      // neuve ; émail noir ; filet double ; rivets
		public BE(BlockPos p, BlockState s) { super(BE_TYPE.get(), p, s); }
		public CompoundTag reglages() {
			CompoundTag t = new CompoundTag();
			t.putString("l1", ligne1); t.putString("l2", ligne2);
			t.putInt("fini", fini); t.putInt("lettres", lettres); t.putInt("bord", bord); t.putInt("coins", coins);
			return t;
		}
		void lire(CompoundTag t) {
			ligne1 = coupe(t.getString("l1")); ligne2 = coupe(t.getString("l2"));
			fini = Math.max(0, Math.min(3, t.getInt("fini"))); lettres = Math.max(0, Math.min(2, t.getInt("lettres")));
			bord = Math.max(0, Math.min(2, t.getInt("bord"))); coins = Math.max(0, Math.min(1, t.getInt("coins")));
		}
		private static String coupe(String s) { return s.length() > lettres(LARGEUR_MAX) ? s.substring(0, lettres(LARGEUR_MAX)) : s; }
		@Override protected void saveAdditional(CompoundTag t, HolderLookup.Provider r) { super.saveAdditional(t, r); t.put("plaque", reglages()); }
		@Override protected void loadAdditional(CompoundTag t, HolderLookup.Provider r) {
			super.loadAdditional(t, r);
			if (t.contains("plaque")) lire(t.getCompound("plaque")); else { ligne1 = ""; ligne2 = ""; fini = 0; lettres = 1; bord = 2; coins = 1; }
		}
		@Override public CompoundTag getUpdateTag(HolderLookup.Provider r) { return saveWithoutMetadata(r); }
		@Override public Packet<ClientGamePacketListener> getUpdatePacket() { return ClientboundBlockEntityDataPacket.create(this); }
	}

	/** L'écran envoie les réglages de la tête du groupe (client -> serveur). */
	public record Reglages(BlockPos pos, CompoundTag reglages) implements CustomPacketPayload {
		public static final Type<Reglages> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath("airain", "configurer_plaque"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Reglages> CODEC = StreamCodec.composite(BlockPos.STREAM_CODEC, Reglages::pos,
			ByteBufCodecs.COMPOUND_TAG, Reglages::reglages, Reglages::new);
		@Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
		public static void traiter(Reglages m, IPayloadContext ctx) {
			ctx.enqueueWork(() -> {
				if (!(ctx.player() instanceof ServerPlayer p) || p.distanceToSqr(m.pos().getCenter()) > 32 * 32) return;
				if (!(p.level().getBlockEntity(m.pos()) instanceof BE be)) return;
				be.lire(m.reglages()); be.setChanged();
				p.level().sendBlockUpdated(m.pos(), be.getBlockState(), be.getBlockState(), 3);
			});
		}
	}
}
