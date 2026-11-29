package fr.chatmort.airain.fonderie;

import net.minecraft.nbt.CompoundTag;

/**
 * 1.73 : dessin d'un grand vitrail, de 1 × 1 à 6 × 6 blocs (16 pixels par bloc).
 * Mode Couches : jusqu'à 6 couches (motif, couleur) empilées comme sur une bannière.
 * Mode Scènes : une des 7 scènes de l'Empire, avec 4 couleurs réglables.
 * Le rendu pose les plombs entre deux couleurs, des losanges de plomb dans les fonds, des segments dans les bordures,
 * un léger relief sur chaque pièce de verre et le cadre doré du pourtour (mêmes règles que les maquettes).
 */
public final class VitrailDessin {
	private VitrailDessin() {}

	public static final int MAX = 6, COUCHES = 6;
	/** Les 16 couleurs (teinture), comme les petits vitraux. */
	public static final int[] COULEURS = {0xF9FFFE, 0xF9801D, 0xC74EBD, 0x3AB3DA, 0xFED83D, 0x80C71F, 0xF38BAA, 0x474F52,
		0x9D9D97, 0x169C9C, 0x8932B8, 0x3C44AA, 0x835432, 0x5E7C16, 0xB02E26, 0x1D1D21};
	public static final int BLANC = 0, ORANGE = 1, BLEU_CLAIR = 3, JAUNE = 4, GRIS = 7, GRIS_CLAIR = 8, VIOLET = 10, BLEU = 11,
		MARRON = 12, VERT = 13, ROUGE = 14, NOIR = 15, VERT_CLAIR = 5;
	public static final String[] MOTIFS = {"field", "border", "cross", "saltire", "rhombus", "roundel", "medallion", "chevron", "pales",
		"chief", "base", "per_pale", "per_fess", "bend", "gear", "crown", "flame", "hammers", "star", "twin_gears", "airship"};
	public static final String[] SCENES = {"gear", "crown", "flame", "engineer", "star", "twin_gears", "airship"};
	/** Couleurs par défaut des 4 rôles de chaque scène. */
	public static final int[][] ROLES = {{ROUGE, JAUNE, BLANC, ORANGE}, {BLEU, BLEU_CLAIR, BLANC, JAUNE}, {NOIR, ROUGE, ORANGE, JAUNE},
		{VERT, VERT_CLAIR, BLANC, GRIS}, {VIOLET, BLEU, BLANC, JAUNE}, {MARRON, ORANGE, GRIS_CLAIR, JAUNE}, {BLEU_CLAIR, ROUGE, BLANC, VERT}};
	private static final int PLOMB = 0xA8763C;
	private static final int[] CADRE = {0xFFF0C4, 0xE1BA6E, 0xA8763C, 0x5A3A1E};
	private static final int CHAMP = 1, BORD = 2;

	// ------------------------------------------------------------------ données (dans l'objet et dans les blocs posés)
	public static int largeur(CompoundTag d) { return Math.max(1, Math.min(MAX, d.getInt("w"))); }
	public static int hauteur(CompoundTag d) { return Math.max(1, Math.min(MAX, d.getInt("h"))); }
	public static CompoundTag defaut() {
		CompoundTag d = new CompoundTag();
		d.putInt("w", 3); d.putInt("h", 4); d.putInt("scene", -1);
		d.putIntArray("roles", ROLES[0].clone());
		d.putIntArray("couches", new int[] {0, ROUGE, 1, JAUNE, 6, BLANC, 14, ORANGE});
		return d;
	}
	/** Remet un dessin reçu dans les bornes (taille, motifs, couleurs, nombre de couches). */
	public static CompoundTag borne(CompoundTag in) {
		CompoundTag d = new CompoundTag();
		d.putInt("w", largeur(in)); d.putInt("h", hauteur(in));
		int sc = in.getInt("scene"); d.putInt("scene", sc < 0 || sc >= SCENES.length ? -1 : sc);
		int[] r = in.getIntArray("roles"), rr = new int[4];
		for (int i = 0; i < 4; i++) rr[i] = i < r.length ? Math.floorMod(r[i], 16) : 0;
		d.putIntArray("roles", rr);
		int[] c = in.getIntArray("couches"); int n = Math.min(COUCHES, c.length / 2);
		int[] cc = new int[n * 2];
		for (int i = 0; i < n; i++) { cc[2 * i] = Math.floorMod(c[2 * i], MOTIFS.length); cc[2 * i + 1] = Math.floorMod(c[2 * i + 1], 16); }
		d.putIntArray("couches", cc);
		return d;
	}
	/** Clé de cache (même dessin = même texture). */
	public static String cle(CompoundTag d) {
		d = borne(d);
		return d.getInt("w") + "x" + d.getInt("h") + "s" + d.getInt("scene") + "r" + java.util.Arrays.toString(d.getIntArray("roles"))
			+ "c" + java.util.Arrays.toString(d.getIntArray("couches"));
	}

	// ------------------------------------------------------------------ peinture sur-échantillonnée (4 × 4 points par pixel)
	private interface Forme { boolean dans(double x, double y); }
	private static final class Toile {
		final int W, H; final int[] col, genre;
		Toile(int W, int H) { this.W = W; this.H = H; col = new int[W * H]; genre = new int[W * H]; java.util.Arrays.fill(col, -1); }
		void peindre(int c, int g, Forme f) {
			for (int y = 0; y < H; y++)
				for (int x = 0; x < W; x++) {
					int n = 0;
					for (int j = 0; j < 4; j++) for (int i = 0; i < 4; i++) if (f.dans(x + (i + .5) / 4, y + (j + .5) / 4)) n++;
					if (n >= 8) { col[y * W + x] = c; genre[y * W + x] = g; }
				}
		}
	}
	private static boolean rond(double x, double y, double cx, double cy, double r) { return (x - cx) * (x - cx) + (y - cy) * (y - cy) < r * r; }
	private static boolean poly(double x, double y, double[] p) {
		boolean in = false;
		for (int i = 0, j = p.length / 2 - 1; i < p.length / 2; j = i++) {
			double xi = p[2 * i], yi = p[2 * i + 1], xj = p[2 * j], yj = p[2 * j + 1];
			if ((yi > y) != (yj > y) && x < (xj - xi) * (y - yi) / (yj - yi) + xi) in = !in;
		}
		return in;
	}
	private static boolean trait(double x, double y, double ax, double ay, double bx, double by, double w) {
		double dx = bx - ax, dy = by - ay, t = Math.max(0, Math.min(1, ((x - ax) * dx + (y - ay) * dy) / (dx * dx + dy * dy)));
		double px = ax + t * dx - x, py = ay + t * dy - y;
		return px * px + py * py < w * w / 4;
	}
	/** Point ramené dans le repère d'une forme tournée de a autour de (cx, cy). */
	private static double[] defait(double x, double y, double cx, double cy, double a) {
		double c = Math.cos(-a), s = Math.sin(-a), dx = x - cx, dy = y - cy;
		return new double[] {cx + dx * c - dy * s, cy + dx * s + dy * c};
	}
	// ---- emblèmes
	private static boolean rouage(double x, double y, double cx, double cy, double R, boolean trou) {
		if (trou && rond(x, y, cx, cy, R * .42)) return false;
		if (rond(x, y, cx, cy, R)) return true;
		for (int i = 0; i < 8; i++) {
			double[] q = defait(x, y, cx, cy, 2 * Math.PI * i / 8);
			double v = (q[1] - (cy - R * 1.32)) / (R * .52);          // 0 en haut de la dent, 1 au pied
			if (v >= 0 && v <= 1 && Math.abs(q[0] - cx) < R * (.2 + .1 * v)) return true;
		}
		return false;
	}
	private static boolean couronne(double x, double y, double cx, double cy, double s) {
		if (x > cx - s && x < cx + s && y > cy + s * .15 && y < cy + s * .55) return true;
		if (poly(x, y, new double[] {cx - s, cy + s * .2, cx - s, cy - s * .45, cx - s * .5, cy - s * .05, cx, cy - s * .6,
			cx + s * .5, cy - s * .05, cx + s, cy - s * .45, cx + s, cy + s * .2})) return true;
		return rond(x, y, cx - s, cy - s * .55, s * .13) || rond(x, y, cx, cy - s * .72, s * .13) || rond(x, y, cx + s, cy - s * .55, s * .13);
	}
	private static boolean flamme(double x, double y, double cx, double base, double h, double w) {
		double v = (base - y) / h;
		if (v < 0 || v > 1) return false;
		double larg = w * Math.pow(Math.sin(Math.PI * Math.min(1, v * 1.15)), .8) * Math.pow(1 - v, .35);
		double d = x - cx, g = w * .12 * Math.sin(v * 7), dr = w * .12 * Math.sin(v * 7 + 1.5);
		return d < larg + g && d > -larg + dr;
	}
	private static boolean marteaux(double x, double y, double cx, double cy, double s, boolean tete, boolean manche) {
		for (int sg = -1; sg <= 1; sg += 2) {
			double[] q = defait(x, y, cx, cy, sg * Math.PI / 4); double u = q[0] - cx, v = q[1] - cy;
			if (manche && Math.abs(u) < s * .05 && v > -s * .42 && v < s * .55) return true;
			if (tete && ((u > -s * .2 && u < s * .13 && v > -s * .6 && v < -s * .4) || (u >= s * .13 && u < s * .22 && v > -s * .56 && v < -s * .44))) return true;
		}
		return false;
	}
	private static boolean etoile(double x, double y, double cx, double cy, double R, double r, int n) {
		double[] p = new double[4 * n];
		for (int i = 0; i < 2 * n; i++) {
			double a = Math.PI * i / n - Math.PI / 2, rr = i % 2 == 0 ? R : r;
			p[2 * i] = cx + rr * Math.cos(a); p[2 * i + 1] = cy + rr * Math.sin(a);
		}
		return poly(x, y, p);
	}
	private static boolean dirigeable(double x, double y, double cx, double cy, double m) {
		double rx = m * .375, ry = m * .177, ex = (x - cx) / rx, ey = (y - cy) / ry;
		if (ex * ex + ey * ey < 1) return true;
		double fx = cx + rx * .78;
		if (poly(x, y, new double[] {fx, cy - ry * .25, cx + rx * 1.15, cy - ry * 1.1, cx + rx * 1.15, cy - ry * .25})) return true;
		if (poly(x, y, new double[] {fx, cy + ry * .25, cx + rx * 1.15, cy + ry * 1.1, cx + rx * 1.15, cy + ry * .25})) return true;
		if (x > cx - m * .125 && x < cx + m * .125 && y > cy + ry * 1.18 && y < cy + ry * 1.65) return true;             // nacelle
		return rond(x, y, cx - m * .21, cy + ry * 1.4, m * .04);                                                       // hélice
	}

	/** Silhouette de flamme (x de -1 à 1, y de 0 à la base à 1 en haut). */
	private static final double[] FLAMME = {0, 0, .5, .04, .82, .2, .95, .42, .88, .62, 1, .82, .66, .68, .55, .78, .42, .92, .18, 1, .24, .86, .12, .72,
		-.08, .62, -.28, .78, -.5, .95, -.48, .74, -.7, .6, -.95, .62, -.85, .42, -.92, .22, -.55, .04};

	/** Une couche du mode Couches. */
	private static void couche(Toile t, int motif, int c) {
		int W = t.W, H = t.H; double cx = W / 2.0, cy = H / 2.0, m = Math.min(W, H);
		switch (MOTIFS[motif]) {
			case "field" -> t.peindre(c, CHAMP, (x, y) -> true);
			case "border" -> t.peindre(c, BORD, (x, y) -> x < 4 || y < 4 || x > W - 4 || y > H - 4);
			case "cross" -> t.peindre(c, 0, (x, y) -> Math.abs(x - cx) < 2.5 || Math.abs(y - cy) < 2.5);
			case "saltire" -> t.peindre(c, 0, (x, y) -> trait(x, y, 0, 0, W, H, 5) || trait(x, y, W, 0, 0, H, 5));
			case "rhombus" -> t.peindre(c, 0, (x, y) -> Math.abs(x - cx) / cx + Math.abs(y - cy) / cy < .62);
			case "roundel" -> t.peindre(c, 0, (x, y) -> rond(x, y, cx, cy, m * .3));
			case "medallion" -> {
				t.peindre(JAUNE, 0, (x, y) -> rond(x, y, cx, cy, m * .31 + 2));
				t.peindre(c, 0, (x, y) -> rond(x, y, cx, cy, m * .31));
			}
			case "chevron" -> t.peindre(c, 0, (x, y) -> y > H * .45 && y > H * .37 + Math.abs(x - cx) * .9);
			case "pales" -> t.peindre(c, CHAMP, (x, y) -> ((int) (x / 8)) % 2 == 0);
			case "chief" -> t.peindre(c, CHAMP, (x, y) -> y < H * .2);
			case "base" -> t.peindre(c, CHAMP, (x, y) -> y > H * .82);
			case "per_pale" -> t.peindre(c, CHAMP, (x, y) -> x < cx);
			case "per_fess" -> t.peindre(c, CHAMP, (x, y) -> y < cy);
			case "bend" -> t.peindre(c, 0, (x, y) -> Math.abs(x - y * W / (double) H) < W * .14);
			case "gear" -> t.peindre(c, 0, (x, y) -> rouage(x, y, cx, cy, m * .2, true));
			case "crown" -> t.peindre(c, 0, (x, y) -> couronne(x, y, cx, cy, m * .21));
			case "flame" -> {   // flamme seule : silhouette à trois langues, dessinée à la main
				double b = cy + m * .38, fw = m * .3, fh = m * .72;
				double[] p = new double[FLAMME.length];
				for (int k = 0; k < FLAMME.length; k += 2) { p[k] = cx + FLAMME[k] * fw; p[k + 1] = b - FLAMME[k + 1] * fh; }
				t.peindre(c, 0, (x, y) -> poly(x, y, p));
			}
			case "hammers" -> t.peindre(c, 0, (x, y) -> marteaux(x, y, cx, cy, m * .52, true, true));
			case "star" -> t.peindre(c, 0, (x, y) -> etoile(x, y, cx, cy, m * .27, m * .115, 8));
			case "twin_gears" -> t.peindre(c, 0, (x, y) -> rouage(x, y, cx - m * .083, cy - m * .125, m * .177, true) || rouage(x, y, cx + m * .125, cy + m * .19, m * .1375, true));
			case "airship" -> t.peindre(c, 0, (x, y) -> dirigeable(x, y, cx, cy - m * .1, m));
			default -> {}
		}
	}

	/** Une des scènes complètes, aux couleurs r[0..3]. */
	private static void scene(Toile t, int s, int[] r) {
		int W = t.W, H = t.H; double cx = W / 2.0, cy = H / 2.0, m = Math.min(W, H);
		switch (SCENES[s]) {
			case "gear" -> {
				t.peindre(r[0], CHAMP, (x, y) -> true);
				t.peindre(r[1], BORD, (x, y) -> x < 4 || y < 4 || x > W - 4 || y > H - 4);
				t.peindre(r[1], 0, (x, y) -> rond(x, y, cx, cy, m * .31 + 2)); t.peindre(r[2], 0, (x, y) -> rond(x, y, cx, cy, m * .31));
				t.peindre(r[3], 0, (x, y) -> rouage(x, y, cx, cy, m * .2, false)); t.peindre(r[0], 0, (x, y) -> rond(x, y, cx, cy, m * .2 * .42));
			}
			case "crown" -> {
				t.peindre(r[0], CHAMP, (x, y) -> true);
				t.peindre(r[1], 0, (x, y) -> trait(x, y, 2, 2, W - 2, H - 2, 5) || trait(x, y, W - 2, 2, 2, H - 2, 5));
				t.peindre(JAUNE, 0, (x, y) -> rond(x, y, cx, cy, m * .29 + 2)); t.peindre(r[2], 0, (x, y) -> rond(x, y, cx, cy, m * .29));
				double s2 = m * .21;
				t.peindre(r[3], 0, (x, y) -> couronne(x, y, cx, cy + 1, s2));
				t.peindre(ROUGE, 0, (x, y) -> rond(x, y, cx - s2 * .55, cy + 1 + s2 * .35, s2 * .16) || rond(x, y, cx, cy + 1 + s2 * .35, s2 * .16) || rond(x, y, cx + s2 * .55, cy + 1 + s2 * .35, s2 * .16));
			}
			case "flame" -> {
				t.peindre(r[0], CHAMP, (x, y) -> true);
				double b = H * .78;
				t.peindre(r[1], 0, (x, y) -> flamme(x, y, cx, b, H * .62, W * .375));
				t.peindre(r[2], 0, (x, y) -> flamme(x, y, cx, b, H * .47, W * .27));
				t.peindre(r[3], 0, (x, y) -> flamme(x, y, cx, b, H * .27, W * .14));
				t.peindre(MARRON, 0, (x, y) -> y > b);
				t.peindre(r[0], 0, (x, y) -> y > b + 3 && y < H - 3 && ((int) x - 4) % 6 >= 0 && ((int) x - 4) % 6 < 2 && x > 4 && x < W - 2);
			}
			case "engineer" -> {
				t.peindre(r[0], CHAMP, (x, y) -> true); t.peindre(r[1], CHAMP, (x, y) -> ((int) (x / 8)) % 2 == 0);
				t.peindre(JAUNE, BORD, (x, y) -> x < 4 || y < 4 || x > W - 4 || y > H - 4);
				t.peindre(JAUNE, 0, (x, y) -> rond(x, y, cx, cy, m * .28 + 2)); t.peindre(r[2], 0, (x, y) -> rond(x, y, cx, cy, m * .28));
				t.peindre(MARRON, 0, (x, y) -> marteaux(x, y, cx, cy + 2, m * .39, false, true));
				t.peindre(r[3], 0, (x, y) -> marteaux(x, y, cx, cy + 2, m * .39, true, false));
			}
			case "star" -> {
				t.peindre(r[0], CHAMP, (x, y) -> true); t.peindre(r[1], CHAMP, (x, y) -> y < H * .22 || y > H * .78);
				t.peindre(JAUNE, 0, (x, y) -> rond(x, y, cx, cy, m * .31 + 2)); t.peindre(r[2], 0, (x, y) -> rond(x, y, cx, cy, m * .31));
				t.peindre(r[3], 0, (x, y) -> etoile(x, y, cx, cy, m * .27, m * .115, 8));
				t.peindre(ORANGE, 0, (x, y) -> etoile(x, y, cx, cy, m * .125, m * .054, 8));
				for (double sx : new double[] {W * .21, cx, W * .79})
					t.peindre(BLANC, 0, (x, y) -> Math.abs(x - sx) / 2.6 + Math.abs(y - H * .11) / 3.5 < 1);
			}
			case "twin_gears" -> {
				t.peindre(r[0], CHAMP, (x, y) -> true);
				t.peindre(r[1], BORD, (x, y) -> x < 4 || y < 4 || x > W - 4 || y > H - 4);
				t.peindre(r[2], CHAMP, (x, y) -> x > 8 && y > 8 && x < W - 8 && y < H - 8);
				t.peindre(r[3], 0, (x, y) -> rouage(x, y, cx - m * .083, cy - m * .125, m * .177, false));
				t.peindre(ORANGE, 0, (x, y) -> rouage(x, y, cx + m * .125, cy + m * .19, m * .1375, false));
				t.peindre(r[0], 0, (x, y) -> rond(x, y, cx - m * .083, cy - m * .125, m * .177 * .42) || rond(x, y, cx + m * .125, cy + m * .19, m * .1375 * .42));
			}
			case "airship" -> {
				t.peindre(r[0], CHAMP, (x, y) -> true);
				t.peindre(r[2], 0, (x, y) -> (y > H * .72 && y < H * .81) || rond(x, y, W * .19, H * .72, m * .1) || rond(x, y, W * .77, H * .73, m * .125) || rond(x, y, cx, H * .7, m * .083));
				t.peindre(r[3], CHAMP, (x, y) -> y > H * .81);
				double by = H * .375;
				t.peindre(r[1], 0, (x, y) -> dirigeable(x, y, cx, by, m) && !(x > cx - m * .125 && x < cx + m * .125 && y > by + m * .2) && !rond(x, y, cx - m * .21, by + m * .25, m * .04));
				t.peindre(JAUNE, 0, (x, y) -> Math.abs(y - by) < 1 && Math.abs(x - cx) < m * .33);
				t.peindre(MARRON, 0, (x, y) -> x > cx - m * .125 && x < cx + m * .125 && y > by + m * .21 && y < by + m * .29);
				t.peindre(GRIS, 0, (x, y) -> rond(x, y, cx - m * .21, by + m * .25, m * .04));
			}
			default -> {}
		}
	}

	/** Pixels ARGB du vitrail (largeur 16 × w, hauteur 16 × h). */
	public static int[] rendre(CompoundTag in) {
		CompoundTag d = borne(in);
		int W = 16 * d.getInt("w"), H = 16 * d.getInt("h");
		Toile t = new Toile(W, H);
		int sc = d.getInt("scene");
		if (sc >= 0) scene(t, sc, d.getIntArray("roles"));
		else {
			int[] c = d.getIntArray("couches");
			if (c.length == 0) t.peindre(BLANC, CHAMP, (x, y) -> true);
			for (int i = 0; i + 1 < c.length; i += 2) couche(t, c[i], c[i + 1]);
		}
		boolean[] plomb = new boolean[W * H];
		for (int y = 0; y < H; y++)
			for (int x = 0; x < W; x++) {
				int k = y * W + x, c = t.col[k];
				if ((x + 1 < W && t.col[k + 1] != c) || (y + 1 < H && t.col[k + W] != c)) plomb[k] = true;
				if (t.genre[k] == CHAMP && ((x + y) % 8 == 0 || Math.floorMod(x - y, 8) == 0)) plomb[k] = true;
				if (t.genre[k] == BORD && ((x % 8 == 0 && (y < 4 || y >= H - 4)) || (y % 8 == 0 && (x < 4 || x >= W - 4)))) plomb[k] = true;
			}
		int[] px = new int[W * H];
		for (int y = 0; y < H; y++)
			for (int x = 0; x < W; x++) {
				int k = y * W + x;
				if (plomb[k] || t.col[k] < 0) { px[k] = 0xFF000000 | PLOMB; continue; }
				double f = 1 + .08 * (((x * 7 + y * 13) % 11) / 10.0 - .5);
				if ((y > 0 && plomb[k - W]) || (x > 0 && plomb[k - 1])) f += .12;
				if ((y + 1 < H && plomb[k + W]) || (x + 1 < W && plomb[k + 1])) f -= .12;
				int c = COULEURS[t.col[k]], a = (t.col[k] == BLANC || t.col[k] == GRIS_CLAIR) ? 150 : 205;
				int r = clamp((c >> 16 & 255) * f), g = clamp((c >> 8 & 255) * f), b = clamp((c & 255) * f);
				px[k] = a << 24 | r << 16 | g << 8 | b;
			}
		for (int i = 0; i < W; i++) { px[i] = 0xFF000000 | CADRE[0]; px[W + i] = 0xFF000000 | CADRE[1]; px[(H - 2) * W + i] = 0xFF000000 | CADRE[2]; px[(H - 1) * W + i] = 0xFF000000 | CADRE[3]; }
		for (int j = 0; j < H; j++) { px[j * W] = 0xFF000000 | CADRE[0]; px[j * W + 1] = 0xFF000000 | CADRE[1]; px[j * W + W - 2] = 0xFF000000 | CADRE[2]; px[j * W + W - 1] = 0xFF000000 | CADRE[3]; }
		return px;
	}
	private static int clamp(double v) { return (int) Math.max(0, Math.min(255, v)); }
}
