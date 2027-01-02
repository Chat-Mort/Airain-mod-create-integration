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

/** 2.0 : la réparation ordinaire d'un gardien (aperçu validé) : ses pièces sautent à leur place et il se relève, en deux secondes et demie. Origine : ses pieds, il regarde vers +z. */
public final class SceneReparation implements Scene {
	public static final float D = 3.6f, LIBRE = 2.5f; public static final float[] TP = {.5f, .68f, .86f, 1.04f};
	@Override public float duree() { return D; }
	@Override public float fige() { return 0; }
	@Override public float suit() { return 0; }
	@Override public float secousse(float t) { float s = .05f * ex(t, 2.05f, 7); for (float q : TP) s = Math.max(s, .03f * ex(t, q, 9)); return s; }
	/** Pièce du corps, place en pixels, côtés en blocs ; la dernière est un rouage. */
	private static final float[][] PL = {{BD, -11, 2, 0, .34f, .3f, .42f}, {BG, 11, 2, 0, .34f, .3f, .42f}, {CO, 0, 3, -7, .62f, .5f, .1f}, {TE, 0, -9, -5.6f, .42f, .16f, .08f}};
	private static final Eclat[] E = new Eclat[88]; private static final Bouffee[] VAP = new Bouffee[10]; private static final float[][] METAL = {teinte(0xb9b2a6), teinte(0xa8a196), teinte(0xc6c0b4)};
	static { Random R = new Random(31); float[] x = {.68f, -.68f, 0, 0}, y = {1.1f, 1.1f, 1, 1.5f};
		for (int i = 0; i < 88; i++) { int k = i % 4; E[i] = new Eclat(TP[k], 0, x[k], y[k], .45f, (R.nextFloat() - .5f) * 4, R.nextFloat() * 3, R.nextFloat() * 2.5f, -9, .4f, .018f, 0); }
		for (int i = 0; i < 10; i++) { float s = i % 2 == 1 ? 1 : -1; VAP[i] = new Bouffee(1.35f + R.nextFloat() * .2f, 0, s * .5f, 1.3f, .1f, s * (1 + R.nextFloat()), .6f, R.nextFloat() - .5f, .9f, .8f, .94f, .9f, .85f, .32f); } }
	static Pose pose(float t) {
		Pose p = new Pose(); float f = 0; for (float q : TP) f = Math.max(f, ex(t, q, 7)); p.a = 1 - S(1.3f, 2.1f, t); p.te[1] = .5f * sin(cl((t - 2.1f) / .7f) * TAU) * (1 - S(2.5f, 2.9f, t)); p.rz = .03f * sin(t * 40) * f; p.tient = 1 - S(2.9f, 3.4f, t); p.a *= p.tient;
		float k = p.tient * .6f; p.lueur((.1f + .25f * f) * k, (.07f + .14f * f) * k, .04f * k); return p;
	}
	@Override public void dessiner(Etat e, Toile w) {
		float t = e.t, l = S(1.3f, 2.1f, t), o = S(1.25f, 1.4f, t) * (1 - S(2.9f, 3.5f, t)), g = e.echelle; Corps c = corps(e, pose(t)); Matrix4f m = new Matrix4f();
		Vector3f v = new Vector3f(e.lanceur.x, 0, e.lanceur.z), A = new Vector3f(e.lanceur); float d = Math.max(.1f, v.length()); A.x -= v.x / d * .8f; A.z -= v.z / d * .8f; A.y += 1.1f;
		for (int i = 0; i < 4; i++) { float[] q = PL[i]; float a = TP[i] - .42f, k = cl((t - a) / .42f), fo = 1 - S(2.2f + i * .08f, 2.5f + i * .08f, t); if (k <= 0 || fo <= .01f) continue;
			Vector3f p = new Vector3f(A).lerp(c.pt((int) q[0], q[1], q[2], q[3]), k * k); p.y += .5f * sin(k * PI); float s = (k < 1 ? .5f + .5f * k : (1 + .3f * ex(t, TP[i], 9)) * fo) * g;
			m.translation(p).rotateXYZ((1 - k) * 9, 0, (1 - k) * 7).scale(s);
			if (i == 3) rouage(w, m, 10, .022f, .1f, .08f, 5, .25f, 1); else { Coeur.grain(w, new Matrix4f(m).scale(1 / 16f), q[4] * 16, q[5] * 16, q[6] * 16, 0, 0, 0, METAL, c(.05f, .05f, .05f)); for (int n = 0; n < 4; n++) bloc(w, M.AIRAIN, m, .05f, .05f, q[6] + .04f, (n % 2 == 0 ? 1 : -1) * (q[4] / 2 - .06f), (n < 2 ? 1 : -1) * (q[5] / 2 - .06f), 0, LAITON, c(.2f, .1f, .02f)); }
			if (k < 1) halo(w, p.x, p.y, p.z, .7f, 1, .7f, .3f, .35f); float h = ex(t, TP[i], 7); if (h > .03f) halo(w, p.x, p.y, p.z, 1.3f * g, 1, .75f, .35f, .7f * h); }
		regard(w, c, g, o, 5 * (1 + .8f * ex(t, 1.4f, 4)), AMBRE, .5f * o, 9, AMBRE); float h = ex(t, 1.35f, 3); halo(w, 0, (1.2f + .5f * l) * g, .6f, 2.6f * h, 1, .69f, .25f, .6f * h);
		for (Bouffee b : VAP) bouffee(w, b, t, 0, 0, 0); etincelles(w, E, t, 0, 0, 0, 1, .92f, .65f, 1, .5f, .1f, .03f);
	}
}
