package fr.chatmort.airain.effets.scene;

import static fr.chatmort.airain.effets.scene.Pinceau.*;
import static fr.chatmort.airain.effets.scene.SceneJugement.*;

import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import fr.chatmort.airain.effets.scene.SceneJugement.Etat;
import fr.chatmort.airain.effets.scene.Toile.M;

/**
 * 2.0 : le Fracas de l'Écho. Une cloche spectrale descend au-dessus des ennemis et sonne trois fois ; chaque coup est une onde
 * qui les serre un peu plus, le dernier leur arrache l'âme. L'origine est au sol, sous la cloche.
 */
final class SceneGlas implements Scene {
	static final float[] CO = {1.1f, 1.95f, 2.8f};
	private static final float HT = 14.2f;
	@Override public float duree() { return 5.6f; }
	@Override public float fige() { return CO[0]; }
	@Override public float suit() { return CO[2] + .15f; }
	@Override public float voile(float t) { return .5f * S(0, .9f, t) * (1 - S(4.4f, 5.5f, t)); }
	@Override public float secousse(float t) { return coups(t, new float[] {CO[0], .75f, 4.5f}, new float[] {CO[1], .6f, 4.5f}, new float[] {CO[2], 1, 3.4f}); }

	/** Le profil de la cloche, du sommet vers la bouche : rayon, hauteur (0 = l'attache). */
	private static final float[][] PROFIL;
	static {
		float[][] p = {{0, 8.1f}, {.5f, 8.1f}, {.9f, 7.95f}, {1.35f, 7.5f}, {1.65f, 6.9f}, {1.8f, 6}, {1.95f, 4.8f}, {2.15f, 3.6f}, {2.45f, 2.4f}, {2.9f, 1.35f}, {3.5f, .6f}, {3.75f, .25f}, {3.8f, 0}, {3.55f, 0}, {3.4f, .3f}};
		PROFIL = new float[(p.length - 1) * 3 + 1][];
		for (int i = 0; i < PROFIL.length; i++) { int j = Math.min(i / 3, p.length - 2); float k = i / 3f - j; PROFIL[i] = new float[] {L(p[j][0], p[j + 1][0], k), L(p[j][1], p[j + 1][1], k) - 8.6f, i / (PROFIL.length - 1f)}; }
	}
	private record Follet(float t, float a, float r, boolean fin, float vie, float y, float f) {}
	private static final Follet[] FOL = new Follet[90];
	private record Bloc(float t, float a, float r, float s, float v, float vie, float q) {}
	private static final Bloc[] BLO = new Bloc[120];
	static {
		var R = new java.util.Random(23);
		for (int i = 0; i < FOL.length; i++) { float a = R.nextFloat() * TAU;
			FOL[i] = i < 40 ? new Follet(R.nextFloat() * .7f, a, 1.5f + R.nextFloat() * 6, false, .8f + R.nextFloat() * .4f, 0, 0) : new Follet(3.7f + R.nextFloat(), a, 1 + R.nextFloat() * 2.6f, true, .9f + R.nextFloat() * .6f, 6 + (i - 40) / 50f * 8, R.nextFloat() * 6); }
		for (int i = 0; i < BLO.length; i++) BLO[i] = new Bloc(CO[i % 3], R.nextFloat() * TAU, 1 + R.nextFloat() * 3, .1f + R.nextFloat() * .16f, 3 + R.nextFloat() * 5, .8f + R.nextFloat() * .5f, R.nextFloat());
	}
	private static float coup(float t) { float r = 0; for (float c : CO) if (t > c) r = Math.max(r, exp(-(t - c) * 4.5f)); return r; }

	@Override public void dessiner(Etat e, Toile w) {
		float t = e.t, k = coup(t);
		if (e.pointe != null) { float g = 1.2f + 1.6f * S(.2f, .9f, t); w.image(M.HALO_B, e.pointe.x, e.pointe.y, e.pointe.z, g, g, .72f, .6f, 1, S(.2f, .8f, t) * (1 - S(1.1f, 1.5f, t))); }
		if (e.moi && e.arme != null && e.epee != null) arme(w, e.epee, e.arme, .05f / e.epee.px, .16f, .7f, .55f, 1, .7f * S(.1f, .6f, t) * (1 - S(2.6f, 3, t)));
		if (t > .35f) { cloche(e, w, t, k); cercles(e, w, t, k); }
		if (e.auSol) auSol(e, w, t);
		ondes(e, w, t);
		liens(e, w, t);
		if (k > .02f) { float g = (8 + 16 * (1 - k)) * e.k; w.image(M.HALO_B, 0, (HT - 6.6f) * e.k, 0, g, g, .75f, .9f, 1, k * .75f); }
		follets(e, w, t);
	}

	private static void cloche(Etat e, Toile w, float t, float k) {
		float de = back((t - .35f) / .62f), d0 = t - CO[0], sw = d0 > 0 ? .2f * sin(d0 * TAU / 1.7f) * S(0, .2f, d0) * (1 - S(3.4f, 5, t) * .7f) : 0, yT = HT + (1 - de) * 12, vib = k * .03f * sin(t * 90);
		Matrix4f base = new Matrix4f().scale(e.k).translate(0, yT, 0).rotateY(-.5f), clo = new Matrix4f(base).rotateZ(sw).scale(1 + vib, 1, 1 - vib);
		float op = S(.35f, .7f, t), ec = k * 1.3f, cut = t > 3.75f ? L(-9, .8f, (t - 3.75f) / 1.25f) : -99;
		// le corps : une couche sombre qui se lit de jour, puis la lumière gravée et le bord qui s'allume
		int N = 40, H = PROFIL.length;
		Vector3f[][] p = new Vector3f[H][N + 1]; float[][] f = new float[H][N + 1]; float[] kk = new float[H], bb = new float[H];
		Vector3f n = new Vector3f(), v = new Vector3f();
		for (int i = 0; i < H; i++) {
			float[] q = PROFIL[i], a = PROFIL[Math.max(0, i - 1)], b = PROFIL[Math.min(H - 1, i + 1)];
			float nr = a[1] - b[1], ny = b[0] - a[0], y = q[1];                    // normale du profil
			kk[i] = S(cut, cut + .5f, y); bb[i] = cut < -50 ? 0 : 1 - S(cut + .1f, cut + 1.4f, y);
			for (int j = 0; j <= N; j++) { float an = j / (float) N * TAU, c = cos(an), s = sin(an);
				p[i][j] = clo.transformPosition(q[0] * c, y, q[0] * s, new Vector3f());
				clo.transformDirection(n.set(nr * c, ny, nr * s)); if (n.lengthSquared() < 1e-6f) n.set(0, 1, 0); n.normalize();
				w.oeil.sub(p[i][j], v).normalize();
				f[i][j] = (float) Math.pow(1 - Math.abs(n.dot(v)), 1.6); }
		}
		float so = .34f + .12f * ec;                                          // les gravures restent lisibles même au moment du coup
		for (int i = 0; i + 1 < H; i++) { if (kk[i] <= 0 && kk[i + 1] <= 0) continue;
			for (int j = 0; j < N; j++) for (int c = 0; c < 4; c++) {
				int I = i + (c > 1 ? 1 : 0), J = j + (c == 1 || c == 2 ? 1 : 0); Vector3f q = p[I][J]; float u = J / (float) N, V = 1 - PROFIL[I][2], o = op * kk[I];
				w.s(M.CLOCHE, q.x, q.y, q.z, u, V, so, so, so + .1f, o * .8f);
				w.s(M.CLOCHE_ECLAT, q.x, q.y, q.z, u, V, 1, 1, 1, Math.min(1, (.3f + ec * .2f) * o));
				float g = f[I][J] * (.65f + ec * .4f) * o, z = bb[I] * 1.6f * o;
				w.s(M.LUM, q.x, q.y, q.z, 0, 0, Math.min(1, .42f * g + .5f * z), Math.min(1, .6f * g + .9f * z), Math.min(1, g + z), 1);
			} }
		// le battant frappe à chaque coup
		float bz = 0; for (int i = 0; i < 3; i++) { float d = t - CO[i], s = i % 2 == 1 ? -1 : 1; if (d > -.28f && d < .6f) bz = d < 0 ? s * .3f * sin((d + .28f) / .28f * PI / 2) : s * .3f * exp(-d * 3) * cos(d * 9); }
		float ob = S(.35f, .8f, t) * (1 - S(3.8f, 4.2f, t));
		if (ob > .01f) { Matrix4f b = new Matrix4f(clo).translate(0, -1.2f, 0).rotateZ(bz - sw * .6f);
			lueur(w, M.OMBRE, en(b, 0, -2.7f, 0, .28f, 5.4f, .28f), false, .4f, .65f, .8f, ob); lueur(w, M.OMBRE, en(b, 0, -5.6f, 0, 1.1f, 1.1f, 1.1f), false, .56f, .86f, 1, ob);
			lueur(w, M.LUM, en(b, 0, -5.6f, 0, 1.1f, 1.1f, 1.1f), false, .2f, .34f, .42f, ob); lueur(w, M.LUM, en(b, 0, -2.7f, 0, .28f, 5.4f, .28f), false, .1f, .17f, .22f, ob);   // il reste visible devant l'intérieur de la cloche
			b.transformPosition(0, -5.6f, 0, v); float g = (4 + 7 * k) * e.k; w.image(M.HALO_B, v.x, v.y, v.z, g, g, .56f, .85f, 1, ob * .3f); }
		float oj = S(.35f, .7f, t) * (1 - S(4.8f, 5, t));
		lueur(w, M.OMBRE, en(clo, 0, -.15f, 0, 2.6f, .5f, .7f), false, .3f, .25f, .56f, oj);
		// les chaînes : deux brins de maillons
		float oc = .85f * S(.35f, .7f, t) * (1 - S(4.7f, 5.1f, t));
		for (int i = 0; i < 36 && oc > .01f; i++) { float s = i % 2 == 1 ? 1 : -1; int j = i >> 1;
			Matrix4f m = new Matrix4f(base).translate(s * .95f, .3f + j * .42f, 0).rotateY(j % 2 == 1 ? PI / 2 : 0);
			for (int b = 0; b < 4; b++) lueur(w, M.OMBRE, b < 2 ? en(m, b == 0 ? -.26f : .26f, 0, 0, .13f, .7f, .15f) : en(m, 0, b == 2 ? -.33f : .33f, 0, .5f, .14f, .15f), false, .56f, .48f, .88f, oc); }
	}

	/** Couronnes de runes autour de la cloche : numéro du cercle, rayon, hauteur. */
	private static final float[][] COU = {{0, 6.6f, -6.9f}, {2, 5.2f, -3.4f}, {5, 2.9f, .5f}, {4, 2.1f, 1.8f}, {3, 1.4f, 3}};
	private static void cercles(Etat e, Toile w, float t, float k) {
		float f = 1 - S(3.7f, 4.5f, t), yT = HT + (1 - back((t - .35f) / .62f)) * 12, d0 = t - CO[0], sw = d0 > 0 ? .2f * sin(d0 * TAU / 1.7f) * S(0, .2f, d0) * (1 - S(3.4f, 5, t) * .7f) : 0;
		Matrix4f base = new Matrix4f().scale(e.k).translate(0, yT, 0);
		for (int j = 0; j < COU.length; j++) if (t > .6f + j * .1f) cercle(w, (int) COU[j][0], new Matrix4f(base).translate(0, COU[j][2], 0).rotateX(-PI / 2 + sw * .5f).rotateZ((j % 2 == 1 ? -1 : 1) * t * .5f * (1 + k * 2)), COU[j][1] * back((t - .6f - j * .1f) / .35f) * (1 + k * .14f), 1, f * (.8f + k * .7f));
		for (int j = 0; j < 8; j++) if (t > .75f + j * .04f) { float a = j / 8f * TAU + t * .4f, r = 8.3f + k * .9f; cercle(w, 3 + j % 4, new Matrix4f(base).translate(cos(a) * r, -6.9f + .25f * sin(t * 2 + j), sin(a) * r).rotateX(-PI / 2).rotateZ(-t * 1.5f), 1.15f * back((t - .75f - j * .04f) / .3f), 1, f); }
		// des runes jaillissent à chaque coup, comme des notes
		for (int i = 0; i < 54; i++) { float a = t - CO[i % 3] - hs(i) * .12f, vie = .9f + hs(i * 3.7f) * .5f; if (a <= 0 || a > vie) continue;
			float g = 3.6f + (5 + hs(i * 2.1f) * 7) * (1 - exp(-1.6f * a)) / 1.6f, A = hs(i * 1.3f) * TAU + a * .5f;
			rune(w, i, cos(A) * g * e.k, (yT - 7.6f - 1.4f * a + .3f * sin(a * 7 + i)) * e.k, sin(A) * g * e.k, 1.6f * (.7f + hs(i * 4.1f) * .7f), i % 3 == 0 ? .72f : .62f, i % 3 == 0 ? .61f : .86f, 1, S(0, .1f, a) * (1 - S(vie * .5f, vie, a))); }
	}

	private static void auSol(Etat e, Toile w, float t) {
		float[] R = {5.5f, 7.5f, 10};
		for (int i = 0; i < 3; i++) { float a = t - CO[i]; if (a <= 0) continue;
			float r = out(a / .5f) * 1.3f, op = (.55f + exp(-a * 4)) * (1 - S(3.7f, 4.7f, t));
			tapis(e, w, i == 0 ? M.MAGIE_COEUR : i == 1 ? M.MAGIE_ETOILE : M.MAGIE_GRAND, 0, 0, R[i] * e.force, (i % 2 == 1 ? -1 : 1) * t * .25f, .026f + i * .006f, 1, 1, 1, q -> op * S(r, r - .12f, q)); }
		float ap = 1 - S(3, 3.6f, t), kc = coup(t); for (int i = 0; i < e.voisins.length && t > CO[0] + .1f; i++) cercleAuSol(e, w, 3 + i % 4, e.voisins[i].x, e.voisins[i].z, 1.3f * out((t - CO[0] - .1f) / .35f) * (1 + kc * .35f), t * 1.6f, .06f + i * .004f, ap);
		Matrix4f m = new Matrix4f(); Quaternionf q = new Quaternionf();
		for (Bloc b : BLO) { float a = t - b.t - b.r * .05f; if (a <= 0 || a > b.vie) continue;
			float d = b.r + a * b.v * .7f, x = cos(b.a) * d, z = sin(b.a) * d, g = e.sol.y(x, z), s = b.s * (1 - S(b.vie - .3f, b.vie, a));
			if (Float.isNaN(g) || s < .01f) continue;
			q.rotationAxis(a * 7 * (b.q + .2f), AX); m.translationRotateScale(x, g + Math.max(b.s / 2, b.v * a - 8 * a * a), z, q.x, q.y, q.z, q.w, s, s, s);
			terre(e, w, m, new SceneJugement.Terre(new float[][] {e.bloc[0], e.bloc[0]}, new float[] {1, 1, 1}), .1f, .06f, .25f, 1); }
	}

	/** Le dôme d'onde de chaque coup, son anneau et son mur au sol. */
	private static void ondes(Etat e, Toile w, float t) {
		float[] R = {10, 13, 18};
		Vector3f n = new Vector3f(), v = new Vector3f(); int A = 40, H = 14;
		for (int i = 0; i < 3; i++) {
			float a = t - CO[i], q = a / 1.15f; if (q <= 0 || q >= 1) continue;
			float r = Math.max(.01f, out(q) * R[i] * e.force), op = 1.15f * (float) Math.pow(1 - q, 1.3), ry = r * .72f * Math.min(1, e.k * 1.2f);
			for (int y = 0; y < H; y++) for (int j = 0; j < A; j++) for (int c = 0; c < 4; c++) {
				float th = (y + (c > 1 ? 1 : 0)) / (float) H * PI / 2, an = (j + (c == 1 || c == 2 ? 1 : 0)) / (float) A * TAU, sx = sin(th) * cos(an), sy = cos(th), sz = sin(th) * sin(an), x = sx * r, Y = sy * ry, z = sz * r;
				n.set(sx / r, sy / ry, sz / r).normalize(); w.oeil.sub(x, Y, z, v).normalize();
				float f = (float) Math.pow(1 - Math.abs(n.dot(v)), 2.2), cr = L(.45f, .55f, f), cg = L(.3f, .95f, f), g = Math.min(1, f * 1.1f * op);
				w.s(M.LUM, x, Y, z, 0, 0, cr * g, cg * g, g, 1);
				w.s(M.DOME, x, Y, z, .5f, th / (PI / 2), cr, cg, 1, Math.min(1, .35f * op)); }
			if (e.auSol) { anneau(e, w, 0, 0, r * 1.08f, .09f + i * .01f, .66f, .61f, 1, (float) Math.pow(1 - q, 1.2)); mur(e, w, 0, 0, r, 1.8f * (1 - q) + .05f, .56f, .55f, 1, .7f * (1 - q)); }
		}
	}

	/** Un cercle de plus autour de chaque ennemi à chaque coup, puis son âme monte dans la cloche. */
	private static void liens(Etat e, Toile w, float t) {
		int n = 0; for (float c : CO) if (t > c) n++;
		float al = 1 - S(3.3f, 3.8f, t); Vector3f p = new Vector3f(), q = new Vector3f();
		for (int i = 0; i < e.voisins.length; i++) {
			Vector3f z = e.voisins[i]; float h = i < e.tailles.length ? e.tailles[i] / 1.95f : 1;
			for (int j = 0; j < n && al > .01f; j++) {
				float y = (.45f + j * .55f) * h, r = .62f + .5f * (1 - out((t - CO[j] - .12f) / .3f)), o = al * .9f * S(.1f, .3f, t - CO[j]);
				for (int m = 0; m <= 20; m++) { float A = m / 20f * TAU + t * (j % 2 == 1 ? -1.68f : 1.68f); q.set(z.x + cos(A) * r, z.y + y + .05f * sin(A * 4), z.z + sin(A) * r); if (m > 0) seg(w, p, q, .05f, .05f, .6f, .8f, 1, o, o); p.set(q); }
			}
			float a = t - CO[2] - .15f, u = a / 1.4f;
			if (a <= 0 || a >= 1.5f) continue;
			float o = .65f * S(0, .1f, a) * (1 - S(.85f, 1, u)), s = (1 - u * .5f) * h, sy = (1 + u * .5f) * h;
			Matrix4f m = new Matrix4f().translate(L(z.x, 0, u * u), z.y + .1f + u * u * 7.2f * e.k, L(z.z, 0, u * u)).rotateY((float) Math.atan2(e.lanceur.x - z.x, e.lanceur.z - z.z) + u * 3).scale(s, sy, s);
			for (float[] b : CORPS) lueur(w, M.LUM, en(m, b[3] / 16, b[4] / 16, 0, b[0] / 16, b[1] / 16, b[2] / 16), false, .56f, .86f, 1, o);
		}
	}
	private static final float[][] CORPS = {{8, 8, 8, 0, 28}, {8, 12, 4, 0, 18}, {4, 12, 4, 6, 18}, {4, 12, 4, -6, 18}, {7, 10, 3, 0, 7}, {4, 6, 2, 0, 0}};

	private static void follets(Etat e, Toile w, float t) {
		Vector3f b = e.pointe != null ? e.pointe : new Vector3f(e.lanceur).add(0, 3, 0);
		for (Follet f : FOL) {
			float a = t - f.t; if (a < 0 || a > f.vie) continue;
			float u = a / f.vie, o = sin(u * PI);
			Courbe c = !f.fin ? (x, p) -> { float d = f.r * (1 - x * x); p.set(L(e.lanceur.x + cos(f.a + x * 3) * d, b.x, x * x), L(e.lanceur.y + .05f, b.y, x * x * (3 - 2 * x)), L(e.lanceur.z + sin(f.a + x * 3) * d, b.z, x * x)); }
				: (x, p) -> p.set(cos(f.a + x * 2) * (f.r + x * 1.6f), (f.y + x * 5 + .3f * sin(x * 8 + f.f)) * e.k, sin(f.a + x * 2) * (f.r + x * 1.6f));
			trainee(w, c, Math.max(0, u - .2f), u, 7, .14f, .5f, .75f, 1, .75f * o); trainee(w, c, Math.max(0, u - .12f), u, 5, .05f, .9f, 1, 1, o);
		}
	}
}
