package fr.chatmort.airain.plans;

import com.mojang.serialization.MapCodec;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;

/** Le cœur d'une machine des plans impériaux (orienté comme le joueur qui le pose, face vers lui). */
public class CoeurBlock extends BaseEntityBlock {
	public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
	public final Machine machine;

	public CoeurBlock(Machine m, Properties p) {
		super(p);
		this.machine = m;
		registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
	}

	@Override protected MapCodec<? extends BaseEntityBlock> codec() { return simpleCodec(p -> new CoeurBlock(machine, p)); }
	@Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(FACING); }
	@Override protected RenderShape getRenderShape(BlockState s) { return RenderShape.MODEL; }
	@Override public BlockState getStateForPlacement(BlockPlaceContext c) { return defaultBlockState().setValue(FACING, c.getHorizontalDirection().getOpposite()); }
	@Override protected BlockState rotate(BlockState s, Rotation r) { return s.setValue(FACING, r.rotate(s.getValue(FACING))); }
	@Override protected BlockState mirror(BlockState s, Mirror m) { return s.rotate(m.getRotation(s.getValue(FACING))); }

	@Override
	public BlockEntity newBlockEntity(BlockPos pos, BlockState st) { return Plans.nouveau(machine, pos, st); }

	@Override
	public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level l, BlockState s, BlockEntityType<T> type) {
		return l.isClientSide ? null : (lv, p, st, be) -> { if (be instanceof CoeurBE c) c.tickServeur(); };
	}

	@Override
	protected InteractionResult useWithoutItem(BlockState s, Level l, BlockPos p, Player j, BlockHitResult h) {
		if (!l.isClientSide && l.getBlockEntity(p) instanceof CoeurBE c) {
			if (j.isShiftKeyDown() && c instanceof ForgeBE f) f.changerConsigne(j);
			else if (j.isShiftKeyDown() && c instanceof TriageBE t) t.retirerFiche(j);
			else c.afficher(j);
		}
		return InteractionResult.sidedSuccess(l.isClientSide);
	}

	/** Gare de triage : un filtre de Create renommé, glissé dans le tableau d'aiguillage, devient une fiche. */
	@Override
	protected ItemInteractionResult useItemOn(ItemStack st, BlockState s, Level l, BlockPos p, Player j, InteractionHand main, BlockHitResult h) {
		if (st.getItem() instanceof com.simibubi.create.content.logistics.filter.FilterItem && l.getBlockEntity(p) instanceof TriageBE t) {
			if (!l.isClientSide) t.ajouterFiche(j, st);
			return ItemInteractionResult.sidedSuccess(l.isClientSide);
		}
		return super.useItemOn(st, s, l, p, j, main, h);
	}

	@Override
	protected void onRemove(BlockState s, Level l, BlockPos p, BlockState n, boolean deplace) {
		if (!s.is(n.getBlock()) && l.getBlockEntity(p) instanceof CoeurBE c)
			for (ItemStack st : c.contenu()) Containers.dropItemStack(l, p.getX() + .5, p.getY() + .5, p.getZ() + .5, st);
		super.onRemove(s, l, p, n, deplace);
	}
}
