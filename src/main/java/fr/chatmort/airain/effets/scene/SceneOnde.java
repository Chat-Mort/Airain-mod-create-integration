package fr.chatmort.airain.effets.scene;

import static fr.chatmort.airain.effets.scene.Pinceau.*;
import static fr.chatmort.airain.effets.scene.SceneJugement.*;

import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import fr.chatmort.airain.effets.scene.SceneJugement.Etat;
import fr.chatmort.airain.effets.scene.Toile.M;

/**
 * 2.0 : l'Onde. Un œil d'Écho s'ouvre devant la lame, cherche, fixe sa cible, puis hurle un tunnel d'anneaux dentés ;
 * la silhouette des ennemis soufflés reste imprimée dans l'air. L'origine est au sol, 4,6 blocs devant celui qui frappe.
 */
final class SceneOnde implements Scene {
	static final float TI = 1;
	private static final float EY = 2.1f, EZ = 2, W = 3.1f;
	@Override public float duree() { return 4.2f; }
	@Override public float fige() { return TI; }
	@Override public float suit() { return 0; }
	@Override public float voile(float t) { return .45f * S(0, .8f, t) * (1 - S(2.8f, 3.8f, t)); }
	@Override public float secousse(float t) { return Math.max(coups(t, new float[] {TI, .85f, 4.5f}), Math.max(.3f * S(TI, TI + .05f, t) * (1 - S(1.7f, 2.1f, t)), t < TI ? .06f * S(.6f, 1, t) : 0)); }

	private record Pieu(float z, float x, float h, float i, float s) {}
	private static final Pieu[] PIE = new Pieu[70];
	private record Debris(float z, float a, float v, float s, float vie, float q) {}
	private static final Debris[] DEB = new Debris[90];
	private record Filet(float t, float a, float r, float z, float vie) {}
	private static final Filet[] FIL = new Filet[70];
	private static final Eclat[] ETI = new Eclat[12 * 24];
	static {
		var R = new java.util.Random(41);
		for (int i = 0; i < PIE.length; i++) { float c = i / 70f; PIE[i] = new Pieu(1 - c * 11, (R.nextBoolean() ? -1 : 1) * (.55f + R.nextFloat() * .5f + c * .5f), .15f + R.nextFloat() * .4f, .3f + R.nextFloat() * .5f, .45f + R.nextFloat() * .35f); }
		for (int i = 0; i < DEB.length; i++) DEB[i] = new Debris(1.4f - R.nextFloat() * 11.5f, (R.nextFloat() - .5f) * 2.4f, 3 + R.nextFloat() * 6, .1f + R.nextFloat() * .2f, 1 + R.nextFloat() * .7f, R.nextFloat());
		for (int i = 0; i < FIL.length; i++) FIL[i] = new Filet(.35f + R.nextFloat() * .55f, R.nextFloat() * TAU, 2.5f + R.nextFloat() * 3.5f, (R.nextFloat() - .6f) * 5, .3f + R.nextFloat() * .25f);
		for (int i = 0; i < ETI.length; i++) { int k = i % 12; float a = R.nextFloat() * TAU;
			ETI[i] = i / 12 < 16 ? new Eclat(TI + .12f + k * .02f, k + 1, 0, 1.2f, 0, cos(a) * 6, sin(a) * 6 + 2, -6 - R.nextFloat() * 10, -6, .3f + R.nextFloat() * .5f, .04f, 0)
				: new Eclat(2.95f, k + 1, 0, .4f + R.nextFloat() * 1.6f, 0, (R.nextFloat() - .5f) * 3, (R.nextFloat() - .2f) * 3, (R.nextFloat() - .5f) * 3, -4, .5f + R.nextFloat() * .6f, .05f, 0); }
	}

	private static float paupiere(float x, float o) { return o * 1.95f * (float) Math.pow(Math.max(0, 1 - x * x / (W * W)), .85); }
	/** Hauteur de l'axe de l'onde, qui vise sa cible. */
	private static float axe(Etat e, float z) { return EY + e.pente * (EZ - z); }

	@Override public void dessiner(Etat e, Toile w) {
		float t = e.t, I = t - TI;
		if (e.pointe != null) w.image(M.HALO_B, e.pointe.x, e.pointe.y, e.pointe.z, 1.1f, 1.1f, .56f, .91f, 1, S(.05f, .4f, t) * (1 - S(2.3f, 2.9f, t)));
		oeil(e, w, t, I);
		cercles(e, w, t, I);
		tunnel(e, w, t, I);
		empreintes(e, w, t);
		if (e.auSol) sillon(e, w, I);
		eclats(e, w, ETI, t, .7f, .95f, 1, .4f, .3f, 1, .05f);
		// la larme
		float q = t - 3.1f, g = e.sol.y(0, EZ), yl = EY - .2f - 14 * q * q;
		if (Float.isNaN(g)) g = 0;
		if (q > 0 && q < .75f) { boolean bas = yl < g + .1f; w.image(M.HALO_B, 0, Math.max(g + .1f, yl), EZ - .1f, bas ? 1.8f : .7f, bas ? 1.8f : .7f, .62f, .95f, 1, 1 - S(.4f, .75f, q));
			if (!bas) w.ruban(new Vector3f(0, yl + .5f, EZ - .1f), new Vector3f(0, yl, EZ - .1f), 0, .1f, 0, 0, 0, .8f, 1, 1); }
		float q2 = (q - .36f) / .6f; if (q2 > 0 && q2 < 1 && e.auSol) anneau(e, w, 0, EZ, out(q2) * 2, .06f, .56f, .91f, 1, 1 - q2);
	}

	/** Grand cercle de magie derrière l'œil, huit petits autour, puis une file de cercles posés sur le trajet de l'onde. */
	private static void cercles(Etat e, Toile w, float t, float I) {
		float f = S(.1f, .5f, t) * (1 - S(2.6f, 3.2f, t)), kb = I > 0 ? exp(-I * 4) : 0, tr = e.moi ? .4f : 1, y = EY + .35f;
		for (int i = 0; i < 2; i++) cercle(w, i, new Matrix4f().translate(0, y, EZ + .35f + i * .06f).rotateZ((i == 1 ? -1 : 1) * t * (.5f + 2 * S(TI - .2f, TI + .4f, t))), 3.75f * (1 + .12f * kb), S(.08f + i * .12f, .6f + i * .12f, t), f * tr * (.9f + kb));
		for (int i = 0; i < 8; i++) if (t > .4f + i * .04f) { float a = i / 8f * TAU + PI / 8 + t * .35f; cercle(w, 3 + i % 4, new Matrix4f().translate(cos(a) * 4.4f, y + sin(a) * 4.4f, EZ + .3f).rotateZ(-t * 2), .75f * back((t - .4f - i * .04f) / .3f), 1, f * tr); }
		for (int i = 0; i < 6; i++) { float a = I - i * .05f, q = 1 - S(1 + i * .05f, 1.35f + i * .05f, I), z = EZ - 1.2f - i * 2.15f * e.force; if (a <= 0 || q <= 0) continue;
			cercle(w, new int[] {1, 3, 4, 2, 5, 6}[i], new Matrix4f().translate(0, axe(e, z) - .12f * i, z).rotateX((float) Math.atan(e.pente)).rotateZ((i % 2 == 1 ? -1 : 1) * t * 2.6f), (1.05f + i * .3f) * back(a / .2f) * (1 + (1 - q) * .4f), 1, q * (e.moi ? .55f : 1)); }
		for (int i = 0; i < e.voisins.length; i++) { float a = t - TI - .05f - Math.max(0, EZ - e.voisins[i].z) / 34; if (a > 0) cercleAuSol(e, w, 3 + i % 4, e.voisins[i].x, e.voisins[i].z, 1.25f * out(a / .3f), t * 1.6f, .06f + i * .004f, 1 - S(2.9f, 3.3f, t)); }
		// des runes aspirées par la pupille
		for (int i = 0; i < 26; i++) { float u = (t - .35f - hs(i) * .5f) / (.35f + hs(i * 3.1f) * .2f); if (u <= 0 || u >= 1) continue; float r = (3 + hs(i * 2.7f) * 2.5f) * (1 - u * u), A = hs(i * 1.3f) * TAU + u * 2.2f;
			rune(w, i, cos(A) * r, EY + sin(A) * r * .8f, EZ - .3f - 1.5f * (1 - u), .8f * (1 - u * .6f), .62f, .86f, 1, S(0, .3f, u) * (e.moi ? .6f : 1)); }
	}

	private static void oeil(Etat e, Toile w, float t, float I) {
		// hésite, s'ouvre, s'écarquille, cligne, se ferme
		float o = .3f * S(.08f, .22f, t) - .18f * S(.24f, .3f, t) + .88f * back((t - .3f) / .3f) * S(.3f, .34f, t);
		o += .22f * S(TI - .02f, TI + .05f, t) * (1 - S(1.8f, 2.3f, t));
		if (t > 2.35f) o *= 1 - S(2.45f, 2.53f, t) * .95f + S(2.56f, 2.68f, t) * .8f - S(3, 3.25f, t) * .85f;
		o = Math.max(0, o);
		// le regard : à gauche, à droite, puis il fixe
		float cx = .75f * S(.5f, .56f, t) * (1 - S(.64f, .7f, t)) - .8f * S(.64f, .7f, t) * (1 - S(.78f, .86f, t)), cy = .12f - .1f * S(.78f, .86f, t) + (I > 0 && I < .9f ? .03f * sin(t * 70) : 0), co = S(.8f, TI, t) * (1 - S(2, 2.4f, t));
		if (o > .012f && t < 3.35f) {
			float op = e.moi ? L(.6f, .1f, S(TI - .12f, TI + .05f, t)) : 1, vif = .85f + .15f * sin(t * 9);     // à la 1re personne on voit au travers
			bande(w, M.FOND, o, 0, 0, 99, 99, 0, 1, op * (e.moi ? .7f : 1));
			bande(w, M.IRIS, o, cx, cy, 1.5f, 1.5f, .02f, vif, op);
			bande(w, M.PUPILLE, o, cx, cy, L(.42f, .12f, co) + (I > 0 ? .1f * exp(-I * 4) : 0), L(.5f, 1, co), .04f, 1, op);
		}
		if (t > .05f && t < 3.4f) {
			float al = S(.05f, .2f, t) * (1 - S(3.25f, 3.4f, t)), ouv = Math.max(.012f, o); Vector3f p = new Vector3f(), q = new Vector3f();
			for (float s : new float[] {1, -.8f}) {
				for (int i = 0; i <= 36; i++) { float x = -W + 2 * W * i / 36; q.set(x, EY + s * paupiere(x, ouv), EZ - .06f); if (i > 0) { float f = .4f + .6f * sin(i / 36f * PI); seg(w, p, q, .3f * f, .3f * f, .35f, .3f, 1, .4f * al, .4f * al); seg(w, p, q, .09f * f, .09f * f, .75f, .97f, 1, al, al); } p.set(q); }
				for (int i = 1; i < 9; i++) { float x = -W + 2 * W * i / 9, y = s * paupiere(x, ouv), l = (.35f + .35f * sin(i / 9f * PI)) * Math.min(1, o * 2 + .2f); p.set(x, EY + y, EZ - .06f); q.set(x * 1.12f, EY + y + Math.signum(s) * l, EZ - .06f); seg(w, p, q, .07f, 0, .7f, .95f, 1, al, 0); }
			}
		}
		w.image(M.LUEUR, 0, EY, EZ + .3f, 9, 6 * Math.min(1, o + .2f), .44f, .78f, 1, .5f * S(.1f, .5f, t) * (1 - S(3, 3.3f, t)) * (e.moi ? .5f : 1));
		float fl = I > 0 ? exp(-I * 4) : S(.75f, TI, t);
		if (t > .75f && I < .9f) { float g = I > 0 ? 4 + out(I * 3) * 8 : .4f + 2.4f * fl; w.image(M.LUEUR, cx, EY + cy, EZ - .3f, g, g, .79f, .96f, 1, fl); }
		for (Filet f : FIL) { float a = t - f.t; if (a < 0 || a > f.vie) continue; float u = a / f.vie;          // tout est aspiré vers la pupille
			trainee(w, (x, p) -> { float k = 1 - x * x, r = f.r * k, g = f.a + x * 2.4f; p.set(cos(g) * r, EY + sin(g) * r * .8f, EZ - .2f + f.z * k); }, Math.max(0, u - .25f), u, 6, .07f, .6f, .9f, 1, .9f * S(0, .3f, u)); }
	}

	/** Une image vue entre les deux paupières : bandes verticales coupées par leur courbe. */
	private static void bande(Toile w, M m, float o, float cx, float cy, float rx, float ry, float dz, float vif, float al) {
		int N = 40; float[] X = new float[N + 1], B = new float[N + 1], H = new float[N + 1]; boolean fond = rx > 90;
		float x0 = Math.max(-W, cx - rx), x1 = Math.min(W, cx + rx);
		for (int i = 0; i <= N; i++) { X[i] = L(x0, x1, i / (float) N); float y = paupiere(X[i], o); B[i] = Math.max(cy - ry, -y * .8f); H[i] = Math.max(B[i], Math.min(cy + ry, y)); }
		for (int i = 0; i < N; i++) for (int c = 0; c < 4; c++) { int j = i + (c == 1 || c == 2 ? 1 : 0); float y = c > 1 ? H[j] : B[j];
			w.s(m, X[j], EY + y, EZ - dz, fond ? X[j] / (2 * W) + .5f : (X[j] - cx) / (2 * rx) + .5f, fond ? .5f - y / 3.6f : .5f - (y - cy) / (2 * ry), vif, vif, vif, al); }
	}

	private static void tunnel(Etat e, Toile w, float t, float I) {
		if (I <= 0) return;
		float P = 12.5f * e.force, por = P * cl(I / .36f), fo = S(0, .05f, I) * (1 - S(.75f, 1.15f, I));
		Vector3f[] A = new Vector3f[49], B = new Vector3f[49]; for (int i = 0; i < 49; i++) { A[i] = new Vector3f(); B[i] = new Vector3f(); }
		for (int i = 0; i < 15; i++) {                                              // les anneaux dentés
			float a = I - i * .055f, z = a * 26 * (1 - .25f * cl(a)), k = z / P; if (a <= 0 || k >= 1) continue;
			float r = (.55f + k * 1.7f) * (1 + .12f * sin(t * 30 + i)), al = .95f * S(0, .08f, k) * (1 - S(.7f, 1, k)), Z = EZ - .3f - z, g = e.sol.y(0, Z), ax = axe(e, Z);
			Matrix4f m = new Matrix4f().translate(.22f * sin(z * .9f - t * 9) * k, Math.max(ax - .9f * k, (Float.isNaN(g) ? -99 : g) + r * .62f) + .22f * cos(z * .9f - t * 9) * k, Z)
				.rotateXYZ(.18f * sin(i + t * 6), .18f * cos(i * 2 + t * 6), (i % 2 == 1 ? 1 : -1) * t * 7 + i).scale(r);
			for (int s = 0; s <= 48; s++) { int q = s % 4; float an = (s / 4 + new float[] {0, .14f, .38f, .52f}[q]) / 12 * TAU, d = q == 1 || q == 2 ? 1.13f : 1; m.transformPosition(cos(an) * d, sin(an) * d, 0, A[s]); m.transformPosition(cos(an) * .84f, sin(an) * .84f, 0, B[s]); }
			float cr = i % 2 == 1 ? .44f : .6f, cg = i % 2 == 1 ? .86f : .48f;
			for (int s = 0; s < 48; s++) { w.s(M.LUM, A[s].x, A[s].y, A[s].z, 0, 0, cr, cg, 1, al); w.s(M.LUM, A[s + 1].x, A[s + 1].y, A[s + 1].z, 0, 0, cr, cg, 1, al); w.s(M.LUM, B[s + 1].x, B[s + 1].y, B[s + 1].z, 0, 0, cr, cg, 1, al); w.s(M.LUM, B[s].x, B[s].y, B[s].z, 0, 0, cr, cg, 1, al); }
		}
		if (fo <= .01f) return;
		Matrix4f m = new Matrix4f().translate(0, EY, EZ).rotateX(-PI / 2 + (float) Math.atan(e.pente));
		float v = .75f + .08f * sin(t * 60);
		tube(w, m, 1.25f * v * .45f, 1.25f * v, por, 3, .66f, .94f, 1, .5f * fo); tube(w, m, 1.1f, 2, por, 3, .48f, .36f, 1, .4f * fo);
		for (int k = 0; k < 4; k++) { int n = k;
			trainee(w, (x, p) -> { float z = x * por, r = .5f + x * 1.3f, g = z * .95f - t * 16 + n * PI / 2, Z = EZ - .3f - z, s = e.sol.y(0, Z); p.set(cos(g) * r, Math.max((Float.isNaN(s) ? -99 : s) + .1f, axe(e, Z) - .5f * x + sin(g) * r), Z); },
				1, 0, 46, .2f, k % 2 == 1 ? .45f : .55f, k % 2 == 1 ? .9f : .35f, 1, .95f * fo); }
	}

	private static final float[][] CORPS = {{8, 8, 0, 28, 0}, {8, 12, 0, 18, 0}, {4, 4, 6, 22, 0}, {4, 4, -6, 22, 0}, {4, 12, 2, 6, 0}, {4, 12, -2, 6, 0}, {4, 4, 6, 21.5f, .3f}, {4, 4, -6, 21.5f, .3f}};
	private static void empreintes(Etat e, Toile w, float t) {
		float d = t - 2.95f; if (d > .3f) return;
		for (int i = 0; i < e.voisins.length; i++) {
			Vector3f z = e.voisins[i]; float a = t - TI - .05f - Math.max(0, EZ - z.z) / 34; if (a <= 0) continue;
			float h = i < e.tailles.length ? e.tailles[i] / 1.95f : 1, al = S(0, .06f, a) * (1 - S(0, .3f, d)), li = al * (.55f + .45f * exp(-a * 2) + .2f * sin(t * 13 + i));
			Matrix4f m = new Matrix4f().translate(z.x + (d > -.35f && d < 0 ? .03f * sin(t * 90) : 0), z.y, z.z).rotateY((float) Math.atan2(e.lanceur.x - z.x, e.lanceur.z - z.z)).scale(h * (1 + S(0, .3f, d) * .3f), h, h);
			for (float[] b : CORPS) lueur(w, M.OMBRE, en(m, b[2] / 16, b[3] / 16, b[4], b[0] / 16 + .1f, b[1] / 16 + .1f, .3f), true, .49f, .9f, 1, li);
			for (float[] b : CORPS) lueur(w, M.OMBRE, en(m, b[2] / 16, b[3] / 16, b[4], b[0] / 16, b[1] / 16, .22f), false, .07f, .04f, .22f, .86f * al);
		}
	}

	/** Le sol labouré sous l'onde. */
	private static void sillon(Etat e, Toile w, float I) {
		if (I <= 0) return;
		Matrix4f m = new Matrix4f(); Quaternionf q = new Quaternionf(); float c = .35f * exp(-I * 2);
		for (Pieu p : PIE) { float z = EZ - (EZ - p.z) * e.force, k = back((I - (1.4f - z) / 34) / .16f) * (1 - S(2.2f, 2.9f, I)); if (I < (1.4f - z) / 34 || k <= .01f) continue;
			float x = p.x * (1 + .15f * k), g = e.sol.y(x, z); if (Float.isNaN(g) || Math.abs(g - axe(e, z) + EY) > 1.6f) continue;
			q.rotationZ(-Math.signum(p.x) * p.i * k); m.translationRotateScale(x, g - .5f * p.s + p.h * k, z, q.x, q.y, q.z, q.w, p.s, p.s, p.s); terre(e, w, m, sol(e, x, z), .3f * c, .6f * c, c, .3f); }
		for (Debris d : DEB) { float z0 = EZ - (EZ - d.z) * e.force, a = I - (1.4f - z0) / 34; if (a <= 0 || a > d.vie) continue;
			float x = sin(d.a) * (.6f + d.v * a * .6f), z = z0 - 3 * a, g = e.sol.y(x, z), s = d.s * (1 - S(d.vie - .3f, d.vie, a)); if (Float.isNaN(g) || s < .01f) continue;
			q.rotationAxis(a * 8 * (d.q + .2f), AX); m.translationRotateScale(x, g + Math.max(d.s / 2, .2f + d.v * a - 9 * a * a), z, q.x, q.y, q.z, q.w, s, s, s);
			terre(e, w, m, new SceneJugement.Terre(new float[][] {e.bloc[0], e.bloc[0]}, new float[] {1, 1, 1}), .05f, .1f, .25f, 1); }
	}
}
