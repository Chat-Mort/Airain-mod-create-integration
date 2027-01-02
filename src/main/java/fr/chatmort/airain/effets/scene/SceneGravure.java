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
 * 2.0 : la gravure d'un trophée (aperçu validé) : les couronnes fondent, le nom s'écrit dans l'air, et chaque lettre claque SUR la plaque. Rien ne dépasse sa surface.
 * Origine : au sol, 2,7 blocs devant le piédestal (+z). e.force : 1 la version complète, 0 la courte ; e.pente : hauteur de la plaque ; e.coeur : dessus du velours ; e.nom vide : pas de plaque.
 * Les vraies pièces et les lettres de la police du jeu sont posées par GravureClient.
 */
public final class SceneGravure implements Scene {
	public static final float D = 5.5f, BREF = 1.95f, Z0 = 2.7f, PZ = Z0 - .5f + 3.17f / 16, HL = 4.2f, HC = .85f, EA = 2.5f;
	static boolean bref(Etat e) { return e.force < .5f; }
	@Override public float duree() { return D; }
	@Override public float fige() { return 0; }
	@Override public float suit() { return 0; }
	@Override public float voile(Etat e, float t) { return bref(e) ? 0 : .25f * S(.9f, 1.6f, t) * (1 - S(4.3f, 5, t)); }
	@Override public float secousse(Etat e, float t, float pres, float loin) { return bref(e) ? .05f * ex(t, HC, 7) * pres : pres * Math.max(t > 2.7f && t < 3.9f ? .012f : 0, .05f * ex(t, HL, 7)); }
	/** L'instant où la lettre i, sur n, touche la plaque. */
	public static float frappe(Etat e, int i, int n) { if (bref(e)) return HC; float u = n < 2 ? 0 : i / (n - 1f); return 2.7f + 1.07f * (1.22f * u - .22f * u * u); }
	static Vector3f air(Etat e, float t) { return V(0, e.coeur + .43f, Z0 - .84f); }
	static float eclat(Etat e, float t) { return bref(e) ? ex(t, HC, 3) : ex(t, HL + .1f, 3); }

	private static Eclat[] gerbe(int n, int g, float v) { Random R = new Random(g); Eclat[] r = new Eclat[n]; for (int i = 0; i < n; i++) { float a = R.nextFloat() * TAU, q = .7f + R.nextFloat() * 1.5f; r[i] = new Eclat(0, 0, 0, 0, -.03f, cos(a) * q * v, sin(a) * q * v + .3f, -.5f - R.nextFloat() * 1.2f, -6, .28f + R.nextFloat() * .3f, .012f, 0); } return r; }
	private static final Eclat[] LETTRE = gerbe(18, 3, 1), COUP = gerbe(60, 5, 1.2f), FONTE = new Eclat[50], HAUT = new Eclat[70];
	static { Random R = new Random(47); for (int i = 0; i < 50; i++) { float a = R.nextFloat() * TAU; FONTE[i] = new Eclat(0, 0, 0, 0, 0, cos(a) * 1.4f, sin(a) * 1.4f, R.nextFloat() - .6f, -3, .45f, .014f, 0); } for (int i = 0; i < 70; i++) { float a = R.nextFloat() * TAU; HAUT[i] = new Eclat(R.nextFloat() * .04f, 0, cos(a) * .15f, 0, sin(a) * .15f, cos(a) * 2.4f * (.4f + R.nextFloat()), 3 * (.3f + R.nextFloat()), sin(a) * 2.4f * (.4f + R.nextFloat()), -19, .7f * (.6f + R.nextFloat()), .022f, 0); } }
	/** Un rameau de laurier : traits {x0, y0, x1, y1, épaisseur}, à droite ; l'autre est son reflet. */
	public static final float[][] LAURIER = new float[15][];
	static { for (int k = 0; k < 5; k++) { float x0 = .015f + k * .034f, y0 = .0013f * k * k, x1 = x0 + .034f, y1 = .0013f * (k + 1) * (k + 1), x = L(x0, x1, .6f), y = L(y0, y1, .6f); LAURIER[k * 3] = new float[] {x0, y0, x1, y1, .005f}; LAURIER[k * 3 + 1] = new float[] {x, y, x + .019f, y + .012f, .008f}; LAURIER[k * 3 + 2] = new float[] {x, y, x + .02f, y - .009f, .008f}; } }
	/** Hauteur des lauriers sous le milieu de la plaque. */
	public static final float BAS = -.067f;

	@Override public void dessiner(Etat e, Toile w) {
		float t = e.t; boolean co = bref(e); if (co && t > BREF) return; float fo = co ? .3f : .9f, f1 = fo + (co ? .12f : .25f), nA = co ? .38f : 1.35f, nB = co ? .55f : 2.15f, et = S(nA, nB, t), ff = eclat(e, t); Vector3f na = air(e, t); Matrix4f m = new Matrix4f();
		// la goutte d'or
		float gk = S(fo * .75f, f1, t) * (1 - et); if (gk > .02f) { float a = .1f * gk * (1 + .15f * sin(t * 17) + 1.8f * et), b = .1f * gk * (1 + .15f * sin(t * 17 + 2)); for (int i = 0; i < 2; i++) lueur(w, M.VOXEL, m.translation(na).rotateY(t * 3 + i * .8f).rotateX(i * .8f).scale(a * 1.7f, b * 1.7f, .17f * gk), false, 1, .82f, .38f, 1); }
		float nl = S(fo * .7f, f1, t) * (1 - (co ? S(HC - .1f, HC, t) : S(2.7f, 3.77f, t))); w.image(M.HALO_B, na.x, na.y, na.z + .05f, 1.1f + 1.3f * et, 1.1f, 1, .72f, .29f, .38f * nl); etincelles(w, FONTE, t - fo - .1f, na.x, na.y, na.z, 1, .95f, .7f, 1, .55f, .1f, .03f);
		if (e.nom.isEmpty()) { float h = co ? HC : HL; Vector3f p = V(0, L(na.y, e.coeur + .35f, S(h - .2f, h, t)), L(na.z, Z0, S(h - .2f, h, t))); if (t > nA && t < h) halo(w, p.x, p.y, p.z, .5f, 1, .85f, .5f, 1); }
		else { int n = e.nom.length(); float vif = 0, px = 0;
			for (int i = 0; i < n; i++) { if (e.nom.charAt(i) == ' ') continue; float h = frappe(e, i, n), a = t - h; float x = e.lettres[i]; if (co && i != n / 2) { if (a > 0 && i % 2 == 0) etincelles(w, LETTRE, a, x, e.pente, PZ, 1, .95f, .7f, 1, .55f, .1f, .03f); continue; } if (a < 0) continue; if (co) x = 0; float k = exp(-a * 9);
				if (k > .03f) { rond(w, m.translation(x, e.pente + .03f, PZ - .015f), (.03f + .16f * (1 - k)) * (co ? 2.4f : 1), .014f, 20, 1, .8f, .4f, k); if (k > vif) { vif = k; px = x; } } etincelles(w, LETTRE, a, x, e.pente + .03f, PZ, 1, .95f, .7f, 1, .55f, .1f, .03f); }
			halo(w, px, e.pente, PZ - .05f, .6f, 1, .65f, .23f, .6f * vif);
			// les lauriers se referment sous le nom
			float h = co ? HC : HL, z = cl((t - h + .2f) / .2f), q = z * z * z, k = co ? S(.45f, .65f, t) : S(3.7f, 3.98f, t), ch = z < 1 ? 1 : .1f + .9f * exp(-(t - h) * 2.2f) + .5f * ff; float[] or = c(.91f, .66f, .23f), em = c(.38f * cl(ch), .2f * cl(ch), .02f);
			if (k > .02f) for (int s = -1; s < 2; s += 2) { m.translation(s * .55f * (1 - q), e.pente + BAS + .12f * (1 - q), PZ - .006f - .3f * (1 - q)).rotateZ(s * .9f * (1 - q)).scale(L(1.6f * k, 1, q)); for (float[] l : LAURIER) { float dx = l[2] - l[0], dy = l[3] - l[1], g = (float) Math.hypot(dx, dy); Matrix4f b = new Matrix4f(m).translate(s * (l[0] + l[2]) / 2, (l[1] + l[3]) / 2, 0).rotateZ(s * (float) Math.atan2(dy, dx)).scale(g, l[4], .008f); boite(w, M.VOXEL, b, or[0], or[1], or[2], em[0], em[1], em[2]); } }
			etincelles(w, COUP, t - h, 0, e.pente + BAS, PZ, 1, .95f, .7f, 1, .55f, .1f, .03f); }
		float h = co ? HC + .05f : HL + .1f; if (t > h) { Vector3f a = V(0, e.coeur + .4f, Z0), v = new Vector3f(a).sub(w.oeil).normalize(); float s = S(h, h + .2f, t) * (1 - S(co ? 1.5f : 4.9f, co ? BREF : D, t)); halo(w, a.x + v.x * .75f, a.y + v.y * .75f, a.z + v.z * .75f, 2 + 2.2f * ff, 1, .81f, .44f, (.25f + .5f * ff) * s); etincelles(w, HAUT, t - h, 0, e.coeur + .2f, Z0, 1, .95f, .7f, 1, .55f, .1f, .03f); float a0 = t - h; if (a0 < .8f) choc(e, w, 0, Z0, a0 * 7, 1, .81f, .44f, .8f * (1 - a0 / .8f)); nappe(e, w, 0, Z0 - .6f, 4, 1, .7f, .3f, .5f * ff); }
	}
}
