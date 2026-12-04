package fr.chatmort.airain.fonderie;

import java.util.Optional;

import com.mojang.serialization.MapCodec;

import fr.chatmort.airain.AirainMod;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.RandomizableContainer;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;
import net.minecraft.world.level.storage.loot.LootTable;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * 1.88 : giga-structure « la Roue relevée » (à part du rouage géant, qui reste tel quel). Une roue du Cœur de 260 blocs,
 * tombée pendant son transport, que l'Empire avait commencé à relever : deux tours en treillis de 320 blocs, une double
 * poutre de levage, deux chariots (un câble tendu jusqu'à la jante, un câble rompu qui pend), la cabine du grutier en haut
 * de la tour est, un mât d'ascenseur et une échelle dans la tour ouest, et le camp de chantier abandonné au jour 412.
 * La structure est posée en diagonale : c'est la seule façon de tenir 330 blocs de long dans la portée d'une structure
 * (environ 135 blocs du centre sur X et sur Z). Maquette : outils/lot34/portique.py (branche sauvegarde).
 */
public final class RoueRelevee {
	private RoueRelevee() {}

	// ------------------------------------------------------------------ dimensions (maquette validée, en blocs)
	static final int R_JANTE_IN = 94, R_JANTE = 112, R_TETE = 130, DENTS = 36;
	static final int R_MOYEU = 26, R_ALESAGE = 10, EP_JANTE = 12, EP_MOYEU = 20, EP_BRAS = 8, BRAS = 6;
	/** Hauteur du centre de la roue au-dessus du sol (58 % du rayon) ; hauteur des tours ; demi-écart des tours. */
	static final int CENTRE = 75, H_TOUR = 320, ECART = 156;
	/** Demi-côté des tours en bas et en haut ; une ceinture tous les PAS blocs. */
	static final double DEMI_BAS = 14, DEMI_HAUT = 7;
	static final int PAS = 16;
	/** Portée maximale autour du centre, sur X et sur Z (les chunks plus loin ne reçoivent pas la structure). */
	static final int PORTEE = 134;
	static final int VIDE = 0, DENT = 1, JANTE = 2, CORDON = 3, BRAS_ = 4, MOYEU = 5, BOULON = 6, AXE = 7, CREUX = 8;
	/** Le camp, dans le repère (a le long de la roue, b en travers, du côté opposé au sillon) : 4 baraques puis 2 treuils. */
	static final int[][] CAMP = {{-96, 42}, {-70, 62}, {84, 46}, {108, 30}, {-126, 26}, {126, 26}};

	// ------------------------------------------------------------------ enregistrement
	public static final DeferredRegister<StructureType<?>> TYPES = DeferredRegister.create(Registries.STRUCTURE_TYPE, AirainMod.ID);
	public static final DeferredRegister<StructurePieceType> PIECES = DeferredRegister.create(Registries.STRUCTURE_PIECE, AirainMod.ID);
	public static final DeferredHolder<StructureType<?>, StructureType<Roue>> TYPE = TYPES.register("raised_wheel", () -> () -> Roue.CODEC);
	public static final DeferredHolder<StructurePieceType, StructurePieceType> PIECE = PIECES.register("raised_wheel",
		() -> (StructurePieceType.ContextlessType) Piece::new);

	public static void charger(IEventBus bus) { TYPES.register(bus); PIECES.register(bus); }

	static final ResourceKey<LootTable> BUTIN_MOYEU = ResourceKey.create(Registries.LOOT_TABLE, ResourceLocation.fromNamespaceAndPath("kubejs", "chests/rouage_moyeu"));
	static final ResourceKey<LootTable> BUTIN_CABINE = ResourceKey.create(Registries.LOOT_TABLE, ResourceLocation.fromNamespaceAndPath("kubejs", "chests/roue_cabine"));
	static final ResourceKey<LootTable> BUTIN_CAMP = ResourceKey.create(Registries.LOOT_TABLE, ResourceLocation.fromNamespaceAndPath("kubejs", "chests/roue_camp"));

	// ------------------------------------------------------------------ orientation tirée de la graine (même calcul à la pose et au chargement)
	/** Quart de tour (0..3) de la diagonale ; sens de l'inclinaison ; côté du câble tendu. */
	static int quart(long g) { return (int) ((g >>> 3) & 3); }
	static int sensIncl(long g) { return ((g >>> 7) & 1) == 0 ? 1 : -1; }
	static int coteTendu(long g) { return ((g >>> 9) & 1) == 0 ? 1 : -1; }
	static double cosT(long g) { return Math.cos(Math.PI / 4 + quart(g) * Math.PI / 2); }
	static double sinT(long g) { return Math.sin(Math.PI / 4 + quart(g) * Math.PI / 2); }
	/** Point (a, b) du repère de la roue -> colonne du monde. */
	static int mx(BlockPos c, long g, double a, double b) { return (int) Math.floor(c.getX() + .5 + a * cosT(g) - b * sinT(g)); }
	static int mz(BlockPos c, long g, double a, double b) { return (int) Math.floor(c.getZ() + .5 + a * sinT(g) + b * cosT(g)); }

	// ------------------------------------------------------------------ la structure : choisit l'endroit et relève les hauteurs du sol
	public static class Roue extends Structure {
		public static final MapCodec<Roue> CODEC = simpleCodec(Roue::new);
		public Roue(StructureSettings s) { super(s); }

		@Override
		protected Optional<GenerationStub> findGenerationPoint(GenerationContext ctx) {
			ChunkPos c = ctx.chunkPos();
			BlockPos c0 = new BlockPos(c.getMiddleBlockX(), 0, c.getMiddleBlockZ());
			long graine = ctx.random().nextLong();
			ChunkGenerator g = ctx.chunkGenerator();
			int sb = sensIncl(graine);
			// relief le long de la roue : 9 points ; sol = moyenne, le plus bas compte double
			int bas = Integer.MAX_VALUE, haut = Integer.MIN_VALUE, somme = 0;
			for (int k = -4; k <= 4; k++) {
				int h = sol(ctx, mx(c0, graine, k * 26, 0), mz(c0, graine, k * 26, 0));
				if (h == Integer.MIN_VALUE) return Optional.empty();
				bas = Math.min(bas, h); haut = Math.max(haut, h); somme += h;
			}
			int sol = (somme + bas) / 10;
			if (sol <= g.getSeaLevel() || haut - bas > 30) return Optional.empty();
			// le haut de la cabine du grutier doit rester sous la limite de construction
			if (sol + H_TOUR + 14 > ctx.heightAccessor().getMaxBuildHeight() - 2) return Optional.empty();
			// pied de chaque tour : pas dans l'eau, pas trop loin du sol de la roue
			int[] solT = new int[2];
			for (int t = 0; t < 2; t++) {
				int a = t == 0 ? -ECART : ECART;
				solT[t] = sol(ctx, mx(c0, graine, a, 0), mz(c0, graine, a, 0));
				if (solT[t] == Integer.MIN_VALUE || Math.abs(solT[t] - sol) > 40) return Optional.empty();
			}
			// le camp : une baraque trop haute, trop basse ou dans l'eau n'est pas posée
			int[] solC = new int[CAMP.length];
			for (int k = 0; k < CAMP.length; k++) {
				int h = sol(ctx, mx(c0, graine, CAMP[k][0], CAMP[k][1] * sb), mz(c0, graine, CAMP[k][0], CAMP[k][1] * sb));
				solC[k] = h == Integer.MIN_VALUE || Math.abs(h - sol) > 24 ? Integer.MIN_VALUE : h;
			}
			BlockPos p = new BlockPos(c0.getX(), sol, c0.getZ());
			return Optional.of(new GenerationStub(p, b -> b.addPiece(new Piece(p, graine, solT, solC))));
		}

		/** Hauteur du sol (bloc au-dessus du dernier plein) ; MIN_VALUE si c'est de l'eau. */
		static int sol(GenerationContext ctx, int x, int z) {
			ChunkGenerator g = ctx.chunkGenerator();
			int h = g.getFirstOccupiedHeight(x, z, Heightmap.Types.WORLD_SURFACE_WG, ctx.heightAccessor(), ctx.randomState());
			if (h - g.getFirstOccupiedHeight(x, z, Heightmap.Types.OCEAN_FLOOR_WG, ctx.heightAccessor(), ctx.randomState()) > 2) return Integer.MIN_VALUE;
			return h;
		}

		@Override public StructureType<?> type() { return TYPE.get(); }
	}

	// ------------------------------------------------------------------ la pièce : toute la structure, posée chunk par chunk
	public static class Piece extends StructurePiece {
		final BlockPos centre;      // au sol, au milieu de la roue
		final long graine;
		final int[] solT, solC;     // sol au pied des deux tours (a < 0 puis a > 0) et des éléments du camp
		final double ct, st;        // la diagonale
		final int sb, sT;           // côté du camp (et de l'inclinaison) ; côté du câble tendu
		final double incl, ca, sa;  // inclinaison hors du plan
		final double phi, cf, sf;   // rotation dans le plan : le côté du câble tendu est soulevé
		final int cy, haut;         // centre de la roue ; dessous de la poutre (haut des tours)
		final boolean[] dentCassee = new boolean[DENTS];
		final RouageGeant.Bruit usure, patine;
		final double[][] boulons;
		final int[] tx = new int[2], tz = new int[2];   // centre des tours dans le monde
		final double aTendu, aRompu;                      // chariots, le long de la poutre

		Piece(BlockPos centre, long graine, int[] solT, int[] solC) {
			super(PIECE.get(), 0, boite(centre, solT));
			this.centre = centre; this.graine = graine; this.solT = solT; this.solC = solC;
			ct = cosT(graine); st = sinT(graine); sb = sensIncl(graine); sT = coteTendu(graine);
			RandomSource r = RandomSource.create(graine);
			incl = Math.toRadians(9) * sb; ca = Math.cos(incl); sa = Math.sin(incl);
			phi = Math.toRadians(6) * sT; cf = Math.cos(phi); sf = Math.sin(phi);
			cy = centre.getY() + CENTRE; haut = centre.getY() + H_TOUR;
			for (int k = 5; k > 0; k--) dentCassee[r.nextInt(DENTS)] = true;
			usure = new RouageGeant.Bruit(graine * 31 + 7); patine = new RouageGeant.Bruit(graine * 17 + 3);
			boulons = new double[12 + DENTS][];
			for (int k = 0; k < 12; k++) { double a = k * 2 * Math.PI / 12; boulons[k] = new double[] {Math.round(Math.cos(a) * 20), Math.round(Math.sin(a) * 20)}; }
			for (int k = 0; k < DENTS; k++) {
				double a = (k + .5) * 2 * Math.PI / DENTS;
				boulons[12 + k] = new double[] {Math.round(Math.cos(a) * (R_JANTE - 9)), Math.round(Math.sin(a) * (R_JANTE - 9))};
			}
			for (int t = 0; t < 2; t++) { tx[t] = mx(centre, graine, t == 0 ? -ECART : ECART, 0); tz[t] = mz(centre, graine, t == 0 ? -ECART : ECART, 0); }
			aTendu = 68 * sT; aRompu = -60 * sT;
		}

		Piece(CompoundTag t) {
			this(BlockPos.of(t.getLong("centre")), t.getLong("graine"), t.getIntArray("solT"), t.getIntArray("solC"));
		}

		private static BoundingBox boite(BlockPos c, int[] solT) {
			int bas = Math.min(c.getY() + CENTRE - R_TETE, Math.min(solT[0], solT[1])) - 8;
			return new BoundingBox(c.getX() - PORTEE, bas, c.getZ() - PORTEE, c.getX() + PORTEE, c.getY() + H_TOUR + 14, c.getZ() + PORTEE);
		}

		@Override
		protected void addAdditionalSaveData(StructurePieceSerializationContext ctx, CompoundTag t) {
			t.putLong("centre", centre.asLong()); t.putLong("graine", graine); t.putIntArray("solT", solT); t.putIntArray("solC", solC);
		}

		// ---- repères : monde (x, z) -> (a le long de la roue, b en travers) ; roue (u, v, w) -> monde
		double a(int x, int z) { return (x - centre.getX()) * ct + (z - centre.getZ()) * st; }
		double b(int x, int z) { return -(x - centre.getX()) * st + (z - centre.getZ()) * ct; }
		BlockPos monde(double a, double y, double b) { return new BlockPos(mx(centre, graine, a, b), (int) Math.floor(y), mz(centre, graine, a, b)); }
		/** Point de la roue (u, v, w) -> monde : rotation dans le plan, puis inclinaison. */
		BlockPos versMonde(double u, double v, double w) {
			double U = u * cf - v * sf, V = u * sf + v * cf;
			return monde(U, V * ca - w * sa + cy, V * sa + w * ca);
		}

		// ---- forme de la roue dans son plan (comme le rouage géant, en plus grand, sans fracture)
		int[] profil(double u, double v) {
			double r = Math.hypot(u, v), a = Math.atan2(v, u);
			if (r > R_TETE + .5) return null;
			if (Math.max(Math.abs(u), Math.abs(v)) <= R_ALESAGE + .5 || (Math.abs(u) <= 3 && v > 0 && v <= R_ALESAGE + 3.5)) return null;
			if (r >= R_JANTE) {
				double pas = 2 * Math.PI / DENTS;
				double aa = ((a % (2 * Math.PI)) + 2 * Math.PI) % (2 * Math.PI);
				int k = (int) (aa / pas);
				if (dentCassee[k] && r > R_JANTE + 3 + 4 * Math.sin(u * .7 + v)) return null;
				double phase = Math.abs(((aa / pas) % 1) - .5) * 2;
				double t = Math.min(1, Math.max(0, (r - R_JANTE) / (R_TETE - R_JANTE)));
				if (1 - phase > .60 - (.60 - .34) * t) return null;
				return new int[] {EP_JANTE - (t > .85 ? 2 : 0), DENT};
			}
			if (r >= R_JANTE_IN) {
				boolean cordon = Math.abs(r - (R_JANTE - 3)) < 1.3 || Math.abs(r - (R_JANTE_IN + 2)) < 1.3;
				return new int[] {EP_JANTE + (cordon ? 2 : 0), cordon ? CORDON : JANTE};
			}
			if (r < R_MOYEU) return new int[] {EP_MOYEU - (r > R_MOYEU - 4 ? 3 : 0) + (Math.abs(r - 16) < 1.5 ? 2 : 0), MOYEU};
			double pasb = 2 * Math.PI / BRAS;
			double db = Math.abs(((a / pasb + .5) % 1 + 1) % 1 - .5) * pasb * r;
			double larg = 10 - 4 * Math.min(1, Math.max(0, (r - R_MOYEU) / (R_JANTE_IN - R_MOYEU)));
			if (db <= larg) return new int[] {EP_BRAS + (db > larg - 2.2 ? 2 : 0), BRAS_};
			return null;
		}

		int role(double u, double v, double w) {
			// l'axe : carré de 19, cassé en biseau
			if (Math.abs(u) <= 9.5 && Math.abs(v) <= 9.5 && w >= -16 + Math.abs(u) * .3 && w <= 34 + (u + v) * .6) {
				boolean bord = Math.max(Math.abs(Math.round(u)), Math.abs(Math.round(v))) == 9;
				return bord && Math.floorMod(Math.round(w), 6) == 0 ? BOULON : AXE;
			}
			if (Math.abs(w) > EP_MOYEU / 2.0 + 3) return VIDE;
			int[] p = profil(u, v);
			long wi = Math.round(w);
			if (p != null) {
				int ep = p[0];
				long w0 = -(ep / 2), w1 = ep - ep / 2 - 1;
				if (wi >= w0 && wi <= w1) {
					double r = Math.hypot(u, v);
					if (p[1] == MOYEU && r > R_ALESAGE + 2.5 && r < R_MOYEU - 4 && wi > w0 + 1 && wi < w1 - 1) return CREUX;
					if (p[1] == MOYEU && Math.abs(u) <= 2 && v <= -13 && v >= -19 && wi >= 0) return CREUX;
					return p[1];
				}
			}
			for (double[] bl : boulons) {
				if (Math.abs(u - bl[0]) > 1.5 || Math.abs(v - bl[1]) > 1.5) continue;
				int[] q = profil(bl[0], bl[1]);
				if (q == null) continue;
				int ep = q[0];
				long w0 = -(ep / 2), w1 = ep - ep / 2 - 1;
				boolean mil = Math.abs(u - bl[0]) <= .5 && Math.abs(v - bl[1]) <= .5;
				if (wi == w1 + 1 || wi == w0 - 1 || (mil && (wi == w1 + 2 || wi == w0 - 2))) return BOULON;
			}
			return VIDE;
		}

		/** Rôle au point du monde (colonne A, B ; hauteur y). */
		int roleMonde(double A, double B, int y) {
			double yr = y - cy;
			double vp = yr * ca + B * sa, w = -yr * sa + B * ca;
			return role(A * cf + vp * sf, -A * sf + vp * cf, w);
		}

		// ---- matériaux
		static Block bloc(String id) { return RouageGeant.Piece.bloc(id); }
		static final String[] ETAGES = {"", "exposed_", "weathered_", "oxidized_"};
		/** Étage de patine (0..3) : rouge au pied, plus clair en hauteur, avec des coulures. */
		int etage(double x, double y, double z, int sol, double hTotal, double bonus) {
			double h = (y - sol) / hTotal;
			double pa = patine.fbm(x * 1.8, y * .35, z * 1.8, 10) * .6 + patine.fbm(x + 50, y + 50, z + 50, 22) * .4;
			double p = pa * .55 + (1 - Math.min(1, Math.max(-1, h))) * .55 - bonus;
			return p > .74 ? 3 : p > .57 ? 2 : p > .40 ? 1 : 0;
		}
		BlockState materiau(int role, int x, int y, int z, int sol) {
			int e = etage(x, y, z, sol, R_TETE + CENTRE, role == MOYEU || role == BOULON || role == AXE ? .12 : 0);
			int m = switch (role) { case DENT, CORDON, AXE -> 0; case BOULON -> 1; default -> 2; };
			return RouageGeant.Piece.mats()[e][m];
		}
		static BlockState etat(String id) { return bloc(id).defaultBlockState(); }
		/** Règle la propriété « axis » quelle que soit sa classe (axe à 3 valeurs, axe horizontal, propriété propre au bloc). */
		@SuppressWarnings({"unchecked", "rawtypes"})
		static BlockState axe(BlockState s, Direction.Axis a) {
			net.minecraft.world.level.block.state.properties.Property p = s.getBlock().getStateDefinition().getProperty("axis");
			if (p == null) return s;
			Optional v = p.getValue(a.getSerializedName());
			return v.isPresent() ? s.setValue(p, (Comparable) v.get()) : s;
		}
		static BlockState face(BlockState s, Direction d) {
			if (s.hasProperty(BlockStateProperties.HORIZONTAL_FACING)) return s.setValue(BlockStateProperties.HORIZONTAL_FACING, d);
			return s.hasProperty(BlockStateProperties.FACING) ? s.setValue(BlockStateProperties.FACING, d) : s;
		}
		static BlockState ext(String id) { return BuiltInRegistries.BLOCK.get(ResourceLocation.parse(id)).defaultBlockState(); }

		void poser(WorldGenLevel level, BoundingBox chunk, BlockPos p, BlockState s) {
			if (chunk.isInside(p) && p.getY() < level.getMaxBuildHeight() - 1) level.setBlock(p, s, 2);
		}

		// ================================================================== génération
		@Override
		public void postProcess(WorldGenLevel level, StructureManager sm, ChunkGenerator gen, RandomSource random, BoundingBox chunk, ChunkPos cp, BlockPos pivot) {
			BoundingBox bb = getBoundingBox();
			int x0 = Math.max(chunk.minX(), bb.minX()), x1 = Math.min(chunk.maxX(), bb.maxX());
			int z0 = Math.max(chunk.minZ(), bb.minZ()), z1 = Math.min(chunk.maxZ(), bb.maxZ());
			if (x0 > x1 || z0 > z1) return;
			RandomSource rd = RandomSource.create(graine ^ cp.toLong());
			BlockPos.MutableBlockPos mp = new BlockPos.MutableBlockPos();
			for (int x = x0; x <= x1; x++)
				for (int z = z0; z <= z1; z++) {
					double A = a(x, z), B = b(x, z);
					if (Math.abs(A) <= R_TETE + 3 && Math.abs(B) <= 75) roue(level, x, z, A, B, rd, mp);
					for (int t = 0; t < 2; t++)
						if (Math.abs(x - tx[t]) <= DEMI_BAS + 8 && Math.abs(z - tz[t]) <= DEMI_BAS + 8) tour(level, t, x, z, mp);
					if (Math.abs(A) <= ECART + 10 && Math.abs(B) <= 4.5) poutre(level, x, z, A, B, mp);
					chariots(level, x, z, A, B, mp);
				}
			cables(level, chunk);
			cabine(level, chunk);
			echafaudage(level, chunk, mp);
			oeilletsEtPlaque(level, chunk);
			for (int k = 0; k < CAMP.length; k++) if (solC[k] != Integer.MIN_VALUE) {
				if (k < 4) baraque(level, chunk, k); else treuil(level, chunk, k);
			}
		}

		// ---- la roue, colonne par colonne
		void roue(WorldGenLevel level, int x, int z, double A, double B, RandomSource rd, BlockPos.MutableBlockPos mp) {
			int sol = level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, x, z) - 1;
			// sillon de terre retournée là où la roue est entrée dans le sol
			double b0 = ((centre.getY() - cy) / ca) * sa;
			if (Math.abs(A) < R_TETE * .8 && Math.abs(B - b0) < 15 + 4 * Math.sin(A / 7.0)) {
				mp.set(x, sol, z);
				BlockState s = level.getBlockState(mp);
				if (s.is(Blocks.GRASS_BLOCK) || s.is(Blocks.DIRT) || s.is(Blocks.PODZOL) || s.is(Blocks.SAND) || s.is(Blocks.SNOW_BLOCK))
					level.setBlock(mp, (Math.floorMod(x * 7 + z * 3, 5) == 0 ? Blocks.GRAVEL : rd.nextInt(4) == 0 ? Blocks.ROOTED_DIRT : Blocks.COARSE_DIRT).defaultBlockState(), 2);
				mp.set(x, sol + 1, z);
				if (!level.getBlockState(mp).isAir() && level.getBlockState(mp).canBeReplaced()) level.setBlock(mp, Blocks.AIR.defaultBlockState(), 2);
			}
			int yMax = Math.min(level.getMaxBuildHeight() - 2, cy + R_TETE + 3), yMin = Math.max(level.getMinBuildHeight() + 1, cy - R_TETE - 3);
			int premier = Integer.MIN_VALUE, plusBas = Integer.MIN_VALUE;
			boolean dessous = false;
			for (int y = yMax; y >= yMin; y--) {
				int role = roleMonde(A, B, y);
				mp.set(x, y, z);
				if (role == VIDE) {
					// lierre ou chaîne qui pend sous la roue
					if (dessous && y > sol && rd.nextInt(80) == 0) {
						int n = 2 + rd.nextInt(9);
						boolean chaine = rd.nextInt(6) == 0;
						for (int k = 0; k < n && y - k > sol + 1; k++) {
							mp.set(x, y - k, z);
							if (!level.getBlockState(mp).isAir() || roleMonde(A, B, y - k) != VIDE) break;
							level.setBlock(mp, chaine ? Blocks.CHAIN.defaultBlockState() : (k == n - 1 ? Blocks.CAVE_VINES : Blocks.CAVE_VINES_PLANT).defaultBlockState(), 2);
						}
					}
					dessous = false;
					continue;
				}
				if (role == CREUX) {
					if (y > sol) level.setBlock(mp, Blocks.CAVE_AIR.defaultBlockState(), 2);
					dessous = false;
					continue;
				}
				double hh = (double) (y - sol) / (R_TETE + CENTRE);
				if (y > sol) {
					double seuil = role == DENT || role == JANTE ? .76 : role == MOYEU || role == AXE || role == BOULON ? .88 : .82;
					if (usure.fbm(x + 300, y + 300, z + 300, 9) > seuil + .1 * hh) { dessous = false; continue; }
				}
				level.setBlock(mp, materiau(role, x, y, z, sol), 2);
				if (premier == Integer.MIN_VALUE) {
					premier = y;
					if (y < sol + 30 && y >= sol && rd.nextDouble() < .55 - (y - sol) / 55.0) {
						mp.set(x, y + 1, z);
						if (level.getBlockState(mp).isAir()) level.setBlock(mp, Blocks.MOSS_CARPET.defaultBlockState(), 2);
					}
				}
				dessous = true;
				plusBas = y;
			}
			// terre amoncelée sous le bord le plus bas : la roue ne flotte jamais
			if (plusBas != Integer.MIN_VALUE && plusBas > sol + 1 && plusBas - sol <= 18)
				for (int y = sol + 1; y < plusBas; y++) {
					mp.set(x, y, z);
					if (!level.getBlockState(mp).canBeReplaced()) continue;
					level.setBlock(mp, (y == plusBas - 1 ? Blocks.COARSE_DIRT : rd.nextInt(5) == 0 ? Blocks.GRAVEL : Blocks.DIRT).defaultBlockState(), 2);
				}
		}

		// ---- les tours en treillis : alignées sur X et Z (arêtes nettes), évasées comme des pylônes
		static double demi(double t) { return DEMI_BAS - (DEMI_BAS - DEMI_HAUT) * t; }

		void tour(WorldGenLevel level, int t, int x, int z, BlockPos.MutableBlockPos mp) {
			int dx = x - tx[t], dz = z - tz[t], adx = Math.abs(dx), adz = Math.abs(dz);
			int base = solT[t], H = haut - base;
			boolean ouest = t == (sT > 0 ? 0 : 1);   // la tour de l'ascenseur est celle du câble rompu ; la cabine est sur l'autre
			// semelles : quatre dalles d'ardoise sous les pieds, descendues jusqu'au terrain
			int D0 = (int) Math.round(DEMI_BAS);
			if (adx >= D0 - 4 && adx <= D0 + 3 && adz >= D0 - 4 && adz <= D0 + 3) {
				for (int y = base - 3; y <= base; y++) { mp.set(x, y, z); level.setBlock(mp, etat("slate_bricks"), 2); }
				for (int y = base - 4; y > base - 30; y--) {
					mp.set(x, y, z);
					if (!level.getBlockState(mp).canBeReplaced()) break;
					level.setBlock(mp, etat("slate_bricks"), 2);
				}
			}
			BlockState girder = etat("airain_lattice_girder");
			for (int y = base + 1; y <= haut; y++) {
				int h = y - base;
				double tt = (double) h / H;
				int D = (int) Math.round(demi(tt));
				if (adx > D || adz > D) continue;
				mp.set(x, y, z);
				BlockState s = null;
				int e = etage(x, y, z, base, H, .05);
				boolean pied = adx >= D - 1 && adz >= D - 1;
				boolean faceX = adz == D, faceZ = adx == D;   // faces parallèles à X (z = ±D) et à Z (x = ±D)
				if (pied) s = RouageGeant.Piece.mats()[e][2];
				else if (y == haut) s = etat(ETAGES[Math.min(e, 1)] + "riveted_airain");                         // plateau du sommet
				else if (h % PAS == 0 && (faceX || faceZ)) s = axe(etat(ETAGES[e] + "airain_lattice_girder"), faceX ? Direction.Axis.X : Direction.Axis.Z);
				else if (faceX || faceZ) {
					// croix de Saint-André sur chaque face : deux diagonales en marches, sans trou d'un niveau à l'autre
					int q = faceX ? dx : dz;
					double k0 = (double) (h % PAS) / PAS * 2 * D - D, k1 = (double) (h % PAS + 1) / PAS * 2 * D - D;
					long lo = Math.round(Math.min(k0, k1)), hi = Math.round(Math.max(k0, k1));
					if ((q >= lo && q <= hi) || (-q >= lo && -q <= hi)) s = RouageGeant.Piece.mats()[e][0];
				}
				if (ouest && s == null) s = ascenseur(dx, dz, h, y);
				if (s != null) level.setBlock(mp, s, 2);
			}
			if (ouest && y0Ascenseur(dx, dz)) {
				// le mât et l'échelle se prolongent jusqu'au tablier de la poutre
				for (int y = haut; y <= haut + 5; y++) {
					mp.set(x, y, z);
					BlockState s = ascenseur(dx, dz, 1, y);
					if (s != null) level.setBlock(mp, s, 2);
				}
			}
			// les quatre pieds descendent jusqu'au terrain si la pente le demande
			if (adx >= D0 - 1 && adx <= D0 && adz >= D0 - 1 && adz <= D0)
				for (int y = base; y > base - 40; y--) {
					mp.set(x, y, z);
					if (!level.getBlockState(mp).canBeReplaced() && y < base) break;
					level.setBlock(mp, RouageGeant.Piece.mats()[3][2], 2);
				}
		}

		static boolean y0Ascenseur(int dx, int dz) { return dz == 0 && dx >= -1 && dx <= 1; }

		/** Au centre de la tour ouest : le mât d'ascenseur à crémaillère, un pilier, l'échelle ; un palier de grille tous les 32 blocs. */
		BlockState ascenseur(int dx, int dz, int h, int y) {
			if (dz == 0 && dx == -1) return face(etat("airain_lift_mast"), Direction.WEST);
			if (dz == 0 && dx == 0) return axe(etat("exposed_airain_pillar"), Direction.Axis.Y);
			if (dz == 0 && dx == 1) return face(etat("exposed_airain_ladder"), Direction.EAST);
			if (y < haut && h % 32 == 0 && h > 0 && Math.abs(dx) <= 2 && Math.abs(dz) <= 2) return etat("exposed_airain_grate");
			return null;
		}

		// ---- la double poutre-caisson et son tablier d'ardoise, en haut, d'une tour à l'autre
		void poutre(WorldGenLevel level, int x, int z, double A, double B, BlockPos.MutableBlockPos mp) {
			double ab = Math.abs(B);
			int e = Math.floorMod((int) Math.round(A) * 7 + 3, 11) == 0 ? 2 : 1;
			BlockState riv = etat(ETAGES[e] + "riveted_airain");
			// trou de l'échelle de la tour ouest
			int t = sT > 0 ? 0 : 1;
			boolean trou = z == tz[t] && x == tx[t] + 1;
			for (int y = haut; y <= haut + 5; y++) {
				mp.set(x, y, z);
				BlockState s = null;
				if (y == haut + 5) s = trou ? null : etat("small_slate_tiles");
				else if (ab >= 2.0) {
					if (y == haut || y == haut + 4) s = riv;
					else if (Math.floorMod((int) Math.round(A), 6) == 0) s = riv;           // montants
					else if (Math.floorMod((int) Math.round(A) + y - haut, 6) == 0) s = RouageGeant.Piece.mats()[e][0];   // diagonales
				}
				if (s != null && !(trou && y > haut)) level.setBlock(mp, s, 2);
			}
			// garde-corps : de petits poteaux sur les bords du tablier
			if (ab >= 3.6 && Math.floorMod((int) Math.round(A), 3) == 0) {
				mp.set(x, haut + 6, z);
				level.setBlock(mp, etat("exposed_airain_bars"), 2);
			}
		}

		// ---- les deux chariots sous la poutre
		void chariots(WorldGenLevel level, int x, int z, double A, double B, BlockPos.MutableBlockPos mp) {
			for (double ac : new double[] {aTendu, aRompu}) {
				if (Math.abs(A - ac) > 4 || Math.abs(B) > 4.5) continue;
				for (int y = haut - 3; y < haut; y++) {
					mp.set(x, y, z);
					boolean bord = Math.abs(A - ac) > 3 || Math.abs(B) > 3.5 || y == haut - 3;
					level.setBlock(mp, bord ? etat("exposed_riveted_airain") : RouageGeant.Piece.mats()[1][1], 2);
				}
			}
		}

		/** Le point d'accroche d'un câble sur la jante, sous le chariot : œillet sur la face tournée vers le ciel. */
		double[] oeillet(double ac) {
			double best = 1e9, bu = 0, bv = 0;
			for (int k = 0; k <= 180; k++) {
				double al = Math.toRadians(k), u = Math.cos(al) * (R_JANTE_IN + 8), v = Math.sin(al) * (R_JANTE_IN + 8);
				double U = u * cf - v * sf;
				if (Math.abs(U - ac) < best) { best = Math.abs(U - ac); bu = u; bv = v; }
			}
			double wf = -Math.signum(sa) * (EP_JANTE / 2.0 + 1);
			return new double[] {bu, bv, wf};
		}

		void oeilletsEtPlaque(WorldGenLevel level, BoundingBox chunk) {
			BlockState oeil = etat("exposed_chiseled_airain");
			for (double ac : new double[] {aTendu, aRompu}) {
				double[] o = oeillet(ac);
				for (int du = -1; du <= 1; du++)
					for (int dv = 0; dv <= 2; dv++)
						for (int dw = 0; dw <= 1; dw++)
							if (dv < 2 || du == 0) poser(level, chunk, versMonde(o[0] + du, o[1] + dv, o[2] + Math.signum(o[2]) * dw), oeil);
			}
			// la plaque de matricule « CŒUR · ROUE 3 » au-dessus de l'alésage, sur la face tournée vers le ciel
			double wf = -Math.signum(sa) * (EP_MOYEU / 2.0 + 1);
			for (int u = -2; u <= 1; u++) {
				BlockPos q = versMonde(u, R_ALESAGE + 6, wf);
				for (int k = 0; k < 6 && chunk.isInside(q) && !level.getBlockState(q).isAir(); k++) q = versMonde(u, R_ALESAGE + 6, wf + Math.signum(wf) * (k + 1));
				if (!chunk.isInside(q) || !level.getBlockState(q).isAir()) continue;
				Direction d = Direction.getNearest((float) (-st * Math.signum(wf)), 0f, (float) (ct * Math.signum(wf)));
				level.setBlock(q, Plaque.BLOC.get().defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, d), 2);
				if (level.getBlockEntity(q) instanceof Plaque.BE be) { be.ligne1 = "CŒUR"; be.ligne2 = "ROUE 3"; be.fini = 2; be.setChanged(); }
			}
		}

		// ---- les câbles : un tendu jusqu'à l'œillet, un rompu qui pend
		void cables(WorldGenLevel level, BoundingBox chunk) {
			BlockState ch = axe(etat("exposed_airain_chain"), Direction.Axis.Y);
			BlockPos haut0 = monde(aTendu, haut - 4, 0);
			double[] o = oeillet(aTendu);
			BlockPos bas0 = versMonde(o[0], o[1] + 3, o[2]);
			ligne(level, chunk, haut0, bas0, ch);
			BlockPos haut1 = monde(aRompu, haut - 4, 0);
			ligne(level, chunk, haut1, haut1.below(46), ch);
			// le bout effiloché : quelques maillons tordus
			poser(level, chunk, haut1.below(47), axe(etat("weathered_airain_chain"), Direction.Axis.X));
			// un bout de câble resté sur l'œillet du câble rompu
			double[] o2 = oeillet(aRompu);
			BlockPos p2 = versMonde(o2[0], o2[1] + 3, o2[2]);
			ligne(level, chunk, p2, p2.above(5), axe(etat("weathered_airain_chain"), Direction.Axis.Y));
		}

		void ligne(WorldGenLevel level, BoundingBox chunk, BlockPos a, BlockPos b, BlockState s) {
			int n = Math.max(Math.abs(b.getY() - a.getY()), Math.max(Math.abs(b.getX() - a.getX()), Math.abs(b.getZ() - a.getZ())));
			for (int i = 0; i <= n; i++) {
				double t = n == 0 ? 0 : (double) i / n;
				BlockPos p = BlockPos.containing(a.getX() + (b.getX() - a.getX()) * t + .5, a.getY() + (b.getY() - a.getY()) * t + .5, a.getZ() + (b.getZ() - a.getZ()) * t + .5);
				if (chunk.isInside(p) && level.getBlockState(p).canBeReplaced()) level.setBlock(p, s, 2);
			}
		}

		// ---- la cabine du grutier, en haut de la tour est
		void cabine(WorldGenLevel level, BoundingBox chunk) {
			int t = sT > 0 ? 1 : 0;
			int cx = tx[t], cz = tz[t], y0 = haut + 5;
			// la porte regarde la poutre (vers l'autre tour)
			int sx = Integer.signum(tx[1 - t] - cx), sz = Integer.signum(tz[1 - t] - cz);
			BlockState mur = etat("exposed_riveted_airain"), vitre = Blocks.GLASS_PANE.defaultBlockState(), toit = etat("slate_shingles");
			for (int dx = -4; dx <= 4; dx++)
				for (int dz = -4; dz <= 4; dz++)
					for (int y = y0; y <= y0 + 5; y++) {
						BlockPos p = new BlockPos(cx + dx, y, cz + dz);
						boolean bordX = Math.abs(dx) == 4, bordZ = Math.abs(dz) == 4;
						BlockState s;
						if (y == y0) s = etat("herringbone_slate");
						else if (y == y0 + 5) s = toit;
						else if (bordX || bordZ) {
							boolean coin = bordX && bordZ;
							boolean porte = (dx == 4 * sx && dz == 0 || dz == 4 * sz && dx == 0) && y <= y0 + 2;
							if (porte) s = Blocks.AIR.defaultBlockState();
							else if (!coin && (y == y0 + 2 || y == y0 + 3)) s = vitre;
							else s = mur;
						} else s = Blocks.AIR.defaultBlockState();
						poser(level, chunk, p, s);
					}
			// l'intérieur : le coffre, la chaise du grutier face à la roue, une lanterne, la plaque de l'arrêt
			Direction versRoue = Math.abs(sx) >= Math.abs(sz) ? (sx > 0 ? Direction.EAST : Direction.WEST) : (sz > 0 ? Direction.SOUTH : Direction.NORTH);
			BlockPos coffre = new BlockPos(cx - 3 * sx, y0 + 1, cz - 3 * sz);
			if (chunk.isInside(coffre)) poserCoffre(level, coffre, BUTIN_CABINE, versRoue);
			poser(level, chunk, new BlockPos(cx + 2 * sx, y0 + 1, cz + 2 * sz), face(etat("imperial_chair"), versRoue));
			poser(level, chunk, new BlockPos(cx + 3 * sx, y0 + 1, cz + 2 * sz), face(etat("imperial_desk"), versRoue.getOpposite()));
			poser(level, chunk, new BlockPos(cx, y0 + 4, cz), Blocks.CHAIN.defaultBlockState());
			poser(level, chunk, new BlockPos(cx, y0 + 3, cz), etat("exposed_airain_lantern").hasProperty(BlockStateProperties.HANGING)
				? etat("exposed_airain_lantern").setValue(BlockStateProperties.HANGING, true) : etat("exposed_airain_lantern"));
			plaque(level, chunk, new BlockPos(cx, y0 + 2, cz - 3 * sz), sz > 0 ? Direction.SOUTH : Direction.NORTH, "GRUE 2", "ARRÊT J.412");
		}

		void plaque(WorldGenLevel level, BoundingBox chunk, BlockPos q, Direction d, String l1, String l2) {
			if (!chunk.isInside(q)) return;
			level.setBlock(q, Plaque.BLOC.get().defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, d), 2);
			if (level.getBlockEntity(q) instanceof Plaque.BE be) { be.ligne1 = l1; be.ligne2 = l2; be.fini = 2; be.setChanged(); }
		}

		// ---- l'échafaudage jusqu'à la brèche du moyeu (coffre au fond de la salle annulaire)
		void echafaudage(WorldGenLevel level, BoundingBox chunk, BlockPos.MutableBlockPos mp) {
			double wFace = EP_MOYEU / 2.0;
			BlockPos breche = versMonde(0, -16, wFace);
			BlockPos devant = versMonde(0, -16, wFace + 4);
			double bB = b(breche.getX(), breche.getZ()), aB = a(breche.getX(), breche.getZ());
			int dirB = (int) Math.signum(b(devant.getX(), devant.getZ()) - bB);
			if (dirB == 0) dirB = 1;
			BlockState dalle = etat("exposed_cut_airain");
			for (int k = 0; k <= 5; k++)
				for (double l = -1.5; l <= 1.5; l += .5) {
					BlockPos q = monde(aB + l, breche.getY() - 1, bB + k * dirB);
					if (chunk.isInside(q) && level.getBlockState(q).isAir()) level.setBlock(q, dalle, 2);
				}
			BlockPos pied = monde(aB, breche.getY(), bB + 5 * dirB);
			colonne(level, chunk, mp, pied, breche.getY() - 1, axe(etat("exposed_airain_pillar"), Direction.Axis.Y));
			colonne(level, chunk, mp, pied.east(), breche.getY() - 1, face(etat("exposed_airain_ladder"), Direction.EAST));
			BlockPos coffre = versMonde(0, -(R_ALESAGE + 3.5), 0);
			for (int k = 0; k < 12 && chunk.isInside(coffre); k++) {
				BlockPos sous = coffre.below();
				if (!level.getBlockState(sous).isAir()) {
					if (level.getBlockState(coffre).isAir()) poserCoffre(level, coffre, BUTIN_MOYEU, Direction.NORTH);
					break;
				}
				coffre = sous;
			}
		}

		void colonne(WorldGenLevel level, BoundingBox chunk, BlockPos.MutableBlockPos mp, BlockPos c, int haut, BlockState s) {
			if (!chunk.isInside(new BlockPos(c.getX(), chunk.minY(), c.getZ()))) return;
			for (int y = haut; y > level.getMinBuildHeight() + 1; y--) {
				mp.set(c.getX(), y, c.getZ());
				if (y < haut && !level.getBlockState(mp).canBeReplaced()) break;
				level.setBlock(mp, s, 2);
			}
		}

		// ---- le camp de chantier : quatre baraques alignées sur X et Z, deux treuils à vapeur
		BlockPos ancre(int k) { return new BlockPos(mx(centre, graine, CAMP[k][0], CAMP[k][1] * sb), solC[k], mz(centre, graine, CAMP[k][0], CAMP[k][1] * sb)); }

		/** Remplit sous le plancher jusqu'au terrain et dégage au-dessus. */
		void assise(WorldGenLevel level, BoundingBox chunk, int x, int z, int y0, int libre, BlockState fond) {
			if (!chunk.isInside(new BlockPos(x, chunk.minY(), z))) return;
			BlockPos.MutableBlockPos mp = new BlockPos.MutableBlockPos();
			for (int y = y0 - 1; y > y0 - 20; y--) {
				mp.set(x, y, z);
				if (!level.getBlockState(mp).canBeReplaced()) break;
				level.setBlock(mp, fond, 2);
			}
			for (int y = y0 + 1; y <= y0 + libre; y++) { mp.set(x, y, z); if (!level.getBlockState(mp).isAir()) level.setBlock(mp, Blocks.AIR.defaultBlockState(), 2); }
		}

		void baraque(WorldGenLevel level, BoundingBox chunk, int k) {
			BlockPos o = ancre(k);
			boolean long_x = k % 2 == 0;
			int lx = long_x ? 4 : 3, lz = long_x ? 3 : 4;   // demi-côtés
			int y0 = o.getY() - 1;
			BlockState plancher = Blocks.SPRUCE_PLANKS.defaultBlockState(), planche = Blocks.DARK_OAK_PLANKS.defaultBlockState();
			BlockState poteau = axe(etat("exposed_airain_pillar"), Direction.Axis.Y), toit = etat("slate_shingles");
			for (int dx = -lx; dx <= lx; dx++)
				for (int dz = -lz; dz <= lz; dz++) {
					int x = o.getX() + dx, z = o.getZ() + dz;
					assise(level, chunk, x, z, y0, 8, Blocks.COBBLESTONE.defaultBlockState());
					boolean bx = Math.abs(dx) == lx, bz = Math.abs(dz) == lz;
					poser(level, chunk, new BlockPos(x, y0, z), plancher);
					for (int y = y0 + 1; y <= y0 + 3; y++) {
						BlockState s = null;
						if (bx && bz) s = poteau;
						else if (bx || bz) {
							boolean fenetre = y == y0 + 2 && (bz ? Math.abs(dx) == 2 : Math.abs(dz) == 2);
							s = fenetre ? Blocks.GLASS_PANE.defaultBlockState() : planche;
						}
						if (s != null) poser(level, chunk, new BlockPos(x, y, z), s);
					}
					poser(level, chunk, new BlockPos(x, y0 + 4, z), toit);
				}
			// la porte au milieu du mur nord, fermée
			BlockPos porte = new BlockPos(o.getX(), y0 + 1, o.getZ() - lz);
			BlockState d = Blocks.SPRUCE_DOOR.defaultBlockState().setValue(DoorBlock.FACING, Direction.NORTH);
			poser(level, chunk, porte, d.setValue(DoorBlock.HALF, DoubleBlockHalf.LOWER));
			poser(level, chunk, porte.above(), d.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER));
			// l'intérieur, différent d'une baraque à l'autre
			BlockPos in = new BlockPos(o.getX() + lx - 1, y0 + 1, o.getZ() + lz - 1);
			switch (k) {
				case 0 -> {
					// la baraque du chef de chantier : le coffre, un bureau, et l'ordre affiché dehors à côté de la porte
					if (chunk.isInside(in)) poserCoffre(level, in, BUTIN_CAMP, Direction.WEST);
					poser(level, chunk, new BlockPos(o.getX() - lx + 1, y0 + 1, o.getZ() + lz - 1), face(etat("imperial_desk"), Direction.NORTH));
					poser(level, chunk, new BlockPos(o.getX() - lx + 1, y0 + 1, o.getZ() + lz - 2), face(etat("imperial_chair"), Direction.SOUTH));
					plaque(level, chunk, new BlockPos(o.getX() + 2, y0 + 2, o.getZ() - lz - 1), Direction.NORTH, "JOUR 412", "TOUS AU CŒUR");
				}
				case 1 -> {
					// le dortoir : des couchettes faites
					for (int i = 0; i < 2; i++) {
						BlockPos p = new BlockPos(o.getX() - lx + 1 + i * 2, y0 + 1, o.getZ() + lz - 1);
						poser(level, chunk, p, Blocks.WHITE_BED.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.SOUTH)
							.setValue(BlockStateProperties.BED_PART, net.minecraft.world.level.block.state.properties.BedPart.HEAD));
						poser(level, chunk, p.north(), Blocks.WHITE_BED.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.SOUTH)
							.setValue(BlockStateProperties.BED_PART, net.minecraft.world.level.block.state.properties.BedPart.FOOT));
					}
				}
				case 2 -> {
					// l'atelier : l'établi et le tableau d'outils
					poser(level, chunk, in, face(etat("airain_workbench"), Direction.WEST));
					poser(level, chunk, new BlockPos(o.getX() - lx + 1, y0 + 1, o.getZ() + lz - 1), Blocks.BARREL.defaultBlockState());
				}
				default -> {
					// le magasin : tonneaux et bobines de câble
					poser(level, chunk, in, Blocks.BARREL.defaultBlockState());
					poser(level, chunk, in.west(), Blocks.BARREL.defaultBlockState());
					poser(level, chunk, new BlockPos(o.getX() - lx + 1, y0 + 1, o.getZ()), axe(etat("airain_lift_winch"), Direction.Axis.Z));
				}
			}
		}

		void treuil(WorldGenLevel level, BoundingBox chunk, int k) {
			BlockPos o = ancre(k);
			int y0 = o.getY() - 1;
			BlockState socle = etat("exposed_cut_airain"), joue = etat("exposed_chiseled_airain"), brique = etat("fire_bricks");
			for (int dx = -3; dx <= 3; dx++)
				for (int dz = -2; dz <= 2; dz++) {
					int x = o.getX() + dx, z = o.getZ() + dz;
					assise(level, chunk, x, z, y0, 10, Blocks.COBBLESTONE.defaultBlockState());
					poser(level, chunk, new BlockPos(x, y0, z), socle);
					if (Math.abs(dz) <= 1 && Math.abs(dx) == 3) for (int y = y0 + 1; y <= y0 + 3; y++) poser(level, chunk, new BlockPos(x, y, z), joue);
					if (Math.abs(dz) <= 1 && Math.abs(dx) <= 2) poser(level, chunk, new BlockPos(x, y0 + 2, z), axe(etat("airain_lift_winch"), Direction.Axis.X));
				}
			// la chaudière et sa cheminée de briques réfractaires, éteintes depuis le jour 412
			for (int dx = -1; dx <= 1; dx++)
				for (int y = y0 + 1; y <= y0 + 2; y++) poser(level, chunk, new BlockPos(o.getX() + dx, y, o.getZ() + 2), brique);
			for (int y = y0 + 3; y <= y0 + 10; y++) poser(level, chunk, new BlockPos(o.getX(), y, o.getZ() + 2), brique);
		}

		void poserCoffre(WorldGenLevel level, BlockPos p, ResourceKey<LootTable> butin, Direction face) {
			level.setBlock(p, Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, face), 2);
			RandomizableContainer.setBlockEntityLootTable(level, RandomSource.create(graine ^ p.asLong()), p, butin);
		}
	}
}
