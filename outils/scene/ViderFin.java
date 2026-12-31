import fr.chatmort.airain.effets.scene.*;
import java.nio.*; import java.nio.file.*; import javax.imageio.ImageIO;
/** Écrit les faces d'une des deux fins (genre 8 ou 9) à des instants donnés, pour les comparer à l'aperçu hors du jeu.
 *  Usage : ViderFin <assets> <sortie> <genre> <lanceur z> <caméras : t oeil droite haut moi> */
public class ViderFin {
	static SceneJugement.Voxels lire(String a, String id) { try { String[] q = id.split(":"); var im = ImageIO.read(Path.of(a, q[0], "textures/item", q[1] + ".png").toFile()); int n = im.getWidth(); return new SceneJugement.Voxels(n, im.getRGB(0, 0, n, n, null, 0, n)); } catch (Exception x) { throw new RuntimeException(id, x); } }
	public static void main(String[] a) throws Exception {
		var e = new SceneJugement.Etat(); e.lanceur.set(0, 0, Float.parseFloat(a[3])); var m = new java.util.HashMap<String, SceneJugement.Voxels>(); e.objet = s -> m.computeIfAbsent(s, k -> lire(a[0], k));
		Toile w = new Toile(); int k = 0; Scene sc = Scene.TOUTES[Integer.parseInt(a[2])];
		for (String l : Files.readAllLines(Path.of(a[4]))) { String[] s = l.trim().split("\\s+"); float[] f = new float[s.length]; for (int i = 0; i < f.length; i++) f[i] = Float.parseFloat(s[i]);
			e.t = f[0]; w.oeil.set(f[1], f[2], f[3]); w.droite.set(f[4], f[5], f[6]); w.haut.set(f[7], f[8], f[9]); e.moi = f[10] > 0;
			long d = 0; for (int r = 0; r < 12; r++) { w.vider(); d = System.nanoTime(); sc.dessiner(e, w); d = System.nanoTime() - d; } int q = 0; for (int x : w.n) q += x / 36;
			System.out.printf("t=%.2f faces=%d %.2f ms%n", e.t, q, d / 1e6);
			for (Toile.M x : Toile.M.values()) { ByteBuffer b = ByteBuffer.allocate(w.n[x.ordinal()] * 4).order(ByteOrder.LITTLE_ENDIAN); b.asFloatBuffer().put(w.d[x.ordinal()], 0, w.n[x.ordinal()]); Files.write(Path.of(a[1], k + "_" + x + ".bin"), b.array()); }
			k++; }
	}
}
