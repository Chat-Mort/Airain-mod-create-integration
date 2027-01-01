package fr.chatmort.airain.effets.scene;

import static fr.chatmort.airain.effets.scene.Pinceau.*;
import static fr.chatmort.airain.effets.scene.SceneGardien.*;
import static fr.chatmort.airain.effets.scene.SceneJugement.*;
import static fr.chatmort.airain.effets.scene.SceneTrone.*;

import org.joml.Matrix4f;
import org.joml.Vector3f;

import fr.chatmort.airain.effets.scene.SceneJugement.Etat;
import fr.chatmort.airain.effets.scene.Toile.M;

/**
 * 2.0 : la station météo au quotidien. Deux secondes dans le vrai décor, sans bloquer personne, autour du pied de l'étendard : l'Empire tourne la couronne dentée,
 * l'Écho empile ses cercles et y lâche sa bulle. force : 0 Empire, 1 Écho ; pente : 0 beau temps, 1 pluie, 2 orage.
 */
public final class SceneCiel implements Scene {
	public static final float D = 2.4f, TC = .75f;
	private static final Eclat[] ETI = gerbe(70, TC, 0, 8, 0, 6, 5, .06f, .8f);
	private static final float[][] TEINTES = {{1, .82f, .42f}, {.5f, .72f, 1}, {.72f, .6f, 1}};
	@Override public float duree() { return D; }
	@Override public float fige() { return 0; }
	@Override public float suit() { return 0; }
	@Override public float voile(float t) { return .22f * S(0, .3f, t) * (1 - S(1.5f, D, t)); }
	@Override public float secousse(float t) { return .1f * ex(t, TC, 6); }
	@Override public void dessiner(Etat e, Toile w) {
		float t = e.t, k = back(t / .45f) * (1 - S(D - .5f, D, t)), fl = ex(t, TC, 4), h = 6.5f + 2 * S(0, TC, t) + 10 * S(D - .6f, D, t); if (k <= .01f) return; int etat = Math.round(e.pente); float[] c = TEINTES[Math.max(0, Math.min(2, etat))]; float q = .9f * S(.15f, TC, t) + 2.2f * S(TC, TC + .9f, t) * (etat == 0 ? -1 : 1);
		if (e.force > .5f) for (int i = 0; i < 4; i++) cercle(w, i, new Matrix4f().translate(0, h - 1.5f + i * 1.3f, 0).rotateX(-PI / 2).rotateZ((i % 2 == 1 ? -1 : 1) * (q + t)), (3.6f - i * .75f) * k, 1, (.75f + fl) * k);
		else { couronneInterieure(w, new Matrix4f().translate(0, h, 0).rotateX(PI / 2).rotateZ(q), 48, .15f, 4.4f * k, .5f, fl); for (int i = 0; i < 4; i++) { float a = i * PI / 2 + .4f; rouage(w, new Matrix4f().translate(cos(a) * 2.5f * k, h, sin(a) * 2.5f * k).rotateX(PI / 2).rotateZ(-q * 3 + a), 14, .15f, .35f, .4f, -3, fl, k); } }
		// le trait de lumière qui va chercher le ciel
		float m = S(TC - .1f, TC + .15f, t) * (1 - S(1.5f, D, t)); if (m > .01f) { tube(w, new Matrix4f().translate(0, h, 0), .9f, 2.6f, 70, 1, c[0], c[1], c[2], .3f * m); tube(w, new Matrix4f().translate(0, h, 0), .25f, .6f, 70, 1, 1, .97f, .9f, .6f * m); }
		halo(w, 0, h, 0, 5 + 14 * fl, c[0], c[1], c[2], Math.min(1, .25f * k + .8f * fl));
		if (etat == 2 && t > TC && t < TC + .5f) for (int i = 0; i < 3; i++) foudre(w, new Vector3f((i - 1) * 9, h + 34, i * 4 - 4), new Vector3f(0, h, 0), i * 7 + (int) (t * 24), 1 - (t - TC) * 2, .7f, .7f, 1, 4, .8f, 14);
		if (etat == 1 && t > TC) for (int i = 0; i < 60; i++) { float a = hs(i * 3.1f) * TAU, r = 1 + hs(i * 5.3f) * 6, y = (h + 1) * (1 - (t * 1.4f + hs(i * 7.7f)) % 1), al = .7f * S(TC, TC + .3f, t) * (1 - S(D - .5f, D, t)); seg(w, new Vector3f(cos(a) * r, y + .7f, sin(a) * r), new Vector3f(cos(a) * r, y, sin(a) * r), .01f, .04f, c[0], c[1], c[2], .1f * al, al); }
		if (etat == 0 && t > TC) for (int i = 0; i < 12; i++) { float a = i / 12f * TAU + t * .5f, l = 7 * out((t - TC) / .5f), al = .8f * (1 - S(1.4f, D, t)); seg(w, new Vector3f(cos(a) * 2, h, sin(a) * 2), new Vector3f(cos(a) * (2 + l), h + 1.5f, sin(a) * (2 + l)), .25f, .02f, 1, .85f, .5f, al, 0); }
		Cite.onde(e, w, t, TC, 0, 0, 14, 1, c[0], c[1], c[2]); eclats(e, w, ETI, t, 1, .95f, .85f, c[0], c[1], c[2], .05f);
	}
}
