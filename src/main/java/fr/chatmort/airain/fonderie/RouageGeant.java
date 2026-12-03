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
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.state.BlockState;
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
 * 1.82 : giga-structure « le rouage géant ». Un rouage d'airain de 236 blocs de diamètre, tombé du ciel il y a des siècles :
 * planté au tiers dans le sol, penché, jante fracturée, dents brisées, axe cassé en biseau, patine rouge au pied, lierre,
 * mousse, débris de dents autour d'un sillon de terre retournée. Le moyeu est creux (salle annulaire et coffre), un
 * échafaudage de pillards y mène ; un second coffre attend sur la dent la plus haute.
 * Tout est calculé bloc par bloc (pas de fichier de structure) : chaque rouage est différent (orientation, inclinaison,
 * fracture, dents cassées, usure), à partir de la graine de sa position. Maquette : outils/lot28 (branche sauvegarde).
 */
public final class RouageGeant {
	private RouageGeant() {}

	// ------------------------------------------------------------------ dimensions (les mêmes que la maquette validée)
	static final int R_PIED = 80, R_JANTE_IN = 84, R_JANTE = 100, R_TETE = 118, DENTS = 28;
	static final int R_MOYEU = 24, R_ALESAGE = 9, EP_JANTE = 10, EP_MOYEU = 18, EP_BRAS = 7, BRAS = 6;
	/** Part du diamètre sous terre. */
	static final double ENFOUI = 0.30;
	/** Rôles d'un bloc du rouage. */
	static final int VIDE = 0, DENT = 1, JANTE = 2, CORDON = 3, BRAS_ = 4, MOYEU = 5, BOULON = 6, AXE = 7, CREUX = 8;

	// ------------------------------------------------------------------ enregistrement
	public static final DeferredRegister<StructureType<?>> TYPES = DeferredRegister.create(Registries.STRUCTURE_TYPE, AirainMod.ID);
	public static final DeferredRegister<StructurePieceType> PIECES = DeferredRegister.create(Registries.STRUCTURE_PIECE, AirainMod.ID);
	public static final DeferredHolder<StructureType<?>, StructureType<Rouage>> TYPE = TYPES.register("giant_gear", () -> () -> Rouage.CODEC);
	public static final DeferredHolder<StructurePieceType, StructurePieceType> PIECE = PIECES.register("giant_gear",
		() -> (StructurePieceType.ContextlessType) Piece::new);

	public static void charger(IEventBus bus) { TYPES.register(bus); PIECES.register(bus); }

	static final ResourceKey<LootTable> BUTIN_MOYEU = ResourceKey.create(Registries.LOOT_TABLE, ResourceLocation.fromNamespaceAndPath("kubejs", "chests/rouage_moyeu"));
	static final ResourceKey<LootTable> BUTIN_SOMMET = ResourceKey.create(Registries.LOOT_TABLE, ResourceLocation.fromNamespaceAndPath("kubejs", "chests/rouage_sommet"));

	// ------------------------------------------------------------------ la structure : choisit l'endroit et la hauteur du sol
	public static class Rouage extends Structure {
		public static final MapCodec<Rouage> CODEC = simpleCodec(Rouage::new);
		public Rouage(StructureSettings s) { super(s); }

		@Override
		protected Optional<GenerationStub> findGenerationPoint(GenerationContext ctx) {
			ChunkPos c = ctx.chunkPos();
			int x = c.getMiddleBlockX(), z = c.getMiddleBlockZ();
			RandomSource r = ctx.random();
			boolean axeX = r.nextBoolean();
			// relief (Tectonic) : 15 points, 5 le long du plan sur 3 lignes en travers ; sol = moyenne, le plus bas compte double
			ChunkGenerator g = ctx.chunkGenerator();
			int bas = Integer.MAX_VALUE, haut = Integer.MIN_VALUE, somme = 0;
			for (int k = -2; k <= 2; k++)
				for (int t = -1; t <= 1; t++) {
					int px = axeX ? x + k * 45 : x + t * 30, pz = axeX ? z + t * 30 : z + k * 45;
					int h = g.getFirstOccupiedHeight(px, pz, Heightmap.Types.WORLD_SURFACE_WG, ctx.heightAccessor(), ctx.randomState());
					// pas dans l'eau : la surface (eau comprise) et le fond doivent coïncider
					if (h - g.getFirstOccupiedHeight(px, pz, Heightmap.Types.OCEAN_FLOOR_WG, ctx.heightAccessor(), ctx.randomState()) > 2) return Optional.empty();
					bas = Math.min(bas, h); haut = Math.max(haut, h); somme += h;
				}
			int sol = (somme + bas) / 16;
			if (sol <= g.getSeaLevel()) return Optional.empty();
			// pente trop forte (flanc de montagne) : le rouage flotterait d'un côté
			if (haut - bas > 36) return Optional.empty();
			// le sommet ne doit pas être coupé par la limite de construction
			if (sol + (int) (R_TETE * 2 * (1 - ENFOUI)) + 4 > ctx.heightAccessor().getMaxBuildHeight() - 2) return Optional.empty();
			BlockPos p = new BlockPos(x, sol, z);
			long graine = r.nextLong();
			return Optional.of(new GenerationStub(p, b -> b.addPiece(new Piece(p, axeX, graine))));
		}

		@Override public StructureType<?> type() { return TYPE.get(); }
	}

	// ------------------------------------------------------------------ bruit de valeur 3D (usure, patine), propre à chaque rouage
	static final class Bruit {
		private final long graine;
		Bruit(long graine) { this.graine = graine; }
		private double h(int x, int y, int z) {
			long n = graine ^ (x * 0x9E3779B97F4A7C15L) ^ (y * 0xC2B2AE3D27D4EB4FL) ^ (z * 0x165667B19E3779F9L);
			n = (n ^ (n >>> 31)) * 0xBF58476D1CE4E5B9L; n = (n ^ (n >>> 29)) * 0x94D049BB133111EBL; n ^= n >>> 32;
			return (n >>> 11) * 0x1.0p-53;
		}
		private static double l(double a, double b, double t) { return a + (b - a) * t; }
		private static double s(double t) { return t * t * (3 - 2 * t); }
		double v(double x, double y, double z) {
			int xi = (int) Math.floor(x), yi = (int) Math.floor(y), zi = (int) Math.floor(z);
			double xf = s(x - xi), yf = s(y - yi), zf = s(z - zi);
			return l(l(l(h(xi, yi, zi), h(xi + 1, yi, zi), xf), l(h(xi, yi + 1, zi), h(xi + 1, yi + 1, zi), xf), yf),
				l(l(h(xi, yi, zi + 1), h(xi + 1, yi, zi + 1), xf), l(h(xi, yi + 1, zi + 1), h(xi + 1, yi + 1, zi + 1), xf), yf), zf);
		}
		/** Trois octaves, échelle en blocs. */
		double fbm(double x, double y, double z, double e) {
			return v(x / e, y / e, z / e) * .55 + v(x / e * 2.3, y / e * 2.3, z / e * 2.3) * .3 + v(x / e * 5, y / e * 5, z / e * 5) * .15;
		}
	}

	// ------------------------------------------------------------------ la pièce : tout le rouage, posé chunk par chunk
	public static class Piece extends StructurePiece {
		final BlockPos centre;      // au sol, au milieu du rouage
		final boolean axeX;         // le plan du rouage suit l'axe X (sinon Z)
		final long graine;
		// tirés de la graine
		final double incl, ca, sa;  // inclinaison (signée)
		final int cy;               // hauteur du centre du rouage
		final double aFrac, lFrac;  // fracture de la jante
		final boolean[] dentCassee = new boolean[DENTS];
		final Bruit usure, patine;
		final double[][] boulons;
		final double[][] debris;    // {a, b, angle, longueur}
		final int dentSommet;       // la dent la plus haute (coffre)

		Piece(BlockPos centre, boolean axeX, long graine) {
			super(PIECE.get(), 0, boite(centre, axeX));
			this.centre = centre; this.axeX = axeX; this.graine = graine;
			RandomSource r = RandomSource.create(graine);
			incl = Math.toRadians(9 + r.nextDouble() * 8) * (r.nextBoolean() ? 1 : -1);
			ca = Math.cos(incl); sa = Math.sin(incl);
			cy = centre.getY() - (int) (R_TETE * 2 * ENFOUI) + R_TETE;
			aFrac = Math.toRadians(15 + r.nextDouble() * 60) * (r.nextBoolean() ? 1 : -1) + (r.nextBoolean() ? 0 : Math.PI);
			lFrac = Math.toRadians(11 + r.nextDouble() * 7);
			for (int k = 3 + r.nextInt(3); k > 0; k--) dentCassee[r.nextInt(DENTS)] = true;
			usure = new Bruit(graine * 31 + 7); patine = new Bruit(graine * 17 + 3);
			boulons = new double[12 + DENTS][];
			for (int k = 0; k < 12; k++) { double a = k * 2 * Math.PI / 12; boulons[k] = new double[] {Math.round(Math.cos(a) * 19), Math.round(Math.sin(a) * 19)}; }
			for (int k = 0; k < DENTS; k++) {
				double a = (k + .5) * 2 * Math.PI / DENTS;
				boulons[12 + k] = new double[] {Math.round(Math.cos(a) * (R_JANTE - 8)), Math.round(Math.sin(a) * (R_JANTE - 8))};
			}
			debris = new double[3 + r.nextInt(3)][];
			for (int k = 0; k < debris.length; k++)
				debris[k] = new double[] {(r.nextDouble() * 2 - 1) * 105, (r.nextBoolean() ? 1 : -1) * (30 + r.nextDouble() * 45), r.nextDouble() * Math.PI, 14 + r.nextInt(16)};
			// la dent intacte la plus haute (la plus proche du zénith dans le plan)
			int best = -1; double by = -1e9;
			for (int k = 0; k < DENTS; k++) {
				double a = (k + .5) * 2 * Math.PI / DENTS;
				if (dentCassee[k] || dansFracture(a, R_TETE - 2)) continue;
				double y = Math.sin(a) * ca;
				if (y > by) { by = y; best = k; }
			}
			dentSommet = best;
		}

		Piece(CompoundTag t) {
			this(BlockPos.of(t.getLong("centre")), t.getBoolean("axeX"), t.getLong("graine"));
		}

		private static BoundingBox boite(BlockPos c, boolean axeX) {
			int le = R_TETE + 4, tr = 96;   // le long du plan ; en travers (inclinaison, axe, débris)
			int bas = c.getY() - (int) (R_TETE * 2 * ENFOUI) - 4, haut = c.getY() + (int) (R_TETE * 2 * (1 - ENFOUI)) + 20;
			return axeX ? new BoundingBox(c.getX() - le, bas, c.getZ() - tr, c.getX() + le, haut, c.getZ() + tr)
				: new BoundingBox(c.getX() - tr, bas, c.getZ() - le, c.getX() + tr, haut, c.getZ() + le);
		}

		@Override
		protected void addAdditionalSaveData(StructurePieceSerializationContext ctx, CompoundTag t) {
			t.putLong("centre", centre.asLong()); t.putBoolean("axeX", axeX); t.putLong("graine", graine);
		}

		// ---- forme du rouage dans son plan
		boolean dansFracture(double a, double r) {
			if (r <= R_JANTE_IN - 6) return false;
			double d = ((a - aFrac + Math.PI) % (2 * Math.PI) + 2 * Math.PI) % (2 * Math.PI) - Math.PI;
			double bord = lFrac * (1 + .35 * Math.sin(r * .37) + .25 * Math.sin(r * 1.3));
			return Math.abs(d) < bord * (0.6 + 0.4 * Math.min(1, (r - (R_JANTE_IN - 6)) / 20));
		}

		/** Épaisseur du rouage en (u, v) et son rôle ; {épaisseur, rôle}. */
		int[] profil(double u, double v) {
			double r = Math.hypot(u, v), a = Math.atan2(v, u);
			if (r > R_TETE + .5) return null;
			if (Math.max(Math.abs(u), Math.abs(v)) <= R_ALESAGE + .5 || (Math.abs(u) <= 3 && v > 0 && v <= R_ALESAGE + 3.5)) return null;   // alésage clavelé
			if (dansFracture(a, r)) return null;
			if (r >= R_JANTE) {
				double pas = 2 * Math.PI / DENTS;
				double aa = ((a % (2 * Math.PI)) + 2 * Math.PI) % (2 * Math.PI);
				int k = (int) (aa / pas);
				if (dentCassee[k] && r > R_JANTE + 3 + 4 * Math.sin(u * .7 + v)) return null;
				double phase = Math.abs(((aa / pas) % 1) - .5) * 2;          // 0 au milieu d'une dent, 1 au milieu d'un creux
				double t = Math.min(1, Math.max(0, (r - R_JANTE) / (R_TETE - R_JANTE)));
				double demi = .60 - (.60 - .34) * t;
				if (1 - phase > demi) return null;
				return new int[] {EP_JANTE - (t > .85 ? 2 : 0), DENT};
			}
			if (r >= R_JANTE_IN) {
				boolean cordon = Math.abs(r - (R_JANTE - 3)) < 1.3 || Math.abs(r - (R_JANTE_IN + 2)) < 1.3;
				return new int[] {EP_JANTE + (cordon ? 2 : 0), cordon ? CORDON : JANTE};
			}
			if (r < R_MOYEU) return new int[] {EP_MOYEU - (r > R_MOYEU - 4 ? 3 : 0) + (Math.abs(r - 15) < 1.5 ? 2 : 0), MOYEU};
			double pasb = 2 * Math.PI / BRAS;
			double db = Math.abs(((a / pasb + .5) % 1 + 1) % 1 - .5) * pasb * r;
			double larg = 9 - 3.5 * Math.min(1, Math.max(0, (r - R_MOYEU) / (R_JANTE_IN - R_MOYEU)));
			if (db <= larg) return new int[] {EP_BRAS + (db > larg - 2.2 ? 2 : 0), BRAS_};
			return null;
		}

		/** Rôle du bloc au point (u, v, w) du repère du rouage. */
		int role(double u, double v, double w) {
			// l'axe : carré de 17, cassé en biseau, avec des frettes tous les 6 blocs
			if (Math.abs(u) <= 8.5 && Math.abs(v) <= 8.5 && w >= -14 + Math.abs(u) * .3 && w <= 40 + (u + v) * .6) {
				boolean bord = Math.max(Math.abs(Math.round(u)), Math.abs(Math.round(v))) == 8;
				return bord && Math.floorMod(Math.round(w), 6) == 0 ? BOULON : AXE;
			}
			if (Math.abs(w) > EP_MOYEU / 2.0 + 3) return VIDE;           // rien d'autre aussi loin du plan
			int[] p = profil(u, v);
			long wi = Math.round(w);
			if (p != null) {
				int ep = p[0];
				long w0 = -(ep / 2), w1 = ep - ep / 2 - 1;
				if (wi >= w0 && wi <= w1) {
					// salle annulaire creusée dans le moyeu, et la brèche qui y mène (face +w, en bas)
					double r = Math.hypot(u, v);
					if (p[1] == MOYEU && r > R_ALESAGE + 2.5 && r < R_MOYEU - 4 && wi > w0 + 1 && wi < w1 - 1) return CREUX;
					if (p[1] == MOYEU && Math.abs(u) <= 2 && v <= -12 && v >= -17 && wi >= 0) return CREUX;
					return p[1];
				}
			}
			// têtes de boulons 3 × 3 sur les deux faces
			for (double[] b : boulons) {
				if (Math.abs(u - b[0]) > 1.5 || Math.abs(v - b[1]) > 1.5) continue;
				int[] q = profil(b[0], b[1]);
				if (q == null) continue;
				int ep = q[0];
				long w0 = -(ep / 2), w1 = ep - ep / 2 - 1;
				boolean centre = Math.abs(u - b[0]) <= .5 && Math.abs(v - b[1]) <= .5;
				if (wi == w1 + 1 || wi == w0 - 1 || (centre && (wi == w1 + 2 || wi == w0 - 2))) return BOULON;
			}
			return VIDE;
		}

		// ---- repères : monde (x, y, z) -> (a le long du plan, b en travers) -> rouage (u, v, w)
		int a(int x, int z) { return axeX ? x - centre.getX() : z - centre.getZ(); }
		int b(int x, int z) { return axeX ? z - centre.getZ() : x - centre.getX(); }
		BlockPos monde(double a, double y, double b) {
			return axeX ? BlockPos.containing(centre.getX() + a, y, centre.getZ() + b) : BlockPos.containing(centre.getX() + b, y, centre.getZ() + a);
		}
		/** Point du rouage (u, v, w) -> monde. */
		BlockPos versMonde(double u, double v, double w) { return monde(u, v * ca - w * sa + cy, v * sa + w * ca); }

		static Block bloc(String id) { return BuiltInRegistries.BLOCK.get(ResourceLocation.fromNamespaceAndPath(AirainMod.ID, id)); }
		private static final String[] ETAGES = {"", "exposed_", "weathered_", "oxidized_"};
		private static BlockState[][] MATS;
		/** Les blocs d'airain par étage de patine : [étage][taillé, ciselé, bloc], cherchés une seule fois. */
		static BlockState[][] mats() {
			if (MATS == null) {
				BlockState[][] t = new BlockState[4][3];
				for (int e = 0; e < 4; e++) {
					t[e][0] = bloc(ETAGES[e] + "cut_airain").defaultBlockState();
					t[e][1] = bloc(ETAGES[e] + "chiseled_airain").defaultBlockState();
					t[e][2] = bloc(ETAGES[e] + "airain_block").defaultBlockState();
				}
				MATS = t;
			}
			return MATS;
		}

		BlockState materiau(int role, double x, double y, double z, int sol) {
			double h = (y - sol) / (R_TETE * 2 * (1 - ENFOUI));
			double pa = patine.fbm(x * 1.8, y * .35, z * 1.8, 10) * .6 + patine.fbm(x + 50, y + 50, z + 50, 22) * .4;   // coulures verticales
			double p = pa * .55 + (1 - Math.min(1, Math.max(-1, h))) * .55;
			if (role == MOYEU || role == BOULON || role == AXE) p -= .12;   // le moyeu, massif, a mieux résisté
			int e = p > .74 ? 3 : p > .57 ? 2 : p > .40 ? 1 : 0;
			int m = switch (role) { case DENT, CORDON, AXE -> 0; case BOULON -> 1; default -> 2; };
			return mats()[e][m];
		}

		@Override
		public void postProcess(WorldGenLevel level, StructureManager sm, ChunkGenerator gen, RandomSource random, BoundingBox chunk, ChunkPos cp, BlockPos pivot) {
			BoundingBox bb = getBoundingBox();
			int x0 = Math.max(chunk.minX(), bb.minX()), x1 = Math.min(chunk.maxX(), bb.maxX());
			int z0 = Math.max(chunk.minZ(), bb.minZ()), z1 = Math.min(chunk.maxZ(), bb.maxZ());
			int yMin = Math.max(level.getMinBuildHeight() + 1, bb.minY()), yMax = Math.min(level.getMaxBuildHeight() - 1, bb.maxY());
			if (x0 > x1 || z0 > z1) return;
			RandomSource rd = RandomSource.create(graine ^ cp.toLong());
			BlockPos.MutableBlockPos mp = new BlockPos.MutableBlockPos();
			int solCentre = centre.getY();
			for (int x = x0; x <= x1; x++)
				for (int z = z0; z <= z1; z++) {
					int A = a(x, z), B = b(x, z);
					int sol = level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, x, z) - 1;
					// sillon de terre retournée le long du rouage, là où il est entré dans le sol
					double b0 = ((solCentre - cy) / ca) * sa;
					if (Math.abs(A) < R_TETE * .85 && Math.abs(B - b0) < 13 + 4 * Math.sin(A / 7.0)) {
						mp.set(x, sol, z);
						BlockState s = level.getBlockState(mp);
						if (s.is(Blocks.GRASS_BLOCK) || s.is(Blocks.DIRT) || s.is(Blocks.PODZOL) || s.is(Blocks.SAND) || s.is(Blocks.SNOW_BLOCK))
							level.setBlock(mp, (Math.floorMod(x * 7 + z * 3, 5) == 0 ? Blocks.GRAVEL : rd.nextInt(4) == 0 ? Blocks.ROOTED_DIRT : Blocks.COARSE_DIRT).defaultBlockState(), 2);
						mp.set(x, sol + 1, z);
						if (!level.getBlockState(mp).isAir() && level.getBlockState(mp).canBeReplaced()) level.setBlock(mp, Blocks.AIR.defaultBlockState(), 2);
					}
					// le rouage, de haut en bas dans la colonne ; on retient le plus haut bloc posé
					int haut = Integer.MIN_VALUE, plusBas = Integer.MIN_VALUE;
					boolean dessous = false;   // le bloc juste au-dessus était du rouage (pour le lierre)
					for (int y = yMax; y >= yMin; y--) {
						double yr = y - cy;
						double u = A, v = yr * ca + B * sa, w = -yr * sa + B * ca;
						int role = role(u, v, w);
						mp.set(x, y, z);
						if (role == VIDE) {
							// lierre ou chaîne qui pend sous le rouage, au-dessus du sol
							if (dessous && y > sol && rd.nextInt(70) == 0) {
								int n = 2 + rd.nextInt(9);
								boolean chaine = rd.nextInt(6) == 0;
								for (int k = 0; k < n && y - k > sol + 1; k++) {
									mp.set(x, y - k, z);
									if (!level.getBlockState(mp).isAir() || role(u, (y - k - cy) * ca + B * sa, -(y - k - cy) * sa + B * ca) != VIDE) break;
									BlockState s = chaine ? Blocks.CHAIN.defaultBlockState()
										: (k == n - 1 ? Blocks.CAVE_VINES : Blocks.CAVE_VINES_PLANT).defaultBlockState();
									level.setBlock(mp, s, 2);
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
						// usure : des trous, surtout sur les dents et la jante, jamais sous terre
						double hh = (double) (y - sol) / (R_TETE * 2 * (1 - ENFOUI));
						if (y > sol) {
							double seuil = role == DENT || role == JANTE ? .74 : role == MOYEU || role == AXE || role == BOULON ? .86 : .80;
							if (usure.fbm(x + 300, y + 300, z + 300, 9) > seuil + .1 * hh) { dessous = false; continue; }
						}
						level.setBlock(mp, materiau(role, x, y, z, sol), 2);
						if (haut == Integer.MIN_VALUE) {
							haut = y;
							// mousse sur le dessus des parties basses
							if (y < sol + 30 && y >= sol && rd.nextDouble() < .55 - (y - sol) / 55.0) {
								mp.set(x, y + 1, z);
								if (level.getBlockState(mp).isAir()) level.setBlock(mp, Blocks.MOSS_CARPET.defaultBlockState(), 2);
							}
						}
						dessous = true;
						plusBas = y;
					}
					// terre amoncelée sous le bord le plus bas, là où le relief se dérobe : le rouage ne flotte jamais
					if (plusBas != Integer.MIN_VALUE && plusBas > sol + 1 && plusBas - sol <= 18) {
						for (int y = sol + 1; y < plusBas; y++) {
							mp.set(x, y, z);
							if (!level.getBlockState(mp).canBeReplaced()) continue;
							level.setBlock(mp, (y == plusBas - 1 ? Blocks.COARSE_DIRT : rd.nextInt(5) == 0 ? Blocks.GRAVEL : Blocks.DIRT).defaultBlockState(), 2);
						}
					}
					debris(level, x, z, A, B, sol, rd, mp);
				}
			echafaudage(level, chunk, mp);
			coffreSommet(level, chunk, mp, random);
			levage(level, chunk, mp);
		}

		/** Morceaux de dents tombés autour, posés de travers, à moitié enterrés. */
		void debris(WorldGenLevel level, int x, int z, int A, int B, int sol, RandomSource rd, BlockPos.MutableBlockPos mp) {
			for (double[] d : debris) {
				double c = Math.cos(d[2]), s = Math.sin(d[2]);
				double i = (A - d[0]) * c + (B - d[1]) * s, j = -(A - d[0]) * s + (B - d[1]) * c;
				double demi = d[3] / 2;
				if (Math.abs(i) > demi) continue;
				double larg = 7 - Math.abs(i) * 7 / (demi + 1) + 2;
				if (Math.abs(j) > larg) continue;
				int bas = sol - 2, top = sol - 2 + 7 + (int) Math.round(i * .45);
				for (int y = bas; y <= top; y++) {
					if (rd.nextInt(14) == 0) continue;
					mp.set(x, y, z);
					int e = (y + (int) i) % 9 == 0 ? 2 : 1;
					level.setBlock(mp, mats()[e][0], 2);
				}
			}
		}

		/** L'échafaudage des pillards : un pilier d'airain avec une échelle, du sol jusqu'à la brèche du moyeu, et une passerelle. */
		void echafaudage(WorldGenLevel level, BoundingBox chunk, BlockPos.MutableBlockPos mp) {
			double wFace = EP_MOYEU / 2.0;
			BlockPos breche = versMonde(0, -15, wFace);
			BlockPos devant = versMonde(0, -15, wFace + 4);
			int dirB = Integer.signum(b(devant.getX(), devant.getZ()) - b(breche.getX(), breche.getZ()));
			if (dirB == 0) dirB = 1;
			// pilier à 4 blocs devant la brèche, sur la même hauteur
			BlockPos pied = monde(0, breche.getY(), b(breche.getX(), breche.getZ()) + 4 * dirB);
			Direction versA = axeX ? Direction.EAST : Direction.SOUTH;   // l'échelle est sur le côté du pilier, le long du plan
			Block pilier = bloc("exposed_airain_pillar"), echelle = bloc("exposed_airain_ladder"), dalle = bloc("exposed_cut_airain");
			// passerelle de la brèche au pilier
			for (int k = 0; k <= 4; k++) {
				BlockPos q = monde(0, breche.getY() - 1, b(breche.getX(), breche.getZ()) + k * dirB);
				for (int l = -1; l <= 1; l++) {
					BlockPos q2 = q.relative(versA, l);
					if (chunk.isInside(q2) && level.getBlockState(q2).isAir()) level.setBlock(q2, dalle.defaultBlockState(), 2);
				}
			}
			// le pilier descend jusqu'au sol, l'échelle collée à son flanc ; chaque colonne est posée par le chunk qui la contient
			BlockState sp = pilier.defaultBlockState(), se = echelle.defaultBlockState();
			if (se.hasProperty(LadderBlock.FACING)) se = se.setValue(LadderBlock.FACING, versA);
			colonne(level, chunk, mp, pied, breche.getY() - 1, sp);
			colonne(level, chunk, mp, pied.relative(versA), breche.getY() - 1, se);   // l'échelle remplace aussi la dalle du haut
			// le coffre du moyeu, au fond de la salle annulaire
			BlockPos coffre = versMonde(0, -(R_ALESAGE + 3.5), 0);
			for (int k = 0; k < 12 && chunk.isInside(coffre); k++) {
				BlockPos sous = coffre.below();
				if (!level.getBlockState(sous).isAir()) {
					if (level.getBlockState(coffre).isAir()) poserCoffre(level, coffre, BUTIN_MOYEU, versA);
					break;
				}
				coffre = sous;
			}
		}

		/** 1.86 : lâché par le convoi aérien. Deux œillets de levage en haut du moyeu (un câble pend jusqu'au sol, l'autre est
		 *  rompu net) et une plaque de matricule rivetée « CŒUR · ROUE 7 » sur la face, au-dessus de l'alésage. */
		void levage(WorldGenLevel level, BoundingBox chunk, BlockPos.MutableBlockPos mp) {
			BlockState oeil = bloc("exposed_chiseled_airain").defaultBlockState(), chaine = Blocks.CHAIN.defaultBlockState();
			for (int s = -1; s <= 1; s += 2) {
				double w = surface(s * 10, R_MOYEU - 3) + 1;
				for (int du = -1; du <= 1; du++)
					for (int dv = 0; dv <= 1; dv++) {
						BlockPos q = versMonde(s * 10 + du, R_MOYEU - 3 + dv, w);
						if (chunk.isInside(q)) level.setBlock(q, oeil, 2);
					}
				BlockPos pied = versMonde(s * 10, R_MOYEU - 4, w + 1);
				if (s < 0) colonne(level, chunk, mp, pied, pied.getY(), chaine);           // celui-ci pend jusqu'au sol
				else if (chunk.isInside(new BlockPos(pied.getX(), chunk.minY(), pied.getZ())))
					for (int k = 0; k < 8; k++) { mp.set(pied.getX(), pied.getY() - k, pied.getZ()); if (level.getBlockState(mp).isAir()) level.setBlock(mp, chaine, 2); else break; }
			}
			// la plaque : quatre blocs côte à côte, tournés vers l'extérieur de la face
			Direction face = axeX ? Direction.SOUTH : Direction.EAST;
			for (int u = -2; u <= 1; u++) {
				double w = surface(u, R_ALESAGE + 6) + 1;
				BlockPos q = versMonde(u * (axeX ? -1 : 1), R_ALESAGE + 6, w);
				if (!chunk.isInside(q) || !level.getBlockState(q).isAir()) continue;
				level.setBlock(q, Plaque.BLOC.get().defaultBlockState().setValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING, face), 2);
				if (level.getBlockEntity(q) instanceof Plaque.BE be) { be.ligne1 = "CŒUR"; be.ligne2 = "ROUE 7"; be.fini = 2; be.setChanged(); }
			}
		}
		/** La face +w du rouage en (u, v) : dernier w plein en partant de l'extérieur. */
		double surface(double u, double v) {
			for (double w = EP_MOYEU / 2.0 + 6; w > -EP_MOYEU; w -= .5) if (role(u, v, w) != VIDE && role(u, v, w) != CREUX) return w;
			return EP_MOYEU / 2.0;
		}

		/** Une colonne de blocs du haut vers le sol (s'arrête au premier bloc plein sous le haut), si elle est dans ce chunk. */
		void colonne(WorldGenLevel level, BoundingBox chunk, BlockPos.MutableBlockPos mp, BlockPos c, int haut, BlockState s) {
			if (!chunk.isInside(new BlockPos(c.getX(), chunk.minY(), c.getZ()))) return;
			for (int y = haut; y > level.getMinBuildHeight() + 1; y--) {
				mp.set(c.getX(), y, c.getZ());
				if (y < haut && !level.getBlockState(mp).canBeReplaced()) break;
				level.setBlock(mp, s, 2);
			}
		}

		/** Sur la dent la plus haute, un coffre : la récompense de l'ascension. */
		void coffreSommet(WorldGenLevel level, BoundingBox chunk, BlockPos.MutableBlockPos mp, RandomSource random) {
			if (dentSommet < 0) return;
			double a = (dentSommet + .5) * 2 * Math.PI / DENTS;
			BlockPos p = versMonde(Math.cos(a) * (R_TETE - 3), Math.sin(a) * (R_TETE - 3), 0);
			if (!chunk.isInside(new BlockPos(p.getX(), chunk.minY(), p.getZ()))) return;
			int top = Math.min(level.getMaxBuildHeight() - 2, getBoundingBox().maxY());
			for (int y = top; y > p.getY() - 20; y--) {
				mp.set(p.getX(), y, p.getZ());
				if (!level.getBlockState(mp).isAir() && !level.getBlockState(mp).is(Blocks.CHAIN)) {
					BlockPos c = mp.above().immutable();
					if (level.getBlockState(c).isAir()) {
						// le socle sous le coffre est toujours plein (l'usure a pu y faire un trou)
						level.setBlock(mp, bloc("exposed_chiseled_airain").defaultBlockState(), 2);
						poserCoffre(level, c, BUTIN_SOMMET, axeX ? Direction.SOUTH : Direction.EAST);
					}
					return;
				}
			}
		}

		void poserCoffre(WorldGenLevel level, BlockPos p, ResourceKey<LootTable> butin, Direction face) {
			level.setBlock(p, Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, face), 2);
			RandomizableContainer.setBlockEntityLootTable(level, RandomSource.create(graine ^ p.asLong()), p, butin);
		}
	}
}
