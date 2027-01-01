package fr.chatmort.airain.effets.scene;

import static fr.chatmort.airain.effets.scene.Pinceau.*;
import static fr.chatmort.airain.effets.scene.SceneJugement.*;

import java.util.ArrayList;
import java.util.List;

import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import fr.chatmort.airain.effets.scene.SceneJugement.Etat;
import fr.chatmort.airain.effets.scene.Toile.M;

/**
 * 2.0 : les deux villes du sacre, pièce par pièce, et ce que les deux capitales ont en commun. Mêmes tirages que l'aperçu validé par Liam
 * le 1er janvier 2027 : la ville est identique chez tous les joueurs. Le joueur est à l'origine et regarde vers +z ; l'étendard est en (0, 0, CC).
 */
final class Cite {
	private Cite() {}
	static final float CC = 4.5f, RV = 31;

	/** Une pièce : son quartier, son rang (les plus proches du centre d'abord), sa place, sa taille, ses rotations, sa couleur, sa forme. */
	static final class Piece { int s, sens = 1; double ord, a, r, x, y, z, w, h, d, ry, rx, rz, f, h0; int c; }
	/** Le tirage au sort de l'aperçu, au nombre près. */
	static final class Sort { long g; Sort(long g) { this.g = g; } double n() { g = g * 16807 % 2147483647L; return g / 2147483647.0; } }
	static float[] teinte(int c) { return new float[] {(c >> 16 & 255) / 255f, (c >> 8 & 255) / 255f, (c & 255) / 255f}; }

	/** Ce que fait une pièce à cet instant : o[0] = décalage en hauteur, o[1] = taille (0 = absente), o[2] et o[3] = décalage de côté. */
	interface Bouge { void de(Piece p, float[] o); }
	/** La lumière de la scène, ajoutée à celle du soir : une lueur d'ambiance (am) et une lampe (k) placée en (0, y, z). */
	static final class Jour {
		final float[] c; final float k, am; final Vector3f l;
		Jour(float[] c, float k, float am, float y, float z) { this.c = c; this.k = k; this.am = am; l = new Vector3f(0, y, z).normalize(); }
		float de(Vector3f n, int i) { return lumiere(n, i) + plus(n, i); }
		float plus(Vector3f n, int i) { return L(TERRE[i], c[i] * .65f, .5f * n.y + .5f) * am + c[i] * .6f * k * Math.max(0, n.dot(l)); }
	}
	private static final float[] TERRE = {.416f, .29f, .188f};
	/** L'eau noire : sous la surface tout bleuit, tremble et s'assombrit ; juste au-dessus, elle éclaire (q). */
	record Eau(float t, float q) {
		void place(Vector3f p) { float s = cl(-p.y * .25f), y = p.y; p.x += s * .22f * sin(y * 1.3f + t * 2.3f); p.z += s * .16f * sin(y * 1.7f - t * 1.9f); }
		void teinte(float y, float[] c) { if (y < 0) { float k = cl(.16f - y * .022f, 0, .75f); c[0] = L(c[0], .05f, k); c[1] = L(c[1], .05f, k); c[2] = L(c[2], .17f, k); } else if (q > .01f) { float k = exp(-y * 3) * q; c[0] += .45f * k; c[1] += .75f * k; c[2] += k; } }
	}

	// ------------------------------------------------------------ les formes : boîte, prisme à six pans, flèche, éclat
	private static final float[][][] FORMES = {boite(), pans(.5f), pans(0), eclat()};
	static final int BOITE = 0, PRISME = 1, FLECHE = 2, ECLAT = 3;
	private static float[] face(float nx, float ny, float nz, float... p) { float[] f = new float[15]; System.arraycopy(p, 0, f, 0, 12); float n = (float) Math.sqrt(nx * nx + ny * ny + nz * nz); f[12] = nx / n; f[13] = ny / n; f[14] = nz / n; return f; }
	private static float[][] boite() { float a = -.5f, b = .5f; return new float[][] {face(1, 0, 0, b, a, b, b, a, a, b, b, a, b, b, b), face(-1, 0, 0, a, a, a, a, a, b, a, b, b, a, b, a), face(0, 1, 0, a, b, b, b, b, b, b, b, a, a, b, a), face(0, -1, 0, a, a, a, b, a, a, b, a, b, a, a, b), face(0, 0, 1, a, a, b, b, a, b, b, b, b, a, b, b), face(0, 0, -1, b, a, a, a, a, a, a, b, a, b, b, a)}; }
	private static float[][] pans(float haut) {
		List<float[]> l = new ArrayList<>(); float[] x = new float[7], z = new float[7]; for (int i = 0; i < 7; i++) { x[i] = sin(i / 6f * TAU); z[i] = cos(i / 6f * TAU); }
		for (int i = 0; i < 6; i++) { float m = (i + .5f) / 6 * TAU; l.add(face(sin(m), (.5f - haut) * .87f, cos(m), x[i] * .5f, -.5f, z[i] * .5f, x[i + 1] * .5f, -.5f, z[i + 1] * .5f, x[i + 1] * haut, .5f, z[i + 1] * haut, x[i] * haut, .5f, z[i] * haut)); }
		for (int s = -1; s < 2; s += 2) { float r = s < 0 ? .5f : haut; if (r > 0) for (int i = 0; i < 6; i += 3) l.add(face(0, s, 0, x[i] * r, s * .5f, z[i] * r, x[i + 1] * r, s * .5f, z[i + 1] * r, x[i + 2] * r, s * .5f, z[i + 2] * r, x[i + 3] * r, s * .5f, z[i + 3] * r)); }
		return l.toArray(new float[0][]);
	}
	private static float[][] eclat() { List<float[]> l = new ArrayList<>(); for (int a = -1; a < 2; a += 2) for (int b = -1; b < 2; b += 2) for (int c = -1; c < 2; c += 2) l.add(face(a, b, c, a * .5f, 0, 0, 0, b * .5f, 0, 0, 0, c * .5f, 0, 0, c * .5f)); return l.toArray(new float[0][]); }

	/** Un lot de pièces de même forme, prêtes à dessiner : leurs faces sont calculées une fois pour toutes. */
	static final class Lot {
		final Piece[] p; final float[][][] f; final float[][] c; final float[] t;
		Lot(List<Piece> l, int forme) {
			p = l.toArray(new Piece[0]); f = new float[p.length][][]; c = new float[p.length][]; t = new float[p.length]; Vector3f v = new Vector3f();
			for (int i = 0; i < p.length; i++) { Piece q = p[i]; Quaternionf r = new Quaternionf().rotationYXZ((float) q.ry, (float) q.rx, (float) q.rz); float[][] s = FORMES[forme]; f[i] = new float[s.length][]; c[i] = teinte(q.c); t[i] = (float) Math.sqrt(q.w * q.w + q.h * q.h + q.d * q.d) / 2;
				for (int j = 0; j < s.length; j++) { float[] o = f[i][j] = new float[15]; for (int k = 0; k < 12; k += 3) { v.set(s[j][k] * (float) q.w, s[j][k + 1] * (float) q.h, s[j][k + 2] * (float) q.d).rotate(r); o[k] = v.x; o[k + 1] = v.y; o[k + 2] = v.z; }
					v.set(s[j][12] / (float) q.w, s[j][13] / (float) q.h, s[j][14] / (float) q.d).rotate(r).normalize(); o[12] = v.x; o[13] = v.y; o[14] = v.z; } }
		}
		private final Vector3f[] q = {new Vector3f(), new Vector3f(), new Vector3f(), new Vector3f()}; private final Vector3f n = new Vector3f(), v = new Vector3f(), av = new Vector3f(); private final float[] o = new float[4], k = new float[3];
		/** m : où est le lot (null : à sa place) ; em : sa lueur propre ; op : son opacité ; eau : nul, ou l'eau noire sous la cité. */
		void va(Toile w, Matrix4f m, Jour j, float[] em, float op, Eau eau, Bouge b) {
			if (op < .01f) return; M mat = op > .99f ? M.PIERRE : M.PIERRE_T; w.droite.cross(w.haut, av).negate();
			for (int i = 0; i < p.length; i++) { o[0] = o[2] = o[3] = 0; o[1] = 1; if (b != null) b.de(p[i], o); if (o[1] < .005f) continue;
				float x = (float) p[i].x + o[2], y = (float) p[i].y + o[0], z = (float) p[i].z + o[3], g = o[1]; v.set(x, y, z); if (m != null) m.transformPosition(v); if (v.sub(w.oeil).dot(av) < -t[i] * 1.5f - 2) continue;
				for (float[] s : f[i]) { n.set(s[12], s[13], s[14]); q[0].set(x + s[0] * g, y + s[1] * g, z + s[2] * g); if (m != null) { m.transformDirection(n).normalize(); m.transformPosition(q[0]); }
					if (w.oeil.sub(q[0], v).dot(n) <= 0) continue; for (int a = 1; a < 4; a++) { q[a].set(x + s[a * 3] * g, y + s[a * 3 + 1] * g, z + s[a * 3 + 2] * g); if (m != null) m.transformPosition(q[a]); }
					float r0 = c[i][0] * j.de(n, 0) + em[0], g0 = c[i][1] * j.de(n, 1) + em[1], b0 = c[i][2] * j.de(n, 2) + em[2];
					for (int a = 0; a < 4; a++) { k[0] = r0; k[1] = g0; k[2] = b0; Vector3f e = q[a]; if (eau != null) { eau.teinte(e.y, k); eau.place(e); } w.s(mat, e.x, e.y, e.z, a == 1 || a == 2 ? 1 : 0, a > 1 ? 0 : 1, Math.min(1, k[0]), Math.min(1, k[1]), Math.min(1, k[2]), op); } } }
		}
		/** Les mêmes pièces en fenêtres allumées : une seule face, celle qui regarde dehors. */
		void fenetres(Toile w, Matrix4f m, float op, Eau eau, Bouge b) {
			if (op < .01f) return; w.droite.cross(w.haut, av).negate(); M mat = op > .99f ? M.VOXEL : M.VOXEL_T;
			for (int i = 0; i < p.length; i++) { o[0] = o[2] = o[3] = 0; o[1] = 1; b.de(p[i], o); if (o[1] < .005f) continue; float[] s = f[i][p[i].sens > 0 ? 4 : 5]; float x = (float) p[i].x + o[2], y = (float) p[i].y + o[0], z = (float) p[i].z + o[3], l = Math.min(1, o[1]), g = Math.max(1, o[1]);
				n.set(s[12], s[13], s[14]); q[0].set(x + s[0] * l, y + s[1] * l, z + s[2] * l); if (m != null) { m.transformDirection(n).normalize(); m.transformPosition(q[0]); } w.oeil.sub(q[0], v); if (v.dot(n) <= 0 || v.dot(av) > 2) continue;
				for (int a = 1; a < 4; a++) { q[a].set(x + s[a * 3] * l, y + s[a * 3 + 1] * l, z + s[a * 3 + 2] * l); if (m != null) m.transformPosition(q[a]); }
				for (int a = 0; a < 4; a++) { k[0] = c[i][0] * g; k[1] = c[i][1] * g; k[2] = c[i][2] * g; Vector3f e = q[a]; if (eau != null) { eau.teinte(e.y, k); eau.place(e); } w.s(mat, e.x, e.y, e.z, 0, 0, Math.min(1, k[0]), Math.min(1, k[1]), Math.min(1, k[2]), op); } }
		}
	}

	// ------------------------------------------------------------ la ville d'airain
	static final int BL = 0xe9e1d2, BL2 = 0xd6ccb8, RO = 0x8e2422, RO2 = 0x6a181a, OR = 0xd49a3c, CU = 0xa8642c, NO = 0x3a2a22, VIT = 0xffc766;
	/** Un clocher et sa grande roue, ou le haut d'une cheminée. */
	record Repere(int s, double ord, float x, float y, float z, float ry, float r, int v) {}
	static final List<Repere> ROUES = new ArrayList<>(), CHEMINEES = new ArrayList<>();
	static final Lot VILLE, VITRES, MURAILLE, COURONNE;
	/** Un bâtiment en cours de construction : tout s'y place dans son propre repère. */
	private static final class Chantier {
		final List<Piece> b, f; final int s; final double ord, X, Z, ry, c, n;
		Chantier(List<Piece> b, List<Piece> f, int s, double a, double r) { this.b = b; this.f = f; this.s = s; X = Math.sin(a) * r; Z = CC + Math.cos(a) * r; ry = a + Math.PI; c = Math.cos(ry); n = Math.sin(ry); ord = (r - 9) / 20; }
		Piece place(double x, double y, double z, double W, double H, double D, double r, int col) { Piece p = new Piece(); p.s = s; p.ord = ord; p.x = X + x * c + z * n; p.y = y + H / 2; p.z = Z - x * n + z * c; p.w = W; p.h = H; p.d = D; p.ry = ry + r; p.c = col; return p; }
		void b(double x, double y, double z, double W, double H, double D, int col) { b.add(place(x, y, z, W, H, D, 0, col)); }
		void f(double x, double y, double z, double W, double H, double h) { Piece p = place(x, y, z, W, H, .1, 0, VIT); p.h0 = y / h; p.sens = z > 0 ? 1 : -1; f.add(p); }
	}
	private static void batir(List<Piece> B, List<Piece> F, Sort R, int s, double a, double r, double w, double d, double h, int ty) {
		Chantier q = new Chantier(B, F, s, a, r);
		q.b(0, 0, 0, w + .5, .5, d + .5, NO); q.b(0, 0, 0, w, h, d, R.n() > .3 ? BL : RO); int ni = Math.max(1, (int) Math.floor((h - .8) / 1.7)), nc = Math.max(2, (int) Math.floor(w / 1.05));
		for (int i = 0; i < ni; i++) { q.b(0, .9 + i * 1.7 + 1.25, 0, w + .16, .14, d + .16, i == ni - 1 ? OR : BL2);
			for (int k = 0; k < nc; k++) if (R.n() > .18) q.f((k - (nc - 1) / 2.0) * (w / nc), 1.1 + i * 1.7, (R.n() > .5 ? 1 : -1) * (d / 2 + .03), .34, .85, h);
			for (int e = -1; e < 2; e += 2) for (int k = 0; k < nc; k++) if (R.n() > .45) q.f((k - (nc - 1) / 2.0) * (w / nc), 1.1 + i * 1.7, e * (d / 2 + .03), .34, .85, h); }
		for (int e = -1; e < 2; e += 2) q.b(e * (w / 2 - .02), .5, d / 2 - .02, .3, h - .5, .3, OR); q.b(0, h - .2, 0, w + .5, .35, d + .5, OR);
		if (ty == 0) { for (int i = 0; i < 4; i++) q.b(0, h + .15 + i * .4, 0, (w + .2) * (1 - i * .24), .42, (d + .2) * (1 - i * .24), i % 2 == 1 ? RO2 : RO); q.b(0, h + 1.7, 0, .12, 1.4, .12, OR); }
		if (ty == 1) for (int e = -1; e < 2; e += 2) { double x = e * w * .24; q.b(x, h, 0, .95, 1.2, .95, NO); q.b(x, h + 1.1, 0, .72, 3.4 + R.n() * 2, .72, CU); q.b(x, h + 3.2, 0, .9, .22, .9, OR); q.b(x, h + 4.6, 0, .95, .3, .95, OR); CHEMINEES.add(new Repere(s, q.ord, (float) (q.X + x * q.c), (float) (h + 5.4), (float) (q.Z - x * q.n), 0, 0, 0)); }
		if (ty == 2) { double l = w * .72; q.b(0, h, 0, l, 5, l, BL); q.b(0, h + 4.6, 0, l + .5, .4, l + .5, OR); for (int u = -1; u < 2; u += 2) for (int v = -1; v < 2; v += 2) q.b(u * l / 2, h, v * l / 2, .3, 5, .3, OR); for (int i = 0; i < 5; i++) q.b(0, h + 5 + i * .55, 0, l * (1.02 - i * .2), .56, l * (1.02 - i * .2), i % 2 == 1 ? OR : RO); q.b(0, h + 7.7, 0, .16, 2.2, .16, OR);
			ROUES.add(new Repere(s, q.ord, (float) (q.X + q.n * (l / 2 + .1)), (float) (h + 2.5), (float) (q.Z + q.c * (l / 2 + .1)), (float) q.ry, (float) (l * .42), s % 2 == 1 ? 1 : -1)); }
		if (ty == 3) { for (int i = 0; i < 6; i++) { double k = Math.cos(i / 6.0 * 1.45), g = w * .5 * k; for (int e = 0; e < 2; e++) B.add(q.place(0, h + w * .5 * Math.sin(i / 6.0 * 1.45), 0, g * 1.75, w * .1, g * 1.75, e * Math.PI / 4, i % 2 == 1 ? CU : OR)); } q.b(0, h + w * .52, 0, .5, .9, .5, BL); q.b(0, h + w * .52 + .9, 0, .14, 1.3, .14, OR); }
	}
	private static Piece libre(double a, double r, double y, double w, double h, double d, int c) { Piece p = new Piece(); p.a = a; p.x = Math.sin(a) * r; p.y = y; p.z = Math.cos(a) * r; p.w = w; p.h = h; p.d = d; p.ry = a; p.c = c; return p; }
	static {
		List<Piece> B = new ArrayList<>(), F = new ArrayList<>(); Sort R = new Sort(7); double T = Math.PI * 2;
		double[][] P = {{-2.75, 11.5, 2.4, 2.4, 2.8, 0}, {0, 11.9, 2.9, 2.6, 3.6, -1}, {2.75, 11.5, 2.4, 2.4, 2.8, 0}, {-5.2, 16.5, 3.3, 3, 5.4, 1}, {-1.6, 17, 3.2, 3.2, 6.6, -2}, {2, 17, 3.2, 3.2, 5.2, 1}, {5.4, 16.5, 2.9, 3, 6.2, 0}, {-7.5, 22, 3.3, 3.4, 7.2, 0}, {-3.4, 22.6, 3.8, 3.6, 9.4, 1}, {.9, 23, 4, 4, 8.4, 2}, {5.2, 22.6, 3.6, 3.4, 8.6, 3}, {8.4, 22, 2.4, 3, 7, 0}};
		for (int s = 0; s < 6; s++) for (double[] p : P) batir(B, F, R, s, (s + .5) * T / 6 + p[0] / p[1], p[1], p[2], p[3], p[4], p[5] == -1 ? s % 2 == 1 ? 3 : 0 : p[5] == -2 ? s % 2 == 1 ? 0 : 3 : (int) p[5]);
		VILLE = new Lot(B, BOITE); VITRES = new Lot(F, BOITE);
		// la muraille : créneaux, chemin de ronde, et deux tours à chaque porte
		List<Piece> W = new ArrayList<>(); int n = 132;
		for (int i = 0; i < n; i++) { double a = (i + .5) / n * T, da = Math.abs((a / (T / 6) + .5) % 1 - .5) * T / 6 * RV; if (da < 2.6) continue; double[][] q = {{0, 1.5, .8, 1.9, NO}, {.6, 1.5, 4.6, 1.4, i % 3 != 0 ? BL : BL2}, {5, 1.52, .3, 1.8, OR}, {5.3, .9, .8, 1.5, BL}}; for (int k = 0; k < (i % 2 == 1 ? 4 : 3); k++) { Piece p = libre(a, RV, q[k][0] + q[k][2] / 2, q[k][1], q[k][2], q[k][3], (int) q[k][4]); p.z += CC; W.add(p); } }
		for (int i = 0; i < 6; i++) for (int e = -1; e < 2; e += 2) { double a = i / 6.0 * T + e * 3.1 / RV; List<double[]> q = new ArrayList<>(List.of(new double[] {0, 2.6, .9, NO}, new double[] {.8, 2.2, 7, BL}, new double[] {7.6, 2.7, .4, OR}, new double[] {9.9, .15, 1.2, OR})); for (int k = 0; k < 4; k++) q.add(new double[] {8 + k * .5, 2.4 - k * .55, .52, k % 2 == 1 ? OR : RO}); for (double[] k : q) { Piece p = libre(a, RV, k[0] + k[2] / 2, k[1], k[2], k[1], (int) k[3]); p.a = (a + T) % T; p.z += CC; W.add(p); } }
		MURAILLE = new Lot(W, BOITE);
		// la couronne murale : un anneau de créneaux d'or et six petites tours
		List<Piece> K = new ArrayList<>();
		for (int i = 0; i < 36; i++) { double a = i / 36.0 * T; K.add(libre(a, 2.2, .45, .42, .9, .3, OR)); if (i % 2 == 1) K.add(libre(a, 2.2, 1.05, .26, .34, .3, 0xf0c560)); }
		for (int i = 0; i < 6; i++) { double a = i / 6.0 * T; K.add(libre(a, 2.25, .85, .7, 1.7, .7, 0xe0a948)); K.add(libre(a, 2.25, 1.75, .86, .16, .86, 0xffe08a)); for (int u = -1; u < 2; u += 2) for (int v = -1; v < 2; v += 2) { Piece p = libre(a, 2.25, 1.98, .2, .32, .2, 0xf0c560); p.x += Math.cos(a) * u * .3 + Math.sin(a) * v * .3; p.z += -Math.sin(a) * u * .3 + Math.cos(a) * v * .3; K.add(p); } K.add(libre(a, 2.5, .7, .3, .6, .3, 0x8e1512)); }
		for (int k = 0; k < 2; k++) for (int i = 0; i < 48; i++) K.add(libre(i / 48.0 * T, 2.24, k == 0 ? .06 : .84, .32, .12, .42, 0xffe08a));
		COURONNE = new Lot(K, BOITE);
	}

	// ------------------------------------------------------------ la cité de cristal
	static final int VI = 0x5b3fa0, LI = 0xa98bff, CY = 0x7fe0ff; private static final int[] NB = {0x2b2148, 0x35285c, 0x231b3c};
	static final Lot TOURS, FLECHES, ECLATS, LUCARNES, DIADEME, POINTES;
	/** Le croissant géant de chaque quartier : son angle. */
	static final float[] ARCS = new float[6];
	private static void fleche(List<Piece>[] l, List<Piece> F, Sort R, double a, double r, double e, double h) {
		double x = Math.sin(a) * r, z = CC + Math.cos(a) * r, ord = (r - 9) / 20; int c = NB[(int) Math.floor(R.n() * 3)];
		double[][] q = {{1, 0, e * 2.7, .5, 0x17111f}, {1, .4, e * 2.2, h * .3, c}, {1, h * .3 + .2, e * 2.5, .25, LI}, {1, h * .3 + .4, e * 1.7, h * .45, c}, {1, h * .75 + .3, e * 2.3, .35, VI}, {2, h * .75 + .65, e * 2, h * .62, VI}, {3, h * 1.37 + .9, e * .75, e * 1.3, CY}};
		for (double[] p : q) l[(int) p[0]].add(tour(ord, a, r, x, p[1] + p[3] / 2, z, p[2], p[3], (int) p[4], p[0] == 3 ? 1 : 0));
		for (int i = 0; i < 3; i++) { double b = i / 3.0 * Math.PI * 2 + a, g = e * 1.25, hh = h * (.35 + .2 * R.n()), X = x + Math.sin(b) * g, Z = z + Math.cos(b) * g; l[1].add(tour(ord, a, r, X, hh / 2, Z, e * .8, hh, c, 0)); l[2].add(tour(ord, a, r, X, hh + hh * .275, Z, e, hh * .55, LI, 0)); }
		int n = (int) Math.floor(h * .45 / 1.1); for (int i = 0; i < n; i++) for (int j = 0; j < 6; j++) if (R.n() > .35) { double b = a + j / 6.0 * Math.PI * 2 + Math.PI / 6, g = e * .755; Piece p = tour(ord, a, r, x + Math.sin(b) * g, h * .3 + .9 + i * 1.1, z + Math.cos(b) * g, .16 * e + .06, .6, 0, 0); p.d = .06; p.ry = b; p.c = R.n() > .5 ? CY : 0xe3c4ff; F.add(p); }
	}
	private static Piece tour(double ord, double a, double r, double x, double y, double z, double w, double h, int c, double f) { Piece p = new Piece(); p.ord = ord; p.a = a; p.r = r; p.x = x; p.y = y; p.z = z; p.w = p.d = w; p.h = h; p.ry = a; p.c = c; p.f = f; return p; }
	static {
		@SuppressWarnings("unchecked") List<Piece>[] l = new List[] {null, new ArrayList<Piece>(), new ArrayList<Piece>(), new ArrayList<Piece>()}; List<Piece> F = new ArrayList<>(); Sort R = new Sort(11); double T = Math.PI * 2;
		double[][] P = {{-2.5, 11.3, .8, 4}, {2.5, 11.3, .8, 4.4}, {0, 12.8, 1, 6}, {-5, 17, 1.15, 7.5}, {0, 18, 1.5, 10.5}, {5, 17, 1.15, 8}, {-7.4, 23, 1.3, 9}, {-2.6, 24, 1.6, 14}, {3, 23.4, 1.35, 11}, {7.6, 23, 1.2, 9.6}};
		for (int s = 0; s < 6; s++) { double m = (s + .5) * T / 6; ARCS[s] = (float) m; for (double[] p : P) fleche(l, F, R, m + p[0] / p[1], p[1], p[2], p[3]);
			for (int i = 0; i < 3; i++) { double a = m + (i - 1) * 6 / 20.5, x = Math.sin(a) * 20.5, z = CC + Math.cos(a) * 20.5, y = 12.5 + R.n() * 4; Piece p = tour(.6, a, 20.5, x, y, z, 1.9, 1.5, 0x3f2f6c, .7); p.ry = R.n() * 3; l[3].add(p); l[2].add(tour(.6, a, 20.5, x, y + 1.1, z, 1, 1.7, LI, .7)); } }
		TOURS = new Lot(l[1], PRISME); FLECHES = new Lot(l[2], FLECHE); ECLATS = new Lot(l[3], ECLAT); LUCARNES = new Lot(F, BOITE);
		// le diadème : dix-huit flèches de cristal sur un anneau, et six gouttes de lumière
		List<Piece> D = new ArrayList<>(), G = new ArrayList<>();
		for (int i = 0; i < 18; i++) { double a = i / 18.0 * T, h = i % 3 != 0 ? 1.1 + (i % 3 == 1 ? 0 : .3) : 2.3; Piece p = libre(a, 2.1, h / 2, .5, h, .5, 0xcdbcff); p.ry = 0; D.add(p); if (i % 3 == 0) { Piece q = libre(a, 2.1, 2.9, .32, .55, .32, 0xdff6ff); q.ry = 0; G.add(q); } }
		DIADEME = new Lot(D, FLECHE); POINTES = new Lot(G, ECLAT);
	}

	// ------------------------------------------------------------ les six gardiens géants
	private static final float[][] GOLEM = {{SceneGardien.TE, -4, -12, -5.5f, 8, 10, 8, 0, 0, 0}, {SceneGardien.TE, -1, -5, -7.5f, 2, 4, 2, 24, 0, 0}, {SceneGardien.CO, -9, -2, -6, 18, 12, 11, 0, 40, 0}, {SceneGardien.CO, -4.5f, 10, -3, 9, 5, 6, 0, 70, .5f}, {SceneGardien.BD, -13, -2.5f, -3, 4, 30, 6, 60, 21, 0}, {SceneGardien.BG, 9, -2.5f, -3, 4, 30, 6, 60, 58, 0}, {SceneGardien.JD, -3.5f, -3, -3, 6, 16, 5, 37, 0, 0}, {SceneGardien.JG, -3.5f, -3, -3, 6, 16, 5, 60, 0, 0}};
	/** Le vrai corps du gardien, à n'importe quelle taille : ses boîtes, sa peau (128 × 128), teintée et éclairée comme la ville. */
	static SceneGardien.Corps geant(Toile w, M peau, float x, float y, float z, float cap, float taille, SceneGardien.Pose p, float[] c, Jour j, float[] em) {
		var o = new SceneGardien.Corps(x, y, z, cap, taille, p);
		for (float[] k : GOLEM) { Matrix4f m = o.m[(int) k[0]]; float W = k[4], H = k[5], D = k[6], U = k[7], V = k[8], s = k[9], a = k[1] - s, b = k[2] - s, d = k[3] - s, A = k[1] + W + s, B = k[2] + H + s, C = k[3] + D + s;
			pan(w, peau, m, c, j, em, 0, 0, -1, U + D, V + D, W, H, a, b, d, A, b, d, A, B, d, a, B, d); pan(w, peau, m, c, j, em, -1, 0, 0, U, V + D, D, H, a, b, C, a, b, d, a, B, d, a, B, C);
			pan(w, peau, m, c, j, em, 1, 0, 0, U + D + W, V + D, D, H, A, b, d, A, b, C, A, B, C, A, B, d); pan(w, peau, m, c, j, em, 0, 0, 1, U + 2 * D + W, V + D, W, H, A, b, C, a, b, C, a, B, C, A, B, C);
			pan(w, peau, m, c, j, em, 0, -1, 0, U + D, V, W, D, a, b, C, A, b, C, A, b, d, a, b, d); pan(w, peau, m, c, j, em, 0, 1, 0, U + D + W, V, W, D, a, B, C, A, B, C, A, B, d, a, B, d); }
		return o;
	}
	private static void pan(Toile w, M peau, Matrix4f m, float[] c, Jour j, float[] em, float nx, float ny, float nz, float u, float v, float l, float h, float... p) {
		Vector3f n = m.transformDirection(nx, ny, nz, new Vector3f()).normalize(), q = m.transformPosition(p[0], p[1], p[2], new Vector3f()); if (w.oeil.sub(q, new Vector3f()).dot(n) <= 0) return; float r = Math.min(1, c[0] * j.de(n, 0) + em[0]), g = Math.min(1, c[1] * j.de(n, 1) + em[1]), b = Math.min(1, c[2] * j.de(n, 2) + em[2]);
		for (int i = 0; i < 4; i++) { m.transformPosition(p[i * 3], p[i * 3 + 1], p[i * 3 + 2], q); w.s(peau, q.x, q.y, q.z, (u + (i == 1 || i == 2 ? l : 0)) / 128, (v + (i > 1 ? h : 0)) / 128, r, g, b, 1); }
	}

	// ------------------------------------------------------------ bannière, lumières
	/** La bannière géante, suspendue en (0, y, z), face à -z. k : part déroulée ; l : part de sa largeur ; v : vent. */
	static void banniere(Toile w, M m, float y, float z, float t, float k, float l, float v, Jour j, float[] em) {
		if (k < .01f || l < .01f) return; int nu = 14, nv = 24; float W = 7, H = 10; Vector3f[][] p = new Vector3f[nu + 1][nv + 1];
		for (int a = 0; a <= nu; a++) for (int b = 0; b <= nv; b++) { float x = (a / (float) nu - .5f) * W, h = -b / (float) nv * H * k, q = -h / H; p[a][b] = new Vector3f(-x * l, y + h + .02f * sin(x * 3 + t * 4) * v, z - v * H * .05f * (float) Math.pow(q, 1.2) * (sin(t * 2.4f + q * 5 + x * 1.1f) + .4f * sin(t * 4.1f + q * 9 - x * 2))); }
		Vector3f n = new Vector3f(), d = new Vector3f(), e = new Vector3f(); float s = w.oeil.z < z ? -1 : 1;
		for (int a = 0; a < nu; a++) for (int b = 0; b < nv; b++) { p[a + 1][b].sub(p[a][b], d); p[a][b + 1].sub(p[a][b], e); d.cross(e, n); if (n.lengthSquared() < 1e-10f) continue; n.normalize(); if (n.z * s < 0) n.negate(); float r = Math.min(1, j.de(n, 0) + em[0]), g = Math.min(1, j.de(n, 1) + em[1]), c = Math.min(1, j.de(n, 2) + em[2]);
			for (int i = 0; i < 4; i++) { int A = a + (i == 1 || i == 2 ? 1 : 0), B = b + (i > 1 ? 1 : 0); Vector3f q = p[A][B]; w.s(m, q.x, q.y, q.z, A / (float) nu, B / (float) nv, r, g, c, 1); } }
	}
	/** Un trait qui change de couleur en chemin. */
	static void trait(Toile w, Vector3f a, Vector3f b, float w0, float w1, float r0, float g0, float b0, float a0, float r1, float g1, float b1, float a1) { w.ruban(a, b, w0, w1, r0 * a0, g0 * a0, b0 * a0, r1 * a1, g1 * a1, b1 * a1); }
	static Vector3f V(float x, float y, float z) { return new Vector3f(x, y, z); }
	/** Un anneau qui court au sol depuis « t0 », à la vitesse v, pendant d secondes. */
	static void onde(Etat e, Toile w, float t, float t0, float x, float z, float v, float d, float r, float g, float b) { float a = t - t0; if (a > 0 && a < d) plat(w, x, z, a * v / 2, r, g, b, 1 - a / d); }
	/** Un anneau bien plat : dans le vide, le sol l'est aussi. */
	static void plat(Toile w, float x, float z, float R, float r, float g, float b, float a) { for (int i = 0; i < 4; i++) { float p = i == 0 || i == 3 ? -1 : 1, q = i < 2 ? -1 : 1; w.s(M.ANNEAU_B, x + p * R, .1f, z + q * R, .5f + p / 2, .5f + q / 2, r, g, b, Math.min(1, a)); } }
	/** Une colonne de lumière, du sommet de l'étendard vers le ciel. */
	static void colonne(Toile w, float y, float l, float r0, float r1, float h, float tour, float r, float g, float b, float a) { tube(w, new Matrix4f().translate(0, y, CC).rotateY(tour).scale(l, 1, l), r0, r1, h, 3, r, g, b, a); }
}
