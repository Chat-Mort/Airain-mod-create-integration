package fr.chatmort.airain.fonderie;

import com.mojang.serialization.MapCodec;
import fr.chatmort.airain.AirainMod;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.registries.DeferredBlock;

/** 1.77 : bustes de l'Empereur et de la Grande Prêtresse (en armure finale), piédestal de marbre pour les poser. */
public final class Statuaire {
	private Statuaire() {}

	public static final DeferredBlock<Deco> BUSTE_EMPEREUR = AirainMod.BLOCKS.register("emperor_bust", () -> new Deco(props(), Block.box(1, 0, 1, 15, 16, 15)));
	public static final DeferredBlock<Deco> BUSTE_PRETRESSE = AirainMod.BLOCKS.register("priestess_bust", () -> new Deco(props(), Block.box(1, 0, 1, 15, 16, 15)));
	public static final DeferredBlock<Deco> PIEDESTAL = AirainMod.BLOCKS.register("marble_pedestal", () -> new Deco(props(), Block.box(0, 0, 0, 16, 16, 16)));

	private static BlockBehaviour.Properties props() {
		return BlockBehaviour.Properties.of().mapColor(MapColor.QUARTZ).strength(2f, 6f).sound(SoundType.STONE).noOcclusion().requiresCorrectToolForDrops();
	}
	public static void charger() {
		AirainMod.ITEMS.register("emperor_bust", () -> new BlockItem(BUSTE_EMPEREUR.get(), new Item.Properties()));
		AirainMod.ITEMS.register("priestess_bust", () -> new BlockItem(BUSTE_PRETRESSE.get(), new Item.Properties()));
		AirainMod.ITEMS.register("marble_pedestal", () -> new BlockItem(PIEDESTAL.get(), new Item.Properties()));
	}

	/** Bloc de décor orienté : regarde le joueur qui le pose. */
	public static class Deco extends HorizontalDirectionalBlock {
		private final VoxelShape forme;
		public static final MapCodec<Deco> CODEC = simpleCodec(p -> new Deco(p, Block.box(0, 0, 0, 16, 16, 16)));
		public Deco(Properties p, VoxelShape forme) { super(p); this.forme = forme; registerDefaultState(defaultBlockState().setValue(FACING, Direction.NORTH)); }
		@Override protected MapCodec<? extends HorizontalDirectionalBlock> codec() { return CODEC; }
		@Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(FACING); }
		@Override public BlockState getStateForPlacement(BlockPlaceContext c) { return defaultBlockState().setValue(FACING, c.getHorizontalDirection().getOpposite()); }
		@Override protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) { return forme; }
	}
}
