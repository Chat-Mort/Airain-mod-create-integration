package fr.chatmort.airain.effets.scene;

import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * 2.0 : la toile où une scène (Jugement…) dépose ses faces, rangées par matière. Aucune dépendance au jeu : la même scène
 * peut être dessinée en jeu (SceneClient) ou relue hors du jeu pour la comparer à l'aperçu (outils/scene).
 * Une face = 4 sommets de 9 nombres : x, y, z, u, v, rouge, vert, bleu, opacité.
 */
public final class Toile {
	/** Matières, dans l'ordre où on les dessine : les solides, les tracés au sol, puis les lumières. */
	public enum M {
		VOXEL, AIRAIN, PIERRE, GARDE_CAPITAINE, GARDE_ECHO, BANNIERE_IMPERIALE, BANNIERE_ARCANE, AILE_H, AILE_B, PAPILLON, BAROMETRE, PETALE, BLOC,                                                                    // solides
		VOXEL_T, AIRAIN_T, PIERRE_T, ETOFFE, PARCHEMIN, MONNAIE, PRESSION, PLASMA,                                          // les mêmes quand elles s'effacent, les âmes d'Elias et d'Ada, le soleil d'airain
		RAYONS, LUEUR, NUAGES, SOLEIL,                                                      // derrière tout le reste : le soleil de l'Iai
		EAU, ECLIPSE, LUNE_ARCANE, SOCLE_ARCANE,                                                        // l'eau noire et l'éclipse de l'Iai de l'Écho
		FISSURES_NOIRES, FISSURES_OR, CADRAN_SOL, CADRAN_CIEL, ANNEAU,              // tracés qui couvrent un peu le décor
		MAGIE_GRAND, MAGIE_ETOILE, MAGIE_COEUR, MAGIE_PETITS, LUNE,                 // les cercles de magie de l'Écho
		OMBRE, CLOCHE, FUMEE,
		CADRAN_ECLAT, PLAN_VILLE, ROSACE, OMBRELLE, HALO, COLONNE,                                                // lumières qui s'ajoutent
		CLOCHE_ECLAT, AILE_H_ECLAT, AILE_B_ECLAT, DOME, NAPPE, RUNES, AMES, ANNEAU_B, MUR_B, MUR_SEUIL, MUR_ETAGE, MUR_CRETE, CADRAN8, CADRAN5, CHIFFRES, ENCRE, LUNE_CRATERES, HALO_B, CADRAN_SONAR, LETTRES, LUM,                    // les mêmes en blanc, à teinter
		SPECTRE,                                                                    // les créatures vues à travers les murs (sonar)
		FOND, IRIS, PUPILLE,                                                        // l'œil de l'Onde, devant ses propres lumières
		NOIR                                                                        // le disque de l'éclipse, devant tout
	}

	/** Opacité des solides qui apparaissent ou s'effacent (1 = pleins). */
	public float op = 1;
	public final float[][] d = new float[M.values().length][];
	public final int[] n = new int[M.values().length];
	/** L'œil, dans le repère de la scène, et ses axes (droite, haut) pour les halos. */
	public final Vector3f oeil = new Vector3f(), droite = new Vector3f(1, 0, 0), haut = new Vector3f(0, 1, 0);

	public Toile() { for (int i = 0; i < d.length; i++) d[i] = new float[9 * 256]; }
	public void vider() { op = 1; java.util.Arrays.fill(n, 0); }

	public void s(M m, float x, float y, float z, float u, float v, float r, float g, float b, float a) {
		if (op < .996f && m.ordinal() <= 1) { if (op < .02f) return; m = m == M.VOXEL ? M.VOXEL_T : M.AIRAIN_T; a *= op; }
		int i = m.ordinal(), o = n[i];
		if (o + 9 > d[i].length) d[i] = java.util.Arrays.copyOf(d[i], d[i].length * 2);
		float[] t = d[i];
		t[o] = x; t[o + 1] = y; t[o + 2] = z; t[o + 3] = u; t[o + 4] = v; t[o + 5] = r; t[o + 6] = g; t[o + 7] = b; t[o + 8] = a;
		n[i] = o + 9;
	}

	/** Image ronde tournée vers l'œil, de la couleur voulue. */
	public void image(M m, float x, float y, float z, float lx, float ly, float r, float g, float b, float a) {
		if (a <= .004f || lx <= 0) return;
		for (int i = 0; i < 4; i++) {
			float p = (i == 0 || i == 3 ? -.5f : .5f) * lx, q = (i < 2 ? -.5f : .5f) * ly;
			s(m, x + droite.x * p + haut.x * q, y + droite.y * p + haut.y * q, z + droite.z * p + haut.z * q, p > 0 ? 1 : 0, q > 0 ? 0 : 1, r, g, b, Math.min(1, a));
		}
	}

	/** Halo rond, toujours tourné vers l'œil. */
	public void halo(float x, float y, float z, float taille, float a) {
		if (a <= .004f || taille <= 0) return;
		float k = taille / 2;
		for (int i = 0; i < 4; i++) {
			float p = i == 0 || i == 3 ? -k : k, q = i < 2 ? -k : k;
			s(M.HALO, x + droite.x * p + haut.x * q, y + droite.y * p + haut.y * q, z + droite.z * p + haut.z * q, p > 0 ? 1 : 0, q > 0 ? 0 : 1, 1, 1, 1, Math.min(1, a));
		}
	}

	private final Vector3f d1 = new Vector3f(), d2 = new Vector3f(), d3 = new Vector3f();
	/** Ruban de lumière de a à b, tourné vers l'œil ; de près il s'amincit pour ne jamais boucher la vue. Couleurs déjà dosées. */
	public void ruban(Vector3f a, Vector3f b, float w0, float w1, float r0, float g0, float b0, float r1, float g1, float b1) {
		b.sub(a, d1); oeil.sub(a, d2); d1.cross(d2, d3);
		if (d3.lengthSquared() < 1e-9f) return;
		d3.normalize();
		float k = Math.min(1, Math.max(.12f, d2.length() / 6)); w0 *= k; w1 *= k;
		s(M.LUM, a.x - d3.x * w0, a.y - d3.y * w0, a.z - d3.z * w0, 0, 0, Math.min(1, r0), Math.min(1, g0), Math.min(1, b0), 1);
		s(M.LUM, a.x + d3.x * w0, a.y + d3.y * w0, a.z + d3.z * w0, 0, 0, Math.min(1, r0), Math.min(1, g0), Math.min(1, b0), 1);
		s(M.LUM, b.x + d3.x * w1, b.y + d3.y * w1, b.z + d3.z * w1, 0, 0, Math.min(1, r1), Math.min(1, g1), Math.min(1, b1), 1);
		s(M.LUM, b.x - d3.x * w1, b.y - d3.y * w1, b.z - d3.z * w1, 0, 0, Math.min(1, r1), Math.min(1, g1), Math.min(1, b1), 1);
	}

	/** Coins d'un cube de côté 1, face par face (est, ouest, haut, bas, sud, nord), avec leurs coordonnées de texture. */
	private static final float[][] FACES = {
		{.5f, -.5f, .5f, 0, 1, .5f, -.5f, -.5f, 1, 1, .5f, .5f, -.5f, 1, 0, .5f, .5f, .5f, 0, 0}, {-.5f, -.5f, -.5f, 0, 1, -.5f, -.5f, .5f, 1, 1, -.5f, .5f, .5f, 1, 0, -.5f, .5f, -.5f, 0, 0},
		{-.5f, .5f, .5f, 0, 1, .5f, .5f, .5f, 1, 1, .5f, .5f, -.5f, 1, 0, -.5f, .5f, -.5f, 0, 0}, {-.5f, -.5f, -.5f, 0, 1, .5f, -.5f, -.5f, 1, 1, .5f, -.5f, .5f, 1, 0, -.5f, -.5f, .5f, 0, 0},
		{-.5f, -.5f, .5f, 0, 1, .5f, -.5f, .5f, 1, 1, .5f, .5f, .5f, 1, 0, -.5f, .5f, .5f, 0, 0}, {.5f, -.5f, -.5f, 0, 1, -.5f, -.5f, -.5f, 1, 1, -.5f, .5f, -.5f, 1, 0, .5f, .5f, -.5f, 0, 0}};
	private final Vector3f[] coin = {new Vector3f(), new Vector3f(), new Vector3f(), new Vector3f()};
	private final Vector3f e1 = new Vector3f(), e2 = new Vector3f(), nr = new Vector3f();

	/** Remplit la couleur (r, g, b, a) d'une face, d'après son numéro et sa normale. */
	public interface Teinte { void face(int face, Vector3f normale, float[] rgba); }
	private final float[] c = new float[4];

	/** Un cube transformé par « t ». dos = seulement les faces cachées (pour un contour lumineux) ; uv = {côté, dessus} en {u0, v0, u1, v1}, ou null. */
	public void cube(M m, Matrix4f t, boolean dos, float[][] uv, Teinte teinte) {
		for (int f = 0; f < 6; f++) {
			float[] q = FACES[f];
			for (int i = 0; i < 4; i++) t.transformPosition(q[i * 5], q[i * 5 + 1], q[i * 5 + 2], coin[i]);
			coin[1].sub(coin[0], e1); coin[3].sub(coin[0], e2); e1.cross(e2, nr);
			if (nr.lengthSquared() < 1e-14f) continue;
			nr.normalize();
			oeil.sub(coin[0], e1);
			if (e1.dot(nr) > 0 == dos) continue;
			teinte.face(f, nr, c);
			float[] w = uv == null ? null : uv[f == 2 ? 1 : 0];
			for (int i = 0; i < 4; i++) s(m, coin[i].x, coin[i].y, coin[i].z, w == null ? 0 : w[0] + (w[2] - w[0]) * q[i * 5 + 3], w == null ? 0 : w[1] + (w[3] - w[1]) * q[i * 5 + 4], c[0], c[1], c[2], c[3]);
		}
	}
}
