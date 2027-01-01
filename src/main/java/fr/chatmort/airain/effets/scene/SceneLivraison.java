package fr.chatmort.airain.effets.scene;

import static fr.chatmort.airain.effets.scene.Cite.V;
import static fr.chatmort.airain.effets.scene.Pinceau.*;
import static fr.chatmort.airain.effets.scene.SceneGardien.*;
import static fr.chatmort.airain.effets.scene.SceneJugement.*;
import static fr.chatmort.airain.effets.scene.SceneTrone.ex;
import static fr.chatmort.airain.effets.scene.SceneTrone.halo;

import java.util.Random;

import org.joml.Matrix4f;
import org.joml.Vector3f;

import fr.chatmort.airain.effets.scene.SceneJugement.Etat;
import fr.chatmort.airain.effets.scene.Toile.M;

/**
 * 2.0 : la livraison de l'Écho (aperçu validé par Liam le 1er janvier 2027) : l'écho arrive avant le bruit, la caisse explose à l'envers.
 * Origine : la zone de livraison ; l'archive est vers +z. La scène joue pendant la fin du compte à rebours : la vraie caisse est là dès TP.
 */
public final class SceneLivraison implements Scene {
	/** TD : les débris apparaissent ; TR : le temps recule ; TA : la caisse est entière ; TP : elle touche l'eau. */
	public static final float D = 8.6f, T0 = .15f, TD = 1, TR = 2.2f, TA = 3.7f, TP = 5.05f;
	private static final float U = 1.45f;
	@Override public float duree() { return D; }
	@Override public float fige() { return 0; }
	@Override public float suit() { return 0; }
	@Override public float voile(float t) { return .3f * S(0, 1, t) * (1 - S(5.6f, 7.4f, t)); }
	@Override public float secousse(float t) { return .07f * S(TR, TA, t) * (t < TA ? 1 : 0) + .09f * ex(t, TP, 5); }

	/** Un morceau de la vraie caisse. c : son centre ; q : ses faces, par quinze nombres (place et texture des coins autour du centre) puis la normale ; b : ses demi-côtés. */
	public record Morceau(float[] c, float[] q, float[] b) { public static final int F = 23; }

	private static final Eclat[] BOUM = new Eclat[150], GOUTTES = new Eclat[50];
	static {
		Random R = new Random(61);
		for (int i = 0; i < 150; i++) { float a = R.nextFloat() * TAU, b = R.nextFloat() * 1.3f - .2f, v = 5 + R.nextFloat() * 11; BOUM[i] = new Eclat(0, 0, 0, 0, 0, cos(a) * cos(b) * v, sin(b) * v, sin(a) * cos(b) * v, -9, U, .05f, .9f); }
		for (int i = 0; i < 50; i++) { float a = R.nextFloat() * TAU; GOUTTES[i] = new Eclat(TP, 0, cos(a) * .6f, .1f, sin(a) * .6f, cos(a) * (1 + R.nextFloat() * 2), 2 + R.nextFloat() * 3, sin(a) * (1 + R.nextFloat() * 2), -9, .9f, .035f, 0); }
	}
	private static final float[] CYAN = {.35f, .75f, 1}, VIOLET = {.65f, .45f, 1};

	/** La trajectoire d'explosion du morceau i, u secondes après le départ ; rend l'instant où il touche le sol. */
	private static float vole(Morceau p, int i, float hc, float u, Vector3f o) {
		float an = (float) Math.atan2(p.c[0] + (hs(i) - .5f) * .5f, p.c[2] + (hs(i + 9) - .5f) * .5f), v = 2.6f + 5.6f * hs(i * 3.1f), vy = 1.5f + 6.5f * hs(i * 5.7f) * (.4f + p.c[1]), y0 = hc + p.c[1], ug = (vy + (float) Math.sqrt(vy * vy + 30 * (y0 - .14f))) / 15, x = Math.min(u, ug);
		o.set(p.c[0] + sin(an) * v * x, Math.max(.13f, y0 + vy * x - 7.5f * x * x), p.c[2] + cos(an) * v * x); return ug;
	}
	/** Dessine un morceau, avec sa lueur propre (er, eg, eb). */
	private static void morceau(Etat e, Toile w, Morceau p, Matrix4f m, float er, float eg, float eb) {
		Vector3f n = new Vector3f(), v = new Vector3f(); float[] q = p.q;
		for (int i = 0; i + Morceau.F <= q.length; i += Morceau.F) { m.transformDirection(n.set(q[i + 20], q[i + 21], q[i + 22])).normalize(); float r = Math.min(1, terrain(n, 0, e.jour) + er), g = Math.min(1, terrain(n, 1, e.jour) + eg), b = Math.min(1, terrain(n, 2, e.jour) + eb);
			for (int k = 0; k < 4; k++) { m.transformPosition(q[i + k * 5], q[i + k * 5 + 1], q[i + k * 5 + 2], v); w.s(M.BLOC, v.x, v.y, v.z, q[i + k * 5 + 3], q[i + k * 5 + 4], r, g, b, 1); } }
	}

	@Override public void dessiner(Etat e, Toile w) {
		float t = e.t, hc = Math.min(2.5f, Math.max(.6f, e.libre - 1.3f)), q0 = cl((t - TR) / (TA - TR)), u = t < TR ? U : U * (1 - (float) Math.pow(q0, 1.9)), k = 1 - u / U, ev = S(T0, T0 + 1, t), fin = S(TP + .5f, TP + 1.7f, t), mo = S(TA - .1f, TA + .35f, t), d0 = S(TA + .35f, TP, t), de = d0 * d0 * (3 - 2 * d0), yc = L(hc, 0, de), rev = t < TA ? S(TR, TR + .3f, t) : 0;
		// l'eau noire et les deux cercles au sol
		float ea = ev * (1 - fin); if (ea > .01f) tapis(e, w, M.EAU, 0, 0, 2.75f * ea, 0, .03f, 1, 1, 1, r -> ea * (1 - S(.9f, 1, r)));
		nappe(e, w, 0, 0, 9, .4f, .5f, 1, .2f * ea + .5f * rev * k * k + .22f * mo * (1 - fin));
		cercleAuSol(e, w, 1, 0, 0, 3.6f * (t > T0 ? back(ev) : 0) * (1 - .35f * fin), .4f * t - k * k * 5, .05f, ea); cercleAuSol(e, w, 0, 0, 0, 4.8f * back((t - .35f) / .8f) * (t > .35f ? 1 : 0), -.25f * t + k * k * 4, .045f, .8f * S(.3f, 1, t) * (1 - S(TA, TA + .7f, t)));
		// trois cercles empilés, que les débris traversent à rebours
		for (int i = 0; i < 3; i++) { float a = S(TR - .5f + i * .2f, TR + i * .2f, t) * (1 - S(TA + .05f * i, TA + .45f + .1f * i, t)), z = 1 - S(TA - .35f, TA, t) * .45f; if (a < .01f) continue; cercle(w, 3 + i, aPlat(0, hc + .5f + (i - 1) * 1.35f * z, 0, (i % 2 == 1 ? -1 : 1) * (t * .6f + k * k * 9)), (i == 1 ? 1.45f : 2.1f) * L(1.5f, 1, a) * z, 1, a); }
		Matrix4f m = new Matrix4f(); Vector3f p = V(0, 0, 0); float lu = .45f * ex(t, TD + .3f, 2.5f) * S(TD, TD + .3f, t) + .06f * S(TD, TD + .4f, t) + .45f * rev * k * k * k, br = .08f + .5f * rev * k * k;
		if (t > TD && t < TA) for (int i = 0; i < e.morceaux.length; i++) {
			Morceau f = e.morceaux[i]; float na = TD + hs(i * 7.3f) * .75f, ap = t > na ? back((t - na) / .35f) : 0; if (ap < .01f) continue;
			float ug = vole(f, i, hc, u, p), x = Math.min(u, ug), tr = t < TR + .25f ? .02f * S(TR - .9f, TR, t) : 0, ax = hs(i + 1) - .5f, ay = hs(i + 2) - .5f, az = hs(i + 3) - .5f, n = Math.max(.01f, (float) Math.sqrt(ax * ax + ay * ay + az * az));
			m.translation(p.x + sin(t * 53 + i) * tr, p.y + haut(e, p.x, p.z) * (u > ug * .8f ? 1 : 0) + Math.abs(sin(t * 47 + i * 2)) * tr * 2, p.z).rotate((5 + 9 * hs(i + 4)) * x, ax / n, ay / n, az / n).scale(ap);
			morceau(e, w, f, m, br * .55f, br * .65f, br); lueur(w, M.LUM, new Matrix4f(m).scale(f.b[0] * 2.1f, f.b[1] * 2.1f, f.b[2] * 2.1f), false, .56f, .72f, 1, lu);
			if (rev > 0 && u < ug && u > .02f) { final int j = i; float[] c = i % 3 > 0 ? CYAN : VIOLET; trainee(w, (v, o) -> vole(f, j, hc, v, o), Math.min(ug, u + .05f + .2f * k), Math.max(0, u - .02f), 6, .07f, c[0], c[1], c[2], .75f * k + .2f); }
		}
		// l'onde de choc se referme, les étincelles rentrent
		if (rev > 0) {
			etincelles(w, BOUM, u, 0, hc + .5f, 0, .85f, .95f, 1, .5f, .5f, 1, -.06f);
			for (int i = 0; i < 2; i++) { float s = (i == 0 ? 26 : 17) * (float) Math.pow(cl(u / U + (i == 0 ? 0 : .048f)), 1.1); if (s > .3f) anneau(e, w, 0, 0, s / 2, .09f, i == 0 ? .56f : .77f, i == 0 ? .7f : .66f, 1, rev * (.25f + .75f * k)); }
			SceneVol.anneau(w, aPlat(0, hc + .5f, 0, 0), 7 * u / U, .66f, .78f, 1, .6f * rev * k); tube(w, new Matrix4f().rotateY(t * .5f), 1.9f, 1.5f, 5, 4, .49f, .55f, 1, .45f * rev * k);
			halo(w, 0, hc + .5f, 0, 7 * k * k * k + 1.5f, .72f, .8f, 1, .95f * k * k);
		}
		for (int i = 0; i < 36; i++) { float q = (t * .55f + hs(i)) % 1, a = hs(i * 3) * TAU + q * 3, z = S(.6f, 1.4f, t) * (1 - S(TA - .1f, TA, t)); rune(w, i, cos(a) * L(3.3f, .7f, q), .15f + q * 3.4f, sin(a) * L(3.3f, .7f, q), .22f, .6f, .8f, 1, z * sin(q * PI)); }
		// la caisse entière devant la lune, puis posée : à TP la vraie prend sa place
		if (t >= TA && t < TP + .2f) { float l = .05f + .8f * ex(t, TA, 3) + .2f * (1 - fin); m.translation(0, yc, 0).rotateY(.5f * (1 - de) * (1 - de) * sin(t * .9f)); for (Morceau f : e.morceaux) morceau(e, w, f, new Matrix4f(m).translate(f.c[0], f.c[1], f.c[2]), l * .5f, l * .6f, l); }
		if (t >= TA) halo(w, 0, yc + .5f, .2f, 3.4f * (1 - fin), .72f, .8f, 1, .22f * (1 - fin) + .5f * ex(t, TP, 3));
		if (t > TA - .05f && de < 1) { float o = mo * (1 - S(.75f, 1, de)), y = hc + .7f + .35f * mo - 3.9f * de, op = w.op; halo(w, .1f, y, 1.25f, 5.4f * mo, .45f, .6f, 1, .5f * o); w.op = o; SceneVolEcho.lune(w, new Matrix4f().translate(.1f, y, 1.15f).rotateY(PI).rotateZ(.35f), 1.45f * back(mo), .05f, .92f, .96f, 1); w.op = op; }
		onde(e, w, t - TP, 11, .9f); onde(e, w, t - TP - .18f, 7, .9f); etincelles(w, GOUTTES, t, 0, 0, 0, .85f, .97f, 1, .4f, .6f, 1, .05f);
		// sept runes, qui s'éteignent une à une
		for (int i = 0; i < 7; i++) { float n = 5.9f + i * .26f, a = i / 7f * TAU + t * .7f, z = S(TA, TA + .5f, t) * (1 - S(n, n + .15f, t)), f = t < n + .15f ? ex(t, n - .12f, 10) : 0; rune(w, i * 5, cos(a) * 1.25f, yc + .45f + .12f * sin(t * 2 + i * 2), sin(a) * 1.25f, .34f + .25f * f, .65f, .85f, 1, z); }
	}
	private static void onde(Etat e, Toile w, float a, float v, float d) { if (a > 0 && a < 1.3f) choc(e, w, 0, 0, a * v, .62f, .82f, 1, d * (1 - a / 1.3f)); }
}
