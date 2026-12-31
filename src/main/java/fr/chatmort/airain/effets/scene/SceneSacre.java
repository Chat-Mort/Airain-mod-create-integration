package fr.chatmort.airain.effets.scene;

import static fr.chatmort.airain.effets.scene.Pinceau.*;
import static fr.chatmort.airain.effets.scene.SceneGardien.*;
import static fr.chatmort.airain.effets.scene.SceneJugement.*;

import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import fr.chatmort.airain.effets.scene.SceneGardien.Bouffee;
import fr.chatmort.airain.effets.scene.SceneGardien.Corps;
import fr.chatmort.airain.effets.scene.SceneGardien.Jeu;
import fr.chatmort.airain.effets.scene.SceneGardien.Motte;
import fr.chatmort.airain.effets.scene.SceneGardien.Pose;
import fr.chatmort.airain.effets.scene.SceneGardien.Texel;
import fr.chatmort.airain.effets.scene.SceneJugement.Etat;
import fr.chatmort.airain.effets.scene.Toile.M;

/**
 * 2.0 : les deux promotions d'un gardien, d'après l'aperçu validé par Liam le 31 décembre 2026. L'Empire l'adoube avec une épée géante ;
 * l'Écho le soulève au-dessus d'une eau noire et les âmes lui donnent un cœur. Le gardien est à l'origine, tourné vers +z, face à celui qui le promeut.
 */
public final class SceneSacre {
	private SceneSacre() {}
	/** Capitaine : épaule droite, épaule gauche, couronne, cape, il se relève. */
	public static final float T1 = 2.95f, T2 = 4.05f, T3 = 5.05f, T_CAPE = 6.05f, T_LEVE = 7.2f, D_CAPITAINE = 11;
	/** Écho : le bloc s'ouvre, quatre cristaux, les âmes, les cercles se referment, il retombe. */
	public static final float T_OUVRE = 1.5f, T_AMES = 5.1f, T_RETOMBE = 8.2f, D_ECHO = 11.4f;
	public static final float[] NOTES = {3, 3.45f, 3.9f, 4.35f}, FERME = {6.9f, 7.1f, 7.3f, 7.5f};

	private static float decal(float x, float y, float z) { return .07f * sin(x * 19 + z * 13) + .05f * sin(y * 23 + x * 7); }
	private static Vector3f centre(Texel x) { float[] p = x.p(); return new Vector3f((p[0] + p[6]) / 2, (p[1] + p[7]) / 2, (p[2] + p[8]) / 2); }
	/** Distance signée d'un pixel au front de la nouvelle peau : positive = encore l'ancienne. */
	private static float front(int genre, float t, Corps c, Texel x, Vector3f coeur) {
		Vector3f q = centre(x); c.m[x.piece()].transformPosition(q); float d = decal(q.x, q.y, q.z);
		return genre == Scene.CAPITAINE ? L(2.7f, -.4f, S(T3, T3 + 1, t)) - (q.y + d) : q.distance(coeur) + d - S(5.7f, 7, t) * 3;
	}
	private static Jeu dernier; private static Corps corpsDernier; private static Vector3f coeurDernier;
	static boolean nouvelle(Jeu j, Texel x, float[] ecart) {
		if (j != dernier) { dernier = j; corpsDernier = SceneGardien.corps(j.e(), j.pose()); coeurDernier = corpsDernier.pt(CO, 0, 3.5f, -6); }
		float d = front(j.genre(), j.t(), corpsDernier, x, coeurDernier); ecart[0] = d; return d < 0;
	}
	/** Le bord brûlant de la nouvelle peau, pixel par pixel, posé juste au-dessus du modèle. */
	private static void bord(Toile w, int genre, float t, Corps c, float r, float g, float b) {
		Vector3f coeur = c.pt(CO, 0, 3.5f, -6), q = new Vector3f(), n = new Vector3f();
		for (Texel x : texels()) { float d = front(genre, t, c, x, coeur), k = 1.6f * exp(-Math.abs(d) * 9) * (d > 0 ? .5f : 1); if (k < .06f) continue; Matrix4f m = c.m[x.piece()]; n.set(x.nx(), x.ny(), x.nz()).mul(.12f); float[] p = x.p();
			for (int i = 0; i < 4; i++) { m.transformPosition(p[i * 3] + n.x, p[i * 3 + 1] + n.y, p[i * 3 + 2] + n.z, q); w.s(M.LUM, q.x, q.y, q.z, 0, 0, Math.min(1, r * k), Math.min(1, g * k), Math.min(1, b * k), 1); } }
	}
	static float[] piece(int genre, float t, String n) {
		if (genre == Scene.CAPITAINE) {
			if (n.equals("cap_corps")) { float a = t - T_CAPE - .95f, k = exp(-Math.max(0, a) * 3); return new float[] {a > 0 ? 1 : 0, 0, 1, .9f * k, .4f * k, .1f * k}; }
			float h = n.equals("cap_brasD") ? T1 : n.equals("cap_brasG") ? T2 : T3, k = t > h ? back((t - h) / .3f) : 0, f = exp(-Math.max(0, t - h) * 2.5f); return new float[] {k > .01f ? 1 : 0, h == T3 ? 0 : -14 * (1 - k), 1, 1.1f * f, .7f * f, .25f * f};
		}
		if (genre != Scene.ECHO) return null;
		float h = n.contains("brasD") ? NOTES[2] + .45f : n.contains("brasG") ? NOTES[3] + .45f : NOTES[0] + .55f, k = back((t - h) / .4f), f = exp(-Math.max(0, t - h) * 2); return new float[] {t > h ? 1 : 0, n.contains("corps") ? 0 : -4 * (1 - k), Math.max(.01f, k), .5f * f, .4f * f, .9f * f};
	}
	/** Ce que ressent un gardien voisin : le poing levé et la lueur de la Force, ou les fissures qui se referment. */
	static Pose voisin(int genre, float t, int i) {
		Pose p = new Pose(); p.tient = 0;
		if (genre == Scene.CAPITAINE) { float k = S(8.3f + i % 4 * .12f, 8.7f + i % 4 * .12f, t) * (1 - S(10.3f, 11, t)), l = onde(t); p.tient = k; Pose.p(p.te, .1f - .2f * k, 0, 0); Pose.p(p.bd, -2.7f, 0, .1f); Pose.p(p.bg, 0, 0, -.08f); p.lueur(.25f * k + .1f * l, .13f * k + .05f * l, .02f * k); }
		else { float k = S(8.75f, 9, t) * (1 - S(10.2f, 11, t)); p.lueur(.1f * k, .12f * k, .35f * k); }
		return p;
	}
	private static float onde(float t) { return t > T_LEVE + .45f ? exp(-(t - T_LEVE - .45f) * 2.4f) : 0; }
	private static float apres(float t, float h, float d) { return t > h ? exp(-(t - h) * d) : 0; }
	/** Des filets de force ou d'âme qui vont de A à B. */
	private static void filets(Toile w, Vector3f A, Vector3f B, float avance, float t, float haut, float am, float fr, float fo, float op, float r, float g, float b) {
		Vector3f p = new Vector3f(), q = new Vector3f(); for (int s = 0; s < 3; s++) for (int j = 0; j <= 22; j++) { float k = j / 22f; if (k > avance) break; A.lerp(B, k, q); q.y += haut * sin(k * PI) + am * sin(k * fr - t * 10 + s * 2.1f); q.z += am * cos(k * fr - t * 10 + s * 2.1f); float o = op * (.5f + .5f * sin(k * fo - t * 16)); if (j > 0) seg(w, p, q, .07f, .07f, r, g, b, o, o); p.set(q); }
	}
	private static Corps voisin(Etat e, int i) { Pose p = new Pose(); return new Corps(e.voisins[i].x, e.voisins[i].y, e.voisins[i].z, i < e.caps.length ? e.caps[i] : 0, 1, p); }

	// ============================================================ LE CAPITAINE
	static final class Capitaine implements Scene {
		private static final float TC = T_CAPE, TL = T_LEVE;
		private static final Eclat[] ES = new Eclat[420]; private static final float[][] GO = new float[26][3], PET = new float[60][5]; private static final Bouffee[] VP = new Bouffee[30];
		static {
			for (int i = 0; i < ES.length; i++) { float a = al() * TAU; if (i < 270) { int j = i < 70 ? 0 : i < 140 ? 1 : 2; float b = al() * PI - .6f; ES[i] = new Eclat(j == 0 ? T1 : j == 1 ? T2 : T3, 0, j == 0 ? -.75f : j == 1 ? .75f : 0, j < 2 ? 1.75f : 2.35f, 0, cos(a) * cos(b) * 6, 2 + sin(b) * 6, sin(a) * cos(b) * 6, -19, .4f + al() * .8f, .035f, 0); }
				else ES[i] = new Eclat(TL + .5f, 0, cos(a) * .6f, .1f, sin(a) * .6f, cos(a) * (4 + al() * 7), 2 + al() * 8, sin(a) * (4 + al() * 7), -19, .6f + al() * .9f, .035f, 0); }
			for (float[] d : GO) { d[0] = .9f + al(); d[1] = al() * TAU; d[2] = al() * .5f; }
			for (float[] d : PET) { d[0] = al() * TAU; d[1] = 1 + al() * 6; d[2] = al() * 9; d[3] = .5f + al() * .9f; d[4] = al() * 6; }
			for (int i = 0; i < VP.length; i++) { float a = al() * TAU; VP[i] = new Bouffee(TL + .45f + al() * .1f, 0, cos(a) * .8f, .2f, sin(a) * .8f, cos(a) * 6, .6f, sin(a) * 6, .9f + al(), 1 + al() * .6f, .85f, .72f, .53f, .45f); }
		}
		@Override public float duree() { return D_CAPITAINE; }
		@Override public float fige() { return 0; }
		@Override public float suit() { return D_CAPITAINE; }
		@Override public float voile(float t) { return .45f * S(.4f, 1.4f, t) * (1 - .6f * S(TL, TL + .6f, t)) * (1 - S(9.5f, 11, t)); }
		@Override public float secousse(float t) { return coups(t, new float[] {T1, .12f, 7}, new float[] {T2, .12f, 7}, new float[] {T3, .26f, 5}, new float[] {TL + .45f, .34f, 4}); }

		static Pose pose(float t, Pose p) {
			float y1 = apres(t, T1, 4) + apres(t, T2, 4), y3 = apres(t, T3, 2.6f), yL = onde(t), gn = S(1.3f, 2.1f, t) * (1 - S(TL - .1f, TL + .5f, t)), po = S(8, 8.35f, t) * (1 - S(10.2f, 10.9f, t));
			p.echelle = 1 + .2f * back((t - TL - .1f) / .5f); p.y = -.42f * gn; p.rx = .06f * gn;
			Pose.p(p.te, .5f * gn - .15f * po, 0, 0); Pose.p(p.bd, -.45f * gn - 2.75f * po, 0, .1f * gn); Pose.p(p.bg, .25f * gn, 0, -.12f * gn); Pose.p(p.jd, -1.15f * gn, 0, 0); Pose.p(p.jg, .95f * gn, 0, 0);
			p.lueur(.12f * S(1, 2, t) * (1 - S(10, 11, t)) + .3f * y1 + .3f * y3 + .2f * yL, .06f * S(1, 2, t) * (1 - S(10, 11, t)) + .16f * y1 + .18f * y3 + .13f * yL, .02f * S(1, 2, t) * (1 - S(10, 11, t)) + .05f * y3); p.tient = S(0, .3f, t) * (1 - S(10.4f, 11, t)); return p;
		}
		// l'épée du sacre : instant, place de la garde, direction de la pointe
		private static final float[][] CK = {{1.3f, 0, 5.4f, 0, 0, -1, 0}, {2.2f, 0, 5, 1.2f, .3f, -1, 0}, {2.65f, -3.6f, 3.6f, 1.2f, .75f, -.3f, -.25f}, {T1, -3.5f, 1.95f, .9f, 1, 0, -.22f}, {3.2f, -3.6f, 2.5f, .9f, 1, .15f, -.22f}, {3.62f, 0, 5.2f, 2.6f, 0, .9f, -.5f}, {3.85f, 3.6f, 3.2f, 1.2f, -.9f, -.2f, -.25f}, {T2, 3.5f, 1.95f, .9f, -1, 0, -.22f},
			{4.3f, 3.6f, 2.5f, .9f, -1, .15f, -.22f}, {4.75f, 0, 8.2f, .6f, 0, -1, -.04f}, {T3, 0, 7.05f, .12f, 0, -1, -.02f}, {5.5f, 0, 7.2f, .1f, 0, -1, -.02f}, {5.95f, 0, 5.6f, -1.1f, 0, -1, 0}, {9, 0, 5.6f, -1.1f, 0, -1, 0}};
		/** Place de la garde (o) et direction (d) ; sous un plafond l'épée raccourcit, mais sa pointe touche au même endroit. */
		private static void epee(float t, float l, Vector3f o, Vector3f d) {
			int i = 0; while (i < CK.length - 1 && t >= CK[i + 1][0]) i++; float[] a = CK[i], b = CK[Math.min(i + 1, CK.length - 1)]; float k = a == b ? 0 : (t - a[0]) / (b[0] - a[0]); k = b[0] == T1 || b[0] == T2 || b[0] == T3 ? k * k * k : S(0, 1, k);
			o.set(L(a[1], b[1], k), L(a[2], b[2], k), L(a[3], b[3], k)); d.set(L(a[4], b[4], k), L(a[5], b[5], k), L(a[6], b[6], k)).normalize(); o.fma(4.9f * (1 - l), d);
		}
		@Override public void dessiner(Etat e, Toile w) {
			float t = e.t, y1 = apres(t, T1, 4), y2 = apres(t, T2, 4), y3 = apres(t, T3, 2.6f), yL = onde(t), gn = S(1.3f, 2.1f, t) * (1 - S(TL - .1f, TL + .5f, t)), fr = Math.max(Math.max(y1, y2), Math.max(y3, yL)), sol = haut(e, 0, 0), fin = 1 - S(10.4f, 11, t), l = cl((e.libre - 2.6f) / 5.6f, .4f, 1);
			Pose p = pose(t, new Pose()); Corps c = corps(e, p); Vector3f o = new Vector3f(), d = new Vector3f(), q = new Vector3f(), r = new Vector3f(); Matrix4f m = new Matrix4f(); float deb = S(0, .3f, t);
			regard(w, c, p.echelle, .95f * (1 - .6f * gn) * fin * deb, 5 + 7 * yL, SceneGardien.c(1, .78f, .38f), (.45f + .4f * yL) * fin * deb, 20 + 20 * yL, BRAISE);
			if (t > T3 && t < T3 + 1.05f) bord(w, Scene.CAPITAINE, t, c, 1, .71f, .24f);
			// la plaque quitte les mains, monte et fond
			Vector3f j = new Vector3f(e.lanceur); float dist = Math.max(.1f, (float) Math.hypot(j.x, j.z)); Vector3f m0 = new Vector3f(j.x * (1 - .8f / dist), j.y + 1.35f, j.z * (1 - .8f / dist)); float k0 = S(.45f, 1.1f, t), yp = Math.min(5.2f, e.libre - .8f); m0.lerp(q.set(0, yp, 0), k0, o);
			if (t < 1.25f) { float s = 1 + .6f * k0 - S(1, 1.25f, t); m.translation(o).rotateX(t * 2).rotateY(t * 4 * k0).scale(s); var v = e.objet == null ? null : e.objet.apply("airain:imperial_plate"); if (v != null && v.n > 1) objet(w, v, m, .6f * v.px / 32, 1.4f, .3f * k0, .22f * k0, .08f * k0); else bloc(w, M.VOXEL, m, .42f, .42f, .07f, 0, 0, 0, SceneGardien.c(.95f, .9f, .77f), SceneGardien.c(.54f, .39f, .13f)); }
			float lp = .8f + 2.4f * k0; w.image(M.HALO_B, o.x, o.y, o.z, lp, lp, 1, .85f, .56f, S(0, .4f, t) * (1 - S(1.5f, 2, t)));
			float q0 = S(1, 1.3f, t) * (1 - S(1.35f, 1.8f, t)); if (q0 > .01f) { float[] pr = new float[18]; for (int i = 0; i < 9; i++) { float a = i / 8f * PI - PI / 2; pr[i * 2] = cos(a); pr[i * 2 + 1] = sin(a); } float h = .45f * q0 * (1 + .1f * sin(t * 20)); tourner(w, M.VOXEL, m.translation(0, yp, 0).rotateX(-PI / 2).scale(h, h, .45f * q0 * (1 + 2.2f * S(1.3f, 1.7f, t))), 18, ZERO, SceneGardien.c(1, .82f, .44f), pr); }
			for (float[] g : GO) { float a = t - g[0]; if (a > 0 && a < .7f) { q.set(cos(g[1]) * g[2], yp - .1f - 7 * a * a, sin(g[1]) * g[2]); r.set(q).add(0, .1f + a * .7f, 0); w.ruban(q, r, .06f, .01f, 1 - a, .85f * (1 - a), .5f * (1 - a), 0, 0, 0); } }
			// l'épée du sacre
			epee(t, l, o, d); float fo = S(1.35f, 2.1f, t), di = S(TC, TC + .6f, t);
			if (t > 1.35f && di < 1) { m.translation(o).rotate(new Quaternionf().rotationTo(0, 1, 0, d.x, d.y, d.z)).scale((.3f + .7f * fo) * (.5f + .5f * l), fo * l, .3f + .7f * fo); float cf = 1 - S(1.4f, 2.5f, t), y = y1 + y2 + y3; w.op = 1 - di; float[] eo = SceneGardien.c(.48f, .27f, .06f);
				decoupe(w, m, .1f, SceneGardien.c(.8f, .73f, .6f), SceneGardien.c(.2f + .9f * cf + .45f * y, .14f + .5f * cf + .3f * y, .05f + .2f * cf), .34f, 0, .4f, 3.9f, 0, 4.9f, -.4f, 3.9f, -.34f, 0); bloc(w, M.VOXEL, m, .14f, 3.7f, .24f, 0, 1.95f, 0, ZERO, SceneGardien.c(1, .89f, .63f));
				bloc(w, M.AIRAIN, m, 2.1f, .24f, .32f, 0, -.1f, 0, LAITON, eo); for (int s = -1; s < 2; s += 2) bloc(w, M.AIRAIN, m, .3f, .5f, .36f, s * 1.02f, -.02f, 0, LAITON, eo); bloc(w, M.VOXEL, m, .2f, 1.15f, .2f, 0, -.8f, 0, SceneGardien.c(.42f, .09f, .09f), SceneGardien.c(.16f, .02f, .02f));
				rouage(w, new Matrix4f(m).translate(0, -.1f, -.15f).rotateZ(t * 3), 14, .034f, .2f, .3f, 0, .2f, 1 - di); rouage(w, new Matrix4f(m).translate(0, -1.5f, -.12f), 10, .028f, .1f, .24f, 0, .2f, 1 - di); w.op = 1;
				for (int i = 0; i < 2; i++) { q.set(o).fma((i == 0 ? .8f : 3.4f) * fo * l, d); w.image(M.HALO_B, q.x, q.y, q.z, i == 0 ? 5 : 4.5f, i == 0 ? 5 : 4.5f, 1, .81f, .44f, .38f * fo * (1 - di)); } }
			if (t > 2.3f && t < 5.05f) { Vector3f a = new Vector3f(), b = new Vector3f(); trainee(w, (u, z) -> { epee(u, l, a, b); z.set(a).fma(4.6f * l, b); }, t - .22f, t, 18, .5f, 1, .75f, .35f, .7f); }
			// l'épée se défait en étoffe : la cape
			float u = t - TC; if (u > 0 && t < TC + .98f) cape(w, u, l);
			// sceau, cadran, anneaux
			sceau(e, w, 3.6f, out((t - 1.2f) / .7f) * (1 + .25f * S(TL + .4f, TL + .9f, t)), t * .5f + (y1 + y2) * .15f, 1 - S(9.6f, 10.8f, t), -.1f + .8f * fr);
			float ray = S(1.3f, 2.4f, t) * 1.2f, oc = .85f * (1 - S(9.4f, 10.6f, t)) * (.7f + .6f * fr); if (oc > .01f) tapis(e, w, M.CADRAN_SOL, 0, 0, 3.5f, -t * .15f, .06f, 1, 1, 1, z -> oc * (1 - S(ray - .12f, ray, z)));
			float[] ho = {T1, T2, T3, T3 + .14f, TL + .45f, TL + .6f}; for (int i = 0; i < 6; i++) { float a = t - ho[i], v = i > 3 ? 1.2f : .8f; if (a > 0 && a < v) choc(e, w, 0, 0, a * (i > 3 ? 26 : 13), 1, .82f, .48f, 1 - a / v); }
			nappe(e, w, 0, 0, 16, 1, .66f, .25f, .22f * S(1, 2, t) * (1 - S(9.5f, 11, t)) + .35f * fr);
			float kc = Math.max(S(T3 - .25f, T3, t) * (1 - S(T3 + .1f, T3 + .55f, t)), S(TL + .4f, TL + .5f, t) * (1 - S(TL + 1, TL + 2, t))); if (kc > .01f) tube(w, m.translation(0, sol, 0).scale(.3f + .5f * kc, 1, .3f + .5f * kc), 1.5f, 1.9f, 16, 6, 1, .81f, .5f, .5f * kc);
			float lf = (t > T3 ? 10 : 5) * fr; w.image(M.HALO_B, t > T1 && t < T3 ? t < T2 ? -.8f : .8f : 0, t > TL + .4f ? 1.8f : t > T3 ? 2.6f : 1.8f, .4f, lf, lf, 1, .94f, .78f, fr);
			// la roue d'or derrière lui et ses rayons
			float ka = back((t - TL - .5f) / .6f) * (1 - S(10, 10.8f, t)); if (t > TL + .5f && ka > .01f) { rouage(w, m.translation(0, 2.58f, -.95f).rotateZ(t * .4f).scale(ka), 48, .05f, 1.95f, .1f, 2, .1f + yL, cl(ka));
				for (int i = 0; i < 18; i++) { float a = i / 18f * TAU - t * .12f, h = 3.4f * ka * (.7f + .35f * (i % 2) + .1f * sin(t * 5 + i)); m.translation(cos(a) * 2.45f, 2.58f + sin(a) * 2.45f, -1).rotateZ(a - PI / 2); for (int s = 0; s < 4; s++) { boolean x = s == 1 || s == 2, y = s > 1; m.transformPosition(x ? .18f : -.18f, y ? h : 0, 0, q); w.s(M.MUR_B, q.x, q.y, q.z, x ? 1 : 0, y ? 0 : 1, 1, .85f, .56f, .42f * ka); } } }
			// la Force passe de lui à ses soldats
			float ff = S(7.95f, 8.3f, t) * (1 - S(9.6f, 10.4f, t)); if (ff > 0) for (int i = 0; i < e.voisins.length; i++) filets(w, q.set(0, 2.2f, .2f), r.set(e.voisins[i]).add(0, 1.6f, 0), S(7.95f, 8.4f, t), t, 1.2f, .16f, 14, 20, .8f * ff, 1, .75f, .3f);
			for (int i = 0; i < e.voisins.length; i++) { float k = S(8.3f, 8.7f, t) * (1 - S(10.3f, 11, t)); if (k > .01f) { q.set(voisin(e, i).pt(CO, 0, 3.5f, -8)); w.image(M.HALO_B, q.x, q.y, q.z, 1.7f, 1.7f, 1, .54f, .16f, .9f * k); } }
			float op = S(T3, T3 + .8f, t) * (1 - S(10, 11, t)); if (op > .01f) for (float[] g : PET) { float y = ((g[2] - t * g[3]) % 9 + 9) % 9; m.translation(cos(g[0] + t * .2f) * g[1], sol + y, sin(g[0] + t * .2f) * g[1] - 1).rotate(new Quaternionf().rotationAxis(t * g[4], .55f, .77f, .33f)).scale(.07f * op, .012f * op, .05f * op); lueur(w, M.VOXEL, m, false, 1, .85f, .54f, 1); }
			etincelles(w, ES, t, 0, sol, 0, 1, .9f, .6f, 1, .55f, .15f, .05f); for (Bouffee b : VP) bouffee(w, b, t, 0, sol, 0);
		}
		private static final Vector3f[][] ET = new Vector3f[19][15]; static { for (Vector3f[] a : ET) for (int i = 0; i < 15; i++) a[i] = new Vector3f(); }
		private static void cape(Toile w, float u, float l) {
			float k = S(0, .95f, u), de = S(0, .35f, u), a = S(.35f, .9f, u), b = S(.3f, .95f, u); float[] c = mix(SceneGardien.c(1, .88f, .63f), SceneGardien.c(.56f, .08f, .09f), a), em = mix(SceneGardien.c(1, .72f, .29f), SceneGardien.c(.1f, .01f, .015f), b);
			for (int j = 0; j < 19; j++) for (int i = 0; i < 15; i++) { float x = i / 14f - .5f, v = j / 18f, g = L(4.6f - 1.6f * v * (1 - de), 17 / 16f, S(.25f, .9f, u)), on = (1 - k) * .45f * sin(x * 9 + v * 5 - u * 9) + (1 - k) * .25f * sin(v * 8 + u * 6); ET[j][i].set(x * g, L((5.4f - v * 4.6f * de) * (.6f + .4f * l), 1.92f - v * 1.5f, k), L(-1.1f - .9f * v * sin(u * 3), -.37f - .05f * v, k) + on * v); }
			Vector3f n = new Vector3f(), x = new Vector3f(), y = new Vector3f(); w.op = S(0, .12f, u);
			for (int j = 0; j < 18; j++) for (int i = 0; i < 14; i++) { Vector3f p = ET[j][i], q = ET[j][i + 1], r = ET[j + 1][i + 1], s = ET[j + 1][i]; q.sub(p, x).cross(s.sub(p, y), n); if (n.lengthSquared() < 1e-12f) continue; n.normalize(); if (w.oeil.sub(p, x).dot(n) < 0) n.negate();
				float cr = Math.min(1, c[0] * lumiere(n, 0) + em[0]), cg = Math.min(1, c[1] * lumiere(n, 1) + em[1]), cb = Math.min(1, c[2] * lumiere(n, 2) + em[2]); w.s(M.VOXEL, p.x, p.y, p.z, 0, 0, cr, cg, cb, 1); w.s(M.VOXEL, q.x, q.y, q.z, 0, 0, cr, cg, cb, 1); w.s(M.VOXEL, r.x, r.y, r.z, 0, 0, cr, cg, cb, 1); w.s(M.VOXEL, s.x, s.y, s.z, 0, 0, cr, cg, cb, 1); }
			w.op = 1;
		}
	}

	// ============================================================ LE GARDIEN D'ÉCHO
	static final class Echo implements Scene {
		private static final float T0 = T_OUVRE, TA = T_AMES, TL = T_RETOMBE; private static final float[] TC = NOTES, TF = FERME;
		private static final float[][] XP = {{-2.6f, -1.5f}, {2.6f, -1.5f}, {-2.3f, 1.6f}, {2.3f, 1.6f}}, EC = new float[48][5], AM = new float[16][2]; private static final float[][][] CX = new float[4][6][4], FI = new float[4][6][10];
		private static final Eclat[] EG = new Eclat[120], EX = new Eclat[160]; private static final Motte[] GO = new Motte[50];
		static {
			for (float[][] x : CX) for (int j = 0; j < 6; j++) { x[j][0] = j > 0 ? 1 + al() * 1.6f : 3.4f; x[j][1] = j > 0 ? .18f + al() * .14f : .42f; x[j][2] = al() * TAU; x[j][3] = al() * 3; }
			for (float[] d : EC) { d[0] = al() * 3; d[1] = al() * TAU; d[2] = .1f + al() * .14f; d[3] = al() * .15f; d[4] = al() * 2; }
			for (float[] d : AM) { d[0] = 7 + al() * 2.5f; d[1] = 3 + al() * 1.6f; }
			for (float[][] g : FI) for (float[] l : g) { float x = (al() - .5f) * 10, y = al() * 8; for (int k = 0; k < 5; k++) { x += (al() - .5f) * 5; y += (al() - .4f) * 4; l[k * 2] = cl(x, -8, 8); l[k * 2 + 1] = cl(y, -1, 9); } }
			for (int i = 0; i < EG.length; i++) { float a = al() * TAU; EG[i] = new Eclat(TL, 0, cos(a) * .6f, .1f, sin(a) * .6f, cos(a) * (5 + al() * 7), 2 + al() * 6, sin(a) * (5 + al() * 7), -19, .5f + al() * .8f, .04f, 0); }
			for (int i = 0; i < EX.length; i++) { float a = al() * TAU; EX[i] = new Eclat(TC[i / 40], 0, XP[i / 40][0], .2f, XP[i / 40][1], cos(a) * (1 + al() * 3), 3 + al() * 7, sin(a) * (1 + al() * 3), -19, .4f + al() * .8f, .035f, 0); }
			for (int i = 0; i < GO.length; i++) { float a = al() * TAU, v = 5 + al() * 5; GO[i] = new Motte(TL + al() * .05f, cos(a) * 2, .2f, sin(a) * 2, cos(a) * v, 3 + al() * 4, sin(a) * v, .08f + al() * .14f, al() * 8, 1 + al() * .5f, 1.6f); }
		}
		@Override public float duree() { return D_ECHO; }
		@Override public float fige() { return 0; }
		@Override public float suit() { return D_ECHO; }
		@Override public float voile(float t) { return .6f * S(.4f, 1.8f, t) * (1 - S(8.3f, 10.8f, t)); }
		@Override public float secousse(float t) { return coups(t, new float[] {TC[0], .13f, 7}, new float[] {TC[1], .13f, 7}, new float[] {TC[2], .13f, 7}, new float[] {TC[3], .13f, 7}, new float[] {TF[0], .06f, 9}, new float[] {TF[1], .09f, 9}, new float[] {TF[2], .12f, 9}, new float[] {TF[3], .15f, 9}, new float[] {TL, .45f, 3.6f}); }

		private static float ferme(float t) { float s = 0; for (float h : TF) s = Math.max(s, apres(t, h, 6)); return s; }
		private static float notes(float t) { float s = 0; for (float h : TC) s = Math.max(s, apres(t, h, 4)); return s; }
		/** Hauteur de lévitation, moins haute sous un plafond. */
		private static float vol(float t, Etat e) { float r = t > 7.95f ? cl((t - 7.95f) / .25f) : 0, lv = S(1.7f, 3, t) * (1 - r * r); return (1.5f * lv + .08f * sin(t * 2.2f) * lv) * cl((e.libre - 2.8f) / 1.6f); }
		static Pose pose(float t, Etat e, Pose p) {
			float dor = S(1.6f, 2.4f, t) * (1 - S(7.2f, 7.6f, t)), im = S(TL - .05f, TL + .05f, t) * (1 - S(TL + .5f, TL + 1.2f, t)), fF = ferme(t), fL = apres(t, TL, 2.2f), br = S(5.2f, 6, t) * dor;
			p.y = vol(t, e) - .3f * im; p.rx = -.12f * dor; Pose.p(p.te, -.4f * dor * S(4.8f, 5.6f, t) + .35f * dor * (1 - S(4.8f, 5.6f, t)) + .3f * im, 0, .08f * sin(t * 1.3f) * dor);
			Pose.p(p.bd, .12f * sin(t * 1.7f) * dor - .5f * im, 0, .25f * dor + .5f * br); Pose.p(p.bg, .12f * sin(t * 1.5f + 1) * dor - .5f * im, 0, -.25f * dor - .5f * br); Pose.p(p.jd, .18f * dor + .1f * sin(t * 1.4f) * dor - .5f * im, 0, .06f * dor); Pose.p(p.jg, .06f * dor + .1f * sin(t * 1.6f + 2) * dor + .4f * im, 0, -.06f * dor);
			p.lueur(.1f * dor + .25f * fF + .3f * fL, .08f * dor + .2f * fF + .26f * fL, .25f * dor + .5f * fF + .6f * fL); p.tient = S(0, .3f, t) * (1 - S(9.4f, 10.2f, t)); return p;
		}
		private static Vector3f ame(float k, int i, Vector3f c, Vector3f o) { k = cl(k); float r = AM[i][1] * (float) Math.pow(1 - k, .8), a = i * 2.4f + k * 7; return o.set(c.x + cos(a) * r, L(AM[i][0], c.y, S(0, 1, k)), c.z * k + sin(a) * r); }
		@Override public void dessiner(Etat e, Toile w) {
			float t = e.t, y = vol(t, e), b = t - TL, fL = apres(t, TL, 2.2f), fC = notes(t), fF = ferme(t), sol = haut(e, 0, 0), chs = S(TL, TL + .9f, t), fin = 1 - S(10.8f, 11.4f, t);
			Pose p = pose(t, e, new Pose()); Corps co = corps(e, p); Vector3f c = co.pt(CO, 0, 3.5f, -6), q = new Vector3f(), r = new Vector3f(), o = new Vector3f(); Matrix4f m = new Matrix4f(); float ch = S(5.7f, 7, t), oy = S(7.55f, 7.7f, t), av = (1 - S(1.6f, 2.2f, t)) * S(0, .3f, t);
			regard(w, co, 1, Math.max(av, oy) * fin, 5 + 20 * (oy > 0 ? exp(-(t - 7.6f) * 3.5f) : 0), t > 5 ? SceneGardien.c(.72f, .63f, 1) : AMBRE, (.5f * av + .75f * S(5.3f, 7.3f, t) * (.85f + .15f * sin(t * 7))) * fin, 20 + 10 * ch + 26 * Math.max(fF, fL), t > 2 ? SceneGardien.c(.48f, .91f, .88f) : BRAISE);
			if (ch > 0 && ch < 1) bord(w, Scene.ECHO, t, co, .42f, .66f, 1);
			// l'eau noire et ses rides, les trois couronnes du grand cercle au sol
			float ke = out((t - .5f) / 1.8f), le = ke * 6.5f * (1 + .9f * chs), oe = ke * (1 - chs); if (oe > .01f) tapis(e, w, M.EAU, 0, 0, le, 0, .04f, 1, 1, 1, z -> oe);
			for (int i = 0; i < 6; i++) { float a = (t * .55f + i / 6f) % 1; choc(e, w, 0, 0, .5f + a * 11, .48f, .55f, 1, .4f * (1 - a) * S(.8f, 1.8f, t) * (1 - chs)); }
			for (int i = 0; i < 3; i++) { float s = out((t - 1.4f - .25f * i) / .6f); cercleAuSol(e, w, i, 0, 0, 4.5f * s * (1 + .35f * S(TL, TL + .6f, t)), (i % 2 == 0 ? 1 : -1) * t * (i == 0 ? .18f : i == 1 ? .3f : .5f), .08f + .01f * i, cl(s * (.75f + .5f * Math.max(fC, fF)) * (1 - S(TL + .3f, TL + 1.6f, t)))); }
			// quatre cercles empilés, qui se referment sur lui
			float[] ta = {3.2f, 2.4f, 1.9f, 1.45f}; int[] mo = {0, 3, 2, 5}; for (int i = 0; i < 4; i++) { float h = 1.9f + i * .24f, s = back((t - h) / .4f), f = S(TF[3 - i] - .25f, TF[3 - i], t); if (t < h || f >= 1) continue; cercle(w, mo[i], aPlat(0, L(L(.2f, .9f + i * 1.35f, cl(s)), 1.9f + y, f), 0, (i % 2 == 0 ? 1 : -1) * (t * (.7f + .2f * i) + f * 5)), Math.max(.01f, s * ta[i] * (1 - .94f * f)), 1, cl(.95f * (.6f + .4f * sin(t * 4 + i)) + .3f * fC)); }
			// le bloc d'écho : il quitte les mains, puis s'ouvre en huit éclats
			Vector3f j = new Vector3f(e.lanceur); float di = Math.max(.1f, (float) Math.hypot(j.x, j.z)), k = S(.3f, 1.35f, t), ou = S(T0, T0 + .5f, t); o.set(j.x * (1 - .8f / di), j.y + 1.3f, j.z * (1 - .8f / di)).lerp(q.set(0, 1.9f, 1), k); o.y += .7f * sin(k * PI);
			if (t < 7.6f) for (int i = 0; i < 8; i++) { float a = t * 1.6f + i * TAU / 8, l = 1.7f + .2f * sin(t * 2 + i), en = S(6.7f + i * .08f, 7 + i * .08f, t); q.set((i & 1) > 0 ? .155f : -.155f, (i & 2) > 0 ? .155f : -.155f, (i & 4) > 0 ? .155f : -.155f).rotateY(t * 1.5f).add(o).lerp(r.set(cos(a) * l, 1.8f + y * .9f + .5f * sin(a * 2 + i), sin(a) * l), ou).lerp(c, en);
				m.translation(q).rotateXYZ((t * 2 + i) * ou, t * 1.5f, 0).scale(1 - .95f * en); bloc(w, M.VOXEL, m, .3f, .3f, .3f, 0, 0, 0, SceneGardien.c(.06f, .1f, .15f), SceneGardien.c(.024f, .13f, .17f)); bloc(w, M.VOXEL, m, .31f, .05f, .31f, 0, (i % 3 - 1) * .08f, 0, ZERO, SceneGardien.c(.27f, .88f, .91f)); }
			float lb = 1.6f + 5 * apres(t, T0, 4); w.image(M.HALO_B, o.x, o.y, o.z, lb, lb, .27f, .88f, .91f, S(0, .4f, t) * (1 - S(T0, T0 + .5f, t)));
			// quatre cristaux géants, une note chacun, qui se brisent et repoussent sur lui
			for (int i = 0; i < 4; i++) { float a = t - TC[i]; if (a <= 0) continue; float X = XP[i][0], Z = XP[i][1], ys = haut(e, X, Z);
				if (a < .5f) { float ex = exp(-a * 6), hh = out(a / .18f) * (1 + .12f * exp(-a * 8) * sin(a * 50)); float[] em = SceneGardien.c(.16f + .5f * ex, .1f + .4f * ex, .42f + .4f * ex); for (int s = 0; s < 6; s++) { float[] x = CX[i][s]; m.translation(X, ys, Z).scale(1, Math.max(.01f, hh), 1); if (s > 0) m.translate(cos(x[2]) * .45f, 0, sin(x[2]) * .45f).rotateXYZ(sin(x[2]) * .4f, 0, -cos(x[2]) * .4f); m.rotateY(x[3]).rotateX(-PI / 2); tourner(w, M.VOXEL, m, 6, SceneGardien.c(.54f, .42f, .88f), em, x[1], 0, x[1] * .75f, x[0], 0, x[0] + x[1] * 1.8f); } }
				float l = 8 * exp(-a * 3.5f); w.image(M.HALO_B, X, ys + 1.8f, Z, l, l, .65f, .55f, 1, exp(-a * 3.5f)); if (a < .9f) rond(w, m.translation(X, ys + 1.6f + a, Z).rotateX(PI / 2), .3f + a * 5, .03f, 40, .72f, .66f, 1, 1 - a / .9f); }
			for (int i = 0; i < 48; i++) { float[] d = EC[i]; int n = i % 4; float a = t - TC[n] - .5f - d[3], g = a / .55f; if (a <= 0 || g >= 1) continue; float X = XP[n][0], Z = XP[n][1], ex = g * g; q.set(X + cos(d[1]) * .3f, .4f + d[0], Z + sin(d[1]) * .3f); r.set(q).add(cos(d[1]) * d[4], 1.2f, sin(d[1]) * d[4]); Vector3f v = n < 2 ? co.pt(CO, 0, -6, 5) : n == 2 ? co.pt(BD, -12, -6, 0) : co.pt(BG, 12, -6, 0);
				q.mul((1 - ex) * (1 - ex)).fma(2 * ex * (1 - ex), r).fma(ex * ex, v); m.translation(q).rotate(new Quaternionf().rotationAxis(a * 12 + i, .55f, .77f, .33f)).scale(d[2] * (1.2f - .6f * g) * 1.5f); tourner(w, M.VOXEL, m, 5, SceneGardien.c(.78f, .71f, 1), SceneGardien.c(.35f, .25f, .75f), 0, -.8f, .5f, -.8f, 0, .8f); }
			// les âmes descendent en spirale dans sa poitrine
			for (int i = 0; i < 16; i++) { float g = (t - TA - i * .09f) / 1.35f; if (g <= 0 || g >= 1.25f) continue; ame(g, i, c, q); if (g < 1) { float l = .75f * S(0, .1f, g); w.image(M.HALO_B, q.x, q.y, q.z, l, l, .85f, .78f, 1, .95f); }
				for (int s = 1; s < 18; s++) { if (g - s * .018f < 0) break; ame(g - s * .018f, i, c, r); float op = (1 - s / 18f) * (g > 1 ? 1 - (g - 1) * 4 : 1); w.ruban(q, r, .085f * op, .08f * op, .56f * op, .52f * op, .8f * op, .32f * op, .4f * op, .8f * op); q.set(r); } }
			float lc = 3 * S(5.3f, 6.6f, t) * (1 - S(8.6f, 10.6f, t)) + 7 * fF; w.image(M.HALO_B, c.x, c.y, c.z + .35f, lc, lc, .48f, .91f, .88f, .45f * S(5.3f, 6.6f, t) * (1 - S(9, 11, t)) + .5f * fF);
			float kz = S(6.7f, 7.2f, t) * (1 - S(TL, TL + .6f, t)); if (kz > .01f) { cercle(w, 2, m.translation(c.x, c.y, c.z + .3f).rotateZ(t), 1.7f * kz, 1, .75f * kz); cercle(w, 1, m.translation(c.x, c.y, c.z + .26f).rotateZ(-t * .7f), 1.6f * kz, 1, .75f * kz); }
			// il retombe : la vague de runes chasse l'eau noire
			if (b > 0) { for (int i = 0; i < 4; i++) { float a = b - i * .12f; if (a > 0 && a < 1.3f) choc(e, w, 0, 0, a * 26, .6f, .55f, 1, 1 - a / 1.3f); } if (b < 1.2f) mur(e, w, 0, 0, .5f + b * 11, 2.6f * (1 - .5f * cl(b)), .54f, .49f, 1, .8f * (1 - b / 1.2f));
				if (b < 1.7f) for (int i = 0; i < 48; i++) { float a = i / 48f * TAU + (i % 2 == 1 ? .3f : -.3f) * b, d = .8f + b * (10.5f + i % 3 * .5f), X = sin(a) * d, Z = cos(a) * d; rune(w, i * 7, X, haut(e, X, Z) + .7f + i % 3 * .55f + .2f * sin(t * 6 + i), Z, .6f, i % 3 > 0 ? .62f : .72f, i % 3 > 0 ? .86f : .61f, 1, 1 - S(.8f, 1.7f, b)); }
				for (Motte d : GO) if (motte(d, t, 0, sol, 0, m)) boite(w, M.VOXEL, m, 0, 0, 0, .07f, .05f, .19f); }
			// les gardiens abîmés autour de lui se referment
			float gu = S(9, 10.1f, t), kv = S(8.75f, 9, t) * (1 - S(10.2f, 11, t)); if (kv > .01f) for (int i = 0; i < e.voisins.length; i++) { Corps v = voisin(e, i); for (int n = 0; n < 6; n++) { float[] l = FI[i % 4][n]; for (int s = 1; s < 5; s++) { float g = (1 - S(s / 5f * .8f, s / 5f * .8f + .3f, gu)) * .9f * kv; if (g > .01f) seg(w, v.pt(CO, l[s * 2 - 2], l[s * 2 - 1], -6.3f), v.pt(CO, l[s * 2], l[s * 2 + 1], -6.3f), .05f, .05f, .5f, .6f, 1, g, g); } }
				filets(w, c, v.pt(CO, 0, 3, -6), S(8.75f, 9.1f, t), t, .9f, .18f, 12, 18, .8f * kv, .55f, .6f, 1); }
			float l1 = 14 * fL + 5 * apres(t, 7.5f, 5); w.image(M.HALO_B, c.x, c.y, c.z, l1, l1, .78f, .72f, 1, Math.max(fL, fF * .6f)); nappe(e, w, 0, 0, 18, .35f, .29f, 1, .25f * S(1, 2, t) * (1 - S(9.5f, 11.2f, t)) + .4f * fL);
			etincelles(w, EX, t, 0, sol, 0, .85f, .8f, 1, .5f, .4f, 1, .05f); etincelles(w, EG, t, 0, sol, 0, .8f, .85f, 1, .4f, .45f, 1, .05f);
		}
	}
}
