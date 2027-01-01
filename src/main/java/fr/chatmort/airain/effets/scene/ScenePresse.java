package fr.chatmort.airain.effets.scene;

import static fr.chatmort.airain.effets.scene.Cite.V;
import static fr.chatmort.airain.effets.scene.Pinceau.*;
import static fr.chatmort.airain.effets.scene.SceneGardien.*;
import static fr.chatmort.airain.effets.scene.SceneJugement.*;
import static fr.chatmort.airain.effets.scene.SceneTrone.ex;
import static fr.chatmort.airain.effets.scene.SceneTrone.fut;
import static fr.chatmort.airain.effets.scene.SceneTrone.halo;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import org.joml.Matrix4f;
import org.joml.Vector3f;

import fr.chatmort.airain.effets.scene.SceneJugement.Etat;
import fr.chatmort.airain.effets.scene.Toile.M;

/**
 * 2.0 : la table d'enchantement de l'Empire (aperçu validé par Liam le 1er janvier 2027) : une presse à imprimer grave le savoir des livres dans l'arme.
 * Origine : le pied de la table ; le joueur qui referme l'écran est vers -z. e.force = 1 : la presse entière (tome ou niveau hors norme) ; moins : un seul coup.
 * e.de : les étagères autour ; e.epee : l'objet enchanté ; e.pente : son inclinaison à plat.
 */
public final class ScenePresse implements Scene {
	public static final float D = 9.4f, TF = 6, TH = 7.1f, BREF = 1.7f, COUP = .55f;
	public static final float[] TS = {3.15f, 3.95f, 4.95f};
	private static final float YI = 1.28f;
	private static boolean grande(Etat e) { return e.force > .9f; }
	@Override public float duree() { return D; }
	@Override public float fige() { return 0; }
	@Override public float suit() { return 0; }
	@Override public float voile(Etat e, float t) { return grande(e) ? .25f * S(0, 1, t) * (1 - S(6.5f, 8, t)) : 0; }
	@Override public float secousse(Etat e, float t, float pres, float loin) { return pres * (grande(e) ? Math.max(Math.max(.05f * ex(t, .3f, 6), .13f * ex(t, TS[0], 6)), Math.max(.15f * ex(t, TS[1], 6), .36f * ex(t, TS[2], 4))) : .07f * ex(t, COUP, 7)); }
	/** Le livre de la table se cache pendant que la presse travaille. */
	public static boolean sansLivre(float force, float t) { return force > .9f ? t > .25f && t < TF + 1.1f : t > .1f && t < 1.3f; }

	private static final float[] BOIS = c(.48f, .29f, .125f), EB = c(.16f, .07f, .015f), PLOMB = c(.42f, .43f, .47f), EP = c(.08f, .09f, .11f), PAGE = c(.94f, .89f, .78f);
	private static final String LETTRES = "AIRNSETLMOVCDPUGXFBQHYZJ";
	private static final String[] MOTS = {"TRANCHANT TRANCHANT ", "AIRAIN ET FEU AIRAIN ET FEU ", "LE SAVOIR PASSE DANS LE METAL "}; private static final float[][] BANDES = {{.62f, .2f}, {.95f, .22f}, {1.3f, .28f}};
	private record Page(int e, float ax, float ay, float az, float t, float d, int j, float w, float s) {}
	private static final Page[] PAGES = new Page[110];
	private static final Eclat[] ETINCELLES; private static final Motte[] MOTTES = new Motte[34]; private static final Bouffee[] VAPEURS = new Bouffee[60]; private static final float[][] COLONNE = new float[90][2];
	static {
		Random R = new Random(71); List<Eclat> l = new ArrayList<>();
		for (int i = 0; i < PAGES.length; i++) PAGES[i] = new Page(i, (R.nextFloat() - .5f) * .5f, (R.nextFloat() - .5f) * .5f, (R.nextFloat() - .5f) * .5f, 1.25f + R.nextFloat() * 1.35f, .62f + R.nextFloat() * .3f, i % 24, 3 + R.nextFloat() * 6, R.nextBoolean() ? -1 : 1);
		for (int i = 0; i < 3; i++) for (int j = 0; j < (i == 2 ? 170 : 70); j++) { float a = R.nextFloat() * TAU, v = 2 + R.nextFloat() * (i == 2 ? 8 : 5); l.add(new Eclat(TS[i], 0, cos(a) * .4f, YI, sin(a) * .4f, cos(a) * v, 1 + R.nextFloat() * (i == 2 ? 5 : 2.5f), sin(a) * v, -19, .35f + R.nextFloat() * .6f, .04f, 0)); }
		ETINCELLES = l.toArray(new Eclat[0]);
		for (int i = 0; i < 34; i++) { float a = i / 34f * TAU; MOTTES[i] = new Motte(.25f + R.nextFloat() * .15f, cos(a) * 1.72f, .05f, sin(a) * 1.72f, cos(a) * R.nextFloat() * 1.4f, 1.5f + R.nextFloat() * 2, sin(a) * R.nextFloat() * 1.4f, .07f + R.nextFloat() * .08f, 8, .9f, 1); }
		for (int i = 0; i < 60; i++) { if (i < 20) { float a = i / 20f * TAU; VAPEURS[i] = new Bouffee(.3f + R.nextFloat() * .2f, 0, cos(a) * 1.7f, .15f, sin(a) * 1.7f, cos(a) * 1.5f, .6f, sin(a) * 1.5f, .5f, .9f, .91f, .86f, .8f, .34f); continue; }
			int k = i < 32 ? 0 : i < 44 ? 1 : 2; float a = R.nextFloat() * TAU; VAPEURS[i] = new Bouffee(TS[k] + .02f, 0, cos(a) * .6f, YI + .1f, sin(a) * .6f, cos(a) * (2.5f + k), .5f + R.nextFloat(), sin(a) * (2.5f + k), .5f + .25f * k, .8f + .2f * k, .91f, .86f, .8f, .34f); }
		for (int i = 0; i < 90; i++) { COLONNE[i][0] = i * .52f; COLONNE[i][1] = hs(i * 3.7f); }
	}

	/** La hauteur de la presse : attente, élan, coup, rebond. */
	private static float presse(float t) {
		float h = YI + 1.5f, y = L(6.5f, h, out((t - .5f) / .8f));
		for (int i = 0; i < 3; i++) { float u = t - TS[i], e = i == 2 ? 1 : .35f; if (u > -.55f && u < .55f) y = coup(u, h, e); } return y + 6 * S(TF, TF + .8f, t);
	}
	private static float coup(float u, float h, float e) { return u < -.12f ? h + e * S(-.55f, -.15f, u) : u < 0 ? L(h + e, YI + .02f, (u + .12f) / .12f * ((u + .12f) / .12f)) : u < .16f ? YI + .02f + .06f * sin(u / .16f * PI) : L(YI + .02f, h, S(.16f, .55f, u)); }
	private static float cran(float t) { float a = .5f * S(1.1f, 3, t) * TAU; for (float s : TS) if (t > s - .62f) a += .35f * back((t - s + .62f) / .22f); return a; }

	private static void cyl(Toile w, M m, Matrix4f t, float haut, float bas, float h, int n, float y, float[] c, float[] em) { fut(w, m, t, n, bas, haut, h, y - h / 2, c, em); }
	/** Une lettre de plomb allumée, dans le plan x, y de « m ». */
	private static void lettre(Toile w, Matrix4f m, int n, float l, float r, float g, float b, float a) {
		if (a < .01f || n < 0) return; Vector3f p = new Vector3f(); float u = n % 8 / 8f, v = (n >> 3) / 3f;
		for (int i = 0; i < 4; i++) { boolean x = i == 1 || i == 2, y = i > 1; m.transformPosition(x ? l / 2 : -l / 2, y ? l / 2 : -l / 2, 0, p); w.s(M.LETTRES, p.x, p.y, p.z, u + (x ? .124f : .001f), v + (y ? .003f : .33f), r, g, b, Math.min(1, a)); }
	}
	/** Un bandeau de lettres enroulé autour de l'arme. */
	private static void bande(Toile w, int i, float y, float k, float tour, float op) {
		if (op < .01f || k < .02f) return; String m = MOTS[i]; int n = m.length(); float r = BANDES[i][0] * k, h = BANDES[i][1], l = TAU * r / n * .98f; Matrix4f t = new Matrix4f(); Vector3f p = new Vector3f(), q = new Vector3f();
		for (int j = 0; j < n; j++) { float a = j / (float) n * TAU + tour, v = (w.oeil.x - sin(a) * r) * sin(a) + (w.oeil.z - cos(a) * r) * cos(a) > 0 ? op : op * .3f; t.translation(0, y, 0).rotateY(a).translate(0, 0, r); lettre(w, t, LETTRES.indexOf(m.charAt(j)), Math.min(h * 1.15f, l * 1.25f), 1, .95f, .85f, v);
			for (int b = 0; b < 2; b++) { float yy = (b == 0 ? -.5f : .5f) * h; t.transformPosition(-TAU * r / n / 2, yy, 0, p); t.transformPosition(TAU * r / n / 2, yy, 0, q); seg(w, p, q, .016f, .016f, 1, .75f, .4f, v, v); }
			for (int c = 0; c < 4; c++) { t.transformPosition(c == 1 || c == 2 ? TAU * r / n / 2 : -TAU * r / n / 2, c > 1 ? h / 2 : -h / 2, 0, p); w.s(M.LUM, p.x, p.y, p.z, 0, 0, .16f * v, .1f * v, .03f * v, 1); } }
	}
	/** Où l'objet va se ranger : dans la main si on la voit, sinon contre le joueur. */
	private static Vector3f main(Etat e, Toile w) {
		if (e.moi) { Vector3f av = w.haut.cross(w.droite, V(0, 0, 0)); return new Vector3f(w.oeil).add(av.x * .8f + w.droite.x * .5f - w.haut.x * .45f, av.y * .8f + w.droite.y * .5f - w.haut.y * .45f, av.z * .8f + w.droite.z * .5f - w.haut.z * .45f); }
		if (e.garde != null) return new Vector3f(e.garde); float d = Math.max(.1f, (float) Math.hypot(e.lanceur.x, e.lanceur.z)); return V(e.lanceur.x * (1 - .35f / d), e.lanceur.y + 1.25f, e.lanceur.z * (1 - .35f / d));
	}
	/** L'objet, couché sous la presse puis debout (up), en route vers la main (vo). */
	private static void objet(Etat e, Toile w, float y, float up, float vo, float ch, float taille) {
		if (e.epee == null || vo >= .999f) return; float k = vo * vo * (3 - 2 * vo); Vector3f p = V(0, y, 0).lerp(main(e, w), k); p.y += .5f * sin(vo * PI);
		Matrix4f m = new Matrix4f().translate(p.x, p.y, p.z).rotateX(L(-PI / 2, 0, up)).rotateY(vo * TAU).rotateZ(L(0, e.pente, up)).scale(taille * (1 - .7f * S(.75f, 1, vo)));
		Pinceau.objet(w, e.epee, m, .0425f * e.epee.px, 1.4f, .06f + .85f * ch, .05f + .36f * ch, .04f + .08f * ch); halo(w, p.x, p.y, p.z, .6f + 1.3f * ch, 1, .7f, .31f, (.12f + .45f * ch) * (e.moi && vo > .3f ? .3f : 1));
	}

	@Override public void dessiner(Etat e, Toile w) {
		float t = e.t; if (!grande(e)) { bref(e, w, t); return; }
		float f0 = ex(t, TS[0], 4), f1 = ex(t, TS[1], 4), f2 = ex(t, TS[2], 2), ff = f0 * .5f + f1 * .6f + f2, mo = S(.25f, .95f, t) * (1 - S(TF, TF + .75f, t)), yp = presse(t); Matrix4f b = new Matrix4f(), m = new Matrix4f(); Vector3f p = V(0, 0, 0);
		sceau(e, w, 2.1f, mo, t * .6f + ff, mo, .1f + .7f * ff); nappe(e, w, 0, 0, 8, 1, .7f, .31f, .22f * mo + .6f * Math.min(1, ff));
		// quatre colonnes sortent du sol
		for (int i = 0; i < 4; i++) { float k = (t > .2f + i * .07f ? back(S(.2f + i * .07f, .75f + i * .07f, t)) : 0) * (1 - S(TF + .1f, TF + .7f, t)), a = (i + .5f) / 4 * TAU; if (k < .01f) continue; b.translation(cos(a) * 1.72f, -2.7f * (1 - k), sin(a) * 1.72f); float[] em = {.35f + .2f * ff, .17f + .1f * ff, .03f};
			cyl(w, M.AIRAIN, b, .11f, .13f, 2.5f, 8, 1.25f, LAITON, em); cyl(w, M.VOXEL, b, .2f, .24f, .2f, 8, .1f, BOIS, EB); cyl(w, M.VOXEL, b, .18f, .18f, .12f, 8, 2.4f, BOIS, EB);
			rouage(w, m.set(b).translate(-cos(a) * .16f, 1.4f, -sin(a) * .16f).rotateY(-a + PI / 2).rotateZ((i % 2 == 1 ? -1 : 1) * (t * 1.2f + yp * 2.4f)).translate(0, 0, -.05f), 12, .028f, .22f, .1f, 0, .15f, 1); }
		// la couronne de lettres, qui tourne par crans
		float kc = S(.7f, 1.15f, t) * (1 - S(TF - .1f, TF + .4f, t)), yc = L(5.5f, 2.42f, out((t - .7f) / .5f)) - 2.9f * S(TF, TF + .6f, t), cr = cran(t); float[] re = new float[24];
		for (Page g : PAGES) { float q = (t - g.t) / g.d; if (q >= 1) re[g.j] = Math.max(re[g.j], .55f + .9f * ex(t, g.t + g.d, 4)); }
		if (kc > .01f) { rouage(w, m.translation(0, yc + .18f, 0).rotateY(cr).scale(kc).rotateX(PI / 2), 44, .043f, 1.55f, .16f, 0, .1f + .6f * ff, 1);
			for (int j = 0; j < 24; j++) { float a = j / 24f * TAU, o = cl(re[j] * (1 - S(TF - .2f, TF + .2f, t)) + .3f * ff), l = .34f * (1 + .3f * Math.max(0, re[j] - .55f)); b.translation(0, yc, 0).rotateY(cr).scale(kc).translate(cos(a) * 1.7f, .3f, sin(a) * 1.7f).rotateY(-a - PI / 2); bloc(w, M.VOXEL, b, .3f, .4f, .26f, 0, 0, 0, PLOMB, EP); lettre(w, m.set(b).translate(0, 0, .14f), j, l, 1, 1, 1, o); lettre(w, m.set(b).rotateY(PI).translate(0, 0, .14f), j, l, 1, 1, 1, o); }
			cyl(w, M.VOXEL, m.scaling(kc), .55f, .66f, .12f, 12, .81f, BOIS, EB); }
		// la presse : la vis, la platine, le volant
		if (t > .5f && t < TF + .8f) { b.translation(0, yp - .07f, 0).rotateY(-yp * 2.2f); vis(w, b, ff, 1); rouage(w, m.set(b).translate(0, 1.57f, 0).rotateX(PI / 2), 34, .036f, .95f, .14f, 8, .2f, 1); }
		// les pages s'arrachent des étagères et brûlent sur la couronne
		if (e.de.length > 0) for (Page g : PAGES) { float q = (t - g.t) / g.d; if (q <= 0 || q >= 1) continue; Vector3f s = e.de[g.e % e.de.length]; float a = g.j / 24f * TAU - cr, cx = cos(a) * 1.7f, cy = yc + .3f, cz = sin(a) * 1.7f, x0 = s.x + g.ax, y0 = s.y + g.ay, z0 = s.z + g.az, mx = s.x * .5f + cx * .6f, my = Math.max(y0, 2.2f) + .9f, mz = s.z * .5f + cz * .6f, u = q * q * (3 - 2 * q), i0 = (1 - u) * (1 - u), i1 = 2 * u * (1 - u), i2 = u * u, br = S(.72f, 1, q), k = S(0, .12f, q) * (1 - .6f * br);
			p.set(x0 * i0 + mx * i1 + cx * i2, y0 * i0 + my * i1 + cy * i2, z0 * i0 + mz * i1 + cz * i2); bloc(w, M.VOXEL, m.translation(p).rotateXYZ(t * g.w, t * g.w * .7f * g.s, sin(t * g.w)).scale(k), .24f, .32f, .012f, 0, 0, 0, PAGE, c(.3f + 1.2f * br, .26f + .45f * br, .17f)); if (br > 0) seg(w, p, V(p.x, p.y + .35f * br, p.z), .1f, .01f, 1, .6f, .2f, .6f * br, 0); }
		// l'arme rougit à chaque coup, puis se redresse et rejoint la main
		float ch = cl(.25f * S(TS[0], TS[0] + .05f, t) + .3f * S(TS[1], TS[1] + .05f, t) + .45f * S(TS[2], TS[2] + .05f, t)) * (1 - .85f * S(TH - .5f, TH + .4f, t)), up = S(TF + .2f, TF + .7f, t), vo = S(TF + .65f, TH, t);
		objet(e, w, L(.95f, YI - .17f, S(.1f, .7f, t)) + .55f * up + .1f * sin(t * 3) * up * (1 - vo), up, vo, ch, S(-.1f, .15f, t));
		for (int i = 0; i < 3; i++) { float a = t - TS[i]; if (a > 0 && t < TF + .6f) bande(w, i, YI + .12f + .24f * i * out(a / .35f) + .9f * (i + 1) * S(TF - .3f, TF + .6f, t), out(a / .35f), (i % 2 == 1 ? -1 : 1) * a * .7f, (1 - S(TF - .1f, TF + .6f, t)) * (.7f + .3f * ex(t, TS[i], 2))); }
		// la colonne de lettres du dernier coup
		for (int i = 0; i < 90; i++) { float q = COLONNE[i][1], k = (t - TS[2] - q * .5f) / 1.15f; if (k <= 0 || k >= 1) continue; float r = .35f + 1.1f * out(k), a = COLONNE[i][0] + k * 4; lettre(w, faceOeil(w, cos(a) * r, YI + 5.2f * out(k) * (.35f + .65f * q), sin(a) * r), i % 24, .34f * (1 - .4f * k), 1, .85f, .6f, S(0, .1f, k) * (1 - k)); }
		if (f2 > .03f) tube(w, new Matrix4f().translate(0, YI, 0).rotateY(t * .6f).scale(1 + .6f * (1 - f2), 1, 1 + .6f * (1 - f2)), .9f, .5f, 6, 3, 1, .69f, .29f, .8f * f2);
		halo(w, 0, YI + .2f, 0, 5 * ff, 1, .7f, .31f, cl(.9f * ff) * (e.moi ? .6f : 1));
		for (int i = 0; i < 3; i++) { float a = t - TS[i]; if (a > 0 && a < .8f) choc(e, w, 0, 0, a * (i == 2 ? 17 : 9), 1, .78f, .45f, 1 - a / .8f); }
		etincelles(w, ETINCELLES, t, 0, 0, 0, 1, .92f, .6f, 1, .5f, .1f, .05f); mottes(e, w, t); for (Bouffee d : VAPEURS) bouffee(w, d, t, 0, 0, 0);
	}
	private static void mottes(Etat e, Toile w, float t) { Matrix4f m = new Matrix4f(); for (Motte d : MOTTES) if (motte(d, t, 0, haut(e, d.x(), d.z()), 0, m)) terre(e, w, m, sol(e, d.x(), d.z()), 0, 0, 0, 0); }
	private static void vis(Toile w, Matrix4f b, float ff, float k) {
		float[] em = {.35f, .17f, .03f}; cyl(w, M.AIRAIN, b, .13f, .13f, 4.2f, 10, 2.5f, LAITON, em); for (int i = 0; i < 14; i++) boite(w, M.VOXEL, new Matrix4f(b).translate(0, .7f + i * .28f, 0).rotateY(i * .8f).scale(.34f, .05f, .07f), BOIS[0], BOIS[1], BOIS[2], EB[0], EB[1], EB[2]);
		cyl(w, M.AIRAIN, b, .62f, .5f, .3f, 16, .28f, LAITON, c(.35f + .5f * ff, .17f + .25f * ff, .03f)); cyl(w, M.VOXEL, b, .66f, .66f, .08f, 16, .44f, BOIS, EB); rouage(w, new Matrix4f(b).translate(0, .14f, 0).rotateX(PI / 2), 16, .032f, .3f, .1f, 0, .4f + .8f * ff, 1);
	}
	/** Un enchantement ordinaire : un seul coup de presse, et l'objet revient. */
	private static void bref(Etat e, Toile w, float t) {
		if (t > BREF) return; float f = ex(t, COUP, 5), h = YI + 1.5f, y = t < COUP ? coup(t - COUP, h, .2f) + 2.4f * (1 - out(t / .35f)) : coup(t - COUP, h, 0) + 3 * S(COUP + .2f, COUP + .65f, t), v = S(.95f, 1.4f, t);
		float o = w.op; w.op = S(0, .15f, t) * (1 - S(1, 1.25f, t)); if (w.op > .02f) { float q = w.op; vis(w, new Matrix4f().translate(0, y - .07f, 0).rotateY(-y * 2.2f).scale(.8f, 1, .8f), f, 1); w.op = q; } w.op = o;
		objet(e, w, L(.95f, YI - .17f, S(0, .3f, t)) + .35f * S(.75f, 1, t), S(.75f, 1, t), v, .6f * f, S(-.1f, .12f, t));
		float a = t - COUP; if (a > 0) { bande(w, 0, YI + .12f + .5f * S(.3f, .9f, a), out(a / .25f), a * 1.2f, 1 - S(.4f, .95f, a)); if (a < .7f) choc(e, w, 0, 0, a * 7, 1, .78f, .45f, .7f * (1 - a / .7f)); halo(w, 0, YI + .2f, 0, 2.6f * f, 1, .7f, .31f, .7f * f); for (int i = 0; i < 40; i++) eclatBref(w, ETINCELLES[i], a); nappe(e, w, 0, 0, 5, 1, .7f, .31f, .4f * f); }
	}
	private static void eclatBref(Toile w, Eclat p, float a) { etincelles(w, new Eclat[] {p}, a + TS[0], 0, 0, 0, 1, .92f, .6f, 1, .5f, .1f, .05f); }
}
