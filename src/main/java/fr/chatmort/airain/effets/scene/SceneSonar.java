package fr.chatmort.airain.effets.scene;

import static fr.chatmort.airain.effets.scene.Cite.V;
import static fr.chatmort.airain.effets.scene.Pinceau.*;
import static fr.chatmort.airain.effets.scene.SceneGardien.haut;
import static fr.chatmort.airain.effets.scene.SceneGardien.image;
import static fr.chatmort.airain.effets.scene.SceneGardien.nappe;
import static fr.chatmort.airain.effets.scene.SceneJugement.*;
import static fr.chatmort.airain.effets.scene.SceneTrone.ex;
import static fr.chatmort.airain.effets.scene.SceneTrone.halo;

import org.joml.Matrix4f;
import org.joml.Vector3f;

import fr.chatmort.airain.effets.scene.SceneJugement.Etat;
import fr.chatmort.airain.effets.scene.Toile.M;

/**
 * 2.0 : le sonar de l'Écho (aperçu validé par Liam le 1er janvier 2027) : une note part dans le sol, les échos reviennent, et un cadran
 * montre où sont les créatures. Origine : les pieds du joueur. e.limite : la portée ; e.force = 1 : la première fois (avec le voile et la secousse).
 * e.voisins : les créatures ; e.de : là où l'onde les a trouvées ; e.vise : hostile ; e.formes : leurs facettes ; e.sortie : le cadran se replie.
 */
public final class SceneSonar implements Scene {
	/** TW : l'onde part, ECOUTE secondes après le début de l'écoute. */
	public static final float D = 8.4f, TW = 1.5f, ECOUTE = .9f;
	private static final float RC = 2.3f; private static final float[] GO = {.15f, .65f, 1.1f};
	@Override public float duree() { return D; }
	@Override public float fige() { return 0; }
	@Override public float suit() { return D; }
	@Override public float temps(float r, float k) { return r < ECOUTE ? r * TW / ECOUTE : r + TW - ECOUTE; }
	/** La vitesse de l'onde : elle traverse toute la portée dans le même temps. */
	public static float vitesse(float portee) { return 14 * portee / 24; }
	@Override public float voile(Etat e, float t) { return e.force > .9f ? .34f * S(.3f, 1.3f, t) * (1 - S(4.5f, 6, t)) * (1 - e.sortie) : 0; }
	@Override public float secousse(Etat e, float t, float pres, float loin) { return e.force > .9f ? .14f * ex(t, TW, 4) * pres : 0; }
	private static float[] teinte(boolean hostile) { return hostile ? new float[] {1, .35f, .6f} : new float[] {.45f, .85f, 1}; }

	private static void arc(Etat e, Toile w, float r, float a, float l, float y, float ep, float[] c, float al) {
		Vector3f p = V(0, 0, 0), q = V(0, 0, 0); for (int i = 0; i <= 10; i++) { float b = a - l + 2 * l * i / 10, x = sin(b) * r, z = cos(b) * r; q.set(x, haut(e, x, z) + y, z); if (i > 0) seg(w, p, q, ep, ep, c[0], c[1], c[2], al, al); p.set(q); }
	}
	@Override public void dessiner(Etat e, Toile w) {
		float t = e.t, RM = e.limite, VI = vitesse(RM), fin = (1 - S(7.1f, 7.9f, t)) * (1 - S(0, 1, e.sortie)), flash = ex(t, TW, 2.2f) * fin; if (fin < .01f) return;
		// les gouttes, l'eau noire, le cadran
		float ea = S(.1f, 1.4f, t) * fin; tapis(e, w, M.EAU, 0, 0, 2.5f * ea, 0, .03f, 1, 1, 1, r -> .92f * ea * (1 - S(.9f, 1, r))); nappe(e, w, 0, 0, 8, .4f, .6f, 1, .22f * ea + .5f * flash);
		for (int i = 0; i < 3; i++) { float a = t - GO[i]; if (a > 0 && a < .26f) w.image(M.HALO_B, 0, 2.2f - 32 * a * a, .45f, .1f, .3f, .87f, .96f, 1, 1); for (int j = 0; j < 2; j++) { float b = a - .25f - j * .12f; if (b > 0 && b < 1) anneau(e, w, 0, .3f, 2.3f * out(b), .09f, j == 0 ? .56f : .72f, j == 0 ? .88f : .61f, 1, .9f * (1 - b) * fin); } }
		float ro = S(.35f, 1.45f, t), rr = RC * 1.175f * (ro > 0 ? back(ro) : 0) * L(.2f, 1, fin), op = ro * fin * (.75f + .25f * sin(t * 3)) * (e.moi ? .8f : 1);
		if (op > .01f) tapis(e, w, M.CADRAN_SONAR, 0, 0, Math.max(.05f, rr), (1 - ro) * 2.5f + (1 - fin) * 3, .08f, 1, 1, 1, r -> op);
		// la vague de lumière, son dôme et ses runes
		float r = (t - TW) * VI; Matrix4f m = new Matrix4f();
		if (r > 0 && r < RM + 10) { int N = (int) Math.min(21, Math.ceil(RM)); for (int i = -N; i <= N; i++) for (int j = -N; j <= N; j++) { float x = i + e.decalX, z = j + e.decalZ, d = (float) Math.sqrt(x * x + z * z); if (d < 1 || d > N || d > r + 1.2f || d < r - 5 - .4f * VI) continue; float h = 0;
				for (int k = 0; k < 3; k++) { float f = (t - TW - .2f * k) * VI - d; if (f > -1.2f && f < 5) { float g = f > 0 ? f * .55f : f * 1.4f; h += (k == 0 ? 1 : k == 1 ? .55f : .3f) * exp(-g * g); } } h *= 1 - S(RM * .72f, RM, d); if (N < RM) h *= 1 - S(17, 21, d); if (h < .02f) continue;
				float y0 = e.sol.y(x, z); if (Float.isNaN(y0)) continue; float y = 1.5f * h * (.6f + .7f * hs(i * 3.3f + j * 7.7f)), l = h * .3f * (e.moi ? S(1, 5, d) : 1); lueur(w, M.LUM, m.translation(x, y0 + y / 2, z).scale(.86f, y, .86f), false, .3f * l, .62f * l, Math.min(1, 1.1f * l), 1); }
			dome(w, r, .8f * (1 - S(RM * .5f, RM + 6, r)) * (e.force > .9f ? 1 : .5f));
			if (r > 1.5f && r < RM) { onde(e, w, r * 1.1f, .12f, .45f, .7f, 1, .8f * (1 - S(RM * .7f, RM, r))); for (int i = 0; i < 30; i++) { float a = i / 30f * TAU + .05f * sin(i * 9), x = sin(a) * r, z = cos(a) * r; rune(w, i, x, haut(e, x, z) + 1 + .8f * hs(i), z, .5f + .03f * r, .6f, .8f, 1, .9f * (1 - S(RM * .6f, RM, r))); } } }
		halo(w, 0, .5f, .1f, 7 * flash, .66f, .78f, 1, (e.moi ? .25f : .9f) * flash);
		for (int i = 0; i < e.voisins.length && i < e.de.length; i++) creature(e, w, t, i, RM, VI, fin);
	}
	private static void creature(Etat e, Toile w, float t, int i, float RM, float VI, float fin) {
		Vector3f o = e.de[i], p = e.voisins[i]; float d = Math.max(1.5f, (float) Math.hypot(o.x, o.z)), th = TW + d / VI, tr = TW + 2 * d / VI + .15f, a = t - th; if (a <= 0) return; float[] c = teinte(e.vise[i]);
		// elle brille à travers les murs, et trois reflets s'en détachent
		float[] f = i < e.formes.length ? e.formes[i] : null; if (f != null) for (int j = 0; j < 4; j++) { float q = (a - j * .13f) / .9f, al = (j == 0 ? .2f + .5f * ex(t, th, 3) : q > 0 && q < 1 ? .5f * (1 - q) : 0) * fin; if (al < .01f) continue; float s = j == 0 ? 1.03f : 1 + .26f * j * out(q); spectre(w, f, p, s, c, al); }
		if (a < 2.4f) cercleAuSol(e, w, e.vise[i] ? 4 : 6, p.x, p.z, 1.3f * back(a / .4f), t, .06f, cl(1 - (a - .8f) / 1.6f) * fin);
		// l'écho revient en petites vagues
		float q = (t - th - .15f) / (tr - th - .15f), an = (float) Math.atan2(o.x, o.z); if (q > 0 && q < 1.05f) for (int n = 0; n < 4; n++) { float r = d * (1 - q) + n * .55f; if (r < .6f || r > d) continue; float l = .14f + .9f / r, al = (1 - n * .22f) * (.6f + .4f * q) * (e.moi ? S(1, 3, r) : 1) * fin; arc(e, w, r, an, l, .15f + .1f * n, .055f, c, al); arc(e, w, r, an, l, .12f, .22f, c, al * .3f); }
		// son point sur le cadran, qui bouge avec elle
		float b = t - tr, z = RC / RM, x = p.x * z, y = p.z * z, n = (float) Math.hypot(x, y); if (b <= 0) return; if (n > RC) { x *= RC / n; y *= RC / n; }
		float h = haut(e, x, y) + .13f, s = (back(b / .25f) + 1.6f * ex(t, tr, 4)) * (1 + .12f * sin(t * 6 + i)); image(w, M.HALO_B, aPlat(x, h, y, 0), .28f * s, c[0], c[1], c[2], fin); image(w, M.HALO_B, aPlat(x, h + .01f, y, 0), .1f * s, 1, 1, 1, fin);
		if (b < .8f) SceneGardien.rond(w, aPlat(x, h + .01f, y, 0), .5f * b / .8f, .02f, 18, c[0], c[1], c[2], (1 - b / .8f) * fin);
	}
	/** Le corps relevé sur le vrai modèle, en pure lumière, agrandi autour de ses pieds. */
	private static void spectre(Toile w, float[] f, Vector3f p, float s, float[] c, float al) {
		for (int i = 0; i + SceneChoeur.FACE <= f.length; i += SceneChoeur.FACE) { if ((w.oeil.x - f[i]) * f[i + 12] + (w.oeil.y - f[i + 1]) * f[i + 13] + (w.oeil.z - f[i + 2]) * f[i + 14] <= 0) continue; for (int k = 0; k < 4; k++) w.s(M.SPECTRE, p.x + (f[i + k * 3] - p.x) * s, p.y + (f[i + k * 3 + 1] - p.y) * s, p.z + (f[i + k * 3 + 2] - p.z) * s, 0, 0, c[0], c[1], c[2], Math.min(1, al)); }
	}
	private static void dome(Toile w, float r, float o) {
		if (o < .01f) return; int A = 40, B = 12; float[] q = new float[4]; Vector3f v = V(0, 0, 0), n = V(0, 0, 0); float[][] p = new float[4][3];
		for (int j = 0; j < B; j++) for (int i = 0; i < A; i++) { for (int k = 0; k < 4; k++) { float a = (i + (k == 1 || k == 2 ? 1 : 0)) / (float) A * TAU, g = (float) Math.pow((j + (k > 1 ? 1 : 0)) / (float) B, 1.5) * PI / 2; n.set(cos(a) * cos(g), sin(g), sin(a) * cos(g)); p[k][0] = n.x * r; p[k][1] = n.y * r; p[k][2] = n.z * r; w.oeil.sub(p[k][0], p[k][1], p[k][2], v).normalize(); q[k] = ((float) Math.pow(1 - Math.abs(v.dot(n)), 2.5) * .55f + .5f * exp(-n.y * 14)) * o; }
			for (int k = 0; k < 4; k++) w.s(M.LUM, p[k][0], p[k][1], p[k][2], 0, 0, .35f * q[k], .6f * q[k], Math.min(1, q[k]), 1); }
	}
}
