package fr.chatmort.airain.effets.scene;

import static fr.chatmort.airain.effets.scene.Pinceau.PI;
import static fr.chatmort.airain.effets.scene.Pinceau.TAU;
import static fr.chatmort.airain.effets.scene.SceneJugement.*;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import org.joml.Matrix4f;
import org.joml.Vector3f;

import fr.chatmort.airain.effets.scene.Pinceau.Eclat;
import fr.chatmort.airain.effets.scene.SceneGardien.Bouffee;

/**
 * 2.0 : le vol d'un joueur couronné, d'après l'aperçu validé par Liam le 1er janvier 2027. Le joueur garde toujours la main : rien ici ne le bloque.
 * Une fois par tick, « tic » regarde ce qu'il fait (il bat des ailes, accélère, s'arrête, se pose) ; à chaque image, « cadre » prépare ce que la scène dessine.
 * La grande version se joue au premier vol depuis la connexion, ensuite tout tient en une demi-seconde. Aucune dépendance au jeu.
 */
public final class Vol {
	/** L'instant du décollage dans l'aperçu (Empire, Écho), et la durée d'un battement d'ailes. */
	static final float TO_E = 2.95f, TO_L = 3.6f, PER_E = TAU / 4.2f * .75f, PER_L = TAU / 2.5f / 1.35f;
	/** La grande ouverture se joue une fois et demie plus vite que dans l'aperçu : le joueur, lui, vole déjà. */
	static final float HATE = 1.5f;
	/** Ce qu'on entend, à lire puis effacer à chaque tick. */
	public static final int ASSEMBLE = 1, PLUMES = 2, ENVOL = 4, BATTEMENT = 8, ELAN = 16, FRANCHI = 32, FREIN = 64, POSE = 128, PLI = 256, ECLOSION = 512;
	public int sons;

	public final boolean echo, grand;
	/** Le grand élan n'est joué qu'une fois ; les suivants n'ont qu'un rouage ou un éclat. */
	public boolean elanVu, grandElan, grandePose, auSol, moi;
	private float h, depuis, elan = -1, frein = -99, niveau, pose = -1, immobile;
	private final float[] a = new float[5], b = new float[5];                 // allure, repos, pente, roulis, cap : maintenant et au tick d'avant
	private static final int N = 90;
	private final double[][] lieux = new double[N][3]; private final float[] caps = new float[N]; private int k = -1, n;
	private final Random alea = new Random();

	/** Ce qui reste là où c'est né pendant que le joueur continue. */
	record Porte(double[] o, Vector3f d, float ne, int i, float[] passe) {}
	record Souffle(double[] o, float ne, Bouffee b) {}
	record Rond(double[] o, float ne, int i) {}
	record Grain(double[] o, Vector3f v, float ne, float vie, float c) {}
	record Etincelles(double[] o, float ne, Eclat[] l, boolean froides) {}
	final List<Porte> portes = new ArrayList<>(); final List<Souffle> souffles = new ArrayList<>(); final List<Rond> ronds = new ArrayList<>(); final List<Grain> grains = new ArrayList<>(); final List<Etincelles> gerbes = new ArrayList<>();
	double[] bang, eclipse, essaim; float bangLe = -99, eclipseLe = -99, essaimLe = -99, capBang, capEclipse, capEssaim;

	// ---- l'image en cours
	private float pt; private double ox, oy, oz;
	/** maintenant ; temps depuis le départ, dans l'échelle de l'aperçu (ts) et réel (t) ; depuis l'élan (tb), sa fin (tf), la pose (tl ; -1 en vol). */
	public float maintenant, t, ts, tb, tf, tl, pleine, nuee, allure, repos, tangage, roulis, lacet, baisse, freine;
	public final Vector3f vitesse = new Vector3f();
	public final Matrix4f corps = new Matrix4f();

	/** age : depuis combien de secondes il vole déjà (on vient d'arriver près de lui). */
	public Vol(boolean echo, boolean grand, float age) { this.echo = echo; this.grand = grand && age < .5f; depuis = -age; }

	float to() { return echo ? TO_L : TO_E; }
	float periode() { return echo ? PER_L : PER_E; }
	private float temps(float t) { float d = to() / HATE; return grand ? t < d ? t * HATE : to() + t - d : to() - .35f + t; }
	public boolean fini() { return pose >= 0 && h - pose > (grandePose ? 3.5f : echo ? 1.5f : .8f); }
	public boolean enVol() { return pose < 0; }
	public boolean elance() { return elan >= 0; }
	private double[] ici() { return lieux[k].clone(); }
	private double[] ici(float x, float y, float z) { double[] p = ici(); p[0] += x; p[1] += y; p[2] += z; return p; }

	/** Il se pose, ou il replie ses ailes en l'air. */
	public void poser(boolean sol, boolean grande) { if (pose >= 0) return; finElan(); pose = h; auSol = sol; grandePose = sol && grande; sons |= sol ? POSE : PLI; }
	private float plein(float h) { return elan >= 0 ? L(niveau, 1, S(0, .3f, h - elan)) : niveau * (1 - S(0, .4f, h - frein)); }
	private void finElan() { if (elan < 0) return; niveau = plein(h); float d = h - elan; elan = -1; frein = h; if (d > .5f) { sons |= FREIN; if (echo && grandElan && eclipse == null) { eclipse = ici(dir(0) * 14, 6.5f, dir(1) * 14); eclipseLe = h; capEclipse = -caps[k] * PI / 180; } if (!echo) for (int i = 0; i < 14; i++) souffle(.3f * (al() - .5f), .9f, .3f, new Bouffee(0, 0, 0, 0, 0, al(5) + dir(0) * 5, al(2), al(5) + dir(1) * 5, .7f, 1, .91f, .86f, .8f, .34f)); } }
	private float al() { return alea.nextFloat(); }
	private float al(float l) { return (al() - .5f) * l; }
	private float dir(int i) { float y = -caps[k] * PI / 180; return i == 0 ? sin(y) : cos(y); }
	private void souffle(float x, float y, float z, Bouffee b) { float y0 = -caps[k] * PI / 180; souffles.add(new Souffle(ici(x * cos(y0) + z * sin(y0), y, -x * sin(y0) + z * cos(y0)), h, b)); }

	/** Un tick du jeu : où il est, où va son corps (degrés), s'il court. */
	public void tic(double x, double y, double z, float cap, boolean court) {
		float avant = temps(h - depuis); h += .05f; float ts = temps(h - depuis);
		boolean saut = n > 0 && Math.abs(x - lieux[k][0]) + Math.abs(y - lieux[k][1]) + Math.abs(z - lieux[k][2]) > 24;     // téléporté : on oublie le chemin
		if (saut) { n = 0; elan = -1; niveau = 0; portes.clear(); }
		float dc = n == 0 ? 0 : (float) Math.IEEEremainder(cap - caps[k], 360); double[] q = n == 0 ? new double[] {x, y, z} : lieux[k];
		float dx = (float) (x - q[0]), dy = (float) (y - q[1]), dz = (float) (z - q[2]), v = (float) Math.hypot(dx, dz);
		k = (k + 1) % N; lieux[k] = new double[] {x, y, z}; caps[k] = cap; n = Math.min(N, n + 1);
		System.arraycopy(a, 0, b, 0, 5); if (saut || n == 1) { b[4] = cap; a[4] = cap; }
		immobile = v < .05f && Math.abs(dy) < .05f ? immobile + .05f : 0;
		a[0] = L(a[0], Math.min(1, v / .5f), .25f); a[1] = cl(a[1] + (immobile > 1.6f && pose < 0 ? .12f : -.2f)); a[2] = L(a[2], v < .1f ? 0 : (float) Math.atan2(-dy, v), .3f); a[3] = L(a[3], cl(-.4f * dc * PI / 9, -1.1f, 1.1f), .25f); a[4] = b[4] + (float) Math.IEEEremainder(cap - b[4], 360);
		vieillir();
		if (pose >= 0) { if (echo && essaimLe < 0 && h - pose > (grandePose ? 1.3f : .05f)) { essaim = ici(); essaimLe = h; capEssaim = cap; sons |= PLI; } return; }
		if (avant < 1.1f && ts >= 1.1f) sons |= echo ? 0 : PLUMES; if (grand && h - depuis < .06f) sons |= ASSEMBLE;
		if (echo && grand && avant < SceneVolEcho.TX && ts >= SceneVolEcho.TX) sons |= ECLOSION;
		if (avant < to() && ts >= to()) sons |= ENVOL;
		// l'élan
		if (elan < 0 ? court && v > .6f && ts > to() : !court || v < .35f) { if (elan >= 0) finElan(); else elancer(cap); }
		if (elan >= 0) for (Porte p : portes) if (p.passe[0] < 0 && (x - p.o[0]) * p.d.x + (y + 1 - p.o[1]) * p.d.y + (z - p.o[2]) * p.d.z > 0) { p.passe[0] = h; if (Math.abs(x - p.o[0]) + Math.abs(z - p.o[2]) < 14) { sons |= FRANCHI; jaillir(p); } }
		// un battement : vapeur de la machine, cercle et poussière de lune de l'Écho
		if (elan < 0 && ts > to() + .2f && a[1] < .5f) {
			if (Math.floor((avant - to()) / periode()) < Math.floor((ts - to()) / periode())) { sons |= BATTEMENT; if (echo) { ronds.add(new Rond(ici(0, -.25f, 0), h, ronds.size())); } else for (int i = 0; i < 4; i++) { int s = i % 2 == 0 ? 1 : -1; souffle(s * (.3f + al() * .4f), .6f, -.5f, new Bouffee(.1f + al() * .15f, 0, 0, 0, 0, s * (.8f + al() * 1.6f), -1.5f - al() * 2, al(2), .5f, 1, .91f, .86f, .8f, .34f)); } }
			if (echo && grains.size() < 90) for (int i = 0; i < 3; i++) { float y0 = -cap * PI / 180, s = (al() < .5f ? -1 : 1) * (.6f + al() * 4.2f); grains.add(new Grain(ici(s * cos(y0) - .3f * sin(y0), .4f + al() * 3, -s * sin(y0) - .3f * cos(y0)), new Vector3f(al(.8f), -.7f - al() * .8f, al(.8f)), h, 1.6f + al(), al())); }
		}
	}
	private void elancer(float cap) {
		niveau = plein(h); elan = h; grandElan = !elanVu; elanVu = true; sons |= ELAN; portes.clear(); float y = -cap * PI / 180; double[] q = lieux[(k + N - 1) % N], p = lieux[k];
		Vector3f d = new Vector3f((float) (p[0] - q[0]), (float) (p[1] - q[1]), (float) (p[2] - q[2])); if (d.lengthSquared() < 1e-4f) d.set(sin(y), 0, cos(y)); d.normalize(); bang = ici(d.x * 2, 1 + d.y * 2, d.z * 2); bangLe = h; capBang = y;
		if (echo) return; float[] loin = grandElan ? new float[] {5, 11, 18, 44, 72, 100} : new float[] {5};
		for (int i = 0; i < loin.length; i++) portes.add(new Porte(ici(d.x * loin[i], 1 + d.y * loin[i], d.z * loin[i]), d, h + .04f * i, grandElan ? i : 6, new float[] {-1}));
	}
	private void jaillir(Porte p) {
		Eclat[] l = new Eclat[p.i == 6 ? 16 : 40]; Vector3f u = new Vector3f(p.d.z, 0, -p.d.x).normalize(), w = u.cross(p.d, new Vector3f());
		for (int i = 0; i < l.length; i++) { float an = al() * TAU, r = 5 + al() * 9, f = 10 + al() * 10 + al(6), c = cos(an) * r, s = sin(an) * r; l[i] = new Eclat(0, 0, 0, 0, 0, u.x * c + w.x * s + p.d.x * f, u.y * c + w.y * s + p.d.y * f, u.z * c + w.z * s + p.d.z * f, -6, .5f + al() * .6f, .07f, 0); }
		gerbes.add(new Etincelles(p.o, h, l, false));
	}
	private void vieillir() {
		souffles.removeIf(s -> h - s.ne > s.b.t() + s.b.vie()); ronds.removeIf(r -> h - r.ne > 1.3f); grains.removeIf(g -> h - g.ne > g.vie); gerbes.removeIf(g -> h - g.ne > 1.3f);
		portes.removeIf(p -> p.passe[0] > 0 ? h - p.passe[0] > .6f : h - p.ne > 4.5f || elan < 0 && h - frein > .5f);
	}

	/** Prépare l'image : pt = part du tick déjà écoulée. */
	public void cadre(float pt) {
		this.pt = pt; if (n == 0) return; double[] p = lieux[k], q = lieux[(k + N - 1) % N]; if (n < 2) q = p; ox = L(q[0], p[0], pt); oy = L(q[1], p[1], pt); oz = L(q[2], p[2], pt); vitesse.set((float) (p[0] - q[0]) * 20, (float) (p[1] - q[1]) * 20, (float) (p[2] - q[2]) * 20);
		float m = maintenant = h + (pt - 1) * .05f; t = Math.max(0, m - depuis); ts = temps(t); tb = elan < 0 ? -1 : Math.max(0, m - elan); tf = m - frein; tl = pose < 0 ? -1 : Math.max(0, m - pose);
		pleine = plein(m); allure = L(b[0], a[0], pt); repos = S(0, 1, L(b[1], a[1], pt)); float pente = L(b[2], a[2], pt), r = L(b[3], a[3], pt); lacet = -L(b[4], a[4], pt) * PI / 180;
		freine = tf < 1.2f ? niveau * S(0, .3f, tf) * (1 - S(.6f, 1.1f, tf)) : 0; if (tl >= 0) freine *= 1 - S(0, .1f, tl);
		if (echo) { nuee = tb >= 0 ? Math.max(niveau, S(.02f, .24f, tb)) : niveau * (1 - S(grandElan ? .4f : .15f, grandElan ? .75f : .4f, tf)); if (tl > .1f) nuee = 0; }
		float droit = tl < 0 ? 1 : 1 - S(0, .15f, tl), leve = S(to(), to() + .6f, ts);
		tangage = echo ? (.1f * leve + .22f * allure * (1 - pleine) + .6f * pleine) * droit : (.32f * allure * leve * (1 - pleine) + (1.42f + cl(pente, -1.3f, 1.3f)) * pleine - .45f * freine) * droit;
		float tonneau = !echo && !moi && grandElan && tb > 1.5f && tb < 2.25f ? TAU * S(0, 1, (tb - 1.5f) / .75f) : 0;
		roulis = (r * (.3f + .7f * pleine) * droit) + tonneau; baisse = !grandePose || echo || tl < 0 ? 0 : -.5f * S(0, .06f, tl) * (1 - S(1, 1.6f, tl)) * (1 - S(.1f, .6f, allure));
		corps.translation(0, 1 + baisse, 0).rotateY(lacet).rotateX(tangage).rotateZ(roulis).translate(0, -1, 0);
	}
	/** Le tour à faire faire au corps du joueur autour de ses hanches (la scène du jeu a déjà tourné son lacet). */
	public Matrix4f bascule() { return new Matrix4f().translation(0, 1 + baisse, 0).rotateY(lacet).rotateX(tangage).rotateZ(roulis).rotateY(-lacet).translate(0, -1, 0); }
	/** Vrai si le joueur n'est plus visible : son corps est devenu la nuée. */
	public boolean envole() { return echo && nuee > .5f; }
	/** Où il était il y a « il » secondes (négatif : où il sera), par rapport à lui maintenant. */
	Vector3f chemin(float il, Vector3f o) {
		float s = il * 20 + 1 - pt; double[] p = lieux[k];
		if (s < 0) { float c = -s * .05f; return o.set((float) (p[0] - ox) + vitesse.x * c, (float) (p[1] - oy) + vitesse.y * c, (float) (p[2] - oz) + vitesse.z * c); }
		int i = Math.min(n - 1, (int) s), j = Math.min(n - 1, i + 1); float f = cl(s - i); double[] q = lieux[(k - i + N) % N], r = lieux[(k - j + N) % N]; return o.set((float) (L(q[0], r[0], f) - ox), (float) (L(q[1], r[1], f) - oy), (float) (L(q[2], r[2], f) - oz));
	}
	private static double L(double a, double b, float k) { return a + (b - a) * k; }
	private static float L(float a, float b, float k) { return a + (b - a) * k; }
	/** Un point du monde, vu du joueur. */
	Vector3f vu(double[] p) { return new Vector3f((float) (p[0] - ox), (float) (p[1] - oy), (float) (p[2] - oz)); }

	// ------------------------------------------------------------ la tenue du corps
	/** instant, bras droit (avant, côté), bras gauche (avant, côté), buste, jambe droite, jambe gauche : les mêmes poses que dans l'aperçu. */
	private static final float[][] OUVRE_E = {{0, -.1f, 0, .1f, 0, 0, 0, 0}, {.45f, .5f, 0, .5f, 0, .35f, -.35f, .25f}, {1.15f, -.2f, 1.1f, -.2f, -1.1f, -.08f, 0, 0}, {2.2f, 0, 1.25f, 0, -1.25f, -.05f, 0, 0}, {2.75f, .9f, 0, .9f, 0, .5f, -.7f, .5f}, {3.07f, .15f, .25f, .15f, -.25f, -.1f, .1f, .25f}, {4.2f, 0, .5f, 0, -.5f, 0, .15f, -.1f}},
		OUVRE_L = {{0, 0, 0, 0, 0, 0, 0, 0}, {.5f, -.75f, -.75f, -.75f, .75f, 0, 0, 0}, {1.9f, -.8f, -.8f, -.8f, .8f, .1f, 0, 0}, {2.3f, -.2f, 1.5f, -.2f, -1.5f, -.12f, 0, 0}, {3.2f, 0, 1.1f, 0, -1.1f, 0, 0, 0}, {3.55f, -.1f, 1.7f, -.1f, -1.7f, 0, 0, 0}, {3.9f, 0, .35f, 0, -.35f, 0, 0, .25f}, {5.2f, 0, .7f, 0, -.7f, 0, .05f, .35f}},
		ELAN_E = {{0, .6f, .3f, .6f, -.3f, -.1f, -.5f, -.2f}, {.12f, -3, 0, .25f, 0, 0, .05f, .1f}, {1.4f, -3, 0, .2f, 0, 0, .05f, .1f}, {2, .3f, .1f, .3f, -.1f, 0, .05f, .1f}},
		POSE_E = {{0, -2.6f, 0, .6f, 0, 0, -.4f, .2f}, {.05f, -.75f, 0, .9f, -.5f, .75f, -1.35f, .75f}, {.9f, -.75f, 0, .9f, -.5f, .7f, -1.35f, .75f}, {1.7f, 0, .1f, 0, -.1f, 0, 0, 0}},
		POSE_L = {{0, 0, .5f, 0, -.5f, 0, 0, .3f}, {1.1f, -.7f, -.6f, -.7f, .6f, 0, 0, 0}, {1.9f, -2.2f, 0, 0, -.1f, 0, 0, 0}, {3.4f, -.4f, 0, 0, 0, 0, 0, 0}};
	private static final float[] FREIN_E = {0, -.6f, .9f, -.6f, -.9f, 0, -.6f, -.9f}, SUITE_E = {0, .25f, .08f, .25f, -.08f, 0, .05f, .12f};
	private static float[] cles(float[][] l, float t) { int i = 0; while (i < l.length - 1 && t >= l[i + 1][0]) i++; float[] a = l[i], b = l[Math.min(i + 1, l.length - 1)]; return mel(a, b, a == b ? 0 : S(a[0], b[0], t)); }
	private static float[] mel(float[] a, float[] b, float k) { float[] r = new float[8]; for (int i = 0; i < 8; i++) r[i] = L(a[i], b[i], k); return r; }
	/** La pose (sans la tête, qui suit toujours le regard) ; la première case est sa force, de 0 à 1. */
	public float[] tenue() {
		float[] r; float f = 1;
		if (tl >= 0) { if (!grandePose) { r = cles(echo ? OUVRE_L : OUVRE_E, 99); f = 1 - S(0, .25f, tl); } else { r = cles(echo ? POSE_L : POSE_E, tl); f = (1 - S(echo ? 2.6f : 1.2f, echo ? 3.3f : 1.8f, tl)) * (1 - S(.15f, .6f, allure)); } r[0] = f; return r; }
		r = cles(echo ? OUVRE_L : OUVRE_E, grand ? ts : 99); if (!grand) f = S(0, .2f, t);
		if (!echo) { float[] vole = mel(r, SUITE_E, allure * .6f * S(TO_E, TO_E + .6f, ts)); r = mel(vole, grandElan ? cles(ELAN_E, Math.max(0, tb >= 0 ? tb : 9)) : tb >= 0 && tb < .9f ? cles(ELAN_E, tb) : ELAN_E[3], pleine); r = mel(r, FREIN_E, freine); }
		f *= 1 - .75f * repos; r[0] = f; return r;
	}
}
