package fr.chatmort.airain.effets.scene;

import static fr.chatmort.airain.effets.scene.Pinceau.*;
import static fr.chatmort.airain.effets.scene.SceneJugement.*;

import java.util.Random;

import org.joml.Matrix4f;
import org.joml.Vector3f;

import fr.chatmort.airain.effets.scene.SceneJugement.Etat;
import fr.chatmort.airain.effets.scene.Toile.M;

/**
 * 2.0 : l'assaut de la balise, d'après l'aperçu validé par Liam le 31 décembre 2026. L'origine est au pied de la tour ; e.force = rayon du cercle.
 * Quatre scènes se superposent : la muraille (toute la durée de l'alerte), le compte à rebours, les foreuses, la victoire.
 */
public final class SceneSiege {
	private SceneSiege() {}
	/** Le compte à rebours dure huit secondes : même durée que Assaut.COMPTE. */
	public static final float ZERO = 8;
	/** Marge entre le cercle d'apparition et la muraille : les automates sortent à son pied. */
	public static final float MARGE = 10;
	/** Foreuses : la première crève le sol après ce délai ; l'automate apparaît quand le cône s'ouvre, puis il est libre. */
	public static final float PERCE = 1.5f, OUVRE = 1, OUVRE_G = 1.35f, LIBRE = 2.1f, LIBRE_G = 3.1f;
	/** Victoire : l'onde part, le cadran d'or s'ouvre, les rouages arrivent dans les mains. */
	public static final float SOUFFLE = 2.9f, CADRAN = 5.6f, MAINS = CADRAN + 1.95f + 1.3f;
	private static final float VO = 40, PH = 5.9f;
	static float rayon(Etat e) { return e.force + MARGE; }

	/** Une foreuse sur un seul nombre : écart en blocs (x, z de -256 à 255, y de -64 à 63), instant (vingtièmes de seconde, 0 à 63), géante. Codé pour tenir dans un entier. */
	public static int coder(int x, int y, int z, float t, boolean geante) { return (x + 256 & 511) << 23 | (z + 256 & 511) << 14 | (y + 64 & 127) << 7 | (Math.round((t - PERCE) * 20) & 63) << 1 | (geante ? 1 : 0); }
	public static float[] lire(int c) { return new float[] {(c >>> 23) - 256 + .0f, (c >> 7 & 127) - 64, (c >> 14 & 511) - 256, PERCE + (c >> 1 & 63) / 20f, c & 1}; }

	// ------------------------------------------------------------ outils communs
	private static final Random AL = new Random(48);
	private static float al() { return AL.nextFloat(); }
	private static float[][] hasard(int n, int k) { float[][] r = new float[n][k]; for (float[] l : r) for (int i = 0; i < k; i++) l[i] = AL.nextFloat(); return r; }
	private static final float[][] CASSE = hasard(960, 8), PLUIE = hasard(70, 7), POUSSIERE = hasard(170, 4), DEBRIS = hasard(44, 7), TERRE = hasard(256, 6), GERBE = hasard(420, 7), NUEE = hasard(40, 4);
	static final float[] BLANC = {1, 1, 1};

	/** Hauteur du sol au pied de la muraille, à l'angle a. */
	private static float pied(Etat e, float a) {
		int n = e.bord.length - 1; if (n < 1) return 0;
		float q = a / TAU; q = (q - (float) Math.floor(q)) * n; int i = Math.min(n - 1, (int) q); return L(e.bord[i], e.bord[i + 1], q - i);
	}
	/** Une image à plat dans le plan x, y de « t ». */
	private static void plaque(Toile w, M m, Matrix4f t, float dl, float dh, float u0, float v0, float u1, float v1, float r, float g, float b, float a) {
		if (a <= .004f || dl < .005f) return;
		Vector3f p = new Vector3f();
		for (int i = 0; i < 4; i++) { boolean x = i == 1 || i == 2, y = i > 1; t.transformPosition(x ? dl : -dl, y ? dh : -dh, 0, p); w.s(m, p.x, p.y, p.z, x ? u1 : u0, y ? v0 : v1, Math.min(1, r), Math.min(1, g), Math.min(1, b), Math.min(1, a)); }
	}
	/** Une part d'anneau de lumière, dans le plan x, y de « t ». */
	private static void part(Toile w, M m, Matrix4f t, float r0, float r1, float a0, float a1, int n, float r, float g, float b, float a) {
		if (a <= .004f) return;
		Vector3f p = new Vector3f(); float k = m == M.LUM ? a : 1, o = m == M.LUM ? 1 : a;
		for (int i = 0; i < n; i++) for (int c = 0; c < 4; c++) { float q = L(a0, a1, (i + (c == 1 || c == 2 ? 1 : 0)) / (float) n), d = c > 1 ? r1 : r0; t.transformPosition(cos(q) * d, sin(q) * d, 0, p); w.s(m, p.x, p.y, p.z, .5f, .5f, Math.min(1, r * k), Math.min(1, g * k), Math.min(1, b * k), Math.min(1, o)); }
	}
	/** Le cercle tracé en lumière au pied de la muraille, de l'angle a0 à a1, à la hauteur dy. */
	private static void rond(Etat e, Toile w, float dy, float l, float r, float g, float b, float al, float a0, float a1) {
		if (al <= .01f || a1 <= a0) return;
		float R = rayon(e); int n = Math.max(2, (int) (R * (a1 - a0) / 2.2f)); Vector3f p = new Vector3f(sin(a0) * R, pied(e, a0) + dy, cos(a0) * R), q = new Vector3f();
		for (int i = 1; i <= n; i++) { float a = L(a0, a1, i / (float) n); q.set(sin(a) * R, pied(e, a) + dy, cos(a) * R); seg(w, p, q, l, l, r, g, b, al, al); p.set(q); }
	}

	private static final float[] HM = {5, 5, 6.5f}, YM = {0, 5, 10};
	private static final M[] MM = {M.MUR_SEUIL, M.MUR_ETAGE, M.MUR_CRETE};
	/** Éclat et âge de la casse de chaque plaque de la muraille. */
	private interface Plaque { void en(int i, float angle, int etage, float[] o); }
	/** La muraille : des plaques sur trois étages qui suivent le terrain. Une plaque cassée s'envole en tournant, couleur c2. */
	private static void muraille(Etat e, Toile w, float[] c, float[] c2, Plaque f) {
		int N = e.bord.length - 1; if (N < 8) return;
		float R = rayon(e), l = TAU * R / N * 1.005f; float[] o = new float[2]; Vector3f p = new Vector3f(); Matrix4f m = new Matrix4f();
		for (int i = 0; i < N; i++) {
			float a0 = i / (float) N * TAU, a1 = (i + 1) / (float) N * TAU, a = (a0 + a1) / 2, x0 = sin(a0) * R, z0 = cos(a0) * R, x1 = sin(a1) * R, z1 = cos(a1) * R, h0 = e.bord[i] - .25f, h1 = e.bord[i + 1] - .25f;
			for (int s = 0; s < 3; s++) {
				o[0] = o[1] = 0; f.en(i, a, s, o); float k = o[0], b = o[1]; if (k <= .004f) continue;
				float mx = (x0 + x1) / 2, my = (h0 + h1) / 2 + YM[s] + HM[s] / 2, mz = (z0 + z1) / 2;
				if (b <= 0) {
					// de près, la muraille s'efface un peu pour ne jamais boucher la vue
					k = Math.min(1, k * S(1.5f, 7, w.oeil.distance(mx, Math.min(my, Math.max(my - 3, w.oeil.y)), mz)));
					w.s(MM[s], x0, h0 + YM[s], z0, 0, 1, c[0], c[1], c[2], k); w.s(MM[s], x1, h1 + YM[s], z1, 1, 1, c[0], c[1], c[2], k);
					w.s(MM[s], x1, h1 + YM[s] + HM[s], z1, 1, 0, c[0], c[1], c[2], k); w.s(MM[s], x0, h0 + YM[s] + HM[s], z0, 0, 0, c[0], c[1], c[2], k);
				} else {
					float[] d = CASSE[(i * 3 + s) % CASSE.length]; float v = k * Math.max(0, 1 - b / 1.9f), r = R + (4 + d[2] * 13) * b, u = (d[0] - .5f) * 6 * b, t = Math.max(.01f, 1 - b * .32f);
					p.set(sin(a) * r + cos(a) * u, my + (2 + d[1] * 9) * b - 7 * b * b, cos(a) * r - sin(a) * u); p.y = Math.max(h0 + .4f, p.y);
					m.translation(p).rotate((d[3] * 8 - 4) * b, new Vector3f(d[4] - .5f, d[5] - .5f, d[6] - .49f).normalize()).rotateY(a + PI);
					plaque(w, MM[s], m, l * t / 2, HM[s] * t / 2, 0, 0, 1, 1, c2[0], c2[1], c2[2], v);
				} } }
	}
	/** L'éclat ordinaire d'une plaque : un frémissement qui court le long du mur. */
	private static float ordinaire(float a, float t, int s) { return (.55f + .16f * sin(a * 30 - t * 5 + s)) * (s == 0 ? 1 : s == 1 ? .78f : .66f); }

	/** Les faisceaux et le feu du phare. */
	private static void phare(Etat e, Toile w, float k, float an, float[] c, float[] c2, float fl, float faisceau) {
		if (k > .01f && faisceau > .01f) for (int i = 0; i < 2; i++) tube(w, new Matrix4f().translate(0, PH, 0).rotateY(an + i * PI).rotateZ(-PI / 2), .22f, 3.4f, (rayon(e) - 1) * k, 1, c[0], c[1], c[2], .34f * k * faisceau);
		w.image(M.HALO_B, 0, PH, 0, .1f + 3.4f * k + 4 * fl, .1f + 3.4f * k + 4 * fl, c[0], c[1], c[2], .9f * k); w.image(M.HALO_B, 0, PH, 0, .1f + 8 * k + 16 * fl, .1f + 8 * k + 16 * fl, c2[0], c2[1], c2[2], .4f * k + .3f * fl);
	}
	/** Le plafond d'orage au-dessus de l'arène ; trou : rayon de la déchirure (0 à 1). */
	private static void nuages(Etat e, Toile w, float t, float op, float trou, float r, float g, float b) {
		if (op <= .01f) return;
		int A = 48, B = 14; float R = Math.max(210, rayon(e) * 2.4f), y = 74; float[] d = new float[3];
		for (int j = 0; j < B; j++) { float q0 = trou > 0 ? L(Math.max(0, trou - .06f), 1, j / (float) B) : j / (float) B, q1 = trou > 0 ? L(Math.max(0, trou - .06f), 1, (j + 1) / (float) B) : (j + 1) / (float) B;
			for (int i = 0; i < A; i++) for (int c = 0; c < 4; c++) { float a = (i + (c == 1 || c == 2 ? 1 : 0)) / (float) A * TAU, q = c > 1 ? q1 : q0, v = t * .025f + .5f * sin(t * .05f) * (1.2f - q) + 1.6f * (1 - q);
				float s = trou > 0 ? q - trou - .03f * sin(a * 7 + t) - .02f * sin(a * 17 - t) : 1, o = trou > 0 ? S(0, .09f, s) : 1, br = trou > 0 ? exp(-Math.abs(s) * 14) * .8f : 0;
				w.s(M.NUAGES, cos(a) * q * R, y, sin(a) * q * R, .5f + cos(a + v) * q * .5f, .5f + sin(a + v) * q * .5f, Math.min(1, r + br), Math.min(1, g + br * .82f), Math.min(1, b + br * .5f), op * o * (1 - S(.45f, .98f, q))); } }
	}
	/** Un éclair brisé, du ciel au point b. */
	private static void foudre(Toile w, Vector3f a, Vector3f b, int gr, float al, float am) {
		if (al <= .01f) return;
		int n = 18; Vector3f p = new Vector3f(a), q = new Vector3f(), f = new Vector3f();
		for (int i = 1; i <= n; i++) { a.lerp(b, i / (float) n, q); if (i < n) q.add((hs(gr * 31 + i * 7) - .5f) * am, (hs(gr * 17 + i * 3) - .5f) * am * .5f, (hs(gr * 13 + i * 5) - .5f) * am);
			seg(w, p, q, 2.4f, 2.4f, 1, .35f, .2f, al * .16f, al * .16f); seg(w, p, q, .75f, .75f, 1, .35f, .2f, al * .6f, al * .6f); seg(w, p, q, .25f, .25f, 1, .95f, .9f, al, al);
			if (i < n - 3 && hs(gr + i * 9.7f) > .66f) { f.set(q).add((hs(i + gr) - .5f) * am * 1.6f, -hs(i * 2 + gr) * am * 1.6f, (hs(i * 3 + gr) - .5f) * am * 1.6f); seg(w, q, f, .5f, .04f, 1, .35f, .2f, al * .8f, 0); }
			p.set(q); }
	}
	/** Un éclair qui frappe la muraille à l'angle an, a secondes après sa chute. */
	private static void frappe(Etat e, Toile w, float an, float a, int gr) {
		if (a <= 0 || a > .38f) return;
		float R = rayon(e), x = sin(an) * R, z = cos(an) * R; foudre(w, new Vector3f(x * .85f + 6, 73, z * .85f), new Vector3f(x, pied(e, an), z), gr + (int) (a * 20), (1 - a / .38f) * (.6f + .4f * sin(a * 80)), 9);
	}
	private static float eclat(float t, float quand) { return t > quand ? exp(-(t - quand) * 9) * (.6f + .4f * sin((t - quand) * 90)) : 0; }

	/** Le cadran géant, qui fait face à celui qui regarde ; de loin il se fait plus grand pour rester lisible. */
	private static float grandeur(Toile w) { return cl(w.oeil.length() / 40, 1, 2); }
	/** o : ouverture ; col : couleur ; rot : rotation des roues ; n : chiffre (9 = V) ; huit : huit secteurs, ou cinq. */
	private static Matrix4f cadran(Toile w, float y, float o, float[] col, float rot, int n, float al, boolean huit, float gc, float chiffre) {
		Matrix4f t = faceOeil(w, 0, y, 0).scale(o);
		part(w, M.OMBRE, new Matrix4f(t).translate(0, 0, -.1f), .01f, 6.6f, 0, TAU, 40, .047f, .02f, .024f, .62f * al);
		w.op = al;
		roue(w, new Matrix4f(t).translate(0, 0, -.7f).rotateZ(rot), 44, .17f, 6.5f, .5f, 0, .35f);
		for (int i = 0; i < 6; i++) { float a = (i + .5f) * TAU / 6; roue(w, new Matrix4f(t).translate(cos(a) * 9.9f, sin(a) * 9.9f, -.6f).rotateZ(a + PI + PI / 14 - 44 / 14f * (rot - a)), 14, .17f, .8f, .4f, 3, .3f); }
		w.op = 1;
		plaque(w, huit ? M.CADRAN8 : M.CADRAN5, new Matrix4f(t).translate(0, 0, .08f), 6.5f, 6.5f, 0, 0, 1, 1, col[0], col[1], col[2], al);
		float u = n % 5 / 5f, v = n / 5 / 2f; plaque(w, M.CHIFFRES, new Matrix4f(t).translate(0, 0, .3f), 2.3f * gc, 2.3f * gc, u + .002f, v + .004f, u + .198f, v + .496f, L(col[0], 1, .55f), L(col[1], 1, .55f), L(col[2], 1, .55f), al * chiffre);
		return t;
	}
	private static final float[] ROUGE = {1, .19f, .125f}, OR = {1, .7f, .235f};
	private static float[] mel(float[] a, float[] b, float k) { return new float[] {L(a[0], b[0], k), L(a[1], b[1], k), L(a[2], b[2], k)}; }
	/** Les couleurs du ciel de l'assaut : k = rouge de l'orage. */
	private static float[] haut(float k) { return mel(teinte(0x0d1024), teinte(0x140406), k * .85f); }
	private static float[] bas(float k) { return mel(teinte(0x2a2440), teinte(0x6a1a12), k * .8f); }

	// ============================================================ LA MURAILLE, tant que dure l'alerte
	/** Le ciel rouge monte pendant le compte à rebours, puis reste. */
	private static float rougeoie(float t) { return S(.3f, 3, t) * .55f + .45f * S(5, 8, t); }
	/** L'orage de l'assaut : un éclair toutes les sept secondes environ. */
	private static float tombe(float t) { float n = (float) Math.floor(t / 7); return n * 7 + hs(n) * 5; }
	static final class Mur implements Scene {
		@Override public float duree() { return 1e7f; }
		@Override public float fige() { return 0; }
		@Override public float suit() { return 0; }
		@Override public float voile(float t) { return .1f * S(.2f, 1.4f, t); }
		@Override public float secousse(float t) { return t > 9 ? .07f * exp(-Math.max(0, t - tombe(t)) * 7) * (t > tombe(t) ? 1 : 0) : 0; }
		@Override public Ciel ciel(float t) {
			float k = rougeoie(t), v = S(.3f, 2.5f, t), f = t > 9 ? eclat(t, tombe(t)) : 0;
			return new Ciel(v * .96f, haut(k), bas(k), .6f * v * (1 - k), 0, .55f * v, new float[] {.17f * k + .3f * f, .06f * k + .16f * f, .05f * k + .14f * f});
		}
		@Override public void dessiner(Etat e, Toile w) {
			float t = e.t, T = e.compte, vie = 1 - e.sortie, k = S(.25f, 1.1f, t) * vie, z = T - ZERO, e0 = T >= 0 && z > 0 ? exp(-z * 2.6f) : 0;
			float b = T >= 0 ? battement(T) : 0, h = T >= 0 ? coeur(T) : 0, ro = rougeoie(t), f = t > 9 ? eclat(t, tombe(t)) : 0, p = e.perce >= 0 ? .35f * exp(-Math.max(0, e.perce - PERCE) * 1.2f) * S(PERCE - .3f, PERCE, e.perce) : 0;
			phare(e, w, k, e.phare, new float[] {1, .32f, .21f}, new float[] {1, .16f, .08f}, .5f * b + 1.2f * e0, 1);
			nuages(e, w, t, S(.6f, 3, t) * vie * .96f, 0, .54f + .3f * ro + .4f * f + .4f * e0, .44f + .3f * f + .1f * e0, .44f + .28f * f + .1f * e0);
			float re = S(.75f, 2.1f, t) * 1.04f; float[] c = mel(ROUGE, new float[] {1, .44f, .25f}, cl(.5f * e0 + .3f * h));
			muraille(e, w, c, c, (i, a, s, o) -> { float d = Math.abs((a + PI) % TAU - PI) / PI, q = re * 1.02f - d - .03f * s; if (q <= 0) return; float fr = re < 1.03f ? exp(-q * 16) : 0;
				o[0] = (ordinaire(a, t, s) + .5f * b * (s == 0 ? 1 : .5f) + .75f * h + 1.6f * fr + 1.5f * e0 + p + .3f * f) * vie; });
			float rr = PI * cl(re); if (t > .75f) { rond(e, w, .3f, .34f, 1, .35f, .2f, .9f * vie, -rr, rr); rond(e, w, 5, .1f, 1, .45f, .3f, .55f * vie, -rr, rr); }
			if (re < 1 && t > .75f) for (int s = -1; s < 2; s += 2) { float x = sin(s * rr) * rayon(e), y = pied(e, s * rr), zz = cos(s * rr) * rayon(e); seg(w, new Vector3f(x, y, zz), new Vector3f(x, y + 22, zz), .9f, .1f, 1, .8f, .6f, 1, 0); }
			if (t > 9) frappe(e, w, hs((float) Math.floor(t / 7) + .5f) * TAU, t - tombe(t), (int) (t / 7) * 10);
		}
	}

	// ============================================================ LE COMPTE À REBOURS
	/** Le coup de chaque seconde, puis le cœur des trois dernières. */
	private static float battement(float t) { return t < 1 || t >= ZERO ? 0 : exp(-(t % 1) * 5); }
	private static float coeur(float t) { return t < 5 || t > ZERO ? 0 : Math.max(exp(-(t % 1) * 7), .7f * exp(-((t + .72f) % 1) * 8)); }
	/** Les éclairs du compte à rebours : instant, angle. */
	private static final float[][] FO = {{5.15f, .6f}, {6.2f, 3.9f}, {7.05f, 2.3f}, {7.6f, 5.3f}, {8.05f, .2f}, {8.15f, 2.9f}, {8.3f, 4.4f}, {8.9f, 1.4f}};
	static final class Compte implements Scene {
		private static final float YC = 17.5f;
		private final Eclat[] fin = new Eclat[220], sec = new Eclat[16 * 7];
		Compte() {
			for (int i = 0; i < fin.length; i++) { float a = al() * TAU, b = (float) Math.asin(al() * 2 - 1), v = 8 + al() * 20; fin[i] = new Eclat(ZERO, 0, 0, 0, 0, cos(a) * cos(b) * v, sin(b) * v + 3, sin(a) * cos(b) * v, -13, .9f + al() * 1.3f, .12f, .7f); }
			for (int i = 0; i < sec.length; i++) { float a = al() * TAU; sec[i] = new Eclat(1 + i / 16, 0, cos(a) * 5, sin(a) * 5, .4f, cos(a) * 6, sin(a) * 6 + 2, al() * 3, -19, .4f + al() * .5f, .07f, 0); }
		}
		@Override public float duree() { return 10.6f; }
		@Override public float fige() { return 0; }
		@Override public float suit() { return 0; }
		@Override public float voile(float t) { return .24f * S(.2f, 1.4f, t) * (1 - .5f * S(ZERO, ZERO + .2f, t)) * (1 - S(9.2f, 10.5f, t)); }
		@Override public float champ(float t) { return t > ZERO ? .12f * exp(-(t - ZERO) * 3) : 0; }
		@Override public float secousse(float t) {
			float s = coups(t, new float[] {.25f, .05f, 9}, new float[] {ZERO, .6f, 2.4f}); if (t > 1 && t < ZERO) s = Math.max(s, (.05f + .012f * (int) t) * exp(-(t % 1) * 8));
			for (float[] f : FO) if (t > f[0]) s = Math.max(s, .16f * exp(-(t - f[0]) * 7)); return s;
		}
		@Override public void dessiner(Etat e, Toile w) {
			float t = e.t, z = t - ZERO, b = battement(t), h = coeur(t), e0 = z > 0 ? exp(-z * 2.6f) : 0, R = rayon(e), g = grandeur(w), y = YC * g + .25f * sin(t * 1.2f);
			// les ondes au sol : l'appel, chaque seconde, zéro
			for (int i = 0; i < 3; i++) { float n = i == 0 ? .25f : i == 1 ? (float) Math.floor(t) : ZERO, a = t - n; boolean gr = i != 1; if (a <= 0 || i == 0 && e.pente > 0 || i == 1 && (t < 1 || t >= ZERO)) continue;
				float v = gr ? 44 : 15, l = gr ? R / 44 + .5f : .85f; if (a < l) onde(e, w, a * v, .1f, 1, .29f, .19f, .9f * (1 - a / l)); }
			float nap = .16f * S(.25f, 1.1f, t) * (1 - S(8.5f, 10, t)) + .16f * b + .5f * e0; tapis(e, w, M.HALO_B, 0, 0, 19, 0, .06f, 1, .16f, .08f, q -> nap);
			// le cadran
			float se = cl(t, 0, 7.999f); int is = (int) se; float sa = is == 0 ? 0 : back((se - is) / .22f), ec = z > 0 ? 1 - S(0, .16f, z) : 1, o = back((t - .35f) / .6f) * (1 + .05f * b) * (z > 0 ? 1 + z * 1.2f : 1) * g;
			float[] c = mel(new float[] {1, .35f, .23f}, BLANC, .25f * b);
			if (t > .35f && ec > .01f) {
				Matrix4f m = cadran(w, y, o, c, (is + sa) * TAU / 22, Math.max(1, 8 - (int) t), ec, true, 1 + .45f * b, 1);
				float ai = -(is == 0 ? 0 : is - 1 + sa) * TAU / 8; Matrix4f n = new Matrix4f(m).translate(0, 0, .18f).rotateZ(ai);
				if (ec > .4f) { lueur(w, M.VOXEL, en(n, 0, 3.6f, 0, .2f, 2.6f, .16f), false, 1, .88f, .69f, 1); lueur(w, M.VOXEL, new Matrix4f(n).translate(0, 4.7f, 0).rotateZ(PI / 4).scale(.62f, .62f, .2f), false, 1, .88f, .69f, 1); }
				// à chaque seconde, un secteur se décroche et tombe
				for (int i = 0; i < 8; i++) { float a = t - (i + 1) - .1f, op = .42f + .2f * b; Matrix4f q = new Matrix4f(m).translate(0, 0, .12f);
					if (a > 0) { if (a > 1.1f) continue; float an = PI / 2 - (i + .5f) * TAU / 8; q.translate(cos(an) * 2.2f * a, sin(an) * 2.2f * a - 9 * a * a, 3 * a).rotateZ((hs(i) - .5f) * 2 * a); op = 1.1f * (1 - a / 1.1f); } else if (i == is) op = 1;
					part(w, M.LUM, q, 2.72f, 4.35f, PI / 2 - (i + 1) * TAU / 8 + .035f, PI / 2 - i * TAU / 8 - .035f, 6, c[0], c[1], c[2], cl(op) * ec); }
			}
			// zéro : il éclate
			if (z > 0 && z < 2.6f) { Matrix4f m = new Matrix4f(); for (float[] d : DEBRIS) { float r = (7 + d[0] * 2) * g, a = d[1] * TAU, s = (.3f + d[2] * .6f) * (1 - S(2, 2.6f, z)); if (s < .02f) continue;
				m.translation(cos(a) * r + (d[3] - .5f) * 16 * z, Math.max(.2f, y + sin(a) * r + d[4] * 12 * z - 12 * z * z), (d[5] - .5f) * 16 * z).rotate((d[6] * 14 - 7) * z, .6f, .64f, .48f).scale(s, s * .5f, .35f); boite(w, M.AIRAIN, m, 1, 1, 1, .35f, .13f, .03f); } }
			w.image(M.HALO_B, 0, y, 0, 60 * e0, 60 * e0, 1, .48f, .31f, e0);
			etincelles(w, fin, t, 0, y, 0, 1, .85f, .6f, 1, .3f, .08f, .09f); etincelles(w, sec, t, 0, y, 0, 1, .8f, .5f, 1, .3f, .1f, .05f);
			// la voix des deux sirènes, en cônes
			for (int i = 0; i < 14; i++) { float a = z - (i >> 1) * .13f, v = (i % 2 == 1 ? 1 : -1) * (1.6f + a * 30); if (a <= 0 || a >= 1) continue; float k = (1 + a * 26) / 2;
				plaque(w, M.ANNEAU_B, new Matrix4f().translate(v, 2.75f + a * 2, 0).rotateY(PI / 2), k, k, 0, 0, 1, 1, 1, .54f, .35f, .8f * (1 - a) * S(3, 9, w.oeil.distance(v, 2.75f, 0))); }
			for (int i = 0; i < FO.length; i++) frappe(e, w, FO[i][1], t - FO[i][0], i * 10);
			// dehors, le sol tremble et la poussière monte
			for (int i = 0; i < NUEE.length; i++) { float[] d = NUEE[i]; float a = t - 5.2f - d[0] * 3.2f, q = i / 40f * TAU + d[1] * .2f, r = R + 2 + d[2] * 5, s = (2 + d[3] * 3) * (1 + a); if (a > 0 && a < 2) w.image(M.FUMEE, sin(q) * r, pied(e, q) + .5f + a * 1.6f, cos(q) * r, s, s, .54f, .35f, .28f, .35f * S(0, .3f, a) * (1 - a / 2)); }
		}
	}

	// ============================================================ LES FOREUSES
	static final class Foreuses implements Scene {
		@Override public float duree() { return 10; }
		@Override public float fige() { return 0; }
		@Override public float suit() { return 0; }
		@Override public float secousse(float t) { return coups(t, new float[] {.1f, .1f, 1.2f}, new float[] {PERCE, .16f, 1.6f}, new float[] {PERCE + 1.1f, .2f, 2.4f}); }

		@Override public void dessiner(Etat e, Toile w) {
			for (int j = 0; j < e.donnees.length; j++) {
				float[] f = lire(e.donnees[j]); f[0] += .5f; f[2] += .5f; boolean g = f[4] > 0;
				if (e.t < f[3] + (g ? 6 : 5)) foreuse(e, w, f, j, g);
			}
		}
		private static void foreuse(Etat e, Toile w, float[] f, int j, boolean g) {
			float t = e.t, a = t - f[3], X = f[0], Y = f[1], Z = f[2], Rf = g ? 2.5f : 1.05f, H = g ? 7.5f : 3.2f, an = (float) Math.atan2(X, Z), sx = sin(an), sz = cos(an), loin = w.oeil.distance(X, Y, Z);
			var terre = j < e.terres.length && e.terres[j] != null ? e.terres[j] : new SceneJugement.Terre(e.bloc, e.herbe); Matrix4f m = new Matrix4f();
			// la terre se soulève en un sillon qui fonce vers le cercle
			for (int k = 0; k < 16; k++) { float q = t - (f[3] - 1.35f * k / 16f), o = cl(q / .12f) * (1 - S(f[3] + 2.5f, f[3] + 4, t)); if (o <= .01f) continue;
				float d = k * .62f * (g ? 1.3f : 1), c = .6f * sin(k * 1.7f + j), x = X + sx * d + sz * c, z = Z + sz * d - sx * c, s = (g ? 1.6f : .85f) * (1 - .02f * k), y = Y + L(-s * .6f, s * .22f + (q < .3f ? .45f * sin(cl(q / .3f) * PI) : 0), o);
				terre(e, w, m.translation(x, y, z).rotateY(k * 2.1f + j).scale(s * 1.2f, s * .7f, s), terre, 0, 0, 0, 0); }
			if (a <= 0) return;
			float d = g ? .75f : .42f, sort = out(a / d), o = back((a - (g ? 1.25f : 1)) / (g ? .7f : .5f)), r = S(g ? 2.95f : 2, g ? 3.7f : 2.6f, a), fin = 1 - S(g ? 4.6f : 3.6f, g ? 6 : 5, a);
			if (a < (g ? 1.25f : 1)) o = 0;
			// le trou, sa lueur, le tertre
			Matrix4f plat = new Matrix4f().translate(X, Y + .06f, Z).rotateX(-PI / 2); plaque(w, M.FUMEE, plat, Rf * 1.9f, Rf * 1.9f, 0, 0, 1, 1, .03f, .015f, .01f, cl(a * 5) * fin);
			plaque(w, M.HALO_B, plat.translate(0, 0, .02f), Rf * (2 + .75f * r), Rf * (2 + .75f * r), 0, 0, 1, 1, 1, .35f, .1f, (.55f + .5f * exp(-a * 3)) * fin);
			for (int k = 0; k < 16; k++) { float q = k / 16f * TAU, h = (.6f + .8f * TERRE[(j * 16 + k) % 256][0]) * (g ? 1.05f : .5f), s = S(0, .18f, a) * fin; if (s > .02f) terre(e, w, m.translation(X + cos(q) * Rf * 1.5f, Y + L(-1.2f, h * .12f, s), Z + sin(q) * Rf * 1.5f).rotate(k * 1.3f, .6f, .64f, .48f).scale(h), terre, .25f * exp(-a * 2), .08f * exp(-a * 2), 0, .4f); }
			// la foreuse : elle visse, se bloque, s'ouvre en quatre pétales, puis replonge
			if (r < 1) {
				float vi = g ? 1.05f : .8f, x = Math.min(a, vi), rot = -(x * 26 - x * x * 26 / (2 * vi)) + (a < vi ? 0 : .05f * sin((a - vi) * 50) * exp(-(a - vi) * 9)) - r * 5, ch = exp(-a * 2.6f);
				Matrix4f b = new Matrix4f().translate(X, Y + L(-H - .6f, -.05f, sort) - 3.4f * r * (g ? 1.3f : .7f) - (g ? H * .5f * r * r : 0), Z).rotateY(rot);
				roue(w, new Matrix4f(b).translate(0, .02f, 0).rotateX(-PI / 2), 22, Rf * 1.32f / 22, Rf * .8f, .4f, 0, .15f + .6f * ch);
				for (int k = 0; k < 4; k++) petale(w, b, k, Rf, H, 1.12f * o + .5f * r, .05f + .75f * ch, .03f + .2f * ch, .02f, loin > 45 ? 18 : g ? 48 : 34, loin > 45 ? 4 : g ? 9 : 6);
				float ou = S(0, .3f, o) * (1 - S(.3f, .9f, r)), l = Rf * (3 + 4 * exp(-a * 4)); w.image(M.HALO_B, X, Y + Rf * 1.1f, Z, l, l, 1, .42f, .16f, .75f * exp(-a * 4) + .5f * ou * (1 - r));
			}
			if (a < .7f) anneau(e, w, X, Z, Y, a * (g ? 22 : 9), .9f * (1 - a / .7f));
			if (g) for (int i = 0; i < 2; i++) { float q = a - 2.35f - i * .12f; if (q > 0 && q < .9f) anneau(e, w, X, Z, Y, q * 23, 1 - q / .9f); }
			// terre, étincelles, vapeur
			Vector3f A = new Vector3f(), B = new Vector3f(); int n = loin > 60 ? 12 : g ? 60 : 30;
			if (a < 3) for (int k = 0; k < n; k++) { float[] h = TERRE[(j * 37 + k) % 256]; float q = a - h[5] * .45f, v = (2 + h[1] * 5) * (g ? 1.45f : 1), vy = (5 + h[2] * 8) * (g ? 1.35f : 1), c = h[0] * TAU, s = (.16f + h[3] * .42f) * (g ? 1.45f : 1) * (1 - S(2.2f, 3, q)); if (q <= 0 || s < .02f) continue;
				float p = Math.min(q, (vy + (float) Math.sqrt(vy * vy + 8)) / 22); terre(e, w, m.translation(X + cos(c) * ((g ? 2 : 1) + v * .8f * p), Y + Math.max(s * .4f, .2f + vy * q - 11 * q * q), Z + sin(c) * ((g ? 2 : 1) + v * .8f * p)).rotate((h[4] * 12 - 6) * p, .6f, .64f, .48f).scale(s), terre, 0, 0, 0, 0); }
			if (a < 2.2f) for (int k = 0; k < (g ? 110 : 40); k++) { float[] h = GERBE[(j * 53 + k) % GERBE.length]; float q = a - h[0] * .8f, vie = .5f + h[1] * .8f; if (q <= 0 || q > vie) continue; float c = h[2] * TAU, v = 3 + h[3] * 6, vy = 5 + h[4] * (g ? 14 : 9), p = 1 - q / vie;
				for (int i = 0; i < 2; i++) { float u = Math.max(0, q - i * .06f); (i == 0 ? A : B).set(X + cos(c) * ((g ? 2.2f : 1) + v * u), Y + Math.max(.05f, .2f + vy * u - 9.5f * u * u), Z + sin(c) * ((g ? 2.2f : 1) + v * u)); }
				w.ruban(B, A, .02f, .07f * (.4f + p), .3f * p, .1f * p, .02f * p, p, .85f * p, .5f * p); }
			for (int k = 0; k < (g ? 40 : 8); k++) { float[] h = TERRE[(j * 11 + k) % 256]; boolean te = k % 2 == 0; float q = a - (te ? h[0] * .4f : (g ? 1.35f + h[0] * 1.6f : 1.15f + h[0] * .3f)), vie = 1 + h[1]; if (q <= 0 || q > vie) continue; float p = q / vie, c = h[2] * TAU, l = (g ? 2.6f : 1) + q * (te ? 1.6f : 2.4f), s = (g ? 2.2f : 1) * (1 + h[3]) * (.8f + p * 2.4f);
				w.image(M.FUMEE, X + cos(c) * l, Y + .4f + (1 + h[4] * 2.4f) * q, Z + sin(c) * l, s, s, te ? .54f : .91f, te ? .42f : .86f, te ? .33f : .8f, .3f * S(0, .15f, p) * (1 - p)); }
		}
		/** Un anneau de choc autour d'une foreuse, à plat à sa hauteur. */
		private static void anneau(Etat e, Toile w, float x, float z, float y, float r, float al) { plaque(w, M.ANNEAU_B, new Matrix4f().translate(x, y + .12f, z).rotateX(-PI / 2), r, r, 0, 0, 1, 1, 1, .54f, .29f, al); }
		/** Les faces d'un pétale, calculées une fois par taille : douze nombres de place, trois de normale, trois de couleur. */
		private static final java.util.Map<Integer, float[]> PETALES = new java.util.HashMap<>();
		private static float[] forme(int k, float Rf, float H, int nu, int nv) {
			return PETALES.computeIfAbsent(k | nu << 2 | nv << 10 | (Rf > 2 ? 1 << 16 : 0), z -> {
				float a0 = k * PI / 2, mi = a0 + PI / 4, cx = cos(mi) * Rf, cz = sin(mi) * Rf; float[] o = new float[nu * nv * 18]; int n = 0;
				Vector3f[] p = {new Vector3f(), new Vector3f(), new Vector3f(), new Vector3f()}; Vector3f u = new Vector3f(), v = new Vector3f(), d = new Vector3f();
				for (int i = 0; i < nu; i++) for (int j = 0; j < nv; j++) {
					float hm = (i + .5f) / nu, am = a0 + (j + .5f) / nv * PI / 2, fm = ((hm * 3.5f - am / PI) % 1 + 1) % 1; boolean fi = fm < .32f;
					for (int c = 0; c < 4; c++) { float h = (i + (c > 1 ? 1 : 0)) / (float) nu, a = a0 + (j + (c == 1 || c == 2 ? 1 : 0)) / (float) nv * PI / 2, q = ((h * 3.5f - a / PI) % 1 + 1) % 1, r = Rf * (float) Math.pow(1 - Math.pow(h * .998, 2.1), .8) * (q < .32f ? 1.09f : .95f) * (h > .9f ? .95f : 1);
						p[c].set(cos(a) * r - cx, h * H, sin(a) * r - cz); o[n++] = p[c].x; o[n++] = p[c].y; o[n++] = p[c].z; }
					p[2].sub(p[0], u); p[1].sub(p[3], v); u.cross(v, d); if (d.lengthSquared() < 1e-10f) d.set(cos(am), 0, sin(am)); d.normalize(); if (d.x * cos(am) + d.z * sin(am) < 0) d.negate();
					o[n++] = d.x; o[n++] = d.y; o[n++] = d.z; float s = (hm > .9f ? .95f : 1) * (.88f + .24f * hs(i * 7.1f + j * 3.3f + k * 11));
					o[n++] = (hm > .92f ? .6f : fi ? .66f : .19f) * s; o[n++] = (hm > .92f ? .58f : fi ? .36f : .175f) * s; o[n++] = (hm > .92f ? .55f : fi ? .12f : .19f) * s;
				}
				return o; });
		}
		/** Un quart du cône fileté, articulé à sa base. */
		private static void petale(Toile w, Matrix4f b, int k, float Rf, float H, float ouv, float er, float eg, float eb, int nu, int nv) {
			float mi = k * PI / 2 + PI / 4; Matrix4f m = new Matrix4f(b).translate(cos(mi) * Rf, .2f, sin(mi) * Rf).rotate(ouv, new Vector3f(sin(mi), 0, -cos(mi)));
			float[] f = forme(k, Rf, H, nu, nv); Vector3f p = new Vector3f(), n = new Vector3f(), v = new Vector3f();
			for (int i = 0; i < f.length; i += 18) {
				m.transformDirection(n.set(f[i + 12], f[i + 13], f[i + 14])); m.transformPosition(p.set(f[i], f[i + 1], f[i + 2])); boolean dedans = w.oeil.sub(p, v).dot(n) < 0; if (dedans) n.negate();      // l'intérieur du cône se voit quand il s'ouvre
				float s = dedans ? .75f : 1, gl = dedans ? .5f : 1, r = Math.min(1, f[i + 15] * s * lumiere(n, 0) + er * gl), g = Math.min(1, f[i + 16] * s * lumiere(n, 1) + eg * gl), bl = Math.min(1, f[i + 17] * s * lumiere(n, 2) + eb * gl);
				for (int c = 0; c < 4; c++) { m.transformPosition(p.set(f[i + c * 3], f[i + c * 3 + 1], f[i + c * 3 + 2])); w.s(M.VOXEL, p.x, p.y, p.z, 0, 0, r, g, bl, 1); }
			}
		}
	}

	// ============================================================ LA VICTOIRE
	static final class Victoire implements Scene {
		private static final float TK = .1f, T1 = .9f, TB = SOUFFLE, TQ = CADRAN, TF = 9.4f, YC = 16.5f;
		private final Eclat[] feu = new Eclat[320];
		Victoire() { for (int i = 0; i < feu.length; i++) { float a = al() * TAU, b = al() * 1.4f, v = 9 + al() * 24; feu[i] = new Eclat(TB, 0, 0, 0, 0, cos(a) * cos(b) * v, sin(b) * v + 2, sin(a) * cos(b) * v, -10, .9f + al() * 1.5f, .1f, .7f); } }
		@Override public float duree() { return 11.6f; }
		@Override public float fige() { return 0; }
		@Override public float suit() { return 0; }
		@Override public float voile(float t) { return .2f * S(0, .5f, t) * (1 - S(TB, TB + .3f, t)) + .2f * S(1.7f, 2.7f, t) * (1 - S(TB - .03f, TB, t)); }
		@Override public float champ(float t) { return -.08f * S(1.9f, TB, t) * (1 - S(TB, TB + .08f, t)) + (t > TB ? .15f * exp(-(t - TB) * 2.6f) : 0); }
		@Override public float secousse(float t) { float s = coups(t, new float[] {TB, .65f, 2.4f}, new float[] {TB + 1.5f, .25f, 4}); for (int i = 0; i < 5; i++) if (t > TQ + .5f + i * .24f) s = Math.max(s, .05f * exp(-(t - TQ - .5f - i * .24f) * 9)); return s; }
		@Override public Ciel ciel(float t) {
			// le rouge de l'orage, puis un soleil neuf, puis le vrai ciel revient
			float B = t - TB, j = S(.7f, 3, B), ec = B > 0 ? exp(-B * 2.4f) : 0, ch = S(T1 + .6f, TB - .2f, t), v = 1 - S(8.2f, 11.4f, t);
			return new Ciel(.96f * v, mel(haut(1), teinte(0x4a78b8), j), mel(bas(1), teinte(0xffc078), j), 0, 0, .55f * (1 - j), new float[] {(.17f + .5f * ec + .12f * ch + .1f * j) * v, (.06f + .38f * ec + .08f * ch + .07f * j) * v, (.05f + .2f * ec + .02f * j) * v});
		}
		private static void noyau(float[] o, int i, float T, float d, Vector3f r) {
			float a = T - TK - d, le = S(0, .7f, a), k = cl((T - T1 - d * 1.2f - .05f) / .95f), e = k * k * (3 - 2 * k), s = hs(i * 3.1f) * TAU, g = s + T * 5.5f, q = (i % 2 == 1 ? 2.1f : 3) * (1 - S(TB - .5f, TB - .05f, T)), arc = sin(e * PI);
			r.set(L(o[0], cos(g) * q, e) + arc * 4 * cos(s), L(o[1] + .4f + 1.5f * le, PH + sin(g * 1.3f + i) * .9f * (1 - S(TB - .5f, TB, T)), e) + arc * (3 + i % 4), L(o[2], sin(g) * q, e) + arc * 4 * sin(s));
		}
		@Override public void dessiner(Etat e, Toile w) {
			float t = e.t, B = t - TB, R = rayon(e), j = S(.7f, 3, B), ec = B > 0 ? exp(-B * 2.4f) : 0, ch = S(T1 + .6f, TB - .2f, t), fin = S(TF, TF + .9f, t), q0 = B < 0 ? S(-.35f, -.05f, B) : 0, casse = R / VO;
			float[] c = mel(new float[] {1, .32f, .21f}, new float[] {1, .75f, .31f}, ch), c2 = mel(new float[] {1, .16f, .08f}, new float[] {1, .6f, .19f}, ch);
			phare(e, w, (B < 0 ? 1 - q0 * .7f : 1 - fin * .6f) * (1 - S(10.4f, 11.5f, t)), e.phare + t * (B < 0 ? 1.1f : .5f), c, c2, .8f * ch * (1 - q0) * (B < 0 ? 1 : 0) + 1.3f * ec + (B > 0 ? .2f * (1 - fin) : 0), 1 - S(0, 1.5f, B) * .75f);
			// l'orage se déchire
			nuages(e, w, t + 20, 1 - S(2, 4.4f, B), B > .9f ? .85f * out((B - .9f) / 3.6f) + .001f : 0, .84f + .4f * ec, .44f + .5f * j + .3f * ec, .44f + .35f * j + .15f * ec);
			// les noyaux filent vers le phare
			Vector3f p = new Vector3f(), q = new Vector3f();
			if (t < TB) for (int i = 0; i < e.donnees.length; i++) { float[] o = lire(e.donnees[i]); float d = i == 0 ? 0 : hs(i * 1.9f) * .35f, f = cl((t - TK - d) / .3f); if (f <= 0) continue;
				noyau(o, i, t, d, p); float s = (i == 0 ? 2.4f : 1.5f) * f * (1 + .15f * sin(t * 17 + i)); float[] k = mel(new float[] {1, .42f, .16f}, new float[] {1, .72f, .29f}, ch); w.image(M.HALO_B, p.x, p.y, p.z, s, s, k[0], k[1], k[2], .95f); w.image(M.HALO_B, p.x, p.y, p.z, .5f * f, .5f * f, 1, .95f, .82f, 1);
				if (t > T1) { final int n = i; final float dd = d; trainee(w, (u, r) -> noyau(o, n, Math.max(TK, t - .34f * (1 - u)), dd, r), 0, 1, 12, .22f, 1, .5f + .25f * ch, .15f + .15f * ch, .9f); } }
			// la tour libère tout : l'onde dorée court jusqu'à la muraille
			if (B > 0) {
				float Ro = B * VO; for (int i = 0; i < 4; i++) if (B < casse + 1.2f) onde(e, w, Math.max(0, Ro - i * 5), .1f, 1, .68f, .235f, (1 - S(casse * .8f, casse + 1.2f, B)) / (1 + i * .6f));
				if (B < 2.2f + casse) tube(w, new Matrix4f().translate(0, -1, 0), Ro, Ro, 14 * (1 - S(.8f, 2.2f + casse, B)), 11, 1, .77f, .35f, .55f * (1 - S(.9f, 1.8f + casse * .5f, B)));
				imageTournee(w, M.RAYONS, 0, PH, 0, 70 * S(0, .3f, B), t * .2f, 1, .86f, .55f, .9f * (1 - S(.5f, 2.6f, B)));
				tube(w, new Matrix4f().translate(0, 5.6f, 0).rotateY(t), 1 + ec * 3, .7f * (1 + ec * 3), 72 * S(0, .35f, B), 3, 1, .85f, .56f, cl(.55f * (1 - S(2, 4.5f, B)) + .4f * ec));
				if (B > 1) tube(w, new Matrix4f().translate(0, 74, 0).rotateX(PI).rotateY(t * .06f), 2.25f, 39, 76, 8, 1, .85f, .63f, .3f * S(1, 2.6f, B) * (1 - S(4.6f, 8, B)));
				float so = S(1, 2.4f, B) * (1 - S(8.2f, 11.2f, t)); w.image(M.HALO_B, 0, 76, 0, 95 * so, 95 * so, 1, .85f, .56f, .85f * so); w.image(M.HALO_B, 0, 76, 0, 46 * so * (1 + .02f * sin(t * 3)), 46 * so, 1, .96f, .85f, so);
			}
			float nap = B > 0 ? .3f * exp(-B * .9f) + .07f * (1 - fin) : .12f * ch; tapis(e, w, M.HALO_B, 0, 0, 20, 0, .05f, 1, .69f, .25f, r -> nap);
			float gl = B < 0 ? ch * (1 - q0 * .93f) : 0, s1 = 5 * gl + 32 * ec + (q0 > 0 ? .7f : 0), s2 = 13 * gl + 60 * ec; w.image(M.HALO_B, 0, PH, 0, s1, s1, 1, .89f, .63f, cl(gl + ec + q0)); w.image(M.HALO_B, 0, PH, 0, s2, s2, 1, .6f, .235f, cl(.6f * gl + .75f * ec));
			// la muraille vole en éclats
			muraille(e, w, mel(ROUGE, OR, .35f * ch), new float[] {1, .69f, .25f}, (i, a, s, o) -> { float b = B - casse - hs(i * 3 + s) * .14f - s * .03f; o[1] = Math.max(0, b); o[0] = b > 0 ? .75f : ordinaire(a, t, s) - .3f * q0; });
			if (B < casse) { rond(e, w, .3f, .3f, 1, .35f, .2f, .9f, -PI, PI); rond(e, w, 5, .1f, 1, .45f, .3f, .5f, -PI, PI); } else rond(e, w, .3f, .22f, 1, .75f, .3f, (.9f * exp(-(B - casse) * .5f) + .35f) * (1 - S(10.3f, 11.4f, t)), -PI, PI);
			etincelles(w, feu, t, 0, PH, 0, 1, .92f, .65f, 1, .5f, .1f, .09f);
			if (B > casse) for (int i = 0; i < GERBE.length; i++) { float[] h = GERBE[i]; float a = B - casse - h[0] * .12f, vie = 1 + h[1] * 1.4f; if (a <= 0 || a > vie) continue; float an = h[2] * TAU, v = 4 + h[3] * 12, y0 = pied(e, an) + h[4] * 13, k = 1 - a / vie;
				for (int n = 0; n < 2; n++) { float u = Math.max(0, a - n * .08f), d = (1 - exp(-.5f * u)) / .5f; (n == 0 ? p : q).set(sin(an) * (R + v * d) + (h[5] - .5f) * 6 * d, Math.max(pied(e, an) + .05f, y0 + (3 + h[6] * 9) * d - 4.5f * u * u), cos(an) * (R + v * d)); } w.ruban(q, p, .04f, .13f * (.4f + k), .3f * k, .18f * k, .04f * k, k, .9f * k, .55f * k); }
			honneurs(e, w, t, fin);
			// poussière d'or
			if (B > 1) for (float[] d : POUSSIERE) { float y = ((d[1] * 16 - t * (.3f + d[2] * .6f)) % 16 + 16) % 16, a = d[0] * TAU + t * .05f, r = 2 + d[3] * 40, k = .8f * S(1, 2, B) * (1 - fin) * (.5f + .5f * sin(t * 4 + d[2] * 9)); p.set(cos(a) * r, y, sin(a) * r); q.set(p.x, y + .1f, p.z); seg(w, p, q, .05f, .05f, 1, .82f, .45f, k, k * .4f); }
		}
		/** Le cadran d'or, ses cinq vagues qui s'allument, puis la pluie de rouages jusqu'aux mains des défenseurs. */
		private static void honneurs(Etat e, Toile w, float t, float fin) {
			if (t < TQ) return;
			float pf = 0, tou = t > TQ + 1.95f ? exp(-(t - TQ - 1.95f) * 2.2f) : 0, gr = grandeur(w); for (int i = 0; i < 5; i++) if (t > TQ + .5f + i * .24f) pf = Math.max(pf, exp(-(t - TQ - .5f - i * .24f) * 6));
			float o = back((t - TQ) / .6f) * (1 - S(TF, TF + .75f, t)) * (1 + .05f * pf + .12f * tou) * gr, y = L(YC * gr + .2f * sin(t), PH, S(TF, TF + .75f, t)); float[] c = mel(new float[] {1, .71f, .28f}, BLANC, .5f * tou);
			if (o > .01f) { Matrix4f m = cadran(w, y, o, c, (t - TQ) * .5f + out((t - TQ) / 1.2f) * 2, 9, 1, false, 1 + .5f * tou, S(1.7f, 1.95f, t - TQ));
				for (int i = 0; i < 5; i++) part(w, M.LUM, new Matrix4f(m).translate(0, 0, .12f), 2.72f, 4.35f, PI / 2 - (i + 1) * TAU / 5 + .035f, PI / 2 - i * TAU / 5 - .035f, 9, 1, .78f, .38f, .1f + .75f * S(0, .12f, t - TQ - .5f - i * .24f)); }
			float d0 = L(.4f, 1, out((t - TQ) / .7f)) * 13, so = .7f * S(TQ, TQ + .6f, t) * (1 - fin); tapis(e, w, M.CADRAN5, 0, 0, d0, t * .12f, .09f, 1, .6f, .18f, r -> so);
			Vector3f A = new Vector3f(), P = new Vector3f(), Q = new Vector3f(); Matrix4f m = new Matrix4f(); int nm = e.joueurs.length;
			for (int i = 0; i < PLUIE.length; i++) {
				float[] d = PLUIE[i]; boolean main = nm > 0 && i % 5 < 2; float l = main ? 1.3f : 1.1f + d[4] * .5f, a = t - TQ - 1.95f - (main ? 0 : d[0] * 1.1f), k = a / l; if (a <= 0 || a > l + (main ? 0 : 1.2f)) continue;
				float an = d[1] * TAU, r = (1 + d[2] * 6) * gr; A.set(w.droite).mul(cos(an) * r).add(w.haut.x * sin(an) * r, w.haut.y * sin(an) * r + YC * gr, w.haut.z * sin(an) * r); Vector3f but = main ? e.joueurs[i % nm] : null; float dx = (d[5] - .5f) * 26, dz = (d[6] - .5f) * 26;
				Courbe f = (x, g) -> { if (but != null) { float z = x * x * (3 - 2 * x); g.set(L(A.x, but.x, z), L(A.y, but.y + 1.1f, x * x) + 2 * sin(x * PI), L(A.z, but.z, z)); } else g.set(A.x + dx * x, Math.max(.12f, A.y + 4 * x - (A.y + 3.9f) * x * x), A.z + dz * x); };
				float x = Math.min(1, k), s = (.35f + d[3] * .35f) * (k > 1 ? 1 - S(.4f, 1.2f, a - l) : main ? 1 - .5f * S(.8f, 1, k) : 1); f.en(x, P); if (s < .02f) continue;
				m.translation(P); if (x < 1) m.rotate((6 + d[4] * 8) * a, .6f, .64f, .48f); else m.rotateX(PI / 2); m.scale(s).translate(0, 0, -.06f);
				roue(w, m, 8, .055f, .16f, .12f, 0, .45f);
				if (x < 1) trainee(w, f, Math.max(0, x - .16f), x, 7, .12f, 1, .75f, .3f, main ? .9f : .5f); }
		}
	}
}
