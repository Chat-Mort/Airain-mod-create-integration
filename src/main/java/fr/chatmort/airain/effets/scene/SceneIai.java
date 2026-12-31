package fr.chatmort.airain.effets.scene;

import static fr.chatmort.airain.effets.scene.Pinceau.*;
import static fr.chatmort.airain.effets.scene.SceneJugement.*;

import org.joml.Matrix4f;
import org.joml.Vector3f;

import fr.chatmort.airain.effets.scene.SceneJugement.Etat;
import fr.chatmort.airain.effets.scene.Toile.M;

/**
 * 2.0 : l'Iai de l'Empire. Un soleil levant monte dans le dos du joueur, serti dans un engrenage géant ; il traverse ses ennemis en un éclair,
 * rengaine, puis la coupe s'ouvre et tranche le soleil et son engrenage. L'Écho a sa propre scène (SceneIaiEcho). Celui qui frappe part de (0, 0, 4,6) et arrive e.force blocs plus loin, vers -z.
 */
public final class SceneIai implements Scene {
	/** Départ de la ruée, puis moment où la coupe s'ouvre. */
	public static final float D = .95f, C = 2.05f;
	private static final float A0 = 4.6f, TH = -.2f, ZS = 12.5f, RS = 6, YS = 6.2f;
	@Override public float duree() { return 4.6f; }
	@Override public float fige() { return D; }
	@Override public float suit() { return C; }
	@Override public float voile(float t) { return .72f * S(0, .55f, t) * (1 - S(C, C + .25f, t) * .45f) * (1 - S(3.3f, 4.3f, t)); }
	@Override public float secousse(float t) { return coups(t, new float[] {D, .35f, 8}, new float[] {C, .8f, 4.5f}); }

	private static final float[][] TEINTES = {{1, .7f, .75f}, {1, .56f, .64f}, {1, .83f, .81f}, {1, .81f, .48f}, {1, .48f, .42f}};
	/** ou : 0 tombe du ciel, -1 vient du soleil, 1 et plus : jaillit d'un ennemi. */
	private record Petale(float t, int ou, float x, float y, float z, float vx, float vy, float vz, float s, float f) {}
	private static final Petale[] PET = new Petale[520];
	private static final Eclat[] ETI = new Eclat[12 * 24];
	private static final float[][] ENT = new float[12 * 7][];
	static {
		var R = new java.util.Random(53);
		for (int i = 0; i < PET.length; i++) { float a = R.nextFloat() * TAU, f = R.nextFloat() * 6;
			if (i < 50) PET[i] = new Petale(D + .1f + R.nextFloat() * 1.2f, 0, (R.nextFloat() - .5f) * 8, 4 + R.nextFloat() * 3, R.nextFloat(), (R.nextFloat() - .5f) * .6f, 0, (R.nextFloat() - .5f) * .6f, .12f + R.nextFloat() * .08f, f);
			else if (i > 330) { float r = (float) Math.sqrt(R.nextFloat()) * RS; PET[i] = new Petale(2.75f + R.nextFloat() * .6f, -1, cos(a) * r, YS + sin(a) * r, 0, (R.nextFloat() - .5f) * 5, 1 + R.nextFloat() * 4, -3 - R.nextFloat() * 9, .2f + R.nextFloat() * .18f, f); }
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
		gouttes(e, w, t, B0);
		// les entailles autour de chaque ennemi
		for (int i = 0; i < ENT.length; i++) { int v = i / 7; if (v >= e.voisins.length) break;
			float[] n = ENT[i]; float a = t - n[3]; if (a < 0 || a > .4f) continue;
			Vector3f c = new Vector3f(e.voisins[v]).add(0, 1.1f, 0), d = new Vector3f(cos(n[0]) * cos(n[1]), sin(n[0]), cos(n[0]) * sin(n[1])).mul(n[2]), A = new Vector3f(c).sub(d), B = new Vector3f(A).fma(2 * out(a / .09f), d), M_ = new Vector3f(A).lerp(B, .5f);
			float al = 1 - S(.08f, .4f, a);
			seg(w, A, M_, 0, .17f, 1, .4f, .2f, 0, .4f * al); seg(w, M_, B, .17f, 0, 1, .4f, .2f, .4f * al, 0); seg(w, A, M_, 0, .05f, 1, 1, .9f, 0, al); seg(w, M_, B, .05f, 0, 1, 1, .9f, al, 0); }
		// le déclic de la garde, puis l'éclat
		if (I > -.06f && I < 0 && !e.moi) w.image(M.HALO_B, .2f, e.pente + 1.1f, B0, 1.6f, 1.6f, 1, .82f, .44f, 1);
		if (I >= 0 && I < .7f) { float g = 4 + out(I * 4) * 13; w.image(M.HALO_B, 0, e.pente / 2 + 1.1f, (A0 + B0) / 2, g, g, 1, .82f, .44f, exp(-I * 7)); }
		eclats(e, w, ETI, t, 1, .85f, .6f, 1, .4f, .2f, .05f);
		petales(e, w, t, B0);
	}

	private static void soleil(Etat e, Toile w, float t, float I) {
		float mo = out((t - .1f) / .85f), sy = L(-RS - 3.5f, YS, mo) + .05f * sin(t * 2), fin = S(2.75f, 3.5f, t), gl = I > 0 ? out(I / .9f) * 1.5f + I * .25f : 0;
		// le disque se tourne vers celui qui regarde : on ne le voit jamais par la tranche
		float dx = w.oeil.x, dz = w.oeil.z - ZS, d = Math.max(.01f, (float) Math.sqrt(dx * dx + dz * dz)), nx = dx / d, nz = dz / d, X = -nz, Z = nx;
		engrenages(w, t, I, mo, sy, gl, new Matrix4f(X, 0, Z, 0, 0, 1, 0, 0, nx, 0, nz, 0, 0, 0, ZS, 1));
		if (fin < 1) {
			w.image(M.LUEUR, -nx * .8f, sy, ZS - nz * .8f, 27, 27, 1, .6f, .29f, Math.min(1, .55f * mo * (1 - fin) + (I > 0 ? .6f * exp(-I * 5) : 0)));
			float r = 17 * L(.4f, 1, mo) * (1 + .03f * sin(t * 5) + (I > 0 ? .25f * out(I * 2) : 0)), o = .8f * S(.2f, .9f, t) * (1 - fin) * (I > 0 ? 1 : .85f), ro = t * .12f;
			for (int c = 0; c < 4; c++) { float u = c == 0 || c == 3 ? -1 : 1, v = c < 2 ? -1 : 1, a = u * cos(ro) - v * sin(ro), b = u * sin(ro) + v * cos(ro); w.s(M.RAYONS, X * a * r - nx * .4f, sy + b * r, ZS + Z * a * r - nz * .4f, .5f + u / 2, .5f - v / 2, 1, .58f, .27f, o); }
			float op = (1 - fin) * S(0, .2f, t); M m = M.SOLEIL;
			for (int k = 0; k < 2; k++) { float s = k == 1 ? -1 : 1, ox = cos(TH) * gl * s, oy = sin(TH) * gl * s + s * gl * .32f;
				for (int i = 0; i < 40; i++) for (int j = 0; j < 4; j++) for (int c = 0; c < 4; c++) { float a = TH + k * PI + (i + (c == 1 || c == 2 ? 1 : 0)) / 40f * PI, q = (j + (c > 1 ? 1 : 0)) / 4f, x = cos(a) * q, y = sin(a) * q, px = ox + x * RS;
					w.s(m, X * px, sy + oy + y * RS, ZS + Z * px, .5f + x * .497f, .5f - y * .497f, 1, 1, 1, op); } }
			if (e.auSol && mo > .01f) { float f = .75f * mo * (1 - fin); tapis(e, w, M.HALO_B, 0, 6, 9, 0, .03f, 1, .54f, .235f, x -> f); }
		}
	}

	// ------------------------------------------------------------ l'engrenage géant, ses pignons et l'airain fondu
	private static final int NG = 40;
	private static final float RP = 7.75f, MO = RP / NG;
	/** Les pignons : place sur le pourtour, nombre de dents. */
	private static final float[][] PIG = {{.12f, 12}, {.62f, 8}, {1.06f, 14}, {1.6f, 9}, {2.08f, 13}, {2.55f, 8}, {3, 11}};
	private static final Eclat[] GERBE = new Eclat[320];
	private record Dent(float x, float y, float vx, float vy, float vz, float s, float r) {}
	private static final Dent[] DEN = new Dent[46];
	static {
		var R = new java.util.Random(77);
		for (int i = 0; i < GERBE.length; i++) { float s = i % 2 == 0 ? 1 : -1, r = s * (RS + .2f + R.nextFloat() * 1.7f);
			GERBE[i] = new Eclat(C + .02f + R.nextFloat() * .35f, 0, cos(TH) * r, YS + sin(TH) * r, .9f, s * (4 + R.nextFloat() * 16), (R.nextFloat() - .25f) * 11, 3 + R.nextFloat() * 9, -13, .5f + R.nextFloat(), .07f, .6f); }
		for (int i = 0; i < DEN.length; i++) { float s = i % 2 == 0 ? 1 : -1, r = s * (RS + .3f + R.nextFloat() * 1.6f);
			DEN[i] = new Dent(cos(TH) * r, YS + sin(TH) * r, s * (1 + R.nextFloat() * 7), 3 + R.nextFloat() * 7, 5 + R.nextFloat() * 11, .18f + R.nextFloat() * .34f, R.nextFloat() * 6); }
	}
	/** La rotation avance par à-coups de plus en plus serrés, comme une horloge, et se fige à la ruée. */
	private static float rot(float t) { float x = Math.min(t, D), u = x * x * 9 + x * 2, k = (float) Math.floor(u); return (k + back((u - k) / .55f)) * TAU / NG * .5f; }

	/** R : le repère du soleil, tourné vers celui qui regarde (x à droite, y en haut, z vers lui). */
	private static void engrenages(Toile w, float t, float I, float mo, float sy, float gl, Matrix4f R) {
		if (t < .08f || t > 4.2f) return;
		float RF = rot(D), th = rot(t) - RF, ch = Math.max(0, t - 2.45f), ouv = S(0, .1f, I) * exp(-Math.max(0, I) * 2.2f), r = Math.min(1, .95f + ouv), g = .68f + ouv * .3f, b = .36f + ouv * .2f;
		for (int k = 0; k < 2; k++) { float s = k == 1 ? -1 : 1;                    // deux moitiés, déjà prêtes à être tranchées
			Matrix4f m = new Matrix4f(R).translate(cos(TH) * gl * s, sy + sin(TH) * gl * s + s * gl * .32f - 2.2f * ch * ch, -.75f).rotateZ(TH + th + (k == 1 ? 1 : -1) * gl * .03f - s * ch * ch * .12f);
			roue(w, m, NG, MO, RS + .12f, .9f, 2, k * NG / 2, (k + 1) * NG / 2, true, r, g, b, t < 2.75f ? null : (i, q) -> { float f = S(2.8f + hs(i) * .4f, 3.2f + hs(i) * .5f, t), a = (i + .5f) / NG * TAU; q.translate(cos(a) * f * 2.5f, sin(a) * f * 2.5f - f * f * 2, f * 2); return 1 - f; }); }
		for (int i = 0; i < PIG.length; i++) {
			float c = PIG[i][0], n = PIG[i][1], ne = back((t - .12f - i * .07f) / .4f), a = I - .04f - i * .02f, x = cos(c) * (RP + n * MO), y = sy + sin(c) * (RP + n * MO), z = 0, fin = 1 - S(2.9f, 3.6f, t);
			if (t < .12f + i * .07f || ne * fin < .02f) continue;
			// les secteurs commencent au creux d'une dent : la grande roue est dessinée décalée d'une demi-dent, le pignon engrène entre deux
			Matrix4f m = new Matrix4f(R); float ps = c + PI - (NG / n) * (th - c + TH + PI / NG) + PI / n - PI / n; ps += PI / n;
			if (a > 0) { x += cos(c) * (4 + hs(i) * 4) * a; y += (3 + hs(i + 3) * 5) * a - 5 * a * a; z = (3 + hs(i + 7) * 4) * a; }
			m.translate(x, y, z - .4f); if (a > 0) m.rotateX((hs(i) * 4 - 2) * a).rotateY((hs(i + 1) * 4 - 2) * a); m.rotateZ(ps - PI / n + (a > 0 ? 5 * (i % 2 == 1 ? 1 : -1) * a : 0)).scale(ne * fin);
			roue(w, m, (int) n, MO, n * MO * .34f, .6f, 1, 0, (int) n, true, .95f, .68f, .36f, null); }
		if (I <= 0) return;
		// la gerbe d'étincelles et les dents arrachées, le long de la coupe
		Vector3f A = new Vector3f(), B = new Vector3f();
		for (Eclat p : GERBE) { float a = t - p.t(); if (a <= 0 || a > p.vie()) continue; float q = 1 - a / p.vie();
			for (int k = 0; k < 2; k++) { float u = Math.max(0, a - k * .07f), d = (1 - exp(-p.f() * u)) / p.f(); R.transformPosition(p.x() + p.vx() * d, Math.max(.05f, p.y() + p.vy() * d + p.g() * u * u / 2), p.z() + p.vz() * d, k == 0 ? A : B); }
			w.ruban(B, A, p.l() * .3f, p.l() * (.4f + q), 0, 0, 0, q, .9f * q, .6f * q); }
		if (I < 1.9f) for (Dent d : DEN) { float y = d.y + d.vy * I - 9 * I * I, s = d.s * (1 - S(1.5f, 1.9f, I)), u = y < 0 ? Math.min(I, 1.3f) : I; if (s < .01f) continue;
			boite(w, M.AIRAIN, new Matrix4f(R).translate(d.x + d.vx * I, Math.max(d.s / 2, y), .5f + d.vz * u).rotate(d.r + I * 7, AX).scale(s), 1, 1, 1, .35f, .17f, .03f); }
	}

	/** L'airain fondu goutte de la coupe suspendue, puis refroidit au sol. */
	private static void gouttes(Etat e, Toile w, float t, float B0) {
		Vector3f A = new Vector3f(), B = new Vector3f();
		for (int i = 0; i < 70; i++) {
			boolean tot = i < 34; float u = (i + .5f) / 70, a = t - (tot ? D + .12f + hs(i) * .85f : C + .02f + hs(i * 2) * .4f); if (a <= 0 || t > 4.4f) continue;
			float vx = (hs(i + 5) - .5f) * (tot ? .3f : 2.6f), vy = tot ? 0 : hs(i + 8) * 2.5f, vz = (hs(i + 2) - .5f) * (tot ? .3f : 2.6f), s = .07f + hs(i + 4) * .12f;
			float x = -.9f + 1.8f * u, y0 = 1.62f + (e.pente - .95f) * u, z = L(A0 - .6f, B0 + 1.1f, u), g = e.sol.y(x, z), h = y0 - (Float.isNaN(g) ? -9 : g), f = (vy + (float) Math.sqrt(vy * vy + 36 * Math.max(.05f, h))) / 18;
			if (a < f) { float v = vy - 18 * a; A.set(x + vx * a, y0 + vy * a - 9 * a * a, z + vz * a); B.set(A.x - vx * .05f, A.y - v * .05f, A.z - vz * .05f); w.ruban(B, A, s * .3f, s, .2f, .07f, .01f, 1, .8f, .35f); }
			else if (!Float.isNaN(g)) { float b = a - f, k = S(0, 1.1f, b), r = s * 3.5f * out(b * 6), px = x + vx * f, pz = z + vz * f, o = 1 - S(3.7f, 4.4f, t);
				for (int c = 0; c < 4; c++) { float p = c == 0 || c == 3 ? -1 : 1, q = c < 2 ? -1 : 1; w.s(M.FUMEE, px + p * r, g + .05f + i * .0004f, pz + q * r, .5f + p / 2, .5f + q / 2, L(1, .55f, k), L(.85f, .32f, k), L(.3f, .12f, k), o); } }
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
			float[] c = TEINTES[i % 5]; float l = .78f + .22f * Math.abs(m.transformDirection(0, 0, 1, n).normalize().y);
			for (float[] v : F) { m.transformPosition(v[0], v[1], 0, p); w.s(M.VOXEL, p.x, p.y, p.z, 0, 0, c[0] * l, c[1] * l, c[2] * l, 1); } }
	}
}
