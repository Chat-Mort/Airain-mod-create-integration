package fr.chatmort.airain.effets;

import java.util.Map;
import java.util.WeakHashMap;

/**
 * 2.0 (client) : mouvements amortis pour tout ce qui suit une valeur (aiguilles, manettes, voyants).
 * Une aiguille ne saute plus d'une valeur à l'autre : elle y va, dépasse un peu et se pose, comme un vrai cadran.
 * Calculé à chaque image (indépendant des ticks), rangé par bloc (oublié quand le bloc disparaît).
 */
public final class Ressort {
	private Ressort() {}
	private static final int MAX = 8;
	private static final Map<Object, double[]> ETATS = new WeakHashMap<>();

	private static double[] etat(Object cle, int i, float depart) {
		double[] s = ETATS.computeIfAbsent(cle, k -> new double[MAX * 3]);
		if (s[i * 3 + 2] == 0) { s[i * 3] = depart; s[i * 3 + 1] = 0; s[i * 3 + 2] = System.nanoTime(); }
		return s;
	}

	private static double pas(double[] s, int i) {
		long t = System.nanoTime();
		double dt = Math.min(0.1, (t - s[i * 3 + 2]) / 1e9);
		s[i * 3 + 2] = t;
		return dt;
	}

	/** Ressort amorti (raideur, amortissement) : un léger dépassement puis la valeur se pose. */
	public static float suivre(Object cle, int i, float cible, float raideur, float amort) {
		double[] s = etat(cle, i, cible);
		double dt = pas(s, i);
		int n = Math.max(1, (int) Math.ceil(dt * 240));
		double h = dt / n;
		for (int k = 0; k < n; k++) {
			double a = raideur * (cible - s[i * 3]) - amort * s[i * 3 + 1];
			s[i * 3 + 1] += a * h;
			s[i * 3] += s[i * 3 + 1] * h;
		}
		return (float) s[i * 3];
	}

	/** Aiguille de cadran : vive, avec un petit rebond. */
	public static float aiguille(Object cle, int i, float cible) { return suivre(cle, i, cible, 70f, 7.5f); }

	/** Manette ou pièce qui glisse : rapide, sans rebond marqué. */
	public static float glisse(Object cle, int i, float cible) { return suivre(cle, i, cible, 160f, 22f); }

	/** Fondu exponentiel (lumières) : « vitesse » en fraction par seconde. */
	public static float fondu(Object cle, int i, float cible, float vitesse) {
		double[] s = etat(cle, i, cible);
		double dt = pas(s, i);
		s[i * 3] += (cible - s[i * 3]) * (1 - Math.exp(-vitesse * dt));
		return (float) s[i * 3];
	}
}
