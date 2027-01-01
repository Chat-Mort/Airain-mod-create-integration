package fr.chatmort.airain.effets.scene;

import static fr.chatmort.airain.effets.scene.Cite.V;
import static fr.chatmort.airain.effets.scene.Cite.teinte;
import static fr.chatmort.airain.effets.scene.Pinceau.*;
import static fr.chatmort.airain.effets.scene.SceneChoeur.CH;
import static fr.chatmort.airain.effets.scene.SceneChoeur.mel;
import static fr.chatmort.airain.effets.scene.SceneGardien.*;
import static fr.chatmort.airain.effets.scene.SceneJugement.*;
import static fr.chatmort.airain.effets.scene.SceneTrone.ex;
import static fr.chatmort.airain.effets.scene.SceneTrone.gerbe;
import static fr.chatmort.airain.effets.scene.SceneTrone.halo;
import static fr.chatmort.airain.effets.scene.SceneTrone.joindre;
import static fr.chatmort.airain.effets.scene.SceneTrone.pres;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import org.joml.Matrix4f;
import org.joml.Vector3f;

import fr.chatmort.airain.effets.scene.SceneJugement.Etat;
import fr.chatmort.airain.effets.scene.Toile.M;

/**
 * 2.0 : le relais apaisé, d'après l'aperçu validé par Liam le 1er janvier 2027. Huit fragments se plantent autour du relais brisé, la tempête de
 * l'Écho prisonnier se montre, Ada l'accorde note après note sur une harpe-lune, et il en naît une baleine. Jouée dans le vrai décor.
 * Celui qui frappe le diapason est à l'origine et regarde vers +z ; le relais est en (0, 0, e.force).
 */
public final class SceneRelais implements Scene {
	public static final float D = 17.4f, TN0 = .85f, TV = 1.95f, TP = 2.85f, TH = 4.7f, TA = 9.65f, TG = 10.25f, TW = 10.55f, TE = 15.25f;
	/** L'instant de chacune des huit notes. */
	public static float note(int i) { return 6 + i * .42f; }

	@Override public float duree() { return D; }
	@Override public float fige() { return 0; }
	@Override public float suit() { return 0; }
	@Override public float voile(float t) { return .42f * S(.3f, 2.5f, t) * (1 - .55f * S(TA, TW, t)) * (1 - S(15, D, t)); }
	@Override public float secousse(float t) {
		float s = coups(t, new float[] {TN0, .08f, 7}, new float[] {TP, .14f, 5}, new float[] {TA, .4f, 3.5f}, new float[] {TW, .22f, 4}, new float[] {TE, .14f, 4}); for (int i = 0; i < 8; i++) s = Math.max(s, .05f * ex(t, note(i), 7)); return s + .1f * S(3, 4.6f, t) * (1 - S(6, 8.9f, t));
	}
	private static float juste(int i, float t) { return S(note(i) - .02f, note(i) + .3f, t); }
	private static float calme(float t) { float s = 0; for (int i = 0; i < 8; i++) s += juste(i, t); return s / 8; }
	private static float pouls(float t) { float s = 0; for (int i = 0; i < 8; i++) s = Math.max(s, ex(t, note(i), 3)); return s; }
	private static final float[] NOIR = {0, 0, 0}, CALME = teinte(0xa8c4ff), MAL = teinte(0xd08be8);
	/** La tempête puis les notes éclairent vraiment les blocs autour. */
	@Override public Ciel ciel(float t) {
		float cal = calme(t), tem = S(2.7f, 4.6f, t), fin = 1 - S(15.4f, D, t), k = .65f * fin * (.08f * S(.1f, 1, t) + .16f * cal + .35f * ex(t, TA, 2.2f) + .25f * S(TW, TW + 1, t)) + .13f * fin * (.3f * tem * (1 - cal) + .5f * pouls(t) + 1.2f * ex(t, TA, 2.2f) + ex(t, TW, 2) + .5f * ex(t, TN0, 4)); float[] c = mel(MAL, CALME, t < 2 ? 1 : Math.max(cal, 1 - S(2, 3, t)));
		return new Ciel(0, NOIR, NOIR, 0, 0, 0, new float[] {c[0] * k, c[1] * k, c[2] * k});
	}

	// ------------------------------------------------------------ la route de la baleine : au-dessus du relais, puis de ta tête, puis vers le large
	private static final float[][] ROUTE = {{0, 16, 14}, {6.5f, 18, 20}, {4, 21, 32}, {-9, 22.5f, 32}, {-17, 21, 22}, {-15, 16.5f, 9}, {-7, 10.5f, 1.5f}, {1, 7.6f, -.6f}, {10, 8.5f, 1}, {20, 12, 8}, {27, 17, 20}, {22, 24, 34}, {8, 31, 40}, {-10, 29, 40}, {-25, 18, 38}, {-36, 3, 33}, {-42, -22, 29}};
	private static final int NR = 480; private static final float[][] PTS = new float[NR + 1][]; private static final float LG;
	static {
		// courbe de Catmull-Rom centripète, puis des points à pas régulier
		int n = ROUTE.length, m = 40; List<float[]> l = new ArrayList<>();
		for (int i = 0; i < n - 1; i++) { float[] b = ROUTE[i], c = ROUTE[i + 1], a = i > 0 ? ROUTE[i - 1] : loin(b, c), d = i < n - 2 ? ROUTE[i + 2] : loin(c, b); float d0 = pas(a, b), d1 = pas(b, c), d2 = pas(c, d);
			for (int k = 0; k < m || i == n - 2 && k == m; k++) { float u = k / (float) m; float[] p = new float[3]; for (int q = 0; q < 3; q++) { float t1 = ((b[q] - a[q]) / d0 - (c[q] - a[q]) / (d0 + d1) + (c[q] - b[q]) / d1) * d1, t2 = ((c[q] - b[q]) / d1 - (d[q] - b[q]) / (d1 + d2) + (d[q] - c[q]) / d2) * d1; p[q] = b[q] + t1 * u + (-3 * b[q] + 3 * c[q] - 2 * t1 - t2) * u * u + (2 * b[q] - 2 * c[q] + t1 + t2) * u * u * u; } l.add(p); } }
		float[] s = new float[l.size()]; for (int i = 1; i < s.length; i++) s[i] = s[i - 1] + ecart(l.get(i - 1), l.get(i)); LG = s[s.length - 1]; int j = 1;
		for (int i = 0; i <= NR; i++) { float x = LG * i / NR; while (j < s.length - 1 && s[j] < x) j++; float u = cl((x - s[j - 1]) / (s[j] - s[j - 1])); float[] a = l.get(j - 1), b = l.get(j); PTS[i] = new float[] {L(a[0], b[0], u), L(a[1], b[1], u), L(a[2], b[2], u)}; }
	}
	private static float[] loin(float[] a, float[] b) { return new float[] {2 * a[0] - b[0], 2 * a[1] - b[1], 2 * a[2] - b[2]}; }
	private static float ecart(float[] a, float[] b) { return (float) Math.sqrt((a[0] - b[0]) * (a[0] - b[0]) + (a[1] - b[1]) * (a[1] - b[1]) + (a[2] - b[2]) * (a[2] - b[2])); }
	private static float pas(float[] a, float[] b) { return (float) Math.sqrt(ecart(a, b)); }
	/** La baleine à x blocs du départ ; la route s'étire avec la distance d du relais. */
	private static Vector3f route(float x, float d) {
		if (x < 0) return V(x * .01f, 16 + x * .08f, d * .7f); float f = cl(x / LG) * NR; int i = Math.min(NR - 1, (int) f); float[] a = PTS[i], b = PTS[i + 1]; float u = f - i, z = L(a[2], b[2], u); return V(L(a[0], b[0], u), L(a[1], b[1], u), z > 0 ? z * d / 20 : z);
	}
	private static float nez(float t) { float k = cl((t - TW) / (TE + .9f - TW)); return LG * (k * .82f + .18f * k * k); }

	private static final float[][] VUE = {{0, -.1f, 0}, {TN0, -.12f, 0}, {1.8f, .05f, 0}, {2.8f, .2f, 0}, {4.5f, .5f, 0}, {5.6f, .62f, 0}, {9.6f, .6f, 0}, {10.5f, .62f, 0}};
	/** Où la scène mène les yeux : {vers le relais (0 à 1), degrés vers le haut, degrés vers la gauche}. */
	public static float[] vue(float t, float d) {
		float[] a = VUE[0]; float u = Math.min(t, 10.5f), rx = .62f; for (int i = 0; i < VUE.length - 1; i++) if (u >= VUE[i][0] && u < VUE[i + 1][0]) rx = L(VUE[i][1], VUE[i + 1][1], S(VUE[i][0], VUE[i + 1][0], u)); if (t > 14.5f) rx = .3f;
		float k = S(10.5f, 11.3f, t) * (1 - S(14.7f, 15.6f, t)), f = 1 - S(D - .9f, D, t); Vector3f p = route(Math.max(0, nez(t) - 5), d); float bx = cl((float) Math.atan2(p.y - 1.62f, Math.hypot(p.x, p.z)), -.3f, 1.25f), by = cl((float) Math.atan2(p.x, Math.max(.6f, p.z + 1.5f)), -1.15f, 1.15f);
		return new float[] {S(0, .7f, t) * f, (float) Math.toDegrees(L(rx, bx, k)) * S(0, .5f, t) * f, (float) Math.toDegrees(by * k)};
	}

	// ------------------------------------------------------------ places
	private static final float[] FAUX = {1, .22f, .62f};
	private static float fa(int i) { return (i + .5f) / 8 * TAU; }
	private static float fx(int i) { return sin(fa(i)) * 14.5f; }
	private static float fz(int i) { return cos(fa(i)) * 14.5f; }
	private static float ay(int i) { return 3.5f + i * 3.5f; }
	private static float ar(int i) { return 5.5f + i * 1.35f; }
	private static final int[] DESSIN = {0, 3, 1, 4, 2, 5, 0, 6};
	private static final float HY = 10.2f; private static final int NC = 16;
	private static float cx(int i) { return -4.1f + i * .72f; }
	private static float cd(int i) { float x = cx(i) - 2.6f; return (float) Math.sqrt(Math.max(.01f, 7.4f * 7.4f - x * x)); }
	private static final Eclat[] ETI, LOIN; private static final float[][] NEIGE = new float[520][], POINTS = new float[20 * 14][];
	static {
		List<Eclat[]> l = new ArrayList<>(); l.add(gerbe(40, TN0, 0, 1.2f, .7f, 2, 3, .03f, .6f)); ETI = joindre(l); l.clear();
		for (int i = 0; i < 8; i++) { l.add(gerbe(22, TP, fx(i), .2f, fz(i), 4, 5, .05f, .7f)); l.add(gerbe(22, note(i), fx(i), 3, fz(i), 3.5f, 5, .05f, .9f)); } l.add(gerbe(220, TW, 0, 16, -6, 16, 9, .09f, 1.4f)); l.add(gerbe(150, TE, -38, .5f, 14, 9, 16, .12f, 1.4f)); LOIN = joindre(l);
		Random R = new Random(41); for (int i = 0; i < NEIGE.length; i++) NEIGE[i] = new float[] {(R.nextFloat() - .5f) * 52, R.nextFloat() * 46 - 9, R.nextFloat(), .35f + R.nextFloat() * .5f, R.nextFloat() * 6, R.nextFloat()};
		for (int i = 0; i < POINTS.length; i++) POINTS[i] = new float[] {R.nextInt(3), R.nextFloat() - .5f, R.nextFloat() - .5f, .07f + .1f * R.nextFloat(), R.nextInt(3)};
	}

	@Override public void dessiner(Etat e, Toile w) {
		float t = e.t, cz = e.force, cal = calme(t), tem = S(2.7f, 4.6f, t), f = ex(t, TA, 2.2f), nu = pouls(t), im = S(TA + .05f, TG, t), im3 = im * im, fn = ex(t, TN0, 4), fin = 1 - S(16.3f, D, t);
		if (fn > .02f) { Vector3f p = V(-.35f, 1.35f, .65f).add(e.lanceur); halo(w, p.x, p.y, p.z, 2.2f * fn, .7f, .75f, 1, fn * pres(e, w, p)); }
		cristaux(e, w, t, cal, tem, f, fin); fragments(e, w, t, tem); tempete(e, w, t, cal, tem, im, im3); harpe(e, w, t, tem, nu, f); ada(e, w, t, cz - 9.5f);
		// la goutte
		float fw = ex(t, TW, 2), gk = S(TA + .3f, TG, t) * (1 - S(TW, TW + .5f, t)); if (gk > .01f || fw > .02f) { halo(w, 0, 15.5f, cz * .7f, 11 * gk + 55 * fw, .42f, .55f, 1, .7f * Math.min(1, gk + fw)); halo(w, 0, 15.5f, cz * .7f, 3.5f * gk * (1 + .12f * sin(t * 40)) + 26 * fw, .81f, .9f, 1, Math.min(1, gk + fw)); }
		if (t > TW && t < TE + 1.6f) baleine(e, w, t);
		// le silence : la limite de la zone apaisée, puis la neige de lumière
		float q = (t - TE - .1f) / 1.3f; if (q > 0 && q < 1) { float r = L(6, e.limite, out(q)); tube(w, new Matrix4f().translate(0, 0, cz), r, r, 4 + 3 * (1 - q), 70, .5f, .61f, 1, .8f * (1 - q * q)); }
		float ne = S(TW + .3f, 13, t) * fin; if (ne > .01f) for (float[] n : NEIGE) { float y = ((n[2] * 18 - t * n[3]) % 18 + 18) % 18, a = ne * (.75f + .5f * sin(t * 1.5f + n[4])) * S(0, 1.5f, y), x = n[0] + .5f * sin(t * .7f + n[4]); if (a < .02f || e.moi && Math.hypot(x, n[1]) < 1.5) continue; boolean b = n[5] > .5f; w.image(M.HALO_B, x, y, n[1], .3f, .3f, b ? .6f : .75f, b ? .9f : .65f, 1, a * .6f); seg(w, V(x - .05f, y, n[1]), V(x + .05f, y, n[1]), .05f, .05f, b ? .8f : .9f, .9f, 1, a, a); }
		float[][] on = new float[22][]; on[0] = new float[] {TN0, 0, .6f, 16}; on[1] = new float[] {TP, 0, cz, 40}; on[2] = new float[] {TA, 0, cz, 60}; on[3] = new float[] {TW, 0, cz, 44}; on[4] = new float[] {TE, -38, 34 * cz / 20, 60}; for (int i = 0; i < 8; i++) { on[5 + i] = new float[] {note(i), fx(i), cz + fz(i), 12}; on[13 + i] = new float[] {note(i) + .05f, 0, cz - 9.5f, 30}; }
		for (float[] o : on) if (o != null) { float u = t - o[0]; if (u > 0 && u < 1.1f) choc(e, w, o[1], o[2], u * o[3], .56f, .7f, 1, 1 - u / 1.1f); }
		etincelles(w, ETI, t, 0, 0, 0, .85f, .95f, 1, .45f, .5f, 1, .05f); etincelles(w, LOIN, t, 0, 0, cz, .85f, .95f, 1, .45f, .5f, 1, .05f);
	}

	/** Les vrais cristaux du relais : violets et nerveux, puis bleus et calmes. */
	private static void cristaux(Etat e, Toile w, float t, float cal, float tem, float f, float fin) {
		Matrix4f m = new Matrix4f(); float k = S(0, .6f, t) * fin; if (k < .01f) return; float r = L(.62f, .31f, cal), g = L(.28f, .59f, cal), b = L(.56f, .65f, cal), pas = (float) Math.floor(t * 12);
		for (float[] q : e.lampes) { if (q[3] < 1.5f) continue; float v = k * (.25f + .75f * tem * (1 - cal) * hs(pas + q[0] * 3.1f + q[2]) + .45f * cal * (.7f + .3f * sin(t * 1.6f + q[0] * .5f)) + .8f * f) * .8f; lueur(w, M.LUM, m.translation(q[0], q[1], q[2]).rotateY(-e.tour).scale(q[3] > 2.5f ? .55f : 1.02f), false, Math.min(1, r * v), Math.min(1, g * v), Math.min(1, b * v), 1); }
	}

	private static final float[][] CRI = {{4.4f, 1.1f, 0, 0, .05f}, {2.6f, .7f, .6f, .2f, -.35f}, {2, .6f, -.5f, -.3f, .4f}}; private static final float[] AME = teinte(0x8d6be0);
	/** Les huit fragments tremblent autour du joueur, filent se planter autour du relais, et deviennent des cristaux. */
	private static void fragments(Etat e, Toile w, float t, float tem) {
		for (int i = 0; i < 8; i++) { float px = fx(i), pz = e.force + fz(i), y = haut(e, px, pz), s = S(TN0 + i * .03f, TN0 + .35f + i * .03f, t), k = S(0, 1, (t - TV - i * .05f) / (TP - TV - .05f)), n = juste(i, t), no = ex(t, note(i), 2.6f); float[] c = CH[i % 5];
			if (t > TN0 && k < 1) { float a = i / 8f * TAU + t * (2 + 1.5f * s); Vector3f o = V(sin(a) * 1.35f * s + .07f * sin(t * 71 + i * 9), 1.25f + .25f * sin(t * 5 + i) + .5f * s + .07f * sin(t * 63 + i * 5), cos(a) * 1.35f * s), p = o.lerp(V(px, y + .6f, pz), k, new Vector3f()); p.y += 7 * sin(k * PI); float pr = e.moi ? S(.5f, 1.4f, w.oeil.distance(p)) : 1, g = .6f + 1.2f * k;
				if (e.objet != null) objet(w, e.objet.apply("kubejs:fragment_resonance"), new Matrix4f().translate(p).rotateX(t * 3 + i).rotateY(t * 4).scale(g), .03f, 1.4f, .2f, .12f, .35f); halo(w, p.x, p.y, p.z, 1.3f * g, .71f, .55f, 1, .6f * pr);
				if (k > 0) seg(w, V(p.x, p.y - .9f * cos(k * PI), p.z).lerp(o, .12f), p, .01f, .14f, .75f, .6f, 1, 0, .9f); }
			float u = t > TP ? back((t - TP) / .35f) * (1 - S(15.2f, 16.2f, t)) : 0; if (u < .01f) continue; float[] em = {L(.34f, c[0] * .45f, n) + no * .8f, L(.06f, c[1] * .45f, n) + no * .8f, L(.4f, c[2] * .55f, n) + no * .8f};
			Matrix4f m = new Matrix4f().translate(px + .06f * sin(t * 67 + i * 3) * (1 - n) * tem, y, pz).rotateY(i).scale(u); for (float[] q : CRI) SceneSceptreEcho.octaedre(w, new Matrix4f(m).translate(q[2], q[0] * .34f, q[3]).rotateZ(q[4]).scale(q[1] / 2, q[0] / 2, q[1] / 2), AME, em);
			if (n > .01f) cercleAuSol(e, w, 3 + i % 4, px, pz, 3.5f * back(n) * u, t * (i % 2 == 1 ? .4f : -.4f), .1f, .75f * n * u + .6f * no); halo(w, px, y + 2, pz, 3 + 4 * no, .62f, .78f, 1, (.18f + .25f * n + .6f * no) * u);
		}
	}

	private static Vector3f tordu(int i, float a, float t, float d, float r, float y, float cz, float gr, int j) {
		float v = (i % 2 == 1 ? -1 : 1) * (2.6f + .3f * i), s = d * (.9f * sin(a * 5 + t * v * 2 + i * 13.7f) + .7f * sin(a * 9 - t * 7 + i) + 1.5f * (hs(j % 56 * 3.1f + gr * 7.7f + i) - .5f)), b = a + t * v * .4f * d, q = r * (1 + .09f * s); return V(sin(b) * q, y + .75f * s, cz + cos(b) * q);
	}
	/** La tempête : huit anneaux déchirés et huit voix perdues ; chaque note en fait un cercle de magie, puis tout tombe dans une goutte. */
	private static void tempete(Etat e, Toile w, float t, float cal, float tem, float im, float im3) {
		if (t < 2.7f || t > TG + .1f) return; float cz = L(e.force, e.force * .7f, im3), gr = (float) Math.floor(t * 18);
		for (int i = 0; i < 8; i++) { float n = juste(i, t), d = 1 - n, ap = S(2.9f + i * .17f, 3.6f + i * .17f, t) * (1 - S(TG - .1f, TG + .05f, t)), no = ex(t, note(i), 3.2f), y = L(ay(i), 15, im3), r = Math.max(.05f, L(ar(i) * (1 + .25f * no), .3f, im3)) * (.3f + .7f * ap), al = ap * (.75f + .5f * no); if (ap < .01f) continue; float[] c = mel(FAUX, CH[i % 5], n);
			Vector3f p = tordu(i, 0, t, d, r, y, cz, gr, 0); for (int j = 1; j <= 56; j++) { Vector3f s = tordu(i, j / 56f * TAU, t, d, r, y, cz, gr, j); if (!(d > .25f && hs(j * 5.3f + gr + i * 17) > .86f)) { seg(w, p, s, .42f, .42f, c[0], c[1], c[2], al * .14f, al * .14f); seg(w, p, s, .12f, .12f, c[0], c[1], c[2], al * .7f, al * .7f); seg(w, p, s, .04f, .04f, 1, 1, 1, al * .7f, al * .7f); } p = s; }
			if (n > .01f) cercle(w, DESSIN[i], aPlat(0, y, cz, t * (i % 2 == 1 ? -.35f : .35f) * (1 + 6 * im)), r * 1.01f * back(n), 1, .62f * n * ap + .7f * no * n); }
		for (int i = 0; i < 90; i++) { float o = tem * (1 - cal) * (.25f + .3f * hs(i * 3.3f)); if (o < .02f) break; float y = (hs(i * 1.7f) * 30 + t * (3 + 4 * hs(i * 2.1f))) % 30, r = 4.5f + y * .4f + hs(i * 5.1f) * 1.6f, a = hs(i * 7.7f) * TAU + t * (4.2f - y * .05f), l = .35f + .5f * hs(i * 9.1f); for (int j = 0; j < 4; j++) { float a0 = a + l * j / 4, a1 = a + l * (j + 1) / 4; seg(w, V(sin(a0) * r, 1 + y, cz + cos(a0) * r), V(sin(a1) * r, 1 + y, cz + cos(a1) * r), .3f, .3f, .42f, .1f, .6f, o * j / 4, o * (j + 1) / 4); } }
		if (tem > .05f && cal < .95f) for (int i = 0; i < 5; i++) { float g = (float) Math.floor(t * 13) + i * 31; if (hs(g * 1.7f) > .62f * (1 - cal) * tem + .05f) continue; int k = (int) g % 8, h = (int) (g * 3) % 8; float a = hs(g) * TAU, b = hs(g + .5f) * TAU; foudre(w, V(sin(a) * ar(k), ay(k), cz + cos(a) * ar(k)), i % 2 == 1 ? V(fx(h), 3, cz + fz(h)) : V(sin(b) * ar(k) * .9f, Math.max(1, ay(k) - 6), cz + cos(b) * ar(k) * .9f), g, .9f * tem * (1 - cal), 1, .35f, .8f, 3, 1.1f, 12); }
		for (int i = 0; i < 8; i++) { float n = juste(i, t), ap = S(3.2f + i * .1f, 3.9f + i * .1f, t) * (1 - S(TG - .35f, TG, t)), t1 = Math.min(t, note(i)), aa = i / 8f * TAU + (t1 - 3) * 1.4f + .25f * Math.max(0, t - note(i)), r = L(L(12.5f + 1.5f * sin(t * 2 + i), 10.5f, n), .2f, im3), y = L(L(4 + i * 1.5f + 2 * sin(t * 2.3f + i * 2), 3.6f + .3f * sin(t * 1.5f + i), n), 15, im3);
			SceneChoeur.ame(e, w, sin(aa) * r, y, cz + cos(aa) * r, L(aa + PI / 2 + .5f * sin(t * 9 + i), aa + PI, n), L(.5f * sin(t * 6 + i), .18f * S(note(i) + .3f, note(i) + 1, t), n), 1.7f * (1 - .7f * im3), mel(PERDUE, TROUVEE, n), ap * .85f, L(2.5f + .5f * sin(t * 13 + i), .5f, n), L(2.6f, .6f, n)); }
	}
	private static final float[] PERDUE = {1, .3f, .7f}, TROUVEE = {.5f, .85f, 1};
	private static final float[][] LUNE = {teinte(0xb3b4cc), teinte(0xa2a4c2), teinte(0xc2c2d6), teinte(0x9294b6), teinte(0xcfcfe0)};

	/** La lune-harpe : un croissant de pierre de dix-huit blocs, seize cordes. */
	private static void harpe(Etat e, Toile w, float t, float tem, float nu, float fa) {
		float h = S(TH, TH + .75f, t), hf = 1 - S(11.2f, 12.2f, t), he = h * hf, hz = e.force - 9.5f, y = HY + (h < 1 ? 16 * (1 - back(h) * .999f) : 0) + .15f * sin(t * 1.3f) + 10 * S(11.2f, 12.2f, t), rz = .9f * (1 - h); if (he < .01f) return;
		halo(w, -3, y, hz + 1.5f, 30 + 8 * nu, .66f, .71f, 1, .3f * he + .15f * nu);
		float[] em = {.14f + .14f * nu + .25f * fa, .13f + .16f * nu + .25f * fa, .3f + .2f * nu + .25f * fa}; lune(w, new Matrix4f().translate(0, y, hz).rotateZ(rz), em, Math.min(1, he * 1.1f));
		for (int i = 0; i < 18; i++) { float a = .95f + i / 17f * (TAU - 1.9f) + rz; rune(w, i * 5, cos(a) * 9.9f, y + sin(a) * 9.9f, hz, .95f + .3f * nu, .75f, .85f, 1, he * (.45f + .35f * sin(t * 3 + i))); }
		float tl = S(TH + .6f, TH + 1.2f, t) * hf; if (tl > .01f && h > .98f) for (int i = 0; i < NC; i++) { float p = t - note(i >> 1), v = p > 0 ? .42f * exp(-p * 1.7f) : 0, va = ex(t, TA, 1.3f) * .5f, d = .2f * (1 - juste(i >> 1, t)) * tem, x = cx(i), l = cd(i), gr = (float) Math.floor(t * 24), al = Math.min(1, tl * (.45f + 1.1f * ex(t, note(i >> 1), 2) + .9f * fa)); float[] c = mel(CH[i % 5], BLANC, .25f), b; if (p <= 0) c = mel(c, FAUX, .5f); b = mel(c, BLANC, .5f); Vector3f o = null;
			for (int j = 0; j < 13; j++) { float u = j / 12f, s = sin(u * PI); Vector3f q = V(x + s * ((v + va) * sin(t * (58 + i * 3)) + d * (hs(j * 3.3f + gr + i * 7) - .5f) * 2), y - l + 2 * l * u * tl, hz + .45f); if (o != null) { seg(w, o, q, .13f, .13f, c[0], c[1], c[2], al * .3f, al * .3f); seg(w, o, q, .04f, .04f, b[0], b[1], b[2], al, al); } o = q; } }
		// chaque note file vers son anneau et vers son cristal
		for (int i = 0; i < 8; i++) { float p = (t - note(i) + .02f) / .3f; if (p <= 0 || p > 1.25f) continue; Vector3f a = V((cx(i * 2) + cx(i * 2 + 1)) / 2, HY, hz); float[] c = CH[i % 5]; for (Vector3f b : new Vector3f[] {V(ar(i) * .3f, ay(i), e.force - ar(i) * .95f), V(fx(i), 3, e.force + fz(i))}) trainee(w, (k, o) -> { a.lerp(b, k, o); o.y += 3 * sin(k * PI); }, Math.max(0, p - .45f), Math.min(1, p), 10, .3f, c[0], c[1], c[2], 1.1f * (1 - S(1, 1.25f, p))); }
	}
	private static final float[] BLANC = {1, 1, 1};
	private static void lune(Toile w, Matrix4f m, float[] em, float al) {
		int n = 44, nr = 5; float a0 = .788f, b0 = 1.04f; Vector3f[] p = {new Vector3f(), new Vector3f(), new Vector3f(), new Vector3f()};
		for (int i = 0; i < n; i++) { float[] k = {i / (float) n, (i + 1) / (float) n}, X = new float[4], Y = new float[4];
			for (int j = 0; j < 2; j++) { float a = L(a0, TAU - a0, k[j]), b = L(b0, TAU - b0, k[j]); X[j] = cos(a) * 9; Y[j] = sin(a) * 9; X[2 + j] = 2.6f + cos(b) * 7.4f; Y[2 + j] = sin(b) * 7.4f; }
			for (int j = 0; j < nr; j++) { float u = j / (float) nr, v = (j + 1f) / nr; float[] c = LUNE[(int) (hs(i * 7.3f + j * 3.1f) * 4.99f)]; for (int f = 0; f < 2; f++) { float z = f == 0 ? .9f : 0; m.transformPosition(L(X[0], X[2], u), L(Y[0], Y[2], u), z, p[0]); m.transformPosition(L(X[1], X[3], u), L(Y[1], Y[3], u), z, p[1]); m.transformPosition(L(X[1], X[3], v), L(Y[1], Y[3], v), z, p[2]); m.transformPosition(L(X[0], X[2], v), L(Y[0], Y[2], v), z, p[3]); pan(w, m, p, V(0, 0, f == 0 ? 1 : -1), c, em, al); } }
			for (int f = 0; f < 2; f++) { int q = f * 2; m.transformPosition(X[q], Y[q], 0, p[0]); m.transformPosition(X[q + 1], Y[q + 1], 0, p[1]); m.transformPosition(X[q + 1], Y[q + 1], .9f, p[2]); m.transformPosition(X[q], Y[q], .9f, p[3]); float s = f == 0 ? 1 : -1, x = (X[q] + X[q + 1]) / 2 - (f == 0 ? 0 : 2.6f), y = (Y[q] + Y[q + 1]) / 2; pan(w, m, p, V(x * s, y * s, 0).normalize(), LUNE[(int) (hs(i * 3.7f + f) * 4.99f)], em, al); } }
	}
	private static void pan(Toile w, Matrix4f m, Vector3f[] p, Vector3f d, float[] c, float[] em, float al) {
		m.transformDirection(d).normalize(); if (w.oeil.sub(p[0], new Vector3f()).dot(d) <= 0) return; float r = Math.min(1, c[0] * lumiere(d, 0) + em[0]), g = Math.min(1, c[1] * lumiere(d, 1) + em[1]), b = Math.min(1, c[2] * lumiere(d, 2) + em[2]); for (Vector3f q : p) w.s(al > .99f ? M.VOXEL : M.VOXEL_T, q.x, q.y, q.z, 0, 0, r, g, b, al);
	}

	private static final float[] CORPS = teinte(0x8fc4ff), CLAIR = teinte(0xe8f6ff);
	private static void piece(Toile w, Matrix4f m, float l, float h, float p, float x, float y, float z, float[] c, float a) { lueur(w, M.LUM, en(m, x, y, z, l, h, p), false, c[0] * a, c[1] * a, c[2] * a, 1); }
	private static float bat(float t, int i) { return sin(cl((t - note(0) + .12f) / .42f, 0, 8) * PI + i * PI / 2); }
	/** Ada, en lumière, joue de la lune à deux mains, puis regarde la baleine et dit au revoir. */
	private static void ada(Etat e, Toile w, float t, float hz) {
		float ad = S(TH + .5f, TH + 1.25f, t) * (1 - S(15.3f, 16.3f, t)), re = S(TA + .6f, TA + 1.6f, t); if (ad < .01f) return; float jo = S(TH + 1, note(0) - .1f, t) * (1 - S(TA + .5f, TA + 1, t)), ac = S(TA - .3f, TA - .1f, t) * (1 - S(TA, TA + .35f, t)), sa = S(14.3f, 14.8f, t), ap = ex(t, TA, 1.6f), a = .34f * ad, b = .55f * ad;
		Matrix4f g = new Matrix4f().translate(L(11.2f, 7.2f, re), 1.2f + .25f * sin(t * 1.2f) + 1.8f * S(15.2f, 16.3f, t), L(hz + .4f, 6.5f, re)).rotateY(L(-PI / 2, PI + .75f, re)).scale(2.7f * L(1, .8f, re)), co = new Matrix4f(g).translate(0, 1.35f, 0).rotateX(.1f * jo + .08f * bat(t, 0) * jo), te = new Matrix4f(co).translate(0, .78f, 0).rotateX(.2f * jo - .35f * re * (1 - sa)).rotateY(.3f * sin(t * .9f) * re * .5f).rotateZ(.12f * sin(t * 1.4f));
		piece(w, co, .5f, .72f, .26f, 0, .38f, 0, CORPS, a); piece(w, te, .44f, .46f, .44f, 0, .25f, 0, CORPS, a); piece(w, te, .5f, .16f, .5f, 0, .46f, 0, CLAIR, b); piece(w, te, .48f, .62f, .14f, 0, .16f, -.24f, CLAIR, b); piece(w, te, .2f, .2f, .2f, 0, .62f, -.1f, CLAIR, b); for (int s = -1; s < 2; s += 2) piece(w, te, .07f, .08f, .02f, s * .11f, .24f, .23f, CLAIR, b);
		for (int i = 0; i < 2; i++) { int s = i == 1 ? 1 : -1; float k = bat(t, i); Matrix4f m = new Matrix4f(co).translate(s * .33f, .66f, 0).rotateX(-(1.45f + .3f * k) * jo - .5f * ac - .25f - 1.2f * ap - i * 2.3f * sa).rotateZ(s * (.12f + .25f * jo * (k * .5f + .5f) + .9f * ap) + i * .35f * sin(t * 7) * sa); piece(w, m, .15f, .44f, .17f, 0, -.2f, 0, CORPS, a); m.translate(0, -.4f, 0).rotateX(-.35f * jo * (1 - k)); piece(w, m, .13f, .4f, .14f, 0, -.18f, 0, CLAIR, b); }
		for (int i = 0; i < 6; i++) piece(w, g, .56f + i * .13f, .25f, .34f + i * .12f, .03f * i * sin(t * 2 - i * .6f), 1.35f - i * .24f, -.05f * i * (1 + .5f * sin(t * 1.6f - i * .5f)), CORPS, a);
	}

	// ------------------------------------------------------------ la baleine : vingt anneaux de pierre de nuit piquée d'étoiles, des côtes de lumière
	private static final int NB = 20; private static final float[] PEAU = teinte(0x414c8c), PEAU2 = teinte(0x343e78), VENTRE = teinte(0xa9b6ee), LV = {.23f, .27f, .56f}; private static final float[][] ETOILES = {{.35f, .5f, .9f}, {.75f, .92f, 1}, {.56f, .44f, .9f}};
	private static float gros(float s) { return s < .3f ? L(.55f, 1, (float) Math.sqrt(s / .3f)) : (float) Math.pow(Math.max(0, 1 - (s - .3f) / .72f), .95) * .95f + .05f; }
	private static void baleine(Etat e, Toile w, float t) {
		float bk = S(TW, TW + 1.1f, t), k = Math.max(.02f, bk * 1.35f), u = nez(t), d = e.force, l = 1.25f + .3f * sin(t * 3); float[] em = {.13f * l, .19f * l, .44f * l}; Vector3f[] P = new Vector3f[NB + 1]; Matrix4f[] co = new Matrix4f[NB];
		for (int i = 0; i <= NB; i++) { P[i] = route(u - i * 1.1f * k, d); P[i].y += .055f * i * k * sin(t * 3.1f - i * .34f); }
		for (int i = 0; i < NB; i++) { Vector3f v = P[Math.max(0, i - 1)].sub(P[i + 1], new Vector3f()); if (v.length() < .001f) v.set(0, .01f, 1); Matrix4f m = co[i] = new Matrix4f().translate(P[i]).rotateTowards(v.normalize(), V(0, 1, 0)).scale(k, k, k * 1.18f); float s = i / (NB - 1f), W = 3.5f * gros(s), H = 2.9f * gros(s) * (s < .25f ? .92f : 1); float[] c = i % 2 == 0 ? PEAU : PEAU2;
			bloc(w, M.VOXEL, m, W, H * .66f, 1.3f, 0, H * .17f, 0, c, em); bloc(w, M.VOXEL, m, W * .78f, H * .3f, 1.3f, 0, H * .58f, 0, c, em); bloc(w, M.VOXEL, m, W * .9f, H * .36f, 1.3f, 0, -H * .3f, 0, VENTRE, LV); if (s < .5f) for (int j = 0; j < 4; j++) bloc(w, M.VOXEL, m, W * .07f, .1f, 1.3f, W * (-.3f + .2f * j), -H * .5f, 0, c, em);
			for (int j = 0; j < 14; j++) { float[] q = POINTS[i * 14 + j]; float y = H * .17f + q[1] * H * .6f, z = q[2] * 1.2f, r = q[3]; boolean haut = q[0] > 1.5f; lueur(w, M.LUM, haut ? en(m, q[1] * W * .7f, H * .735f, z, r, .03f, r) : en(m, (q[0] < .5f ? -1 : 1) * W * .505f, y, z, .03f, r, r), false, ETOILES[(int) q[4]][0] * .8f, ETOILES[(int) q[4]][1] * .8f, ETOILES[(int) q[4]][2] * .8f, 1); } }
		bloc(w, M.VOXEL, co[0], 2.1f, 1.1f, 1.2f, 0, .25f, 1.1f, PEAU, em); bloc(w, M.VOXEL, co[0], 1.9f, .5f, 1.3f, 0, -.55f, 1, VENTRE, LV); bloc(w, M.VOXEL, new Matrix4f(co[11]).translate(0, 1.5f, 0).rotateX(-.5f), .3f, 1, 1.2f, 0, 0, 0, PEAU, em);
		for (int s = -1; s < 2; s += 2) { Vector3f o = co[2].transformPosition(s * 1.66f, -.15f, .3f, new Vector3f()); bloc(w, M.VOXEL, co[2], .1f, .3f, .34f, s * 1.62f, -.15f, .3f, BLANC, BLANC); halo(w, o.x, o.y, o.z, 1.6f * k, .87f, .96f, 1, .9f);
			// la nageoire bat en trois articulations, puis l'extrémité laisse un fil de lumière
			float b = sin(t * 2.2f); Matrix4f m = new Matrix4f(co[5]).translate(s * 1.5f, -.6f, 0).rotateY(-s * .35f).rotateZ(s * (.15f + .5f * b)); bloc(w, M.VOXEL, m, 2.4f, .3f, 1.5f, s * 1.2f, 0, -.2f, PEAU, em); m.translate(s * 2.4f, 0, 0).rotateZ(s * (.1f + .4f * sin(t * 2.2f - .7f))); bloc(w, M.VOXEL, m, 2.2f, .24f, 1.2f, s * 1.1f, 0, -.5f, PEAU2, em); m.translate(s * 2.2f, 0, -.4f).rotateZ(s * .4f * sin(t * 2.2f - 1.3f)); bloc(w, M.VOXEL, m, 1.6f, .16f, .8f, s * .8f, 0, -.4f, VENTRE, LV);
			Vector3f p = m.transformPosition(s * 1.6f, 0, -.4f, new Vector3f()), q = route(u - 9, d).sub(route(u - 5, d)).mul(.9f).add(p); seg(w, q, p, .01f, .12f, .5f, .8f, 1, 0, .7f * bk);
			Matrix4f n = new Matrix4f(co[NB - 1]).rotateX(.45f * sin(t * 3.1f - 7)).rotateY(s * .3f).rotateZ(s * .12f); bloc(w, M.VOXEL, n, 2, .2f, 1.3f, s, 0, -.7f, PEAU, em); bloc(w, M.VOXEL, n, 1.5f, .16f, .9f, s * 2.5f, 0, -1.3f, PEAU2, em); bloc(w, M.VOXEL, n, .8f, .12f, .6f, s * 3.5f, 0, -1.8f, VENTRE, LV); }
		for (int i = 2; i < NB - 3; i++) { float s = i / (NB - 1f), W = 1.82f * gros(s), H = 3.016f * gros(s) * (s < .25f ? .92f : 1), o = .35f + .45f * Math.max(0, sin(t * 4 - i * .55f)); float[][] q = {{-W * .5f, .74f * H}, {-W, .5f * H}, {-W * 1.02f, 0}, {-W * .9f, -.48f * H}}; for (int c = -1; c < 2; c += 2) for (int j = 0; j < 3; j++) seg(w, co[i].transformPosition(q[j][0] * c, q[j][1], 0, new Vector3f()), co[i].transformPosition(q[j + 1][0] * c, q[j + 1][1], 0, new Vector3f()), .05f, .05f, .5f, .85f, 1, o, o); }
		// le sillage d'étoiles
		for (int i = 0; i < 26; i++) { float s = 29 * bk + i * .55f, a = 1 - i / 26f; if (u - s < 0) break; Vector3f p = route(u - s, d).add(1.3f * sin(i * 1.9f + t * 2), .8f * cos(i * 2.7f + t), .6f * sin(i * 3.1f)); halo(w, p.x, p.y, p.z, .9f * a + .2f, .6f, .85f, 1, a); }
	}
}
