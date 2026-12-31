package fr.chatmort.airain.effets.scene;

import static fr.chatmort.airain.effets.scene.Pinceau.*;
import static fr.chatmort.airain.effets.scene.SceneJugement.*;

import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import fr.chatmort.airain.effets.scene.SceneJugement.Etat;
import fr.chatmort.airain.effets.scene.Toile.M;

/**
 * 2.0 : le Fracas. Des plaques d'airain font de la lame un marteau de forge ; il s'abat, le terrain se soulève en vague,
 * puis dix pistons jaillissent en cercle. L'origine est l'endroit où le marteau frappe.
 */
final class SceneFracas implements Scene {
	static final float IM = 1.14f, PIS = 1.45f, DEMONTE = 2.45f;
	private static final int N = 10;
	@Override public float duree() { return 4.4f; }
	@Override public float fige() { return IM; }
	@Override public float suit() { return PIS; }
	@Override public float voile(float t) { return .25f * S(0, .8f, t) * (1 - S(IM, 1.4f, t)); }
	@Override public float secousse(float t) { return Math.max(coups(t, new float[] {IM, 1, 4.5f}), Math.max(.28f * S(PIS, PIS + .1f, t) * (1 - S(2, 2.4f, t)), t < IM ? .06f * S(.5f, .9f, t) : 0)); }
	/** Départ du piston i. */
	static float depart(int i) { return PIS + (i * 3 % N) * .055f; }

	/** Les pièces du marteau : taille, place le long de la lame, sombre ou non. */
	private static final float[][] PIECES = {{1.5f, 1.6f, 1.7f, 0, 1.5f, 0, 0}, {.5f, 1.9f, 2, 1, 1.5f, 0, 1}, {.5f, 1.9f, 2, -1, 1.5f, 0, 1}, {.45f, 1.5f, 1.6f, 1.45f, 1.5f, 0, 0}, {.45f, 1.5f, 1.6f, -1.45f, 1.5f, 0, 0},
		{.3f, 2.1f, 2.2f, 1.8f, 1.5f, 0, 1}, {.3f, 2.1f, 2.2f, -1.8f, 1.5f, 0, 1}, {.5f, .5f, .5f, 0, .5f, 0, 1}, {.36f, .36f, .36f, 0, 2.55f, 0, 0}, {1.1f, .3f, .5f, 0, .72f, .95f, 0}, {1.1f, .3f, .5f, 0, .72f, -.95f, 0}, {1.6f, .25f, .4f, 0, 2.42f, 0, 1}};
	private static final float[][] VOL = new float[PIECES.length][];           // d'où vient chaque pièce, sa rotation, où elle retombe
	private record Vapeur(float t, int piston, float dx, float dz, float vx, float vy, float vz, float vie, float s) {}
	private static final Vapeur[] VAP = new Vapeur[150];
	private record Debris(float vx, float vy, float vz, float s, float r, float vie) {}
	private static final Debris[] DEB = new Debris[70];
	private static final Eclat[] ETI = new Eclat[320];
	private static final float[] BOSSE = new float[41 * 41];
	static {
		var R = new java.util.Random(11);
		for (int i = 0; i < VOL.length; i++) { float a = R.nextFloat() * TAU, b = (R.nextFloat() - .3f) * 2;
			VOL[i] = new float[] {cos(a) * 7, b * 4 + 2, sin(a) * 7, .08f + i * .05f, R.nextFloat() * 6, R.nextFloat() * 6, R.nextFloat() * 6, (R.nextFloat() - .5f) * 7, (R.nextFloat() - .5f) * 7}; }
		for (int i = 0; i < VAP.length; i++) { float a = R.nextFloat() * TAU;
			VAP[i] = new Vapeur(i < 70 ? depart(i % N) : 2.55f + R.nextFloat() * .4f, i % N, (R.nextFloat() - .5f) * 1.4f, (R.nextFloat() - .5f) * 1.4f, cos(a) * (1 + R.nextFloat() * 2), 2 + R.nextFloat() * 4, sin(a) * (1 + R.nextFloat() * 2), .7f + R.nextFloat() * .8f, .6f + R.nextFloat() * 1.1f); }
		for (int i = 0; i < DEB.length; i++) { float a = R.nextFloat() * TAU, v = 2 + R.nextFloat() * 7;
			DEB[i] = new Debris(cos(a) * v, 5 + R.nextFloat() * 9, sin(a) * v, .14f + R.nextFloat() * .26f, R.nextFloat(), 1.3f + R.nextFloat() * .8f); }
		for (int i = 0; i < ETI.length; i++) { float a = R.nextFloat() * TAU, v = 4 + R.nextFloat() * 12, h = R.nextFloat();
			if (i < 200) ETI[i] = new Eclat(IM, 0, 0, .4f, 0, cos(a) * v * (1 - h * .5f), 3 + h * 11, sin(a) * v * (1 - h * .5f), -19, .4f + R.nextFloat() * .8f, .03f + R.nextFloat() * .05f, 0);
			else { int p = i % N; float b = angle(p); ETI[i] = new Eclat(depart(p), 0, cos(b) * 5, .2f, sin(b) * 5, cos(a) * 4 * h, 4 + R.nextFloat() * 8, sin(a) * 4 * h, -19, .3f + R.nextFloat() * .4f, .03f, 0); } }
		for (int i = 0; i < BOSSE.length; i++) BOSSE[i] = R.nextFloat();
	}
	static float angle(int i) { return i / (float) N * TAU - PI / 2; }

	private static float onde(float r, float I) {
		float a = I - r / 9;
		return a < 0 ? 0 : 2.3f * exp(-r * .1f) * Math.max(0, sin(cl(a / .42f) * PI)) + (r < 4 ? .16f * S(0, .2f, a) * (1 - S(2.3f, 3, I)) * hs(r * 7.3f) : 0);
	}

	@Override public void dessiner(Etat e, Toile w) {
		float t = e.t, I = t - IM;
		marteau(e, w, t, I);
		if (e.auSol) { terrain(e, w, t, I); train(e, w, t, I); pistons(e, w, t); }
		float ec = I > 0 ? exp(-I * 7) : 0;
		if (I > 0 && I < .8f) { float g = 5 + out(I * 3) * 10; w.image(M.HALO_B, 0, .8f, 0, g, g, 1, .78f, .44f, ec); }
		if (I > 0 && I < 1.1f) { float g = .6f + out(I * 3) * 1.5f; tube(w, new Matrix4f(), 1.2f * g, 1.6f * g, 11, 2, 1, .75f, .38f, .7f * exp(-I * 4)); }
		eclats(e, w, ETI, t, 1, .75f, .35f, 1, .4f, .1f, .05f);
		// vapeur des pistons
		for (Vapeur v : VAP) { float a = t - v.t, k = a / v.vie; if (k <= 0 || k >= 1 || !e.auSol) continue;
			float f = (1 - exp(-2 * a)) / 2, b = angle(v.piston), x = cos(b) * 5 * e.force + v.dx, z = sin(b) * 5 * e.force + v.dz, g = e.sol.y(x, z), s = v.s * (1 + k * 2.2f);
			if (!Float.isNaN(g)) w.image(M.FUMEE, x + v.vx * f, g + .3f + v.vy * f, z + v.vz * f, s, s, .91f * e.jour, .885f * e.jour, .84f * e.jour, .42f * sin((float) Math.sqrt(k) * PI)); }
	}

	private static void marteau(Etat e, Toile w, float t, float I) {
		if (e.arme == null || t > 3.7f) return;
		Matrix4f base = new Matrix4f(e.arme);
		float ch = S(.45f, 1, t) * (I > 0 ? .35f + .65f * exp(-I * 1.2f) : 1);
		if (e.moi) { if (e.epee != null) arme(w, e.epee, e.arme, .05f / e.epee.px, .16f, 1, .7f, .28f, .6f * S(.1f, .6f, t) * (1 - S(2.4f, 3, t))); base.translate(0, .7f, 0).scale(.5f); }
		// deux roues tournent sur ses flancs pendant qu'il chauffe
		if (t > .6f && t < DEMONTE) for (int s = -1; s < 2; s += 2) { float x = Math.min(t, IM), n = back((t - .6f) / .2f); roue(w, new Matrix4f(base).translate(s > 0 ? 2 : -2.16f, 1.5f, 0).rotateY(PI / 2).rotateZ(s * x * x * 9).scale(n, n, 1), 12, .075f, .3f, .16f, 1, ch); }
		Vector3f A = new Vector3f(), B = new Vector3f();
		for (int i = 0; i < PIECES.length; i++) {
			float[] p = PIECES[i], v = VOL[i];
			float k = cl((t - v[3]) / .3f), x = 1 - vite(k), a = t - DEMONTE - i * .02f, s = 1, c = t - v[3] - .3f;
			if (k <= 0) continue;
			if (c > 0 && c < .12f) s = 1 + .16f * (1 - c / .12f);                 // la pièce claque en se verrouillant
			Matrix4f m = new Matrix4f(base);
			if (a > 0) { s = 1 - S(.3f, 1, a); if (s < .01f) continue; m.translate(p[3] + v[7] * a * .35f, p[4] + v[8] * a * .35f, p[5]).rotateXYZ(v[4] * a * .6f, v[5] * a * .6f, 0); }
			else m.translate(p[3] + v[0] * x, p[4] + v[1] * x, p[5] + v[2] * x).rotateXYZ(v[4] * x, v[5] * x, v[6] * x);
			m.scale(p[0] * s, p[1] * s, p[2] * s);
			if (p[6] > 0) boite(w, M.AIRAIN, m, .45f, .43f, .5f, .3f * ch, .07f * ch, 0);
			else boite(w, M.AIRAIN, m, 1, 1, 1, .8f * ch + .12f, .32f * ch + .05f, .05f * ch);
			if (p[6] == 0 && ch > .02f) lueur(w, M.LUM, m, false, 1, .36f, .05f, .55f * ch);
			if (k < 1 && !e.moi) { float x2 = 1 - vite(cl(k - .18f));
				base.transformPosition(p[3] + v[0] * x, p[4] + v[1] * x, p[5] + v[2] * x, A); base.transformPosition(p[3] + v[0] * x2, p[4] + v[1] * x2, p[5] + v[2] * x2, B);
				w.ruban(B, A, .02f, .22f, 0, 0, 0, .6f, .42f, .18f); }
		}
	}

	/** Le train d'engrenages : l'impact lance la grande roue, qui entraîne un pignon sous chaque piston. */
	private static void train(Etat e, Toile w, float t, float I) {
		float f = S(3, 3.5f, t); if (I < .12f || f >= 1) return;
		float th = -(out(I / 1.5f) * 2.6f + I * .5f), mt = back((I - .12f) / .25f), ch = exp(-I * 1.3f), g = e.sol.y(0, 0), mo = .125f * e.force;
		if (!Float.isNaN(g)) roue(w, new Matrix4f().translate(0, g + .26f * cl(mt) - .7f * f, 0).rotateX(-PI / 2).rotateZ(th - PI / 30).scale(L(.7f, 1, mt)), 30, mo, 2.1f * e.force, .22f, 3, ch);
		for (int i = 0; i < N; i++) { float a = t - depart(i) + .16f, b = -angle(i), h = e.sol.y(cos(angle(i)) * 5 * e.force, sin(angle(i)) * 5 * e.force); if (a <= 0 || Float.isNaN(h)) continue;
			roue(w, new Matrix4f().translate(cos(angle(i)) * 5 * e.force, h + .26f - .7f * f, sin(angle(i)) * 5 * e.force).rotateX(-PI / 2).rotateZ(b + PI - 3 * (th - b)).scale(Math.max(.01f, back(a / .2f))), 10, mo, .62f * e.force, .22f, 0, ch); }
	}

	private static void terrain(Etat e, Toile w, float t, float I) {
		if (I <= 0) return;
		float R = 10.2f * e.force, c = exp(-I * 1.5f), ec = exp(-I * 7);
		int n = (int) Math.ceil(R);
		float fx = e.decalX, fz = e.decalZ;                                       // les blocs soulevés sont ceux de la grille du monde
		Matrix4f m = new Matrix4f(); Quaternionf q = new Quaternionf();
		if (I < 2.0f) for (int i = -n; i <= n; i++) for (int j = -n; j <= n; j++) {
			float x = i + fx, z = j + fz, r = (float) Math.sqrt(x * x + z * z);
			if (r < .5f || r > R) continue;
			float b = BOSSE[(i + 20) * 41 + j + 20], dx = x - e.lanceur.x, dz = z - e.lanceur.z, y = onde(r / e.force, I) * (.8f + .4f * b) * (float) Math.sqrt(e.force);
			y *= L(.12f, 1, S(1, 4, (float) Math.sqrt(dx * dx + dz * dz)));           // calme sous les pieds de celui qui frappe
			float g = e.sol.y(x, z);
			if (y < .015f || Float.isNaN(g)) continue;
			q.rotationAxis(-y * .16f * (b + .3f), -z / r, 0, x / r);
			m.translationRotateScale(x, g + y - .5f, z, q.x, q.y, q.z, q.w, .98f, .98f, .98f);
			terre(e, w, m, sol(e, x, z), .8f * c, .34f * c, .06f * c, .12f);
		}
		// le creux et l'or des fissures
		float fr = out(I / .3f) * 1.3f, ft = 1 - S(3.5f, 4.3f, t), ch = S(2.2f, 3.6f, t);
		if (ft > .01f) {
			tapis(e, w, M.FISSURES_NOIRES, 0, 0, 6 * e.force, 0, .022f, 1, 1, 1, r -> .9f * ft * S(fr, fr - .12f, r));
			tapis(e, w, M.FISSURES_OR, 0, 0, 6 * e.force, 0, .027f, 1, L(1, .28f, ch), L(1, .12f, ch), r -> ft * (.85f + ec) * S(fr, fr - .12f, r));
		}
		for (int i = 0; i < 2; i++) { float k = (I - i * .1f) / .8f; if (k > 0 && k < 1) anneau(e, w, 0, 0, out(k) * (i == 0 ? 12 : 8.5f) * e.force, .07f + i * .01f, 1, i == 0 ? .77f : .6f, i == 0 ? .42f : .24f, (float) Math.pow(1 - k, 1.4) * .8f); }
		// débris
		float cd = exp(-I * 1.6f), dl = Math.max(.01f, (float) Math.sqrt(e.lanceur.x * e.lanceur.x + e.lanceur.z * e.lanceur.z));
		for (Debris d : DEB) {
			if (I > d.vie) continue;
			float vl = Math.max(.01f, (float) Math.sqrt(d.vx * d.vx + d.vz * d.vz)), f = (d.vx * e.lanceur.x + d.vz * e.lanceur.z) / (vl * dl) > .4f ? .3f : 1;
			float av = Math.min(I, d.vy / 11 + .05f), x = d.vx * f * av, z = d.vz * f * av, y = .2f + d.vy * I - 11 * I * I, g = e.sol.y(x, z), s = d.s * (1 - S(d.vie - .3f, d.vie, I));
			if (Float.isNaN(g) || s < .01f) continue;
			boolean bas = y < g + d.s / 2; if (bas) y = g + d.s / 2;
			q.rotationAxis((bas ? d.vy / 11 : I) * 9 * (d.r + .2f), AX);
			m.translationRotateScale(x, y, z, q.x, q.y, q.z, q.w, s, s, s);
			morceau(e, w, m, cd);
		}
	}
	private static void morceau(Etat e, Toile w, Matrix4f m, float c) { terre(e, w, m, new SceneJugement.Terre(new float[][] {e.bloc[0], e.bloc[0]}, new float[] {1, 1, 1}), .45f * c, .2f * c, .04f * c, 1); }

	private static void pistons(Etat e, Toile w, float t) {
		for (int i = 0; i < N; i++) {
			float a = t - depart(i), r = S(2.5f + i * .03f, 2.95f + i * .03f, t);
			if (a < -.12f || r >= 1) continue;
			float b = angle(i), x = cos(b) * 5 * e.force, z = sin(b) * 5 * e.force, g = e.sol.y(x, z), q = (float) Math.sqrt(e.force);
			if (Float.isNaN(g)) continue;
			Matrix4f base = new Matrix4f().translate(x, g, z).rotateY(-b).scale(q);
			float k = a > 0 ? back(a / .13f) * (1 - r) : 0, ty = 1.25f * cl(back((a + .05f) / .12f)) * (1 - r), fy = ty + 1.9f * k - .1f, tr = S(-.12f, 0, a) * (1 - S(.8f, 1, r)), lu = .5f * exp(-Math.max(0, a) * 5);
			if (tr > .01f) boite(w, M.AIRAIN, en(base, 0, .05f, 0, 1.7f * tr, .16f * tr, 1.7f * tr), .45f, .43f, .5f, 0, 0, 0);
			boite(w, M.AIRAIN, en(base, 0, ty - .8f, 0, 1.25f, 1.6f, 1.25f), 1, 1, 1, .2f + lu, .1f + lu * .4f, .02f);
			boite(w, M.AIRAIN, en(base, 0, ty - .1f, 0, 1.45f, .22f, 1.45f), .45f, .43f, .5f, lu * .4f, lu * .1f, 0);
			boite(w, M.VOXEL, en(base, 0, fy - 1.3f, 0, .5f, 2.6f, .5f), .85f, .82f, .77f, .03f, .03f, .03f);
			boite(w, M.AIRAIN, en(base, 0, fy + .1f, 0, 1.5f, .5f, 1.5f), 1, 1, 1, .2f + lu, .1f + lu * .4f, .02f);
			boite(w, M.AIRAIN, en(base, 0, fy + .42f, 0, 1.1f, .16f, 1.1f), .45f, .43f, .5f, lu * .4f, lu * .1f, 0);
		}
	}
}
