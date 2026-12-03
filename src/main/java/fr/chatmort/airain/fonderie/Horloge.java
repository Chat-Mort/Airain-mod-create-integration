package fr.chatmort.airain.fonderie;

import com.mojang.serialization.MapCodec;
import fr.chatmort.airain.AirainMod;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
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
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;

/**
 * 1.76 : horloge de gare suspendue (deux cadrans). Accrochée sous un bloc ; les aiguilles suivent l'heure du jeu
 * (dessinées par l'entité) ; un comparateur lit l'heure affichée, de 1 à 12.
 */
public final class Horloge {
	private Horloge() {}

	private static final net.minecraft.world.level.block.state.properties.DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;

	public static final DeferredBlock<Gare> BLOC = AirainMod.BLOCKS.register("station_clock", () -> new Gare(BlockBehaviour.Properties.of()
		.mapColor(MapColor.GOLD).strength(2f, 6f).sound(SoundType.COPPER).noOcclusion().requiresCorrectToolForDrops()));
	@SuppressWarnings("DataFlowIssue")
	public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<BE>> BE_TYPE = AirainMod.BLOCK_ENTITIES.register("station_clock",
		() -> BlockEntityType.Builder.of(BE::new, BLOC.get()).build(null));

	public static void charger() { AirainMod.ITEMS.register("station_clock", () -> new BlockItem(BLOC.get(), new Item.Properties())); }

	/** Heure du jeu (0 h = minuit) : le jour commence à 6 h. */
	public static double heures(long jour) { return ((jour % 24000L) / 1000.0 + 6) % 24; }
	/** Heure lue sur le cadran, de 1 à 12. */
	public static int cadran(Level l) { return cadran(heures(l.getDayTime())); }
	public static int cadran(double heures) { int h = (int) heures % 12; return h == 0 ? 12 : h; }

	public static class Gare extends BaseEntityBlock {
		public static final MapCodec<Gare> CODEC = simpleCodec(Gare::new);
		// tambour au centre, tige jusqu'au plafond
		private static final VoxelShape NS = Shapes.or(Block.box(1.6, 0.6, 5.8, 14.4, 13.4, 10.2), Block.box(5, 13, 5, 11, 16, 11));
		private static final VoxelShape EO = Shapes.or(Block.box(5.8, 0.6, 1.6, 10.2, 13.4, 14.4), Block.box(5, 13, 5, 11, 16, 11));
		public Gare(Properties p) { super(p); registerDefaultState(defaultBlockState().setValue(FACING, Direction.NORTH)); }
		@Override protected MapCodec<? extends BaseEntityBlock> codec() { return CODEC; }
		@Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(FACING); }
		@Override protected RenderShape getRenderShape(BlockState s) { return RenderShape.MODEL; }
		@Override public BlockEntity newBlockEntity(BlockPos p, BlockState s) { return new BE(p, s); }
		@Override protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) {
			return s.getValue(FACING).getAxis() == Direction.Axis.Z ? NS : EO;
		}
		@Override
		public BlockState getStateForPlacement(BlockPlaceContext c) {
			BlockState s = defaultBlockState().setValue(FACING, c.getHorizontalDirection().getOpposite());
			return s.canSurvive(c.getLevel(), c.getClickedPos()) ? s : null;
		}
		// suspendue : il lui faut un appui sous le bloc du dessus (comme une lanterne accrochée)
		@Override
		protected boolean canSurvive(BlockState s, LevelReader l, BlockPos p) { return Block.canSupportCenter(l, p.above(), Direction.DOWN); }
		@Override
		protected BlockState updateShape(BlockState s, Direction d, BlockState n, LevelAccessor l, BlockPos p, BlockPos np) {
			return d == Direction.UP && !s.canSurvive(l, p) ? Blocks.AIR.defaultBlockState() : s;
		}
		@Override protected boolean hasAnalogOutputSignal(BlockState s) { return true; }
		// une horloge figée donne toujours la même heure au comparateur
		@Override protected int getAnalogOutputSignal(BlockState s, Level l, BlockPos p) {
			return l.getBlockEntity(p) instanceof BE be && be.figee >= 0 ? cadran(be.figee) : cadran(l);
		}
		@Override
		public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level l, BlockState s, BlockEntityType<T> t) {
			return l.isClientSide ? null : createTickerHelper(t, BE_TYPE.get(), (lv, p, st, be) -> be.tick());
		}
	}

	public static class BE extends BlockEntity {
		private int derniere = -1;
		/** 1.85 : heure figée (en heures, 4.2 = 4 h 12), -1 si l'horloge marche. Posée par les gabarits de la cité et des gares. */
		public double figee = -1;
		public BE(BlockPos p, BlockState s) { super(BE_TYPE.get(), p, s); }

		// l'heure figée est gardée avec le bloc et envoyée au client pour le dessin des aiguilles
		@Override
		protected void saveAdditional(net.minecraft.nbt.CompoundTag t, net.minecraft.core.HolderLookup.Provider r) {
			super.saveAdditional(t, r);
			if (figee >= 0) t.putDouble("Figee", figee);
		}
		@Override
		protected void loadAdditional(net.minecraft.nbt.CompoundTag t, net.minecraft.core.HolderLookup.Provider r) {
			super.loadAdditional(t, r);
			figee = t.contains("Figee") ? t.getDouble("Figee") : -1;
		}
		@Override
		public net.minecraft.nbt.CompoundTag getUpdateTag(net.minecraft.core.HolderLookup.Provider r) { return saveWithoutMetadata(r); }
		@Override
		public net.minecraft.network.protocol.Packet<net.minecraft.network.protocol.game.ClientGamePacketListener> getUpdatePacket() {
			return net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket.create(this);
		}
		/** Toutes les secondes : le comparateur est prévenu quand l'heure du cadran change. */
		void tick() {
			if (level == null || level.getGameTime() % 20 != 0 || figee >= 0) return;
			int h = cadran(level);
			if (h != derniere) { derniere = h; level.updateNeighbourForOutputSignal(worldPosition, getBlockState().getBlock()); }
		}
	}
}
