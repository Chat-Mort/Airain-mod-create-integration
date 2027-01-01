package fr.chatmort.airain.effets.scene;

import static fr.chatmort.airain.effets.scene.Cite.V;
import static fr.chatmort.airain.effets.scene.Pinceau.*;
import static fr.chatmort.airain.effets.scene.SceneGardien.*;
import static fr.chatmort.airain.effets.scene.SceneJugement.*;
import static fr.chatmort.airain.effets.scene.SceneTrone.ex;
import static fr.chatmort.airain.effets.scene.SceneTrone.gerbe;

import java.util.Random;

import org.joml.Matrix4f;

import fr.chatmort.airain.effets.scene.SceneJugement.Etat;
import fr.chatmort.airain.effets.scene.Toile.M;

/**
 * 2.0 : ce que le vol laisse au sol, là où l'on part et là où l'on se pose (aperçu validé par Liam le 1er janvier 2027).
 * e.force = 1 : la grande scène du premier vol ; moins : un simple souffle d'une seconde.
 */
public final class SceneEnvol implements Scene {
	private final boolean echo, pose;
	SceneEnvol(boolean echo, boolean pose) { this.echo = echo; this.pose = pose; }
	@Override public float duree() { return pose ? 3.8f : 5.6f; }
	@Override public float fige() { return 0; }
	@Override public float suit() { return 0; }
	/** Le temps de l'aperçu : 0 = le contact (atterrissage) ou le début de l'assemblage (départ). */
	private float temps(float t) { float o = echo ? Vol.TO_L : Vol.TO_E, d = o / Vol.HATE; return pose ? t : t < d ? t * Vol.HATE : o + t - d; }
	private static boolean grande(Etat e) { return e.force > .9f; }
	@Override public float secousse(Etat e, float t, float pres, float loin) { return pose && grande(e) ? (echo ? .06f : .46f) * exp(-3.4f * t) * pres : 0; }
	private static final float[] NOIR = {0, 0, 0};
	@Override public Ciel ciel(Etat e, float t) {
		if (!grande(e)) return null; float u = temps(t), f = pose ? exp(-2.6f * t) : ex(u, echo ? Vol.TO_L : Vol.TO_E, 2.6f) + (echo ? ex(u, SceneVolEcho.TX, 2.6f) : 0), k = .3f * Math.min(1.2f, f); return k < .004f ? null : new Ciel(0, NOIR, NOIR, 0, 0, 0, echo ? new float[] {.6f * k, .72f * k, k} : new float[] {k, .74f * k, .46f * k});
	}

	private static final Bouffee[] SOUFFLE = new Bouffee[40], COLONNE = new Bouffee[18]; private static final Motte[] MOTTES = new Motte[28];
	private static final Eclat[] PART = gerbe(90, 0, 0, .2f, 0, 9, 8, .06f, .9f), TOMBE = gerbe(130, 0, 0, .2f, .2f, 10, 9, .07f, 1), GOUTTES = gerbe(40, 0, 0, .1f, 0, 2.2f, 2.6f, .035f, .8f);
	static {
		Random R = new Random(23);
		for (int i = 0; i < 40; i++) { float a = i / 40f * TAU, v = 7 + R.nextFloat() * 5; SOUFFLE[i] = new Bouffee(R.nextFloat() * .08f, 0, sin(a) * .7f, .2f, cos(a) * .7f, sin(a) * v, .4f + R.nextFloat() * 1.3f, cos(a) * v, 1.1f + R.nextFloat(), 1.4f + R.nextFloat() * .5f, .91f, .86f, .8f, .42f); }
		for (int i = 0; i < 18; i++) COLONNE[i] = new Bouffee(.03f * i, 0, 0, .3f + i * .45f, 0, (R.nextFloat() - .5f) * 1.5f, -2 - R.nextFloat() * 2, (R.nextFloat() - .5f) * 1.5f, .9f, 1.3f, .91f, .86f, .8f, .42f);
		for (int i = 0; i < 28; i++) { float a = R.nextFloat() * TAU, d = .6f + R.nextFloat() * 1.6f, v = 2 + R.nextFloat() * 4; MOTTES[i] = new Motte(0, sin(a) * d, .1f, cos(a) * d, sin(a) * v, 4 + R.nextFloat() * 6, cos(a) * v, .12f + R.nextFloat() * .2f, (R.nextFloat() - .5f) * 12, 1.6f + R.nextFloat() * .6f, 1); }
	}

	@Override public void dessiner(Etat e, Toile w) {
		float u = temps(e.t); if (!grande(e)) { court(e, w, e.t); return; }
		if (echo) { if (pose) eau(e, w, e.t); else cercles(e, w, u); } else if (pose) empreinte(e, w, e.t); else rouage(e, w, u);
	}
	/** À partir du deuxième vol : juste un souffle, et c'est fini. */
	private void court(Etat e, Toile w, float t) {
		if (t > 1.1f) return; float q = t / .8f;
		if (echo) { cercleAuSol(e, w, pose ? 5 : 3, 0, 0, .5f + 1.4f * out(q), t * .8f, .06f, .8f * (1 - cl(q))); if (pose) onde(e, w, t, 7, .62f, .72f, 1); return; }
		if (pose) { float k = S(0, .1f, t) * (1 - S(.45f, 1, t)); sceau(e, w, 1.25f, k, .3f, k, L(1.1f, -.1f, cl(t))); } onde(e, w, t, pose ? 12 : 9, 1, .78f, .45f);
		for (int i = 0; i < 40; i += 4) { Bouffee b = SOUFFLE[i]; bouffee(w, new Bouffee(b.t(), 0, b.x() * .6f, b.y(), b.z() * .6f, b.vx() * .4f, b.vy(), b.vz() * .4f, .6f, .8f, .91f, .86f, .8f, .3f), t, 0, 0, 0); }
	}
	private static void onde(Etat e, Toile w, float a, float v, float r, float g, float b) { if (a > 0 && a < 1) choc(e, w, 0, 0, a * v, r, g, b, 1 - a); }
	private static void fissures(Etat e, Toile w, float R, float k, float or, float op) { if (op < .01f || k <= 0) return; float ray = k * 1.15f; tapis(e, w, M.FISSURES_NOIRES, 0, 0, R, 0, .04f, 1, 1, 1, d -> .8f * op * (1 - S(ray - .12f, ray, d))); tapis(e, w, M.FISSURES_OR, 0, 0, R, 0, .05f, 1, 1, 1, d -> or * op * (1 - S(ray - .12f, ray, d))); }
	private static void mottes(Etat e, Toile w, float t, int n) { Matrix4f m = new Matrix4f(); for (int i = 0; i < n; i++) if (motte(MOTTES[i], t, 0, haut(e, MOTTES[i].x(), MOTTES[i].z()), 0, m)) terre(e, w, m, sol(e, MOTTES[i].x(), MOTTES[i].z()), 0, 0, 0, 0); }

	/** Le grand rouage monte sous les pieds, puis le sol se fend et la vapeur explose. */
	private static void rouage(Etat e, Toile w, float t) {
		float TO = Vol.TO_E, a = t - TO, pr = S(2.3f, 2.9f, t) * (1 - S(TO, TO + .5f, t)), f0 = ex(t, TO, 2.6f);
		sceau(e, w, 3.4f, (t > .1f ? back((t - .1f) / .4f) : 0) * (1 + .9f * (1 - exp(-4 * Math.max(0, a)))), t * (1 + 2 * pr), 1 - S(TO, TO + .5f, t), .5f * pr + .6f * f0);
		onde(e, w, t - SceneVol.TA - .05f, 7, 1, .78f, .45f); if (a < 0) return; onde(e, w, a, 26, 1, .78f, .45f); onde(e, w, a - .12f, 18, 1, .78f, .45f);
		fissures(e, w, 4.4f, cl(a / .25f), exp(-.9f * a), 1 - S(2.3f, 3.5f, a)); mottes(e, w, a, 20);
		for (Bouffee b : SOUFFLE) bouffee(w, b, a, 0, 0, 0); for (Bouffee b : COLONNE) bouffee(w, b, a, 0, 0, 0); etincelles(w, PART, a, 0, 0, 0, 1, .9f, .6f, 1, .45f, .1f, .05f);
		nappe(e, w, 0, 0, 14, 1, .7f, .31f, .7f * f0);
	}
	/** L'engrenage de métal fondu s'imprime dans le sol. */
	private static void empreinte(Etat e, Toile w, float t) {
		float k = S(0, .16f, t) * (1 - S(2.5f, 3.6f, t)); onde(e, w, t, 30, 1, .78f, .45f); onde(e, w, t - .1f, 20, 1, .78f, .45f); fissures(e, w, 5.5f, cl(t / .25f), exp(-.9f * t), 1 - S(2.7f, 3.7f, t));
		sceau(e, w, 3, k, .3f, k, L(1.5f, -.2f, S(0, 2, t))); mottes(e, w, t, 28); for (Bouffee b : SOUFFLE) bouffee(w, b, t, 0, 0, 0); etincelles(w, TOMBE, t, 0, 0, 0, 1, .9f, .6f, 1, .45f, .1f, .05f); nappe(e, w, 0, 0, 12, 1, .7f, .31f, .8f * exp(-2.6f * t));
	}
	private static final int[] EMPILES = {0, 3, 1, 4, 2};
	/** Cinq cercles empilés vers le ciel, qui se referment l'un après l'autre. */
	private static void cercles(Etat e, Toile w, float t) {
		float TO = Vol.TO_L, k = (t > .05f ? back((t - .05f) / .5f) : 0) * (1 - S(TO + .3f, TO + 1.2f, t)), fx = ex(t, SceneVolEcho.TX, 2.6f), y0 = haut(e, 0, 0);
		cercleAuSol(e, w, 3, 0, 0, 2.3f * k, t * .5f, .05f, .9f * cl(k)); cercleAuSol(e, w, 0, 0, 0, 4 * k, -t * .3f, .06f, .55f * cl(k) + .4f * fx); onde(e, w, t - SceneVolEcho.TX, 14, .62f, .72f, 1); onde(e, w, t - TO, 12, .62f, .72f, 1);
		for (int i = 0; i < 5; i++) { float n = TO - .45f + i * .07f, a = t > n ? back((t - n) / .3f) : 0, y = 2.2f + i * 2.2f, tp = TO + 1.7f * (1 - (float) Math.pow(1 - Math.max(0, y - .5f) / 12, 1 / 2.4)), z = S(tp, tp + .45f, t); if (a < .01f || z > .99f) continue; cercle(w, EMPILES[i], aPlat(0, y0 + y, 0, t * (i % 2 == 1 ? -.9f : .9f)), (1.7f + i * .375f) * a * (1 - z * .85f) * (1 + .25f * ex(t, tp, 8)), 1, (.75f + .8f * ex(t, tp, 5)) * (1 - z)); }
	}
	/** L'eau noire où la lune se reflète. */
	private static void eau(Etat e, Toile w, float t) {
		float a = S(0, .4f, t) * (1 - S(2.5f, 3.5f, t)), s = back(t / .5f) * (1 - S(2.4f, 3.3f, t)), y = haut(e, 0, 0); if (a > .01f) { tapis(e, w, M.EAU, 0, 0, 6.5f * a, 0, .03f, 1, 1, 1, r -> a * (1 - S(.9f, 1, r))); SceneVolEcho.lune(w, new Matrix4f().translate(1.1f * a, y + .045f, 1.6f * a).rotateX(-PI / 2).rotateZ(-.5f), a, .01f, .87f, .91f, 1); }
		cercleAuSol(e, w, 1, 0, 0, 2.5f * s, t * .5f, .07f, .8f * cl(s)); cercleAuSol(e, w, 5, 0, 0, 1.2f * s, -t * .9f, .08f, .8f * cl(s)); for (int i = 0; i < 3; i++) onde(e, w, t - .35f * i, 7, .62f, .72f, 1); etincelles(w, GOUTTES, t, 0, y, 0, .85f, .93f, 1, .5f, .4f, 1, .05f);
	}
}
