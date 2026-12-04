package fr.chatmort.airain.fonderie;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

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
import net.minecraft.world.level.block.Rotation;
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
 * 1.83 : giga-structures construites en voxels ; 1.86 : viaduc ferroviaire et indices visuels (maquettes outils/lot29 de la branche sauvegarde) :
 * le dirigeable impérial échoué ("airship"), la foreuse abyssale ("drill") et l'automate titan foudroyé ("titan").
 * Chacune est bâtie une fois dans son repère (x long, y haut, z large ; y = 0 au sol), tournée d'un quart de tour au hasard,
 * puis posée chunk par chunk en s'adaptant au relief (Tectonic) : site refusé si trop pentu, dans l'eau ou trop haut ;
 * fondations prolongées jusqu'au sol, terrain dégagé sous les bâtiments, épave enfoncée dans le sol.
 */
public final class GigaStructures {
	private GigaStructures() {}

	// ------------------------------------------------------------------ enregistrement (un seul type, la forme est dans le JSON)
	public static final DeferredRegister<StructureType<?>> TYPES = DeferredRegister.create(Registries.STRUCTURE_TYPE, AirainMod.ID);
	public static final DeferredRegister<StructurePieceType> PIECES = DeferredRegister.create(Registries.STRUCTURE_PIECE, AirainMod.ID);
	public static final DeferredHolder<StructureType<?>, StructureType<Giga>> TYPE = TYPES.register("giga", () -> () -> Giga.CODEC);
	public static final DeferredHolder<StructurePieceType, StructurePieceType> PIECE = PIECES.register("giga",
		() -> (StructurePieceType.ContextlessType) Piece::new);

	public static void charger(IEventBus bus) { TYPES.register(bus); PIECES.register(bus); }

	static final ResourceKey<LootTable> TRESOR = ResourceKey.create(Registries.LOOT_TABLE, ResourceLocation.fromNamespaceAndPath("kubejs", "chests/giga_tresor"));
	static final ResourceKey<LootTable> RARE = ResourceKey.create(Registries.LOOT_TABLE, ResourceLocation.fromNamespaceAndPath("kubejs", "chests/rouage_sommet"));

	// ------------------------------------------------------------------ codes des voxels
	/** Rôles d'airain avant patine ; après patine : 16 + étage * 3 + rôle. */
	static final byte BLOC = 1, CUT = 2, CISELE = 3;
	static final byte FER = 4, LAITON = 5, VERRE = 6, TOILE = 7, TOILE2 = 8, CHARBON = 9, FEU = 10, OEIL = 11, ARDOISE = 12, AIR = 14;
	static final byte ECHELLE = 40, PILIER = 41, COFFRE = 42, COFFRE_RARE = 43;
	// 1.90 : coffres qui gardent un plan impérial (en plus d'un tirage du trésor)
	static final byte PLAN_LAVOIR = 60, PLAN_RAFFINERIE = 61, PLAN_TRIAGE = 62;
	static boolean coffre(byte c) { return c == COFFRE || c == COFFRE_RARE || c == PLAN_LAVOIR || c == PLAN_RAFFINERIE || c == PLAN_TRIAGE; }
	static ResourceKey<LootTable> table(byte c) {
		String t = switch (c) { case COFFRE_RARE -> "chests/rouage_sommet"; case PLAN_LAVOIR -> "chests/plan_lavoir";
			case PLAN_RAFFINERIE -> "chests/plan_raffinerie"; case PLAN_TRIAGE -> "chests/plan_triage"; default -> "chests/giga_tresor"; };
		return ResourceKey.create(Registries.LOOT_TABLE, ResourceLocation.fromNamespaceAndPath("kubejs", t));
	}
	// 1.86 : le viaduc (traverses, rails, pierre des culées, caisses du train)
	static final byte BOIS = 44, RAIL = 45, PIERRE = 46, CAISSE = 47;
	// 1.86 : indices visuels des giga (paratonnerres, câbles, barricade réfractaire, nacelle rangée)
	static final byte PARATONNERRE = 48, CHAINE = 49, SIEGE = 50, CARTE = 51, SACS = 52, PALISSADE = 53, FANION = 54;
	// 1.89 : chaufferie de la foreuse (lampe suspendue, échelle contre une chaudière tournée vers le nord)
	static final byte LAMPE = 55, ECHELLE_N = 56;

	/** Ce que chaque forme demande au terrain. */
	enum Forme {
		// portée du sondage, pente tolérée, hauteur du sommet au-dessus du sol
		AIRSHIP(80, 20, 100), DRILL(40, 16, 136), TITAN(55, 20, 134);
		final int portee, pente, sommet;
		Forme(int portee, int pente, int sommet) { this.portee = portee; this.pente = pente; this.sommet = sommet; }
		static Forme de(String k) { return switch (k) { case "airship" -> AIRSHIP; case "drill" -> DRILL; default -> TITAN; }; }
	}

	// ------------------------------------------------------------------ la structure : sonde le relief et choisit le site
	public static class Giga extends Structure {
		public static final MapCodec<Giga> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(settingsCodec(i),
			Codec.STRING.fieldOf("kind").forGetter(g -> g.kind)).apply(i, Giga::new));
		final String kind;
		public Giga(StructureSettings s, String kind) { super(s); this.kind = kind; }

		@Override
		protected Optional<GenerationStub> findGenerationPoint(GenerationContext ctx) {
			if (kind.equals("viaduct")) return siteViaduc(ctx);
			Forme f = Forme.de(kind);
			ChunkPos c = ctx.chunkPos();
			int x = c.getMiddleBlockX(), z = c.getMiddleBlockZ();
			ChunkGenerator g = ctx.chunkGenerator();
			// 25 points sur l'emprise ; sol = moyenne, le plus bas compte double ; refus dans l'eau
			int bas = Integer.MAX_VALUE, haut = Integer.MIN_VALUE, somme = 0;
			for (int i = -2; i <= 2; i++)
				for (int j = -2; j <= 2; j++) {
					int px = x + i * f.portee / 2, pz = z + j * f.portee / 2;
					int h = g.getFirstOccupiedHeight(px, pz, Heightmap.Types.WORLD_SURFACE_WG, ctx.heightAccessor(), ctx.randomState());
					if (h - g.getFirstOccupiedHeight(px, pz, Heightmap.Types.OCEAN_FLOOR_WG, ctx.heightAccessor(), ctx.randomState()) > 2) return Optional.empty();
					bas = Math.min(bas, h); haut = Math.max(haut, h); somme += h;
				}
			int sol = (somme + bas) / 26;   // ajusté pour l'épave plus bas
			if (sol <= g.getSeaLevel() || haut - bas > f.pente) return Optional.empty();
			// la limite de construction est lue dans le monde (320, ou 640 avec la grande hauteur de Tectonic)
			if (sol + f.sommet > ctx.heightAccessor().getMaxBuildHeight() - 2) return Optional.empty();
			RandomSource r = ctx.random();
			int rot = r.nextInt(4);
			long graine = r.nextLong();
			int fond = ctx.heightAccessor().getMinBuildHeight() + 6 - sol;     // la foreuse descend jusque-là
			if (f == Forme.AIRSHIP) {
				// 1.89 : le nez de l'épave est planté dans le sol ; on cale la hauteur sur le terrain le plus bas sous l'avant
				int nez = Integer.MAX_VALUE;
				for (int lx = 50; lx <= 90; lx += 10)
					for (int lz = -12; lz <= 12; lz += 12) {
						int[] w = Piece.tourner(rot, lx, lz);
						nez = Math.min(nez, g.getFirstOccupiedHeight(x + w[0], z + w[1], Heightmap.Types.WORLD_SURFACE_WG, ctx.heightAccessor(), ctx.randomState()));
					}
				sol = Math.min(sol, nez) - 3;
			}
			BlockPos p = new BlockPos(x, sol, z);
			return Optional.of(new GenerationStub(p, b -> b.addPiece(Piece.creer(kind, p, rot, graine, fond, new int[0]))));
		}

		/** Viaduc : sonde les deux axes autour du point et garde celui où le sol se creuse le plus entre deux rives.
		 *  Tablier au ras de la rive la plus basse ; refus si le creux fait moins de 18 blocs ou la traversée plus de 224. */
		Optional<GenerationStub> siteViaduc(GenerationContext ctx) {
			ChunkPos c = ctx.chunkPos();
			int x = c.getMiddleBlockX(), z = c.getMiddleBlockZ();
			ChunkGenerator g = ctx.chunkGenerator();
			int[] meilleur = null; int axeM = 0, profM = 0, tabM = 0;
			for (int axe = 0; axe < 2; axe++) {
				int[] P = new int[N_V];
				for (int i = 0; i < N_V; i++) {
					int t = -DEMI_V + i * PAS_V;
					P[i] = g.getFirstOccupiedHeight(axe == 0 ? x + t : x, axe == 0 ? z : z + t, Heightmap.Types.WORLD_SURFACE_WG, ctx.heightAccessor(), ctx.randomState());
				}
				// le creux doit être près du point (48 blocs)
				int iF = -1;
				for (int i = 0; i < N_V; i++) if (Math.abs(-DEMI_V + i * PAS_V) <= 48 && (iF < 0 || P[i] < P[iF])) iF = i;
				int gauche = Integer.MIN_VALUE, droite = Integer.MIN_VALUE;
				for (int i = 0; i < iF; i++) gauche = Math.max(gauche, P[i]);
				for (int i = iF + 1; i < N_V; i++) droite = Math.max(droite, P[i]);
				if (gauche == Integer.MIN_VALUE || droite == Integer.MIN_VALUE) continue;
				int tab = Math.min(gauche, droite) - 1;
				int ia = iF, ib = iF;
				while (ia > 0 && P[ia] < tab) ia--;
				while (ib < N_V - 1 && P[ib] < tab) ib++;
				int a = -DEMI_V + ia * PAS_V, b = -DEMI_V + ib * PAS_V, prof = tab - P[iF];
				if (prof < 18 || b - a < 60 || b - a > 224) continue;
				if (tab <= g.getSeaLevel() + 8 || tab + 24 > ctx.heightAccessor().getMaxBuildHeight() - 2) continue;
				// une rivière au fond, oui ; un lac ou la mer, non
				int px = axe == 0 ? x + a + (iF - ia) * PAS_V : x, pz = axe == 0 ? z : z + a + (iF - ia) * PAS_V;
				if (P[iF] - g.getFirstOccupiedHeight(px, pz, Heightmap.Types.OCEAN_FLOOR_WG, ctx.heightAccessor(), ctx.randomState()) > 6) continue;
				if (meilleur == null || prof > profM) {
					int[] pr = new int[N_V + 3];
					for (int i = 0; i < N_V; i++) pr[i] = P[i] - tab;
					pr[N_V] = a; pr[N_V + 1] = b; pr[N_V + 2] = -DEMI_V + iF * PAS_V;
					meilleur = pr; axeM = axe; profM = prof; tabM = tab;
				}
			}
			if (meilleur == null) return Optional.empty();
			final int[] profil = meilleur;
			int rot = axeM == 0 ? 0 : 1;                  // le repère local suit la voie : x du monde, ou z (quart de tour)
			long graine = ctx.random().nextLong();
			BlockPos p = new BlockPos(x, tabM, z);
			return Optional.of(new GenerationStub(p, bd -> bd.addPiece(Piece.creer(kind, p, rot, graine, 0, profil))));
		}

		@Override public StructureType<?> type() { return TYPE.get(); }
	}

	// ------------------------------------------------------------------ monde de voxels et primitives (mêmes que les maquettes)
	static final class Vox {
		final HashMap<Long, Byte> m = new HashMap<>();
		static long k(int x, int y, int z) { return ((long) (x + 4096) << 40) | ((long) (y + 4096) << 20) | (z + 4096); }
		static int kx(long k) { return (int) ((k >>> 40) & 0xFFFFF) - 4096; }
		static int ky(long k) { return (int) ((k >>> 20) & 0xFFFFF) - 4096; }
		static int kz(long k) { return (int) (k & 0xFFFFF) - 4096; }
		void set(double x, double y, double z, byte c) { m.put(k((int) Math.round(x), (int) Math.round(y), (int) Math.round(z)), c); }
		boolean has(int x, int y, int z) { return m.containsKey(k(x, y, z)); }
		void boite(int x0, int x1, int y0, int y1, int z0, int z1, byte c, boolean creux) {
			for (int x = x0; x <= x1; x++)
				for (int y = y0; y <= y1; y++)
					for (int z = z0; z <= z1; z++) {
						if (creux && x0 < x && x < x1 && y0 < y && y < y1 && z0 < z && z < z1) continue;
						m.put(k(x, y, z), c);
					}
		}
		/** Cylindre le long de 'x', 'y' ou 'z' ; (c0, c1) = centre dans les deux autres axes, dans l'ordre (y, z), (x, z) ou (x, y). */
		void cylindre(char axe, double c0, double c1, double r, int a0, int a1, byte c, double rIn) {
			int R = (int) (r + 1);
			for (int t = a0; t <= a1; t++)
				for (int i = -R; i <= R; i++)
					for (int j = -R; j <= R; j++) {
						double d = Math.hypot(i, j);
						if (d > r + .5 || d <= rIn + .5) continue;
						switch (axe) {
							case 'x' -> set(t, c0 + i, c1 + j, c);
							case 'y' -> set(c0 + i, t, c1 + j, c);
							default -> set(c0 + i, c1 + j, t, c);
						}
					}
		}
		void ligne(double[] p0, double[] p1, double r, byte c) {
			int L = Math.max(1, (int) (dist(p0, p1) * 1.5));
			int R = (int) (r + 1);
			for (int s = 0; s <= L; s++) {
				double t = (double) s / L;
				double cx = p0[0] + (p1[0] - p0[0]) * t, cy = p0[1] + (p1[1] - p0[1]) * t, cz = p0[2] + (p1[2] - p0[2]) * t;
				for (int i = -R; i <= R; i++)
					for (int j = -R; j <= R; j++)
						for (int l = -R; l <= R; l++)
							if (i * i + j * j + l * l <= r * r + .3) set(cx + i, cy + j, cz + l, c);
			}
		}
		void ellipsoide(int cx, int cy, int cz, double rx, double ry, double rz, byte c, double coque) {
			for (int x = -(int) rx - 1; x <= (int) rx + 1; x++)
				for (int y = -(int) ry - 1; y <= (int) ry + 1; y++)
					for (int z = -(int) rz - 1; z <= (int) rz + 1; z++) {
						double d = (x / rx) * (x / rx) + (y / ry) * (y / ry) + (z / rz) * (z / rz);
						if (d <= 1 && (coque == 0 || d > (1 - coque) * (1 - coque))) m.put(k(cx + x, cy + y, cz + z), c);
					}
		}
		/** Pose un objet local tourné de 'tangage' (autour de z) puis 'lacet' (autour de y) ; échantillonnage inverse, sans trous. */
		void poserTourne(Vox local, int px, int py, int pz, double tangage, double lacet) {
			if (local.m.isEmpty()) return;
			double ct = Math.cos(tangage), st = Math.sin(tangage), cl = Math.cos(lacet), sl = Math.sin(lacet);
			int R = 0;
			for (long key : local.m.keySet()) R = Math.max(R, Math.max(Math.abs(kx(key)), Math.max(Math.abs(ky(key)), Math.abs(kz(key)))));
			R += 2;
			for (int x = -R; x <= R; x++)
				for (int y = -R; y <= R; y++)
					for (int z = -R; z <= R; z++) {
						double x1 = x * cl - z * sl, z1 = x * sl + z * cl;
						double xl = x1 * ct + y * st, yl = -x1 * st + y * ct;
						Byte c = local.m.get(k((int) Math.round(xl), (int) Math.round(yl), (int) Math.round(z1)));
						if (c != null) m.put(k(px + x, py + y, pz + z), c);
					}
		}
		static double dist(double[] a, double[] b) { return Math.sqrt((a[0] - b[0]) * (a[0] - b[0]) + (a[1] - b[1]) * (a[1] - b[1]) + (a[2] - b[2]) * (a[2] - b[2])); }
	}
	static double[] p(double x, double y, double z) { return new double[] {x, y, z}; }
	static double frac(double v) { return v - Math.floor(v); }

	/** Patine de l'airain (le pied rougit, coulures) et trous d'usure au-dessus du sol, comme le rouage géant. */
	static void patiner(Vox v, long graine, double haut, double trous) {
		RouageGeant.Bruit pa = new RouageGeant.Bruit(graine * 17 + 3), us = new RouageGeant.Bruit(graine * 31 + 7);
		List<Long> retirer = new ArrayList<>();
		for (Map.Entry<Long, Byte> e : v.m.entrySet()) {
			byte c = e.getValue();
			if (c < BLOC || c > CISELE) continue;
			long key = e.getKey(); int x = Vox.kx(key), y = Vox.ky(key), z = Vox.kz(key);
			if (trous > 0 && y > 0 && us.fbm(x + 300, y + 300, z + 300, 7) > 1 - trous) { retirer.add(key); continue; }
			double pt = pa.fbm(x * 1.8, y * .35, z * 1.8, 10) * .6 + pa.fbm(x + 50, y + 50, z + 50, 22) * .4;
			double h = Math.max(-1, Math.min(1, y / haut));
			double q = pt * .55 + (1 - h) * .55;
			int etage = q > .74 ? 3 : q > .57 ? 2 : q > .40 ? 1 : 0;
			e.setValue((byte) (16 + etage * 3 + (c - 1)));
		}
		for (long k : retirer) v.m.remove(k);
	}

	// ------------------------------------------------------------------ le dirigeable impérial échoué
	static Vox dirigeable(long graine) {
		RouageGeant.Bruit b = new RouageGeant.Bruit(graine * 13 + 5), b2 = new RouageGeant.Bruit(graine * 7 + 1);
		final int RX = 92, RY = 22;
		Vox loc = new Vox();
		// enveloppe et carcasse : membrures tous les 12 blocs, 12 longerons ; toile arrachée par plaques
		for (int x = -RX; x <= RX; x++) {
			double kk = 1 - (x / (double) RX) * (x / (double) RX);
			if (kk <= 0) continue;
			double r = RY * Math.sqrt(kk);
			int R = (int) r + 1;
			for (int y = -R; y <= R; y++)
				for (int z = -R; z <= R; z++) {
					double d = Math.hypot(y, z);
					if (!(r - 1.3 < d && d <= r + .3)) continue;
					double a = Math.atan2(y, z);
					boolean membrure = Math.floorMod(x, 12) == 0;
					boolean longeron = Math.abs(frac(a * 12 / (2 * Math.PI)) - .5) > .44;
					boolean dechire = b.fbm(x, y, z, 14) > .56 || (x > 40 && b2.fbm(x, y, z, 9) > .5);
					if (membrure || longeron) loc.set(x, y, z, membrure ? CUT : BLOC);
					else if (!dechire) loc.set(x, y, z, Math.floorMod(Math.floorDiv(x, 6), 2) == 1 ? TOILE : TOILE2);
				}
		}
		// empennage en croix à l'arrière
		for (int s = -1; s <= 1; s += 2)
			for (int x = -RX + 2; x < -RX + 30; x++) {
				int n = Math.max(0, (int) (17 - (x + RX - 2) * .55));
				for (int t = 0; t < n; t++) {
					byte c = x % 4 != 0 ? BLOC : CUT;
					loc.set(x, s * (RY * .45 + t), 0, c); loc.set(x, 0, s * (RY * .45 + t), c);
				}
			}
		// nacelle de commandement, porte sur le flanc, haubans
		loc.boite(-20, 26, -RY - 12, -RY - 3, -6, 6, BLOC, true);
		loc.boite(-21, 27, -RY - 3, -RY - 2, -7, 7, CUT, false);
		for (int x = -18; x < 26; x += 3)
			for (int y = -RY - 8; y <= -RY - 7; y++) { loc.set(x, y, -6, VERRE); loc.set(x, y, 6, VERRE); }
		loc.boite(27, 32, -RY - 11, -RY - 4, -5, 5, VERRE, false);
		loc.boite(-3, -1, -RY - 11, -RY - 9, 6, 6, AIR, false);
		for (int x = -16; x <= 16; x += 16)
			for (int s = -1; s <= 1; s += 2) loc.ligne(p(x, -RY - 2, s * 6), p(x, -RY + 3, s * 9), .4, FER);
		// quatre moteurs sur bras, hélices à quatre pales (une tordue)
		int[][] moteurs = {{-30, 1}, {-30, -1}, {10, 1}, {10, -1}};
		for (int[] mo : moteurs) {
			int mx = mo[0], s = mo[1], zc = s * (RY + 10);
			boolean tordu = mx == 10 && s == -1;
			loc.ligne(p(mx, -6, s * (RY - 2)), p(mx, -6, zc), 1, CUT);
			loc.cylindre('x', -6, zc, 3.5, mx - 6, mx + 6, BLOC, -1);
			loc.cylindre('x', -6, zc, 4, mx - 2, mx - 2, CISELE, -1);
			for (int q = 0; q < 4; q++) {
				double a = q * Math.PI / 2 + (tordu ? .7 : 0);
				int tord = tordu && q == 1 ? 4 : 0;
				loc.ligne(p(mx - 8, -6, zc), p(mx - 8 + tord, -6 + 9 * Math.sin(a), zc + 9 * Math.cos(a)), .5, LAITON);
			}
		}
		// la nacelle rangée en ordre (aucun combat) : postes de pilotage et sièges, table des cartes, caisses arrimées
		final int sol = -RY - 11;
		for (int z = -3; z <= 3; z += 3) { loc.set(24, sol, z, BOIS); loc.set(23, sol, z, SIEGE); }
		loc.boite(8, 12, sol, sol, -1, 1, BOIS, false); loc.boite(8, 12, sol + 1, sol + 1, -1, 1, CARTE, false);
		loc.set(6, sol, 0, SIEGE); loc.set(14, sol, 0, SIEGE);
		for (int x = -18; x <= -8; x++) { loc.set(x, sol, -5, CAISSE); loc.set(x, sol, 5, CAISSE); if (x % 2 == 0) { loc.set(x, sol + 1, -5, CAISSE); loc.set(x, sol + 1, 5, CAISSE); } }
		// pose : nez vers +x, plongé de 20° dans le sol
		Vox v = new Vox();
		double t = Math.toRadians(-20);
		int py = 36;
		v.poserTourne(loc, 0, py, 0, t, 0);
		// le coffre de la nacelle, posé après la rotation pour ne jamais être doublé ni perdu
		double xl = 0, yl = -RY - 11;
		int cx = (int) Math.round(xl * Math.cos(t) - yl * Math.sin(t)), cy = (int) Math.round(xl * Math.sin(t) + yl * Math.cos(t)) + py;
		v.set(cx, cy - 1, 0, CUT); v.set(cx, cy, 0, PLAN_RAFFINERIE); v.set(cx, cy + 1, 0, AIR);
		patiner(v, graine, 70, .05);
		return v;
	}

	// ------------------------------------------------------------------ la foreuse abyssale
	static Vox foreuse(long graine, int fond) {
		final int H = 110, RP = 7;
		Vox v = new Vox();
		// le puits est vidé du fond jusqu'au-dessus du sol (le reste l'écrase ensuite)
		v.cylindre('y', 0, 0, RP, fond, 10, AIR, -1);
		// derrick : quatre montants qui convergent, ceintures et croisillons tous les 12 blocs
		for (int y = 0; y <= H; y++) {
			double d = 17 - 13.0 * y / H;
			for (int sx = -1; sx <= 1; sx += 2)
				for (int sz = -1; sz <= 1; sz += 2)
					for (int a = 0; a <= 1; a++)
						for (int c = 0; c <= 1; c++) v.set(sx * (d - a), y, sz * (d - c), CUT);
		}
		for (int y0 = 0; y0 < H; y0 += 12) {
			int y1 = Math.min(H, y0 + 12);
			double a0 = 17 - 13.0 * y0 / H, a1 = 17 - 13.0 * y1 / H;
			for (int x = (int) -a1; x <= (int) a1; x++)
				for (int s = -1; s <= 1; s += 2) { v.set(x, y1, s * a1, CISELE); v.set(s * a1, y1, x, CISELE); }
			for (int s = -1; s <= 1; s += 2) {
				v.ligne(p(-a0, y0, s * a0), p(a1, y1, s * a1), .5, BLOC); v.ligne(p(a0, y0, s * a0), p(-a1, y1, s * a1), .5, BLOC);
				v.ligne(p(s * a0, y0, -a0), p(s * a1, y1, a1), .5, BLOC); v.ligne(p(s * a0, y0, a0), p(s * a1, y1, -a1), .5, BLOC);
			}
		}
		// plates-formes à 40 et 80, garde-corps
		for (int yp = 40; yp <= 80; yp += 40) {
			int d = (int) (17 - 13.0 * yp / H) + 3;
			for (int x = -d; x <= d; x++)
				for (int z = -d; z <= d; z++) {
					int m = Math.max(Math.abs(x), Math.abs(z));
					if (m >= d - 4 && Math.hypot(x, z) > 3) v.set(x, yp, z, CUT);
					if (m == d) v.set(x, yp + 1, z, FER);
				}
		}
		// couronne : la grande roue de poulie, un rouage
		v.boite(-6, 6, H, H + 1, -6, 6, CISELE, false);
		for (int y = H + 2; y < H + 24; y++)
			for (int z = -11; z <= 11; z++) {
				double r = Math.hypot(y - (H + 13), z), a = Math.atan2(y - H - 13, z);
				double sec = Math.PI / 3, am = a - Math.floor(a / sec) * sec;
				if ((7 < r && r < 10.5) || (r < 10.5 && am < .25) || r < 2.5) { v.set(-2, y, z, CUT); v.set(-1, y, z, CUT); }
				if (10.5 <= r && r < 12.5 && frac(a * 24 / (2 * Math.PI)) < .5) { v.set(-2, y, z, CISELE); v.set(-1, y, z, CISELE); }
			}
		// train de tiges jusqu'à la tête de forage
		for (int y = fond + 14; y < H + 13; y++) { v.set(0, y, 0, FER); v.set(1, y, 0, FER); }
		// les câbles du puits filent vers le bas depuis la poulie, comme aux stations de capsules ; tambour de treuil au bord
		for (int y = fond + 20; y < H + 12; y++) { v.set(-2, y, 2, CHAINE); v.set(2, y, 2, CHAINE); v.set(0, y, -2, CHAINE); }
		v.cylindre('z', 16, 4, 4, 10, 14, BOIS, -1); v.cylindre('z', 16, 4, 4.4, 9, 9, CISELE, -1); v.cylindre('z', 16, 4, 4.4, 15, 15, CISELE, -1);
		v.boite(15, 17, 0, 1, 8, 16, CUT, false);
		v.ligne(p(16, 8, 12), p(3, 22, 2), .3, CHAINE);
		// cuvelage en anneaux tous les 16 blocs, escalier en spirale (un tour tous les 36 blocs), rampe
		for (int y = fond; y <= 0; y++) {
			if (Math.floorMod(y, 16) <= 1)
				for (int a = 0; a < 360; a += 2) v.set((RP + 1) * Math.cos(Math.toRadians(a)), y, (RP + 1) * Math.sin(Math.toRadians(a)), CISELE);
			double ang = -y * 2 * Math.PI / 36;
			for (int k = 0; k < 3; k++)
				for (double da = 0; da <= .17; da += .08) v.set((RP - k) * Math.cos(ang + da), y, (RP - k) * Math.sin(ang + da), CUT);
			if (y % 3 == 0) v.set((RP - 3) * Math.cos(ang), y + 1, (RP - 3) * Math.sin(ang), FER);
		}
		// tête de forage abandonnée au fond : un cône vrillé ; le coffre rare à côté, la récompense de la descente
		for (int y = fond; y < fond + 14; y++) {
			double rr = 1 + (y - fond) * .42;
			for (int x = -6; x <= 6; x++)
				for (int z = -6; z <= 6; z++) {
					if (Math.hypot(x, z) > rr) continue;
					double a = Math.atan2(z, x) + (y - fond) * .5, q = Math.PI / 2;
					v.set(x, y, z, a - Math.floor(a / q) * q < .5 ? CISELE : CUT);
				}
		}
		v.set(4, fond - 1, -4, CUT); v.set(4, fond, -4, COFFRE_RARE);
		// surface : salle des chaudières (porte, fenêtres, coffre), deux cheminées, deux réservoirs, conduites, margelle
		v.boite(26, 48, 0, 0, -12, 12, CUT, false);
		v.boite(26, 48, 1, 16, -12, 12, BLOC, true); v.boite(25, 49, 17, 18, -13, 13, CUT, false);
		for (int x = 28; x < 47; x += 4) for (int y : new int[] {6, 7, 8, 11, 12, 13}) v.set(x, y, -12, VERRE);
		v.boite(36, 38, 1, 4, 12, 12, AIR, false);
		v.set(30, 1, 8, PLAN_LAVOIR);                 // le poste du chauffeur garde le plan du lavoir
		// 1.89 : la chaufferie meublée, arrêtée le jour 412 (maquette lot29/foreuse_chaufferie.py)
		for (int cx = 32; cx <= 42; cx += 10) {
			v.cylindre('z', cx, 6, 4.5, -7, 7, BLOC, -1);                              // chaudière couchée
			for (int z = -5; z <= 5; z += 5) v.cylindre('z', cx, 6, 5, z, z, CISELE, -1);
			v.boite(cx - 3, cx + 3, 1, 5, -9, -8, FER, false);                         // foyer en fonte, éteint
			for (int x = cx - 2; x <= cx + 2; x++) for (int y = 2; y <= 3; y++) v.set(x, y, -10, (x + y) % 2 != 0 ? CHARBON : FER);
			v.cylindre('y', cx, 0, 2, 11, 16, BLOC, -1);                               // carneau vers la cheminée
			v.boite(cx - 3, cx + 3, 1, 1, -7, 7, CISELE, false);                       // berceau
			v.set(cx, 11, -3, LAITON);                                                 // soupape
		}
		v.boite(35, 39, 9, 9, -6, 6, CUT, false);                                      // passerelle entre les dômes
		for (int y = 1; y <= 9; y++) { v.set(37, y, 8, PILIER); v.set(37, y, 7, ECHELLE_N); }   // échelle contre un poteau
		for (int x = 27; x <= 46; x++)                                                 // soute à charbon contre le mur nord
			for (int y = 1; y <= 3 - Math.abs(x - 37) / 7; y++) { v.set(x, y, 10, CHARBON); v.set(x, y, 11, CHARBON); }
		v.ligne(p(27, 14, 0), p(46, 14, 0), 1, LAITON);                                // conduite de vapeur au plafond
		for (int cx = 32; cx <= 42; cx += 10) v.ligne(p(cx, 11, 0), p(cx, 14, 0), .8, LAITON);
		v.set(28, 1, -6, BOIS); v.set(28, 2, -6, CARTE); v.set(29, 1, -6, SIEGE);         // poste du chauffeur, feuille de quart
		v.set(46, 1, -10, CAISSE); v.set(46, 1, -9, CAISSE); v.set(45, 1, -10, CAISSE); v.set(46, 1, 9, CAISSE); v.set(46, 2, -10, CAISSE);
		for (int x = 30; x <= 44; x += 7) { v.set(x, 15, -4, CHAINE); v.set(x, 14, -4, LAMPE); }
		for (int cx = 32; cx <= 42; cx += 10) { v.cylindre('y', cx, 0, 2.5, 19, 44, BLOC, -1); v.cylindre('y', cx, 0, 3.2, 44, 46, CISELE, -1); }
		for (int cz = -30; cz <= 30; cz += 60) {
			int sg = cz > 0 ? 1 : -1;
			v.cylindre('y', 0, cz, 7.5, 1, 22, BLOC, 6.4);
			for (int y = 6; y <= 18; y += 6) v.cylindre('y', 0, cz, 8, y, y, CISELE, 7);
			v.ellipsoide(0, 23, cz, 7.5, 4, 7.5, CUT, .25);
			v.ligne(p(0, 10, cz - 8 * sg), p(0, 10, 18 * sg), 1, LAITON);
		}
		v.ligne(p(25, 8, 0), p(17, 8, 0), 1.2, LAITON); v.ligne(p(17, 8, 0), p(8, 3, 0), 1.2, LAITON);
		for (int a = 0; a < 360; a += 2)
			for (int r = RP + 1; r <= RP + 2; r++) v.set(r * Math.cos(Math.toRadians(a)), 1, r * Math.sin(Math.toRadians(a)), CISELE);
		patiner(v, graine, 60, .10);
		return v;
	}

	// ------------------------------------------------------------------ l'automate titan foudroyé
	// 1.89 : plus aucune sphère (Liam : « bonhomme de neige ») ; carrosserie de machine à pans coupés (maquette lot29/titan_v2.py)
	static boolean octo(double i, double j, double r) { return Math.max(Math.abs(i), Math.max(Math.abs(j), (Math.abs(i) + Math.abs(j)) / Math.sqrt(2))) <= r + .3; }

	/** Membre à section octogonale entre p0 et p1, frettes ciselées tous les 8 blocs. */
	static void poutre(Vox v, double[] p0, double[] p1, double r, byte m) {
		double[] d = {p1[0] - p0[0], p1[1] - p0[1], p1[2] - p0[2]};
		double L = Vox.dist(p0, p1);
		double[] a = {d[0] / L, d[1] / L, d[2] / L};
		double[] up = Math.abs(a[1]) < .9 ? new double[] {0, 1, 0} : new double[] {1, 0, 0};
		double[] e1 = {a[1] * up[2] - a[2] * up[1], a[2] * up[0] - a[0] * up[2], a[0] * up[1] - a[1] * up[0]};
		double n1 = Math.sqrt(e1[0] * e1[0] + e1[1] * e1[1] + e1[2] * e1[2]);
		e1[0] /= n1; e1[1] /= n1; e1[2] /= n1;
		double[] e2 = {a[1] * e1[2] - a[2] * e1[1], a[2] * e1[0] - a[0] * e1[2], a[0] * e1[1] - a[1] * e1[0]};
		int[] lo = new int[3], hi = new int[3];
		for (int i = 0; i < 3; i++) { lo[i] = (int) Math.floor(Math.min(p0[i], p1[i]) - r - 2); hi[i] = (int) Math.ceil(Math.max(p0[i], p1[i]) + r + 2); }
		for (int x = lo[0]; x <= hi[0]; x++)
			for (int y = lo[1]; y <= hi[1]; y++)
				for (int z = lo[2]; z <= hi[2]; z++) {
					double qx = x - p0[0], qy = y - p0[1], qz = z - p0[2];
					double t = qx * a[0] + qy * a[1] + qz * a[2];
					if (t < -1 || t > L + 1) continue;
					double i = qx * e1[0] + qy * e1[1] + qz * e1[2], j = qx * e2[0] + qy * e2[1] + qz * e2[2];
					boolean frette = (t % 8) < 1.2 && t > 0 && t < L - 2;
					if (octo(i, j, r)) {
						boolean arete = !octo(i, j, r - 1) && Math.round(t) % 4 == 0 && Math.abs(Math.abs(i) - Math.abs(j)) < 1;
						v.m.put(Vox.k(x, y, z), frette || arete ? CISELE : m);
					} else if (frette && octo(i, j, r + 1)) v.m.put(Vox.k(x, y, z), CISELE);
				}
	}

	/** Articulation : un axe le long de x et deux flasques, au lieu d'une boule. */
	static void charniere(Vox v, double cx, double cy, double cz, double r, int larg) {
		int x0 = (int) Math.round(cx);
		v.cylindre('x', cy, cz, r, x0 - larg, x0 + larg, CISELE, -1);
		v.cylindre('x', cy, cz, r * .45, x0 - larg - 2, x0 + larg + 2, LAITON, -1);
		for (int s = -1; s <= 1; s += 2) v.cylindre('x', cy, cz, r + 1.5, Math.min(x0 + s * (larg - 1), x0 + s * larg), Math.max(x0 + s * (larg - 1), x0 + s * larg), BLOC, -1);
	}

	/** Demi-largeur (x) et demi-profondeur (z) du torse à la hauteur y : chaudière à pans, évasée vers les épaules. */
	static double torseX(double y) { return 21 + 9 * (y - 54) / 46; }
	static double torseZ(double y) { return 15 + 4 * (y - 54) / 46; }
	/** z de la face avant du torse. */
	static double avantTorse(double y) { return -2 - torseZ(y) - 1; }

	static Vox titan(long graine) {
		Vox v = new Vox();
		// bassin : caisson, charnières de hanches
		v.boite(-19, 19, 38, 52, -11, 11, BLOC, false);
		v.boite(-20, 20, 50, 53, -12, 12, CISELE, false);
		for (int s = -1; s <= 1; s += 2) charniere(v, s * 13, 45, 0, 8, 7);
		// jambe droite : genou levé, pied à plat devant ; vérin de laiton sur la cuisse
		poutre(v, p(13, 45, 0), p(13, 42, -38), 7.5, BLOC); charniere(v, 13, 42, -38, 8, 7);
		poutre(v, p(13, 42, -38), p(13, 7, -42), 6.5, BLOC);
		v.boite(5, 21, 0, 7, -56, -32, BLOC, false); v.boite(5, 21, 7, 9, -40, -32, CISELE, false);
		v.ligne(p(22, 47, -4), p(22, 42, -30), 1.6, LAITON);
		// jambe gauche : genou au sol, tibia couché vers l'arrière, orteils pliés
		poutre(v, p(-13, 45, 0), p(-13, 8, -8), 7.5, BLOC); charniere(v, -13, 8, -8, 8, 7);
		poutre(v, p(-13, 8, -8), p(-13, 7, 34), 6.5, BLOC);
		v.boite(-21, -5, 0, 14, 34, 42, BLOC, false);
		v.ligne(p(-22, 43, -2), p(-22, 12, -10), 1.6, LAITON);
		// torse : chaudière à pans coupés, creuse (la salle des machines), trois ceintures rivetées
		for (int y = 54; y <= 100; y++) {
			double rx = torseX(y), rz = torseZ(y);
			double ep = 2.2 / Math.max(rx, rz);
			for (int x = -(int) rx - 2; x <= (int) rx + 2; x++)
				for (int z = -(int) rz - 4; z <= (int) rz + 2; z++) {
					double X = x / rx, Z = (z + 2) / rz, f = Math.max(Math.abs(X), Math.max(Math.abs(Z), (Math.abs(X) + Math.abs(Z)) / 1.42));
					if (f <= 1 && (f > 1 - ep || y == 54 || y == 100)) v.m.put(Vox.k(x, y, z), BLOC);   // fond et dessus fermés
				}
		}
		for (int y = 64; y <= 88; y += 12) {
			double rx = torseX(y) + .9, rz = torseZ(y) + .9;
			for (int x = -(int) rx - 1; x <= (int) rx + 1; x++)
				for (int z = -(int) rz - 3; z <= (int) rz + 1; z++) {
					double X = x / rx, Z = (z + 2) / rz, f = Math.max(Math.abs(X), Math.max(Math.abs(Z), (Math.abs(X) + Math.abs(Z)) / 1.42));
					if (f > .9 && f <= 1) v.m.put(Vox.k(x, y, z), CISELE);
				}
		}
		v.cylindre('y', 0, 0, 17, 50, 54, BLOC, -1);
		// col : collerette octogonale
		for (int y = 100; y < 104; y++)
			for (int x = -10; x <= 10; x++)
				for (int z = -8; z <= 12; z++) if (octo(x, z - 2, 9) && !octo(x, z - 2, 6)) v.m.put(Vox.k(x, y, z), CISELE);
		// hublots carrés rivetés et grille du foyer qui rougeoie encore
		int[][] hublots = {{-12, 86}, {12, 86}, {0, 93}};
		for (int[] h : hublots)
			for (int dx = -4; dx <= 4; dx++)
				for (int dy = -4; dy <= 4; dy++) {
					double z = avantTorse(h[1] + dy);
					if (Math.max(Math.abs(dx), Math.abs(dy)) <= 2) v.set(h[0] + dx, h[1] + dy, z + 1, VERRE);
					else v.set(h[0] + dx, h[1] + dy, z, CISELE);
				}
		for (int dx = -7; dx <= 7; dx++)
			for (int dy = 60; dy < 70; dy++) v.set(dx, dy, avantTorse(dy) + 1, dx % 2 == 0 && dy % 3 != 0 ? FEU : FER);
		// salle des machines : plancher, chaudière verticale, deux grands rouages, passerelle annulaire, coffre rare
		v.cylindre('y', 0, -2, 16, 57, 57, CUT, -1);
		v.cylindre('y', 0, 2, 5.5, 58, 96, LAITON, -1); v.cylindre('y', 0, 2, 6.2, 58, 60, CISELE, -1);
		for (int y = 70; y <= 84; y += 14) v.cylindre('y', 0, 2, 6.3, y, y, CISELE, -1);
		int[][] rouages = {{-14, 70, 9}, {12, 80, 7}};
		for (int[] g : rouages) {
			int gr = g[2];
			for (int dy = -gr - 2; dy <= gr + 2; dy++)
				for (int dz = -gr - 2; dz <= gr + 2; dz++) {
					double r = Math.hypot(dy, dz), a = Math.atan2(dy, dz);
					if (r <= gr || (r <= gr + 2 && frac(a * 12 / (2 * Math.PI)) < .5))
						if (!(2 < r && r < gr - 2 && frac(a * 6 / (2 * Math.PI)) > .3)) v.set(g[0], g[1] + dy, -2 + dz, CUT);
				}
		}
		for (int a = 0; a < 360; a += 3)
			for (int r = 19; r <= 21; r++) v.set(r * Math.cos(Math.toRadians(a)), 76, -2 + r * Math.sin(Math.toRadians(a)) * .68, CUT);
		v.set(6, 58, -8, COFFRE_RARE);
		// épaules : plaques étagées (spalières) et charnières
		int[][] plaques = {{12, 4}, {10, 3}, {8, 3}};
		for (int s = -1; s <= 1; s += 2) {
			for (int k = 0; k < 3; k++) {
				int w = plaques[k][0], h = plaques[k][1], y0 = 98 + k * 3;
				v.boite(s * 31 - w, s * 31 + w, y0, y0 + h - 1, -1 - w, -1 + w, k == 1 ? CISELE : BLOC, false);
			}
			charniere(v, s * 31, 92, -1, 7, 6);
		}
		// bras droit posé, le poing au sol
		poutre(v, p(31, 92, -1), p(38, 64, -12), 6.5, BLOC); charniere(v, 38, 64, -12, 7, 6);
		poutre(v, p(38, 64, -12), p(40, 14, -30), 6, BLOC);
		v.boite(32, 48, 0, 14, -38, -22, BLOC, false); v.boite(32, 48, 14, 16, -38, -22, CISELE, false);
		for (int k = 0; k < 4; k++) v.boite(32 + k * 4, 34 + k * 4, 0, 4, -40, -38, CISELE, false);
		v.ligne(p(44, 88, -2), p(45, 66, -10), 1.4, LAITON);
		// bras gauche arraché : moignon déchiqueté, câbles qui pendent, le bras gisant à côté
		for (int k = 0; k < 14; k++) {
			double a = k * 2 * Math.PI / 14;
			v.ligne(p(-35, 92 + 4 * Math.sin(a), -1 + 4 * Math.cos(a)), p(-40 - 3 * (k % 3), 90 + 6 * Math.sin(a), -1 + 6 * Math.cos(a)), .6, CISELE);
		}
		for (int z = -3; z <= 4; z += (z == -3 ? 4 : 3)) v.ligne(p(-38, 88, z), p(-41, 66 + z * 2, z - 2), .4, FER);
		Vox bras = new Vox();
		poutre(bras, p(0, 0, 0), p(34, 0, 0), 6.5, BLOC); charniere(bras, 34, 0, 0, 7, 6);
		poutre(bras, p(34, 0, 0), p(66, 0, -6), 6, BLOC); bras.boite(64, 80, -7, 7, -14, 2, BLOC, false);
		v.poserTourne(bras, -60, 6, 20, Math.toRadians(-4), Math.toRadians(-120));
		// tête affaissée : cabine rivetée à pans coupés, visière en fente (un œil luit encore), crête
		for (int y = 104; y < 126; y++) {
			double t = (y - 104) / 22.0, r = t < .75 ? 11 : 11 - (t - .75) * 20;
			for (int x = -12; x <= 12; x++)
				for (int z = -17; z <= 8; z++) if (octo(x, z + 4, r)) v.m.put(Vox.k(x, y, z), y <= 105 ? CISELE : BLOC);
		}
		for (int x = -9; x <= 9; x++)
			for (int y = 114; y <= 115; y++)
				for (int z = -17; z < 0; z++) if (v.has(x, y, z)) { v.m.put(Vox.k(x, y, z), x >= 3 && x <= 7 ? OEIL : CHARBON); break; }
		v.boite(-1, 1, 122, 130, -6, 6, CISELE, false);
		// dos : deux cheminées et conduites
		for (int s = -1; s <= 1; s += 2) {
			v.cylindre('y', s * 10, 18, 3.5, 80, 132, BLOC, -1); v.cylindre('y', s * 10, 18, 4.2, 128, 132, CISELE, -1);
			v.ligne(p(s * 6, 66, 17), p(s * 18, 54, 12), 1.5, LAITON);
		}
		// la foudre : deux brûlures noires qui descendent du crâne sur la poitrine
		RandomSource r = RandomSource.create(graine);
		for (int sx : new int[] {3, -6}) {
			int x = sx;
			for (int y = 126; y > 52; y--) {
				if (r.nextInt(5) < 2) x += r.nextBoolean() ? 1 : -1;
				for (int z = -24; z < 0; z++) if (v.has(x, y, z)) { v.m.put(Vox.k(x, y, z), CHARBON); break; }
			}
		}
		// abattu par la révolte : trois paratonnerres de fortune câblés à ses jambes, barricade réfractaire en arc devant lui
		int[][] mats = {{-28, -62, 30, 13, 30, -40}, {48, -66, 34, 13, 26, -40}, {-38, 8, 26, -13, 12, -6}};
		for (int[] m : mats) {
			for (int y = 1; y < m[2]; y++) v.set(m[0], y, m[1], FER);
			v.set(m[0], m[2], m[1], PARATONNERRE);
			for (int y = 4; y < m[2]; y += 9) v.set(m[0] + 1, y, m[1], PALISSADE);
			v.ligne(p(m[0], m[2] - 2, m[1]), p(m[3], m[4], m[5]), .3, CHAINE);
		}
		for (int x = -40; x <= 60; x++) {
			int z = -76 + (int) Math.round(4 * Math.sin(x / 9.0)) + (x * x) / 400;
			v.set(x, 1, z, Math.floorMod(x, 5) == 0 ? BOIS : SACS); v.set(x, 2, z, Math.floorMod(x, 7) == 0 ? BOIS : SACS);
			if (Math.floorMod(x, 9) == 0) { v.ligne(p(x - 1, 1, z - 2), p(x + 1, 4, z + 2), .3, PALISSADE); v.ligne(p(x + 1, 1, z - 2), p(x - 1, 4, z + 2), .3, PALISSADE); }
			if (Math.floorMod(x, 33) == 7) { for (int y = 3; y < 8; y++) v.set(x, y, z, PALISSADE); v.set(x + 1, 7, z, FANION); v.set(x + 1, 6, z, FANION); v.set(x + 2, 7, z, FANION); }
		}
		patiner(v, graine, 70, .06);
		// accès : trappe dans le dos, passerelle, pilier et échelle depuis le sol (posés après l'usure)
		v.boite(-2, 2, 58, 61, 8, 19, AIR, false);
		v.boite(-1, 1, 57, 57, 8, 23, CUT, false);
		for (int y = 0; y < 57; y++) { v.m.put(Vox.k(0, y, 23), PILIER); v.m.put(Vox.k(0, y, 24), ECHELLE); }
		v.m.put(Vox.k(0, 57, 24), ECHELLE);
		return v;
	}

	// ------------------------------------------------------------------ la pièce : voxels tournés, posés chunk par chunk sur le vrai terrain
	// ------------------------------------------------------------------ le viaduc ferroviaire (maquette outils/lot32/viaduc_generique.py)
	static final int DEMI_V = 112, PAS_V = 4, N_V = 2 * DEMI_V / PAS_V + 1;

	/** Sol sous la voie à l'abscisse t, relatif au tablier (interpolé entre deux sondes). */
	static double solV(int[] pr, double t) {
		double u = Math.max(0, Math.min(N_V - 1.0001, (t + DEMI_V) / PAS_V));
		int i = (int) u; double f = u - i;
		return pr[i] * (1 - f) + pr[Math.min(N_V - 1, i + 1)] * f;
	}

	/** Un pont de la grande ligne de l'âge d'or. Jour 412 : un train de marchandises reste sur le tablier ; pendant le long sommeil
	 *  la travée rouillée au-dessus du point le plus bas cède : la locomotive pend à son attelage, deux wagons chargés derrière. */
	static Vox viaduc(long graine, int[] pr) {
		final int a = pr[N_V], b = pr[N_V + 1], tf = pr[N_V + 2];
		Vox v = new Vox();
		int n = Math.max(2, (int) Math.round((b - a) / 48.0));
		int[] appuis = new int[n + 1];
		for (int k = 0; k <= n; k++) appuis[k] = (int) Math.round(a + k * (b - a) / (double) n);
		int ib = 0;
		for (int k = 0; k < n; k++) if (appuis[k] <= tf) ib = k;
		final int pa = appuis[ib], pb = appuis[ib + 1];
		final double c0 = pa + (pb - pa) * .3, c1 = pa + (pb - pa) * .7;
		// tablier, poutres latérales en treillis, deux voies sur traverses
		for (int x = a - 10; x <= b + 10; x++) {
			for (int z = -7; z <= 7; z++) if (!casse(c0, c1, x, 0, z)) v.m.put(Vox.k(x, 0, z), Math.abs(z) < 7 ? CUT : CISELE);
			for (int zs = -7; zs <= 7; zs += 14)
				for (int y = 1; y < 10; y++) {
					if (casse(c0, c1, x, y, zs)) continue;
					double ph = Math.floorMod(x, 10) / 10.0;
					boolean treillis = Math.abs((y - 1) / 8.0 - ph) < .13 || Math.abs((y - 1) / 8.0 - (1 - ph)) < .13;
					if (y == 1 || y == 9 || Math.floorMod(x, 10) == 0 || treillis)
						v.m.put(Vox.k(x, y, zs), Math.floorMod(x, 10) == 0 && (y == 1 || y == 9) ? CISELE : BLOC);
				}
			for (int zc = -3; zc <= 3; zc += 6) {
				if (casse(c0, c1, x, 1, zc)) continue;
				if (Math.floorMod(x, 2) == 0) for (int dz = -2; dz <= 2; dz++) v.m.put(Vox.k(x, 0, zc + dz), BOIS);
				v.m.put(Vox.k(x, 1, zc - 1), RAIL); v.m.put(Vox.k(x, 1, zc + 1), RAIL);
			}
			if (Math.floorMod(x, 10) == 5 && !casse(c0, c1, x, -1, 0)) for (int z = -6; z <= 6; z++) v.m.put(Vox.k(x, -1, z), BLOC);
		}
		// culées de pierre sur chaque rive, jusqu'au sol
		for (int xr : new int[] {a, b})
			for (int x = xr - 4; x <= xr + 4; x++)
				for (int y = (int) solV(pr, x) - 2; y < 0; y++)
					for (int z = -8; z <= 8; z++) v.m.put(Vox.k(x, y, z), Math.floorMod(x + y, 4) != 0 ? PIERRE : ARDOISE);
		// piles en treillis riveté
		for (int k = 1; k < n; k++) {
			final int px = appuis[k];
			final int pied = (int) solV(pr, px) - 3, H = -pied;
			if (H < 4) continue;
			for (int y = pied; y < 0; y++) {
				double t = -y / (double) H, hx = 4 + 5 * t, hz = 7 + 6 * t;
				for (int sx = -1; sx <= 1; sx += 2)
					for (int sz = -1; sz <= 1; sz += 2)
						for (int dx = 0; dx <= 1; dx++)
							for (int dz = 0; dz <= 1; dz++) v.set(px + sx * (hx - dx), y, sz * (hz - dz), CUT);
				if (Math.floorMod(-y, 12) == 0) {
					for (int x = (int) (px - hx); x <= (int) (px + hx); x++) { v.m.put(Vox.k(x, y, (int) -hz), CISELE); v.m.put(Vox.k(x, y, (int) hz), CISELE); }
					for (int z = (int) -hz; z <= (int) hz; z++) { v.m.put(Vox.k((int) (px - hx), y, z), CISELE); v.m.put(Vox.k((int) (px + hx), y, z), CISELE); }
				}
			}
			for (int y0 = 0; y0 > pied; y0 -= 12) {
				int y1 = Math.max(pied, y0 - 12);
				double t0 = -y0 / (double) H, t1 = -y1 / (double) H;
				double ax0 = 4 + 5 * t0, az0 = 7 + 6 * t0, ax1 = 4 + 5 * t1, az1 = 7 + 6 * t1;
				for (int sz = -1; sz <= 1; sz += 2) {
					v.ligne(p(px - ax0, y0, sz * az0), p(px + ax1, y1, sz * az1), .5, BLOC);
					v.ligne(p(px + ax0, y0, sz * az0), p(px - ax1, y1, sz * az1), .5, BLOC);
				}
				for (int sx = -1; sx <= 1; sx += 2) {
					v.ligne(p(px + sx * ax0, y0, -az0), p(px + sx * ax1, y1, az1), .5, BLOC);
					v.ligne(p(px + sx * ax0, y0, az0), p(px + sx * ax1, y1, -az1), .5, BLOC);
				}
			}
			v.boite(px - 11, px + 11, pied - 4, pied, -15, 15, ARDOISE, false);
			// contrefiches sous le tablier
			for (int s = -1; s <= 1; s += 2) {
				v.ligne(p(px + s * 5, -10, -6), p(px + s * 14, -1, -6), .5, BLOC);
				v.ligne(p(px + s * 5, -10, 6), p(px + s * 14, -1, 6), .5, BLOC);
			}
		}
		// arcs entre deux piles (pas contre les rives), aussi bas que le terrain le permet
		for (int k = 1; k + 1 < n; k++) {
			int p0 = appuis[k], p1 = appuis[k + 1];
			double d = Math.min(30, -Math.max(solV(pr, p0), solV(pr, p1)) - 4);
			if (d < 8) continue;
			for (int zs = -6; zs <= 6; zs += 12)
				for (int s = 0; s <= 100; s++) {
					double t = s / 100.0, x = p0 + (p1 - p0) * t;
					double y = -d + (d - 4) * (1 - (2 * t - 1) * (2 * t - 1));
					if (casse(c0, c1, x, y, zs) || (p0 == pa && c0 - 6 < x && x < c1 + 6)) continue;
					for (int dy = 0; dy < 4; dy++)
						for (int dz = 0; dz <= 1; dz++) v.set(x, y + dy, zs + (zs < 0 ? -dz : dz), dy == 1 ? CUT : BLOC);
					if (s % 10 == 5) for (int y2 = (int) y + 3; y2 < 0; y2++) v.set(x, y2, zs, FER);
				}
		}
		// moignons qui pendent sous la brèche
		v.ligne(p(c0 - 1, -2, -6), p(c0 + 5, -14, -6), 1, BLOC); v.ligne(p(c1 + 1, -2, 6), p(c1 - 5, -16, 6), 1, BLOC);
		// la locomotive pend au bord de la brèche, retenue par l'attelage
		Vox loco = new Vox();
		loco.cylindre('x', 4, 0, 3, -18, 0, FER, -1);
		for (int x : new int[] {-17, -12, -6}) loco.cylindre('x', 4, 0, 3.4, x, x, CISELE, -1);
		loco.cylindre('y', -15, 0, 1.2, 7, 10, FER, -1); loco.cylindre('y', -15, 0, 1.8, 10, 11, LAITON, -1);
		loco.cylindre('y', -8, 0, 1.3, 7, 8, LAITON, -1);
		loco.boite(1, 7, 0, 10, -4, 4, BLOC, true); loco.boite(1, 7, 11, 11, -5, 5, CUT, false);
		loco.boite(-19, 7, -1, 0, -3, 3, FER, false);
		for (int x : new int[] {-15, -9, -3, 3}) for (int z : new int[] {-4, 4}) loco.cylindre('z', x, -2, 2.4, z, z, FER, -1);
		loco.boite(8, 9, 0, 1, -1, 1, FER, false);
		int ic0 = (int) c0;
		v.poserTourne(loco, ic0 + 3, -10, -3, Math.toRadians(106), 0);
		v.ligne(p(c0 - 2, 1, -3), p(c0 + 1, -2, -3), .5, FER);
		Vox tender = new Vox();
		tender.boite(-6, 6, 0, 6, -4, 4, BLOC, true); tender.boite(-5, 5, 6, 6, -3, 3, CHARBON, false);
		v.poserTourne(tender, ic0 - 8, 3, -3, Math.toRadians(-12), 0);
		// deux wagons encore chargés derrière : caisses, puis lingots ; un coffre dans le premier
		for (int k = 0; k < 2; k++) {
			int x0 = ic0 - 24 - k * 16;
			v.boite(x0 - 6, x0 + 6, 2, 3, -6, 0, FER, false);
			v.boite(x0 - 5, x0 + 5, 4, 6, -5, -1, k == 0 ? CAISSE : LAITON, false);
		}
		v.m.put(Vox.k(ic0 - 24, 7, -3), PLAN_TRIAGE);     // le plan de la gare de triage, dans le premier wagon
		// un wagon tombé au fond, couché
		Vox wag = new Vox(); wag.boite(-8, 8, 0, 6, -4, 4, BLOC, true);
		v.poserTourne(wag, tf + 6, (int) solV(pr, tf) + 3, 10, Math.toRadians(18), Math.toRadians(35));
		patiner(v, graine, 50, .12);
		return v;
	}
	static boolean casse(double c0, double c1, double x, double y, double z) {
		return c0 + 2 * Math.sin(y * 1.7 + z * .9) < x && x < c1 + 2 * Math.sin(y * 1.3 - z * .7);
	}

	public static class Piece extends StructurePiece {
		final String kind;
		final BlockPos centre;
		final int rot, fond;
		final long graine;
		final int[] profil;          // viaduc : sol sous la voie, rives et point bas (vide pour les autres)
		private Vox vox;

		private Piece(String kind, BlockPos centre, int rot, long graine, int fond, int[] profil, Vox vox, BoundingBox bb) {
			super(PIECE.get(), 0, bb);
			this.kind = kind; this.centre = centre; this.rot = rot; this.graine = graine; this.fond = fond; this.profil = profil; this.vox = vox;
		}

		static Piece creer(String kind, BlockPos centre, int rot, long graine, int fond, int[] profil) {
			Vox v = construire(kind, graine, fond, profil);
			int x0 = Integer.MAX_VALUE, x1 = Integer.MIN_VALUE, y0 = Integer.MAX_VALUE, y1 = Integer.MIN_VALUE, z0 = Integer.MAX_VALUE, z1 = Integer.MIN_VALUE;
			for (long k : v.m.keySet()) {
				int[] w = tourner(rot, Vox.kx(k), Vox.kz(k));
				x0 = Math.min(x0, w[0]); x1 = Math.max(x1, w[0]); z0 = Math.min(z0, w[1]); z1 = Math.max(z1, w[1]);
				y0 = Math.min(y0, Vox.ky(k)); y1 = Math.max(y1, Vox.ky(k));
			}
			BoundingBox bb = new BoundingBox(centre.getX() + x0, centre.getY() + y0 - 1, centre.getZ() + z0,
				centre.getX() + x1, centre.getY() + y1, centre.getZ() + z1);
			return new Piece(kind, centre, rot, graine, fond, profil, v, bb);
		}

		/** Rechargement : la boîte vient de la sauvegarde, les voxels seront refaits seulement si un chunk reste à poser. */
		Piece(CompoundTag t) {
			super(PIECE.get(), t);
			kind = t.getString("kind"); centre = BlockPos.of(t.getLong("centre")); rot = t.getInt("rot"); graine = t.getLong("graine"); fond = t.getInt("fond");
			profil = t.getIntArray("profil");
		}

		@Override
		protected void addAdditionalSaveData(StructurePieceSerializationContext ctx, CompoundTag t) {
			t.putString("kind", kind); t.putLong("centre", centre.asLong()); t.putInt("rot", rot); t.putLong("graine", graine); t.putInt("fond", fond);
			t.putIntArray("profil", profil);
		}

		static Vox construire(String kind, long graine, int fond, int[] profil) {
			return switch (kind) { case "airship" -> dirigeable(graine); case "drill" -> foreuse(graine, fond);
				case "viaduct" -> viaduc(graine, profil); default -> titan(graine); };
		}
		synchronized Vox vox() { if (vox == null) vox = construire(kind, graine, fond, profil); return vox; }

		/** Quart de tour : mêmes conventions que Rotation (CLOCKWISE_90 : (x, z) -> (-z, x)). */
		static int[] tourner(int rot, int x, int z) {
			return switch (rot) { case 1 -> new int[] {-z, x}; case 2 -> new int[] {-x, -z}; case 3 -> new int[] {z, -x}; default -> new int[] {x, z}; };
		}
		static final Rotation[] ROTS = {Rotation.NONE, Rotation.CLOCKWISE_90, Rotation.CLOCKWISE_180, Rotation.COUNTERCLOCKWISE_90};

		static Block bloc(String ns, String id, Block secours) {
			Block b = BuiltInRegistries.BLOCK.get(ResourceLocation.fromNamespaceAndPath(ns, id));
			return b == Blocks.AIR ? secours : b;
		}
		BlockState etat(byte c) {
			if (c >= 16 && c < 28) {
				int etage = (c - 16) / 3, role = (c - 16) % 3;          // rôle : bloc, taillé, ciselé
				return RouageGeant.Piece.mats()[etage][role == 0 ? 2 : role == 1 ? 0 : 1];
			}
			Rotation r = ROTS[rot];
			return switch (c) {
				case BLOC, CUT, CISELE -> RouageGeant.Piece.mats()[1][c == BLOC ? 2 : c == CUT ? 0 : 1];
				case FER -> bloc("create", "industrial_iron_block", Blocks.POLISHED_DEEPSLATE).defaultBlockState();
				case LAITON -> bloc("create", "brass_casing", Blocks.CUT_COPPER).defaultBlockState();
				case VERRE -> Blocks.GLASS.defaultBlockState();
				case TOILE -> Blocks.WHITE_WOOL.defaultBlockState();
				case TOILE2 -> Blocks.LIGHT_GRAY_WOOL.defaultBlockState();
				case CHARBON -> Blocks.COAL_BLOCK.defaultBlockState();
				case FEU -> Blocks.MAGMA_BLOCK.defaultBlockState();
				case OEIL -> Blocks.SHROOMLIGHT.defaultBlockState();
				case ARDOISE -> Blocks.POLISHED_DEEPSLATE.defaultBlockState();
				case AIR -> Blocks.CAVE_AIR.defaultBlockState();
				case PILIER -> RouageGeant.Piece.bloc("exposed_airain_pillar").defaultBlockState();
				case ECHELLE -> {
					BlockState s = RouageGeant.Piece.bloc("exposed_airain_ladder").defaultBlockState();
					yield s.hasProperty(LadderBlock.FACING) ? s.setValue(LadderBlock.FACING, Direction.SOUTH).rotate(r) : s;
				}
				case ECHELLE_N -> {
					BlockState s = RouageGeant.Piece.bloc("exposed_airain_ladder").defaultBlockState();
					yield s.hasProperty(LadderBlock.FACING) ? s.setValue(LadderBlock.FACING, Direction.NORTH).rotate(r) : s;
				}
				case LAMPE -> {
					BlockState s = RouageGeant.Piece.bloc("exposed_airain_lantern").defaultBlockState();
					yield s.hasProperty(net.minecraft.world.level.block.state.properties.BlockStateProperties.HANGING)
						? s.setValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.HANGING, true) : s;
				}
				case BOIS -> Blocks.SPRUCE_PLANKS.defaultBlockState();
				case PARATONNERRE -> Blocks.LIGHTNING_ROD.defaultBlockState();
				case CHAINE -> Blocks.CHAIN.defaultBlockState();
				case SIEGE -> RouageGeant.Piece.bloc("imperial_chair").defaultBlockState();
				case CARTE -> Blocks.WHITE_CARPET.defaultBlockState();
				case SACS -> Blocks.SMOOTH_SANDSTONE.defaultBlockState();
				case PALISSADE -> Blocks.SPRUCE_FENCE.defaultBlockState();
				case FANION -> Blocks.PURPLE_WOOL.defaultBlockState();
				case PIERRE -> Blocks.STONE_BRICKS.defaultBlockState();
				case CAISSE -> Blocks.BARREL.defaultBlockState();
				case RAIL -> Blocks.RAIL.defaultBlockState().setValue(net.minecraft.world.level.block.RailBlock.SHAPE,
					rot % 2 == 0 ? net.minecraft.world.level.block.state.properties.RailShape.EAST_WEST : net.minecraft.world.level.block.state.properties.RailShape.NORTH_SOUTH);
				case COFFRE, COFFRE_RARE, PLAN_LAVOIR, PLAN_RAFFINERIE, PLAN_TRIAGE -> Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, Direction.SOUTH).rotate(r);
				default -> Blocks.STONE.defaultBlockState();
			};
		}

		@Override
		public void postProcess(WorldGenLevel level, StructureManager sm, ChunkGenerator gen, RandomSource random, BoundingBox chunk, ChunkPos cp, BlockPos pivot) {
			Vox v = vox();
			boolean epave = kind.equals("airship"), viaduc = kind.equals("viaduct");
			int cx = centre.getX(), cy = centre.getY(), cz = centre.getZ();
			int x0 = chunk.minX(), z0 = chunk.minZ();
			int yMin = level.getMinBuildHeight() + 1, yMax = level.getMaxBuildHeight() - 1;
			// le vrai sol de chaque colonne, lu avant de toucher à quoi que ce soit
			int[][] sol = new int[16][16], bas = new int[16][16], haut = new int[16][16];
			byte[][] matBas = new byte[16][16];
			for (int i = 0; i < 16; i++)
				for (int j = 0; j < 16; j++) {
					sol[i][j] = level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, x0 + i, z0 + j) - 1;
					bas[i][j] = Integer.MAX_VALUE; haut[i][j] = Integer.MIN_VALUE;
				}
			// premier passage : ce qui tombe dans ce chunk, plus bas et plus haut voxel de chaque colonne
			List<long[]> ici = new ArrayList<>();
			for (Map.Entry<Long, Byte> e : v.m.entrySet()) {
				long k = e.getKey();
				int[] w = tourner(rot, Vox.kx(k), Vox.kz(k));
				int wx = cx + w[0], wz = cz + w[1], wy = cy + Vox.ky(k);
				int i = wx - x0, j = wz - z0;
				if (i < 0 || i > 15 || j < 0 || j > 15 || wy < yMin || wy > yMax) continue;
				byte c = e.getValue();
				if (epave && wy <= sol[i][j] && !coffre(c)) continue;       // l'épave s'enfonce dans le terrain
				ici.add(new long[] {wx, wy, wz, c});
				if (c == AIR) continue;
				if (wy < bas[i][j]) { bas[i][j] = wy; matBas[i][j] = c; }
				haut[i][j] = Math.max(haut[i][j], wy);
			}
			if (ici.isEmpty()) return;
			BlockPos.MutableBlockPos mp = new BlockPos.MutableBlockPos();
			RandomSource rd = RandomSource.create(graine ^ cp.toLong());
			// bâtiments et colosse : terrain dégagé jusqu'à 6 blocs au-dessus du sol prévu, là où la structure se dresse
			if (!epave)
				for (int i = 0; i < 16; i++)
					for (int j = 0; j < 16; j++) {
						if (haut[i][j] <= cy || sol[i][j] <= cy) continue;
						for (int y = cy + 1; y <= Math.min(sol[i][j], cy + 6); y++) level.setBlock(mp.set(x0 + i, y, z0 + j), Blocks.AIR.defaultBlockState(), 2);
						level.setBlock(mp.set(x0 + i, cy, z0 + j), Blocks.COARSE_DIRT.defaultBlockState(), 2);
						sol[i][j] = cy;
					}
			// pose des voxels ; les coffres reçoivent leur butin
			for (long[] q : ici) {
				byte c = (byte) q[3];
				mp.set((int) q[0], (int) q[1], (int) q[2]);
				level.setBlock(mp, etat(c), 2);
				if (coffre(c)) RandomizableContainer.setBlockEntityLootTable(level, RandomSource.create(graine ^ mp.asLong()), mp.immutable(), table(c));
			}
			// sous ce qui flotte : fondations prolongées jusqu'au sol (colosse, foreuse), terre amoncelée (épave)
			for (int i = 0; i < 16; i++)
				for (int j = 0; j < 16; j++) {
					if (bas[i][j] == Integer.MAX_VALUE || bas[i][j] <= sol[i][j] + 1) continue;
					int ecart = bas[i][j] - sol[i][j];
					if (epave) {
						if (ecart > 4) continue;
						for (int y = sol[i][j] + 1; y < bas[i][j]; y++)
							level.setBlock(mp.set(x0 + i, y, z0 + j), (y == bas[i][j] - 1 ? Blocks.COARSE_DIRT : rd.nextInt(5) == 0 ? Blocks.GRAVEL : Blocks.DIRT).defaultBlockState(), 2);
					} else {
						if (bas[i][j] > cy + 2) continue;                       // seulement ce qui touchait le sol prévu
						if (viaduc && ecart > 12) continue;                     // viaduc : piles et culées seulement, pas sous le tablier
						BlockState s = etat(coffre(matBas[i][j]) ? CUT : matBas[i][j]);
						for (int y = bas[i][j] - 1; y > sol[i][j] && y >= yMin; y--) level.setBlock(mp.set(x0 + i, y, z0 + j), s, 2);
					}
				}
		}
	}
}
