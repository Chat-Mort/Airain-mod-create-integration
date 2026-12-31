import fr.chatmort.airain.effets.scene.*;
import java.io.*; import java.nio.*; import java.nio.file.*; import javax.imageio.ImageIO;
/** Écrit les faces de la scène du Jugement à des instants donnés, pour les dessiner hors du jeu et les comparer à l'aperçu.
 *  Usage : Vider <assets/airain> <sortie> <fichier des caméras : t oeil(3) droite(3) haut(3) moi> */
public class Vider {
	static float[] roue(Path p) throws IOException { ByteBuffer b = ByteBuffer.wrap(Files.readAllBytes(p)); float[] f = new float[b.capacity() / 4]; b.asFloatBuffer().get(f); return f; }
	public static void main(String[] a) throws Exception {
		Path A = Path.of(a[0]); var im = ImageIO.read(A.resolve("textures/item/imperial_sword.png").toFile()); int n = im.getWidth();
		var e = new SceneJugement.Etat(); e.epee = new SceneJugement.Voxels(n, im.getRGB(0, 0, n, n, null, 0, n)); e.grande = roue(A.resolve("scene/grande_roue.bin")); e.petite = roue(A.resolve("scene/petite_roue.bin"));
		e.voisins = new org.joml.Vector3f[] {new org.joml.Vector3f(-4.6f, 0, -2.2f), new org.joml.Vector3f(4.2f, 0, -3)}; e.bloc = new float[][] {{0, 0, .5f, 1}, {.5f, 0, 1, 1}};
		Toile w = new Toile(); int k = 0;
		for (String l : Files.readAllLines(Path.of(a[2]))) { String[] s = l.trim().split("\\s+"); float[] v = new float[s.length]; for (int i = 0; i < v.length; i++) v[i] = Float.parseFloat(s[i]);
			w.vider(); e.t = v[0]; w.oeil.set(v[1], v[2], v[3]); w.droite.set(v[4], v[5], v[6]); w.haut.set(v[7], v[8], v[9]); e.moi = v[10] > 0;
			long d = System.nanoTime(); SceneJugement.dessiner(e, w); long f = System.nanoTime() - d; int q = 0; for (int x : w.n) q += x / 36;
			System.out.printf("t=%.2f faces=%d %.2f ms%n", e.t, q, f / 1e6);
			for (Toile.M m : Toile.M.values()) { ByteBuffer b = ByteBuffer.allocate(w.n[m.ordinal()] * 4).order(ByteOrder.LITTLE_ENDIAN); b.asFloatBuffer().put(w.d[m.ordinal()], 0, w.n[m.ordinal()]); Files.write(Path.of(a[1], k + "_" + m + ".bin"), b.array()); }
			k++; }
	}
}
