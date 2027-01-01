package fr.chatmort.airain.effets.scene;

import static fr.chatmort.airain.effets.scene.Cite.*;
import static fr.chatmort.airain.effets.scene.Pinceau.*;
import static fr.chatmort.airain.effets.scene.SceneAmelioration.*;
import static fr.chatmort.airain.effets.scene.SceneCapitale.frontiere;
import static fr.chatmort.airain.effets.scene.SceneCapitale.lueurSol;
import static fr.chatmort.airain.effets.scene.SceneGardien.*;
import static fr.chatmort.airain.effets.scene.SceneJugement.*;
import static fr.chatmort.airain.effets.scene.SceneTrone.*;

import java.util.ArrayList;
import java.util.List;

import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import fr.chatmort.airain.effets.scene.SceneJugement.Etat;
import fr.chatmort.airain.effets.scene.Toile.M;

/** 2.0 : les quatre améliorations de la capitale impériale, d'après l'aperçu validé par Liam le 1er janvier 2027 : les vérins, le cœur-pompe, le régulateur du ciel, l'enclume. */
public final class SceneChantiers {
	private SceneChantiers() {}
	private static final float[] PEAU = {.71f, .54f, .333f}, UN = {1, 1, 1};

	// ============================================================ 1. LES VÉRINS
	/** L'Empire ne déplace pas une frontière : douze vis géantes poussent la muraille, cran par cran, et une rangée d'immeubles sort dans l'espace gagné. */
	public static final class Agrandir extends SceneAmelioration {
		public static final float TV = 1.3f, TJ = 2.35f, TN = 5.9f, TG = 7.1f, TO = 8.3f; private static final float PO = 13; public static final float[] TP = {3.5f, 4.3f, 5.1f};
		private static final Lot B2, F2, MUR, PORTES; private static final Eclat[] ETI; private static final Bouffee[] POU = new Bouffee[60];
		private static Lot neuf(Lot l) { List<Piece> o = new ArrayList<>(); for (Piece b : l.p) if (b.ord > .62) for (int q = 0; q < 2; q++) { double a = q * .5 * Math.PI / 3, m = (b.s + .5) * Math.PI / 3 + a, z = b.z - CC, c = Math.cos(a), s = Math.sin(a); Piece p = copie(b); p.a = m; p.x = b.x * c + z * s + 12.6 * Math.sin(m); p.z = CC + z * c - b.x * s + 12.6 * Math.cos(m); p.ry = b.ry + a; o.add(p); } return new Lot(o, BOITE); }
		static {
			B2 = neuf(VILLE); F2 = neuf(VITRES); List<Piece> W = new ArrayList<>(), P = new ArrayList<>(); double T = Math.PI * 2;
			for (int i = 0; i < 132; i++) { double a = (i + .5) / 132 * T, da = Math.abs((a / (T / 6) + .5) % 1 - .5) * T / 6 * RV; if (da < 2.6) continue; double m = (Math.floor(a / (T / 6)) + .5) * T / 6; double[][] q = {{0, 1.5, .8, 1.9, NO}, {.6, 1.5, 4.6, 1.4, i % 3 != 0 ? BL : BL2}, {5, 1.52, .3, 1.8, OR}, {5.3, .9, .8, 1.5, BL}};
				for (int k = 0; k < (i % 2 == 1 ? 4 : 3); k++) { Piece p = piece(Math.sin(a) * RV, q[k][0] + q[k][2] / 2, CC + Math.cos(a) * RV, q[k][1], q[k][2], q[k][3], a, (int) q[k][4]); p.a = m; W.add(p); } }
			for (int i = 0; i < 6; i++) { List<double[]> q = new ArrayList<>(); for (int s = -1; s < 2; s += 2) { for (int k = 0; k < 3; k++) { double u = s * (4.4 + k * 1.5); q.add(new double[] {u, 0, 1.5, .8, 1.9, NO}); q.add(new double[] {u, .6, 1.5, 4.6, 1.4, k % 2 == 1 ? BL : BL2}); q.add(new double[] {u, 5, 1.52, .3, 1.8, OR}); if (k % 2 == 1) q.add(new double[] {u, 5.3, .9, .8, 1.5, BL}); }
					double v = s * 2.5; q.add(new double[] {v, 0, 2.5, .9, 2.7, NO}); q.add(new double[] {v, .8, 2.1, 8.6, 2.3, BL}); q.add(new double[] {v, 9.2, 2.7, .45, 2.8, OR}); for (int k = 0; k < 4; k++) q.add(new double[] {v, 9.6 + k * .5, 2.4 - k * .55, .52, 2.4 - k * .55, k % 2 == 1 ? OR : RO}); }
				q.add(new double[] {0, 5.6, 3, 1.6, 1.8, BL}); q.add(new double[] {0, 7.1, 3.2, .35, 2, OR}); q.add(new double[] {0, 7.4, 1.6, 1.6, .5, RO});
				double a = i / 6.0 * T; for (double[] k : q) { Piece p = piece(Math.sin(a) * 42.4 + Math.cos(a) * k[0], k[1] + k[3] / 2, CC + Math.cos(a) * 42.4 - Math.sin(a) * k[0], k[2], k[3], k[4], a, (int) k[5]); p.s = i; P.add(p); } }
			MUR = new Lot(W, BOITE); PORTES = new Lot(P, BOITE);
			List<Eclat> e = new ArrayList<>();
			for (int j = 0; j < 3; j++) for (int i = 0; i < 12; i++) { Vector3f p = vis(i).transformPosition(0, 3, 6 + 4 * j, new Vector3f()); for (int n = 0; n < 26; n++) e.add(new Eclat(TP[j] + .14f, 0, p.x, p.y, p.z, (al() - .5f) * 12, 2 + al() * 9, (al() - .5f) * 12, -19, .5f + al() * .5f, .09f, 0)); }
			for (int i = 0; i < 6; i++) { float a = i / 6f * TAU; e.addAll(List.of(gerbe(50, TN + .45f, sin(a) * 42, .4f, CC + cos(a) * 42, 10, 9, .08f, .9f))); } ETI = e.toArray(new Eclat[0]);
			for (int i = 0; i < 60; i++) { float a = al() * TAU; int k = i % 3; float r = 33 + k * 4; POU[i] = new Bouffee(TP[k] + .1f + al() * .15f, 0, sin(a) * r, .5f, CC + cos(a) * r, sin(a) * 5, 1.4f, cos(a) * 5, 3.6f, 1.1f + al() * .5f, .72f, .58f, .41f, .36f); }
		}
		public Agrandir() { super(10.8f, false, "expansion_plans"); }
		/** La place du vérin i, tourné vers la muraille. */
		private static Matrix4f vis(int i) { float a = (i / 2 + .5f) * TAU / 6, u = i % 2 == 1 ? 7.5f : -7.5f; return m().translate(sin(a) * 25.6f + cos(a) * u, 0, CC + cos(a) * 25.6f - sin(a) * u).rotateY(a); }
		private static float eclat(float t) { return fort(t, 4, new float[] {TP[0] + .15f, TP[1] + .15f, TP[2] + .15f}); }
		@Override Jour jour(float t) { return ordinaire(t, .35f * eclat(t) + .6f * ex(t, TO, 2.5f)); }
		@Override public float secousse(float t) { return Math.max(coup(t, TP, .14f, .55f, 5), Math.max(.45f * ex(t, TN + .4f, 5), .4f * ex(t, TG + .7f, 5))) + .05f * S(TV, TV + .1f, t) * (1 - S(2.1f, 2.3f, t)); }
		@Override void jouer(Etat e, Toile w, float t) {
			float fl = eclat(t), fin = S(0, 1, (t - TO - .35f) / .8f), crans = som(t, .26f, TP), pos = crans * PO / 3, cr = crans + .4f * S(TJ, TJ + .7f, t), haut = -26 * fin; float[] em = {.11f + .14f * fl, .07f + .08f * fl, .03f + .02f * fl};
			Bouge re = (p, o) -> { o[0] = -24 * (1 - out((t - TV - (float) p.ord * .28f) / .6f)) + haut; if (o[0] < -23.5f) o[1] = 0; };
			VILLE.va(w, null, PLAIN, em, 1, null, re); VITRES.fenetres(w, null, 1, null, re);
			if (t > TN) { Bouge rn = (p, o) -> { float d = TN + .12f + (float) ((p.a / (Math.PI * 2) * 6) % 6) / 6 * .5f; if (t <= d) o[1] = 0; else o[0] = -16 * (1 - back((t - d) / .5f)) + haut; };
				B2.va(w, null, PLAIN, em, 1, null, rn); F2.fenetres(w, null, 1, null, rn); PORTES.va(w, null, PLAIN, em, 1, null, (p, o) -> o[0] = -15 * (1 - surgit(t, TN + .02f * p.s, .45f)) + haut); }
			float mh = -10 * (1 - out((t - TV - .25f) / .6f)) + haut; MUR.va(w, null, PLAIN, em, 1, null, (p, o) -> { o[0] = mh; o[2] = (float) Math.sin(p.a) * pos; o[3] = (float) Math.cos(p.a) * pos; });
			// la grande roue au sol et ses six satellites
			float kr = S(TJ - .1f, TJ + .5f, t) * (1 - S(TN + .2f, TN + .9f, t));
			if (kr > .02f) { rg(w, m().translate(0, .06f, CC).rotateX(-PI / 2).rotateZ(cr * .3f), 108, .262f, 26.6f, .35f, 0, .5f * fl, kr); for (int i = 0; i < 6; i++) { float a = (i + .5f) / 6 * TAU + .52f; rg(w, m().translate(sin(a) * 32.5f, .1f, CC + cos(a) * 32.5f).rotateX(-PI / 2).rotateZ(-cr * .3f * 108 / 16 + a), 16, .262f, .7f, .5f, 5, .5f * fl, kr); } }
			for (int i = 0; i < 12; i++) { float d = TJ + .15f + (i % 6) * .04f, k = surgit(t, d, .5f), o = S(TN - .15f, TN + .25f, t); if (k <= 0 || o >= 1) continue; verin(w, vis(i).translate(0, -6 * (1 - k) - 7 * o, 0), L(1, 4.4f, S(TJ + .6f, TJ + .95f, t)) + pos, cr, i % 2 == 1 ? 1 : -1, fl); }
			for (int i = 0; i < 7; i++) gardien(w, i, t, pos, fl, fin);
			frontiere(w, t, TO, 1, 11, e.force, 1, .78f, .4f);
			for (float q : TP) onde(e, w, t, q + .16f, 0, CC, 70, 1, 1, .75f, .38f); ondes(e, w, t, 1, 1, .75f, .38f, new float[] {TN + .4f, 0, CC, 60}, new float[] {TG + .9f, sin(TAU / 12) * 48, CC + cos(TAU / 12) * 48, 26}, new float[] {TO, 0, CC, 90});
			for (Bouffee b : POU) bouffee(w, b, t, 0, 0, 0); eclats(e, w, ETI, t, 1, .9f, .6f, 1, .5f, .12f, .05f);
		}
		/** Un vérin : sa culasse, sa roue, et sa vis filetée longue de l, tête contre la muraille. */
		private static void verin(Toile w, Matrix4f g, float l, float cr, int sens, float fl) {
			bloc(w, M.AIRAIN, g, 3, 4.2f, 2, 0, 2.1f, -.4f, LAITON, EL); bloc(w, M.VOXEL, g, 3.3f, .5f, 2.3f, 0, .25f, -.4f, FONTE, EF); rg(w, new Matrix4f(g).translate(0, 3, .7f).rotateZ(cr * 5 * sens), 18, .105f, .7f, .4f, 6, fl, 1); bloc(w, M.AIRAIN, g, 2.6f, 2.6f, .6f, 0, 3, l, LAITON, EL);
			float pas = .62f, dec = pas - (cr * 2 * pas % pas); int n = (int) (l / pas); float[] p = new float[(n * 2 + 2) * 2]; int k = 0; p[k++] = .5f; p[k++] = 0; for (int i = 0; i < n; i++) { float z = Math.min(l - .05f, dec + i * pas); p[k++] = .66f; p[k++] = z; p[k++] = .46f; p[k++] = Math.min(l - .02f, z + pas * .55f); } p[k++] = .5f; p[k] = l;
			tourner(w, M.VOXEL, new Matrix4f(g).translate(0, 3, 0), 10, ACIER, EAC, p);
		}
		private static void gardien(Toile w, int i, float t, float pos, float fl, float fin) {
			boolean n = i == 6; float a = i < 6 ? i / 6f * TAU : TAU / 12, t0 = n ? TG - .15f : TV + .35f + i * .05f; if (t <= t0 || fin >= .98f) return; float k = out((t - t0) / (n ? .9f : .6f)), r = n ? 52 : 35.5f + pos * .9f, sa = S(TG + .95f, TG + 1.15f, t) * (1 - S(TO + .3f, TO + .6f, t)), ev = n ? 1 - S(t0 + .6f, t0 + 1.05f, t) : 0, l = n ? ex(t, TG + .95f, 1.8f) : .25f * fl, ta = n ? 14 : 6.6f;
			Pose p = new Pose(); p.a = ev; Pose.p(p.bd, -2.55f * sa, 0, .25f * sa); Pose.p(p.bg, -.15f * sa, 0, -.1f * sa); Pose.p(p.te, -.12f * sa, 0, 0);
			Corps c = geant(w, M.GARDE_CAPITAINE, sin(a) * r, (n ? -34 : -21) * (1 - k) - 36 * fin, CC + cos(a) * r, a + PI, ta, p, PEAU, PLAIN, new float[] {.2f + .3f * l, .14f + .18f * l, .08f + .05f * l}); regard(w, c, ta, 1 - ev, 5 + 9 * l, AMBRE, .3f * (1 - ev) + .6f * l, 22, BRAISE);
		}
	}

	// ============================================================ 2. LE CŒUR-POMPE
	/** Pour soigner une ville, l'Empire lui construit un cœur : chaque battement envoie une dose d'or rouge à un blessé. */
	public static final class Infirmerie extends SceneAmelioration {
		public static final float TA = 1.4f, TB = 7.35f; private static final float HY = 8.4f, HZ = CC + 10, K = 3.35f, PAS = .52f; public static final float[] BT = new float[6];
		/** Une plaque du cœur : sa place, sa couleur, d'où elle vient, quand, son tour ; verre ou métal. */
		private record Plaque(float x, float y, float z, boolean verre, float[] c, float d, float sx, float sy, float sz, float w) {}
		private static final List<Plaque> COEUR = new ArrayList<>(); private static final Vector3f[][] TU = new Vector3f[6][]; private static final Eclat[] ETI; private static final Bouffee[] FU = new Bouffee[50]; private static final float[][] CROIX = new float[54][5];
		private static boolean dedans(float i, float j, float k) { float x = i * PAS / K, y = k * PAS / K, z = j * PAS / K, a = x * x + 2.25f * y * y + z * z - 1; return a * a * a - x * x * z * z * z - .1125f * y * y * z * z * z < 0; }
		static {
			for (int i = 0; i < 6; i++) BT[i] = 3.35f + i * .58f;
			for (int i = -9; i <= 8; i++) for (int j = -8; j <= 9; j++) for (int k = -6; k <= 5; k++) { float a = i + .5f, b = j + .5f, c = k + .5f; if (!dedans(a, b, c)) continue; if (dedans(a + 1, b, c) && dedans(a - 1, b, c) && dedans(a, b + 1, c) && dedans(a, b - 1, c) && dedans(a, b, c + 1) && dedans(a, b, c - 1)) continue;
				boolean v = Math.abs(a) > 1.5f && (j + 20) % 5 < 2 && (i + 40) % 4 != 1; COEUR.add(new Plaque(a * PAS, b * PAS, c * PAS, v, hex(v ? 0xc8202a : (j + 20) % 5 == 2 ? 0xffcf72 : new int[] {0xb8742e, 0xa5652a, 0xc58338}[(i * 7 + j * 3 + k * 5 + 900) % 3]), al(), (al() - .5f) * 34, -9.5f, (al() - .5f) * 22 - 6, al() * 12)); }
			for (int i = 0; i < 6; i++) { float x = PTS[i][0], z = PTS[i][1], s = x < 0 ? -1 : 1; int h = i >> 1; TU[i] = new Vector3f[] {V(s * (.8f + .5f * h), HY + 3.1f, HZ), V(s * (1.6f + h), HY + 5.6f + .7f * h, HZ - .4f), V(x * .75f, HY + 4.6f + .8f * h, L(HZ, z, .55f)), V(x, 7, z + .9f), V(x, 4.5f, z + .4f)}; }
			List<Eclat[]> l = new ArrayList<>(); for (int i = 0; i < 6; i++) l.add(gerbe(36, BT[i] + .48f, PTS[i][0], 1.4f, PTS[i][1], 3, 4, .045f, .7f)); l.add(gerbe(160, TB, 0, 1, HZ - 3, 12, 8, .07f, 1)); ETI = joindre(l);
			for (int i = 0; i < 50; i++) { int q = i % 7; float x = q < 6 ? PTS[q][0] : 0, z = q < 6 ? PTS[q][1] : 0, t0 = q < 6 ? BT[q] + .5f : TB + .3f; FU[i] = new Bouffee(t0 + al() * .3f, 0, x + al() - .5f, 1 + al() * 1.4f, z + al() - .5f, (al() - .5f) * 2.4f, 2 + al() * 1.5f, (al() - .5f) * 2.4f, 1.1f, 1 + al() * .6f, .435f, .682f, .18f, .5f); }
			for (float[] c : CROIX) { c[0] = al() * TAU; c[1] = .5f + al() * 1.1f; c[2] = al() * .5f; c[3] = 1.6f + al() * 1.6f; c[4] = .35f + al() * .4f; }
		}
		public Infirmerie() { super(10.2f, false, "infirmary_plans"); }
		private static float bat(float t) { float b = 0; for (float q : BT) b = Math.max(b, Math.max(.62f * ex(t, q - .16f, 9), ex(t, q, 6))); return Math.max(b, Math.max(1.5f * ex(t, TB, 3), .7f * ex(t, TB - .24f, 9))); }
		@Override Jour jour(float t) { if (!dans(t, TR)) return super.jour(t); float b = bat(t); return new Jour(new float[] {1, .604f, .353f}, (.25f + .8f * b) / .6f, .38f, HY, HZ - 5); }
		@Override public float secousse(float t) { return Math.max(coup(t, BT, 0, .13f, 7), .5f * ex(t, TB, 4)); }
		@Override void jouer(Etat e, Toile w, float t) {
			float b = bat(t), fin = S(8.1f, 8.8f, t), y = L(HY, 1.5f, fin * fin), z = L(HZ, CC, fin * fin), ech = (1 + .085f * b) * (1 - fin), ou = .16f * b; Quaternionf q = new Quaternionf();
			if (fin < .99f) { Matrix4f g = m().translate(0, y, z).scale(ech); float[] em = {.2f + .3f * b, .1f + .1f * b, .03f};
				for (Plaque p : COEUR) { float t0 = TA + .1f + p.d * .9f + (p.y + 4) * .06f; if (t < t0) continue; float k = out((t - t0) / .55f), u = 1 - k; Matrix4f c = new Matrix4f(g).translate(p.x + (p.sx - p.x) * u + Math.signum(p.x) * ou * 1.6f, p.y + (p.sy - p.y) * u * (1 - .6f * k) + 4 * sin(k * PI) * u, p.z + (p.sz - p.z) * u); if (u > .001f) c.rotate(q.rotationAxis(p.w * u, .55f, .77f, .33f)); c.scale(PAS * .97f);
					if (p.verre) lueur(w, M.VOXEL, c, false, Math.min(1, p.c[0] * (.6f + 1.3f * b)), Math.min(1, p.c[1] * (.42f + 1.6f * b) + .25f * b), Math.min(1, p.c[2] * (.42f + b)), 1); else boite(w, M.PIERRE, c, p.c[0], p.c[1], p.c[2], em[0], em[1], em[2]); }
				float pr = S(2.9f, 3.3f, t); halo(w, 0, y, z - 2, (6 + 12 * b) * pr * (1 - fin), 1, .29f, .165f, .3f * pr + .4f * b); if (b > .1f) halo(w, 0, y, z - 2.4f, 7 * b, 1, .816f, .54f, .45f * b); }
			// le bâti, les trois roues, les deux pistons
			float h = -15 * (1 - surgit(t, TA + .2f, .7f)) - 16 * fin, tr = som(t, .35f, BT) + 2 * surgit(t, TB, .5f), zb = HZ + 3; Matrix4f ba = m().translate(0, h, 0); float[] ef = {.416f, .267f, .063f};
			for (int s = -1; s < 2; s += 2) { bloc(w, M.AIRAIN, ba, 1.2f, 13, 1.2f, s * 9, 6.5f, zb, LAITON, EL); bloc(w, M.VOXEL, ba, 1.8f, .8f, 1.8f, s * 9, .4f, zb, FONTE, EF); bloc(w, M.AIRAIN, ba, 1.6f, .5f, 1.6f, s * 9, 13, zb, LAITON, EL); }
			bloc(w, M.AIRAIN, ba, 19, 1, 1.2f, 0, 13, zb, LAITON, EL); bloc(w, M.VOXEL, ba, 19.6f, .3f, 1.6f, 0, 13.6f, zb, FILET, ef); bloc(w, M.VOXEL, ba, 6, .9f, 5, 0, .45f, HZ, FONTE, EF); bloc(w, M.AIRAIN, ba, 4.4f, 1.4f, 3.6f, 0, 1.3f, HZ, LAITON, EL);
			if (fin < .6f) { float ch = .2f + .6f * b; rg(w, m().translate(0, HY, HZ + 4.4f).rotateZ(tr * .35f).scale(1 - .95f * fin), 44, .19f, 6.2f, .6f, 11, ch, S(1.7f, 2.3f, t)); for (int s = -1; s < 2; s += 2) rg(w, m().translate(s * 12.4f, HY, HZ + 4.4f).rotateZ(-tr * .35f * 44 / 20 + .16f), 20, .19f, 1.4f, .6f, 6, ch, S(1.9f, 2.5f, t)); }
			float kp = S(2.3f, 2.9f, t); if (kp > 0 && fin < .5f) for (int s = -1; s < 2; s += 2) { float c = L(16, 0, kp) - .9f * b + .6f; Matrix4f p = m().translate(s * c, HY + .4f, HZ), r = new Matrix4f(p).rotateZ(PI / 2); cyl(w, M.AIRAIN, r, .95f, .95f, 3, 14, 0, -s * 7.6f, 0, LAITON, EL); cyl(w, M.VOXEL, r, .4f, .4f, 4, 10, 0, -s * 5, 0, ACIER, EAC); bloc(w, M.AIRAIN, p, .5f, 2.2f, 2.2f, s * 3.9f, 0, 0, LAITON, EL); }
			for (int i = 0; i < 6; i++) tuyau(w, i, t, fin);
			for (int i = 0; i < 6; i++) { float t1 = BT[i] + .48f, k = surgit(t, t1, .55f), l = ex(t, t1, 2.2f) + .8f * ex(t, TB + .45f, 2.5f), sa = S(TB + .5f, TB + .8f, t), x = PTS[i][0], zz = PTS[i][1]; Pose p = new Pose(); p.a = 1 - k; Pose.p(p.bd, -2.6f * sa, 0, .2f * sa); Pose.p(p.te, -.15f * sa, 0, 0);
				Corps c = geant(w, M.GARDE_CAPITAINE, x, 0, zz, (float) Math.atan2(-x, -4 - zz), 1.35f, p, UN, PLAIN, new float[] {.06f + .9f * l, .04f + .42f * l, .03f + .12f * l}); regard(w, c, 1.35f, cl(k), 4 + 6 * l, AMBRE, .45f * cl(k) + .5f * l, 22, BRAISE); }
			// petites croix de soin, spirale d'or autour du joueur, chaleur au sol
			for (int i = 0; i < 54; i++) { float[] d = CROIX[i]; float a = t - BT[i % 6] - .5f - d[2], u = a / 1.3f; if (a <= 0 || u >= 1) continue; float x = PTS[i % 6][0] + cos(d[0]) * d[1], yy = .6f + d[3] * a, zz = PTS[i % 6][1] + sin(d[0]) * d[1], s = d[4] * (1.2f - u * .5f) * .5f, o = (1 - u) * S(0, .15f, u), ep = s * .36f; Vector3f dr = w.droite; trace(w, x, yy - s, zz, x, yy + s, zz, ep, ep, 1, .82f, .48f, o, o); trace(w, x - dr.x * s, yy - dr.y * s, zz - dr.z * s, x + dr.x * s, yy + dr.y * s, zz + dr.z * s, ep, ep, 1, .82f, .48f, o, o); }
			if (t > TB + .45f && t < TB + 2) for (int i = 0; i < 34; i++) { if (e.moi && i % 2 == 1) continue; float a = hs(i * 3.1f) * TAU, yy = (hs(i * 7.7f) + (t - TB) * 1.1f) % 1 * 2.8f, r = .55f + .25f * hs(i), al = (1 - S(TB + 1.2f, TB + 2, t)) * .9f, x = e.lanceur.x + cos(a) * r, zz = e.lanceur.z + sin(a) * r; trait(w, V(x, yy, zz), V(x, yy + .5f, zz), .02f, .05f, 1, .5f, .2f, 0, 1, .85f, .5f, al); }
			lueurSol(w, 0, CC + 5, 30, 1, .35f, .165f, (.07f + .22f * b) * (1 - fin));
			for (int i = 0; i < 6; i++) onde(e, w, t, BT[i] + .48f, PTS[i][0], PTS[i][1], 7, 1.3f, 1, .54f, .31f); ondes(e, w, t, 1.3f, 1, .54f, .31f, new float[] {TB, 0, HZ, 34}, new float[] {TB + .16f, 0, HZ, 26}, new float[] {TB + .32f, 0, HZ, 18});
			for (Bouffee f : FU) bouffee(w, f, t, 0, 0, 0); eclats(e, w, ETI, t, 1, .85f, .5f, 1, .3f, .1f, .05f);
		}
		/** Un tuyau de verre, ses colliers de laiton, et la dose qui file dedans. */
		private static void tuyau(Toile w, int i, float t, float fin) {
			float k = S(2.2f + i * .08f, 2.8f + i * .08f, t); if (k <= .02f || fin >= .5f) return; Vector3f[] c = TU[i]; int N = 40; Vector3f p = courbe(c, 0);
			for (int j = 1; j <= N * k; j++) { Vector3f q = courbe(c, j / (float) N); seg(w, p, q, .3f, .3f, 1, .73f, .54f, .17f, .17f); seg(w, p, q, .07f, .07f, 1, .9f, .8f, .2f, .2f); p = q; }
			for (int j = 0; j < Math.round(k * 9); j++) { float u = j / 8f; Vector3f a = courbe(c, u), d = pente(c, u); barre(w, M.AIRAIN, new Vector3f(a).fma(-.07f, d), new Vector3f(a).fma(.07f, d), .64f, .64f, LAITON, EL); }
			for (int d = 0; d < 2; d++) { float u = (t - (d == 0 ? BT[i] : TB)) / .5f; if (u <= 0 || u >= 1.25f) continue; for (int n = 0; n < 7; n++) { float x = cl(u - n * .035f), y = cl(u - n * .035f - .05f); if (x <= y) continue; Vector3f a = courbe(c, x), b = courbe(c, y); float l = .5f - n * .05f; trait(w, b, a, l, l, 1, .28f, .12f, .8f, 1, .5f, .15f, .9f); trait(w, b, a, l * .4f, l * .4f, 1, .85f, .5f, 1, 1, .95f, .7f, 1); } }
		}
	}

	// ============================================================ 3. LE RÉGULATEUR DU CIEL
	/** Le ciel aussi a une manivelle : une couronne dentée ouvre et referme le plafond de nuages. */
	public static final class Meteo extends SceneAmelioration {
		public static final float TT = 1.45f, TC = 3, O1 = 3.55f, TP = 5.2f, TO = 6.9f, TF = 8.55f; private static final float HY = 27, ZT = CC + 10; public static final float[] EC = {7.15f, 7.6f, 8};
		private record Nuage(float x, float z, float y, float h, float a, float r, float g, float k) {}
		private static final List<Nuage> NU = new ArrayList<>(); private static final Eclat[] ETI; private static final Bouffee[] VA = new Bouffee[24];
		private static final float[][] ETAGES = {{7, 2.2f, 0}, {5.6f, 4.4f, 2}, {4.4f, 4.4f, 6.2f}, {3.2f, 4.2f, 10.4f}, {2.1f, 3.4f, 14.4f}}; private static final float[] ROUGE = {.557f, .141f, .133f}, ER = {.165f, .03f, .024f};
		static {
			for (int i = -13; i <= 13; i++) for (int j = -13; j <= 13; j++) { float r = (float) Math.hypot(i, j); if (r > 12.6f) continue; float b = sin(i * .9f + 1) + sin(j * .8f) + sin((i + j) * .55f + 2) + sin((i - j) * .7f); if (b < -1.3f) continue; NU.add(new Nuage(i * 3.4f, j * 3.4f, HY + 6 + (b > 1.1f ? 2 : 0) + al() * .6f, b > 1.1f ? 4 : 2.4f, (float) Math.atan2(i, j), r * 3.4f, .8f + al() * .25f, al())); }
			List<Eclat> l = new ArrayList<>(); for (float q : EC) l.addAll(List.of(gerbe(70, q, 0, 26, ZT, 12, 6, .09f, 1))); for (int i = 0; i < 6; i++) { float a = i / 6f * TAU + .5f; for (int n = 0; n < 24; n++) l.add(new Eclat(TC + .3f, 0, cos(a) * 12, HY + 5, CC + 4 + sin(a) * 12, (al() - .5f) * 12, al() * 4 - 5, (al() - .5f) * 12, -19, .7f, .1f, 0)); } ETI = l.toArray(new Eclat[0]);
			for (int i = 0; i < 24; i++) VA[i] = new Bouffee(TT + .1f + al() * 1.1f, 0, (al() - .5f) * 9, .4f, ZT - 3 + (al() - .5f) * 5, (al() - .5f) * 6, 2, -al() * 3, 3, 1.3f, .85f, .8f, .73f, .3f);
		}
		public Meteo() { super(11.4f, false, "weather_station_plans"); }
		/** 0 : le ciel est fermé ; 1 : grand ouvert. */
		private static float ouv(float t) { return S(O1, O1 + 1, t) * (1 - S(TP + .1f, TP + .75f, t)) + (t > TF ? out((t - TF) / .75f) : 0); }
		private static float foudre(float t) { float s = 0; for (float q : EC) if (t > q) s = Math.max(s, Math.max(ex(t, q, 7), .8f * ex(t, q + .12f, 9))); return s; }
		@Override float[] haut(float t) { return mix(mix(hex(0x1a1c26), hex(0x3f7fd0), ouv(t)), hex(0x9fb0ff), .5f * foudre(t)); }
		@Override float[] bas(float t) { return mix(hex(0x3a3232), hex(0xffdc9a), ouv(t)); }
		@Override float etoiles(float t) { return 0; }
		@Override Jour jour(float t) { if (!dans(t, TR)) return super.jour(t); float o = ouv(t), f = foudre(t); return new Jour(o > .3f ? new float[] {1, .878f, .66f} : new float[] {.784f, .8f, .863f}, (.3f + .7f * o + 2 * f) / .6f, (.2f + .5f * o + .5f * f) / .65f, o > .3f ? 50 : 22, o > .3f ? CC + 20 : CC - 8); }
		@Override public float secousse(float t) { return Math.max(Math.max(.25f * ex(t, TC + .3f, 5), .25f * ex(t, TP + .1f, 6)), Math.max(.5f * ex(t, TF, 4), coup(t, EC, 0, .6f, 5))) + .05f * S(TT, TT + .1f, t) * (1 - S(2.7f, 3, t)); }
		@Override void jouer(Etat e, Toile w, float t) {
			float o = ouv(t), f = foudre(t), fin = S(9.65f, 10.1f, t), or = S(TO - .2f, TO + .3f, t) * (1 - S(TF, TF + .4f, t)), plu = S(TP + .5f, TP + 1, t) * (1 - S(TF, TF + .25f, t)), chute = -34 * fin * fin, eo = out(o), ap = S(1.2f, 1.7f, t), g0 = L(L(.5f, .34f, or), 1, o);
			Matrix4f m = m();
			for (Nuage n : NU) { float r = n.r + eo * (30 + n.k * 6) * (1 - n.r / 75) + fin * 50, a = n.a + eo * 1.1f + t * .012f, g = n.g * g0; boite(w, M.VOXEL, m.translation(sin(a) * r, n.y + eo * 2 + .2f * sin(t + n.k * 9), CC + 4 + cos(a) * r).scale(3.5f * ap, n.h, 3.5f * ap), g * L(.95f, 1, o), g * L(.97f, .98f, o), g, .05f + .3f * o + .6f * f, .05f + .27f * o + .6f * f, .07f + .22f * o + .75f * f); }
			tour(w, t, o, f, or, chute);
			// la couronne du ciel, ses six pignons, ses six piliers
			float kc = S(1.9f, 2.8f, t), tc = -o * 1.15f, hc = HY + 14 * (1 - out(kc)) + 30 * fin; if (kc > .02f && fin < .9f) { w.op = kc * (1 - fin); couronneInterieure(w, m().translate(0, hc, CC + 4).rotateX(PI / 2).rotateZ(tc), 120, .28f, 36.5f, 1.6f, .05f + .8f * f); w.op = 1;
				for (int i = 0; i < 6; i++) { float a = i / 6f * TAU + .26f; rg(w, m().translate(cos(a) * 28.56f, hc - .1f, CC + 4 + sin(a) * 28.56f).rotateX(PI / 2).rotateZ(tc * 120 / 18 + .17f), 18, .28f, 1.6f, 1.3f, 6, .8f * f, kc * (1 - fin)); barre(w, M.AIRAIN, V(cos(a) * 29, -1, CC + 4 + sin(a) * 29), V(cos(a) * 29, Math.max(-.5f, (hc - .7f) * out(kc) - 60 * fin), CC + 4 + sin(a) * 29), 1.1f, 1.1f, LAITON, ES); } }
			if (t > TC && fin < .5f) for (int i = 0; i < 6; i++) grappin(w, i, t, o, eo, tc, f);
			if (o > .02f) soleil(w, t, o);
			if (plu > .01f) pluie(e, w, t, 520, 32, plu * (1 - .9f * fin), 1, .55f, .72f, 1);
			for (int i = 0; i < 3; i++) { float a = t - EC[i]; if (a < 0 || a > .42f) continue; float al = (1 - a / .42f) * ((int) (a * 40) % 3 == 1 ? .45f : 1); int g = (int) (a * 22); Vector3f top = V(0, 28.5f, ZT); SceneGardien.foudre(w, V((i - 1) * 13, HY + 8, ZT + 6), top, i * 7 + g, al, .55f, .68f, 1, 5, 1.1f, 14); SceneGardien.foudre(w, top, V(0, 1.5f, CC), i * 11 + g + 50, al * .9f, 1, .8f, .45f, 3, .7f, 14);
				for (int k = 0; k < 6; k++) { float b = k / 6f * TAU + .5f; SceneGardien.foudre(w, top, V(cos(b) * 30, HY, CC + 4 + sin(b) * 30), i * 5 + b * 9 + g, al * .55f, .6f, .7f, 1, 4, .5f, 14); } }
			ondes(e, w, t, 1, 1, .75f, .38f, new float[] {TC + .3f, 0, CC + 4, 40}, new float[] {TP + .1f, 0, CC + 4, 40}, new float[] {EC[0], 0, ZT, 30}, new float[] {EC[1], 0, ZT, 30}, new float[] {EC[2], 0, ZT, 30}, new float[] {TF, 0, CC + 4, 80});
			for (Bouffee b : VA) bouffee(w, b, t, 0, 0, 0); eclats(e, w, ETI, t, 1, .95f, .8f, .7f, .6f, 1, .05f);
		}
		/** La tour à étages, son anémomètre et son baromètre géant. */
		private static void tour(Toile w, float t, float o, float f, float or, float chute) {
			for (int i = 0; i < 5; i++) { if (t <= TT + i * .17f) break; float l = ETAGES[i][0], h = ETAGES[i][1]; Matrix4f g = m().translate(0, L(-9, ETAGES[i][2], surgit(t, TT + i * .17f, .5f)) + chute, ZT); if (i == 0) bloc(w, M.VOXEL, g, l, h, l, 0, h / 2, 0, FONTE, EF); else if (i == 4) bloc(w, M.AIRAIN, g, l, h, l, 0, h / 2, 0, LAITON, ES); else bloc(w, M.PIERRE, g, l, h, l, 0, h / 2, 0, i == 2 ? ROUGE : BLANC, i == 2 ? ER : EB);
				bloc(w, M.AIRAIN, g, l + .5f, .4f, l + .5f, 0, h, 0, LAITON, ES); for (int a = -1; a < 2; a += 2) for (int b = -1; b < 2; b += 2) bloc(w, M.AIRAIN, g, .4f, h, .4f, a * l / 2, h / 2, b * l / 2, LAITON, ES); }
			if (t > TT + .85f) { Matrix4f g = m().translate(0, L(4, 17.8f, surgit(t, TT + .85f, .5f)) + chute, ZT); cyl(w, M.AIRAIN, g, .35f, .5f, 7, 10, 0, 3.5f, 0, LAITON, ES); cyl(w, M.VOXEL, g, .05f, .3f, 4, 8, 0, 9, 0, hex(0xe8e2d6), hex(0x4a4438)); for (int i = 0; i < 3; i++) bloc(w, M.AIRAIN, g, 1.6f - .4f * i, .25f, 1.6f - .4f * i, 0, 2 + i * 2, 0, LAITON, ES);
				g.translate(0, 6.6f, 0).rotateY(-(t * 2 + 14 * S(6.4f, 8.4f, t) + t * t * .1f)); for (int i = 0; i < 4; i++) { Matrix4f b = new Matrix4f(g).rotateY(i * PI / 2); bloc(w, M.AIRAIN, b, 3, .14f, .14f, 1.5f, 0, 0, LAITON, ES); tourner(w, M.AIRAIN, b.translate(3, 0, 0), 8, LAITON, EL, 0, -.6f, .42f, -.42f, .62f, 0, .62f, .05f, 0, .05f); } }
			float kb = surgit(t, 2.15f, .5f); if (kb <= .01f) return; Matrix4f b = m().translate(0, 9.2f + chute, ZT - 3.6f).scale(kb); Vector3f p = new Vector3f(); float r = 4.2f, c = .87f;
			for (int i = 0; i < 4; i++) { float x = i == 0 || i == 3 ? -1 : 1, y = i < 2 ? -1 : 1; b.transformPosition(x * r, y * r, 0, p); w.s(M.BAROMETRE, p.x, p.y, p.z, .5f - x / 2, .5f - y / 2, c, c, c, 1); }
			rg(w, new Matrix4f(b).translate(0, 0, -.3f), 40, .116f, 4.1f, .7f, 0, .1f + .6f * f, 1); for (int s = -1; s < 2; s += 2) rg(w, new Matrix4f(b).translate(s * 5.7f, -2.5f, 0).rotateZ(s * (o * 5 + t * .5f)), 14, .116f, .5f, .5f, 5, 0, 1);
			float A = PI * .33f, a = t < O1 ? -A : t < TP ? L(-A, A, back((t - O1) / .4f)) : t < TO ? L(A, 0, back((t - TP) / .3f)) : t < TF ? L(0, -A, back((t - TO) / .3f)) : L(-A, A, back((t - TF) / .4f)); Matrix4f n = new Matrix4f(b).translate(0, 0, -.38f).rotateZ(-a + .03f * sin(t * 31) * (or + .3f));
			lueur(w, M.VOXEL, en(n, 0, 1.5f, 0, .28f, 3.5f, .14f), false, .165f, .07f, .04f, 1); decoupe(w, new Matrix4f(n).translate(0, 3.1f, 0), .1f, NUL, new float[] {.7f, .137f, .118f}, -.42f, 0, .42f, 0, 0, .95f); bloc(w, M.AIRAIN, new Matrix4f(n).rotateZ(PI / 4), .9f, .9f, .2f, 0, 0, 0, LAITON, EL);
		}
		private static final float[] NUL = {0, 0, 0};
		/** Un grappin part de la couronne, mord dans les nuages et les entraîne. */
		private static void grappin(Toile w, int i, float t, float o, float eo, float tc, float f) {
			float k = out((t - TC) / .3f), a = i / 6f * TAU + .5f, A = a - tc, r0 = 12 + eo * 17, a1 = a + eo * 1.05f; Vector3f p = V(cos(A) * 33, HY - .5f, CC + 4 + sin(A) * 33), q = p.lerp(V(cos(a1) * r0, HY + 4.6f, CC + 4 + sin(a1) * r0), k, new Vector3f()); Matrix4f g = m().translate(q).rotateY(t < TC + .3f ? t * 20 : 0);
			bloc(w, M.VOXEL, g, .5f, 1.8f, .5f, 0, .4f, 0, ACIER, EAC); for (int j = 0; j < 4; j++) { Matrix4f b = new Matrix4f(g).rotateY(j * PI / 2); bloc(w, M.VOXEL, new Matrix4f(b).translate(.75f, 1.6f, 0).rotateZ(-.7f), .3f, 1.6f, .3f, 0, 0, 0, ACIER, EAC); bloc(w, M.VOXEL, b.translate(1.05f, 2.5f, 0).rotateZ(.5f), .3f, 1, .3f, 0, 0, 0, ACIER, EAC); }
			float mou = 1.6f * (1 - Math.abs(o - .5f) * .6f) * (1 - .8f * S(O1 - .1f, O1 + .2f, t) * (1 - S(O1 + .8f, O1 + 1, t))); Vector3f u = new Vector3f(p);
			for (int j = 1; j <= 22; j++) { Vector3f z = p.lerp(q, j / 22f, new Vector3f()); z.y -= sin(j / 22f * PI) * mou; float h = f * (.5f + .5f * hs(i * 9 + j + (int) (t * 30))); boolean c = j % 2 == 1; barre(w, M.VOXEL, u, z, c ? .3f : .16f, c ? .16f : .3f, new float[] {.78f, .52f, .22f}, new float[] {.17f + .6f * h, .09f + .7f * h, .03f + h}); u = z; }
		}
		/** Le soleil d'airain, derrière les nuages : un disque denté, seize rayons, et sa lumière qui tombe en pans. */
		private static void soleil(Toile w, float t, float o) {
			Vector3f c = V(0, 64, CC + 40), d = V(0, 1, -4).sub(c).normalize(); Matrix4f g = m().translate(c).rotateTowards(d, V(0, 1, 0)).rotateZ(t * .12f).scale(.6f + .4f * o); rg(w, new Matrix4f(g).rotateZ(t * .3f), 24, .5f, 9.4f, 1, 0, .6f, 1); disque(w, new Matrix4f(g).translate(0, 0, .02f), 9.3f, 1, .94f, .72f);
			for (int i = 0; i < 16; i++) { boolean im = i % 2 == 1; float a = i / 16f * TAU, r = im ? 16 : 17.5f, h = (im ? 6 : 9) / 2f, s = .8f + .2f * sin(t * 3 + i * 2); decoupe(w, new Matrix4f(g).translate(cos(a) * r, sin(a) * r, .5f).rotateZ(a - PI / 2).scale(s), .5f, NUL, im ? new float[] {1, .706f, .235f} : new float[] {1, .84f, .416f}, -1.3f, -h, 1.3f, -h, 0, h); }
			halo(w, 0, 63, CC + 38, 110 * o, 1, .824f, .478f, .8f * o); Vector3f p = new Vector3f();
			if (o > .05f) for (int i = 0; i < 9; i++) { float a = (i - 4) * .17f, al = .2f * o * (.7f + .3f * sin(t * 1.3f + i * 2)); Matrix4f r = m().translate(a * 63, 30, CC + 22).rotateX(.35f).rotateZ(a * .75f + PI); for (int k = 0; k < 4; k++) { float x = k == 0 || k == 3 ? -3.5f : 3.5f, y = k < 2 ? -38 : 38; r.transformPosition(x, y, 0, p); w.s(M.MUR_B, p.x, p.y, p.z, x < 0 ? 0 : .5f, y < 0 ? 1 : 0, 1, .85f, .54f, al); } }
		}
	}

	// ============================================================ 4. L'ENCLUME
	/** L'équipement passe sous un marteau de vingt tonnes : chaque coup remplit une fêlure d'airain fondu. */
	public static final class Forge extends SceneAmelioration {
		public static final float TR1 = 6.25f, TE = 8.6f; private static final float ZF = CC + 9; public static final float[] TC = {3.45f, 4.4f, 5.35f}, TH = {7.25f, 7.55f, 7.85f, 8.15f};
		private static final float[][] P0 = {{-7.107f, 7.6f}, {7.107f, 7.6f}, {-6.592f, 12.8f}, {6.592f, 12.8f}}; private static final float[] CORPS = {.3f, .7f, 1.15f, 1.75f}, FER = {.38f, .39f, .43f}, EFE = {.047f, .047f, .063f}, LI = {1, .812f, .447f}, CL = {.68f, .706f, .753f}, ECL = {.165f, .173f, .204f};
		private static final Eclat[] ETI; private static final Bouffee[] VA = new Bouffee[120];
		static {
			List<Eclat> l = new ArrayList<>(); for (float q : TC) { for (int i = 0; i < 200; i++) { float a = al() * TAU, v = 7 + al() * 13; l.add(new Eclat(q, 0, (al() - .5f) * 5, 4.9f, ZF - 1 + (al() - .5f) * 2, cos(a) * v, 2 + al() * 10, sin(a) * v * .8f - 2, -19, .5f + al() * .8f, .09f, 0)); } for (float[] p : P0) for (int i = 0; i < 22; i++) l.add(new Eclat(q + .06f, 0, p[0], p[1], ZF - 3.3f, (al() - .5f) * 7, al() * 5, -al() * 5, -19, .5f + al() * .4f, .06f, 0)); }
			for (int i = 0; i < 4; i++) l.addAll(List.of(gerbe(22, TH[i] + .28f, 0, CORPS[i], 0, 2.6f, 2.4f, .03f, .5f))); l.addAll(List.of(gerbe(60, TE, -.4f, 1.2f, .5f, 4, 4, .04f, .7f))); ETI = l.toArray(new Eclat[0]);
			for (int i = 0; i < 90; i++) { float a = al() * TAU, r = 2 + al() * 11; VA[i] = new Bouffee(TR1 + al() * .35f, 0, cos(a) * r, .5f + al() * 3, ZF - 2 + sin(a) * r * .5f, cos(a) * 4, 5 + al() * 8, sin(a) * 3 - 2, 5, 1 + al() * .7f, .933f, .9f, .855f, .42f); }
			for (int i = 0; i < 30; i++) { float s = i % 2 == 1 ? 1 : -1; VA[90 + i] = new Bouffee(TC[i % 3] - .32f + al() * .05f, 0, s * 2.2f, 21.6f, ZF, s * (7 + al() * 4), 1 + al() * 2, 0, 2.2f, .8f, .937f, .91f, .863f, .4f); }
		}
		public Forge() { super(10.6f, false, "garrison_forge_plans"); }
		@Override Jour jour(float t) { return dans(t, TR) ? new Jour(new float[] {1, .69f, .376f}, (.45f + 1.1f * fort(t, 4.5f, TC)) / .6f, .42f, 7, ZF - 6) : super.jour(t); }
		@Override public float secousse(float t) { float s = .15f * ex(t, TR1, 5); for (int i = 0; i < 3; i++) s = Math.max(s, (.5f + .12f * i) * ex(t, TC[i], 4.5f)); return s + .05f * S(1.5f, 1.6f, t) * (1 - S(2.3f, 2.6f, t)); }
		/** La hauteur du marteau : il s'arme, tombe, rebondit et remonte. */
		private static float marteau(float t) {
			float y = 14.5f; for (float q : TC) { if (t > q - .6f && t <= q - .28f) y = L(Math.min(y, 14.5f), 16.2f, S(q - .6f, q - .28f, t)); else if (t > q - .28f && t <= q) y = L(16.2f, 5, vite((t - q + .28f) / .28f)); else if (t > q && t < q + .62f) y = L(5, 14.5f, S(q + .14f, q + .58f, t)) + (t < q + .14f ? .25f * sin((t - q) / .14f * PI) : 0); } return y; }
		private static float pret(float t, float d) { return surgit(t, 1.5f + d, .6f); }
		@Override void jouer(Etat e, Toile w, float t) {
			float fc = fort(t, 4.5f, TC), fin = vite2(S(8.9f, 9.25f, t)), fr = S(TR1, TR1 + .5f, t), ch = 0; for (float q : TC) if (t > q) ch = Math.max(ch, exp(-(t - q) * .55f)); ch *= 1 - fr; float[] fe = {.05f + .22f * fc, .05f + .1f * fc, .06f + .05f * fc};
			if (t > 1.5f) { enclume(w, m().translate(0, -6 * (1 - pret(t, 0)) - 7 * fin, ZF), fe); portique(w, m().translate(0, -26 * (1 - pret(t, .2f)) - 28 * fin, ZF + .4f), t, fc);
				Matrix4f g = m().translate(0, (t > 2.2f ? marteau(t) : -10) + (t < 2.9f ? -22 * (1 - S(2.2f, 2.9f, t)) : 0) - 34 * fin, ZF + .2f); bloc(w, M.PIERRE, g, 5.6f, 3.4f, 3.6f, 0, 1.9f, 0, FER, fe); bloc(w, M.AIRAIN, g, 6.1f, .5f, 4, 0, 3.4f, 0, LAITON, ES); bloc(w, M.VOXEL, g, 5.2f, .35f, 3.3f, 0, .1f, 0, CL, ECL); lueur(w, M.VOXEL, en(g, 0, 1.2f, 0, 5.7f, .25f, 3.7f), false, LI[0], LI[1], LI[2], 1); cyl(w, M.VOXEL, g, .75f, .75f, 14, 14, 0, 10.5f, 0, hex(0xcfd3dc), hex(0x33353d)); rg(w, new Matrix4f(g).translate(0, 2.4f, -1.95f).rotateZ(t), 14, .075f, .25f, .1f, 5, 0, 1); }
			for (int i = 0; i < 4; i++) piece(e, w, i, t, ch, fr); arme(e, w, t, ch, fr); for (int i = 0; i < 4; i++) bras(w, i, t);
			if (fc > .02f) halo(w, 0, 5.4f, ZF - 2.4f, 12 * fc, 1, .875f, .604f, fc); halo(w, 0, 5, ZF - 2.2f, 7 + 14 * fc, 1, .54f, .165f, .25f * ch + .5f * fc); lueurSol(w, 0, ZF - 2, 22, 1, .54f, .165f, (.1f * S(2, 3, t) + .5f * fc) * (1 - fin));
			for (float q : TC) { onde(e, w, t, q, 0, ZF, 34, 1, 1, .75f, .38f); onde(e, w, t, q + .12f, 0, ZF, 22, 1, 1, .75f, .38f); } onde(e, w, t, TR1, 0, ZF, 26, 1, 1, .75f, .38f); for (float q : TH) onde(e, w, t, q + .28f, 0, 0, 7, 1, 1, .75f, .38f); onde(e, w, t, TE, 0, 0, 14, 1, 1, .75f, .38f);
			for (Bouffee b : VA) bouffee(w, b, t, 0, 0, 0); eclats(e, w, ETI, t, 1, .9f, .55f, 1, .45f, .1f, .05f);
		}
		private static float vite2(float x) { return x * x; }
		private static void enclume(Toile w, Matrix4f g, float[] fe) {
			bloc(w, M.VOXEL, g, 8.4f, .9f, 5, 0, .45f, 0, FONTE, EF); float[][] b = {{6.6f, .9f, 4, 1.3f}, {4, 1.3f, 2.8f, 2.3f}, {7.4f, .7f, 3.4f, 3.2f}, {9.6f, 1.1f, 3.8f, 4.05f}}; for (float[] q : b) bloc(w, M.PIERRE, g, q[0], q[1], q[2], 0, q[3], 0, FER, fe); bloc(w, M.VOXEL, g, 9.8f, .16f, 3.9f, 0, 4.55f, 0, hex(0x9aa0ad), new float[] {.133f + .3f * fe[0], .141f + .2f * fe[0], .173f});
			for (int i = 0; i < 4; i++) bloc(w, M.PIERRE, g, 1.1f, .95f - i * .2f, 3.2f - i * .65f, -5.2f - i, 4.1f + i * .08f, 0, FER, fe); bloc(w, M.PIERRE, g, 1.8f, .8f, 3.2f, 5.5f, 4.1f, 0, FER, fe); lueur(w, M.VOXEL, en(g, 0, .92f, 0, 8.5f, .12f, 5.1f), false, LI[0], LI[1], LI[2], 1);
		}
		private static void portique(Toile w, Matrix4f g, float t, float fc) {
			for (int s = -1; s < 2; s += 2) { bloc(w, M.AIRAIN, g, 1.7f, 19, 2.6f, s * 11, 9.5f, 0, LAITON, ES); bloc(w, M.VOXEL, g, 2.3f, 1.2f, 3.4f, s * 11, .6f, 0, FONTE, EF); lueur(w, M.VOXEL, en(g, s * 10.05f, 9.5f, 0, .3f, 17, 2.8f), false, LI[0], LI[1], LI[2], 1); rg(w, new Matrix4f(g).translate(s * 6.2f, 19.4f, -2.4f).rotateZ(s * marteau(t) * .45f), 22, .2f, 1.2f, .6f, 6, .5f * fc, 1); }
			bloc(w, M.AIRAIN, g, 25.5f, 2, 3.4f, 0, 19.4f, 0, LAITON, ES); bloc(w, M.VOXEL, g, 26, .5f, 3.8f, 0, 20.6f, 0, FONTE, EF); cyl(w, M.AIRAIN, g, 1.9f, 1.9f, 4.6f, 18, 0, 21.6f, 0, LAITON, ES); cyl(w, M.VOXEL, g, 2.2f, 2.2f, .5f, 18, 0, 19.9f, 0, FONTE, EF); cyl(w, M.VOXEL, g, 2.2f, 2.2f, .5f, 18, 0, 23.7f, 0, NOIRE, LI);
		}
		private static final float[] NOIRE = {0, 0, 0};
		/** Les voxels d'une pièce : les fêlures reviennent en airain fondu, une famille par coup. */
		private static void voxels(Toile w, Puzzle g, Matrix4f m, float cote, float t, float ch, float fr) {
			float px = cote * g.pas;
			g.va(w, m, px, 1, .74f, .2f, null, (i, o) -> { float x = g.x[i], y = g.y[i], z = 0; o[4] = .16f * ch; if (g.k[i] > 0) { float a = t - TC[g.k[i] - 1]; if (a < 0) o[3] = 0; else { float u = 1 - out(a / .22f); o[4] = Math.min(1, 1.15f * exp(-Math.max(0, a - .1f) * .6f)) * (1 - fr); x += g.rx[i] * 9 * u; y += g.ry[i] * 9 * u; z = (g.rz[i] * 9 - 2) * u; } } o[0] = x * px; o[1] = y * px; o[2] = z * px; });
		}
		private static void piece(Etat e, Toile w, int i, float t, float ch, float fr) {
			float th = TH[i], a = S(1.15f + i * .06f, 2.5f + i * .06f, t), b = S(th - .1f, th + .28f, t); if (b >= 1 || e.objet == null) return; Vector3f c = V(e.lanceur.x, CORPS[i], e.lanceur.z), p = c.lerp(V(P0[i][0], P0[i][1], ZF - 3.3f), a, new Vector3f()); p.y += 3 * sin(a * PI) * (1 - b); p.lerp(c, b); if (b > 0) p.y += 1.8f * sin(b * PI); float s = L(.24f, 1, a) * L(1, .24f, b);
			voxels(w, tenue(e, i, false), m().translate(p.x, p.y + .12f * sin(t * 2 + i) * a, p.z).rotateY((1 - a) * 6 + b * 6 + .12f * sin(t * 1.3f + i * 2)).scale(s), .235f, t, ch, fr); halo(w, p.x, p.y, p.z + .6f, (3 + 5 * ch) * s, 1, .69f, .29f, .12f + .35f * ch);
		}
		private static void arme(Etat e, Toile w, float t, float ch, float fr) {
			float a = S(1.15f, 2.7f, t), b = S(TE - .4f, TE, t); if (b >= 1 || e.objet == null) return; Vector3f p = V(e.lanceur.x - .4f, 1.1f, e.lanceur.z + .4f).lerp(V(0, 6.1f, ZF - 1.6f), a).lerp(V(e.lanceur.x - .42f, 1.9f, e.lanceur.z + .3f), b); p.y += 4 * sin(a * PI) * (1 - a) + 2 * sin(b * PI); float ec = 0; for (float q : TC) if (t > q && t < q + .3f) ec = .7f * sin((t - q) / .3f * PI);
			voxels(w, tenue(e, 4, false), m().translate(p.x, p.y + ec * .5f, p.z).rotateX(-.5f * S(2.4f, 2.8f, t) * (1 - b)).rotateY((1 - a) * 7 + b * 7).rotateZ(-PI / 4).scale(L(.22f, 1, a) * L(1, .22f, b)), .48f, t, ch, fr); halo(w, p.x, p.y, p.z - .5f, (4 + 9 * ch) * (1 - b * .8f), 1, .69f, .29f, .1f + .4f * ch);
		}
		/** Un bras mécanique : il tient sa pièce sous les coups, puis la repose sur le joueur. */
		private static void bras(Toile w, int i, float t) {
			int s = i % 2 == 1 ? 1 : -1, h = i < 2 ? 1 : 0, j = new int[] {2, 3, 0, 1}[i]; float k = pret(t, .35f + i * .05f), th = TH[j], sol = S(8.5f, 8.8f, t), at = S(2.3f, 2.7f, t), bas = 1 - cl(k); if (k <= .02f || sol >= 1) return;
			Vector3f p = V(P0[j][0] + s * 2.3f, P0[j][1], ZF - 3.3f).lerp(V(s * 9, 5 + 5 * h, ZF - 3), 1 - at).lerp(V(s * 3.2f, 3 + 2 * h, ZF - 7), S(th - .15f, th + .12f, t) * (1 - S(th + .3f, th + .7f, t))), b = V(s * 15, 1 - 16 * bas - 16 * sol, ZF - 1 - h * 3); p.y -= 20 * sol + 20 * bas; Vector3f c = b.lerp(p, .5f, new Vector3f()); c.x += s * 3.4f; c.y += 3.2f;
			barre(w, M.AIRAIN, b, c, .95f, .95f, LAITON, ES); barre(w, M.AIRAIN, c, p, .75f, .75f, LAITON, ES); bloc(w, M.VOXEL, m().translate(b), 3, 1, 3, 0, -.5f, 0, FONTE, EF);
			for (int u = 0; u < 2; u++) { Vector3f q = u == 0 ? c : p; if (q.y > 1) rg(w, m().translate(q.x, q.y, q.z - .45f).rotateZ(t * (u == 1 ? -1 : 1) + p.y * .3f), 12, .13f, .3f, .9f, 5, 0, 1); }
			float se = .45f + .35f * (1 - at) + .5f * S(th - .16f, th - .05f, t); for (int u = -1; u < 2; u += 2) bloc(w, M.VOXEL, m().translate(p.x - s * .75f, p.y + u * se, p.z).rotateZ(-u * s * -.9f), .4f, 1.7f, .5f, 0, 0, 0, FONTE, EF);
		}
	}
}
