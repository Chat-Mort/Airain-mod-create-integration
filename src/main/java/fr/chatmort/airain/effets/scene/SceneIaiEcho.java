package fr.chatmort.airain.effets.scene;

import static fr.chatmort.airain.effets.scene.Pinceau.*;
import static fr.chatmort.airain.effets.scene.SceneJugement.*;

import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import fr.chatmort.airain.effets.scene.SceneJugement.Etat;
import fr.chatmort.airain.effets.scene.Toile.M;

/**
 * 2.0 : l'Iai de l'Écho. Une eau noire, une éclipse sertie dans un cercle de magie. Celui qui frappe vole en éclats de miroir, ses reflets
 * écrivent une étoile de runes à travers les ennemis ; elle s'ouvre en failles, puis le croissant de lune refait le chemin à l'envers et refrappe.
 * Il part de (0, 0, 4,6) et arrive e.force blocs plus loin, vers -z.
 */
public final class SceneIaiEcho implements Scene {
	/** Départ de la ruée, ouverture des failles, réapparition du joueur, passage de la lune au plus bas. */
	public static final float D = .95f, C = 2.05f, REVIENT = 1.62f, TE = 3.05f;
	private static final float A0 = 4.6f, RM = 12.5f, RL = 2.4f, RG = 4.75f, LY = 8.2f, PVY = 10.6f, RB = 9.6f;
	private static final int N = 5;
	@Override public float duree() { return 5.2f; }
	@Override public float fige() { return D; }
	@Override public float suit() { return TE + .1f; }
	@Override public float voile(float t) { return .62f * S(0, .6f, t) * (1 - S(C, C + .12f, t) * .25f) * (1 - S(4, 5, t)); }
	@Override public float secousse(float t) { return coups(t, new float[] {D, .1f, 9}, new float[] {C, .25f, 4.5f}, new float[] {TE, .5f, 4.5f}); }

	/** L'angle du balancier de lune. */
	private static float th(float t) { float q = cl((t - 2.86f) / .38f); return L(-1.45f, 1.6f, q * q * (3 - 2 * q)); }
	/** Le moment où la lame de lune passe à cette profondeur ; force = longueur de la ruée. Sert aussi au serveur, pour frapper au bon instant. */
	public static float passe(float z, float force) {
		float s = cl((z - pivot(force)) / RB, -.99f, .99f), k = cl(((float) Math.asin(s) + 1.45f) / 3.05f), a = 0, b = 1;
		for (int i = 0; i < 14; i++) { float m = (a + b) / 2; if (m * m * (3 - 2 * m) < k) a = m; else b = m; }
		return 2.86f + .38f * a;
	}
	private static float pivot(float force) { return A0 - force * .525f; }

	/** quoi : 0 = le joueur brisé, 1 = l'éclipse, 2 = l'eau noire. */
	private record Miroir(int quoi, float x, float y, float z, float vx, float vy, float vz, float s, float r, float u, float t, int c) {}
	private static final Miroir[] ECL = new Miroir[420];
	private static final float[][] TEINTES = {{.05f, .045f, .13f}, {.11f, .1f, .3f}, {.23f, .25f, .68f}, {.37f, .84f, 1}, {.91f, .98f, 1}};
	static {
		var R = new java.util.Random(91);
		for (int i = 0; i < ECL.length; i++) { float a = R.nextFloat() * TAU, v = 2 + R.nextFloat() * 6; int c = R.nextInt(5);
			if (i < 90) ECL[i] = new Miroir(0, (R.nextFloat() - .5f) * .7f, R.nextFloat() * 1.9f, (R.nextFloat() - .5f) * .5f, cos(a) * v * .6f, (R.nextFloat() - .3f) * 4, sin(a) * v * .6f - 3, .1f + R.nextFloat() * .16f, R.nextFloat() * 6, R.nextFloat(), D, c);
			else if (i < 210) { float r = (float) Math.sqrt(R.nextFloat()) * RL; ECL[i] = new Miroir(1, cos(a) * r, sin(a) * r, 0, (R.nextFloat() - .5f) * 9, (R.nextFloat() - .35f) * 7, (R.nextFloat() - .5f) * 9, .2f + R.nextFloat() * .4f, R.nextFloat() * 6, R.nextFloat(), C, c); }
			else { float r = (float) Math.sqrt(R.nextFloat()) * RM * .95f; ECL[i] = new Miroir(2, cos(a) * r, 0, sin(a) * r, R.nextFloat() - .5f, 1.2f + R.nextFloat() * 3.4f, R.nextFloat() - .5f, .15f + R.nextFloat() * .42f, R.nextFloat() * 6, R.nextFloat(), 3.42f + r * .03f + R.nextFloat() * .12f, c); } }
	}
	private static final float[][] CORPS = {{8, 8, 8, 0, 25, 5, 0}, {8, 12, 4, 0, 17, 2.5f, .45f}, {4, 12, 4, 6, 17, 8, -1.4f}, {4, 12, 4, -6, 16, -1, .7f}, {4, 12, 4, 2, 6, 3.5f, -.6f}, {4, 12, 4, -2, 6, -4, .7f}, {1, 2, 30, 6, 17, 26, 0}};
	private static final float[] INCL = {-.3f, .35f, .05f, .55f, -.1f};

	/** Tout ce qui dépend de la longueur de la ruée et du terrain. */
	private static final class Lieu {
		final float b0, cz, lz, ly, k; final Vector3f[] st = new Vector3f[N + 1];
		Lieu(Etat e) {
			b0 = A0 - e.force; cz = A0 - e.force * .574f; lz = pivot(e.force); ly = LY + e.pente / 2; k = cl(e.force / 12.2f, .6f, 1);
			for (int i = 0; i <= N; i++) { float a = PI / 2 + i * TAU * 2 / 5, x = cos(a) * 5 * k, z = cz + sin(a) * 4.6f * k, g = e.sol.y(x, z); st[i] = new Vector3f(x, (Float.isNaN(g) ? e.pente * .5f : g) + 1.15f, z); }
		}
	}
	private static float haut(Etat e, float x, float z, float sinon) { float g = e.sol.y(x, z); return Float.isNaN(g) ? sinon : g; }

	@Override public void dessiner(Etat e, Toile w) {
		float t = e.t, I = t - C, fin = S(3.42f, 3.75f, t), ray = RM * out((t - .05f) / .85f), rf = (1 - fin) * S(.1f, .5f, t); Lieu l = new Lieu(e);
		if (e.auSol) eau(e, w, l, t, ray, fin);
		eclipse(e, w, l, t, I);
		reflets(e, w, l, t, I, ray, rf);
		if (t > 2.42f && t < 3.76f) sillage(e, w, l, t);
		// les reflets des corps dans l'eau noire
		if (e.auSol) {
			if (t < D || t > REVIENT) bonhomme(e, w, l, 0, t < D ? A0 : l.b0, -1, .5f * rf * S(.3f, .7f, t), ray);
			for (Vector3f v : e.voisins) if (t < passe(v.z, e.force) + .2f) bonhomme(e, w, l, v.x, v.z, 1, .2f * rf * S(.3f, .7f, t), ray);
		}
		// les coups : l'ouverture des failles, puis la lune
		for (int i = 0; i < e.voisins.length; i++) { Vector3f v = e.voisins[i]; float a = I - .02f, b = t - passe(v.z, e.force);
			gerbe(w, a, 34, i * 9, v.x, v.y + 1.1f, v.z, 10, -3, 6, 0, -7, .55f, .035f); gerbe(w, b, 46, i * 9 + 4, v.x, v.y + 1, v.z, 5, 3, 11, 11, -12, .6f, .045f);
			if (b > 0 && b < .5f) w.image(M.HALO_B, v.x, v.y + 1.1f, v.z, 2 + out(b * 4) * 4, 2 + out(b * 4) * 4, .7f, .9f, 1, exp(-b * 9)); }
		if (I > -.06f && I < 0 && !e.moi) w.image(M.HALO_B, .2f, e.pente + 1.1f, l.b0, 1.6f, 1.6f, .75f, .92f, 1, 1);
		if (I >= 0 && I < .7f) { float g = 4 + out(I * 4) * 11; w.image(M.HALO_B, 0, e.pente / 2 + 1.1f, l.cz, g, g, .75f, .92f, 1, exp(-I * 7)); }
		if (t > TE - .04f && t < TE + .7f) { float q = Math.max(0, t - TE), g = 4 + out(q * 4) * 15; w.image(M.HALO_B, 0, e.pente / 2 + 1.1f, l.lz, g, g, .75f, .92f, 1, exp(-q * 7)); }
		miroirs(e, w, l, t, I);
	}

	// ------------------------------------------------------------ l'eau noire
	private static void eau(Etat e, Toile w, Lieu l, float t, float ray, float fin) {
		if (ray < .05f || fin >= 1) return;
		tapis(e, w, M.EAU, 0, l.cz, ray, 0, .03f, 1, 1, 1, q -> (1 - fin) * S(1.02f, .97f, q));
		anneau(e, w, 0, l.cz, ray * 1.02f, .05f, .36f, .42f, 1, (.35f + .65f * (1 - S(.4f, 1, t))) * S(0, .1f, t) * (1 - fin));
		for (int i = 0; i < 9; i++) {                                              // une onde à chaque passage
			float x = i < 2 || i == 7 || i == 8 ? 0 : l.st[i - 1].x, z = i < 2 ? A0 : i == 7 ? l.b0 : i == 8 ? l.cz : l.st[i - 1].z, t0 = i == 0 ? .1f : i == 1 ? D : i == 7 ? REVIENT : i == 8 ? TE : ts(i - 2) + .1f, a = (t - t0) / (i == 8 ? 1 : .8f);
			if (a > 0 && a < 1) anneau(e, w, x, z, .1f + out(a) * (i == 8 ? 8 : 2.25f), .055f, .5f, .86f, 1, (1 - a) * (1 - fin) * .8f); }
	}
	private static float ts(int i) { return 1.12f + i * .13f; }

	/** Un trait et son reflet exact : chaque point est projeté sur la surface de l'eau, vu de l'œil. */
	private static void mirer(Etat e, Toile w, Lieu l, Vector3f a, Vector3f b, float lg, float r, float g, float bl, float ray) {
		Vector3f A = new Vector3f(a.x, -a.y, a.z), n = new Vector3f(b.x, -b.y, b.z).sub(A).cross(new Vector3f(w.oeil).sub(A)); if (n.lengthSquared() < 1e-8f) return; n.normalize();
		Vector3f[] q = new Vector3f[4];
		for (int i = 0; i < 4; i++) { Vector3f p = i < 2 ? a : b; float s = (i == 0 || i == 3 ? -1 : 1) * lg, y = Math.max(.06f, p.y - n.y * s), k = (w.oeil.y - .06f) / (w.oeil.y + y);
			q[i] = new Vector3f(w.oeil.x + (p.x + n.x * s - w.oeil.x) * k, .06f, w.oeil.z + (p.z + n.z * s - w.oeil.z) * k);
			float h = e.sol.y(q[i].x, q[i].z); if (Float.isNaN(h) || Math.abs(h) > .1f || Math.hypot(q[i].x, q[i].z - l.cz) > ray * .95f) return; }
		for (Vector3f p : q) w.s(M.LUM, p.x, p.y, p.z, 0, 0, r, g, bl, 1);
	}
	private static final float[][] OS = {{0, 1.95f, .1f, 0, 1.5f, .1f, .24f}, {0, 1.48f, .05f, 0, .78f, 0, .24f}, {.36f, 1.4f, 0, .36f, .75f, .25f, .11f}, {-.36f, 1.4f, 0, -.36f, .75f, .1f, .11f}, {.13f, .75f, 0, .13f, 0, .2f, .12f}, {-.13f, .75f, 0, -.13f, 0, -.2f, .12f}};
	private static void bonhomme(Etat e, Toile w, Lieu l, float x, float z, float f, float al, float ray) {
		if (al < .01f || w.oeil.y < .3f) return;
		for (float[] o : OS) mirer(e, w, l, new Vector3f(x + o[0], o[1], z + f * o[2]), new Vector3f(x + o[3], o[4], z + f * o[5]), o[6], .35f * al, .75f * al, al, ray);
	}

	// ------------------------------------------------------------ l'éclipse et ses cercles, puis la lame de lune
	private static void eclipse(Etat e, Toile w, Lieu l, float t, float I) {
		float mo = out(t / .9f), av = (float) Math.atan2(w.oeil.x, w.oeil.z - l.lz), ca = cos(av), sa = sin(av), r = RL * L(.6f, 1, mo);
		Matrix4f face = new Matrix4f().translate(0, l.ly, l.lz).rotateY(av), m = new Matrix4f(); Vector3f p = new Vector3f();
		float oc = S(.15f, .9f, t) * (I > 0 ? 1 - S(0, .5f, I) : 1), g = r * 2.56f * (1 + .02f * sin(t * 7) + (I > 0 ? .5f * out(I * 2) : 0));
		if (oc > .004f) for (int i = 0; i < 4; i++) { float x = i == 0 || i == 3 ? -1 : 1, y = i < 2 ? -1 : 1; face.transformPosition(x * g, y * g, -.05f, p); w.s(M.ECLIPSE, p.x, p.y, p.z, x > 0 ? 1 : 0, y > 0 ? 0 : 1, 1, 1, 1, oc); }
		if (I <= 0) { float o = S(0, .25f, t); for (int i = 0; i < 40; i++) for (int c = 0; c < 4; c++) { float a = (i + (c == 1 || c == 2 ? 1 : 0)) / 40f * TAU, d = c > 1 ? 0 : r; face.transformPosition(cos(a) * d, sin(a) * d, .04f, p); w.s(M.OMBRE, p.x, p.y, p.z, .5f, .5f, .01f, .01f, .03f, o); } }
		// les trois couronnes du grand cercle se tracent, tournent, puis s'écartent
		float fi = 1 - S(.35f, .75f, I);
		for (int i = 0; i < 3; i++) { float ec = I > 0 ? out(I / .7f) * (i == 0 ? .32f : i == 1 ? .14f : -.25f) : 0;
			cercle(w, i, m.set(face).translate(0, 0, .02f + i * .05f).rotateZ((i == 0 ? .35f : i == 1 ? -.55f : .8f) * (t + (I > 0 ? I * I * 2 : 0))), RG * (1 + ec), S(.12f + i * .13f, .72f + i * .13f, t), fi * (1 + .12f * sin(t * 6 + i))); }
		// les petits cercles tournent autour, puis tombent sous les cibles que la lune va frapper
		int nv = Math.min(8, e.voisins.length), np = Math.max(8, nv);
		for (int i = 0; i < np; i++) {
			boolean v = i < nv; int s = 1 + (i - nv) % N; if (!v && i - nv >= N) s = 0;
			float x = v ? e.voisins[i].x : l.st[s].x, z = v ? e.voisins[i].z : l.st[s].z, y = haut(e, x, z, v ? e.voisins[i].y : 0), r1 = v ? 1.75f : 1.15f, n = S(.4f + i * .05f, .62f + i * .05f, t), k = S(0, 1, (t - 2.14f - i * .05f) / .36f), q = t - passe(z, e.force);
			if (n <= 0 || q >= .45f || !v && i - nv > N) continue;
			float a = i / (float) np * TAU + PI / 8 + t * .22f, rr = RG * 1.17f, X = cos(a) * rr, op = q > 0 ? 1 - q / .45f : 1, ra = L(.95f, r1, k) * back(n) * (q > 0 ? 1 + out(q / .45f) * 1.3f : 1);
			if (k >= 1 && e.auSol) { cercleAuSol(e, w, 3 + i % 4, x, z, ra, t * 1.6f, .07f + i * .004f, op); continue; }
			Quaternionf Q = new Quaternionf().rotateY(av).rotateZ(-t * 1.6f).slerp(new Quaternionf().rotateX(-PI / 2).rotateZ(-t * 1.6f), k);
			cercle(w, 3 + i % 4, m.identity().translate(L(ca * X + sa * .3f, x, k), L(l.ly + sin(a) * rr, y + .09f, k) + sin(PI * k) * .6f, L(l.lz - sa * X + ca * .3f, z, k)).rotate(Q), ra, 1, op); }
		// le croissant : ce qui reste de l'éclipse, puis la lame du balancier
		float al = S(.12f, .35f, I) * (1 - S(3.3f, 3.75f, t)); if (al < .01f) return;
		float k = S(2.42f, 2.84f, t), T = th(t), but = PI / 2 - .2f, d = av - but, R = L(RL, RB, k), py = PVY + e.pente / 2; d -= TAU * Math.round(d / TAU);
		m.identity().translate(0, L(l.ly, py, k), l.lz).rotateY(but + d * (1 - k)).rotateZ(L(.5f, 0, k) - T * k).scale(R, R, 1);
		for (int i = 0; i < 36; i++) { float[] q = new float[2], in = new float[2]; for (int c = 0; c < 2; c++) { float u = (i + c) / 36f * 2 - 1; q[c] = -PI / 2 + 1.25f * u; in[c] = 1 - .36f * (float) Math.pow(Math.max(0, cos(u * PI / 2)), .8f); }
			for (int c = 0; c < 4; c++) { int j = c == 1 || c == 2 ? 1 : 0; float b = c < 2 ? 1 : in[j], x = cos(q[j]) * b, y = sin(q[j]) * b; m.transformPosition(x, y, 0, p); w.s(M.LUNE, p.x, p.y, p.z, .5f + x * .5f, .5f - y * .5f, 1, 1, 1, al); }
			for (int c = 0; c < 4; c++) { int j = c == 1 || c == 2 ? 1 : 0; float b = c < 2 ? 1 : 1 + .09f * (1 - in[j]) / .36f, o = c < 2 ? .75f * al : 0; m.transformPosition(cos(q[j]) * b, sin(q[j]) * b, 0, p); w.s(M.LUM, p.x, p.y, p.z, 0, 0, .44f * o, .48f * o, o, 1); } }
		if (t > 2.87f && t < 3.6f) for (int s = -1; s < 2; s++) { float dq = .42f * s; trainee(w, (u, o) -> { float q = th(u) + dq; o.set(-sin(q) * RB * .2f, py - cos(q) * RB, l.lz + sin(q) * RB); }, Math.max(2.86f, t - .13f), Math.min(t, 3.26f), 14, s == 0 ? .2f : .12f, s == 0 ? .7f : .4f, s == 0 ? .95f : .5f, 1, al); }
		float G = L(9, 14, k); w.image(M.HALO_B, 0, k < 1 ? l.ly - RL * .5f : py - cos(T) * RB, k < 1 ? l.lz : l.lz + sin(T) * RB, G, G, .5f, .66f, 1, .45f * al);
	}

	// ------------------------------------------------------------ les reflets qui écrivent l'étoile de runes
	private static void reflets(Etat e, Toile w, Lieu l, float t, float I, float ray, float rf) {
		Vector3f p = new Vector3f(), dir = new Vector3f(), P = new Vector3f(), Q = new Vector3f(), c = new Vector3f(); Matrix4f m = new Matrix4f();
		for (int i = 0; i < N; i++) {
			float a = t - ts(i), k = out(a / .13f), vif = .75f * (1 - S(.1f, .75f, a)); Vector3f A = l.st[i], B = l.st[i + 1]; if (a <= 0) continue;
			float r = i % 2 == 1 ? .43f : .34f, g = i % 2 == 1 ? .42f : .85f;
			if (a < .75f) { A.lerp(B, cl(k), p); m.identity().translate(p.x, p.y - 1.35f, p.z).rotateY((float) Math.atan2(B.x - A.x, B.z - A.z));
				for (float[] b : CORPS) lueur(w, M.LUM, new Matrix4f(m).translate(b[3] / 16, b[4] / 16, b[5] / 16).rotateX(b[6]).scale(b[0] / 16, b[1] / 16, b[2] / 16), false, r, g, 1, vif);
				if (e.auSol) bonhomme(e, w, l, p.x, p.z, 1, .5f * (1 - S(.1f, .75f, a)) * rf, ray); }
			if (a < .35f) for (int j = 0; j < 7; j++) { float y = -.75f + j * .24f, o = (hs(j + i * 9) - .5f) * .5f; seg(w, P.set(A.x + o, A.y + y, A.z + o), Q.set(p.x + o, p.y + y, p.z + o), .01f, .05f, .6f, .9f, 1, 0, .8f * (1 - S(.08f, .35f, a))); }
			// la ligne de runes, qui s'écrit puis s'envole
			B.sub(A, dir); float lg = dir.length() + 1.6f, ry = -(float) Math.atan2(dir.z, dir.x), rz = (i % 2 == 1 ? 1 : -1) * .1f + (float) Math.atan2(dir.y, Math.hypot(dir.x, dir.z)); A.lerp(B, .5f, c).add(0, INCL[i], 0);
			float u = cl((a - .04f) / .42f), en = t - 3 - i * .03f;
			if (a > .04f && en < .5f) { float L0 = lg * .72f, h = (en > 0 ? .5f * (1 + en * 5) : .5f) / 2, op = en > 0 ? 1 - en * 2 : I > 0 ? 1 : .8f + .2f * sin(t * 24 + i * 2);
				m.identity().translate(c.x, c.y + (en > 0 ? en * 3 : 0), c.z).rotateY(ry).rotateZ(rz);
				float cote = m.transformDirection(P.set(0, 0, 1)).dot(new Vector3f(w.oeil).sub(c)) > 0 ? .03f : -.03f;      // toujours du côté de celui qui regarde
				for (int s = 0; s < 4; s++) { float x = s == 0 || s == 3 ? -L0 / 2 : -L0 / 2 + L0 * u, y = s < 2 ? -h : h; m.transformPosition(x, y, cote, p); w.s(M.RUNES, p.x, p.y, p.z, s == 0 || s == 3 ? 0 : u, (i + (s < 2 ? .98f : .02f)) / 5, i % 2 == 1 ? .85f : .75f, i % 2 == 1 ? .79f : .96f, 1, op); } }
			// la faille noire, ses bords et leur reflet
			if (t >= 3.14f) continue;
			float o = I > 0 ? back(I / .2f) * (1 - S(3.02f, 3.14f, t)) : 0, h = .06f + .62f * Math.max(0, o), ln = lg * cl(k), tr = .75f + .25f * sin(t * 31 + i * 2);
			m.identity().translate(c).rotateY(ry).rotateZ(rz); int n = 22;
			for (int j = 0; j < n; j++) { float u0 = j / (float) n, u1 = (j + 1f) / n, y0 = 2 * u0 * (1 - u0) * h, y1 = 2 * u1 * (1 - u1) * h, f = sin(PI * (u0 + .5f / n));
				for (int s = 0; s < 4; s++) { m.transformPosition(((s == 0 || s == 3 ? u0 : u1) - .5f) * ln, (s == 0 || s == 3 ? y0 : y1) * (s < 2 ? -1 : 1), 0, p); w.s(M.VOXEL, p.x, p.y, p.z, 0, 0, .004f, .004f, .02f, 1); }                        // noir plein : la faille cache ce qui brille derrière
				for (int s = -1; s < 2; s += 2) { m.transformPosition((u0 - .5f) * ln, y0 * s, 0, P); m.transformPosition((u1 - .5f) * ln, y1 * s, 0, Q);
					seg(w, P, Q, .16f * f, .16f * f, .35f, .25f, 1, .45f * tr, .45f * tr); seg(w, P, Q, .035f * f + .008f, .035f * f + .008f, .7f, .97f, 1, 1, 1);
					if (s > 0 && e.auSol && rf > .02f && w.oeil.y > .3f) mirer(e, w, l, P, Q, .09f * f + .02f, .14f * rf, .2f * rf, .4f * rf, ray); } }
		}
	}

	/** Le sillage de la lame de lune : deux rideaux de lumière s'écartent sur l'eau, avec des gouttes. */
	private static void sillage(Etat e, Toile w, Lieu l, float t) {
		if (t < 2.88f || !e.auSol) return;
		float al = 1 - S(3.25f, 3.75f, t), z0 = l.lz - 8.2f; Vector3f p = new Vector3f(), q = new Vector3f();
		for (int s = -1; s < 2; s += 2) { boolean avant = false;
			for (int i = 0; i <= 40; i++) { float z = z0 + i * .48f, a = t - passe(z, e.force), x = s * (.12f + a * 2.4f), g = a > 0 ? e.sol.y(x, z) : Float.NaN; if (Float.isNaN(g)) { avant = false; continue; }
				float f = sin((i + .5f) / 41 * PI); q.set(x, g + .07f + Math.max(0, .5f * a * (1 - a)), z);
				if (avant) { seg(w, p, q, .3f * f, .3f * f, .25f, .3f, 1, .6f * al, .6f * al); seg(w, p, q, .08f * f, .08f * f, .8f, .97f, 1, al, al); } p.set(q); avant = true; } }
		for (int i = 0; i < 30; i++) { float z = z0 + 1 + i * .6f; gerbe(w, t - passe(z, e.force), 5, i * 7, 0, .1f + haut(e, 0, z, 0), z, 5, 2, 8, 3, -14, .5f, .04f); }
	}

	/** Les éclats de miroir : le joueur qui se brise et se recompose, l'éclipse, puis l'eau entière qui remonte vers le ciel. */
	private static void miroirs(Etat e, Toile w, Lieu l, float t, float I) {
		float av = (float) Math.atan2(w.oeil.x, w.oeil.z - l.lz); Quaternionf q = new Quaternionf(); Matrix4f m = new Matrix4f(); Vector3f n = new Vector3f(), v = new Vector3f(); Vector3f[] p = {new Vector3f(), new Vector3f(), new Vector3f(), new Vector3f()};
		for (Miroir o : ECL) {
			float a = t - o.t, x, y, z, s = o.s; if (a <= 0) continue;
			if (o.quoi == 0) { if (t > 1.68f) continue; float k = S(1.4f + o.u * .12f, 1.66f, t), f = (1 - exp(-3 * a)) / 3; x = L(o.x + o.vx * f, o.x * .6f, k); y = L(Math.max(.1f, o.y + o.vy * f), o.y + e.pente, k); z = L(A0 + o.z + o.vz * f, l.b0, k); }
			else if (o.quoi == 1) { if (a > 1.6f) continue; float f = (1 - exp(-1.6f * a)) / 1.6f; x = o.x * cos(av) + o.vx * f; y = Math.max(.1f, l.ly + o.y + o.vy * f - 3.2f * a * a); z = l.lz - o.x * sin(av) + o.vz * f; s *= 1 - S(1.1f, 1.6f, a); }
			else { if (!e.auSol || a > 1.7f) continue; float g = e.sol.y(o.x, l.cz + o.z); if (Float.isNaN(g)) continue; x = o.x + o.vx * a; y = g + .05f + o.vy * a * a * 1.1f + .3f * a; z = l.cz + o.z + o.vz * a; s *= S(0, .1f, a) * (1 - S(.7f, 1.5f + o.u * .2f, a)); }
			if (s < .01f) continue;
			q.rotationAxis(o.r + a * (3 + o.u * 4), AX).rotateY(o.r * 2 + a * 2); m.translationRotateScale(x, y, z, q.x, q.y, q.z, q.w, s);
			m.transformPosition(0, .6f, 0, p[0]); m.transformPosition(-.42f, -.2f - o.u * .2f, 0, p[1]); m.transformPosition(.05f, -.5f, 0, p[2]); m.transformPosition(.36f, -.1f + o.u * .3f, 0, p[3]);
			m.transformDirection(n.set(0, 0, 1)).normalize(); w.oeil.sub(p[0], v).normalize(); float c = Math.abs(n.dot(v)), h = c > .55f && c < .7f ? .75f : 0; float[] T = TEINTES[o.c];      // un éclair quand il accroche la lumière
			for (Vector3f k : p) w.s(M.VOXEL, k.x, k.y, k.z, 0, 0, Math.min(1, T[0] + h), Math.min(1, T[1] + h), Math.min(1, T[2] + h), 1);
		}
	}
}
