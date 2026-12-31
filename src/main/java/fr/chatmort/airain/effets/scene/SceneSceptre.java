package fr.chatmort.airain.effets.scene;

import static fr.chatmort.airain.effets.scene.Pinceau.*;
import static fr.chatmort.airain.effets.scene.SceneGardien.*;
import static fr.chatmort.airain.effets.scene.SceneJugement.*;
import static fr.chatmort.airain.effets.scene.SceneTrone.*;

import java.util.ArrayList;

import org.joml.Matrix4f;
import org.joml.Vector3f;

import fr.chatmort.airain.effets.scene.SceneJugement.Etat;
import fr.chatmort.airain.effets.scene.SceneJugement.Voxels;
import fr.chatmort.airain.effets.scene.Toile.M;

/**
 * 2.0 : le sceptre impérial, d'après l'aperçu validé par Liam le 31 décembre 2026 : le rappel des gardiens et l'ordre de charge.
 * L'origine est aux pieds de celui qui tient le sceptre, qui regarde vers +z. Les deux scènes du sceptre arcanique sont dans SceneSceptreEcho.
 * e.de, e.vers : d'où part et où arrive chaque gardien ; e.voisins : où il est en ce moment ; e.vise : il a un ennemi à charger.
 */
public final class SceneSceptre {
	private SceneSceptre() {}

	// ------------------------------------------------------------ rappel : les instants
	/** La première trappe s'ouvre (le serveur téléporte à cet instant) ; tous frappent le sol ; ils sont libres. */
	public static final float ARRIVEE = 3.05f, SALUT = 5.1f, LIBRE = 7.1f;
	/** Les trois coups de sirène. */
	public static final float[] SIRENES = {1.3f, 1.72f, 2.14f};
	public static float trappe(int i) { return ARRIVEE + (i < 4 ? new float[] {0, .2f, .42f, .62f}[i] : .62f + .1f * (i - 3)); }
	/** La place de la trappe i autour du joueur, dans le repère de la scène : {x, z}. */
	public static float[] place(int i) { float s = i % 2 == 0 ? -1 : 1, a = i < 2 ? .34f : i < 4 ? .95f : i < 6 ? 1.55f : i < 8 ? 2.15f : i < 10 ? 2.75f : .2f, r = i < 2 ? 5.6f : i < 10 ? 5.1f : 8.6f; return new float[] {sin(s * a) * r, cos(a) * r}; }

	// ------------------------------------------------------------ charge : les instants
	/** « Chargez ! » : le sceptre s'abat, les rails se déroulent ; la ruée ; le premier choc ; la couronne des trente secondes commence à se vider. */
	public static final float ORDRE = 2.5f, RUEE = 2.95f, CHOC = 3.95f, COURONNE = 5.2f, FIN_CHARGE = COURONNE + 30;
	public static float choc(int i) { return CHOC + (i < 4 ? new float[] {0, .07f, .16f, .23f}[i] : .23f + .05f * (i - 3)); }
	/** Où en est la course du gardien i, de 0 (départ) à 1 (choc). */
	public static float course(int i, float t) { float t0 = RUEE + (i > 1 ? .05f : 0), k = cl((t - t0) / (choc(i) - t0)); return k * k * (.35f + .65f * k); }

	// ------------------------------------------------------------ ce que la scène demande aux gardiens
	/** Où la scène place le gardien i (dans o) et avec quelle force (0 : il est où il veut). */
	public static float tenu(int genre, Etat e, int i, float t, Vector3f o) {
		if (i >= e.vers.length || i >= e.vise.length) return 0; Vector3f a = e.de[i], b = e.vers[i];
		if (genre == Scene.RAPPEL_SCEPTRE) { float T = trappe(i); if (t < T) return 0; o.set(b.x, b.y - 3.6f * (1 - back((t - T - .12f) / .6f)) + .12f * (1 - S(6.9f, 7.4f, t)), b.z); return t < T + 1 ? 1 : 1 - S(LIBRE, LIBRE + .5f, t); }
		if (!e.vise[i] || t < ORDRE) return 0; float k = course(i, t), H = choc(i); o.set(L(a.x, b.x, k), 0, L(a.z, b.z, k)); float y = e.sol.y(o.x, o.z); o.y = Float.isNaN(y) ? L(a.y, b.y, k) : y; return S(ORDRE, ORDRE + .2f, t) * (1 - S(H + .4f, H + 1, t));
	}
	/** Jusqu'où son corps est tenu, et vers où il regarde (angle autour de la verticale, 0 = vers +z). */
	public static float tourne(int genre, int i, float t) { return genre == Scene.RAPPEL_SCEPTRE ? t < trappe(i) ? 0 : 1 - S(LIBRE, LIBRE + .5f, t) : S(0, .4f, t) * (1 - S(5, 5.6f, t)); }
	public static float cap(int genre, Etat e, int i, float t) {
		if (i >= e.vers.length) return 0; Vector3f b = e.vers[i];
		return genre == Scene.RAPPEL_SCEPTRE ? (float) Math.atan2(-b.x, -b.z) + PI * S(6.4f, 7.1f, t) * (i % 2 == 1 ? 1 : -1) : i < e.cote.length ? e.cote[i] : 0;
	}
	/** Avant sa trappe, le gardien rappelé se change en lumière, puis n'est plus là. */
	public static boolean absent(int genre, int i, float t) { return genre == Scene.RAPPEL_SCEPTRE && t > 2.72f + i % 4 * .05f && t < trappe(i); }
	static Pose pose(int genre, Etat e, int i, float t) {
		Pose p = new Pose();
		if (genre == Scene.RAPPEL_SCEPTRE) { float T = trappe(i);
			if (t < T) { float a = S(2.15f + i % 4 * .06f, 2.35f + i % 4 * .06f, t), b = S(2.5f + i % 4 * .05f, 2.75f + i % 4 * .05f, t); Pose.p(p.te, -.3f * a, 0, 0); p.lueur(.9f * a, .45f * a, .1f * a); p.echelle = 1 - .9f * b; p.tient = a; return p; }
			float fr = S(SALUT - .45f, SALUT - .12f, t) * (1 - S(SALUT - .1f, SALUT, t)), im = ex(t, SALUT, 4), sa = S(SALUT + .25f, SALUT + .55f, t) * (1 - S(6.2f, 6.6f, t)), pas = sin(cl((t - 6.4f) / .7f) * PI), lk = ex(t, T + .7f, 5), fin = 1 - S(7, 8.4f, t);
			float bas = S(SALUT - .1f, SALUT, t) * (1 - S(SALUT + .18f, SALUT + .45f, t)), se = 1 - S(T + .62f, T + .75f, t), v = S(T + .6f, T + .8f, t);
			Pose.p(p.te, .45f * se + .4f * bas - .2f * sa, 0, 0); Pose.p(p.bd, -2.7f * fr - .95f * bas - 2.85f * sa, 0, .1f); Pose.p(p.bg, .2f * bas, 0, -.12f * (1 + bas)); Pose.p(p.jd, -.5f * bas + .35f * pas, 0, 0); Pose.p(p.jg, .35f * bas - .35f * pas, 0, 0); p.rx = .13f * bas; p.y = -.1f * bas;
			p.lueur(.35f * lk + .5f * im + .12f * v * fin, .17f * lk + .25f * im + .05f * v * fin, .02f * lk); p.tient = 1 - S(LIBRE, LIBRE + .5f, t); return p; }
		float H = choc(i), w = t * 17 + i, fin = 1 - S(FIN_CHARGE - 1.2f, FIN_CHARGE, t), va = i < e.vise.length && e.vise[i] ? 1 : 0, ru = S(2.9f, 3.05f, t) * (1 - S(H - .02f, H + .1f, t)) * va, cu = S(2.2f, 2.5f, t) * (1 - S(2.9f, 3, t)), arm = S(H - .35f, H - .12f, t) * (1 - S(H - .1f, H, t)) * va, cp = S(H - .1f, H, t) * (1 - S(5, 5.6f, t)) * va, fh = ex(t, H, 3.4f) * va, ga = S(.6f, 1, t), fo = ex(t, ORDRE, 4), v = S(1, 1.4f, t);
		Pose.p(p.te, .2f * cu - .15f * ru - .1f * ga * (1 - ru), 0, 0); Pose.p(p.bd, -.9f * ga * (1 - cu) * (1 - S(2.9f, 3, t)) + .75f * cu + .9f * ru * (1 - arm) + 1.3f * arm - 1.62f * cp, 0, .1f); Pose.p(p.bg, -.5f * ru + .6f * cp - .3f * cu, 0, -.15f);
		Pose.p(p.jd, -.5f * cu + sin(w) * ru - .5f * cp, 0, 0); Pose.p(p.jg, .4f * cu - sin(w) * ru + .45f * cp, 0, 0); p.rx = .12f * cu + .2f * ru + .14f * cp; p.y = -.08f * cu - .05f * cp + .09f * Math.abs(sin(w)) * ru;
		p.lueur(.14f * v * fin + .4f * fo + .7f * fh, .06f * v * fin + .2f * fo + .34f * fh, .05f * fh); p.tient = S(.1f, .5f, t) * (1 - S(5, 5.6f, t)); return p;
	}

	// ------------------------------------------------------------ outils
	static void cylindre(Toile w, M m, Matrix4f t, int n, float haut, float bas, float h, float x, float y, float z, float[] c, float[] em) { fut(w, m, new Matrix4f(t).translate(x, y - h / 2, z), n, bas, haut, h, 0, c, em); }
	/** Le sceptre géant, pied à l'origine : ses vrais pixels, avec une lueur propre et un contour de lumière. */
	private static void geant(Toile w, Voxels o, Matrix4f t, float px, float k) {
		if (o == null) return; px *= o.px; Matrix4f m = new Matrix4f(); float er = .5f * k + .12f, eg = .35f * k + .08f, eb = .12f * k + .03f, al = .9f * k;
		for (int i = 0; i < o.n; i++) { final int v = i; m.set(t).translate(o.v[i] * px, o.haut[i] * o.lg * px, 0).rotate(Q0).scale(px, px, px * 1.4f);
			w.cube(M.VOXEL, m, false, null, (f, n, c) -> { c[0] = Math.min(1, o.cr[v] * lumiere(n, 0) + er); c[1] = Math.min(1, o.cv[v] * lumiere(n, 1) + eg); c[2] = Math.min(1, o.cb[v] * lumiere(n, 2) + eb); c[3] = 1; });
			if (al > .02f) { m.scale(1.5f, 1.5f, .57f); w.cube(M.LUM, m, true, null, (f, n, c) -> { c[0] = 1; c[1] = .69f; c[2] = .25f; c[3] = Math.min(1, al * .5f); }); } }
	}
	/** Où se dresse une grande machine, et sa taille : derrière lui pour ses amis, devant lui pour ses propres yeux, plus petite s'il manque de place. */
	static float[] dresser(Etat e, float ami, float toi, float haut) {
		float h = cl((e.libre + 1.4f) / haut, .3f, 1);
		if (e.moi) { float z = Math.min(toi, Math.max(3, e.devant - 1.4f)); return new float[] {z, Math.min(h, cl(z / toi * 1.1f, .3f, 1))}; }
		return new float[] {-Math.min(ami, Math.max(.9f, e.arriere - .7f)), h};
	}
	private static final float[] BRUN = c(.36f, .23f, .13f), EB = c(.1f, .05f, .01f), CREME = {.94f, .89f, .78f}, NOIR = c(.23f, .17f, .15f);

	// ============================================================ 1. LE RAPPEL DES GARDIENS
	static final class Rappel implements Scene {
		static final float D = 8.6f; private static final int N = 12;
		private static final Bouffee[] VA = new Bouffee[54], VT = new Bouffee[14]; private static final Eclat[] ET = gerbe(26, 0, 0, .15f, 0, 4, 4, .035f, .6f), EV = gerbe(30, 0, 0, .15f, 0, 5, 6, .035f, .6f); private static final Motte[] MO = new Motte[16];
		static { for (int i = 0; i < 54; i++) { float s = i % 2 == 1 ? 1 : -1; int k = i % 3; VA[i] = new Bouffee(SIRENES[k] + al() * (k == 2 ? .5f : .16f), 0, s * 2.9f, 3.65f, 0, s * (1 + al() * 4) * (al() < .3f ? -1 : 1), 1 + al() * 2.5f, (al() - .5f) * 5, .9f + al(), .9f + al() * .7f, CREME[0], CREME[1], CREME[2], .42f); }
			for (int i = 0; i < 14; i++) { float a = al() * TAU; boolean m = i < 7; VT[i] = new Bouffee(m ? .12f + al() * .3f : .72f + al() * .08f, 0, cos(a) * 1.1f, .2f, sin(a) * 1.1f, cos(a) * (m ? .6f : 3), m ? 2.6f + al() * 2 : .5f, sin(a) * (m ? .6f : 3), .6f + al() * .7f, .7f + al() * .5f, .94f, .88f, .77f, .36f); }
			for (int i = 0; i < 16; i++) { float a = al() * TAU; boolean o = i < 8; MO[i] = new Motte(o ? .02f : 0, cos(a) * (o ? 1.3f : .3f), .1f, sin(a) * (o ? 1.3f : .3f), cos(a) * 3, 2 + al() * 4, sin(a) * 3, .09f + al() * .15f, al() * 9, 1 + al() * .4f, 1); } }
		@Override public float duree() { return D; }
		@Override public float fige() { return 0; }
		@Override public float suit() { return D; }
		@Override public float temps(float r, float k) { float T = ARRIVEE; return r < T * k ? r / k : r - T * k + T; }
		@Override public float voile(float t) { return .42f * S(.1f, 1, t) * (1 - S(D - 1.4f, D, t)); }
		@Override public float champ(float t) { return .075f * ex(t, 1.3f, 5); }
		@Override public float secousse(float t) { float s = coups(t, new float[] {.4f, .06f, 8}, new float[] {.75f, .18f, 6}, new float[] {SALUT, .38f, 5}); for (float c : SIRENES) s = Math.max(s, .16f * ex(t, c, 5)); for (int i = 0; i < 4; i++) s = Math.max(s, .14f * ex(t, trappe(i) + .7f, 8)); return s; }
		@Override public void dessiner(Etat e, Toile w) {
			float t = e.t, fin = 1 - S(D - 1.6f, D - .2f, t), f = 0, fv = ex(t, SALUT, 3.2f), up = back((t - .45f) / .8f) * (1 - S(6.9f, 8.1f, t)), tr = t * .5f; int n = e.vers.length; Matrix4f m = new Matrix4f(); Vector3f a = new Vector3f(), b = new Vector3f(), c = new Vector3f();
			for (float s : SIRENES) { f = Math.max(f, ex(t, s, 4.5f)); if (t > s) tr += .5f * out((t - s) / .4f); }
			sceau(e, w, 3.2f, out((t - .2f) / .6f) * (1 + .1f * S(SALUT, SALUT + .2f, t)), t * .4f + S(SALUT, SALUT + .8f, t) * 1.2f, fin, -.1f + .55f * f + .7f * fv);
			// le sceptre géant entre ses deux sifflets, devant la grande roue
			float[] tz = dresser(e, 2.9f, 10.7f, 9.2f); float k = tz[1], sol = haut(e, 0, tz[0]); Matrix4f T = new Matrix4f().translate(0, sol, tz[0]); if (e.moi) T.rotateY(PI); T.scale(k);
			if (up > .01f) { geant(w, e.objet == null ? null : e.objet.apply("airain:imperial_scepter"), new Matrix4f(T).translate(0, -9 * (1 - up) - .3f, 0).rotateY(S(.5f, 1.4f, t) * TAU), .2f, .25f * S(.8f, 1.2f, t) * fin + .9f * f + .8f * fv);
				rouage(w, new Matrix4f(T).translate(0, -3.6f + 7 * up, -.6f).rotateZ(tr), 44, .085f, 3.15f, .2f, 3, -.05f + .5f * f + .6f * fv, 1);
				for (int i = 0; i < 2; i++) rouage(w, new Matrix4f(T).translate((i == 1 ? 1 : -1) * 4, -3.6f + (i == 1 ? 6.8f : 4.6f) * up, -.53f).rotateZ(-tr * 2.2f), 20, .085f, .8f, .18f, 4, -.05f + .4f * f, 1); }
			float zs = e.moi ? -.5f : .5f;
			for (int i = 0; i < 2; i++) { float q = back((t - .6f - i * .12f) / .5f) * (1 - S(6.8f, 7.8f, t)); if (q > .01f) sifflet(w, new Matrix4f(T).translate(i == 1 ? 2.9f : -2.9f, -6 * (1 - q) - .12f * f, zs).scale(1 + .07f * f, 1, 1 + .07f * f), t * 4 * (i == 1 ? 1 : -1)); }
			T.transformPosition(0, 0, zs, a); for (Bouffee d : VA) bouffee(w, d, t, 0, a.y, a.z);
			// à chaque coup, un anneau part du rouage du sceptre et un autre court au sol jusqu'à l'horizon
			T.transformPosition(0, 7.6f, 0, a);
			for (int i = 0; i < 6; i++) { float s = t - SIRENES[i % 3] - (i > 2 ? .1f : 0); if (s <= 0 || s >= 1.2f) continue; ciel(w, a.x, a.y + s * 1.5f, a.z, (i > 2 ? 44 : 60) * out(s / 1.2f) * .6f, i % 2 == 1 ? c(1, .85f, .56f) : c(1, .69f, .31f), .9f * (1 - s / 1.2f)); }
			for (float s : SIRENES) { float q = t - s; if (q > 0 && q < 1.1f) onde(e, w, q * 35, .1f, 1, .69f, .31f, 1 - q / 1.1f); }
			if (f > .02f) { Matrix4f q = new Matrix4f(T).translate(0, 7.6f, -.3f).rotateZ(-t * 1.2f); float r = 2 + 2.5f * (1 - f); for (int i = 0; i < 4; i++) { float x = i == 0 || i == 3 ? -1 : 1, y = i < 2 ? -1 : 1; q.transformPosition(x * r, y * r, 0, b); w.s(M.CADRAN_ECLAT, b.x, b.y, b.z, .5f + x / 2, .5f - y / 2, 1, .75f, .44f, .9f * f); } }
			T.transformPosition(0, 7.6f * Math.min(1, up) - .3f, .4f, b); halo(w, b.x, b.y, b.z, (2 + 9 * f + 6 * fv) * k, 1, .69f, .25f, (up > .5f ? .35f : 0) * fin + .6f * f);
			// au loin, ils s'allument ; puis leur course sur deux rails de feu
			for (int i = 0; i < n; i++) { int g = i % 4; float s = S(2.15f + g * .06f, 2.35f + g * .06f, t), u = S(2.5f + g * .05f, 2.75f + g * .05f, t); Vector3f p = e.de[i];
				if (s > .01f && u < .99f) { tube(w, m.translation(p).scale(1.3f - u, 1, 1.3f - u), 1, 1.7f, 34, 8, 1, .72f, .31f, s * (1 - u)); float l = p.length() > 24 ? 1 : .35f; halo(w, p.x, p.y + 1.9f, p.z, (3 + 6 * s) * l, 1, .6f, .2f, .9f * s * (1 - u)); }
				rails(e, w, i, t, a, b, c); }
			// les trappes d'engrenages et leurs pistons
			for (int i = 0; i < n; i++) { float H = trappe(i), o = out((t - H + .28f) / .3f) * (1 - S(6.9f, 7.4f, t)), ou = S(H - .02f, H + .25f, t) * (1 - S(6.3f, 6.8f, t)), mo = back((t - H - .12f) / .6f), lk = ex(t, H + .7f, 5); Vector3f p = e.vers[i]; if (o < .01f) { apres(e, w, i, t, H, m); continue; }
				Matrix4f g = new Matrix4f().translate(p).scale(o, 1, o); disque(w, new Matrix4f(g).translate(0, .045f, 0), 1.32f); rouage(w, new Matrix4f(g).translate(0, .02f, 0).rotateX(-PI / 2).rotateZ((t - H) * .7f + lk * .2f), 40, .042f, 1.36f, .16f, 0, .15f + .8f * lk + .6f * fv, 1);
				for (int j = 0; j < 8; j++) { float an = j / 8f * TAU + ou * 1.4f + t * .1f, r = .5f + 1.05f * ou; rouage(w, new Matrix4f(g).translate(cos(an) * r, .07f + .015f * (j % 2), sin(an) * r).rotateX(-PI / 2).rotateZ((j % 2 == 1 ? 1 : -1) * (t * 3 + ou * 5)), 12, .041f, .08f, .09f, 4, .1f + .7f * lk, 1); }
				if (t > H && t < 6.9f && mo > .92f) { m.set(g).translate(0, -3.6f * (1 - mo) + .1f, 0); fut(w, M.AIRAIN, m, 24, 1.12f, 1.12f, .1f, -.05f, LAITON, EA); fut(w, M.VOXEL, m, 24, .95f, .95f, .05f, .03f, NOIR, c(.09f, .04f, .015f)); }
				halo(w, p.x, p.y + .4f, p.z, 4.5f, 1, .6f, .19f, .75f * ou * (1 - S(H + .5f, H + .9f, t)) + .5f * lk); apres(e, w, i, t, H, m); }
			for (int i = 0; i < n && i < e.voisins.length; i++) { float H = trappe(i), v = S(H + .6f, H + .8f, t), lk = ex(t, H + .7f, 5), im = ex(t, SALUT, 4), o = fin * tourne(Scene.RAPPEL_SCEPTRE, i, t); if (!e.la[i] || t < H || o < .02f) continue; Vector3f q = e.voisins[i];
				regard(w, new Corps(q.x, q.y, q.z, e.caps[i], 1, pose(Scene.RAPPEL_SCEPTRE, e, i, t)), 1, .9f * o, 6 + 3 * v + 22 * lk + 14 * im, AMBRE, (.45f + .4f * v) * o, 20 + 10 * v + 34 * lk + 24 * im, BRAISE); }
			ondes(e, w, t, 1, .69f, .31f, SALUT + .08f, 0, 0, 30);
			eclair(w, 0, 1.4f, 4.6f, 17 * fv, 1, .87f, .6f, .8f * fv * (e.moi ? .4f : 1)); nappe(e, w, 0, 0, 22, 1, .6f, .19f, .26f * S(.3f, 1, t) * fin + .35f * f + .4f * fv);
		}
		/** Le verrouillage de la plateforme, puis le coup de poing au sol : étincelles, mottes, vapeur. */
		private static void apres(Etat e, Toile w, int i, float t, float H, Matrix4f m) {
			Vector3f p = e.vers[i]; float x = p.x * .86f, z = p.z * .86f; if (t < H || t > SALUT + 2) return;
			etincelles(w, ET, t - H - .7f, p.x, p.y, p.z, 1, .9f, .6f, 1, .45f, .1f, .05f); etincelles(w, EV, t - SALUT, x, p.y, z, 1, .9f, .6f, 1, .45f, .1f, .05f); for (Bouffee d : VT) bouffee(w, d, t - H, p.x, p.y, p.z);
			ondes(e, w, t, 1, .69f, .31f, H + .7f, p.x, p.z, 7, SALUT, x, z, 13);
			for (int j = 0; j < MO.length; j++) { boolean o = j < 8; if (motte(MO[j], t - (o ? H : SALUT), o ? p.x : x, p.y, o ? p.z : z, m)) terre(e, w, m, sol(e, o ? p.x : x, o ? p.z : z), 0, 0, 0, 0); }
		}
		private static void course(Etat e, int i, float u, float s, Vector3f o) {
			Vector3f p = e.de[i], g = e.vers[i]; float nx = g.z - p.z, nz = p.x - g.x, l = Math.max(.01f, (float) Math.hypot(nx, nz)), q = s * .45f + 2.2f * sin(u * PI) * (i % 2 == 1 ? 1 : -1) * Math.min(1, l / 30); p.lerp(g, u, o); o.x += nx / l * q; o.z += nz / l * q; float y = relief(e, o.x, o.z); o.y = (Float.isNaN(y) || Math.abs(y - o.y) > 14 ? o.y : y) + .12f;
		}
		private static void rails(Etat e, Toile w, int i, float t, Vector3f a, Vector3f b, Vector3f c) {
			float t0 = 2.5f + i % 4 * .05f, H = trappe(i), k = cl((t - t0) / (H - t0 + .12f)), al = k > 0 ? 1 - S(H + .3f, H + .9f, t) : 0, kk = k * k * (3 - 2 * k); if (al <= 0) return;
			for (int s = -1; s < 2; s += 2) { int d = s; trainee(w, (u, o) -> course(e, i, u, d, o), Math.max(0, kk - .55f), kk, 26, .13f, 1, .55f, .14f, al); trainee(w, (u, o) -> course(e, i, u, d, o), Math.max(0, kk - .3f), kk, 14, .05f, 1, .95f, .7f, al); }
			for (int j = 0; j < 16; j++) { float u = kk - j * .028f; if (u < 0) break; course(e, i, u, -1, a); course(e, i, u, 1, b); float o = .6f * al * (1 - j / 16f); seg(w, a, b, .05f, .05f, 1, .6f, .2f, o, o); }
			if (k < 1) { course(e, i, kk, 0, a); b.set(a).add(0, 2.5f, 0); seg(w, a, b, 1.5f, .3f, 1, .7f, .3f, .9f, 0); seg(w, a, b, .5f, .1f, 1, .9f, .7f, 1, 0); }
		}
		/** Un sifflet à vapeur d'usine. */
		private static void sifflet(Toile w, Matrix4f m, float tour) {
			cylindre(w, M.VOXEL, m, 16, .62f, .75f, .5f, 0, .25f, 0, BRUN, EB); cylindre(w, M.AIRAIN, m, 12, .26f, .26f, 2.6f, 0, 1.7f, 0, LAITON, EA); cylindre(w, M.AIRAIN, m, 16, .6f, .3f, .5f, 0, 3.1f, 0, LAITON, EA); cylindre(w, M.VOXEL, m, 16, .6f, .6f, .12f, 0, 3.42f, 0, BRUN, EB); cylindre(w, M.AIRAIN, m, 8, .13f, .13f, .6f, 0, 3.6f, 0, LAITON, EA);
			cylindre(w, M.AIRAIN, m, 16, .58f, .58f, 1.5f, 0, 4.45f, 0, LAITON, EA); cylindre(w, M.AIRAIN, m, 16, .2f, .58f, .35f, 0, 5.37f, 0, LAITON, EA); cylindre(w, M.VOXEL, m, 8, .12f, .12f, .4f, 0, 5.7f, 0, BRUN, EB); rouage(w, new Matrix4f(m).translate(0, 1.9f, .3f).rotateZ(tour), 14, .035f, .2f, .1f, 3, .05f, 1);
		}
		/** Un anneau de lumière à plat dans le ciel. */
		private static void ciel(Toile w, float x, float y, float z, float r, float[] k, float al) { if (al > .01f && r > .1f) for (int i = 0; i < 4; i++) { float p = i == 0 || i == 3 ? -1 : 1, q = i < 2 ? -1 : 1; w.s(M.ANNEAU_B, x + p * r, y, z + q * r, .5f + p / 2, .5f + q / 2, k[0], k[1], k[2], Math.min(1, al)); } }
		private static void disque(Toile w, Matrix4f m, float r) { Vector3f o = m.transformPosition(0, 0, 0, new Vector3f()), a = new Vector3f(), b = m.transformPosition(r, 0, 0, new Vector3f()); for (int i = 1; i <= 28; i++) { float k = i / 28f * TAU; a.set(b); m.transformPosition(cos(k) * r, 0, sin(k) * r, b); w.s(M.VOXEL, o.x, o.y, o.z, 0, 0, .04f, .02f, .016f, 1); w.s(M.VOXEL, b.x, b.y, b.z, 0, 0, .04f, .02f, .016f, 1); w.s(M.VOXEL, a.x, a.y, a.z, 0, 0, .04f, .02f, .016f, 1); w.s(M.VOXEL, o.x, o.y, o.z, 0, 0, .04f, .02f, .016f, 1); } }
	}

	// ============================================================ 2. L'ORDRE DE CHARGE
	static final class Charge implements Scene {
		private static final float TO = ORDRE, TI = CHOC; private static final int RN = 46;
		private static final Bouffee[] VA = new Bouffee[50], VD = new Bouffee[12]; private static final Eclat[] E = gerbe(60, 0, 0, 1.2f, 0, 8, 8, .045f, .8f); private static final Motte[] MO = new Motte[28];
		static { for (int i = 0; i < 50; i++) VA[i] = new Bouffee(.9f + al() * 1.9f + (i % 5 == 0 ? .3f : 0), 0, i % 2 == 1 ? 4.3f : -4.3f, 5.2f, 0, (al() - .5f) * 1.5f, 3 + al() * 2, (al() - .5f) * 1.5f, .8f + al() * .9f, 1 + al() * .7f, .91f, .85f, .75f, .36f);
			for (int i = 0; i < 12; i++) VD[i] = new Bouffee(RUEE + al() * .45f, 0, al() - .5f, .4f, -.6f, (al() - .5f) * 3, .6f + al() * 1.2f, -2 - al() * 4, .8f + al() * .9f, .8f + al() * .6f, .91f, .82f, .69f, .42f);
			for (int i = 0; i < 28; i++) { float a = al() * TAU; MO[i] = new Motte(0, 0, .1f, 0, cos(a) * 6, 4 + al() * 8, sin(a) * 4 + 4, .14f + al() * .3f, al() * 9, 1.3f + al() * .5f, 1); } }
		@Override public float duree() { return FIN_CHARGE + .4f; }
		@Override public float fige() { return 0; }
		@Override public float suit() { return FIN_CHARGE + 1; }
		@Override public float voile(float t) { return .42f * S(.1f, 1, t) * (1 - S(6, 7.6f, t)); }
		@Override public float champ(float t) { return .12f * ex(t, RUEE, 2.5f); }
		@Override public float secousse(Etat e, float t, float pres, float loin) { float s = Math.max(coups(t, new float[] {.4f, .08f, 7}, new float[] {TO, .26f, 6}), .05f * S(1.6f, 2.4f, t) * (1 - S(2.4f, 2.6f, t))); if (t < 6) for (int i = 0; i < e.vise.length; i++) if (e.vise[i]) s = Math.max(s, Math.max(.22f * ex(t, RUEE, 3), .42f * ex(t, choc(i), 4.2f))); return s * pres; }
		@Override public void dessiner(Etat e, Toile w) {
			float t = e.t, fin = 1 - S(7.6f, 8.8f, t), fo = ex(t, TO, 4), fi = 0, up = back((t - .3f) / .8f) * (1 - S(5, 6, t)), pr = S(.8f, 2.3f, t); int n = Math.min(e.vers.length, e.voisins.length), tete = -1; Matrix4f m = new Matrix4f(); Vector3f a = new Vector3f(), b = new Vector3f();
			for (int i = n - 1; i >= 0; i--) if (e.vise[i]) tete = i; if (tete >= 0) fi = ex(t, TI + .05f, 2.8f);
			sceau(e, w, 2.6f, out((t - .1f) / .6f), t * .4f + pr * 2, 1 - S(5.4f, 6.4f, t), -.1f + .5f * pr + .6f * fo);
			if (up > .01f || t < 6) machine(e, w, t, up, pr, fo, fin);
			for (int i = 0; i < n; i++) if (e.la[i]) gardien(e, w, i, t, fo, a, b, m);
			if (tete >= 0 && t > TO) { // l'impact : la roue de choc s'ouvre au milieu des points frappés
				float x = 0, y = 0, z = 0, dx = 0, dz = 0; int k = 0; for (int i = 0; i < n; i++) if (e.vise[i] && e.vers[i].distance(e.vers[tete]) < 8) { k++; x += e.vers[i].x; y += e.vers[i].y; z += e.vers[i].z; dx += sin(e.cote[i]); dz += cos(e.cote[i]); } x /= k; y /= k; z /= k; float an = (float) Math.atan2(dx, dz); x += sin(an) * .9f; z += cos(an) * .9f;
				if (t > TI && fi > .01f) { float s = .15f + 1.05f * out((t - TI) / .35f) + .25f * (t - TI); rouage(w, m.translation(x + sin(an) * .4f, y + 2.4f, z + cos(an) * .4f).rotateY(an).scale(s).rotateZ(t * 1.6f), 40, .14f, 4.6f, .3f, 3, 1.2f * fi, 1 - S(TI + .35f, TI + .95f, t)); }
				if (t > TI && fin > .01f) { float r = 1.2f * out((t - TI) / .3f), o = fin * (1 - .5f * S(5, 8, t)), ch = S(4.6f, 7, t); tapis(e, w, M.FISSURES_NOIRES, x, z, 5.5f, 0, .04f, 1, 1, 1, d -> .9f * o * (1 - S(r - .12f, r, d))); tapis(e, w, M.FISSURES_OR, x, z, 5.5f, 0, .05f, 1, L(1, .28f, ch), L(1, .12f, ch), d -> o * (1 - S(r - .12f, r, d))); }
				ondes(e, w, t, 1, .63f, .25f, TI + .1f, x, z, 34, TI + .24f, x, z, 26); eclair(w, x + sin(an), y + 2, z + cos(an), 24 * fi, 1, .85f, .56f, fi); nappe(e, w, x, z, 20, 1, .54f, .16f, .4f * fi); }
			ondes(e, w, t, 1, .63f, .25f, .4f, 0, 0, 14, TO, 0, 0, 16); eclair(w, 0, 2, 0, 12 * fo, 1, .85f, .56f, .7f * fo * (e.moi ? .3f : 1)); nappe(e, w, 0, 0, 20, 1, .54f, .16f, (.18f + .22f * pr) * fin * S(.2f, .8f, t) * (1 - S(3, 5, t)));
		}

		/** Le manomètre géant et ses deux chaudières. */
		private static void machine(Etat e, Toile w, float t, float up, float pr, float fo, float fin) {
			float[] d = dresser(e, 5, 15, e.moi ? 11.4f : 8.4f), c = dresser(e, 3.6f, 15, 8.4f); float y = haut(e, 0, d[0]), k = d[1]; Vector3f p = new Vector3f(), n = new Vector3f();
			float h = e.moi ? -6 + 14.2f * up * (1 - S(2.75f, 3.2f, t)) : -6 + 11 * up;
			if (up > .01f && h > -4) { Matrix4f m = new Matrix4f().translate(0, y + h * k, d[0]).scale(k).rotateY(e.moi ? PI : 0).rotateX(.08f);
				m.transformDirection(n.set(0, 0, 1)).normalize(); m.transformPosition(p.set(0, 0, .12f)); float r = Math.min(1, lumiere(n, 0) + .3f), g = Math.min(1, lumiere(n, 1) + .24f), b = Math.min(1, lumiere(n, 2) + .16f);
				if (new Vector3f(w.oeil).sub(p).dot(n) > 0) for (int i = 0; i < 30; i++) for (int j = 0; j < 4; j++) { float an = (i + (j == 1 || j == 2 ? 1 : 0)) / 30f * TAU, q = j < 2 ? 2.7f : 0, x = cos(an) * q, v = sin(an) * q; m.transformPosition(x, v, .12f, p); w.s(M.PRESSION, p.x, p.y, p.z, .5f + x / 5.53f, .5f - v / 5.53f, r, g, b, 1); }
				rouage(w, new Matrix4f(m).translate(0, 0, -.12f).rotateZ(t * .3f + pr * 3), 48, .069f, 2.65f, .34f, 0, .1f + .5f * pr + .5f * fo, 1); tourner(w, M.VOXEL, new Matrix4f(m).translate(0, 0, -.25f), 32, BRUN, EB, 0, 0, 2.75f, 0, 2.75f, .3f, 2.68f, .3f);
				Matrix4f ai = new Matrix4f(m).translate(0, 0, .22f).rotateZ(PI * .75f - PI * 1.5f * (.05f + .93f * pr + .02f * pr * sin(t * 70) + .03f * fo)); decoupe(w, ai, .03f, c(.63f, .11f, .06f), c(.3f, .02f, .01f), -.16f, -.6f, .16f, -.6f, .05f, 2.1f, -.05f, 2.1f); tourner(w, M.AIRAIN, ai, 20, LAITON, EA, .3f, 0, .3f, .12f, 0, .12f);
				cylindre(w, M.AIRAIN, m, 14, .36f, .44f, 4, 0, -4.2f, -.1f, LAITON, EA); m.transformPosition(0, 0, .8f, p); halo(w, p.x, p.y, p.z, (7 + 3 * pr + 7 * fo) * k, 1, .35f, .125f, up > .5f ? .18f + .35f * pr * fin * (1 - S(5, 5.8f, t)) + .4f * fo : 0); }
			if (e.moi) return;                                                      // les chaudières sont dans son dos : ses amis les voient
			y = haut(e, 0, c[0]); k = c[1]; float feu = .35f + .45f * pr, ble = .08f + .4f * pr * pr;
			for (int i = 0; i < 2; i++) { float q = back((t - .45f - i * .12f) / .55f) * (1 - S(4.9f, 5.8f, t)), s = 1 + .05f * pr * sin(t * 34 + i * 2); if (q <= .01f) continue; Matrix4f m = new Matrix4f().translate((i == 1 ? 4.3f : -4.3f) * Math.max(.6f, k), y - 5.6f * (1 - q) * k, c[0]).scale(k * s, k, k * s); float[] so = c(.29f, .2f, .15f), es = c(.09f, .03f, .015f);
				cylindre(w, M.AIRAIN, m, 22, 1, 1, 2.8f, 0, 1.5f, 0, LAITON, EA); cylindre(w, M.AIRAIN, m, 22, .35f, 1, .6f, 0, 3.2f, 0, LAITON, EA); for (float v : new float[] {.35f, 1.5f, 2.65f}) cylindre(w, M.VOXEL, m, 22, 1.06f, 1.06f, .16f, 0, v, 0, so, es); cylindre(w, M.VOXEL, m, 10, .22f, .22f, 2, 0, 4, 0, so, es); cylindre(w, M.VOXEL, m, 12, .34f, .26f, .3f, 0, 5, 0, so, es);
				tourner(w, M.VOXEL, new Matrix4f(m).translate(0, 1, 1), 20, ZERO, c(1, feu, ble), .42f, 0, .42f, .04f, 0, .04f); m.transformPosition(0, 1, 1.2f, p); halo(w, p.x, p.y, p.z, 1.6f + pr, 1, feu, ble, .5f * pr); }
			for (Bouffee v : VA) bouffee(w, v, t, 0, y - 5.2f * (1 - k), c[0]);
		}

		private static void gardien(Etat e, Toile w, int i, float t, float fo, Vector3f a, Vector3f b, Matrix4f m) {
			boolean va = e.vise[i]; Vector3f p = e.voisins[i], de = e.de[i], ve = e.vers[i]; float an = e.cote[i], dx = sin(an), dz = cos(an), H = choc(i), t0 = 1.1f + Math.min(i, 5) * .13f, long_ = (float) Math.hypot(ve.x - de.x, ve.z - de.z), z = long_ * course(i, t), fh = va ? ex(t, H, 3.4f) : 0, ru = va ? S(2.9f, 3.05f, t) * (1 - S(H - .02f, H + .1f, t)) : 0, fin = 1 - S(FIN_CHARGE - 1.2f, FIN_CHARGE, t), v = S(1, 1.4f, t);
			// la voie à crémaillère, de ses pieds jusqu'à l'ennemi
			float kr = out((t - TO) / .42f), kd = 1 - S(5.2f, 6.2f, t); if (va && t > TO && kd > .02f) { float er = .35f + .7f * fo, eg = .16f + .35f * fo; for (int j = 0; j < RN; j++) { float k = j / (float) RN, l = L(-.9f, long_ + .4f, k); if (k >= kr) break; float x = de.x + dx * l, q = de.z + dz * l, y = haut(e, x, q) + .07f * back((kr - k) * 6) * kd - .12f * (1 - kd), pas = long_ / 45;
				m.translation(x, y, q).rotateY(an); if (j % 2 == 1) boite(w, M.VOXEL, en(m, 0, -.02f, 0, 1.5f, .06f, .16f), .29f, .2f, .15f, .1f, .04f, .02f); for (int s = -1; s < 2; s += 2) boite(w, M.AIRAIN, en(m, s * .55f, j % 2 == 1 ? .05f : 0, 0, .16f, .12f, pas * 1.02f), 1, 1, 1, er, eg, .03f); } }
			if (va && t > TO && t < 4.3f) for (int j = 0; j < 9; j++) { float l = L(.4f, long_, j / 9f), q = (t * 4 - j * .35f) % 2, al = Math.max(0, 1 - Math.abs(q - .5f) * 2) * S(TO, TO + .3f, t) * (1 - S(3.9f, 4.3f, t)); if (al > .02f) for (int s = -1; s < 2; s += 2) { au(e, de, dx, dz, l + .6f, 0, .14f, a); au(e, de, dx, dz, l, s * .42f, .14f, b); seg(w, a, b, .09f, .09f, 1, .6f, .2f, al, al); } }
			// le vrai corps du gardien, tel que le jeu vient de le dessiner
			Pose po = i < e.reel.length && e.reel[i] != null ? e.reel[i] : pose(Scene.CHARGE, e, i, t); Corps c = new Corps(p.x, p.y, p.z, e.caps[i], i < e.tailles.length ? e.tailles[i] : 1, po);
			Matrix4f g = new Matrix4f(c.m[BD]).translate(-11, 24, 0).scale(16); float[] em = null; float tour = t * 3 + 12 * Math.max(0, Math.min(t, H) - 2.95f) * (va ? 1 : 0);
			for (int j = 0; j < 8; j++) { float k = cl((t - t0 - j * .1f) / .28f), q = 1 - k * k * (3 - 2 * k), o = j * 2.4f + i; if (k <= 0 || fin < .02f) continue; float ch = .6f * ex(t, t0 + j * .1f + .28f, 5) + .75f * fh + .22f * S(2.3f, 2.6f, t) * fin; em = c(.12f + ch, .05f + .42f * ch, .01f + .06f * ch); float[] P = PIECES[j];
				m.set(g).translate(P[0] + cos(o) * 2.4f * q, P[1] - (.5f + 1.5f * hs(j + i * 3)) * 1.2f * q, P[2] + sin(o) * 2.4f * q).rotateXYZ(P[3] + q * 5, P[4] + q * 3, 0).scale(Math.max(.01f, fin));
				switch (j) { case 0 -> boite(w, M.AIRAIN, en(m, 0, 0, 0, .52f, .55f, .6f), 1, 1, 1, em[0], em[1], em[2]); case 1 -> cylindre(w, M.VOXEL, m, 16, .42f, .34f, .3f, 0, 0, 0, FONTE, em); case 2 -> cylindre(w, M.AIRAIN, m, 16, .36f, .42f, .14f, 0, 0, 0, LAITON, em);
					case 3 -> rouage(w, m.rotateZ(tour), 16, .038f, .3f, .14f, 0, .1f + .6f * S(2.3f, 2.6f, t) * fin + .6f * fh, 1); case 4 -> rouage(w, m, 12, .024f, .1f, .1f, 0, .1f + ch, 1); case 5 -> { } default -> cylindre(w, M.VOXEL, m, 8, .09f, .09f, .7f, 0, 0, 0, FONTE, em); } }
			g.transformPosition(0, .6f, 0, a); halo(w, a.x, a.y, a.z, (26 + 26 * ru + 90 * fh) / 16, 1, .54f, .16f, .7f * S(2.2f, 2.6f, t) * fin + .3f * ex(t, t0 + .9f, 4));
			// deux échappements dans le dos, et leurs flammes
			for (int s = 0; s < 2; s++) { float k = back((t - t0 - .5f - s * .1f) / .3f) * fin; if (k <= .01f) continue; m.set(c.m[CO]).translate(s == 0 ? -5 : 5, 2 + 4 * (1 - k), 6).rotateX(1.05f).scale(16 * k); cylindre(w, M.AIRAIN, m, 10, .14f, .18f, .8f, 0, 0, 0, LAITON, EA); cylindre(w, M.VOXEL, m, 10, .22f, .15f, .22f, 0, .45f, 0, FONTE, EB);
				float fe = (.25f * S(2, 2.4f, t) + 1.1f * ru + .12f * S(4.6f, 5.4f, t)) * fin; if (fe > .03f) { m.transformPosition(0, .55f, 0, a); Vector3f d = m.transformDirection(new Vector3f(0, 1, 0)).normalize(); for (int j = 0; j < 4; j++) { float h = hs((int) (t * 30) + j * 7 + i * 3 + s * 11), l = fe * (1.3f + h * 1.2f); b.set(a).add(d.x * l + (h - .5f) * .25f, d.y * l, d.z * l); w.ruban(a, b, .26f * (1 - j * .2f), .02f, .75f, (.5f + .12f * j) * .75f, (.1f + .18f * j) * .75f, 0, 0, 0); } } }
			if (ru > .05f) for (int s = -1; s < 2; s += 2) { au(e, de, dx, dz, z, s * .55f, .16f, a); au(e, de, dx, dz, Math.max(0, z - 5.5f), s * .55f, .16f, b); seg(w, a, b, .2f, .03f, 1, .6f, .18f, ru, 0); for (int j = 0; j < 4; j++) { float h = hs((int) (t * 40) + j * 5 + i + s * 9); au(e, de, dx, dz, z, s * .55f, .12f, a); b.set(a).add(-dx * (1.1f + h) + dz * (h - .5f) * 1.3f, .18f + h * .9f, -dz * (1.1f + h) - dx * (h - .5f) * 1.3f); seg(w, a, b, .04f, .01f, 1, .85f, .5f, 1, 0); } }
			if (va && t < 5) for (Bouffee d : VD) { float k = t - d.t(); if (k > 0) { float x = d.vx(), y = d.vz(); bouffee(w, new Bouffee(d.t(), 0, 0, d.y(), 0, x * dz + y * dx, d.vy(), -x * dx + y * dz, d.s(), d.vie(), d.r(), d.g(), d.b(), d.o()), t, de.x - dx * .6f + dz * d.x(), de.y, de.z - dz * .6f - dx * d.x()); } }
			if (t < 8 || p.distance(w.oeil) < 24) regard(w, c, 1, .9f * v * fin, 6 + 7 * v + 16 * fo, v > .4f ? ROUGE : AMBRE, (.45f + .4f * v) * v * fin, 20 + 18 * v + 30 * fo, BRAISE);
			if (va && t > H) { float x = ve.x + dx, q = ve.z + dz; etincelles(w, E, t - H, x, ve.y, q, 1, .92f, .65f, 1, .42f, .08f, .05f); ondes(e, w, t, 1, .63f, .25f, H, x, q, 9); for (Motte d : MO) if (t < H + 2) { Motte r = new Motte(0, 0, .1f, 0, d.vx() * dz + d.vz() * dx, d.vy(), -d.vx() * dx + d.vz() * dz, d.s(), d.w(), d.vie(), 1); if (motte(r, t - H, x, ve.y, q, m)) terre(e, w, m, sol(e, x, q), 0, 0, 0, 0); } }
			// la couronne des trente secondes : une dent s'envole par seconde
			float kc = back((t - 5 - Math.min(i, 5) * .08f) / .4f) * fin; if (kc <= .02f) return; float s = Math.max(0, t - COURONNE); int perdues = Math.min(30, (int) s), reste = 30 - perdues; float a0 = s - perdues, y = haut(e, p.x, p.z); if (Math.abs(y - p.y) > 1.2f) y = p.y;
			m.translation(p.x, y + .1f, p.z).rotateX(-PI / 2).rotateZ(t * .6f).scale(kc); if (reste > 0) roue(w, m, 30, .045f, 1.05f, .07f, 0, perdues, 30, false, .57f, .275f, .06f, null);
			if (s > 0 && perdues < 30) { float q = t * .6f + perdues * TAU / 30, r = 1.4f + a0 * .9f; a.set(p.x + cos(q) * r, y + .15f + 2.2f * a0 - 2.4f * a0 * a0, p.z - sin(q) * r); b.set(a).add(0, .16f, 0); seg(w, a, b, .09f * (1 - a0), .09f * (1 - a0), 1, .8f, .4f, 1, 1); }
		}
		/** Un point de la voie : l blocs après le départ, c blocs sur le côté, h au-dessus du sol. */
		private static void au(Etat e, Vector3f de, float dx, float dz, float l, float c, float h, Vector3f o) { o.set(de.x + dx * l + dz * c, 0, de.z + dz * l - dx * c); o.y = haut(e, o.x, o.z) + h; }
		private static final float[] FONTE = c(.42f, .35f, .29f), ROUGE = {1, .42f, .125f};
		/** Les pièces du gant-bélier : place et orientation finales. */
		private static final float[][] PIECES = {{0, .05f, 0, 0, 0}, {0, .42f, 0, 0, 0}, {0, .62f, 0, 0, 0}, {0, .2f, 0, PI / 2, 0}, {-.3f, .05f, 0, 0, PI / 2}, {0, 0, 0, 0, 0}, {.2f, -.35f, .2f, 0, 0}, {-.2f, -.35f, -.2f, 0, 0}};
	}
}
