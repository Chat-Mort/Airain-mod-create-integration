package fr.chatmort.airain.effets.scene;

import static fr.chatmort.airain.effets.scene.Pinceau.*;
import static fr.chatmort.airain.effets.scene.SceneGardien.*;
import static fr.chatmort.airain.effets.scene.SceneJugement.*;

import org.joml.Matrix4f;
import org.joml.Vector3f;

import fr.chatmort.airain.effets.scene.Toile.M;

/** 2.0 : le Cœur d'airain en relief (aperçu validé par Liam le 2 janvier 2027) : deux culots, quatre tiges, un tube de verre et le feu dedans. Servi à la scène du premier battement et à l'objet lui-même. */
public final class Coeur {
	private Coeur() {}
	public static final int VIF = 0, ETEINT = 1, BRISE = 2;
	private static final float[][][] CLAIR = {{teinte(0xdcae50), teinte(0xe0b256), teinte(0xd8a94b)}, {teinte(0x86734d), teinte(0x827049), teinte(0x8b7751)}, {teinte(0xa98a50), teinte(0xa4854b), teinte(0xae8f55)}},
		FONCE = {{teinte(0xa8762c), teinte(0xa27029), teinte(0xad7b31)}, {teinte(0x584b39), teinte(0x544736), teinte(0x5c4f3c)}, {teinte(0x6b5436), teinte(0x665033), teinte(0x70583a)}};
	private static final float[][] ROUGE = {teinte(0xe0392f), teinte(0x7c4650), teinte(0x9c3f3f)}, VERRE = {teinte(0xffc23e), teinte(0x8f8a5c), teinte(0xc9a94e)}, NOYAU = {teinte(0xfff3b0), teinte(0xa5a070), teinte(0xd8cf7c)};
	/** Les éclats de verre du Cœur brisé : côtés, place, angles. */
	private static final float[][] ECLATS = new float[9][];
	static { var R = new java.util.Random(11); for (int i = 0; i < 9; i++) ECLATS[i] = new float[] {.5f + R.nextFloat() * 1.2f, .6f + R.nextFloat() * 1.6f, .4f, (R.nextFloat() - .5f) * 7, (R.nextFloat() - .5f) * 5, (R.nextFloat() - .5f) * 7, R.nextFloat() * 3, R.nextFloat() * 3, R.nextFloat() * 3}; }

	/** Où en est le montage : hauteur de chaque pièce au-dessus de sa place (NaN : pas encore là). */
	static final class Montage { float bas, haut, verre; final float[] tige = new float[4], vis = new float[4]; boolean roue = true, feu = true; }

	/** Deux coups, une pause. */
	public static float pouls(float t) { float u = t % 1.25f; return exp(-u * 7) + .75f * (u > .27f ? exp(-(u - .27f) * 6) : 0); }

	/** m : centre du Cœur, 1 = un bloc ; k : force du battement ; al : le feu est pris (0 à 1). */
	public static void dessiner(Toile w, Matrix4f m, int etat, float t, float k, float al, Montage mo) {
		if (mo == null) mo = new Montage(); boolean vif = etat == VIF; if (!vif) { k = 0; al = 0; }
		Matrix4f p = new Matrix4f(m).scale(1 / 16f), q = new Matrix4f();
		float[] e = vif ? c(.07f + .3f * k * al, .045f + .17f * k * al, .01f) : ZERO;
		if (!Float.isNaN(mo.bas)) culot(w, q.set(p).translate(0, mo.bas * 16, 0), -1, etat, e);
		if (!Float.isNaN(mo.haut)) { q.set(p).translate(0, mo.haut * 16, 0); if (etat == BRISE) q.translate(.5f, -.3f, 0).rotateZ(.16f); culot(w, q, 1, etat, e); }
		for (int i = 0; i < 4; i++) { if (Float.isNaN(mo.tige[i])) continue; float x = (i % 2 == 1 ? 1 : -1) * 3.7f, z = (i > 1 ? 1 : -1) * 3.7f; q.set(p).translate(0, mo.tige[i] * 16, 0).rotateY(mo.vis[i]);
			grain(w, q, 1, 10.4f, 1, x, 0, z, CLAIR[etat], e); grain(w, q, 1.5f, 1, 1.5f, x, 2.6f, z, FONCE[etat], e); grain(w, q, 1.5f, 1, 1.5f, x, -2.6f, z, FONCE[etat], e); }
		if (mo.roue) { float ch = vif ? .5f + .5f * k * al : 0; roue(w, q.set(m).translate(0, .0375f, 0).rotateX(PI / 2).rotateZ(t * .8f), 12, .0335f, .29f, .075f, 0, 0, 12, false, vif ? .3f + .6f * ch : .02f, vif ? .15f + .27f * ch : .015f, vif ? .03f + .06f * ch : .01f, null); }
		// le feu
		if (mo.feu) { float f = L(.25f, 1, al); float[] n = vif ? c(f, f * L(.62f, .97f, cl(al * .7f + .3f * k)), f * L(.18f, .74f, cl(al * .55f + .45f * k))) : NOYAU[etat]; float[] z = vif ? null : c(.05f, .05f, .03f);
			if (etat == BRISE) feu(w, p, 1.6f, 3, 1.6f, 0, -3.4f, 0, n, z);
			else { feu(w, p, 1.5f, 9.6f, 1.5f, 0, 0, 0, n, z); q.set(p).rotateY(t * 1.1f).scale(1 + .38f * k); feu(w, q, 3.4f, 3.4f, 3.4f, 0, 0, 0, n, z); for (int s = -1; s < 2; s += 2) feu(w, q, 2.3f, 1.1f, 2.3f, 0, 3.4f * s, 0, n, z); } }
		// le verre, par-dessus
		if (!Float.isNaN(mo.verre)) { float o = vif ? .32f + .18f * k : .45f; float[] v = VERRE[etat], l = vif ? c(.45f * al * (.55f + .9f * k), .24f * al * (.5f + .8f * k), .02f) : ZERO; q.set(p).translate(0, mo.verre * 16, 0);
			if (etat == BRISE) { verre(w, q, 6, 3.6f, 4.4f, 0, -3.2f, 0, v, l, o); verre(w, q, 4.4f, 2.6f, 6, .3f, -3.6f, 0, v, l, o); verre(w, q, 5, 2.6f, 4.2f, .4f, 3.8f, .2f, v, l, o);
				for (float[] s : ECLATS) { Matrix4f r = new Matrix4f(q).translate(s[3], s[4] + .25f * sin(t * 1.5f + s[3] * 3), s[5]).rotateXYZ(s[6], s[7] + t * .4f, s[8]); verre(w, r, s[0], s[1], s[2], 0, 0, 0, v, l, .7f); } }
			else { verre(w, q, 6.4f, 10.2f, 4.6f, 0, 0, 0, v, l, o); verre(w, q, 4.6f, 10.2f, 6.4f, 0, 0, 0, v, l, o); } }
		if (vif && al > .01f) { Vector3f h = m.transformPosition(0, 0, 0, new Vector3f()); float s = m.transformDirection(0, 1, 0, new Vector3f()).length(); float a = 1.9f + 1.5f * k; w.image(M.HALO_B, h.x, h.y, h.z, a * s, a * s, 1, .6f, .165f, al * (.2f + .5f * k)); w.image(M.HALO_B, h.x, h.y, h.z, .8f * s, .8f * s, 1, .6f, .165f, al * (.35f + .6f * k)); }
	}
	private static void culot(Toile w, Matrix4f q, int s, int etat, float[] e) {
		float[][] c = CLAIR[etat], f = FONCE[etat]; grain(w, q, 10, 2.4f, 7, 0, s * 7.2f, 0, c, e); grain(w, q, 7, 2.4f, 10, 0, s * 7.2f, 0, c, e); grain(w, q, 8.8f, 2.2f, 8.8f, 0, s * 7.2f, 0, c, e);
		grain(w, q, 7.6f, 1, 7.6f, 0, s * 5.6f, 0, f, e); grain(w, q, 6.4f, 1, 6.4f, 0, s * 8.9f, 0, f, e); grain(w, q, 3.2f, .9f, 3.2f, 0, s * 9.7f, 0, c, e); grain(w, q, 10.3f, .5f, 7.3f, 0, s * 7.2f, 0, f, e); grain(w, q, 7.3f, .5f, 10.3f, 0, s * 7.2f, 0, f, e);
		float[] r = ROUGE[etat], l = etat == VIF ? c(.3f, .04f, .03f) : ZERO; for (int i = 0; i < 4; i++) { float x = i == 0 ? 1 : i == 1 ? -1 : 0, z = i == 2 ? 1 : i == 3 ? -1 : 0; bloc(w, M.VOXEL, q, x != 0 ? .9f : 2, 2, z != 0 ? .9f : 2, x * 5.2f, s * 7.2f, z * 5.2f, r, l); }
		for (int i = 0; i < 4; i++) grain(w, q, 1.2f, 1.2f, 1.2f, (i % 2 == 0 ? 1 : -1) * 4.1f, s * 5.9f, (i < 2 ? 1 : -1) * 4.1f, f, e);
	}
	private static void feu(Toile w, Matrix4f p, float l, float h, float d, float x, float y, float z, float[] n, float[] ombre) { Matrix4f b = en(p, x, y, z, l, h, d); if (ombre == null) lueur(w, M.VOXEL, b, false, Math.min(1, n[0]), Math.min(1, n[1]), Math.min(1, n[2]), 1); else boite(w, M.VOXEL, b, n[0], n[1], n[2], ombre[0], ombre[1], ombre[2]); }
	private static void verre(Toile w, Matrix4f p, float l, float h, float d, float x, float y, float z, float[] v, float[] e, float o) { float s = w.op; w.op = s * o; bloc(w, M.VOXEL, p, l, h, d, x, y, z, v, e); w.op = s; }

	private static final Vector3f O = new Vector3f(), A = new Vector3f(), B = new Vector3f(), N = new Vector3f(), P = new Vector3f();
	/** Une boîte d'airain peinte pixel par pixel dans trois tons, comme une texture du jeu ; mesures en pixels. */
	static void grain(Toile w, Matrix4f t, float l, float h, float p, float x, float y, float z, float[][] tons, float[] e) {
		float[] d = {l / 2, h / 2, p / 2}, o = {x, y, z};
		for (int f = 0; f < 6; f++) { int a = f / 2, b = (a + 1) % 3, g = (a + 2) % 3; float s = f % 2 == 0 ? 1 : -1; N.set(a == 0 ? s : 0, a == 1 ? s : 0, a == 2 ? s : 0);
			float[] q = {o[0], o[1], o[2]}; q[a] += s * d[a]; q[b] -= d[b]; q[g] -= d[g]; t.transformPosition(q[0], q[1], q[2], O); t.transformDirection(N).normalize(); if (w.oeil.sub(O, P).dot(N) <= 0) continue;
			int nb = Math.max(1, Math.round(d[b] * 2)), ng = Math.max(1, Math.round(d[g] * 2)); float[] v = new float[3]; v[b] = d[b] * 2 / nb; t.transformDirection(v[0], v[1], v[2], A); v[b] = 0; v[g] = d[g] * 2 / ng; t.transformDirection(v[0], v[1], v[2], B);
			float r0 = lumiere(N, 0), r1 = lumiere(N, 1), r2 = lumiere(N, 2);
			for (int i = 0; i < nb; i++) for (int j = 0; j < ng; j++) { float[] c = tons[(int) (hs(i * 7.1f + j * 13.7f + f * 3.3f + l * 5 + y) * 2.999f)]; float r = Math.min(1, c[0] * r0 + e[0]), v1 = Math.min(1, c[1] * r1 + e[1]), b1 = Math.min(1, c[2] * r2 + e[2]);
				for (int k = 0; k < 4; k++) { int u = i + (k == 1 || k == 2 ? 1 : 0), n = j + (k > 1 ? 1 : 0); w.s(M.VOXEL, O.x + A.x * u + B.x * n, O.y + A.y * u + B.y * n, O.z + A.z * u + B.z * n, 0, 0, r, v1, b1, 1); } } }
	}
}
