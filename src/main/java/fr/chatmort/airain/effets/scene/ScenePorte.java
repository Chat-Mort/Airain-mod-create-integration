package fr.chatmort.airain.effets.scene;

import static fr.chatmort.airain.effets.scene.Cite.V;
import static fr.chatmort.airain.effets.scene.Pinceau.*;
import static fr.chatmort.airain.effets.scene.SceneGardien.*;
import static fr.chatmort.airain.effets.scene.SceneJugement.*;
import static fr.chatmort.airain.effets.scene.SceneTrone.ex;
import static fr.chatmort.airain.effets.scene.SceneTrone.halo;

import java.util.Random;

import org.joml.Matrix4f;

import fr.chatmort.airain.effets.scene.SceneJugement.Etat;
import fr.chatmort.airain.effets.scene.Toile.M;

/** 2.0 : une porte scellée s'ouvre (aperçu validé), en restant discrète : le schéma se pose, trois verrous tournent, deux battants rentrent dans le mur. Origine : le bas de la porte ; le joueur est vers -z. force : l'âge (0 cuivre, 1 laiton, 2 ciel) ; pente : où est la tôle dans le bloc. */
public final class ScenePorte implements Scene {
	public static final float D = 2.6f, TO = 1.1f; public static final float[] TV = {.6f, .76f, .92f};
	@Override public float duree() { return D; }
	@Override public float fige() { return 0; }
	@Override public float suit() { return 0; }
	@Override public float secousse(float t) { return .02f * ex(t, TO, 8); }
	private static final Eclat[] E = new Eclat[30]; private static final Bouffee[] VAP = new Bouffee[14];
	static { Random R = new Random(37); for (int i = 0; i < 30; i++) E[i] = new Eclat(TV[i % 3], 0, 0, .45f + i % 3 * .55f, -.1f, (R.nextFloat() - .5f) * 2, R.nextFloat() * 1.5f, -R.nextFloat() * 1.5f, -7, .35f, .014f, 0);
		for (int i = 0; i < 14; i++) { float s = i % 2 == 1 ? 1 : -1; VAP[i] = new Bouffee(TO + .03f * i, 0, s * .1f, .15f + R.nextFloat() * 1.8f, -.2f, s * .5f, .1f, -1 - R.nextFloat(), .6f, .7f + R.nextFloat() * .4f, .94f, .9f, .85f, .3f); } }
	private static final float[][] AGE = {c(1, .6f, .38f), c(1, .82f, .42f), c(.45f, .8f, 1)};
	@Override public void dessiner(Etat e, Toile w) {
		float t = e.t, zp = e.pente, zf = zp - .11f, k = S(.15f, .5f, t) * (1 - S(TO - .05f, TO + .25f, t)), o = S(0, 1, (t - TO) / .5f), h = 0; for (float q : TV) h = Math.max(h, ex(t, q, 8)); float[] c = AGE[Math.round(cl(e.force, 0, 2))]; Matrix4f m = new Matrix4f();
		// les traits du schéma, posés devant la tôle
		if (k > .01f) { float a = k * (.6f + .4f * h), y = Math.max(.01f, S(.15f, .45f, t)), z = zf - .02f; trait(w, .46f, .96f, y, z, c, a); trait(w, .4f, .9f, y, z, c, a); ligne(w, 0, .1f, 0, 1.9f, y, z, c, a);
			for (int i = 0; i < 3; i++) { float Y = .45f + i * .55f; for (float R : new float[] {.195f, .086f}) rond(w, m.translation(0, 1 + (Y - 1) * y, z).scale(1, y, 1), R, .012f, 24, c[0], c[1], c[2], a); ligne(w, .4f, Y, .195f, Y, y, z, c, a); ligne(w, -.4f, Y, -.195f, Y, y, z, c, a); for (int j = 0; j < 8; j++) { float q = j * PI / 4; ligne(w, cos(q) * .195f, Y + sin(q) * .195f, cos(q) * .242f, Y + sin(q) * .242f, y, z, c, a); } } }
		// les battants : la vraie porte, coupée en deux, une fois les verrous tirés
		if (t >= TO && o < .995f && e.terres.length == 2) for (int s = -1; s < 2; s += 2) for (int j = 0; j < 2; j++) { float[] u = e.terres[j].bloc()[0], q = {s > 0 ? u[0] : (u[0] + u[2]) / 2, u[1], s > 0 ? (u[0] + u[2]) / 2 : u[2], u[3]}; w.cube(M.BLOC, m.translation(s * (.25f + .49f * o), j + .5f, zp).scale(.498f, 1, .18f), false, new float[][] {q, q}, (f, n, g) -> { for (int i = 0; i < 3; i++) g[i] = Math.min(1, SceneJugement.terrain(n, i, e.jour)); g[3] = 1; }); }
		for (int i = 0; i < 3; i++) { float a = t > TV[i] ? back((t - TV[i]) / .22f) : 0, Y = .45f + i * .55f, p = S(.3f, .5f, t); if (p < .01f) continue; if (o < .02f) rouage(w, m.translation(0, Y, zf - .01f - .05f).rotateZ(a * PI / 2).scale(p), 12, .0125f, .05f, .05f, 0, .2f + .8f * ex(t, TV[i], 5), 1); if (o < .5f) for (int s = -1; s < 2; s += 2) bloc(w, M.AIRAIN, m.translation(0, 0, 0), .3f * p, .07f, .06f, s * (.24f - .14f * a + o * .4f), Y, zf - .02f, LAITON, c(.12f, .06f, .01f)); float q = ex(t, TV[i], 8); if (q > .03f) halo(w, 0, Y, zf - .1f, .7f, 1, .75f, .4f, .6f * q); }
		if (o > 0 && o < 1) for (int s = -1; s < 2; s += 2) { float x = s * .5f * o, a = .8f * (1 - o); seg(w, V(x, 0, zf), V(x, 2, zf), .03f, .03f, 1, .7f, .4f, a, a); } float l = o * (1 - S(1.7f, D, t)); halo(w, 0, 1.2f, zp + .6f, 2.6f * l, 1, .69f, .31f, .45f * l); nappe(e, w, 0, -.9f, 2.6f, c[0], c[1], c[2], .25f * k);
		for (Bouffee b : VAP) bouffee(w, b, t, 0, 0, 0); etincelles(w, E, t, 0, 0, zf, 1, .9f, .7f, 1, .5f, .2f, .03f);
	}
	private static void ligne(Toile w, float x0, float y0, float x1, float y1, float k, float z, float[] c, float a) { var p = V(x0, 1 + (y0 - 1) * k, z); var q = V(x1, 1 + (y1 - 1) * k, z); seg(w, p, q, .035f, .035f, c[0], c[1], c[2], .2f * a, .2f * a); seg(w, p, q, .011f, .011f, c[0], c[1], c[2], a, a); }
	private static void trait(Toile w, float l, float h, float k, float z, float[] c, float a) { ligne(w, -l, 1 - h, l, 1 - h, k, z, c, a); ligne(w, -l, 1 + h, l, 1 + h, k, z, c, a); ligne(w, -l, 1 - h, -l, 1 + h, k, z, c, a); ligne(w, l, 1 - h, l, 1 + h, k, z, c, a); }
}
