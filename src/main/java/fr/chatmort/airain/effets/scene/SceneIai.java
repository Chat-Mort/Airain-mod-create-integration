package fr.chatmort.airain.effets.scene;

import static fr.chatmort.airain.effets.scene.Pinceau.*;
import static fr.chatmort.airain.effets.scene.SceneJugement.*;

import org.joml.Matrix4f;
import org.joml.Vector3f;

import fr.chatmort.airain.effets.scene.SceneJugement.Etat;
import fr.chatmort.airain.effets.scene.Toile.M;

/**
 * 2.0 : l'Iai. Un soleil levant monte dans le dos du joueur (une lune pâle pour l'Écho), il traverse ses ennemis en un éclair,
 * rengaine, puis la coupe s'ouvre et tranche le soleil lui-même. Celui qui frappe part de (0, 0, 4,6) et arrive e.force blocs plus loin, vers -z.
 */
public final class SceneIai implements Scene {
	/** Départ de la ruée, puis moment où la coupe s'ouvre. */
	public static final float D = .95f, C = 2.05f;
	private static final float A0 = 4.6f, TH = -.2f, ZS = 12.5f, RS = 7.2f;
	@Override public float duree() { return 4.6f; }
	@Override public float fige() { return D; }
	@Override public float suit() { return C; }
	@Override public float voile(float t) { return .72f * S(0, .55f, t) * (1 - S(C, C + .25f, t) * .45f) * (1 - S(3.3f, 4.3f, t)); }
	@Override public float secousse(float t) { return coups(t, new float[] {D, .35f, 8}, new float[] {C, .8f, 4.5f}); }

	private static final float[][] TEINTES = {{1, .7f, .75f}, {1, .56f, .64f}, {1, .83f, .81f}, {1, .81f, .48f}, {1, .48f, .42f}}, FROIDES = {{.7f, .9f, 1}, {.5f, .8f, 1}, {.85f, .95f, 1}, {.65f, .7f, 1}, {.4f, .95f, .95f}};
	/** ou : 0 tombe du ciel, -1 vient du soleil, 1 et plus : jaillit d'un ennemi. */
	private record Petale(float t, int ou, float x, float y, float z, float vx, float vy, float vz, float s, float f) {}
	private static final Petale[] PET = new Petale[520];
	private static final Eclat[] ETI = new Eclat[12 * 24];
	private static final float[][] ENT = new float[12 * 7][];
	static {
		var R = new java.util.Random(53);
		for (int i = 0; i < PET.length; i++) { float a = R.nextFloat() * TAU, f = R.nextFloat() * 6;
			if (i < 50) PET[i] = new Petale(D + .1f + R.nextFloat() * 1.2f, 0, (R.nextFloat() - .5f) * 8, 4 + R.nextFloat() * 3, R.nextFloat(), (R.nextFloat() - .5f) * .6f, 0, (R.nextFloat() - .5f) * .6f, .12f + R.nextFloat() * .08f, f);
			else if (i > 330) { float r = (float) Math.sqrt(R.nextFloat()) * RS; PET[i] = new Petale(2.75f + R.nextFloat() * .6f, -1, cos(a) * r, 6.4f + sin(a) * r, 0, (R.nextFloat() - .5f) * 5, 1 + R.nextFloat() * 4, -3 - R.nextFloat() * 9, .2f + R.nextFloat() * .18f, f); }
			else { float v = 3 + R.nextFloat() * 11, h = (R.nextFloat() - .5f) * 2.2f, q = (float) Math.sqrt(Math.max(.1f, 1 - Math.abs(h) * .6f)); PET[i] = new Petale(C + .02f + R.nextFloat() * .1f, 1 + i, 0, 1.1f, 0, cos(a) * v * q, 2 + h * 4 + R.nextFloat() * 5, sin(a) * v * q, .13f + R.nextFloat() * .13f, f); } }
		for (int i = 0; i < ETI.length; i++) { float a = R.nextFloat() * TAU, v = 4 + R.nextFloat() * 10; ETI[i] = new Eclat(C + .02f, i % 12 + 1, 0, 1.1f, 0, cos(a) * v, (R.nextFloat() - .3f) * 9, sin(a) * v, -9, .3f + R.nextFloat() * .5f, .03f, 2); }
		for (int i = 0; i < ENT.length; i++) ENT[i] = new float[] {R.nextFloat() * PI, (R.nextFloat() - .5f) * 1.4f, 2 + R.nextFloat() * 2.2f, C + .03f + R.nextFloat() * .16f};
	}
	private static final float[][] CORPS = {{8, 8, 8, 0, 25, 5, 0}, {8, 12, 4, 0, 17, 2.5f, .45f}, {4, 12, 4, 6, 16, 6, -1.1f}, {4, 12, 4, -6, 16, -1, .7f}, {4, 12, 4, 2, 6, 3.5f, -.6f}, {4, 12, 4, -2, 6, -4, .7f}};

	@Override public void dessiner(Etat e, Toile w) {
		float t = e.t, q = t - D, I = t - C, B0 = A0 - e.force;
		soleil(e, w, t, I);
		// silhouettes d'or laissées par la course
		if (q > 0 && t < C + .3f) for (int i = 0; i < 7; i++) {
			float k = (i + .5f) / 7, a = q - k * .07f, z = L(A0, B0, k); if (a <= 0 || e.moi && i > 3) continue;
			float o = (.42f * exp(-a * 2.2f) + .1f) * (1 - S(C - .1f, C + .25f, t)) * (.5f + .5f * k), g = e.sol.y(0, z);
			Matrix4f m = new Matrix4f().translate(0, (Float.isNaN(g) ? L(0, e.pente, k) : g) - .25f, z).rotateY(PI);
			for (float[] b : CORPS) lueur(w, M.LUM, new Matrix4f(m).translate(b[3] / 16, b[4] / 16, b[5] / 16).rotateX(b[6]).scale(b[0] / 16, b[1] / 16, b[2] / 16), false, 1, .76f, .35f, o); }
		// vent de la course
		if (q > 0 && q < .4f) for (int i = 0; i < 16; i++) { float a = hs(i) * TAU, r = .4f + hs(i + 9) * 1.7f, y = 1.1f + sin(a) * r * .7f; if (y < .05f) continue;
			seg(w, new Vector3f(cos(a) * r, y, A0), new Vector3f(cos(a) * r, y + e.pente * cl(q / .25f), L(A0, B0, cl(q / .25f + hs(i + 4) * .3f))), .01f, .05f, 1, .85f, .6f, 0, .7f * (1 - S(.1f, .4f, q))); }
		trait(e, w, t, q, I, B0);
		// les entailles autour de chaque ennemi
		for (int i = 0; i < ENT.length; i++) { int v = i / 7; if (v >= e.voisins.length) break;
			float[] n = ENT[i]; float a = t - n[3]; if (a < 0 || a > .4f) continue;
			Vector3f c = new Vector3f(e.voisins[v]).add(0, 1.1f, 0), d = new Vector3f(cos(n[0]) * cos(n[1]), sin(n[0]), cos(n[0]) * sin(n[1])).mul(n[2]), A = new Vector3f(c).sub(d), B = new Vector3f(A).fma(2 * out(a / .09f), d), M_ = new Vector3f(A).lerp(B, .5f);
			float al = 1 - S(.08f, .4f, a);
			seg(w, A, M_, 0, .17f, 1, .4f, .2f, 0, .4f * al); seg(w, M_, B, .17f, 0, 1, .4f, .2f, .4f * al, 0); seg(w, A, M_, 0, .05f, 1, 1, .9f, 0, al); seg(w, M_, B, .05f, 0, 1, 1, .9f, al, 0); }
		// le déclic de la garde, puis l'éclat
		if (I > -.06f && I < 0) w.image(M.HALO_B, .2f, e.pente + 1.1f, B0, 1.6f, 1.6f, 1, .82f, .44f, 1);
		else if (I >= 0 && I < .7f) { float g = 4 + out(I * 4) * 13; w.image(M.HALO_B, 0, e.pente / 2 + 1.1f, (A0 + B0) / 2, g, g, 1, .82f, .44f, exp(-I * 7)); }
		eclats(e, w, ETI, t, 1, .85f, .6f, 1, .4f, .2f, .05f);
		petales(e, w, t, B0);
	}

	private static void soleil(Etat e, Toile w, float t, float I) {
		float mo = out((t - .1f) / .85f), sy = L(-RS - 1, 6.4f, mo) + .05f * sin(t * 2), fin = S(2.75f, 3.5f, t), gl = I > 0 ? out(I / .9f) * 1.5f + I * .25f : 0;
		// le disque se tourne vers celui qui regarde : on ne le voit jamais par la tranche
		float dx = w.oeil.x, dz = w.oeil.z - ZS, d = Math.max(.01f, (float) Math.sqrt(dx * dx + dz * dz)), nx = dx / d, nz = dz / d, X = -nz, Z = nx;
		if (fin < 1) {
			w.image(M.LUEUR, -nx * .8f, sy, ZS - nz * .8f, 27, 27, 1, .6f, .29f, Math.min(1, .55f * mo * (1 - fin) + (I > 0 ? .6f * exp(-I * 5) : 0)));
			float r = 17 * L(.4f, 1, mo) * (1 + .03f * sin(t * 5) + (I > 0 ? .25f * out(I * 2) : 0)), o = .8f * S(.2f, .9f, t) * (1 - fin) * (I > 0 ? 1 : .85f), ro = t * .12f;
			for (int c = 0; c < 4; c++) { float u = c == 0 || c == 3 ? -1 : 1, v = c < 2 ? -1 : 1, a = u * cos(ro) - v * sin(ro), b = u * sin(ro) + v * cos(ro); w.s(M.RAYONS, X * a * r - nx * .4f, sy + b * r, ZS + Z * a * r - nz * .4f, .5f + u / 2, .5f - v / 2, 1, .58f, .27f, o); }
			float op = (1 - fin) * S(0, .2f, t); M m = e.echo ? M.LUNE : M.SOLEIL;
			for (int k = 0; k < 2; k++) { float s = k == 1 ? -1 : 1, ox = cos(TH) * gl * s, oy = sin(TH) * gl * s + s * gl * .32f;
				for (int i = 0; i < 40; i++) for (int j = 0; j < 4; j++) for (int c = 0; c < 4; c++) { float a = TH + k * PI + (i + (c == 1 || c == 2 ? 1 : 0)) / 40f * PI, q = (j + (c > 1 ? 1 : 0)) / 4f, x = cos(a) * q, y = sin(a) * q, px = ox + x * RS;
					w.s(m, X * px, sy + oy + y * RS, ZS + Z * px, .5f + x * .497f, .5f - y * .497f, 1, 1, 1, op); } }
			if (e.auSol && mo > .01f) { float f = .75f * mo * (1 - fin); tapis(e, w, M.HALO_B, 0, 6, 9, 0, .03f, 1, .54f, .235f, x -> f); }
		}
	}

	/** Le trait de lumière suspendu en travers des ennemis, qui s'ouvre d'un coup. */
	private static void trait(Etat e, Toile w, float t, float q, float I, float B0) {
		if (q <= 0 || I >= .75f) return;
		float u = out(q / .09f), ou = I > 0 ? sin(PI * (float) Math.pow(cl(I / .75f), .45)) : 0, fr = .3f * (1 + .12f * sin(t * 40));
		Vector3f a = new Vector3f(-.9f, 1.62f, A0 - .6f), b = new Vector3f(-.9f + 1.8f * u, 1.62f + (e.pente - .95f) * u, L(A0 - .6f, B0 + 1.1f, u)), p = new Vector3f(a), n = new Vector3f();
		for (int i = 1; i <= 28; i++) { a.lerp(b, i / 28f, n); float w0 = larg((i - 1) / 28f), w1 = larg(i / 28f);
			seg(w, p, n, (.2f + ou * 1.5f) * w0, (.2f + ou * 1.5f) * w1, 1, .45f, .15f, fr, fr); seg(w, p, n, (.07f + ou * .75f) * w0, (.07f + ou * .75f) * w1, 1, .8f, .45f, .7f, .7f); seg(w, p, n, (.022f + ou * .35f) * w0, (.022f + ou * .35f) * w1, 1, 1, .95f, 1, 1); p.set(n); }
		if (I < 0 && q > .2f) { float g = t * 1.1f % 1; a.lerp(b, g, n); w.image(M.HALO_B, n.x, n.y, n.z, .9f, .9f, 1, .94f, .78f, sin(g * PI) * .9f); }
	}
	private static float larg(float x) { return (float) Math.pow(sin(PI * cl(x * .96f + .02f)), .6); }

	private static void petales(Etat e, Toile w, float t, float B0) {
		Matrix4f m = new Matrix4f(); Vector3f p = new Vector3f(), n = new Vector3f();
		// un pétale de cerisier : arrondi, avec son échancrure au bout
		float[][] F = {{0, -.5f}, {.27f, -.2f}, {.3f, .12f}, {0, .34f}, {.3f, .12f}, {.18f, .5f}, {0, .34f}, {0, .34f}, {0, -.5f}, {-.27f, -.2f}, {-.3f, .12f}, {0, .34f}, {-.3f, .12f}, {-.18f, .5f}, {0, .34f}, {0, .34f}};
		for (int i = 0; i < PET.length; i++) { Petale k = PET[i]; float a = t - k.t; if (a <= 0) continue;
			float ox = 0, oy = 0, oz = k.ou == 0 ? L(A0, B0, k.z) : k.ou < 0 ? ZS : 0;
			if (k.ou > 0) { if (e.voisins.length > 0) { Vector3f v = e.voisins[k.ou % e.voisins.length]; ox = v.x; oy = v.y; oz = v.z; } else { if (i % 3 > 0) continue; oz = L(A0, B0, hs(i)); oy = e.pente * hs(i); } }
			float f = (1 - exp(-2.2f * a)) / 2.2f, x = ox + (k.ou == 0 ? k.x : k.ou < 0 ? k.x : 0) + k.vx * f + .35f * sin(a * 2.4f + k.f), z = oz + k.vz * f + .3f * cos(a * 2 + k.f), g = e.sol.y(x, z), y = oy + k.y + k.vy * f - a * .85f - Math.max(0, a - .5f) * .25f;
			if (Float.isNaN(g)) g = -30;
			boolean pose = y < g + .04f; if (pose) y = g + .04f + i * .00004f;
			float s = k.s * 1.5f * S(0, .08f, a) * (1 - S(3.9f, 4.6f, t)); if (s < .005f) continue;
			m.translation(x, y, z); if (pose) m.rotateY(k.f).rotateX(PI / 2); else m.rotateXYZ(a * 3 + k.f, k.f + a * 2, sin(a * 3 + k.f)); m.scale(s);
			float[] c = (e.echo ? FROIDES : TEINTES)[i % 5]; float l = .78f + .22f * Math.abs(m.transformDirection(0, 0, 1, n).normalize().y);
			for (float[] v : F) { m.transformPosition(v[0], v[1], 0, p); w.s(M.VOXEL, p.x, p.y, p.z, 0, 0, c[0] * l, c[1] * l, c[2] * l, 1); } }
	}
}
