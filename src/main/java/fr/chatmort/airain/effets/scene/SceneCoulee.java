package fr.chatmort.airain.effets.scene;

import static fr.chatmort.airain.effets.scene.Cite.V;
import static fr.chatmort.airain.effets.scene.Pinceau.*;
import static fr.chatmort.airain.effets.scene.SceneGardien.*;
import static fr.chatmort.airain.effets.scene.SceneJugement.*;
import static fr.chatmort.airain.effets.scene.SceneTrone.ex;
import static fr.chatmort.airain.effets.scene.SceneTrone.fut;
import static fr.chatmort.airain.effets.scene.SceneTrone.halo;

import java.util.Random;

import org.joml.Matrix4f;
import org.joml.Vector3f;

import fr.chatmort.airain.effets.scene.SceneJugement.Etat;
import fr.chatmort.airain.effets.scene.Toile.M;

/**
 * 2.0 : la coulée du haut-fourneau (aperçu validé par Liam le 1er janvier 2027) : on perce le bouchon, le métal remplit un moule en forme
 * d'engrenage, qui se lève, tourne, puis rentre dans la cuve. Origine : au sol, contre le trou de coulée ; le fourneau est vers +z.
 * e.force : sa taille selon la place devant le trou ; 0 = une coulée ordinaire, un simple jet d'une seconde.
 */
public final class SceneCoulee implements Scene {
	/** TB : le bouchon saute ; TG, TE : le moule se remplit ; TQ : la trempe ; TL : il se lève ; TV, TK : il rentre. */
	public static final float D = 10.6f, TB = 2.1f, TG = 2.55f, TE = 4.7f, TQ = 5.1f, TL = 6.1f, TV = 8.3f, TK = 9.15f, BREF = 1.5f;
	private static final float ZM = -3.3f, MO = .1f, RI = .55f; private static final int N = 18;
	private static boolean bref(Etat e) { return e.force < .1f; }
	@Override public float duree() { return D; }
	@Override public float fige() { return 0; }
	@Override public float suit() { return 0; }
	@Override public float voile(Etat e, float t) { return bref(e) ? 0 : .22f * S(0, 1, t) * (1 - S(8.6f, 10, t)); }
	@Override public float secousse(Etat e, float t, float pres, float loin) { return bref(e) ? 0 : pres * Math.max((t < TB ? .03f * S(.3f, 2, t) : 0) + (t > 1.05f && t < 2.05f ? .05f : 0), Math.max(Math.max(.42f * ex(t, TB, 3.2f), .14f * ex(t, TQ, 5)), Math.max(.1f * ex(t, TL, 6), .12f * ex(t, TK, 6)))); }

	private static final float[] FER = c(.235f, .227f, .235f), ACIER = c(.55f, .56f, .6f), EA = c(.35f, .17f, .03f), BOIS = c(.48f, .29f, .125f), EB = c(.16f, .07f, .015f), SABLE = c(.35f, .27f, .2f);
	private static final Eclat[] PERCE = new Eclat[90], JAILLIT = new Eclat[420], TORCHE = new Eclat[260], LEVE = new Eclat[80], RENTRE = new Eclat[70], JET = new Eclat[60]; private static final Bouffee[] VAPEURS = new Bouffee[120]; private static final Motte[] MOTTES = new Motte[40];
	/** Le métal dans le moule : petites cases, {x, z, l'instant où il y arrive (0 à 1), un nombre au hasard}. */
	private static final float[][] CASES;
	private static final float PAS = .05f;
	static {
		Random R = new Random(83);
		for (int i = 0; i < 90; i++) { float a = R.nextFloat() * TAU, v = 1 + R.nextFloat() * 3; PERCE[i] = new Eclat(1.1f + R.nextFloat() * .95f, 0, 0, 0, -.05f, cos(a) * v, sin(a) * v + 1, -2 - R.nextFloat() * 3, -19, .3f + R.nextFloat() * .4f, .035f, 0); }
		for (int i = 0; i < 420; i++) { boolean q = R.nextFloat() < .35f; JAILLIT[i] = new Eclat(TB + R.nextFloat() * (q ? .15f : 2.4f), 0, (R.nextFloat() - .5f) * .2f, 0, -.1f, (R.nextFloat() - .5f) * (q ? 11 : 6), 1.5f + R.nextFloat() * (q ? 7 : 4), -2 - R.nextFloat() * (q ? 9 : 5), -19, .5f + R.nextFloat() * .9f, .05f, 0); }
		for (int i = 0; i < 260; i++) { float a = R.nextFloat() * TAU, v = R.nextFloat() * 2.6f; TORCHE[i] = new Eclat(TB + R.nextFloat() * 2.8f, 0, 0, 0, 0, cos(a) * v, 7 + R.nextFloat() * 7, sin(a) * v, -12, .9f + R.nextFloat(), .055f, 0); }
		for (int i = 0; i < 80; i++) { float a = R.nextFloat() * TAU; LEVE[i] = new Eclat(TL, 0, cos(a) * 1.8f, .2f, ZM + sin(a) * 1.8f, cos(a) * 3, 2 + R.nextFloat() * 4, sin(a) * 3, -19, .7f, .04f, 0); }
		for (int i = 0; i < 70; i++) { float a = R.nextFloat() * TAU; RENTRE[i] = new Eclat(TK, 0, 0, 0, -.1f, cos(a) * 3.5f, sin(a) * 3.5f + 1.5f, -1 - R.nextFloat() * 4, -19, .6f, .045f, 0); }
		for (int i = 0; i < 60; i++) JET[i] = new Eclat(R.nextFloat() * .7f, 0, (R.nextFloat() - .5f) * .2f, 0, -.05f, (R.nextFloat() - .5f) * 3, .6f + R.nextFloat() * 2.2f, -1 - R.nextFloat() * 2.5f, -19, .35f + R.nextFloat() * .5f, .035f, 0);
		for (int i = 0; i < 120; i++) { float a = R.nextFloat() * TAU;
			if (i < 72) { float b = (i % 4 + .5f) / 4 * TAU; VAPEURS[i] = new Bouffee(TQ + R.nextFloat() * .6f, 0, cos(b) * 2.5f, .4f, ZM + sin(b) * 2.5f, -cos(b) * (3 + R.nextFloat() * 3) + (R.nextFloat() - .5f) * 2, .6f + R.nextFloat() * 2, -sin(b) * (3 + R.nextFloat() * 3) + (R.nextFloat() - .5f) * 2, .7f + R.nextFloat() * .6f, 1 + R.nextFloat() * .6f, .94f, .9f, .85f, .55f); }
			else if (i < 96) VAPEURS[i] = new Bouffee(.5f + R.nextFloat() * 1.6f, 1, (R.nextFloat() - .5f) * .6f, 0, 0, R.nextFloat() - .5f, 2.5f + R.nextFloat() * 2, R.nextFloat() - .5f, .9f, 1.3f, .48f, .44f, .41f, .55f);
			else VAPEURS[i] = new Bouffee(.1f + R.nextFloat() * .3f, 0, cos(a) * 2.3f, .1f, ZM + sin(a) * 2.3f, cos(a) * 1.3f, .5f, sin(a) * 1.3f, .6f, .9f, .94f, .9f, .85f, .5f); }
		for (int i = 0; i < 40; i++) { float a = R.nextFloat() * TAU; MOTTES[i] = i < 22 ? new Motte(TB, (R.nextFloat() - .5f) * .3f, .5f, -.1f, (R.nextFloat() - .5f) * 7, 2 + R.nextFloat() * 5, -3 - R.nextFloat() * 6, .08f + R.nextFloat() * .12f, 9, 1.5f, 1) : new Motte(.1f + R.nextFloat() * .25f, cos(a) * 2.3f, .1f, ZM + sin(a) * 2.3f, cos(a) * 1.6f, 2 + R.nextFloat() * 2, sin(a) * 1.6f, .08f + R.nextFloat() * .1f, 9, 1, 1); }
		float rp = N * MO, re = rp + MO * .9f, rb = rp - MO * 1.1f, rt = (RI + rb) / 2, qt = Math.min((rb - RI) * .3f, rt * 2.2f / 6); var l = new java.util.ArrayList<float[]>();
		for (int i = -42; i < 42; i++) for (int j = -42; j < 42; j++) { float x = (i + .5f) * PAS, z = (j + .5f) * PAS, r = (float) Math.sqrt(x * x + z * z), a = (float) Math.atan2(z, x), f = a / TAU * N; f = Math.abs(f - Math.round(f)); if (r < RI || r > re || r > rb && f > L(.27f, .14f, (r - rb) / (re - rb))) continue;
			boolean trou = false; for (int k = 0; k < 6; k++) { float b = (k + .5f) / 6 * TAU; trou |= Math.hypot(x - cos(b) * rt, z - sin(b) * rt) < qt; } if (trou) continue;
			float px = x / 2.1f, py = z / 2.1f, an = Math.abs((float) Math.atan2(px, py)) / PI, rr = (float) Math.sqrt(px * px + py * py); l.add(new float[] {x, z, Math.max(0, 1 - py) * .22f + an * .62f + Math.abs(rr - .62f) * .28f, R.nextFloat()}); }
		CASES = l.toArray(new float[0][]);
	}

	private static float trou(Etat e) { return .5f / e.place; }
	/** Le jet de métal, du trou jusqu'à la rigole. */
	private static void jet(Etat e, Toile w, float t, float ep, float fb, float part, float portee) {
		float y0 = trou(e); Matrix4f m = new Matrix4f(); for (int i = 0; i < 26; i++) { float k = i / 25f, x = k * .52f, s = (.2f + .04f * sin(t * 40 + i * 1.7f) + .08f * fb) * ep * (1 + .3f * k), h = .75f + .25f * sin(t * 25 + i * 2); if (ep < .02f || k > part + .02f) continue;
			m.translation(.03f * sin(t * 30 + i), Math.max(.12f, y0 + .35f * x - 1.63f * x * x * y0 / .5f), -.02f - portee * x).rotateX(.9f * k + .25f * sin(t * 9 + i)).scale(s); lueur(w, M.VOXEL, m, false, 1, .72f + .22f * h, .25f + .4f * h, 1); }
	}
	@Override public void dessiner(Etat e, Toile w) {
		float t = e.t, y0 = trou(e), yg = 5.05f / e.place, zg = 2.5f / e.place; Matrix4f m = new Matrix4f(), b = new Matrix4f(); if (bref(e)) { court(e, w, t, y0); return; }
		float pre = S(0, 2, t), cou = S(TB, TB + .12f, t) * (1 - S(TE - .25f, TE + .15f, t)), fb = ex(t, TB, 2), fk = ex(t, TK, 3), mk = (t > .05f ? back(S(.05f, .55f, t)) : 0) * (1 - S(9.5f, 10.2f, t)), bas = -.3f * (1 - mk), sg = haut(e, 0, ZM);
		nappe(e, w, 0, ZM * .5f, 11, 1, .6f, .25f, .2f * pre + .45f * cou + .3f * fb + .25f * S(TG, TE, t) * (1 - S(TQ, TQ + 1, t)));
		for (int s = -1; s < 2; s += 2) halo(w, s * 3 / e.place, 1.5f / e.place, zg, .7f + 1.1f * pre * (1 - .7f * S(TE, TE + 2, t)) + .15f * sin(t * 31), 1, .85f, .63f, .8f * pre * (1 - S(9, D, t)));
		// le moule de sable, sa rigole, le sceau autour
		SceneTrone.sceauEn(e, w, 0, ZM, 2.9f, mk, .3f + t * .2f, .9f * Math.min(1, mk), -.12f + .22f * cou + .3f * ex(t, TQ, 3));
		if (mk > .01f) { b.translation(0, sg + bas, ZM); tourner(w, M.VOXEL, m.set(b).rotateX(-PI / 2), 40, SABLE, c(.05f, .03f, .02f), 2.35f, 0, 2.25f, .16f, 0, .16f); tourner(w, M.AIRAIN, m.set(b).rotateX(-PI / 2), 40, LAITON, EA, 2.39f, .07f, 2.39f, .25f, 2.21f, .25f, 2.21f, .07f); for (int s = -1; s < 2; s += 2) bloc(w, M.VOXEL, b, .1f, .16f, 1.25f, s * .24f, .1f, 2.65f, FER, c(.03f, .02f, .02f)); }
		if (mk > .5f) for (int i = -14; i < 14; i++) for (int j = -14; j < 14; j++) { float x = (i + .5f) * .16f, z = (j + .5f) * .16f; if (x * x + z * z > 4.7f) continue; float g = .68f + .5f * hs(i * 3.7f + j * 11.3f); for (int k = 0; k < 4; k++) w.s(M.VOXEL, x + (k == 1 || k == 2 ? .08f : -.08f), sg + bas + .178f, ZM + z + (k > 1 ? .08f : -.08f), 0, 0, (.1f + .32f * e.jour) * g, (.07f + .24f * e.jour) * g, (.05f + .18f * e.jour) * g, 1); }   // le grain du sable
		perceuse(e, w, t, y0);
		jet(e, w, t, cou, fb, S(TB, TB + .16f, t), 2.1f);
		float rk = S(TB + .1f, TB + .4f, t); if (rk > .01f && t < TQ + 1) { float q = 1 - S(TE, TQ + .8f, t); lueur(w, M.VOXEL, m.translation(0, sg + .13f, -.05f - .7f * rk).scale(.36f, .05f, 1.4f * rk), false, .25f + .75f * q, .13f + .55f * q, .05f + .15f * q, 1); }
		halo(w, 0, y0, -.1f, 1.2f * pre + 3.6f * cou + 4 * fb + 4 * fk, 1, .69f, .31f, cl(.4f * pre + .7f * cou + fk) * (1 - S(9.5f, D, t)));
		// le métal gagne le moule, blanc puis orange puis airain
		if (t > TG && t < TL + .02f) { float f = (.08f + .98f * (float) Math.pow(cl((t - TG) / (TE - TG)), .85)) * 1.25f, tt = (float) Math.floor(t * 12) / 12, h = 1 - .8f * S(TQ, TQ + .7f, t), ch = .9f * ex(t, TE, 2) + .2f * cou - .6f * S(TQ, TQ + .3f, t), y = sg + .19f;
			for (float[] c : CASES) { float k = f - c[2]; if (k < 0) continue; float q = .25f * hs(c[3] * 91 + tt * 3) + .2f * hs((float) Math.floor(c[0] * 6) * 7 + (float) Math.floor(c[1] * 6) * 13 + tt), x = exp(-k * 16), v = cl(.35f + q + x + .4f * ch), g = .7f + q, r0 = L(.62f * g, 1.15f, h) + x * h, r1 = L(.4f * g, L(.36f, .9f, v) * 1.15f, h) + .8f * x * h, r2 = L(.16f * g, L(.04f, .55f, v) * 1.15f, h) + .4f * x * h;
				for (int i = 0; i < 4; i++) w.s(M.VOXEL, c[0] + (i == 1 || i == 2 ? PAS / 2 : -PAS / 2), y, ZM + c[1] + (i > 1 ? PAS / 2 : -PAS / 2), 0, 0, Math.min(1, r0), Math.min(1, r1), Math.min(1, r2), 1); }
			float o = S(TG, TE, t) * (1 - S(TQ, TQ + .9f, t)); nappe(e, w, 0, ZM, 6.4f, 1, .54f, .16f, .6f * o); halo(w, 0, sg + .9f, ZM, 4.6f * o + 2.5f * ex(t, TE, 3), 1, .54f, .16f, .35f * o); }
		float fi = .7f * S(TG, TE, t) * (1 - S(TQ, 10, t)), fr = 1.1f * cl((t - TG) / (TE - TG)); if (fi > .01f) tapis(e, w, M.FISSURES_OR, 0, ZM, 2.9f * 1.25f, 0, .05f, 1, 1, 1, d -> fi * (1 - S(fr - .12f, fr, d)));
		engrenage(e, w, t, y0, sg);
		// la torche du gueulard
		float fh = (.25f * pre + cou + .5f * fb) * (1 - S(9, 10, t)); if (fh > .02f) for (int i = 0; i < 2; i++) tube(w, m.translation(0, yg, zg).rotateY(t * (i == 0 ? -1 : 1.4f)).scale(.8f + .25f * sin(t * 19 + i), Math.max(.01f, fh * (.85f + .15f * sin(t * 27 + i * 2))), .8f + .25f * cos(t * 21 + i)), i == 0 ? .75f : .4f, i == 0 ? .3f : .18f, i == 0 ? 5 : 3.6f, 3, 1, i == 0 ? .48f : .85f, i == 0 ? .1f : .56f, cl(.35f + fh));
		halo(w, 0, yg + .4f, zg, 2 * pre * (1 - S(TE, TE + 1.5f, t)) + 6 * cou, 1, .6f, .23f, .7f * Math.max(pre * .5f, cou));
		etincelles(w, PERCE, t, 0, y0, 0, 1, .95f, .7f, 1, .5f, .1f, .05f); etincelles(w, JAILLIT, t, 0, y0, 0, 1, .92f, .55f, 1, .42f, .06f, .07f); etincelles(w, TORCHE, t, 0, yg, zg, 1, .88f, .5f, 1, .4f, .06f, .08f); etincelles(w, LEVE, t, 0, 0, 0, 1, .9f, .55f, 1, .45f, .1f, .05f); etincelles(w, RENTRE, t, 0, y0, 0, 1, .9f, .55f, 1, .45f, .1f, .05f);
		for (Motte d : MOTTES) if (motte(d, t, 0, haut(e, d.x(), d.z()), 0, m)) terre(e, w, m, sol(e, d.x(), d.z()), 0, 0, 0, 0);
		onde(e, w, t - TB, -.6f, 11); onde(e, w, t - TQ, ZM, 12); onde(e, w, t - TK, -.4f, 9);
		for (Bouffee d : VAPEURS) if (d.lien() == 1) bouffee(w, d, t, 0, yg + .1f, zg); else bouffee(w, d, t, 0, sg, 0);
	}
	private static void onde(Etat e, Toile w, float a, float z, float v) { if (a > 0 && a < .8f) choc(e, w, 0, z, a * v, 1, .78f, .45f, 1 - a / .8f); }

	private static void perceuse(Etat e, Toile w, float t, float y0) {
		float em = S(.45f, .8f, t) * (1 - S(2.25f, 2.6f, t)), z = L(L(.1f, 1.05f, S(.8f, 1.05f, t)), 1.42f, S(1.1f, 2.05f, t)) - (t > 2.07f ? 2.4f * out((t - 2.07f) / .35f) : 0) - 3.5f, tr = t * (t > .9f ? 26 : 8); if (em < .01f) return;
		Matrix4f d = new Matrix4f().translate(t > 1.05f && t < 2.07f ? .02f * sin(t * 97) : 0, y0 + .02f - 1.5f * (1 - em), z), m = new Matrix4f();
		bloc(w, M.AIRAIN, d, .72f, .6f, .9f, 0, 0, -.5f, LAITON, EA); bloc(w, M.VOXEL, d, .8f, .12f, 1.1f, 0, -.34f, -.5f, BOIS, EB); bloc(w, M.VOXEL, d, .5f, .2f, .6f, 0, .38f, -.5f, BOIS, EB);
		float ch = .3f + .4f * S(1.1f, 2, t); rouage(w, m.set(d).translate(0, 0, .02f).rotateZ(t * 9), 20, .032f, .42f, .12f, 5, ch, 1); rouage(w, m.set(d).translate(.52f, .52f, .02f).rotateZ(-t * 18), 10, .032f, .12f, .12f, 0, .2f, 1);
		tourner(w, M.VOXEL, m.set(d).rotateZ(tr), 8, ACIER, c(.1f, .1f, .12f), .1f, 0, .1f, 1.5f); m.set(d).translate(0, 0, 1.5f).rotateZ(tr); tourner(w, M.VOXEL, m, 8, ACIER, c(.1f, .1f, .12f), 0, -.15f, .26f, -.15f, .02f, .55f);
		for (int i = 0; i < 9; i++) { float r = .27f * (1 - i / 10f); bloc(w, M.VOXEL, m, .09f, .09f, .16f, cos(i * 1.1f) * r, sin(i * 1.1f) * r, -.12f + i * .075f, BOIS, EB); }
		Matrix4f r = new Matrix4f(); for (int i = 0; i < 4; i++) rouage(w, r.set(d).translate(i % 2 == 1 ? .42f : -.5f, -.42f, i < 2 ? -.15f : -.85f).rotateY(PI / 2).rotateZ(-z * 5), 10, .022f, .08f, .1f, 0, .1f, 1);
		for (int s = -1; s < 2; s += 2) bloc(w, M.VOXEL, r.translation(s * .36f, haut(e, 0, -2.5f) + .22f - .3f * (1 - em), -2.5f), .08f, .07f, 4.2f, 0, 0, 0, ACIER, c(.1f, .1f, .12f));
	}
	private static final float RE = 1.52f;
	/** Le corps de l'engrenage coulé, percé des six mêmes trous ronds que le moule. */
	private static void voile(Toile w, Matrix4f m, float ep, float k) {
		float rb = N * MO - MO * 1.1f, rt = (RI + rb) / 2, qt = Math.min((rb - RI) * .3f, rt * 2.2f / 6), da = (float) Math.asin(qt / rt), r = .26f + .62f * k, g = .13f + .29f * k, b = .03f + .06f * k; Vector3f[] p = {V(0, 0, 0), V(0, 0, 0), V(0, 0, 0), V(0, 0, 0)}; float[] a = new float[17], h0 = new float[17], h1 = new float[17];
		for (int q = 0; q < 6; q++) { float c = (q + .5f) / 6 * TAU;
			for (int i = 0; i < 17; i++) { float d = i < 2 ? L(-PI / 6, -da, i / 2f) : i > 14 ? L(da, PI / 6, (i - 14) / 2f) : -da * cos((i - 2) / 12f * PI), x = qt * qt - rt * rt * sin(d) * sin(d), y = x > 0 ? (float) Math.sqrt(x) : 0; a[i] = c + d; h0[i] = rt * cos(d) - y; h1[i] = rt * cos(d) + y; }
			for (int i = 0; i < 16; i++) { for (int f = 0; f < 2; f++) { pan(w, m, p, a[i], a[i + 1], RI, RI, h0[i + 1], h0[i], f == 0 ? ep : 0, f, r, g, b); pan(w, m, p, a[i], a[i + 1], h1[i], h1[i + 1], RE + .01f, RE + .01f, f == 0 ? ep : 0, f, r, g, b); }
				flanc(w, m, p, a[i], RI, a[i + 1], RI, ep, true, false, r, g, b); if (i > 1 && i < 14) { flanc(w, m, p, a[i], h1[i], a[i + 1], h1[i + 1], ep, true, false, r, g, b); flanc(w, m, p, a[i], h0[i], a[i + 1], h0[i + 1], ep, false, false, r, g, b); } } }
	}
	private static void pan(Toile w, Matrix4f m, Vector3f[] p, float a0, float a1, float r0, float r1, float r2, float r3, float z, int f, float r, float g, float b) {
		float[] x = {cos(a0) * r0, sin(a0) * r0, cos(a1) * r1, sin(a1) * r1, cos(a1) * r2, sin(a1) * r2, cos(a0) * r3, sin(a0) * r3}; for (int i = 0; i < 4; i++) m.transformPosition(x[i * 2], x[i * 2 + 1], z, p[i]); face(w, m, p, 0, 0, f == 0 ? 1 : -1, false, r, g, b, x, 1);
	}
	/** L'engrenage se lève, tourne avec deux pignons, puis roule vers le trou et fond. */
	private static void engrenage(Etat e, Toile w, float t, float y0, float sg) {
		if (t <= TL) return; float le = S(TL, TL + .7f, t), v = S(TV, TK, t), y = sg + L(.2f, 2.35f, back(le) * .96f + .04f * le), ro = (float) Math.pow(t - TL, 1.5) * 1.25f, yy = L(y, y0, v * v), zz = L(ZM, -.1f, v * v); Matrix4f m = new Matrix4f();
		if (t < TK) { rouage(w, m.translation(0, yy, zz).rotateX(L(-PI / 2, 0, le)).rotateZ(ro).scale(Math.max(.01f, 1 - .93f * (float) Math.pow(v, 1.6))), N, MO, RE, .3f, 0, 1.3f * ex(t, TL, .5f) + 1.3f * S(.15f, .8f, v), 1); voile(w, m, .3f, 1.3f * ex(t, TL, .5f) + 1.3f * S(.15f, .8f, v)); halo(w, 0, yy, zz, 5.4f * (1 - v), 1, .6f, .22f, .35f * ex(t, TL, .35f)); }
		for (int s = -1; s < 2; s += 2) { float a = (t > 7 + .12f * (s + 1) ? back((t - 7 - .12f * (s + 1)) / .35f) : 0) * (1 - S(TV - .15f, TV + .15f, t)), d = (N + 9) * MO; if (a > .01f) rouage(w, m.translation(s * d * cos(.32f), sg + 2.35f + d * sin(.32f), ZM + .02f).rotateZ(-2 * ro + (s > 0 ? PI / 18 + .96f : PI / 18 - .96f)).scale(a), 9, MO, .28f, .22f, 0, .2f, 1); }
		if (v > .5f && t < TK + .2f) halo(w, 0, yy, zz - .1f, 1.6f * S(.5f, 1, v), 1, .85f, .56f, 1);
	}
	/** Une coulée ordinaire : le métal jaillit une seconde, le temps que la cuve se remplisse. */
	private static void court(Etat e, Toile w, float t, float y0) {
		if (t > BREF) return; float k = S(0, .1f, t) * (1 - S(.75f, 1.05f, t)); jet(e, w, t, k * .85f, 0, S(0, .15f, t), 1.5f); halo(w, 0, y0, -.15f, 2.6f * k, 1, .69f, .31f, .75f * k); nappe(e, w, 0, -.8f, 4, 1, .6f, .25f, .5f * k); etincelles(w, JET, t, 0, y0, 0, 1, .92f, .55f, 1, .42f, .06f, .06f); float a = t; if (a < .6f) choc(e, w, 0, -.6f, a * 5, 1, .78f, .45f, .6f * (1 - a / .6f));
	}
}
