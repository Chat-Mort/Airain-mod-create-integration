package fr.chatmort.airain.effets.scene;

import static fr.chatmort.airain.effets.scene.Cite.V;
import static fr.chatmort.airain.effets.scene.Pinceau.*;
import static fr.chatmort.airain.effets.scene.SceneGardien.*;
import static fr.chatmort.airain.effets.scene.SceneJugement.*;
import static fr.chatmort.airain.effets.scene.SceneTrone.ex;
import static fr.chatmort.airain.effets.scene.SceneTrone.halo;

import java.util.Random;

import org.joml.Matrix4f;
import org.joml.Vector3f;

import fr.chatmort.airain.effets.scene.SceneJugement.Etat;
import fr.chatmort.airain.effets.scene.Toile.M;

/** 2.0 : le largage d'une patrouille (aperçu validé) : un dirigeable de guerre, trois projecteurs, des capsules qui s'écrasent et s'ouvrent. La caméra reste libre. Origine : là où était le joueur, tourné vers +z. donnees : la place de chaque capsule. */
public final class SceneLargage implements Scene {
	public static final float D = 9.4f, TY = 6.3f, CH = .62f;
	/** Où tombent les capsules (x, z), quand elles touchent le sol, quand elles s'ouvrent. */
	public static final float[][] LIEUX = {{-5, 6.2f}, {5.2f, 7}, {.3f, 12.2f}, {-8.5f, 11.5f}}; public static final float[] TL = {3.65f, 4, 4.35f, 4.7f}, TO = {5, 5.15f, 5.3f, 5.45f};
	@Override public float duree() { return D; }
	@Override public float fige() { return 0; }
	@Override public float suit() { return D; }
	@Override public float voile(float t) { return .3f * S(.2f, 1.8f, t) * (1 - S(6.5f, 8.6f, t)); }
	@Override public float secousse(float t) { float s = .025f * S(.3f, 2, t) * (1 - S(5, 7, t)); for (float q : TL) s = Math.max(s, .42f * ex(t, q, 5)); return s; }
	/** x et z au huitième de bloc, y au quart. */
	public static int coder(float x, float y, float z) { return (Math.round(x * 8) + 512 & 1023) << 20 | (Math.round(z * 8) + 512 & 1023) << 10 | (Math.round(y * 4) + 512 & 1023); }
	public static float[] lire(int n) { return new float[] {((n >> 20 & 1023) - 512) / 8f, ((n & 1023) - 512) / 4f, ((n >> 10 & 1023) - 512) / 8f}; }

	private static final float[] ZINC = teinte(0x4a4d56), EZ = c(.02f, .02f, .03f), EA = c(.24f, .12f, .02f), SANG = teinte(0x7a1a1c), ES = c(.1f, .02f, .02f), BOIS = teinte(0x5a3b24), EB = c(.04f, .02f, .01f), FENETRE = c(1, .71f, .28f);
	private static final Motte[] MOTTES = new Motte[120]; private static final Eclat[] CHOC = new Eclat[90], OUVRE = new Eclat[50]; private static final Bouffee[] POUSSIERE = new Bouffee[14], VAPEUR = new Bouffee[12]; private static final float[][] NUAGES = new float[18][];
	static { Random R = new Random(41);
		for (int i = 0; i < 120; i++) { float a = R.nextFloat() * TAU, v = 2 + R.nextFloat() * 6; MOTTES[i] = new Motte(0, 0, .2f, 0, cos(a) * v, 5 + R.nextFloat() * 8, sin(a) * v, .14f + R.nextFloat() * .26f, (R.nextFloat() - .5f) * 14, 1.4f + R.nextFloat(), 1); }
		for (int i = 0; i < 90; i++) { float a = R.nextFloat() * TAU, v = 9 * (.4f + R.nextFloat()); CHOC[i] = new Eclat(0, 0, 0, .3f, 0, cos(a) * v, 8 * (.3f + R.nextFloat()), sin(a) * v, -19, .8f * (.6f + R.nextFloat()), .06f, 0); }
		for (int i = 0; i < 50; i++) { float a = R.nextFloat() * TAU, v = 7 * (.4f + R.nextFloat()); OUVRE[i] = new Eclat(0, 0, 0, 1.4f, 0, cos(a) * v, 4 * (.3f + R.nextFloat()), sin(a) * v, -19, .6f * (.6f + R.nextFloat()), .05f, 0); }
		for (int i = 0; i < 14; i++) { float a = R.nextFloat() * TAU, v = 3 + R.nextFloat() * 4; POUSSIERE[i] = new Bouffee(R.nextFloat() * .1f, 0, 0, .3f, 0, cos(a) * v, 1 + R.nextFloat(), sin(a) * v, 3.2f, 1.3f + R.nextFloat() * .9f, .54f, .455f, .376f, .3f); }
		for (int i = 0; i < 12; i++) { float a = R.nextFloat() * TAU; VAPEUR[i] = new Bouffee(R.nextFloat() * .15f, 0, 0, 1, 0, cos(a) * 5, .2f + R.nextFloat() * .7f, sin(a) * 5, 3.2f, 1.1f + R.nextFloat() * .8f, .94f, .9f, .85f, .3f); }
		for (int i = 0; i < 18; i++) NUAGES[i] = new float[] {-46 + R.nextFloat() * 84, 31 + R.nextFloat() * 9, -6 + R.nextFloat() * 32, 13 + R.nextFloat() * 11, R.nextFloat()}; }
	private static float dx(float t) { return L(-52, -3, out(cl(t / 3))) + (t > 3 ? (t - 3) * 1.2f + (float) Math.pow(Math.max(0, t - 5.6f), 2) * 3.4f : 0); }
	private static float dy(float t) { return L(33, 23, S(0, 2.6f, t)) + 14 * S(6.2f, D, t); }

	@Override public void dessiner(Etat e, Toile w) {
		float t = e.t, X = dx(t), Yd = dy(t); Matrix4f nef = new Matrix4f().translate(X, Yd, 9 + .4f * sin(t)).rotateY(PI / 2).rotateZ(.03f * sin(t * 1.1f)), m = new Matrix4f(), r = new Matrix4f();
		for (float[] n : NUAGES) { float a = .55f * S(0, .9f + n[4], t) * (1 - S(7.6f, D, t)); if (a > .01f) { float x = n[0] + t * .8f; w.image(M.FUMEE, x, n[1], n[2], n[3] * 1.5f, n[3] * .7f, .3f + .3f * e.jour, .29f + .3f * e.jour, .33f + .3f * e.jour, a); } }
		dirigeable(w, nef, t); float ombre = .5f * S(0, 1, t) * (1 - S(7, 9, t)); if (ombre > .01f && Math.abs(X) < 24) for (int i = -2; i < 3; i++) if (Math.abs(X + i * 5.5f) < 20) tapis(e, w, M.FUMEE, X + i * 5.5f, 9, 5.5f, 0, .05f, 0, 0, 0, q -> ombre * .6f);
		int n = Math.min(e.donnees.length, LIEUX.length);
		for (int i = 0; i < n; i++) { float[] q = lire(e.donnees[i]); float x = q[0], g = q[1], z = q[2], fi = S(D - 1, D - .1f, t), k = S(1.85f + i * .12f, 2.3f + i * .12f, t) * (1 - S(TL[i] - .05f, TL[i] + .2f, t)), er = 1 - S(2, 2.9f, t), cx = x + er * 6 * sin(t * 3 + i * 2), cz = z + er * 4 * cos(t * 2.3f + i * 3);
			Vector3f p = nef.transformPosition(0, -6.6f, (i % 3 - 1) * 2.6f, new Vector3f()), b = V(cx, L(g, haut(e, cx, cz), er), cz), d = new Vector3f(p).sub(b);
			if (k > .01f) { float l = d.length(); m.translation(b).rotate(new org.joml.Quaternionf().rotationTo(0, 1, 0, d.x / l, d.y / l, d.z / l)); for (int s = 0; s < 3; s++) tube(w, m, 2.1f * (1 - s * .28f), .5f * (1 - s * .28f), l, 1, 1, .23f, .13f, .16f * k); halo(w, p.x, p.y, p.z, 2.4f * k, 1, .23f, .13f, 1);
				cible(w, r.translation(cx, b.y + .07f, cz).rotateX(-PI / 2).rotateZ(t * 1.4f * (i % 2 == 1 ? 1 : -1)).scale(2.3f * k * (1 + .5f * er)), k * (.7f + .3f * sin(t * 22) * (1 - er))); nappe(e, w, cx, cz, 5.5f, 1, .25f, .14f, .3f * k); }
			// la capsule
			float u = (t - TL[i] + CH) / CH; if (u <= 0) continue; float y = u < 1 ? L(Yd - 7, g + .1f, u * u * .75f + u * .25f) : g - .12f - 1.6f * fi, ox = u < 1 ? L(p.x, x, out(u)) : x, oz = u < 1 ? L(p.z, z, out(u)) : z, o = t > TO[i] ? cl((t - TO[i]) / .28f) : 0; float ouv = o * o * 1.62f + .08f * sin(cl((t - TO[i] - .28f) / .3f) * PI);
			if (fi < .99f) capsule(w, r.translation(ox, y, oz).rotateXYZ(u < 1 ? .12f * (1 - u) : .05f * (i - 1), i * .5f + (u < 1 ? u * 3 : 3), u < 1 ? -.25f * (1 - u) : .07f * (i % 2 == 1 ? 1 : -1)), ouv, o);
			if (u < 1) for (int j = 0; j < 5; j++) { float a = j / 5f * TAU + t * 30, c = cos(a), s = sin(a); Vector3f A = V(ox + c * .5f, y, oz + s * .5f); seg(w, A, V(A.x + c * .3f, A.y - 1.6f - 1.4f * hs(j + (float) Math.floor(t * 40)), A.z + s * .3f), .5f, .05f, 1, .6f, .25f, .9f, .1f); seg(w, V(A.x, A.y + 2, A.z), V(A.x, A.y + 9, A.z), .3f, .02f, 1, .5f, .25f, .35f, 0); }
			final float a = t - TL[i]; if (a <= 0) continue; float fl = ex(t, TL[i], 5); nappe(e, w, x, z, 4.4f, .5f, .2f, .08f, .35f * (1 - fi) * exp(-a * .8f)); tapis(e, w, M.FUMEE, x, z, 2.2f, 0, .045f, .08f, .05f, .03f, v -> .9f * S(0, .1f, a) * (1 - fi)); halo(w, x, g + 1, z, 9 * fl, 1, .6f, .3f, .9f * fl); if (a < .8f) choc(e, w, x, z, a * 13, 1, .69f, .5f, 1 - a / .8f);
			for (int j = i % 3; j < 120; j += 3) { Motte c = MOTTES[j]; if (motte(c, a, x, g, z, m)) terre(e, w, m, sol(e, x, z), 0, 0, 0, 0); } for (Bouffee c : POUSSIERE) bouffee(w, c, a, x, g, z); etincelles(w, CHOC, a, x, g, z, 1, .85f, .6f, 1, .4f, .1f, .05f);
			final float v2 = t - TO[i]; if (v2 > 0) { float jr = .3f + .7f * e.jour; for (Bouffee c : VAPEUR) bouffee(w, new Bouffee(c.t(), c.lien(), c.x(), c.y(), c.z(), c.vx(), c.vy(), c.vz(), c.s(), c.vie(), c.r() * jr, c.g() * jr, c.b() * jr, c.o()), v2, x, g, z); etincelles(w, OUVRE, v2, x, g, z, 1, .85f, .6f, 1, .4f, .1f, .05f); halo(w, x, g + 1.2f, z, 5 * exp(-v2 * 4), 1, .8f, .5f, exp(-v2 * 4)); } }
		yeux(e, w, t, TY - .5f, .12f);
	}
	/** Les yeux des vrais automates s'allument. */
	static void yeux(Etat e, Toile w, float t, float h, float pas) { for (int i = 0; i < e.voisins.length; i++) { float a = h + i * pas, k = S(a, a + .3f, t) * (1 - S(a + 1.6f, a + 2.6f, t)); if (k < .01f) continue; Vector3f v = e.voisins[i]; float l = e.tailles.length > i ? e.tailles[i] : 1.2f; halo(w, v.x, v.y + l * .7f, v.z, (1.5f + 2.5f * ex(t, a + .3f, 4)) * k, 1, .29f, .13f, k); } }
	private static void cible(Toile w, Matrix4f m, float a) { float r = 1, g = .29f, b = .165f; rond(w, m, .94f, .07f, 48, r, g, b, a); rond(w, m, .86f, .025f, 48, r, g, b, a); rond(w, m, .58f, .05f, 40, r, g, b, a); Vector3f p = new Vector3f(), q = new Vector3f(); for (int i = 0; i < 24; i++) { float c = cos(i / 24f * TAU), s = sin(i / 24f * TAU), l = i % 6 == 0 ? .6f : .78f; m.transformPosition(c * .84f, s * .84f, 0, p); m.transformPosition(c * l, s * l, 0, q); seg(w, p, q, .045f, .045f, r, g, b, a, a); } }
	private static void capsule(Toile w, Matrix4f m, float ouv, float o) {
		fut(w, M.AIRAIN, m, 8, .95f, 1.05f, .3f, 0, LAITON, EA); fut(w, M.VOXEL, m, 8, .3f, .7f, .4f, -.35f, ZINC, EZ); Matrix4f c = new Matrix4f();
		for (int i = 0; i < 4; i++) { c.set(m).rotateY(i * PI / 2).translate(0, .3f, .8f).rotateX(ouv); if (i % 2 == 1) bloc(w, M.VOXEL, c, 1.42f, 1.9f, .14f, 0, .95f, 0, SANG, ES); else bloc(w, M.AIRAIN, c, 1.42f, 1.9f, .14f, 0, .95f, 0, LAITON, EA); bloc(w, M.AIRAIN, c, 1.5f, .14f, .2f, 0, .3f, .02f, LAITON, EA); bloc(w, M.AIRAIN, c, 1.5f, .14f, .2f, 0, 1.6f, .02f, LAITON, EA); for (int s = -1; s < 2; s += 2) bloc(w, M.VOXEL, c, .12f, 1.9f, .2f, s * .66f, .95f, .02f, ZINC, EZ); }
		if (o > .99f) return; c.set(m).translate(0, o * 6 - o * o * 1.5f, 0).rotateZ(o * 3); fut(w, M.AIRAIN, c, 8, 1.05f, .35f, .5f, 2.2f, LAITON, EA); rouage(w, c.translate(0, 2.72f, 0).rotateX(-PI / 2), 10, .04f, .16f, .1f, 0, .2f, 1);
	}
	private static void fut(Toile w, M k, Matrix4f m, int n, float bas, float haut, float h, float y, float[] c, float[] e) { SceneTrone.fut(w, k, m, n, bas, haut, h, y, c, e); }

	/** Le ballon aux bandes sombres, ses cerceaux, sa nacelle éclairée, deux moteurs, trois projecteurs. */
	private static void dirigeable(Toile w, Matrix4f m, float t) {
		float al = S(0, .5f, t) * (1 - S(8.7f, D, t)); if (al < .02f) return; float op = w.op; w.op = al; Vector3f[] p = {new Vector3f(), new Vector3f(), new Vector3f(), new Vector3f()}; Vector3f n = new Vector3f(), v = new Vector3f(); float[] A = teinte(0x6e1a1a), B = teinte(0x4c1214);
		for (int i = 0; i < 16; i++) for (int j = 0; j < 18; j++) { float am = (i + .5f) / 16 * TAU, bm = ((j + .5f) / 18 - .5f) * PI; m.transformDirection(n.set(cos(am) * cos(bm) / 4.4f, sin(am) * cos(bm) / 4, sin(bm) / 12.5f)).normalize(); for (int k = 0; k < 4; k++) { float a = (i + (k == 1 || k == 2 ? 1 : 0)) / 16f * TAU, b = ((j + (k > 1 ? 1 : 0)) / 18f - .5f) * PI; m.transformPosition(4.4f * cos(a) * cos(b), 4 * sin(a) * cos(b), 12.5f * sin(b), p[k]); }
			if (w.oeil.sub(p[0], v).dot(n) <= 0) continue; float[] c = i % 2 == 1 ? A : B; float g = .86f + .28f * hs(i * 3.7f + j * 11.3f); for (Vector3f q : p) w.s(M.VOXEL, q.x, q.y, q.z, 0, 0, Math.min(1, c[0] * g * lumiere(n, 0) + .05f), c[1] * g * lumiere(n, 1) + .012f, c[2] * g * lumiere(n, 2) + .015f, 1); }
		Matrix4f r = new Matrix4f(); for (float z : new float[] {-9.5f, -6.5f, -3.2f, 0, 3.2f, 6.5f, 9.5f}) { float k = (float) Math.sqrt(1 - z * z / 156.25f); r.set(m).translate(0, 0, z - .1f).scale(4.48f * k, 4.08f * k, 1); tourner(w, M.AIRAIN, r, 24, LAITON, EA, .97f, 0, 1.02f, 0, 1.02f, .2f, .97f, .2f); }
		tourner(w, M.AIRAIN, r.set(m).translate(0, 0, 10.9f), 8, LAITON, EA, 1.5f, 0, 0, 2.6f); float[][] ai = {{0, 4, 0}, {0, -3.6f, 0}, {4, 0, PI / 2}, {-4, 0, PI / 2}};
		for (float[] a : ai) { bloc(w, M.VOXEL, r.set(m).translate(a[0] * .75f, a[1] * .75f, -10.4f).rotateZ(a[2]), .25f, 3.6f, 4, 0, 0, 0, A, c(.05f, .012f, .015f)); bloc(w, M.AIRAIN, r.set(m).translate(a[0] * 1.15f, a[1] * 1.15f, -10.4f).rotateZ(a[2]), .34f, .3f, 4.1f, 0, 0, 0, LAITON, EA); }
		bloc(w, M.VOXEL, m, 2.6f, 2, 8.5f, 0, -5.1f, .5f, BOIS, EB); bloc(w, M.AIRAIN, m, 2.9f, .3f, 8.9f, 0, -4.1f, .5f, LAITON, EA); bloc(w, M.AIRAIN, m, 2.9f, .3f, 8.9f, 0, -6.1f, .5f, LAITON, EA);
		for (int i = 0; i < 5; i++) for (int s = -1; s < 2; s += 2) lueur(w, M.VOXEL, en(m, s * 1.32f, -5, .5f + (i - 2) * 1.6f, .05f, .8f, 1), false, FENETRE[0], FENETRE[1], FENETRE[2], 1); lueur(w, M.VOXEL, en(m, 0, -4.9f, 4.78f, 1.7f, .8f, .05f), false, FENETRE[0], FENETRE[1], FENETRE[2], 1);
		for (int z = -3; z < 4; z += 3) for (int s = -1; s < 2; s += 2) bloc(w, M.AIRAIN, m, .12f, 1.6f, .12f, s, -3.6f, z, LAITON, EA);
		for (int s = -1; s < 2; s += 2) { bloc(w, M.AIRAIN, m, 3.2f, .25f, .3f, s * 2.8f, -4.9f, -1.5f, LAITON, EA); r.set(m).translate(s * 4.4f, -4.9f, -2.4f); tourner(w, M.VOXEL, r, 8, ZINC, EZ, 0, 0, .65f, 0, .55f, 1.8f, 0, 1.8f); r.translate(0, 0, -.2f).rotateZ(t * 26 * s); for (int i = 0; i < 4; i++) bloc(w, M.AIRAIN, new Matrix4f(r).rotateZ(i * PI / 2).translate(0, .9f, 0).rotateY(.5f), .34f, 1.7f, .08f, 0, 0, 0, LAITON, EA); }
		for (int i = 0; i < 3; i++) fut(w, M.VOXEL, r.set(m).translate(0, 0, (i - 1) * 2.6f), 8, .45f, .3f, .5f, -6.65f, ZINC, EZ); w.op = op;
	}
}
