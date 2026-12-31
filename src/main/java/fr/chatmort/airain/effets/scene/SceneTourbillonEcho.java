package fr.chatmort.airain.effets.scene;

import static fr.chatmort.airain.effets.scene.Pinceau.*;
import static fr.chatmort.airain.effets.scene.SceneJugement.*;

import org.joml.Matrix4f;
import org.joml.Vector3f;

import fr.chatmort.airain.effets.scene.SceneJugement.Etat;
import fr.chatmort.airain.effets.scene.Toile.M;

/**
 * 2.0 : le Tourbillon de l'Écho. La double lame reste suspendue dans une tour de cinq cercles de magie ; la tour s'effondre et devient une vague
 * tranchante, remonte à rebours, puis s'effondre une seconde fois. L'origine est aux pieds de celui qui frappe.
 */
public final class SceneTourbillonEcho implements Scene {
	/** Les deux effondrements ; la vague part un dixième de seconde après. */
	public static final float T1 = 1.6f, T2 = 2.55f, PART = .1f, RATTRAPE = 3.15f;
	private static final int NI = 5;
	private static final float[] HY = {1.5f, 2.9f, 4.3f, 5.8f, 7.6f}, RY = {2.9f, 2.1f, 1.6f, 2.4f, 3.5f};
	private static final int[] TX = {1, 3, 4, 5, 0};
	@Override public float duree() { return 4.7f; }
	@Override public float fige() { return .3f; }
	@Override public float suit() { return T2 + .7f; }
	@Override public float voile(float t) { return .5f * S(0, .7f, t) * (1 - S(3.4f, 4.4f, t)); }
	@Override public float secousse(float t) { return coups(t, new float[] {T1 + PART, .35f, 4.5f}, new float[] {T2 + PART, .55f, 3.6f}); }

	/** Le rayon de la vague, q secondes après son départ, et le moment où elle atteint une distance. Servent aussi au serveur. */
	public static float ray(float q) { return out(q / .7f) * 10.5f; }
	public static float atteint(float d) { return .7f * (1 - (float) Math.cbrt(Math.max(0, 1 - d / 10.5f))); }
	/** De combien le joueur flotte au-dessus du sol. */
	public static float vol(float t) { return t > 3.6f ? 0 : Math.max(0, 1.5f * S(.45f, 1.2f, t) * (1 - S(T1 - .05f, T1 + .1f, t) * .45f) + .675f * S(T1 + .45f, T2 - .2f, t) * (1 - S(T2 - .05f, T2 + .1f, t)) - .825f * S(3, 3.5f, t)); }
	/** L'étage i : sa naissance, puis sa hauteur (1 = en place, 0 = écrasé au sol). */
	private static float ne(float t, int i) { return cl(back((t - .35f - i * .16f) / .3f), 0, 1.2f); }
	private static float tour(float t, int i) {
		if (t > T2 - .05f) return 1 - chute(t, T2 - .02f, i);
		if (t > T1 + .45f) return S(T1 + .45f, T2 - .2f, t);
		return t > T1 ? 1 - chute(t, T1 - .02f, i) : 1;
	}
	private static float chute(float t, float T, int i) { float q = cl((t - T - i * .035f) / .12f); return q * q; }

	@Override public void dessiner(Etat e, Toile w) {
		float t = e.t, I1 = t - T1 - PART, I2 = t - T2 - PART, fin = 1 - S(3, 3.7f, t), ec = Math.max(I1 > 0 ? exp(-I1 * 5) : 0, I2 > 0 ? exp(-I2 * 4) : 0), sens = t > T1 + .4f && t < T2 - .05f ? -1 : 1, prop = e.moi ? .5f : 1; Matrix4f m = new Matrix4f();
		// la lame : lancée, suspendue au cœur de la tour, rattrapée
		if (e.epee != null && t > .2f && t < RATTRAPE) { float tr = t * t * 5 + t * 4, mo = out((t - .2f) / .35f) * (1 - S(2.85f, 3.2f, t));
			arme(w, e.epee, m.identity().translate(0, L(2.1f + vol(t), HY[2] + .9f + .15f * sin(t * 4) - (e.moi ? 0 : 1.6f) * ec + (e.moi ? .6f : 0), mo), 0).rotateY(tr * .6f).rotateZ(PI / 2 * (1 - mo) + .28f * mo * sin(t * 3)), 3.4f / e.epee.lg / e.epee.px, .5f, .56f, .85f, 1, .6f * S(.1f, .4f, t)); }
		// le grand cercle au sol, ses trois couronnes tournent en sens contraire
		if (e.auSol) for (int i = 0; i < 3; i++) { float a = S(.02f + i * .1f, .5f + i * .12f, t), r = 4.9f * (1 + ec * .12f), rot = (i == 0 ? .5f : i == 1 ? -.8f : 1.1f) * t * (1 + S(.8f, 1.6f, t)), op = fin * (.9f + ec * .6f), dy = .05f + i * .008f;
			if (a < 1) cercle(w, i, aPlat(0, dy, 0, rot), r, a, op); else cercleAuSol(e, w, i, 0, 0, r, -rot, dy, op); }
		if (e.auSol) { float so = .4f * S(.1f, .6f, t) * fin + ec * .4f; tapis(e, w, M.HALO_B, 0, 0, 7, 0, .04f, .35f, .29f, 1, q -> so); }
		// une couronne de petits cercles tourne autour de la tour
		for (int i = 0; i < 9; i++) { float n = back((t - .6f - i * .05f) / .3f), k = tour(t, 3), a = i / 9f * TAU + t * .7f * sens, r = 5.6f + ec * 1.6f; if (t < .6f + i * .05f || n < .02f) continue;
			cercle(w, 3 + i % 4, m.identity().translate(cos(a) * r, L(.35f, 3.2f + .35f * sin(t * 2 + i * 1.4f), k), sin(a) * r).rotate(axe(-.5f * k, -sin(a), 0, cos(a))).rotateX(-PI / 2).rotateZ(t * 2), .95f * n, 1, fin); }
		// les cinq étages
		for (int i = 0; i < NI; i++) { float n = ne(t, i), k = tour(t, i); if (t < .35f + i * .16f || n < .01f) continue;
			cercle(w, TX[i], m.identity().translate(0, L(.12f + i * .012f, HY[i] + .08f * sin(t * 3 + i), k), 0).rotate(axe(.2f * k, cos(t * 1.3f + i * 1.3f), 0, sin(t * 1.3f + i * 1.3f))).rotateX(-PI / 2).rotateZ((i % 2 == 1 ? -1 : 1) * (t * 1.4f * sens + i)), RY[i] * n * L(1.25f, 1, k), 1, fin * L(.35f, 1, k)); }
		// le faisceau et ses rubans en hélice
		float kt = tour(t, 4) * S(.35f, 1, t), g = 1 + .15f * sin(t * 40), of = fin * S(.3f, .9f, t);
		if (kt > .02f && of > 0) { tube(w, m.identity().translate(0, .05f, 0).rotateY(-3 * t).scale(g, kt, g), .5f, .35f, 9.5f, 2, .75f, .92f, 1, (e.moi ? .14f : .55f) * of); tube(w, m.identity().translate(0, .05f, 0).rotateY(2 * t).scale(g, kt, g), 1.1f, .8f, 9.5f, 3, .48f, .36f, 1, (e.moi ? .14f : .45f) * of);
			for (int j = 0; j < 4; j++) { float f = j * PI / 2 + t * (j % 2 == 1 ? -5 : 6) * sens, H = 8 * kt; trainee(w, (u, p) -> { float a = f + u * 5.4f, r = .7f + 1.7f * (float) Math.pow(Math.abs(u - .5f) * 2, 1.6f); p.set(cos(a) * r, .1f + u * H, sin(a) * r); }, 0, 1, 34, .13f, j % 2 == 1 ? .65f : .4f, j % 2 == 1 ? .4f : .85f, 1, .9f * fin * S(.4f, 1, t) * prop); } }
		if (!e.moi) { float s = 5 + ec * 12; w.image(M.HALO_B, 0, .8f, 0, s, s, .56f, .78f, 1, .35f * S(.3f, .8f, t) * fin + ec * .6f); }
		float ht = tour(t, 4); w.image(M.HALO_B, 0, HY[4] * ht + .2f, 0, 4 + .4f * sin(t * 9), 4 + .4f * sin(t * 9), .81f, .92f, 1, .7f * S(1, 1.4f, t) * fin * ht);
		vague(e, w, I1, 0); vague(e, w, I2, 1);
		// les lames fantômes : une par étage, puis à cheval sur la vague
		if (e.epee != null && t > .7f && fin > 0) for (int i = 0; i < 8; i++) { float q = I2 > 0 ? I2 : I1 > 0 && t < T1 + .5f ? I1 : -1, a = i / 8f * TAU + t * 2.2f * sens, op = .55f * S(.7f, 1.1f, t), r, y; m.identity();
			if (q > 0 && q < .9f) { r = Math.max(2, ray(q)); y = .75f; op = .8f * (1 - S(.45f, .9f, q)); float h = e.sol.y(cos(a) * r, sin(a) * r); m.translate(cos(a) * r, y + (Float.isNaN(h) ? 0 : h), sin(a) * r).rotateX(PI / 2).rotateZ(t * 26); }
			else { if (I2 > .9f) continue; r = RY[i % NI] + .55f; m.translate(cos(a) * r, L(.8f, HY[i % NI], tour(t, i % NI)), sin(a) * r).rotateY(-a).rotateZ(t * 14); }
			fantome(w, e.epee, m, 2.7f / e.epee.lg / e.epee.px, .5f, i % 2 == 1 ? .56f : .43f, i % 2 == 1 ? .48f : .86f, 1, op * fin * .8f); }
		cibles(e, w, t);
		// à la fin, les cercles se défont en runes qui montent s'éteindre
		for (int i = 0; i < 72; i++) { float a = t - 3 - hs(i * 1.9f) * .6f, vie = .9f + hs(i * 2.3f) * .5f; if (a <= 0 || a > vie) continue;
			float r = i < 36 ? 3.9f + hs(i * 3.1f) : (float) Math.sqrt(hs(i * 3.1f)) * 8, A = hs(i * 1.3f) * TAU + a * .6f, h = e.sol.y(cos(A) * r, sin(A) * r);
			rune(w, i, cos(A) * r, .2f + (Float.isNaN(h) ? 0 : h) + (1.6f + hs(i * 4.7f) * 2.4f) * a, sin(A) * r, 1.5f * (.4f + hs(i * 5.3f) * .4f), i % 3 == 0 ? .72f : .62f, i % 3 == 0 ? .61f : .86f, 1, S(0, .15f, a) * (1 - S(vie * .5f, vie, a))); }
	}

	/** La vague tranchante : deux cercles qui s'élargissent, un mur de lumière et douze lames courbes. */
	private static void vague(Etat e, Toile w, float q, int n) {
		if (q <= 0 || q >= 1) return;
		float r = ray(q), o = 1 - S(.35f, 1, q), f = 1 - q; Vector3f p = new Vector3f(), z = new Vector3f();
		if (e.auSol) { cercleAuSol(e, w, 0, 0, 0, r, -q * 3, .14f, o); mur(e, w, 0, 0, r, (n == 1 ? 2.3f : 1.5f) * f, .5f, .55f, 1, .7f * f); }
		cercle(w, 1, aPlat(0, .59f, 0, -q * 3), r * .88f, 1, o);
		for (int k = 0; k < 12; k++) for (int i = 0; i <= 12; i++) { float x = i / 12f, b = k / 12f * TAU + q * 2.4f * (n == 1 ? -1 : 1) + x * .42f, R = r + .75f * sin(x * PI) - .3f, h = e.sol.y(cos(b) * R, sin(b) * R), s = sin(Math.max(.02f, x - .5f / 12) * PI); z.set(cos(b) * R, .8f + (Float.isNaN(h) ? 0 : h), sin(b) * R);
			if (i > 0 && Math.abs(z.y - p.y) < .8f) { seg(w, p, z, .2f * s, .2f * s, .45f, .45f, 1, .5f * f, .5f * f); seg(w, p, z, .06f * s, .06f * s, .8f, .98f, 1, f, f); } p.set(z); }
	}

	/** Les ennemis touchés par la première vague restent pris dans un anneau de lumière jusqu'à la seconde. */
	private static void cibles(Etat e, Toile w, float t) {
		Vector3f p = new Vector3f(), z = new Vector3f();
		for (int i = 0; i < e.voisins.length; i++) { Vector3f v = e.voisins[i]; float d = atteint((float) Math.hypot(v.x, v.z)), a1 = t - T1 - PART - d, a2 = t - T2 - PART - d;
			gerbe(w, a1, 34, i * 5, v.x, v.y + 1, v.z, 7, 2, 10, 0, -19, .5f, .04f); gerbe(w, a2, 34, i * 5 + 3, v.x, v.y + 1, v.z, 7, 2, 10, 0, -19, .5f, .04f);
			if (a1 > 0 && a2 < 0) for (int k = 0; k <= 18; k++) { float A = k / 18f * TAU + t * 3; z.set(v.x + cos(A) * .75f, v.y + 1.1f + .18f * sin(A * 3 + t * 4), v.z + sin(A) * .75f); if (k > 0) seg(w, p, z, .05f, .05f, .6f, .75f, 1, .9f, .9f); p.set(z); } }
	}
}
