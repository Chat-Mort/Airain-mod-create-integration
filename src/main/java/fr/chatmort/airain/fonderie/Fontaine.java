package fr.chatmort.airain.fonderie;

import com.mojang.serialization.MapCodec;
import fr.chatmort.airain.AirainMod;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.registries.DeferredBlock;

/**
 * 1.89 : redessinée en code (FontaineRendu), tout en octogone ; les modèles de blocs sont vides.
 * 1.77 : fontaine d'airain (3 × 3). Posée d'un coup ; le bloc central porte tout le modèle (bassin, colonne, vasque),
 * les huit autres et celui au-dessus du centre ne servent qu'à occuper la place. Clic droit : l'eau coule ou s'arrête.
 * Parties : 0 à 8 au sol (x + 3 z, centre = 4), 9 au-dessus du centre.
 */
public final class Fontaine {
	private Fontaine() {}

	public static final IntegerProperty PART = IntegerProperty.create("part", 0, 9);
	public static final BooleanProperty COULE = BooleanProperty.create("flowing");
	public static final int CENTRE = 4, HAUT = 9;

	public static final DeferredBlock<Bloc> BLOC = AirainMod.BLOCKS.register("airain_fountain", () -> new Bloc(BlockBehaviour.Properties.of()
		.mapColor(MapColor.QUARTZ).strength(2.5f, 6f).sound(SoundType.STONE).noOcclusion().requiresCorrectToolForDrops()));

	public static final net.neoforged.neoforge.registries.DeferredHolder<net.minecraft.world.level.block.entity.BlockEntityType<?>, net.minecraft.world.level.block.entity.BlockEntityType<BE>> BE_TYPE =
		AirainMod.BLOCK_ENTITIES.register("airain_fountain", () -> net.minecraft.world.level.block.entity.BlockEntityType.Builder.of(BE::new, BLOC.get()).build(null));
	/** Bloc-entité du centre : aucune donnée, il sert seulement au rendu. */
	public static class BE extends net.minecraft.world.level.block.entity.BlockEntity {
		public BE(BlockPos p, BlockState s) { super(BE_TYPE.get(), p, s); }
	}

	public static void charger() { AirainMod.ITEMS.register("airain_fountain", () -> new Objet(BLOC.get(), new Item.Properties())); }

	/** Décalage (dx, dy, dz) de la partie par rapport au centre. */
	static int[] decalage(int part) { return part == HAUT ? new int[] {0, 1, 0} : new int[] {part % 3 - 1, 0, part / 3 - 1}; }
	static BlockPos centre(BlockPos p, BlockState s) { int[] d = decalage(s.getValue(PART)); return p.offset(-d[0], -d[1], -d[2]); }

	/** L'objet pose toute la fontaine, centrée sur la case visée. */
	public static class Objet extends BlockItem {
		public Objet(Block b, Properties p) { super(b, p); }
		@Override
		public InteractionResult place(BlockPlaceContext c) {
			Level l = c.getLevel(); BlockPos o = c.getClickedPos();
			for (int part = 0; part <= HAUT; part++) {
				int[] d = decalage(part); BlockPos p = o.offset(d[0], d[1], d[2]);
				if (!l.getBlockState(p).canBeReplaced(c) || !l.isUnobstructed(BLOC.get().defaultBlockState(), p, CollisionContext.empty())) {
					if (c.getPlayer() != null && !l.isClientSide)
						c.getPlayer().displayClientMessage(net.minecraft.network.chat.Component.translatable("airain.fontaine.place"), true);
					return InteractionResult.FAIL;
				}
			}
			if (!l.isClientSide) {
				for (int part = 0; part <= HAUT; part++) {
					int[] d = decalage(part);
					l.setBlock(o.offset(d[0], d[1], d[2]), BLOC.get().defaultBlockState().setValue(PART, part), 3);
				}
				l.playSound(null, o, SoundType.STONE.getPlaceSound(), SoundSource.BLOCKS, 1f, 0.8f);
				if (c.getPlayer() == null || !c.getPlayer().getAbilities().instabuild) c.getItemInHand().shrink(1);
			}
			return InteractionResult.sidedSuccess(l.isClientSide);
		}
	}

	public static class Bloc extends Block implements net.minecraft.world.level.block.EntityBlock {
		public static final MapCodec<Bloc> CODEC = simpleCodec(Bloc::new);
		private static final VoxelShape[] FORMES = new VoxelShape[10];
		static {
			for (int part = 0; part < 9; part++) {
				int dx = part % 3 - 1, dz = part / 3 - 1;
				VoxelShape f = Block.box(0, 0, 0, 16, 2, 16);                       // fond du bassin
				if (dz == -1) f = Shapes.or(f, Block.box(0, 0, 0, 16, 7, 3));       // margelle sur le pourtour
				if (dz == 1) f = Shapes.or(f, Block.box(0, 0, 13, 16, 7, 16));
				if (dx == -1) f = Shapes.or(f, Block.box(0, 0, 0, 3, 7, 16));
				if (dx == 1) f = Shapes.or(f, Block.box(13, 0, 0, 16, 7, 16));
				if (part == CENTRE) f = Shapes.or(f, Block.box(4, 0, 4, 12, 16, 12));
				FORMES[part] = f;
			}
			FORMES[HAUT] = Shapes.or(Block.box(5, 0, 5, 11, 5, 11), Block.box(1, 5, 1, 15, 8.5, 15), Block.box(6.5, 8.5, 6.5, 9.5, 14.5, 9.5));
		}
		public Bloc(Properties p) { super(p); registerDefaultState(defaultBlockState().setValue(PART, CENTRE).setValue(COULE, true)); }
		@Override protected MapCodec<? extends Block> codec() { return CODEC; }
		/** 1.89 : seul le centre porte un bloc-entité, qui dessine toute la fontaine (FontaineRendu). */
		@Override public net.minecraft.world.level.block.entity.BlockEntity newBlockEntity(BlockPos p, BlockState s) { return s.getValue(PART) == CENTRE ? new BE(p, s) : null; }
		@Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(PART, COULE); }
		@Override protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) { return FORMES[s.getValue(PART)]; }

		/** Une partie qui disparaît emporte toute la fontaine. */
		@Override
		protected void onRemove(BlockState s, Level l, BlockPos p, BlockState n, boolean deplace) {
			if (!n.is(this) && !l.isClientSide) {
				BlockPos c = centre(p, s);
				for (int part = 0; part <= HAUT; part++) {
					int[] d = decalage(part); BlockPos q = c.offset(d[0], d[1], d[2]);
					if (!q.equals(p) && l.getBlockState(q).is(this)) l.setBlock(q, Blocks.AIR.defaultBlockState(), 35);
				}
			}
			super.onRemove(s, l, p, n, deplace);
		}
		/** Le butin n'est donné que par le centre (voir la table de butin) ; cassée ailleurs, la fontaine rend quand même son objet. */
		@Override
		public BlockState playerWillDestroy(Level l, BlockPos p, BlockState s, Player j) {
			if (!l.isClientSide && s.getValue(PART) != CENTRE && !j.getAbilities().instabuild && j.hasCorrectToolForDrops(s))
				Block.popResource(l, p, new ItemStack(BLOC.get()));
			return super.playerWillDestroy(l, p, s, j);
		}
		@Override
		protected InteractionResult useWithoutItem(BlockState s, Level l, BlockPos p, Player j, BlockHitResult h) {
			if (!l.isClientSide) {
				BlockPos c = centre(p, s);
				if (!l.getBlockState(c).is(this)) return InteractionResult.PASS;   // revue 1.81 : centre absent (fontaine abîmée)
				boolean v = !l.getBlockState(c).getValue(COULE);
				for (int part = 0; part <= HAUT; part++) {
					int[] d = decalage(part); BlockPos q = c.offset(d[0], d[1], d[2]);
					BlockState e = l.getBlockState(q);
					if (e.is(this)) l.setBlock(q, e.setValue(COULE, v), 3);
				}
				l.playSound(null, c, v ? SoundEvents.BUCKET_EMPTY : SoundEvents.BUCKET_FILL, SoundSource.BLOCKS, 0.6f, 1f);
			}
			return InteractionResult.sidedSuccess(l.isClientSide);
		}
		/** Côté client : éclaboussures au pied des jets et des rideaux d'eau, murmure de l'eau de temps en temps. */
		@Override
		public void animateTick(BlockState s, Level l, BlockPos p, RandomSource r) {
			if (s.getValue(PART) != CENTRE || !s.getValue(COULE)) return;
			double cx = p.getX() + 0.5, cz = p.getZ() + 0.5, y = p.getY() + 6 / 16.0;
			for (int i = 0; i < 3; i++) {
				double a = r.nextDouble() * Math.PI * 2, d = r.nextBoolean() ? 0.6 : 0.95;
				l.addParticle(ParticleTypes.SPLASH, cx + Math.cos(a) * d, y, cz + Math.sin(a) * d, 0, 0.05, 0);
			}
			if (r.nextInt(3) == 0) {
				double a = (r.nextInt(8) * 45 + 22.5) * Math.PI / 180;
				l.addParticle(ParticleTypes.FALLING_WATER, cx + Math.sin(a) * 0.6, p.getY() + 1.45, cz + Math.cos(a) * 0.6, 0, 0, 0);
			}
			if (r.nextInt(40) == 0) l.playLocalSound(cx, y, cz, SoundEvents.WATER_AMBIENT, SoundSource.BLOCKS, 0.35f, 0.9f + r.nextFloat() * 0.2f, false);
		}
		@Override public boolean propagatesSkylightDown(BlockState s, BlockGetter l, BlockPos p) { return true; }
		@Override protected float getShadeBrightness(BlockState s, BlockGetter l, BlockPos p) { return 1f; }
	}

}
