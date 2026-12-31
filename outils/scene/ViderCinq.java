import fr.chatmort.airain.effets.scene.*;
import java.io.*; import java.nio.*; import java.nio.file.*; import javax.imageio.ImageIO; import org.joml.*;
/** Écrit les faces d'un des cinq pouvoirs à des instants donnés, pour les comparer à l'aperçu hors du jeu.
 *  Usage : ViderCinq <assets/airain> <sortie> <genre> <arme> <echo> <force> <lanceur z> <ennemis x,z;x,z> <caméras : t oeil droite haut moi matrice(16) lg base> */
public class ViderCinq {
	public static void main(String[] a) throws Exception {
		var im = ImageIO.read(Path.of(a[0], "textures/item/" + a[3] + ".png").toFile()); int n = im.getWidth();
		var e = new SceneJugement.Etat(); e.epee = new SceneJugement.Voxels(n, im.getRGB(0, 0, n, n, null, 0, n)); e.bloc = new float[][] {{0, 0, .5f, 1}, {.5f, 0, 1, 1}};
		e.echo = a[4].equals("1"); e.force = Float.parseFloat(a[5]); e.lanceur.set(0, 0, Float.parseFloat(a[6])); e.decalX = e.decalZ = 0;
		String[] v = a[7].split(";"); e.voisins = new Vector3f[v.length]; for (int i = 0; i < v.length; i++) { String[] q = v[i].split(","); e.voisins[i] = new Vector3f(Float.parseFloat(q[0]), 0, Float.parseFloat(q[1])); }
		Toile w = new Toile(); w.echo = e.echo; int k = 0; Scene sc = Scene.TOUTES[Integer.parseInt(a[2])];
		for (String l : Files.readAllLines(Path.of(a[8]))) { String[] s = l.trim().split("\\s+"); float[] f = new float[s.length]; for (int i = 0; i < f.length; i++) f[i] = Float.parseFloat(s[i]);
			w.vider(); e.t = f[0]; w.oeil.set(f[1], f[2], f[3]); w.droite.set(f[4], f[5], f[6]); w.haut.set(f[7], f[8], f[9]); e.moi = f[10] > 0;
			e.arme = new Matrix4f().set(java.util.Arrays.copyOfRange(f, 11, 27)); e.pointe = e.moi ? null : e.arme.transformPosition(0, (.98f - f[28]) * f[27], 0, new Vector3f());
			long d = 0; for (int r = 0; r < 15; r++) { w.vider(); d = System.nanoTime(); sc.dessiner(e, w); d = System.nanoTime() - d; } int q = 0; for (int x : w.n) q += x / 36;
			System.out.printf("t=%.2f faces=%d %.2f ms%n", e.t, q, d / 1e6);
			for (Toile.M m : Toile.M.values()) { ByteBuffer b = ByteBuffer.allocate(w.n[m.ordinal()] * 4).order(ByteOrder.LITTLE_ENDIAN); b.asFloatBuffer().put(w.d[m.ordinal()], 0, w.n[m.ordinal()]); Files.write(Path.of(a[1], k + "_" + m + ".bin"), b.array()); }
			k++; }
	}
}
