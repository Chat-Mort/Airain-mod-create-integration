package fr.chatmort.airain.effets.scene;

import static fr.chatmort.airain.effets.scene.Pinceau.*;
import static fr.chatmort.airain.effets.scene.SceneJugement.*;

import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import fr.chatmort.airain.effets.scene.SceneJugement.Etat;
import fr.chatmort.airain.effets.scene.Toile.M;

/**
 * 2.0 : le Tourbillon. Les deux pointes de la double lame tracent une roue dentée géante ; elle devient de l'airain massif,
 * puis se détache et s'élargit en fauchant tout. L'origine est aux pieds de celui qui frappe.
 */
public final class SceneTourbillon implements Scene {
	public static final float DP = 1.6f, RG = 4.3f, TRACE = .3f;
	/** Demi-longueur de la double lame et hauteur où elle tourne. */
	public static final float LB = 1.6f, HL = 2.28f;
	private static final float HY = 1.05f, FE = 2.3f;
	private static final int ND = 18;
	@Override public float duree() { return 3.6f; }
	@Override public float fige() { return DP; }
	@Override public float suit() { return DP; }
	@Override public float voile(float t) { return .18f * S(.2f, 1, t) * (1 - S(2.4f, 3.2f, t)); }
	@Override public float secousse(float t) { return Math.max(coups(t, new float[] {DP, .8f, 4.5f}), t < DP ? .08f * S(.8f, DP, t) : 0); }

	/** L'angle des lames : elles prennent de la vitesse, puis s'arrêtent net quand la roue part. */
	public static float angle(float t) { float a = Math.min(t, DP); return a < .3f ? a * a * 22 : 1.98f + (a - .3f) * 13.2f + (a - .3f) * (a - .3f) * 4; }
	/** Le rayon de la roue, I secondes après son départ. */
	public static float rayon(float I) { return RG + out(I / .95f) * 7.2f; }
	/** Le profil denté que suivent les rubans. */
	private static float profil(float a) { float x = a / TAU * ND; x -= (float) Math.floor(x); return RG + .62f * (S(0, .14f, x) - S(.42f, .56f, x)); }

	private static final Eclat[] ETI = new Eclat[220 + ND * 24 + 6 * 30];
	private record Brin(float a, float r, float v, float vie, float q, float s, float t) {}
	private static final Brin[] HER = new Brin[220];
	static {
		var R = new java.util.Random(31); int n = 0;
		for (int i = 0; i < 220; i++) { float d = i / 220f * 1.25f, a = angle(.35f + d) + (i % 2) * PI, r = profil(a), v = 6 + R.nextFloat() * 7;
			ETI[n++] = new Eclat(.35f + d, 0, cos(a) * r, HY, sin(a) * r, -sin(a) * v + cos(a) * 3, (R.nextFloat() - .2f) * 6, cos(a) * v + sin(a) * 3, -19, .25f + R.nextFloat() * .4f, .03f, 0); }
		for (int i = 0; i < ND; i++) for (int j = 0; j < 24; j++) { float a = (i + R.nextFloat()) / ND * TAU, r = rayon(FE - DP + .15f) * (.88f + R.nextFloat() * .15f), v = 3 + R.nextFloat() * 6;
			ETI[n++] = new Eclat(FE + i * .012f + .1f, 0, cos(a) * r, HY, sin(a) * r, cos(a) * v, R.nextFloat() * 6, sin(a) * v, -19, .5f + R.nextFloat() * .7f, .06f, 0); }
		for (int k = 1; k <= 6; k++) for (int j = 0; j < 30; j++) { float a = R.nextFloat() * TAU, v = 7 * R.nextFloat();      // le premier passage sur les ennemis proches
			ETI[n++] = new Eclat(.85f, k, 0, 1, 0, cos(a) * v, 2 + R.nextFloat() * 7, sin(a) * v, -19, .3f + R.nextFloat() * .5f, .04f, 0); }
		for (int i = 0; i < HER.length; i++) { float r = 2 + R.nextFloat() * 10, q = R.nextFloat(), t0 = .4f + q * 1.1f;
			if (r >= RG) for (t0 = DP; t0 < DP + 1 && rayon(t0 - DP) < r; ) t0 += .02f;
			HER[i] = new Brin(R.nextFloat() * TAU, r, 2 + R.nextFloat() * 3.5f, .9f + R.nextFloat() * .8f, q, .05f + R.nextFloat() * .05f, t0); }
	}

	@Override public void dessiner(Etat e, Toile w) {
		float t = e.t, I = t - DP, a = angle(t);
		if (e.moi && e.epee != null && t > .1f && t < DP)                          // à la 1re personne, la double lame tourne au-dessus du regard
			arme(w, e.epee, new Matrix4f().translate(e.lanceur.x, e.lanceur.y + 2.35f, e.lanceur.z).rotateY(-a).rotateZ(-PI / 2), LB * 2 / e.epee.lg / e.epee.px, .5f, 1, .82f, .44f, .5f * S(.1f, .4f, t));
		rubans(e, w, t, I, a);
		if (t > 1.1f) roue(e, w, t, I, a);
		if (I > 0 && I < .6f) { float g = 5 + out(I * 3) * 9; w.image(M.HALO_B, 0, HY, 0, g, g, 1, .87f, .6f, .8f * exp(-I * 7)); }
		if (e.auSol) { float so = .35f * S(.4f, 1.2f, t) * (1 - S(0, 1, I)), r = I > 0 ? rayon(I) : RG;
			if (so > .01f) tapis(e, w, M.HALO_B, 0, 0, 7, 0, .04f, 1, .6f, .23f, q -> so);
			if (I > 0 && I < 1) { anneau(e, w, 0, 0, r * 1.15f, .08f, 1, .77f, .42f, .9f * (1 - S(.2f, 1, I))); mur(e, w, 0, 0, r * 1.05f, 1.5f * (1 - I), 1, .72f, .31f, .75f * (1 - I)); }
			herbe(e, w, t); }
		eclats(e, w, ETI, t, 1, .85f, .5f, 1, .45f, .1f, .045f);
	}

	private static void rubans(Etat e, Toile w, float t, float I, float a) {
		// la traîne des pointes, au-dessus de la tête
		if (t < DP + .35f && t > .08f) { float al = 1 - S(DP, DP + .35f, t), am = Math.min(1.9f, a); float[] r = {1, .82f, .64f, .45f};
			for (int k = 0; k < 2; k++) for (int j = 0; j < 4; j++) { float b = a + k * PI, R = r[j] * LB;
				trainee(w, (x, p) -> p.set(e.lanceur.x + cos(b - am * (1 - x)) * R, e.lanceur.y + HL, e.lanceur.z + sin(b - am * (1 - x)) * R), 0, 1, 22, j == 0 ? .12f : .1f, 1, j == 0 ? .95f : .72f, j == 0 ? .7f : .3f, (j == 0 ? .95f : .45f) * al * (e.moi ? .6f : 1)); } }
		if (t <= TRACE || I >= .12f) return;
		// les deux rubans qui dessinent la roue, dent après dent
		float tot = Math.min(PI, angle(t) - angle(TRACE)), al = 1 - S(0, .12f, I); int n = Math.max(1, (int) Math.ceil(tot / .035f));
		Vector3f p = new Vector3f(), q = new Vector3f();
		for (int k = 0; k < 2; k++) {
			for (int i = 0; i <= n; i++) { float b = a + k * PI - tot * (1 - i / (float) n), r = profil(b), f = (.55f + .45f * i / n) * al; q.set(cos(b) * r, HY, sin(b) * r);
				if (i > 0) { seg(w, p, q, .17f, .17f, 1, .5f, .12f, .4f * f, .4f * f); seg(w, p, q, .075f, .075f, 1, .85f, .5f, .95f * f, .95f * f); } p.set(q); }
			// une lame de lumière relie la pointe à son tracé
			float r = profil(a + k * PI);
			for (int j = 0; j < 7; j++) { float b = a + k * PI - (j - 1) * .07f * (j > 0 ? 1 : 0); p.set(e.lanceur.x + cos(b) * LB, e.lanceur.y + HL, e.lanceur.z + sin(b) * LB); q.set(cos(b) * r, HY, sin(b) * r);
				if (j == 0) seg(w, p, q, .03f, .09f, 1, 1, .9f, .5f * al, al); else seg(w, p, q, .03f, .26f, 1, .77f, .37f, .1f * al, .5f * (1 - (j - 1) / 6f) * al); }
		}
	}

	private static void roue(Etat e, Toile w, float t, float I, float a) {
		float plein = S(1.1f, 1.35f, t), r = I > 0 ? rayon(I) : RG, rot = -a - (I > 0 ? out(I / 1.4f) * 5 : 0), fi = S(FE, FE + .35f, t), ep = .42f * (I > 0 ? 1 : cl(back((t - 1.1f) / .25f), 0, 1.3f)) * (1 - fi);
		float em = (.35f + .65f * exp(-Math.max(0, t - 1.25f) * 2) + (I > 0 ? .3f * exp(-I * 4) : 0)), er = .62f * em, eg = .27f * em, eb = .05f * em, x0 = 1, x1 = 1, x2 = 1;
		float ecl = (.1f + .5f * exp(-Math.abs(t - 1.3f) * 9) + (I > 0 ? .4f * exp(-I * 6) : 0)) * plein * (1 - fi);
		Matrix4f base = new Matrix4f().translate(0, HY, 0).rotateY(rot);
		if (ep > .01f) couronne(w, M.AIRAIN, base, r, ep, x0, x1, x2, er, eg, eb, ecl);
		for (int i = 0; i < ND; i++) {                                              // les dents, qui se détachent une à une
			float ec = S(FE + i * .012f, FE + i * .012f + .5f, t), gd = .66f * (1 + (r / RG - 1) * .75f), R0 = r * .99f + gd * .45f + ec * 4, l = r * TAU / ND * .36f * (1 - ec * .9f), s = gd * (1 - ec) * plein, h = .42f * (I > 0 ? 1 : cl(back((t - 1.1f) / .25f), 0, 1.3f)) * (1 - ec);
			if (s < .01f || h < .01f) continue;
			boite(w, M.AIRAIN, new Matrix4f(base).rotateY(-(i + .28f) / ND * TAU).translate(R0, ec * (1 - ec) * 4, 0).rotateZ(ec * 6).scale(s, h, l), x0, x1, x2, er, eg, eb);
		}
		float k = I > 0 ? 1 - S(0, .18f, I) : 1, l = (r * .86f - 1.4f) * k * plein;
		if (l > .01f) for (int i = 0; i < 6; i++) boite(w, M.AIRAIN, new Matrix4f(base).rotateY(-i * PI / 3).translate(1.4f + (r * .86f - 1.4f) / 2, 0, 0).scale(l, ep * .6f, .34f * k), x0, x1, x2, er, eg, eb);
		// cinq pignons debout roulent sur la couronne et partent avec elle
		for (int i = 0; i < 5; i++) {
			float ne = back((t - 1.12f - i * .05f) / .22f), b = i / 5f * TAU + .6f - rot * .35f - (I > 0 ? I * 1.5f : 0), q = t - FE - i * .05f, R1 = r * .95f + (q > 0 ? q * 5 : 0), g = I > 0 ? 1 + out(I / .7f) * .5f : 1, y = HY + .25f + .98f * g, s = ne * g * (1 - S(.5f, .95f, q));
			if (t < 1.12f + i * .05f || s < .02f) continue;
			Pinceau.roue(w, new Matrix4f().translate(cos(b) * R1, q > 0 ? Math.max(.5f, y + 3 * q - 9 * q * q) : y, sin(b) * R1).rotateY(-b + PI / 2).rotateX(q > 0 ? q * 5 : 0).rotateZ(-(rot * 4.6f + (I > 0 ? I * 16 : 0))).scale(s), 8, .12f, .36f, .3f, 0, I > 0 ? exp(-I * 2) : .4f); }
		// la nappe d'air tranché au milieu
		float na = .55f * S(.5f, 1.2f, t) * (1 - S(0, .8f, I)), ra = -a * .9f - (I > 0 ? I * 7 : 0);
		if (na > .01f) for (int i = 0; i < 32; i++) for (int c = 0; c < 4; c++) { float b = (i + (c == 1 || c == 2 ? 1 : 0)) / 32f * TAU, q = c > 1 ? 1 : 0; w.s(M.NAPPE, cos(b) * q * r, HY - .02f, sin(b) * q * r, .5f + cos(b + ra) * q * .5f, .5f + sin(b + ra) * q * .5f, 1, .77f, .42f, na); }
	}

	/** La couronne pleine : dessus, dessous, bord et creux, avec une texture continue. */
	private static void couronne(Toile w, M metal, Matrix4f base, float r, float ep, float x0, float x1, float x2, float er, float eg, float eb, float ecl) {
		int N = 60; Vector3f[] p = {new Vector3f(), new Vector3f(), new Vector3f(), new Vector3f()}; Vector3f n = new Vector3f(), v = new Vector3f(); float h = ep / 2;
		for (int i = 0; i < N; i++) for (int f = 0; f < 4; f++) {
			float a0 = i / (float) N * TAU, a1 = (i + 1) / (float) N * TAU, m = (a0 + a1) / 2;
			float[] R = f == 0 || f == 1 ? new float[] {.86f, .86f, 1, 1} : f == 2 ? new float[] {1, 1, 1, 1} : new float[] {.86f, .86f, .86f, .86f}, H = f == 0 ? new float[] {h, h, h, h} : f == 1 ? new float[] {-h, -h, -h, -h} : new float[] {-h, -h, h, h}, A = {a0, a1, a1, a0};
			base.transformDirection(n.set(f == 2 ? cos(m) : f == 3 ? -cos(m) : 0, f == 0 ? 1 : f == 1 ? -1 : 0, f == 2 ? sin(m) : f == 3 ? -sin(m) : 0));
			for (int k = 0; k < 4; k++) base.transformPosition(cos(A[k]) * R[k] * r, H[k], sin(A[k]) * R[k] * r, p[k]);
			if (w.oeil.sub(p[0], v).dot(n) <= 0) continue;
			for (int k = 0; k < 4; k++) { float U = f < 2 ? cos(A[k]) * R[k] * 3 : (i + (k == 1 || k == 2 ? 1 : 0)) / 3f, V = f < 2 ? sin(A[k]) * R[k] * 3 : k > 1 ? .45f : 0;
				w.s(metal, p[k].x, p[k].y, p[k].z, U, V, Math.min(1, x0 * SceneJugement.lumiere(n, 0) + er), Math.min(1, x1 * SceneJugement.lumiere(n, 1) + eg), Math.min(1, x2 * SceneJugement.lumiere(n, 2) + eb), 1);
			}
			if (ecl > .01f) for (int k = 0; k < 4; k++) w.s(M.LUM, p[k].x + n.x * .03f, p[k].y + n.y * .03f, p[k].z + n.z * .03f, 0, 0, 1, .71f, .29f, Math.min(1, ecl));
		}
	}

	private static void herbe(Etat e, Toile w, float t) {
		Matrix4f m = new Matrix4f(); Quaternionf q = new Quaternionf();
		for (Brin h : HER) { float d = t - h.t; if (d <= 0 || d > h.vie) continue;
			float f = 1 - exp(-2 * d), b = h.a + .5f * f, r = h.r + 1.4f * f, x = cos(b) * r, z = sin(b) * r, g = e.sol.y(x, z);
			if (Float.isNaN(g)) continue;
			q.rotationAxis(d * 9 + h.q * 6, AX); m.translationRotateScale(x, g + Math.max(.03f, .2f + h.v * d - 3.2f * d * d), z, q.x, q.y, q.z, q.w, h.s * .7f, h.s * 4 * (1 - S(h.vie - .25f, h.vie, d)) + .001f, h.s * .7f);
			boite(w, M.VOXEL, m, e.herbe[0] * .6f * e.jour, e.herbe[1] * .68f * e.jour, e.herbe[2] * .6f * e.jour, 0, 0, 0); }
	}
}
