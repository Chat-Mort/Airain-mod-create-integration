package fr.chatmort.airain.effets.scene;

import static fr.chatmort.airain.effets.scene.SceneJugement.*;

import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import fr.chatmort.airain.effets.scene.SceneJugement.Etat;
import fr.chatmort.airain.effets.scene.SceneJugement.Terre;
import fr.chatmort.airain.effets.scene.SceneJugement.Voxels;
import fr.chatmort.airain.effets.scene.Toile.M;

/** 2.0 : les gestes de dessin communs aux cinq scènes : traits, boîtes, anneaux au sol, murs de lumière, particules. */
final class Pinceau {
	private Pinceau() {}
	static final float PI = 3.1415927f, TAU = PI * 2;

	// ------------------------------------------------------------ partition
	/** Le plus fort des coups passés : {instant, force, vitesse d'extinction}. */
	static float coups(float t, float[]... l) { float s = 0; for (float[] c : l) if (t > c[0]) s = Math.max(s, c[1] * exp(-(t - c[0]) * c[2])); return s; }
	static float vite(float x) { return x * x * x; }

	// ------------------------------------------------------------ traits de lumière
	static void seg(Toile w, Vector3f a, Vector3f b, float w0, float w1, float r, float g, float bl, float a0, float a1) {
		w.ruban(a, b, w0, w1, r * a0, g * a0, bl * a0, r * a1, g * a1, bl * a1);
	}
	interface Courbe { void en(float u, Vector3f o); }
	/** Une traînée le long d'une courbe, de t0 (fine, éteinte) à t1 (large, vive). */
	static void trainee(Toile w, Courbe f, float t0, float t1, int n, float l, float r, float g, float b, float al) {
		Vector3f p = new Vector3f(), q = new Vector3f(); f.en(t0, p);
		for (int i = 1; i <= n; i++) { float k = i / (float) n, k0 = k - 1f / n; f.en(t0 + (t1 - t0) * k, q); seg(w, p, q, l * k0, l * k, r, g, b, al * k0, al * k); p.set(q); }
	}

	// ------------------------------------------------------------ boîtes
	static final float[][] PLEIN = {{0, 0, 1, 1}, {0, 0, 1, 1}};
	/** Une boîte de couleur unie ou texturée : couleur × lumière du lieu + lueur propre. */
	static void boite(Toile w, M m, Matrix4f t, float r, float g, float b, float er, float eg, float eb) {
		w.cube(m, t, false, m == M.VOXEL ? null : PLEIN, (f, n, k) -> { k[0] = Math.min(1, r * lumiere(n, 0) + er); k[1] = Math.min(1, g * lumiere(n, 1) + eg); k[2] = Math.min(1, b * lumiere(n, 2) + eb); k[3] = 1; });
	}
	/** Une boîte de couleur sans ombre. dos : seulement ses faces cachées (contour). */
	static void lueur(Toile w, M m, Matrix4f t, boolean dos, float r, float g, float b, float a) {
		if (a > .004f) w.cube(m, t, dos, m == M.OMBRE ? PLEIN : null, (f, n, k) -> { k[0] = r; k[1] = g; k[2] = b; k[3] = Math.min(1, a); });
	}
	static Matrix4f en(Matrix4f base, float x, float y, float z, float sx, float sy, float sz) { return new Matrix4f(base).translate(x, y, z).scale(sx, sy, sz); }

	/** Un morceau du vrai sol, en (x, y, z), avec la chaleur du coup par-dessus. */
	static void terre(Etat e, Toile w, Matrix4f m, Terre s, float r, float g, float b, float dessus) {
		w.cube(M.BLOC, m, false, s.bloc(), (f, n, k) -> { for (int i = 0; i < 3; i++) k[i] = Math.min(1, SceneJugement.terrain(n, i, e.jour) * (f == 2 ? s.herbe()[i] : 1)); k[3] = 1; });
		if (r > .01f || b > .01f) w.cube(M.LUM, m, false, null, (f, n, k) -> { float q = f == 2 ? dessus : 1; k[0] = Math.min(1, r * q); k[1] = Math.min(1, g * q); k[2] = Math.min(1, b * q); k[3] = 1; });
	}
	static Terre sol(Etat e, float x, float z) { return e.matiere == null ? new Terre(e.bloc, e.herbe) : e.matiere.en(x, z); }

	// ------------------------------------------------------------ au sol
	interface Voile { float a(float rayon); }
	/** Une image carrée posée sur le sol, qui épouse les marches du terrain. */
	static void tapis(Etat e, Toile w, M m, float cx, float cz, float demi, float rot, float dy, float r, float g, float b, Voile voile) {
		float c = cos(rot), s = sin(rot), pas = demi > 7 ? .5f : 1 / 3f;
		int n = (int) Math.ceil(demi * 1.02f / pas);
		float[] al = new float[4], us = new float[4], vs = new float[4];
		for (int i = -n; i < n; i++) for (int j = -n; j < n; j++) {
			float mx = (i + .5f) * pas, mz = (j + .5f) * pas;
			if (mx * mx + mz * mz > demi * demi * 1.08f) continue;
			float y = e.sol.y(cx + mx, cz + mz), max = 0;
			if (Float.isNaN(y)) continue;
			for (int k = 0; k < 4; k++) { float x = (i + (k == 1 || k == 2 ? 1 : 0)) * pas, z = (j + (k > 1 ? 1 : 0)) * pas; us[k] = (x * c - z * s) / demi; vs[k] = (x * s + z * c) / demi;
				al[k] = cl(voile.a((float) Math.sqrt(us[k] * us[k] + vs[k] * vs[k]))); max = Math.max(max, al[k]); }
			if (max < .004f) continue;
			for (int k = 0; k < 4; k++) w.s(m, cx + (i + (k == 1 || k == 2 ? 1 : 0)) * pas, y + dy, cz + (j + (k > 1 ? 1 : 0)) * pas, .5f + us[k] * .5f, .5f + vs[k] * .5f, r, g, b, al[k]);
		}
	}
	/** Un anneau de lumière au sol, de rayon r. */
	static void anneau(Etat e, Toile w, float cx, float cz, float r, float dy, float cr, float cg, float cb, float al) {
		if (al <= .004f || r < .02f) return;
		float[] y = new float[4];
		for (int s = 0; s < 72; s++) for (int j = 0; j < 4; j++) {
			float a0 = s / 72f * TAU, a1 = (s + 1) / 72f * TAU, q0 = .56f + j * .11f, q1 = q0 + .11f; boolean ok = true;
			for (int k = 0; k < 4 && ok; k++) { float a = k == 1 || k == 2 ? a1 : a0, q = k > 1 ? q1 : q0; y[k] = e.sol.y(cx + cos(a) * q * r, cz + sin(a) * q * r); ok = !Float.isNaN(y[k]) && Math.abs(y[k] - y[0]) < 1.05f; }
			if (!ok) continue;
			for (int k = 0; k < 4; k++) { float a = k == 1 || k == 2 ? a1 : a0, q = k > 1 ? q1 : q0;
				w.s(M.ANNEAU_B, cx + cos(a) * q * r, y[k] + dy, cz + sin(a) * q * r, .5f + cos(a) * q * .5f, .5f + sin(a) * q * .5f, cr, cg, cb, Math.min(1, al)); }
		}
	}
	/** Un mur de lumière bas qui court sur le sol. */
	static void mur(Etat e, Toile w, float cx, float cz, float r, float h, float cr, float cg, float cb, float a) {
		if (a <= .004f || r < .02f) return;
		for (int i = 0; i < 64; i++) { float a0 = i / 64f * TAU, a1 = (i + 1) / 64f * TAU, x0 = cx + cos(a0) * r, z0 = cz + sin(a0) * r, x1 = cx + cos(a1) * r, z1 = cz + sin(a1) * r, y0 = e.sol.y(x0, z0), y1 = e.sol.y(x1, z1);
			if (Float.isNaN(y0) || Float.isNaN(y1) || Math.abs(y0 - y1) > 1.05f) continue;
			w.s(M.MUR_B, x0, y0, z0, i / 16f, 1, cr, cg, cb, a); w.s(M.MUR_B, x1, y1, z1, (i + 1) / 16f, 1, cr, cg, cb, a);
			w.s(M.MUR_B, x1, y1 + h, z1, (i + 1) / 16f, 0, cr, cg, cb, a); w.s(M.MUR_B, x0, y0 + h, z0, i / 16f, 0, cr, cg, cb, a); }
	}
	/** Un tube de lumière transformé par t : rayon r0 en bas, r1 en haut, hauteur h le long de +y. */
	static void tube(Toile w, Matrix4f t, float r0, float r1, float h, float rep, float cr, float cg, float cb, float a) {
		if (a <= .004f) return;
		Vector3f p = new Vector3f();
		for (int i = 0; i < 40; i++) for (int s = 0; s < 4; s++) {
			float q = (i + (s == 1 || s == 2 ? 1 : 0)) / 40f, an = q * TAU, haut = s > 1 ? 1 : 0, r = haut > 0 ? r1 : r0;
			t.transformPosition(cos(an) * r, haut * h, sin(an) * r, p);
			w.s(M.MUR_B, p.x, p.y, p.z, q * rep, 1 - haut, cr, cg, cb, Math.min(1, a));
		}
	}

	// ------------------------------------------------------------ étincelles
	/** ou = 0 : place fixe ; sinon le numéro (à partir de 1) d'un ennemi touché, dont (x, y, z) est l'écart. */
	record Eclat(float t, int ou, float x, float y, float z, float vx, float vy, float vz, float g, float vie, float l, float f) {}
	private static void place(Eclat p, float a, float ox, float oy, float oz, float sol, Vector3f o) {
		float d = p.f > 0 ? (1 - exp(-p.f * a)) / p.f : a;
		o.set(ox + p.x + p.vx * d, Math.max(sol, oy + p.y + p.vy * d + p.g * a * a / 2), oz + p.z + p.vz * d);
	}
	static void eclats(Etat e, Toile w, Eclat[] l, float t, float r1, float g1, float b1, float r2, float g2, float b2, float tr) {
		Vector3f A = new Vector3f(), B = new Vector3f();
		for (Eclat p : l) {
			float a = t - p.t;
			if (a <= 0 || a > p.vie || p.ou > e.voisins.length) continue;
			Vector3f o = p.ou == 0 ? null : e.voisins[p.ou - 1];
			float ox = o == null ? 0 : o.x, oy = o == null ? 0 : o.y, oz = o == null ? 0 : o.z;
			place(p, a, ox, oy, oz, oy + .03f, A); place(p, Math.max(0, a - tr), ox, oy, oz, oy + .03f, B);
			float q = 1 - a / p.vie;
			w.ruban(B, A, p.l * .3f, p.l * (.4f + q), 0, 0, 0, r1 * q, g1 * q, b1 * q);
		}
	}

	// ------------------------------------------------------------ l'arme en cubes
	/** L'arme pixel par pixel, poignée à l'origine (base = sa hauteur dans la texture), lame vers +y. */
	static void arme(Toile w, Voxels o, Matrix4f t, float px, float base, float r, float g, float b, float al) {
		px *= o.px;
		Matrix4f m = new Matrix4f();
		for (int i = 0; i < o.n; i++) {
			final int v = i;
			m.set(t).translate(o.v[i] * px, (o.haut[i] - base) * o.lg * px, 0).rotate(Q0).scale(px, px, px * 1.4f);
			w.cube(M.VOXEL, m, false, null, (f, n, k) -> { k[0] = Math.min(1, o.cr[v] * lumiere(n, 0)); k[1] = Math.min(1, o.cv[v] * lumiere(n, 1)); k[2] = Math.min(1, o.cb[v] * lumiere(n, 2)); k[3] = 1; });
			if (al <= .01f) continue;
			m.scale(1.7f, 1.7f, .43f);
			w.cube(M.LUM, m, true, null, (f, n, k) -> { k[0] = r; k[1] = g; k[2] = b; k[3] = Math.min(1, al); });
		}
	}

	static Quaternionf axe(float a, float x, float y, float z) { return new Quaternionf().rotationAxis(a, x, y, z); }
}
