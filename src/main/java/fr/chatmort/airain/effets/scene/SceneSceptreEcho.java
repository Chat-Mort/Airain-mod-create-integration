package fr.chatmort.airain.effets.scene;

import static fr.chatmort.airain.effets.scene.Pinceau.*;
import static fr.chatmort.airain.effets.scene.SceneChant.filet;
import static fr.chatmort.airain.effets.scene.SceneGardien.*;
import static fr.chatmort.airain.effets.scene.SceneJugement.*;
import static fr.chatmort.airain.effets.scene.SceneTrone.*;

import org.joml.Matrix4f;
import org.joml.Vector3f;

import fr.chatmort.airain.effets.scene.SceneJugement.Etat;
import fr.chatmort.airain.effets.scene.Toile.M;

/**
 * 2.0 : le sceptre arcanique, d'après l'aperçu validé par Liam le 31 décembre 2026 : l'onde sonique, le sort amplifié et l'écoute.
 * L'origine est aux pieds de celui qui tient le sceptre, qui regarde vers +z ; e.pente = de combien il vise vers le haut (radians).
 */
public final class SceneSceptreEcho {
	private SceneSceptreEcho() {}

	/** Tout ce qui est dessiné entre « debut » et « finir » est incliné vers là où il vise, autour de sa poitrine. */
	private static final class Visee {
		final Toile w; final int[] n; final float y, a; final Vector3f oeil, droite, haut;
		Visee(Toile w, float y, float a) { this.w = w; this.y = y; this.a = a; n = w.n.clone(); oeil = new Vector3f(w.oeil); droite = new Vector3f(w.droite); haut = new Vector3f(w.haut); vers(w.oeil); w.droite.rotateX(a); w.haut.rotateX(a); }
		/** Un point du monde, dans le repère incliné. */
		Vector3f vers(Vector3f p) { p.y -= y; p.rotateX(a); p.y += y; return p; }
		Vector3f monde(Vector3f p) { p.y -= y; p.rotateX(-a); p.y += y; return p; }
		void finir() {
			float c = cos(a), s = sin(a);
			for (int m = 0; m < n.length; m++) { float[] d = w.d[m]; for (int i = n[m]; i < w.n[m]; i += 9) { float v = d[i + 1] - y, z = d[i + 2]; d[i + 1] = y + v * c + z * s; d[i + 2] = z * c - v * s; } }
			w.oeil.set(oeil); w.droite.set(droite); w.haut.set(haut);
		}
	}
	/** Le cristal du sceptre : au bout du vrai sceptre pour ses amis, au bord de l'écran pour ses propres yeux. */
	/** À la 1re personne : la tête du sceptre tenu à l'écran (tenue par GestesClient), et l'écart entre le champ du monde et celui de la main. */
	public static final Vector3f TETE = new Vector3f(.51f, .18f, -1.21f); public static float CHAMP = 1;
	static Vector3f cristal(Etat e, Toile w) {
		if (e.arme != null) return e.arme.transformPosition(0, 1.3f, 0, new Vector3f());
		if (!e.moi) return new Vector3f(e.lanceur).add(-.45f, 1.7f, .7f);
		Vector3f a = w.droite.cross(w.haut, new Vector3f()), v = TETE; float x = v.x * CHAMP, y = v.y * CHAMP; return new Vector3f(w.oeil).add(w.droite.x * x + w.haut.x * y + a.x * v.z, w.droite.y * x + w.haut.y * y + a.y * v.z, w.droite.z * x + w.haut.z * y + a.z * v.z);
	}
	/** Un croissant de lune dans le plan y, z de « t », épais selon x. */
	private static void croissant(Toile w, M mat, Matrix4f t, float r, float ep, float demi, float[] c, float[] em, float al) {
		int n = 28; float a0 = .42f * PI; Vector3f[] p = {new Vector3f(), new Vector3f(), new Vector3f(), new Vector3f()}; Vector3f d = new Vector3f(), v = new Vector3f();
		for (int i = 0; i < n; i++) { float a = L(-a0, a0, i / (float) n), b = L(-a0, a0, (i + 1) / (float) n), ra = r - bord(a / a0, ep), rb = r - bord(b / a0, ep), am = (a + b) / 2;
			for (int f = 0; f < 4; f++) {
				switch (f) { case 0, 1 -> { float x = f == 0 ? demi : -demi; t.transformPosition(x, sin(a) * r, cos(a) * r, p[0]); t.transformPosition(x, sin(b) * r, cos(b) * r, p[1]); t.transformPosition(x, sin(b) * rb, cos(b) * rb, p[2]); t.transformPosition(x, sin(a) * ra, cos(a) * ra, p[3]); d.set(f == 0 ? 1 : -1, 0, 0); }
					default -> { float q = f == 2 ? 1 : -1, x0 = f == 2 ? r : ra, x1 = f == 2 ? r : rb; t.transformPosition(-demi, sin(a) * x0, cos(a) * x0, p[0]); t.transformPosition(demi, sin(a) * x0, cos(a) * x0, p[1]); t.transformPosition(demi, sin(b) * x1, cos(b) * x1, p[2]); t.transformPosition(-demi, sin(b) * x1, cos(b) * x1, p[3]); d.set(0, sin(am) * q, cos(am) * q); } }
				t.transformDirection(d).normalize(); if (mat == M.VOXEL && w.oeil.sub(p[0], v).dot(d) <= 0) continue;
				float R = c[0], G = c[1], B = c[2]; if (mat == M.VOXEL) { R = Math.min(1, R * lumiere(d, 0) + em[0]); G = Math.min(1, G * lumiere(d, 1) + em[1]); B = Math.min(1, B * lumiere(d, 2) + em[2]); }
				for (Vector3f q : p) w.s(mat, q.x, q.y, q.z, 0, 0, R, G, B, al); } }
	}
	private static float bord(float k, float ep) { return ep * (float) Math.pow(Math.max(0, cos(k * PI / 2)), .8) + .015f; }
	/** Un cristal à huit faces. */
	private static void octaedre(Toile w, Matrix4f t, float[] c, float[] em) {
		Vector3f h = t.transformPosition(0, 1, 0, new Vector3f()), b = t.transformPosition(0, -1, 0, new Vector3f()), o = t.transformPosition(0, 0, 0, new Vector3f()), p = t.transformPosition(1, 0, 0, new Vector3f()), q = new Vector3f(), u = new Vector3f(), v = new Vector3f(), n = new Vector3f();
		for (int i = 1; i < 5; i++) { t.transformPosition(cos(i * PI / 2), 0, sin(i * PI / 2), q);
			for (int k = 0; k < 2; k++) { Vector3f s = k == 0 ? h : b; p.sub(s, u); q.sub(s, v); u.cross(v, n).normalize(); if (n.dot(s.sub(o, u)) < 0) n.negate(); if (w.oeil.sub(s, u).dot(n) <= 0) continue; float R = Math.min(1, c[0] * lumiere(n, 0) + em[0]), G = Math.min(1, c[1] * lumiere(n, 1) + em[1]), B = Math.min(1, c[2] * lumiere(n, 2) + em[2]);
				w.s(M.VOXEL, s.x, s.y, s.z, 0, 0, R, G, B, 1); w.s(M.VOXEL, p.x, p.y, p.z, 0, 0, R, G, B, 1); w.s(M.VOXEL, q.x, q.y, q.z, 0, 0, R, G, B, 1); w.s(M.VOXEL, q.x, q.y, q.z, 0, 0, R, G, B, 1); }
			p.set(q); }
	}
	/** L'écho d'un ennemi : sa silhouette de lumière, décalée. */
	private static final float[][] CORPS = {{8, 8, 8, 0, 28, 0}, {8, 12, 4, 0, 18, 0}, {4, 4, 12, 6, 21, 5}, {4, 4, 12, -6, 21, 5}, {3.9f, 12, 3.9f, 2, 6, 0}, {3.9f, 12, 3.9f, -2, 6, 0}};
	private static void echo(Toile w, float x, float y, float z, float cap, float s, float r, float g, float b, float al) { Matrix4f m = new Matrix4f(), t = new Matrix4f().translate(x, y, z).rotateY(cap).scale(s / 16); for (float[] p : CORPS) lueur(w, M.LUM, m.set(t).translate(p[3], p[4], p[5]).scale(p[0], p[1], p[2]), false, r * al, g * al, b * al, 1); }
	private static Eclat[] couronne(int n, float t, float v, float h, float vz, float vz2, float g, float l, float vie, float r) { Eclat[] e = new Eclat[n]; for (int i = 0; i < n; i++) { float a = al() * TAU, q = v + al() * h; e[i] = new Eclat(t, 0, cos(a) * r, sin(a) * r, 0, cos(a) * q, sin(a) * q, vz + al() * vz2, g, vie + al() * vie, l, 0); } return e; }
	/** Les étincelles d'un cercle debout : elles ne rebondissent pas sur le sol, le cercle est en l'air. */
	private static void eclats(Toile w, Eclat[] l, float t, float y, float z, float r2, float g2) {
		Vector3f a = new Vector3f(), b = new Vector3f(); for (Eclat p : l) { float s = t - p.t(); if (s <= 0 || s > p.vie()) continue; float q = 1 - s / p.vie(), u = Math.max(0, s - .05f); a.set(p.x() + p.vx() * s, y + p.y() + p.vy() * s + p.g() * s * s / 2, z + p.vz() * s); b.set(p.x() + p.vx() * u, y + p.y() + p.vy() * u + p.g() * u * u / 2, z + p.vz() * u); w.ruban(b, a, p.l() * .3f, p.l() * (.4f + q), r2 * q * .3f, g2 * q * .3f, q * .3f, .87f * q, .9f * q, q); }
	}

	// ============================================================ 3. L'ONDE SONIQUE
	/** La corde claque : le serveur frappe à cet instant. */
	public static final float CRI = 1;
	static final class Onde implements Scene {
		static final float D = 4.4f, TT = CRI, Y = 1.55f, INC = .82f; private static final float[] ZC = {2.6f, 4.6f, 6.8f, 9, 11.2f, 13.4f, 16};
		static float passe(float z) { return TT + (z - 1.4f) / 40; }
		private static final Eclat[][] E = new Eclat[7][]; private static final float[][] RV = new float[46][4]; private static final Motte[] MO = new Motte[90];
		static { for (int i = 0; i < 7; i++) E[i] = couronne(26 + i * 6, passe(ZC[i]), 3, 5, 3, 7, -6, .035f, .35f, .4f); for (float[] r : RV) { r[0] = al() * TAU; r[1] = 1.6f + al() * 14.5f; r[2] = 2 + al() * 4; r[3] = .35f + al() * .4f; }
			for (int i = 0; i < 90; i++) { float z = 2 + i / 90f * 14, s = i % 2 == 1 ? 1 : -1; MO[i] = new Motte(passe(z), s * (.3f + al() * .4f), .1f, z, s * (2 + al() * 3), 2.5f + al() * 4, al() * 3, .1f + al() * .2f, al() * 9, .9f + al() * .4f, 1); } }
		@Override public float duree() { return D; }
		@Override public float fige() { return TT; }
		@Override public float suit() { return D; }
		@Override public float temps(float r, float k) { return r < TT * k ? r / k : r - TT * k + TT; }
		@Override public float voile(float t) { return .5f * S(0, .4f, t) * (1 - S(D - 1.4f, D - .2f, t)); }
		@Override public float champ(float t) { return -.09f * S(.35f, .95f, t) * (t < TT ? 1 : 0) + .18f * ex(t, TT, 4); }
		@Override public float secousse(float t) { float s = Math.max(.34f * ex(t, TT, 5), .4f * ex(t, passe(16), 4.5f)); for (int i = 0; i < 7; i++) s = Math.max(s, (.1f + .03f * i) * ex(t, passe(ZC[i]), 7)); return s + .02f * S(.4f, .95f, t) * (1 - S(.95f, 1, t)); }
		@Override public void dessiner(Etat e, Toile w) {
			float t = e.t, f = ex(t, TT, 4.5f), ff = ex(t, passe(16), 2.8f), fin = 1 - S(D - 1.2f, D - .2f, t), ti = S(.35f, .95f, t) * (t < TT ? 1 : 0), ko = back(t / .38f) * (1 - S(2.7f, 3.3f, t)), re = cl((t - 1.9f) / .75f), z = 1.4f + (t - TT) * 40; boolean vo = t >= TT && z < 17.5f;
			Matrix4f m = new Matrix4f(); Vector3f a = new Vector3f(), b = new Vector3f(), c = new Vector3f();
			// au sol : l'eau noire, trois cercles, le sillon
			float ke = Math.max(.01f, 4.5f * out(t / .6f)); if (fin > .01f) { tapis(e, w, M.EAU, 0, 0, ke, 0, .03f, 1, 1, 1, q -> fin * S(1.02f, .95f, q)); float[] v = {.4f, .7f, 1.1f}; for (int i = 0; i < 3; i++) { float s = out((t - .08f * i) / .4f); cercleAuSol(e, w, i, 0, 0, 3 * s * (1 + .15f * f), (i % 2 == 1 ? -1 : 1) * t * v[i], .05f + .01f * i, s * (.7f + .6f * f) * fin); } }
			nappe(e, w, 0, 0, 14, .35f, .29f, 1, .35f * S(0, .5f, t) * fin + .4f * f); ondes(e, w, t, .54f, .54f, 1, TT, 0, 1, 18, passe(ZC[1]), 0, ZC[1], 9, passe(ZC[3]), 0, ZC[3], 9, passe(ZC[5]), 0, ZC[5], 9, passe(16), 0, 16, 26);
			if (Math.abs(e.pente) < .3f) for (Motte d : MO) if (motte(d, t, 0, haut(e, d.x(), d.z()), 0, m)) boite(w, M.VOXEL, m, .16f, .14f, .31f, .04f, .025f, .12f);
			// les ennemis touchés : leur écho se détache d'eux
			for (int i = 0; i < e.voisins.length; i++) { Vector3f p = e.voisins[i]; float s = t - passe(cl(p.z, 1.4f, 17)); if (t < TT || s <= 0 || s >= 1.5f) continue; float k = out(s / 1.1f), h = i < e.tailles.length ? e.tailles[i] / 1.95f : 1, cap = (float) Math.atan2(-p.x, -p.z); for (int j = 0; j < 2; j++) echo(w, p.x + (j == 1 ? 1 : -1) * (.2f + .9f * k) * cos(s * 3), p.y, p.z + .5f * k, cap, h * (1 + .12f * k), j == 1 ? .48f : .28f, j == 1 ? .36f : .72f, 1, .3f * (1 - s / 1.5f)); }

			Visee v = new Visee(w, Y, e.pente);
			// l'arc de lune et ses sept cristaux
			if (ko > .01f) { Matrix4f A = new Matrix4f().translate(0, Y + .1f, 1.15f).rotateZ(INC).scale(1, ko * (1 - .06f * ti + .05f * f * sin(t * 60)), ko * (1 + .12f * ti));
				float[] em = c(.12f + .2f * ti + .5f * f, .11f + .18f * ti + .5f * f, .42f + .2f * f); croissant(w, M.VOXEL, A, 2.5f, .62f, .08f, c(.56f, .58f, .88f), em, 1); float l = ((e.moi ? .14f : .28f) + .3f * ti + .4f * f) * .6f; croissant(w, M.LUM, A, 2.62f, .86f, .04f, c(.42f * l, .49f * l, l), ZERO, 1);
				for (int i = 0; i < 7; i++) { int q = Math.abs(i - 3); if (t < .1f + q * .05f) continue; float an = (i - 3) * .36f; octaedre(w, m.set(A).translate(0, sin(an) * 2.62f, cos(an) * 2.62f).rotateX(-an + PI / 2).scale(.09f, .3f - .045f * q, .09f), c(.66f, .61f, 1), c(.3f + .4f * f, .24f + .4f * f, .75f)); } }
			// la corde de lumière, et la flèche de runes qu'on y encoche
			Vector3f n = new Vector3f(e.moi ? -.12f : 0, Y, 0);
			if (ko > .3f) { a.set(-sin(INC) * sin(1.3f) * 2.5f * ko, Y + .1f + cos(INC) * sin(1.3f) * 2.5f * ko, 1.15f + cos(1.3f) * 2.5f * ko * (1 + .12f * ti)); b.set(-a.x, 2 * (Y + .1f) - a.y, a.z); n.z = t < TT ? L(a.z, .35f, ti) : a.z + .5f * exp(-(t - TT) * 7) * cos((t - TT) * 75);
				for (int k = 0; k < 2; k++) { float l = k == 0 ? .11f : .035f, o = k == 0 ? .3f : 1; seg(w, a, n, l, l, .72f, .82f, 1, o, o); seg(w, n, b, l, l, .72f, .82f, 1, o, o); } }
			if (t < TT && ti > .02f) { c.set(0, Y, n.z + 2.6f * ti); seg(w, n, c, .2f, .08f, .8f, .85f, 1, .25f * ti, .25f * ti); seg(w, n, c, .06f, .024f, .8f, .85f, 1, ti, ti); halo(w, 0, Y, c.z, .4f + 1.1f * ti, .9f, .92f, 1, e.moi ? .5f : 1); } else if (vo) halo(w, 0, Y, z, 2.4f + z * .16f, .9f, .92f, 1, 1);
			if (t < TT && t > .3f) for (int i = 0; i < 18; i++) { float k = (t * 1.6f + i / 18f) % 1, an = i * 2.4f + t * 9; rune(w, i, cos(an) * 1.7f * (1 - k), Y + sin(an) * 1.7f * (1 - k), 1 + 1.8f * k, .34f * (1 - k * .5f), .75f, .75f, 1, S(.3f, .5f, t) * sin(k * PI)); }
			if (vo) { for (int j = 0; j < 3; j++) { float g = t * 50 + j * TAU / 3; filet(w, (u, o) -> { float q = z - u * 6, an = q * 2.2f + g, r = (.25f + .05f * q) * (1 - u); o.set(cos(an) * r, Y + sin(an) * r, Math.max(1.2f, q)); }, 0, 1, 26, .07f, j % 2 == 1 ? .55f : .75f, j % 2 == 1 ? .8f : .6f, 1, .9f); } seg(w, a.set(0, Y, z), b.set(0, Y, Math.max(1.2f, z - 7)), .5f, .05f, .7f, .7f, 1, 1, 0); }
			// les sept cercles que l'onde traverse
			for (int i = 0; i < 7; i++) { float s = t - passe(ZC[i]), o = back((t - .35f - i * .075f) / .28f), q = s > 0 ? out(s / .5f) : 0, al = o > 0 ? cl(o) * (s > 0 ? 1 - S(.1f, .6f, s) : .85f) : 0; if (al < .01f) continue;
				float r = (i == 6 ? 3.4f : 1 + .2f * i) * o * (1 + .9f * q), ou = al * (s > 0 ? 1.3f : .55f + .35f * ti) * (e.moi ? i < 1 ? .45f : .8f : 1); int nb = i == 6 ? 3 : 2; for (int j = 0; j < nb; j++) cercle(w, i == 6 ? j : j == 0 ? 3 + i % 4 : i % 2 == 1 ? 2 : 0, m.translation(0, Y, ZC[i] + j * .05f).rotateZ((j % 2 == 1 ? -1 : 1) * (t * (1 + .3f * i) + q * 2.5f)), r * (j > 0 && i < 6 ? .62f : 1), 1, ou); }
			// anneaux de son, runes arrachées
			for (int i = 0; i < 16; i++) { float q = 2 + i * .95f, s = t - passe(q); if (s <= 0 || s >= .65f) continue; a.set(0, Y, q + s * 3); anneauDroit(w, 0, Y, a.z, (.6f + (4.2f + i * .28f) * out(s / .65f)) / 2, i % 2 == 1 ? c(.7f, .61f, 1) : c(.44f, .82f, 1), .75f * (1 - s / .65f) * pres(e, w, a)); }
			for (int i = 0; i < RV.length; i++) { float[] d = RV[i]; float s = t - passe(d[1]); if (s > 0 && s < 1) { float q = .5f + d[2] * out(s); rune(w, i, cos(d[0]) * q * 1.2f, Y + sin(d[0]) * q, d[1] + s * 3, d[3], .72f, .72f, 1, 1 - s); } }
			// la lune s'imprime au bout, puis l'écho revient dans le cristal
			float kl = out((t - passe(16)) / .4f) * (1 - S(2.1f, 2.8f, t)); if (kl > .01f) { cercle(w, 0, m.translation(0, 4.6f, 18.4f).rotateY(PI).rotateZ(t * .5f), 4.75f * kl, 1, kl); lune(w, 0, 4.6f, 18.5f, 2.9f * kl, .8f * kl); }
			if (re > 0 && re < 1) { float q = L(16, .8f, re * re * (3 - 2 * re)); for (int j = 0; j < 4; j++) { int g = j; filet(w, (u, o) -> { float x = Math.min(17, q + u * 4.5f), an = x * 1.5f - t * 14 + g * TAU / 4, r = (.12f + .09f * x) * (1 - .5f * u); o.set(cos(an) * r, Y + sin(an) * r, x); }, 0, 1, 24, .05f, .5f, .85f, 1, .8f * (1 - S(.92f, 1, re))); } halo(w, 0, Y, q, 2.2f, .6f, .7f, 1, .8f * (e.moi ? S(1.5f, 5, q) : 1)); }
			float fe = ex(t, 2.65f, 3); boolean de = t < 1.3f, la = t < 2.4f; halo(w, 0, de ? Y : la ? 3 : Y, de ? 1.8f : la ? 16.5f : .9f, de ? 11 * f : la ? 15 * ff : 5 * fe, .78f, .77f, 1, (de ? f : la ? ff : .7f * fe) * (e.moi && (de || !la) ? .35f : 1));
			halo(w, 0, Y, 1.2f, 5, .42f, .44f, 1, (e.moi ? .08f : .3f) * S(.1f, .6f, t) * (1 - S(2.7f, 3.3f, t))); for (int i = 0; i < 7; i++) eclats(w, E[i], t, Y, ZC[i], .45f, .4f);
			v.finir();
		}
		private static void anneauDroit(Toile w, float x, float y, float z, float r, float[] k, float al) { if (al > .01f) for (int i = 0; i < 4; i++) { float p = i == 0 || i == 3 ? -1 : 1, q = i < 2 ? -1 : 1; w.s(M.ANNEAU_B, x + p * r, y + q * r, z, .5f + p / 2, .5f - q / 2, k[0], k[1], k[2], Math.min(1, al)); } }
		private static void lune(Toile w, float x, float y, float z, float r, float al) { for (int i = 0; i < 4; i++) { float p = i == 0 || i == 3 ? -1 : 1, q = i < 2 ? -1 : 1; w.s(M.LUNE_CRATERES, x + p * r, y + q * r, z, .5f - p / 2, .5f - q / 2, .87f, .89f, 1, Math.min(1, al)); } }
	}

	// ============================================================ 4. LE SORT AMPLIFIÉ
	/** Le sort part ; il traverse les trois lentilles ; il frappe. e.force = la distance où il frappe (0 : il se perd au loin). */
	static final float DEPART = 1.42f, T0 = 1.55f, TF = 2.75f; private static final float YS = 1.45f; private static final float[] LZ = {2.1f, 3.5f, 5}, PZT = {1.86f, 2.06f, 2.28f};
	/** Combien de fois plus vite que l'aperçu le sort traverse les lentilles, pour ne pas traîner derrière le vrai sort. */
	public static final float VITESSE_SORT = 2;
	/** Secondes entre le lancer et l'éclosion de la fleur. */
	public static final float ECLOSION = (TF - DEPART) / VITESSE_SORT;
	private static final float[][] GO = new float[60][5];
	static { for (float[] g : GO) { g[0] = al() * TAU; g[1] = 3 + al() * 6; g[2] = .2f + al() * 3.4f; g[3] = al(); g[4] = .45f + al() * .3f; } }

	static final class Sort implements Scene {
		static final float D = 5.6f; private static final Eclat[] E = gerbe(150, TF, 0, .8f, 0, 7, 9, .04f, .8f); private static final Eclat[][] EL = new Eclat[3][];
		static { for (int i = 0; i < 3; i++) EL[i] = couronne(24, PZT[i], 4, 0, 2, 0, -3, .03f, .3f, .6f); }
		@Override public float duree() { return D; }
		@Override public float fige() { return 0; }
		@Override public float suit() { return 0; }
		@Override public float temps(float r, float k) { return r < ECLOSION ? DEPART + r * VITESSE_SORT : TF + r - ECLOSION; }
		@Override public float voile(float t) { return .3f * S(DEPART, 1.7f, t) * (1 - S(4, 5, t)); }
		@Override public float secousse(Etat e, float t, float pres, float loin) { float s = .05f * ex(t, T0, 9); for (int i = 0; i < 3; i++) s = Math.max(s, (.07f + .04f * i) * ex(t, PZT[i], 8)); return Math.max(s * pres, e.force > 0 ? .45f * ex(t, TF, 4.2f) * loin : 0); }
		private static float ou(float t, float ze) { return t < T0 ? .5f : t < PZT[0] ? L(.7f, LZ[0], (t - T0) / (PZT[0] - T0)) : t < PZT[1] ? L(LZ[0], LZ[1], (t - PZT[0]) / (PZT[1] - PZT[0])) : t < PZT[2] ? L(LZ[1], LZ[2], (t - PZT[1]) / (PZT[2] - PZT[1])) : L(LZ[2], ze, (float) Math.pow((t - PZT[2]) / (TF - PZT[2]), 1.4)); }
		@Override public void dessiner(Etat e, Toile w) {
			boolean touche = e.force > 0; float t = e.t, ze = touche ? e.force : 26, pr = Math.min(1, ze / 7), f = touche ? ex(t, TF, 2.8f) : 0, fin = 1 - S(D - .8f, D, t); Matrix4f m = new Matrix4f(); Vector3f a = new Vector3f(), b = new Vector3f();
			Vector3f cib = touche && e.vers.length > 0 ? e.vers[0] : new Vector3f(0, haut(e, 0, ze), ze);
			float zs = ou(Math.min(t, TF), ze / pr) * pr, gr = .09f + .09f * out((t - PZT[0]) / .12f) + .12f * out((t - PZT[1]) / .12f) + .2f * out((t - PZT[2]) / .14f);
			Visee v = new Visee(w, YS, e.pente);
			for (int i = 0; i < 3; i++) { int n = i; float ne = i > 0 ? PZT[i] : T0 - .15f; if (t <= ne || t >= TF) continue; float an = t * 9 + i * PI, r = i > 0 ? (.25f + .75f * out((t - ne) / .25f)) * (1 - S(TF - .1f, TF, t) * .7f) : 0, x = L(e.moi ? .35f : .3f, 0, S(T0, PZT[0], t)), y = L(YS - .15f, YS, S(T0, PZT[0], t)), l = gr * (i > 0 ? .62f : 1); float[] k = i == 0 ? c(.63f, .44f, 1) : i == 1 ? c(.28f, .72f, 1) : c(.69f, .38f, 1);
				a.set(x + cos(an) * r, y + sin(an) * r, zs); trainee(w, (u, o) -> { float q = an - (1 - u) * 2.2f; o.set(x + cos(q) * r, y + sin(q) * r, Math.max(.6f, zs - 2.4f * (1 - u))); }, 0, 1, 12, gr * (n > 0 ? .55f : .9f), n == 1 ? .35f : .7f, n == 1 ? .8f : .45f, 1, .9f); halo(w, a.x, a.y, a.z, gr * (i > 0 ? 5 : 8), k[0], k[1], k[2], .9f); halo(w, a.x, a.y, a.z, l * 2.6f, i == 0 ? 1 : k[0] + .3f, i == 0 ? 1 : k[1] + .2f, 1, 1); }
			for (int i = 0; i < 3; i++) { float o = back((t - 1.5f - i * .07f) / .22f), s = t - PZT[i], q = s > 0 ? out(s / .45f) : 0, al = cl(o) * (s > 0 ? 1 - S(.05f, .45f, s) : .8f); if (o < .01f || al < .01f || t < 1.5f + i * .07f) continue; float r = (.75f + .375f * i) * o * (1 + .8f * q);
				for (int j = 0; j < 2; j++) cercle(w, j == 0 ? 3 + i : i == 2 ? 0 : i == 1 ? 2 : 1, m.translation(0, YS, LZ[i] * pr + j * .06f).rotateZ((j == 1 ? -1 : 1) * (t * 2 + (s > 0 ? s * 5 : 0))), r * (j == 1 ? 1 : .6f), 1, al * (s > 0 ? 1.3f : .75f) * (e.moi && i == 0 ? .6f : 1)); eclats(w, EL[i], t, YS, LZ[i] * pr, .5f, .4f); }
			v.finir();
			if (!touche) return;
			// la fleur de cristal éclôt, puis se brise en mana qui revient vers le sceptre
			float br = S(3.95f, 4.35f, t); Vector3f d = new Vector3f(), y1 = new Vector3f(0, 1, 0); float[] em = c(.1f + .8f * f + .5f * br, .08f + .75f * f + .5f * br, .42f + .25f * f);
			if (t > TF && br < .98f) for (int i = 0; i < 34; i++) { float n = i / 34f, h = TF + .02f + n * .18f, k = back((t - h) / .22f), el = 1.5f - 1.35f * n, an = i * 2.4f, l = (2.7f - 1.4f * n) * (.8f + .4f * hs(i)) * k * (1 - br), g = .17f * (1 - br) + .05f * f; if (t < h || l < .02f) continue; d.set(cos(an) * cos(el), sin(el), sin(an) * cos(el));
				m.translation(cib.x + d.x * l * .55f, cib.y + .05f + d.y * l * .55f, cib.z + d.z * l * .55f).rotate(new org.joml.Quaternionf().rotationTo(y1, d)).scale(g, l * .55f, g); octaedre(w, m, i % 3 != 0 ? c(.56f, .55f, 1) : c(.79f, .61f, 1), em); }
			float[] vi = {.4f, .7f, .3f}; for (int i = 0; i < 3; i++) { float s = out((t - TF - .05f * i) / .35f) * (1 - S(4.1f, 4.9f, t)); cercleAuSol(e, w, i == 2 ? 0 : i + 1, cib.x, cib.z, 3.2f * s, (i % 2 == 1 ? -1 : 1) * t * vi[i], .05f + .01f * i, s * (.8f + .5f * f)); }
			ondes(e, w, t, .56f, .55f, 1, TF, cib.x, cib.z, 24, TF + .1f, cib.x, cib.z, 17, TF + .2f, cib.x, cib.z, 11); etincelles(w, E, t, cib.x, cib.y, cib.z, .9f, .85f, 1, .5f, .4f, 1, .05f); eclair(w, cib.x, cib.y + 1.4f, cib.z - .8f, 17 * f, .78f, .75f, 1, f); nappe(e, w, cib.x, cib.z, 9 + 9 * f, .35f, .29f, 1, .25f * fin * S(TF, TF + .2f, t) + .5f * f);
			float ap = S(3.8f, 4.3f, t) * fin; if (ap > .01f) gouttes(e, w, t, 44, ap, cib);
		}
	}
	/** Le mana coule en gouttes vers le cristal : de l'air autour, ou de la fleur brisée. */
	private static void gouttes(Etat e, Toile w, float t, int n, float ap, Vector3f fleur) {
		Vector3f B = cristal(e, w), p = new Vector3f();
		for (int i = 0; i < n; i++) { float[] g = GO[i]; float k = (t * g[4] + g[3]) % 1; Courbe F = (u, o) -> { float a = g[0] + u * 2.6f, r = g[1] * (1 - u) * (1 - u); if (fleur != null) o.set(L(B.x, fleur.x, 1 - u) + cos(g[0]) * r * .4f, fleur.y + g[2] * (1 - u) * .7f, L(B.z, fleur.z, (1 - u) * (1 - u * .2f)) + sin(g[0]) * r * .35f); else o.set(e.lanceur.x + sin(a) * r, e.lanceur.y + g[2] * (1 - u), e.lanceur.z + cos(a) * r); o.lerp(B, u * u); };
			F.en(k, p); float o = ap * sin(Math.min(1, k) * PI) * .9f * (e.moi ? S(.5f, 1.5f, p.distance(w.oeil)) : 1); trainee(w, F, Math.max(0, k - .13f), k, 6, .045f, i % 3 != 0 ? .45f : .7f, i % 3 != 0 ? .75f : .5f, 1, o); }
	}

	// ============================================================ L'ÉCOUTE : tant que le sceptre arcanique est en main
	static final class Ecoute implements Scene {
		@Override public float duree() { return 1e6f; }
		@Override public float fige() { return 1e6f; }
		@Override public float suit() { return 0; }
		@Override public void dessiner(Etat e, Toile w) {
			float t = e.t, k = S(0, .5f, t) * (1 - e.sortie); if (k < .01f) return; Vector3f B = cristal(e, w); Matrix4f m = new Matrix4f(); boolean moi = e.moi && e.arme == null;
			for (int i = 0; i < 3; i++) { float a = t * 2.2f + i * TAU / 3, r = moi ? .17f : .42f, l = moi ? .4f : 1.1f, x = B.x + cos(a) * r, y = B.y + .07f * sin(t * 2 + i) * (moi ? .5f : 1), z = B.z + sin(a) * r; float[] c = i == 1 ? c(.54f * k, .42f * k, .88f * k) : c(.35f * k, .54f * k, .85f * k); croissant(w, M.LUM, m.translation(x, y, z).rotateY(-a + PI / 2).scale(l), .17f, .075f, .02f, c, ZERO, 1); halo(w, x, y, z, moi ? .18f : .6f, .54f, .55f, 1, .7f * k); }
			gouttes(e, w, t, e.sobre ? 14 : 34, k * (moi ? .55f : .8f), null);
		}
	}
}
