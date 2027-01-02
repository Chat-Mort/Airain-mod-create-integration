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
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.util.RandomSource;
import fr.chatmort.airain.effets.Effets;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;

/** Le cœur d'une machine des plans impériaux (orienté comme le joueur qui le pose, face vers lui). */
public class CoeurBlock extends BaseEntityBlock {
	public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
	/** 2.0 : la machine travaille (fenêtre animée et lumineuse, particules). */
	public static final BooleanProperty LIT = BlockStateProperties.LIT;
	/** 2.0 : montée en régime (0 froid à 3 plein régime) ; la lumière et les particules suivent. */
	public static final net.minecraft.world.level.block.state.properties.IntegerProperty CHAUFFE = net.minecraft.world.level.block.state.properties.IntegerProperty.create("chauffe", 0, 3);
	public final Machine machine;

	public CoeurBlock(Machine m, Properties p) {
		super(p);
		this.machine = m;
		registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(LIT, false).setValue(CHAUFFE, 0));
	}

	@Override protected MapCodec<? extends BaseEntityBlock> codec() { return simpleCodec(p -> new CoeurBlock(machine, p)); }
	@Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(FACING, LIT, CHAUFFE); }
	@Override protected RenderShape getRenderShape(BlockState s) { return RenderShape.MODEL; }
	@Override public BlockState getStateForPlacement(BlockPlaceContext c) { return defaultBlockState().setValue(FACING, c.getHorizontalDirection().getOpposite()); }
	@Override protected BlockState rotate(BlockState s, Rotation r) { return s.setValue(FACING, r.rotate(s.getValue(FACING))); }
	@Override protected BlockState mirror(BlockState s, Mirror m) { return s.rotate(m.getRotation(s.getValue(FACING))); }

	/** 2.0 : la machine en marche le montre devant sa fenêtre, chacune à sa façon. */
	@Override
	public void animateTick(BlockState s, Level l, BlockPos p, RandomSource r) {
		if (!s.getValue(LIT) || r.nextInt(3) >= s.getValue(CHAUFFE)) return;   // 2.0 : plus la machine est chaude, plus ça crache
		Direction f = s.getValue(FACING);
		double x = p.getX() + 0.5 + f.getStepX() * 0.52, y = p.getY() + 0.5, z = p.getZ() + 0.5 + f.getStepZ() * 0.52;
		double ox = f.getStepZ() * (r.nextDouble() - 0.5) * 0.45, oz = f.getStepX() * (r.nextDouble() - 0.5) * 0.45;
		double vx = f.getStepX() * 0.04, vz = f.getStepZ() * 0.04;
		switch (machine) {
			case FORGE -> {
				for (int i = 0; i < 2; i++)
					l.addParticle(Effets.ETINCELLE.get(), x + ox, y + (r.nextDouble() - 0.5) * 0.4, z + oz, vx + (r.nextDouble() - 0.5) * 0.06, 0.08 + r.nextDouble() * 0.06, vz + (r.nextDouble() - 0.5) * 0.06);
				if (r.nextInt(3) == 0) l.addParticle(Effets.VAPEUR.get(), p.getX() + 0.5, p.getY() + 1.05, p.getZ() + 0.5, 0, 0.03, 0);
			}
			case LAVOIR -> {
				for (int i = 0; i < 2; i++) l.addParticle(Effets.BULLE.get(), x + ox, y - 0.3, z + oz, vx * 0.5, 0.02, vz * 0.5);
				if (r.nextInt(4) == 0) l.addParticle(ParticleTypes.SPLASH, x + ox, y - 0.4, z + oz, 0, 0, 0);
			}
			case PRESSE -> {
				if (r.nextInt(3) == 0) for (int i = 0; i < 6; i++)
					l.addParticle(Effets.ETINCELLE.get(), x, y, z, vx * 3 + (r.nextDouble() - 0.5) * 0.25, 0.05 + r.nextDouble() * 0.12, vz * 3 + (r.nextDouble() - 0.5) * 0.25);
			}
			case RAFFINERIE -> {
				if (r.nextInt(2) == 0) l.addParticle(Effets.VAPEUR.get(), p.getX() + 0.5 + (r.nextDouble() - 0.5) * 0.4, p.getY() + 1.05, p.getZ() + 0.5 + (r.nextDouble() - 0.5) * 0.4, 0, 0.05, 0);
				if (r.nextInt(5) == 0) l.addParticle(ParticleTypes.DRIPPING_HONEY, x + ox, y - 0.45, z + oz, 0, 0, 0);
			}
			case TRIAGE -> {
				if (r.nextInt(6) == 0) l.addParticle(fr.chatmort.airain.effets.Effets.COPEAU.get(), x + ox, y + (r.nextDouble() - 0.5) * 0.5, z + oz, vx * 2, 0.02, vz * 2);
			}
		}
	}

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
