package fr.chatmort.airain.effets.scene;

import static fr.chatmort.airain.effets.scene.Cite.V;
import static fr.chatmort.airain.effets.scene.Cite.teinte;
import static fr.chatmort.airain.effets.scene.Pinceau.*;
import static fr.chatmort.airain.effets.scene.SceneAvantPoste.poutre;
import static fr.chatmort.airain.effets.scene.SceneGardien.*;
import static fr.chatmort.airain.effets.scene.SceneJugement.*;
import static fr.chatmort.airain.effets.scene.SceneTrone.ex;
import static fr.chatmort.airain.effets.scene.SceneTrone.fut;
import static fr.chatmort.airain.effets.scene.SceneTrone.gerbe;
import static fr.chatmort.airain.effets.scene.SceneTrone.halo;

import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import fr.chatmort.airain.effets.scene.SceneJugement.Etat;
import fr.chatmort.airain.effets.scene.Toile.M;

/**
 * 2.0 : les ailes d'airain, d'après l'aperçu validé par Liam le 1er janvier 2027. Dure tant que le joueur vole ; l'origine le suit, sans tourner avec lui.
 * Une chaudière et deux tuyères se serrent dans son dos, les bras se déplient, treize plumes de métal par aile s'ouvrent une à une.
 */
public final class SceneVol implements Scene {
	static final float TA = .45f, TP = 1.45f, TO = Vol.TO_E;
	@Override public float duree() { return 1e7f; }
	@Override public float fige() { return 0; }
	@Override public float suit() { return 0; }
	/** Le premier vol secoue, les suivants à peine : rien ne doit gêner celui qui construit. */
	static float secousse(Vol v) { float g = v.grand ? 1 : .15f, b = v.grandElan ? .34f : .07f; return Math.max(ex(v.ts, v.to(), 3.4f) * (v.echo ? .07f : .36f) * g, v.tb < 0 ? 0 : ex(v.tb, 0, 3.2f) * b * (v.echo ? .4f : 1)); }
	@Override public float secousse(Etat e, float t, float pres, float loin) { return e.vol == null ? 0 : secousse(e.vol) * pres; }

	static final float[] ROND = {.95f, .9f, .82f}, FONTE = teinte(0x7a4a20), EMAIL = teinte(0x8a1c20), CREME = {.5f, .46f, .38f}, CHAUD = teinte(0x5a2a14), FONTE_E = {.14f, .06f, .015f}, CREME_E = {.09f, .075f, .05f}, EMAIL_E = {.2f, .025f, .03f};
	/** Le contour d'une plume : longueur 1 le long de x. */
	private static final float[] PLUME = {0, -.1f, .08f, -.19f, .72f, -.22f, .9f, -.12f, 1, .06f, .92f, .15f, .1f, .17f, 0, .1f};
	private static final float[] BRAS = {1.35f, 1.95f, 1.55f}, ROUES = {16, .05f, .336f, 12, .042f, .208f, 10, .035f, .136f};
	private static final Vector3f[] Q = {V(0, 0, 0), V(0, 0, 0), V(0, 0, 0), V(0, 0, 0)}; private static final Vector3f D = V(0, 0, 0), W = V(0, 0, 0);
	/** Une plaque au contour convexe, de z0 à z1 ; (sx, sy) : sa taille, pour que le grain du métal ne s'étire pas. */
	static void plaque(Toile w, M m, Matrix4f t, float z0, float z1, float[] c, float[] em, float sx, float sy, float[] xy) {
		int n = xy.length / 2;
		for (int f = 0; f < 2; f++) { float z = f == 0 ? z1 : z0; t.transformPosition(xy[0], xy[1], z, Q[0]); t.transformDirection(D.set(0, 0, f == 0 ? 1 : -1)).normalize(); if (w.oeil.sub(Q[0], W).dot(D) <= 0) continue;
			for (int i = 1; i + 2 < n; i += 2) { int[] s = {0, i, i + 1, i + 2}; for (int k = 1; k < 4; k++) t.transformPosition(xy[s[k] * 2], xy[s[k] * 2 + 1], z, Q[k]); pan(w, m, c, em, s, xy, sx, sy); } }
		for (int i = 0; i < n; i++) { int j = (i + 1) % n; float dx = xy[j * 2] - xy[i * 2], dy = xy[j * 2 + 1] - xy[i * 2 + 1]; t.transformPosition(xy[i * 2], xy[i * 2 + 1], z0, Q[0]); t.transformDirection(D.set(dy, -dx, 0)).normalize(); if (w.oeil.sub(Q[0], W).dot(D) <= 0) continue;
			t.transformPosition(xy[j * 2], xy[j * 2 + 1], z0, Q[1]); t.transformPosition(xy[j * 2], xy[j * 2 + 1], z1, Q[2]); t.transformPosition(xy[i * 2], xy[i * 2 + 1], z1, Q[3]); pan(w, m, c, em, new int[] {i, j, j, i}, xy, sx, sy); }
	}
	private static void pan(Toile w, M m, float[] c, float[] em, int[] s, float[] xy, float sx, float sy) {
		float r = Math.min(1, c[0] * lumiere(D, 0) + em[0]), g = Math.min(1, c[1] * lumiere(D, 1) + em[1]), b = Math.min(1, c[2] * lumiere(D, 2) + em[2]);
		for (int k = 0; k < 4; k++) w.s(m, Q[k].x, Q[k].y, Q[k].z, xy[s[k] * 2] * sx, xy[s[k] * 2 + 1] * sy, r, g, b, 1);
	}

	/** L'aile du côté s. o : bras dépliés ; de : repliée en flèche ; (ry, rz) : battement ; cou : retard du coude ; bouts : où sont les bouts des plumes 12, 9 et 6. */
	private static void aile(Toile w, Vol v, Matrix4f corps, int s, float o, float de, float ry, float rz, float tour, float cou, float ch, boolean loin, Vector3f[] bouts) {
		if (o <= .01f) return;
		Matrix4f i = new Matrix4f(corps).translate(s * .3f, 1.28f, -.34f).scale(s, 1, 1).rotateY(ry).rotateZ(rz), m = new Matrix4f();
		float[] an = {L(L(1.35f, .62f, o), .25f, de), L(L(-1.7f, .16f, o), -.62f, de) + cou, L(L(-1.5f, -.32f, o), -1.02f, de) + cou * 1.8f}, lb = new float[3]; Vector3f[] p = {V(0, 0, 0), null, null, null}, q = new Vector3f[4];
		for (int j = 0; j < 3; j++) { lb[j] = BRAS[j] * L(.35f, 1, S(j * .22f, j * .22f + .5f, o)); p[j + 1] = V(p[j].x + cos(an[j]) * lb[j], p[j].y + sin(an[j]) * lb[j], 0); }
		for (int j = 0; j < 4; j++) q[j] = i.transformPosition(p[j], V(0, 0, 0));
		float[] ld = {.3f + .3f * ch, .15f + .16f * ch, .035f}, cl = {.42f + .5f * ch, .23f + .16f * ch, .06f};
		for (int j = 0; j < 3; j++) { float l = .24f - .055f * j; poutre(w, M.AIRAIN, l, q[j], q[j + 1], ROND, ld); poutre(w, M.VOXEL, l + .055f, q[j], new Vector3f(q[j]).lerp(q[j + 1], .18f), FONTE, FONTE_E); }
		// le vérin qui pousse le coude
		Vector3f a = new Vector3f(p[0]).lerp(p[1], .3f).add(0, -.2f, .1f), b = new Vector3f(p[1]).lerp(p[2], .35f).add(0, -.08f, .1f), c = new Vector3f(a).lerp(b, .5f); poutre(w, M.VOXEL, .09f, i.transformPosition(a, V(0, 0, 0)), i.transformPosition(b), CREME, CREME_E); poutre(w, M.VOXEL, .15f, i.transformPosition(a), i.transformPosition(c), FONTE, FONTE_E);
		for (int j = 0; j < 3; j++) rouage(w, m.set(i).translate(p[j].x, p[j].y, .06f).rotateZ((j % 2 == 1 ? -1 : 1) * tour * (1 + j * .6f)), (int) ROUES[j * 3], ROUES[j * 3 + 1], ROUES[j * 3 + 2], .1f, j == 0 ? 5 : 0, .1f + ch, 1);
		float tot = lb[0] + lb[1] + lb[2];
		for (int g = 0; g < 3; g++) { int n = g == 0 ? 13 : 10; float k0 = g == 0 ? .1f : .06f;
			for (int j = 0; j < n; j++) { float u = j / (n - 1f), f = plume(v, u); if (f <= .01f) continue; float d = (k0 + (1 - k0) * u) * tot; int x = 0; while (x < 2 && d > lb[x]) { d -= lb[x]; x++; } float k = cl(d / lb[x]);
				float ou = L(-1.78f, -.28f, (float) Math.pow(u, 1.15)), dl = L(-1.62f, -1.32f, u), l = (g == 0 ? 1.9f + 1.9f * (float) Math.pow(u, 1.2) : 1 + .75f * u) * L(.3f, 1, f), h = (g == 0 ? 1.55f : 1.25f) * L(.5f, 1, f);
				m.set(i).translate(L(p[x].x, p[x + 1].x, k), L(p[x].y, p[x + 1].y, k), (g == 0 ? -.1f : g == 1 ? .06f : -.24f) + j * .012f).rotateZ(L(-1.55f + .05f * u, L(ou, dl, de), f) + cou * (.6f + u)).scale(l, h, 1);
				plaque(w, g == 0 ? M.AIRAIN : M.VOXEL, m, 0, .035f, g == 0 ? ROND : EMAIL, g > 0 ? EMAIL_E : j % 2 == 1 ? ld : cl, l, h, PLUME);
				if (g == 0) for (int z = 0; z < 3; z++) if (j == 12 - 3 * z) bouts[z] = m.transformPosition(1, 0, 0, V(0, 0, 0));
				if (loin) continue; Matrix4f t = new Matrix4f(); bloc(w, M.VOXEL, t.set(m).translate(.48f, 0, .017f).scale(s, 1, 1), .86f, .05f, .085f, 0, 0, 0, FONTE, FONTE_E); bloc(w, M.VOXEL, t.set(m).translate(.86f, .02f, .017f).scale(s, 1, 1), .1f, .2f, .06f, 0, 0, 0, CREME, CREME_E); } }
	}
	/** De 0 (rentrée) à 1 (ouverte) : la plume à la place u de l'aile. */
	private static float plume(Vol v, float u) {
		float f = v.grand ? v.ts > TP + .15f + u * .75f ? back((v.ts - TP - .15f - u * .75f) / .22f) : 0 : v.t > .04f + u * .16f ? back((v.t - .04f - u * .16f) / .16f) : 0;
		if (v.tl >= 0) { float d = v.grandePose ? .85f : 0, r = d + (1 - u) * (v.grandePose ? .35f : .15f); f *= 1 - S(r, r + (v.grandePose ? .23f : .14f), v.tl); }
		return f * (1 - .78f * v.repos);
	}
	/** La descente claque, la remontée traîne. */
	static float bat(float x, float d) { x -= (float) Math.floor(x); return x < d ? cos(x / d * PI) : -cos((x - d) / (1 - d) * PI); }

	@Override public void dessiner(Etat e, Toile w) {
		Vol v = e.vol; if (v == null) return; boolean moi = e.moi, g = v.grand, pose = v.tl >= 0; float ts = v.ts, t = v.maintenant, b = v.pleine, L0 = v.grandePose ? 1.2f : .25f;
		float dep = (g ? S(TP - .5f, TP, ts) : S(0, .22f, v.t)) * (pose ? 1 - S(L0, L0 + (v.grandePose ? .5f : .25f), v.tl) : 1), mont = (g ? ts > TA ? back((ts - TA) / .3f) : 0 : back(v.t / .16f)) * (pose ? 1 - S(L0 + .2f, L0 + (v.grandePose ? .85f : .4f), v.tl) : 1), kc = g ? 1 - S(TA, TA + .28f, ts) : 0;
		float f0 = ex(ts, TO, 2.6f) * (g ? 1 : .3f), fb = v.tb < 0 ? 0 : ex(v.tb, 0, 2.2f) * (v.grandElan ? 1 : .35f), pr = g ? S(2.3f, 2.9f, ts) * (1 - S(TO, TO + .5f, ts)) : 0, phase = (ts - TO) / Vol.PER_E;
		float vs = S(TO + .35f, TO + 1, ts) * (1 - b) * (1 - v.repos) * (pose ? 0 : 1), bt = bat(phase, .34f), arm = g ? S(2.45f, 2.85f, ts) * (1 - S(TO, TO + .13f, ts)) : 0, cp = ts < TO + 1.2f ? ex(ts, TO + .04f, 2.4f) : 0, po = pose && v.grandePose ? S(0, .1f, v.tl) * (1 - S(.8f, 1.3f, v.tl)) : 0;
		float rz = .5f * arm - .75f * cp + vs * (.12f + .5f * bt) - .1f * b + .35f * po + .3f * v.freine, ry = .25f * arm + .55f * cp + vs * .32f * sin(phase * TAU + .9f) + .55f * v.freine + .25f * po + .5f * v.repos, cou = vs * -.24f * cos(phase * TAU) + .25f * arm - .35f * cp + .03f * b * sin(t * 60);
		float ch = Math.max(Math.max(.5f * pr, .5f * f0), .35f * fb); Matrix4f c = new Matrix4f(v.corps), m = new Matrix4f(); if (moi) { c.translate(0, -.15f * b, 1.1f * b - .12f * (1 - b)); ry -= .62f * vs; }
		boolean loin = w.oeil.lengthSquared() > 34 * 34; Vector3f[][] bouts = new Vector3f[2][3];
		for (int s = 0; s < 2; s++) aile(w, v, c, s == 0 ? 1 : -1, dep * (1 - .72f * v.repos), b, ry, rz, t * .6f + 2.2f * rz + dep * 6, cou, ch, loin, bouts[s]);
		// la chaudière et ses deux tuyères
		float[] ld = {.3f + .3f * ch, .15f + .16f * ch, .035f};
		if (mont > .01f) { Matrix4f q = new Matrix4f(v.corps).translate(0, 1.2f, -.36f).scale(mont); float ai = 1.4f - 2.8f * Math.max(pr, b), rou = Math.max(Math.max(pr, b), f0);
			if (!moi) { tourner(w, M.AIRAIN, m.set(q).translate(0, 0, -3 * kc), 12, ROND, ld, 0, -.17f, .27f, -.17f, .27f, .17f, 0, .17f); tourner(w, M.VOXEL, m.set(q).translate(0, 0, -.12f), 12, FONTE, FONTE_E, 0, -.03f, .3f, -.03f, .3f, .03f, 0, .03f); tourner(w, M.VOXEL, m.set(q).translate(0, 0, -.2f), 16, CREME, CREME_E, 0, -.02f, .16f, -.02f, .16f, .02f, 0, .02f);
				rouage(w, m.set(q).translate(0, 0, -.24f).rotateZ(t * 3 + 9 * b * sin(t)), 16, .026f, .24f, .07f, 0, .1f + ch, 1); bloc(w, M.VOXEL, m.set(q).translate(0, 0, -.25f).rotateZ(ai), .02f, .12f, .02f, 0, .05f, 0, FONTE, FONTE_E); }
			for (int s = -1; s < 2; s += 2) { Matrix4f u = new Matrix4f(q).translate(s * (.2f + 2.6f * kc), -.42f - 1.6f * kc, -.04f).rotateX(.9f * v.freine);
				float r = Math.max(Math.max(.35f * pr + f0, b * (.85f + .15f * sin(t * 70 + s))), .7f * v.freine) + (vs > .1f ? .14f * ex(phase - (float) Math.floor(phase), .02f, 9) : 0);
				if (!moi) { fut(w, M.AIRAIN, u, 10, .13f, .11f, .62f, -.31f, ROND, ld); fut(w, M.VOXEL, u, 10, .15f, .15f, .07f, .165f, FONTE, FONTE_E); fut(w, M.VOXEL, u, 10, .15f, .15f, .07f, -.155f, FONTE, FONTE_E); fut(w, M.VOXEL, u, 10, .2f, .12f, .2f, -.5f, CHAUD, new float[] {.9f * rou, .25f * rou, .03f}); }
				if (r > .02f) { m.set(u).translate(0, -.46f, 0).rotateX(PI); float l = .6f + .7f * r; tube(w, m, .2f * l, .02f * l, 2.6f * r * 1.5f, 4, 1, .54f, .16f, Math.min(1, r * 1.2f)); tube(w, m, .12f * l, .01f * l, 1.7f * r * 1.3f, 4, 1, .94f, .78f, Math.min(1, r)); Vector3f h = u.transformPosition(0, -.5f, 0, V(0, 0, 0)); float k = SceneTrone.pres(e, w, h); halo(w, h.x, h.y, h.z, 1.6f * Math.min(1.4f, r), 1, .69f, .31f, Math.min(1, r) * k); } } }
		// les traînées au bout des plumes et derrière les tuyères
		if (b > .05f && v.tb >= 0) { float d = v.tb; for (Vector3f[] l : bouts) for (int j = 0; j < 3; j++) if (l[j] != null) trainee(w, v, l[j], Math.min(d, j == 0 ? .55f : .28f), 18, j == 0 ? .11f : .05f, 1, .68f, .3f, .9f * b);
			for (int s = -1; s < 2; s += 2) { Vector3f o = v.corps.transformPosition(s * .2f, .1f, -.4f, V(0, 0, 0)); trainee(w, v, o, Math.min(d, .75f), 20, .42f, 1, .42f, .1f, .5f * b * (moi ? .4f : 1)); trainee(w, v, o, Math.min(d, .4f), 16, .16f, 1, .85f, .55f, .9f * b * (moi ? .4f : 1)); } }
		vent(w, v, b, 1, .85f, .6f);
		// le canon d'engrenages, puis les rouages traversés
		for (Vol.Porte p : v.portes) { float a = t - p.ne(), x = p.passe()[0] < 0 ? a > 4 ? cl((a - 4) * 2) : v.tb < 0 ? cl(v.tf * 2.5f) : 0 : out((t - p.passe()[0]) / .55f); if (a <= 0 || x >= 1) continue; Vector3f o = v.vu(p.o()); float pr2 = Math.max(0, 1 - o.length() / 22), k = Math.max(.01f, back(a / .3f) * (1 + .9f * x) * (p.i() == 6 ? .55f : 1)); int i = p.i();
			m.translation(o.x, o.y, o.z).rotate(new Quaternionf().rotationTo(0, 0, 1, p.d().x, p.d().y, p.d().z)).rotateZ((i % 2 == 1 ? -1 : 1) * a * (1.2f + 5 * pr2)).scale(k); float cha = .15f + .35f * pr2 * (i < 3 ? 1 : .3f) + (p.passe()[0] < 0 ? 0 : .5f * exp(-4 * (t - p.passe()[0])));
			if (i < 3 || i == 6) { int j = i % 6; rouage(w, m, 30, .15f - .018f * j, 3.4f - .4f * j, .35f, 0, cha, 1 - x); } else rouage(w, m, 36, .15f, 4.5f, .4f, 0, cha, 1 - x); }
		// le mur du son, en forme de roue dentée
		float q = (t - v.bangLe) / .7f; if (v.bang != null && q > 0 && q < 1) { Vector3f o = v.vu(v.bang); float k = v.grandElan ? 1 : .45f; m.translation(o.x, o.y, o.z).rotateY(v.capBang); anneau(w, m, 13 * k * out(q), 1, .85f, .63f, 1 - q); rouage(w, m.rotateZ(t * 4).scale(k * (1 + 5 * out(q))), 26, .06f, 1.3f, .08f, 0, .8f, 1 - q); }
		Vector3f o = v.corps.transformPosition(0, 1.2f, -.5f, V(0, 0, 0)); halo(w, o.x, o.y, o.z, 5 * pr + 14 * f0 + 18 * fb, 1, .71f, .31f, cl(.6f * pr + f0 + fb) * (moi ? .3f : 1));
		for (Vol.Souffle s : v.souffles) { Vector3f p = v.vu(s.o()); bouffee(w, s.b(), t - s.ne(), p.x, p.y, p.z); }
		etincelles(w, v, t); if (g) { eclats(w, ASSEMBLE, ts, 1, .9f, .6f); }
	}
	private static final Eclat[] ASSEMBLE = SceneTrone.joindre(java.util.List.of(gerbe(30, TA + .28f, 0, 1.2f, -.4f, 2.5f, 3, .03f, .5f), gerbe(16, TP - .35f, 0, 1.9f, -.4f, 3, 3, .035f, .5f), gerbe(16, TP - .18f, 0, 2.3f, -.4f, 3, 3, .035f, .5f), gerbe(16, TP, 0, 2.7f, -.4f, 3, 3, .035f, .5f)));

	// ------------------------------------------------------------ communs aux deux camps
	/** Un anneau de lumière dans le plan x, y de « m ». */
	static void anneau(Toile w, Matrix4f m, float r, float cr, float cg, float cb, float op) { if (op <= .004f) return; Vector3f q = V(0, 0, 0); for (int i = 0; i < 4; i++) { float x = i == 0 || i == 3 ? -1 : 1, y = i < 2 ? -1 : 1; m.transformPosition(x * r, y * r, 0, q); w.s(M.ANNEAU_B, q.x, q.y, q.z, .5f + x * .5f, .5f - y * .5f, cr, cg, cb, Math.min(1, op)); } }
	/** La traînée que laisse le point o du joueur (par rapport à lui) depuis « il » secondes. */
	static void trainee(Toile w, Vol v, Vector3f o, float il, int n, float l, float r, float g, float b, float al) {
		if (il < .02f || al < .01f) return; Vector3f p = v.chemin(il, V(0, 0, 0)).add(o), q = V(0, 0, 0);
		for (int i = 1; i <= n; i++) { float k = i / (float) n, j = (i - 1f) / n; v.chemin(il * (1 - k), q).add(o); seg(w, p, q, l * j, l * k, r, g, b, al * j, al * k); p.set(q); }
	}
	/** Les filets de vent de la pleine vitesse. */
	static void vent(Toile w, Vol v, float b, float cr, float cg, float cb) {
		if (b < .3f || v.vitesse.lengthSquared() < 1) return; Vector3f d = new Vector3f(v.vitesse).normalize(), sx = V(d.z, 0, -d.x), p = V(0, 0, 0), q = V(0, 0, 0); if (sx.lengthSquared() < 1e-4f) sx.set(1, 0, 0); sx.normalize(); Vector3f sy = d.cross(sx, V(0, 0, 0));
		for (int i = 0; i < 34; i++) { float u = v.maintenant * 5 + i * .37f, n = (float) Math.floor(u), a = hs(i * 3.1f + n) * TAU, r = 2.2f + 4 * hs(i * 7.7f), x = (u - n) * 26 - 12; p.set(0, 1, 0).add(sx.x * cos(a) * r, sx.y * cos(a) * r, sx.z * cos(a) * r).add(sy.x * sin(a) * r, sy.y * sin(a) * r, sy.z * sin(a) * r).sub(d.x * x, d.y * x, d.z * x); q.set(p).add(d.x * 2.6f, d.y * 2.6f, d.z * 2.6f); seg(w, p, q, .01f, .025f, cr, cg, cb, 0, .35f * b); }
	}
	static void etincelles(Toile w, Vol v, float t) { for (Vol.Etincelles s : v.gerbes) { Vector3f o = v.vu(s.o()); eclats(w, s.l(), t - s.ne(), o, 1, s.froides() ? .95f : .88f, s.froides() ? 1 : .55f); } }
	static void eclats(Toile w, Eclat[] l, float t, float r, float g, float b) { eclats(w, l, t, V(0, 0, 0), r, g, b); }
	/** Des étincelles en plein ciel : aucun sol ne les arrête. */
	static void eclats(Toile w, Eclat[] l, float t, Vector3f o, float r, float g, float b) {
		Vector3f A = V(0, 0, 0), B = V(0, 0, 0);
		for (Eclat p : l) { float a = t - p.t(); if (a <= 0 || a > p.vie()) continue; float q = 1 - a / p.vie(); for (int i = 0; i < 2; i++) { float u = Math.max(0, a - i * .05f); (i == 0 ? A : B).set(o.x + p.x() + p.vx() * u, o.y + p.y() + p.vy() * u + p.g() * u * u / 2, o.z + p.z() + p.vz() * u); } w.ruban(B, A, p.l() * .3f, p.l() * (.4f + q), r * q * .2f, g * q * .1f, b * q * .05f, r * q, g * q, b * q); }
	}
}
