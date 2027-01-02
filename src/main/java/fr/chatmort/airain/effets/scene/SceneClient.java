package fr.chatmort.airain.effets.scene;

import java.io.DataInputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.joml.Matrix4f;
import org.joml.Vector3f;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import fr.chatmort.airain.effets.scene.Toile.M;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.event.RenderLivingEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import net.neoforged.neoforge.client.model.data.ModelData;

/** 2.0 : joue les grandes scènes chez chaque joueur : suit la cible, lit le terrain autour d'elle et envoie les faces au jeu. */
public final class SceneClient {
	private SceneClient() {}

	private static final int R = 21;                                          // demi-largeur du sol lu autour de la scène
	private static final float RIEN = Float.NaN, INCONNU = -999;

	private static final class EnCours {
		final int genre, id, lanceur, cible, debut;
		final Scene scene;
		final SceneJugement.Etat e = new SceneJugement.Etat();
		double x, y, z;                                                    // l'origine de la scène, au sol
		float tour;                                                        // rotation de la scène autour de la verticale (radians)
		float ech = 1, cap, devX, devY; boolean mene;                      // trône et solium : taille de la scène ; vers où elle ramène la vue
		float vueY, vueX;                                                  // ce dont la vue du joueur a déjà tourné
		boolean vide;                                                      // choix final : le décor disparaît autour du joueur
		int vuLe, finLe, bordLe; float angle, angleAvant;                  // assaut : la balise en alerte, et l'angle de son phare
		boolean pose;                                                      // la place définitive est arrivée du serveur
		int[] voisins = {};
		Vec3[] lieux = {};
		BlockPos base = null;
		final int large, cote;                                             // avant-poste et relais : la scène couvre toute la zone
		final float[] sol;
		final SceneJugement.Terre[] terres;
		EnCours(ScenePaquet m) { this(m, horloge); }
		boolean meme(EnCours q) { return x == q.x && z == q.z && Math.abs(y - q.y) < .1; }
		EnCours(ScenePaquet m, int depuis) { genre = m.genre(); large = balisage(genre) ? 46 : R; cote = 2 * large + 1; sol = new float[cote * cote]; terres = new SceneJugement.Terre[cote * cote]; scene = Scene.TOUTES[genre]; id = m.id(); lanceur = m.lanceur(); cible = m.cible(); debut = depuis; x = m.x(); y = m.y(); z = m.z(); e.force = m.force(); e.pente = m.pente(); }
		float rythme = 1;                                                  // sceptres : délai choisi par le serveur (1 = comme l'aperçu)
		Vec3[] de = {}, vers = {}; float[] corps = {};                     // sceptres : départ et arrivée des gardiens, et où regarde leur corps
		int idBete; Entity bete; BlockPos reso;                             // Chœur des Égarés : la vraie bête (gardée même après sa mort), et le résonateur
		int arme; boolean repondu;                                         // table : l'objet enchanté ; sonar : l'onde est partie
		float t(float pt) { return scene.temps((horloge - debut + pt) / 20f, rythme); }
	}
	private static final List<EnCours> SCENES = new ArrayList<>();
	private static final Toile TOILE = new Toile();
	private static int horloge;                                            // ticks du client, arrêtés en pause
	private static ClientLevel monde;

	public static void recevoir(ScenePaquet m) {
		var mc = Minecraft.getInstance();
		if (mc.level == null) return;
		if (mc.level != monde) oublier(mc.level);                              // on vient de changer de monde (rappel au trône) : la scène qui arrive est pour le nouveau
		if (m.genre() < 0 || m.genre() >= Scene.TOUTES.length) return;
		if (m.genre() > Scene.CIEL && m.genre() != Scene.REPARATION) { derniers(mc.level, m); return; }
		if (m.genre() == Scene.CIEL) { EnCours s = new EnCours(m); s.pose = true; s.tour = -m.cap() * Mth.DEG_TO_RAD; s.e.pente = m.pente(); sol(s, mc.level, new BlockPos(Mth.floor(s.x), Mth.floor(s.y - .05), Mth.floor(s.z))); SCENES.removeIf(q -> q.genre == s.genre && q.meme(s)); SCENES.add(s); return; }
		if (m.genre() >= Scene.LIVRAISON && m.genre() < Scene.BALISE) { retoucher(mc.level, m); return; }
		if (sceptre(m.genre())) { sceptre(mc.level, m); return; }
		if (m.suite() && choeur(m.genre())) { for (EnCours s : SCENES) if (s.id == m.id()) s.idBete = m.cible(); return; }   // la bête vient de naître
		if (m.suite()) {
			for (EnCours s : SCENES) if (s.id == m.id()) {
				if (m.voisins().length > 0) {
					s.voisins = m.voisins(); s.lieux = new Vec3[s.voisins.length]; s.e.tailles = new float[s.voisins.length];
					for (int i = 0; i < s.voisins.length; i++) { Entity n = mc.level.getEntity(s.voisins[i]); s.lieux[i] = n == null ? null : n.position(); s.e.tailles[i] = n == null ? 1.95f : Mth.clamp(n.getBbHeight(), .6f, 4); }
				}
				if (m.genre() == Scene.CANON) s.e.force = m.force();
				if (m.genre() != Scene.JUGEMENT && m.cible() < 0) {            // la place exacte du coup, la même pour tous
					s.pose = true; s.e.force = m.force(); s.e.pente = m.pente(); poser(s, mc.level, new Vec3(m.x(), m.y(), m.z()), m.cap());
				}
			}
			return;
		}
		if (m.genre() >= Scene.ENVOL && m.genre() <= Scene.ATTERRISSAGE_ECHO) { partir(mc.level, m); return; }
		if (SCENES.size() >= 16) { EnCours v = null; for (EnCours q : SCENES) if (q.genre == Scene.CANON || q.genre == Scene.TESLA) { v = q; break; } SCENES.remove(v == null ? SCENES.get(SCENES.get(0).genre == Scene.SIEGE ? 1 : 0) : v); }
		EnCours s = m.genre() == Scene.RETOUR ? new EnCours(m, horloge - Math.round(SceneTrone.TC * 20)) : new EnCours(m);
		if (gardien(m.genre())) { veiller(s, mc.level, m.cap(), m.voisins()); return; }
		if (trone(m.genre())) { introniser(s, mc.level, m); return; }
		if (siege(m.genre())) { assieger(s, mc.level, m.voisins()); return; }
		if (fin(m.genre())) { planter(s, mc.level, m.cap()); SCENES.add(s); return; }
		if (choeur(m.genre())) { chanter(s, mc.level, m); return; }
		if (sacre(m.genre())) { sacrer(s, mc.level, m); return; }
		if (balisage(m.genre())) { baliser(s, mc.level, m); return; }
		s.e.epee = voxels(m.arme()); s.e.grande = roue("grande_roue"); s.e.petite = roue("petite_roue");
		s.e.echo = m.genre() != Scene.JUGEMENT && BuiltInRegistries.ITEM.byId(m.arme()) instanceof fr.chatmort.airain.armure.ArmeItem a && a.lignee == fr.chatmort.airain.armure.Lignee.ECHO;
		if (m.genre() != Scene.JUGEMENT) poser(s, mc.level, new Vec3(m.x(), m.y(), m.z()), m.cap());
		s.e.k = plafond(mc.level, BlockPos.containing(s.x, s.y + .2, s.z));
		Vec3 v = mc.gameRenderer.getMainCamera().getPosition();                // chacun voit l'épée de face, jamais par la tranche
		s.e.face = (float) Math.atan2(-(v.x - s.x), v.z - s.z);
		SCENES.add(s);
	}

	// ------------------------------------------------------------ le vol des deux couronnes
	private static boolean ailes(int genre) { return genre == Scene.VOL || genre == Scene.VOL_ECHO; }
	/** Ce que le départ ou l'arrivée laisse au sol ; rien au-dessus du vide. */
	private static void partir(ClientLevel l, ScenePaquet m) {
		if (Double.isNaN(dessus(l, Mth.floor(m.x()), Mth.floor(m.y() + .3), Mth.floor(m.z()), Mth.floor(m.y()) - 2))) return;
		SCENES.removeIf(q -> q.genre >= Scene.ENVOL && q.genre <= Scene.ATTERRISSAGE_ECHO && q.lanceur == m.lanceur() && (q.e.force < .9f || q.genre == m.genre()));
		EnCours s = new EnCours(m); s.pose = true; planter(s, l, new Vec3(m.x(), m.y(), m.z()), m.cap()); SCENES.add(s);
	}
	static void surLeMonde(ClientLevel l) { if (l != monde) oublier(l); }
	/** La scène des ailes de ce joueur existe tant qu'il vole. */
	static void ailes(Entity p, Vol v) {
		int g = v.echo ? Scene.VOL_ECHO : Scene.VOL; for (EnCours s : SCENES) if (s.genre == g && s.lanceur == p.getId()) { s.e.vol = v; return; }
		EnCours s = new EnCours(new ScenePaquet(g, 0, false, p.getId(), -1, 0, p.getX(), p.getY(), p.getZ(), 0, 1, 0, new int[0])); s.base = BlockPos.ZERO; s.pose = true; s.e.vol = v; SCENES.add(s);
	}

	// ------------------------------------------------------------ les petites retouches : livraison de l'Écho, sonar, table, coulée
	private static void retoucher(ClientLevel l, ScenePaquet m) {
		if (m.suite()) { for (EnCours s : SCENES) if (s.id == m.id() && s.genre == m.genre() && s.finLe == 0) repondre(s, l, m.voisins()); return; }
		EnCours s = new EnCours(m); s.pose = true; s.cap = m.cap(); s.tour = -m.cap() * Mth.DEG_TO_RAD; s.e.objet = SceneClient::objet;
		if (s.genre == Scene.SONAR) { s.e.limite = m.pente(); s.e.pente = 0; planter(s, l, new Vec3(s.x, s.y, s.z), 0); s.e.decalX = (float) (Mth.floor(s.x) + .5 - s.x); s.e.decalZ = (float) (Mth.floor(s.z) + .5 - s.z); s.e.loin = paysage(s, l); }
		else sol(s, l, new BlockPos(Mth.floor(s.x), Mth.floor(s.y - .05), Mth.floor(s.z)));
		if (s.genre == Scene.LIVRAISON) { s.e.libre = distance(l, s.x, s.y + .2, s.z, new Vec3(0, 1, 0), 8); s.e.morceaux = morceler(l, fr.chatmort.airain.AirainMod.CAISSE_ARCANIQUE.get().defaultBlockState(), s.tour); }
		if (s.genre == Scene.COULEE) { if (m.force() > .1f) s.ech = s.e.place = m.force(); else s.e.place = 1; }
		if (s.genre == Scene.PRESSE) {
			s.reso = BlockPos.containing(s.x, s.y + .1, s.z); s.arme = m.arme(); s.e.epee = voxels(m.arme()); s.e.de = new Vector3f[m.voisins().length];
			for (int i = 0; i < s.e.de.length; i++) { int n = m.voisins()[i]; Vector3f v = local(s, Vec3.atCenterOf(s.reso.offset((n & 15) - 8, (n >> 4 & 15) - 8, (n >> 8 & 15) - 8))); float d = Math.max(.6f, (float) Math.hypot(v.x, v.z)); v.x *= 1 - .55f / d; v.z *= 1 - .55f / d; s.e.de[i] = v; } }
		SCENES.removeIf(q -> q.genre == s.genre && (s.genre == Scene.SONAR ? q.lanceur == s.lanceur : q.meme(s)));
		if (SCENES.size() >= 24) SCENES.remove(SCENES.get(0).genre == Scene.SIEGE ? 1 : 0); SCENES.add(s);
	}
	// ------------------------------------------------------------ les derniers moments : Cœur, patrouilles, gravure, porte
	private static void derniers(ClientLevel l, ScenePaquet m) {
		if (m.suite()) { for (EnCours s : SCENES) if (s.id == m.id() && s.genre == m.genre()) suivis(s, l, Arrays.stream(m.voisins()).filter(i -> l.getEntity(i) != null).toArray()); return; }   // les automates sont sortis
		EnCours s = new EnCours(m); s.pose = true; s.cap = m.cap(); s.tour = -m.cap() * Mth.DEG_TO_RAD; s.e.objet = SceneClient::objet; s.e.pente = m.pente(); sol(s, l, new BlockPos(Mth.floor(s.x), Mth.floor(s.y - .05), Mth.floor(s.z))); s.e.loin = paysage(s, l);
		if (s.genre == Scene.BATTEMENT) { var moi = Minecraft.getInstance().player; s.vide = moi != null && ScenePaquet.emporte(new Vec3(s.x, s.y, s.z), moi.position()); }
		if (s.genre == Scene.LARGAGE) s.e.donnees = m.voisins();
		if (s.genre == Scene.GRAVURE) { s.reso = BlockPos.containing(monde(s, new Vector3f(0, .1f, SceneGravure.Z0))); s.e.libre = m.voisins()[0]; s.e.coeur = m.voisins()[1] / 16f; var be = l.getBlockEntity(s.reso) instanceof fr.chatmort.airain.trophee.SocleBlockEntity b ? b : null; GravureClient.preparer(s.e, be == null || !be.apparence().avecPlaque() ? "" : be.plaque().strip()); }
		if (s.genre == Scene.PORTE) { s.reso = BlockPos.containing(s.x, s.y + .1, s.z); s.e.terres = new SceneJugement.Terre[] {lire(l, s.reso), lire(l, s.reso.above())}; }
		SCENES.removeIf(q -> q.genre == s.genre && (q.meme(s) || q.lanceur == s.lanceur && s.genre <= Scene.PATROUILLE));
		if (SCENES.size() >= 24) SCENES.remove(SCENES.get(0).genre == Scene.SIEGE ? 1 : 0); SCENES.add(s);
	}
	/** Le Cœur est encore en l'air, dans la scène de son premier battement : il n'est pas aussi dans la main. */
	static boolean battement() { if (!SCENES.isEmpty()) for (EnCours s : SCENES) if (s.genre == Scene.BATTEMENT && s.t(0) < 10.75f) return true; return false; }
	/** La gravure est en cours sur ce piédestal : c'est elle qui dessine le nom et les lauriers. */
	public static boolean grave(BlockPos b, float pt) { if (!SCENES.isEmpty()) for (EnCours s : SCENES) if (s.genre == Scene.GRAVURE && b.equals(s.reso) && s.t(pt) < (SceneGravure.bref(s.e) ? SceneGravure.BREF : SceneGravure.D)) return true; return false; }
	/** L'onde du sonar part : voici les créatures qu'elle va trouver. */
	private static void repondre(EnCours s, ClientLevel l, int[] ids) {
		s.repondu = true; int[] v = Arrays.stream(ids).filter(i -> l.getEntity(i) != null).toArray(); suivis(s, l, v); s.e.de = new Vector3f[v.length]; s.e.vise = new boolean[v.length];
		for (int i = 0; i < v.length; i++) { s.e.de[i] = local(s, s.lieux[i]); s.e.vise[i] = l.getEntity(v[i]) instanceof net.minecraft.world.entity.monster.Enemy; }
	}
	/** Il se relève avant que l'onde parte, ou il s'en va : le cadran se replie. */
	private static void ecouteFinie() {
		for (EnCours s : SCENES) if (s.genre == Scene.SONAR && s.finLe == 0) { Entity p = monde == null ? null : monde.getEntity(s.lanceur); int n = horloge - s.debut;
			if (p == null || !s.repondu && (n > 3 && !p.isShiftKeyDown() && !p.isCrouching() || n > 34) || s.repondu && p.distanceToSqr(s.x, s.y, s.z) > 3.5 * 3.5) s.finLe = Math.max(1, horloge); }
	}
	/** Les corps des créatures les plus proches, facette par facette, dans le repère du sonar. */
	private static void relever(EnCours s, float t, float pt) {
		s.e.sortie = s.finLe == 0 ? 0 : Mth.clamp((horloge - s.finLe + pt) / 12f, 0, 1); int n = Math.min(16, s.voisins.length); if (s.e.formes.length != n) s.e.formes = new float[n][]; if (n == 0) return;
		var mc = Minecraft.getInstance(); var disp = mc.getEntityRenderDispatcher(); disp.setRenderShadow(false);
		for (int i = 0; i < n; i++) { s.e.formes[i] = null; Entity v = monde.getEntity(s.voisins[i]); if (v == null || v == mc.getCameraEntity() || v.isInvisible() || t < SceneSonar.TW + Math.hypot(s.e.de[i].x, s.e.de[i].z) / SceneSonar.vitesse(s.e.limite) || t > 8) continue;
			try { RELEVE.vider(); Vec3 o = v.getPosition(pt); PoseStack ps = new PoseStack(); ps.mulPose(com.mojang.math.Axis.YP.rotation(-s.tour)); ps.translate(o.x - s.x, o.y - s.y, o.z - s.z); disp.render(v, 0, 0, 0, Mth.rotLerp(pt, v.yRotO, v.getYRot()), pt, ps, RELEVE, 15728880); s.e.formes[i] = Arrays.copyOf(RELEVE.q, Math.min(RELEVE.n, SceneChoeur.FACE * 900)); }
			catch (RuntimeException ex) { s.e.formes[i] = null; } }
		disp.setRenderShadow(mc.options.entityShadows().get());
	}
	/** Une caisse de l'Écho que la scène vient d'assembler : elle est déjà entière. */
	public static boolean livree(Entity c) { if (!SCENES.isEmpty()) for (EnCours s : SCENES) if (s.genre == Scene.LIVRAISON && Math.abs(s.x - c.getX()) < .6 && Math.abs(s.z - c.getZ()) < .6 && Math.abs(s.y - c.getY()) < 1) return true; return false; }
	/** La presse est au travail sur cette table : son livre s'efface. */
	public static boolean presse(BlockPos b, float pt) { if (!SCENES.isEmpty()) for (EnCours s : SCENES) if (s.genre == Scene.PRESSE && b.equals(s.reso) && ScenePresse.sansLivre(s.e.force, s.t(pt))) return true; return false; }
	/** L'objet enchanté est encore sous la presse, ou en route : il n'est pas dans la main. */
	public static boolean sousPresse(Entity p) { if (!SCENES.isEmpty() && p instanceof net.minecraft.world.entity.LivingEntity v) for (EnCours s : SCENES) if (s.genre == Scene.PRESSE && s.lanceur == p.getId() && BuiltInRegistries.ITEM.getId(v.getMainHandItem().getItem()) == s.arme && s.t(0) < (s.e.force > .9f ? ScenePresse.TH : 1.35f)) return true; return false; }
	/** Le vrai modèle d'un bloc, coupé en soixante-quatre morceaux pleins, tourné comme il sera posé. */
	private static SceneLivraison.Morceau[] morceler(ClientLevel l, BlockState etat, float tour) {
		var modele = Minecraft.getInstance().getBlockRenderer().getBlockModel(etat); List<float[]> faces = new ArrayList<>(); float[] mi = {9, 9, 9}, ma = {-9, -9, -9};
		for (int d = 0; d < 7; d++) for (var q : modele.getQuads(etat, d == 6 ? null : Direction.from3DDataValue(d), RandomSource.create(42), ModelData.EMPTY, null)) {
			int[] v = q.getVertices(); int n = v.length / 4; float[] f = new float[23]; Vector3f p = new Vector3f();
			for (int i = 0; i < 4; i++) { p.set(Float.intBitsToFloat(v[i * n]) - .5f, Float.intBitsToFloat(v[i * n + 1]), Float.intBitsToFloat(v[i * n + 2]) - .5f).rotateY(-tour); f[i * 5] = p.x; f[i * 5 + 1] = p.y; f[i * 5 + 2] = p.z; f[i * 5 + 3] = Float.intBitsToFloat(v[i * n + 4]); f[i * 5 + 4] = Float.intBitsToFloat(v[i * n + 5]); for (int a = 0; a < 3; a++) { mi[a] = Math.min(mi[a], f[i * 5 + a]); ma[a] = Math.max(ma[a], f[i * 5 + a]); } }
			p.set(q.getDirection().getStepX(), q.getDirection().getStepY(), q.getDirection().getStepZ()).rotateY(-tour); f[20] = p.x; f[21] = p.y; f[22] = p.z; faces.add(f); }
		if (faces.isEmpty()) return new SceneLivraison.Morceau[0];
		List<SceneLivraison.Morceau> r = new ArrayList<>();
		for (int k = 0; k < 64; k++) { int[] o = {k & 3, k >> 2 & 3, k >> 4}; float[] bas = new float[3], haut = new float[3], c = new float[3], b = new float[3];
			for (int a = 0; a < 3; a++) { float pas = (ma[a] - mi[a]) / 4; bas[a] = mi[a] + o[a] * pas; haut[a] = bas[a] + pas; c[a] = (bas[a] + haut[a]) / 2; b[a] = pas / 2; }
			List<float[]> mo = new ArrayList<>(); for (float[] f : faces) tailler(f, bas, haut, mi, ma, c, mo); float[] peau = mo.isEmpty() ? faces.get(k % faces.size()) : mo.get(0);
			// le cœur du morceau : du même bois, un peu en retrait, pour qu'il ait l'air plein
			for (int a = 0; a < 3; a++) for (int g = -1; g < 2; g += 2) { float[] f = new float[23]; int a1 = (a + 1) % 3, a2 = (a + 2) % 3; f[20 + a] = g; for (int i = 0; i < 4; i++) { int x = i == 1 || i == 2 ? 1 : -1, y = i > 1 ? 1 : -1; f[i * 5 + a] = g * (b[a] - .006f); f[i * 5 + a1] = x * (b[a1] - .006f); f[i * 5 + a2] = y * (b[a2] - .006f); f[i * 5 + 3] = peau[i * 5 + 3]; f[i * 5 + 4] = peau[i * 5 + 4]; } mo.add(f); }
			float[] q = new float[mo.size() * 23]; for (int i = 0; i < mo.size(); i++) System.arraycopy(mo.get(i), 0, q, i * 23, 23); r.add(new SceneLivraison.Morceau(c, q, b)); }
		return r.toArray(new SceneLivraison.Morceau[0]);
	}
	/** La part d'une face qui tombe dans cette case, découpée avec sa texture. */
	private static void tailler(float[] f, float[] bas, float[] haut, float[] mi, float[] ma, float[] c, List<float[]> sortie) {
		List<float[]> p = new ArrayList<>(); for (int i = 0; i < 4; i++) p.add(Arrays.copyOfRange(f, i * 5, i * 5 + 5));
		for (int a = 0; a < 3; a++) { float x = 9, y = -9; for (float[] v : p) { x = Math.min(x, v[a]); y = Math.max(y, v[a]); }
			if (y - x < 1e-4f) { float z = x - f[20 + a] * 1e-3f; if (z < bas[a] && bas[a] > mi[a] + 1e-4f || z >= haut[a] && haut[a] < ma[a] - 1e-4f) return; continue; }   // à plat entre deux cases : elle va du côté plein
			for (int g = 0; g < 2; g++) { float lim = g == 0 ? bas[a] : haut[a], sens = g == 0 ? 1 : -1; List<float[]> n = new ArrayList<>(); for (int i = 0; i < p.size(); i++) { float[] u = p.get(i), v = p.get((i + 1) % p.size()); float du = (u[a] - lim) * sens, dv = (v[a] - lim) * sens; if (du >= 0) n.add(u); if (du >= 0 != dv >= 0) { float k = du / (du - dv); float[] w = new float[5]; for (int j = 0; j < 5; j++) w[j] = Mth.lerp(k, u[j], v[j]); n.add(w); } } p = n; if (p.size() < 3) return; } }
		for (int i = 1; i + 1 < p.size(); i += 2) { float[] q = new float[23]; float[][] s = {p.get(0), p.get(i), p.get(i + 1), p.get(Math.min(i + 2, p.size() - 1))}; for (int j = 0; j < 4; j++) { for (int a = 0; a < 3; a++) q[j * 5 + a] = s[j][a] - c[a]; q[j * 5 + 3] = s[j][3]; q[j * 5 + 4] = s[j][4]; } System.arraycopy(f, 20, q, 20, 3); sortie.add(q); }
	}

	// ------------------------------------------------------------ les gardiens
	private static boolean gardien(int genre) { return genre >= Scene.REVEIL && genre <= Scene.ECHO || genre == Scene.REPARATION; }
	/** Pose la scène aux pieds du gardien. lanceur : le joueur qui le répare ou le promeut ; cible : le gardien ; voisins : ses cibles, ou les gardiens autour. */
	private static void veiller(EnCours s, ClientLevel l, float cap, int[] voisins) {
		boolean canon = s.genre == Scene.CANON; s.pose = true; s.tour = (canon ? (float) Math.PI : 0) - cap * Mth.DEG_TO_RAD;
		s.voisins = voisins; s.lieux = new Vec3[voisins.length]; s.e.tailles = new float[voisins.length];
		for (int i = 0; i < voisins.length; i++) { Entity n = l.getEntity(voisins[i]); s.lieux[i] = n == null ? null : n.position(); s.e.tailles[i] = n == null ? 1.95f : Mth.clamp(n.getBbHeight(), .6f, 4); }
		s.e.court = s.e.pente > 0; s.e.objet = SceneClient::objet; s.e.lanceur.set(0, 0, 3); s.e.gCap = canon ? (float) Math.PI : 0;
		Vec3 b = canon && s.lieux.length > 0 && s.lieux[0] != null ? s.lieux[0] : new Vec3(s.x, s.y, s.z);
		sol(s, l, new BlockPos(Mth.floor(b.x), Mth.floor(b.y - .05), Mth.floor(b.z)));
		var p = new BlockPos.MutableBlockPos(); int h = 2; for (; h < 16; h++) { p.set(s.x, s.y + h, s.z); if (!l.getBlockState(p).getCollisionShape(l, p).isEmpty()) break; } s.e.libre = h;
		Vec3 dos = Vec3.directionFromRotation(0, cap + 180); float a = .5f; for (; a < 4; a += .25f) { var q = BlockPos.containing(s.x + dos.x * a, s.y + 1.4, s.z + dos.z * a); if (!l.getBlockState(q).getCollisionShape(l, q).isEmpty()) break; } s.e.arriere = a;
		if (l.getEntity(s.cible) instanceof fr.chatmort.airain.gardien.GardienEntity g && (s.genre == Scene.REVEIL || s.genre == Scene.REPARATION)) { g.miseEnScene = (int) (s.scene.duree() * 20); g.eveil = g.eveilAvant = 1; }
		if (s.genre != Scene.CANON && s.genre != Scene.TESLA) SCENES.removeIf(q -> gardien(q.genre) && q.cible == s.cible);
		SCENES.add(s);
	}
	/** Appelé pendant le rendu d'un gardien : la scène qu'il joue en ce moment (ou celle d'un voisin qui le touche), ou null. */
	public static SceneGardien.Jeu gardien(Entity g, float pt) {
		if (SCENES.isEmpty()) return null;
		for (int n = SCENES.size() - 1; n >= 0; n--) { EnCours s = SCENES.get(n); if (!gardien(s.genre) || s.cible != g.getId() || s.finLe > 0) continue; float t = s.t(pt), k = SceneGardien.tourne(s.genre, t, s.scene.duree()); if (t > s.scene.duree()) continue;
			return new SceneGardien.Jeu(s.genre, t, 0, (float) Math.toDegrees((s.genre == Scene.CANON ? Math.PI : 0) - s.tour), k, SceneGardien.pose(s.genre, t, s.e), s.e); }
		for (int n = SCENES.size() - 1; n >= 0; n--) { EnCours s = SCENES.get(n); if (troupe(s.genre) && g instanceof net.minecraft.world.entity.LivingEntity v) for (int i = 0; i < s.vers.length; i++) if (s.voisins[i] == g.getId()) { float t = s.t(pt), k = laisse(s, i, t, v.getPosition(pt)); var p = SceneSceptre.pose(s.genre, s.e, i, t); p.tient *= k; p.rx *= p.tient; p.y *= p.tient;
			return new SceneGardien.Jeu(s.genre, t, SceneSceptre.absent(s.genre, i, t) ? -1 : 0, cible(s, i, v, t), SceneSceptre.tourne(s.genre, i, t) * k, p, s.e); } }
		for (EnCours s : SCENES) if (s.genre == Scene.POSTE && s.cible == g.getId()) { float t = s.t(pt); if (t < s.scene.duree()) return new SceneGardien.Jeu(s.genre, t, SceneAvantPoste.gardien(t)[1] > 0 ? 0 : -1, s.cap + 180, 1 - SceneJugement.S(14.4f, 15.4f, t), SceneAvantPoste.pose(t), s.e); }
		for (EnCours s : SCENES) if (s.genre == Scene.CAPITAINE || s.genre == Scene.ECHO) for (int i = 0; i < s.voisins.length; i++) if (s.voisins[i] == g.getId()) { float t = s.t(pt); return new SceneGardien.Jeu(s.genre, t, i + 1, 0, 0, SceneSacre.voisin(s.genre, t, i), s.e); }
		for (EnCours s : SCENES) if (s.genre == Scene.GUERRE || s.genre == Scene.RETOUR) for (int i = 0; i < s.voisins.length; i++) if (s.voisins[i] == g.getId()) { float t = s.t(pt); if (t < s.scene.duree()) return new SceneGardien.Jeu(s.genre, t, i + 1, 0, 0, SceneTrone.voisin(s.genre, t, i), s.e); }
		return null;
	}
	/** Où est le gardien et où il regarde, dans le repère de la scène. */
	private static void suivre(EnCours s, float t, float pt) {
		SceneJugement.Etat e = s.e; Entity g = monde.getEntity(s.cible);
		if (g instanceof net.minecraft.world.entity.LivingEntity v) {
			boolean mort = !v.isAlive(); if (mort && t < SceneGardien.TT && (s.genre == Scene.CANON || s.genre == Scene.TESLA)) s.finLe = Math.max(1, horloge - 100);
			e.gardien.set(local(s, v.getPosition(pt))); if (s.genre != Scene.CANON && s.genre != Scene.TESLA) e.gardien.y = 0;
			float k = SceneGardien.tourne(s.genre, t, s.scene.duree()), scene = (float) Math.toDegrees((s.genre == Scene.CANON ? Math.PI : 0) - s.tour), c = Mth.rotLerp(k, Mth.rotLerp(pt, v.yBodyRotO, v.yBodyRot), scene);
			e.gCap = -c * Mth.DEG_TO_RAD - s.tour; e.echelle = s.genre == Scene.CAPITAINE ? 1 : v.getScale();
		} else if (g == null && t < SceneGardien.TT) s.finLe = Math.max(1, horloge - 100);
		if (e.caps.length != s.voisins.length) e.caps = new float[s.voisins.length];
		if (s.genre == Scene.CAPITAINE || s.genre == Scene.ECHO) for (int i = 0; i < s.voisins.length; i++) if (monde.getEntity(s.voisins[i]) instanceof net.minecraft.world.entity.LivingEntity v) e.caps[i] = -Mth.rotLerp(pt, v.yBodyRotO, v.yBodyRot) * Mth.DEG_TO_RAD - s.tour;
		int n = 0; for (EnCours q : SCENES) if (q.genre == Scene.CANON || q.genre == Scene.TESLA) n++; e.sobre = n > 4 || TOILE.oeil.lengthSquared() > 48 * 48;
	}

	// ------------------------------------------------------------ le trône et le solium
	private static boolean trone(int genre) { return genre >= Scene.GUERRE && genre <= Scene.RESONANCE; }
	private static float distance(ClientLevel l, double x, double y, double z, Vec3 d, float max) { float a = .75f; for (; a < max; a += .25f) { var q = BlockPos.containing(x + d.x * a, y + d.y * a, z + d.z * a); if (!l.getBlockState(q).getCollisionShape(l, q).isEmpty()) break; } return a; }
	/** Pose la scène au pied du siège (ou là où l'on meurt). pente : sa taille, ou au retour la place libre au-dessus ; voisins : les gardiens autour. */
	private static void introniser(EnCours s, ClientLevel l, ScenePaquet m) {
		s.pose = true; s.cap = m.cap(); s.tour = -m.cap() * Mth.DEG_TO_RAD; s.ech = s.genre == Scene.RAPPEL || s.genre == Scene.RETOUR ? 1 : Mth.clamp(m.pente(), .3f, 1); s.e.place = s.ech; s.e.pente = 0;
		s.voisins = m.voisins(); s.lieux = new Vec3[s.voisins.length]; for (int i = 0; i < s.voisins.length; i++) { Entity n = l.getEntity(s.voisins[i]); s.lieux[i] = n == null ? null : n.position(); }
		if (s.genre == Scene.RAPPEL) { double g = dessus(l, Mth.floor(s.x), Mth.floor(s.y + .3), Mth.floor(s.z), Mth.floor(s.y) - 3); if (!Double.isNaN(g)) s.y = g; }
		sol(s, l, new BlockPos(Mth.floor(s.x), Mth.floor(s.y - .05), Mth.floor(s.z)));
		Vec3 av = Vec3.directionFromRotation(0, m.cap()); double y = s.y + 1.45;
		s.e.arriere = distance(l, s.x, y, s.z, av.reverse(), 8) / s.ech; s.e.devant = distance(l, s.x, y, s.z, av, 9);
		s.e.libre = s.genre == Scene.RETOUR ? m.pente() : s.genre == Scene.RAPPEL ? distance(l, s.x, y, s.z, new Vec3(0, 1, 0), 30) - .45f : 16;
		if (s.genre != Scene.RAPPEL && s.genre != Scene.RETOUR) SCENES.removeIf(q -> trone(q.genre) && q.meme(s));
		SCENES.add(s);
	}
	/** Le joueur rappelé, tant que la scène le tient : là où il est mort jusqu'au départ, puis au trône jusqu'à ce qu'il soit debout. */
	private static boolean tient(EnCours s, Entity p, float t) {
		if (s.lanceur != p.getId()) return false;
		return s.genre == Scene.RAPPEL ? t < SceneTrone.TC + .9f && Math.hypot(p.getX() - s.x, p.getZ() - s.z) < 2.5 && Math.abs(p.getY() - s.y) < 6 : s.genre == Scene.RETOUR && t < SceneTrone.DEBOUT;
	}
	private static boolean emmene() { var p = Minecraft.getInstance().player; if (p != null) for (EnCours s : SCENES) if (tient(s, p, s.t(0))) return true; return false; }
	/** Le temps arrêté : les créatures et les projectiles se figent autour de celui qu'on rappelle, sans trembler. */
	public static void figer(net.neoforged.neoforge.event.tick.EntityTickEvent.Pre ev) {
		Entity n = ev.getEntity(); if (!n.level().isClientSide || SCENES.isEmpty() || !fr.chatmort.airain.pouvoir.SiegeScenes.figeable(n)) return;
		for (EnCours s : SCENES) if (s.genre == Scene.RAPPEL) { float t = s.t(0); double r = fr.chatmort.airain.pouvoir.SiegeScenes.ARRET; if (t < SceneTrone.TS || t >= SceneTrone.TA || n.distanceToSqr(s.x, s.y, s.z) > r * r) continue;
			ev.setCanceled(true); n.tickCount--; if (n instanceof net.minecraft.world.entity.LivingEntity v) { v.yBodyRotO = v.yBodyRot; v.yHeadRotO = v.yHeadRot; v.oAttackAnim = v.attackAnim; v.walkAnimation.setSpeed(0); v.walkAnimation.update(0, 1); } return; }
	}

	// ------------------------------------------------------------ les sceptres
	private static boolean sceptre(int genre) { return genre >= Scene.RAPPEL_SCEPTRE && genre <= Scene.ECOUTE; }
	private static boolean troupe(int genre) { return genre == Scene.RAPPEL_SCEPTRE || genre == Scene.CHARGE; }
	private static void sceptre(ClientLevel l, ScenePaquet m) {
		if (m.suite()) { for (EnCours s : SCENES) if (s.id == m.id() && s.genre == m.genre()) { if (s.genre == Scene.CHARGE) ranger(s, l, m.voisins()); if (s.genre == Scene.ONDE_SCEPTRE) { viser(s, l, m); suivis(s, l, m.voisins()); } } return; }
		EnCours s = new EnCours(m); s.e.objet = SceneClient::objet; s.rythme = m.genre() == Scene.RAPPEL_SCEPTRE || m.genre() == Scene.ONDE_SCEPTRE ? Mth.clamp(m.force(), .1f, 5) : 1; s.e.force = m.genre() == Scene.SORT ? m.force() : 1;
		SCENES.removeIf(q -> q.lanceur == s.lanceur && (q.genre == s.genre && (s.genre != Scene.SORT || q.t(0) < SceneSceptreEcho.TF) || q.genre == Scene.RAPPEL_SCEPTRE && s.genre == Scene.CHARGE));
		viser(s, l, m); if (troupe(s.genre)) ranger(s, l, m.voisins()); s.pose = s.genre != Scene.ONDE_SCEPTRE;
		if (s.genre == Scene.SORT && s.e.force > 0) {                          // la fleur pousse sur le sol, sous le point touché
			float z = Mth.cos(s.e.pente) * s.e.force, y = 1.45f + Mth.sin(s.e.pente) * s.e.force; Vec3 q = monde(s, new Vector3f(0, y, z)); double g = dessus(l, Mth.floor(q.x), Mth.floor(q.y + .3), Mth.floor(q.z), Mth.floor(q.y) - 3); s.e.vers = new Vector3f[] {new Vector3f(0, Double.isNaN(g) ? y : (float) (g - s.y), z)}; }
		if (SCENES.size() >= 24) SCENES.remove(SCENES.get(0).genre == Scene.SIEGE ? 1 : 0); SCENES.add(s);
	}
	/** La place et la visée exactes, les mêmes pour tous. */
	private static void viser(EnCours s, ClientLevel l, ScenePaquet m) { s.pose = true; s.e.pente = m.pente(); planter(s, l, new Vec3(m.x(), m.y(), m.z()), m.cap()); }
	private static void planter(EnCours s, ClientLevel l, Vec3 p, float cap) {
		s.x = p.x; s.z = p.z; s.tour = -cap * Mth.DEG_TO_RAD; double g = dessus(l, Mth.floor(p.x), Mth.floor(p.y + .3), Mth.floor(p.z), Mth.floor(p.y) - 4); s.y = Double.isNaN(g) ? p.y : g;
		sol(s, l, new BlockPos(Mth.floor(s.x), Mth.floor(s.y - .05), Mth.floor(s.z)));
		if (!troupe(s.genre)) return; Vec3 av = Vec3.directionFromRotation(0, cap); double y = s.y + 1.45;
		s.e.arriere = distance(l, s.x, y, s.z, av.reverse(), 8); s.e.devant = distance(l, s.x, y, s.z, av, 17); s.e.libre = distance(l, s.x, y, s.z, new Vec3(0, 1, 0), 16); s.e.loin = paysage(s, l);
	}
	private static void suivis(EnCours s, ClientLevel l, int[] v) { s.voisins = v; s.lieux = new Vec3[v.length]; s.e.tailles = new float[v.length]; for (int i = 0; i < v.length; i++) { Entity n = l.getEntity(v[i]); s.lieux[i] = n == null ? new Vec3(s.x, s.y - 50, s.z) : n.position(); s.e.tailles[i] = n == null ? 1.95f : Mth.clamp(n.getBbHeight(), .6f, 4); } }
	/** Les gardiens de la scène : d'où chacun part, où il arrive, et s'il a un ennemi. */
	private static void ranger(EnCours s, ClientLevel l, int[] d) {
		int n = d.length / 4; int[] v = new int[n]; for (int i = 0; i < n; i++) v[i] = d[i * 4]; suivis(s, l, v); s.de = new Vec3[n]; s.vers = new Vec3[n]; s.corps = new float[n]; var e = s.e; e.vise = new boolean[n]; e.la = new boolean[n]; e.cote = new float[n]; e.reel = new SceneGardien.Pose[n]; e.de = new Vector3f[n]; e.vers = new Vector3f[n];
		for (int i = 0; i < n; i++) { Vec3 o = new Vec3(s.x, s.y, s.z), a = ScenePaquet.deplier(d[i * 4 + 1]), b = ScenePaquet.deplier(d[i * 4 + 3]); Entity g = l.getEntity(v[i]); s.vers[i] = o.add(a.x, d[i * 4 + 2] / 32.0, a.z);
			if (s.genre == Scene.CHARGE) { e.vise[i] = d[i * 4 + 3] != 0; s.de[i] = e.vise[i] ? o.add(b.x, 0, b.z) : g == null ? s.vers[i] : g.position(); e.tailles[i] = g instanceof net.minecraft.world.entity.LivingEntity q ? q.getScale() : 1; }
			else { Vec3 p = o.add(b.x, 0, b.z); int bx = Mth.floor(p.x), bz = Mth.floor(p.z); double y = l.hasChunk(bx >> 4, bz >> 4) ? l.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, bx, bz) : s.y; if (g != null && g.position().distanceToSqr(p.x, g.getY(), p.z) < 9) y = g.getY(); s.de[i] = new Vec3(p.x, y, p.z); e.vise[i] = true; e.tailles[i] = 1; }
			e.de[i] = local(s, s.de[i]); e.vers[i] = local(s, s.vers[i]); if (s.lieux[i].y < s.y - 40) s.lieux[i] = s.de[i];
			float dx = e.vers[i].x - e.de[i].x, dz = e.vers[i].z - e.de[i].z; e.cote[i] = dx * dx + dz * dz < .04f ? 0 : (float) Math.atan2(dx, dz); }
	}
	/** De combien le corps du gardien est tenu par la scène : plus du tout s'il s'est vraiment éloigné de sa place (il se bat). */
	private static float laisse(EnCours s, int i, float t, Vec3 ici) {
		if (s.genre == Scene.RAPPEL_SCEPTRE) return t < SceneSceptre.trappe(i) + 1 ? 1 : 1 - SceneJugement.S(.35f, 1.1f, (float) Math.hypot(ici.x - s.vers[i].x, ici.z - s.vers[i].z));
		return 1;
	}
	private static final Vector3f TENU = new Vector3f();
	/** L'écart entre la vraie place du gardien et celle que la scène lui donne : il monte sur son piston, il court sur ses rails sans à-coups. */
	public static Vec3 decale(Entity g, float pt) {
		for (EnCours s : SCENES) if (s.genre == Scene.POSTE && s.cible == g.getId() && s.t(pt) < s.scene.duree()) return new Vec3(0, SceneAvantPoste.gardien(s.t(pt))[0], 0);
		for (int n = SCENES.size() - 1; n >= 0; n--) { EnCours s = SCENES.get(n); if (troupe(s.genre)) for (int i = 0; i < s.vers.length; i++) if (s.voisins[i] == g.getId()) { float t = s.t(pt), k = SceneSceptre.tenu(s.genre, s.e, i, t, TENU); Vec3 p = g.getPosition(pt); k *= laisse(s, i, t, p); if (k < .001f) return Vec3.ZERO; return monde(s, TENU).subtract(p).scale(k); } }
		return Vec3.ZERO;
	}
	private static Vec3 monde(EnCours s, Vector3f v) { Vector3f q = new Vector3f(v).mul(s.ech).rotateY(s.tour); return new Vec3(s.x + q.x, s.y + q.y, s.z + q.z); }
	/** Le modèle vient de prendre sa pose : le gant et les échappements s'y accrocheront. */
	public static void retenir(Entity g, SceneGardien.Pose p) { for (EnCours s : SCENES) if (s.genre == Scene.CHARGE) for (int i = 0; i < s.voisins.length && i < s.e.reel.length; i++) if (s.voisins[i] == g.getId()) s.e.reel[i] = p; }
	private static float lacet(EnCours s, int i, net.minecraft.world.entity.LivingEntity v, float t, float pt) { float k = SceneSceptre.tourne(s.genre, i, t) * laisse(s, i, t, v.getPosition(pt)); return Mth.rotLerp(k, Mth.rotLerp(pt, v.yBodyRotO, v.yBodyRot), cible(s, i, v, t)); }
	private static float cible(EnCours s, int i, net.minecraft.world.entity.LivingEntity v, float t) { return s.genre == Scene.CHARGE && !s.e.vise[i] ? v.yBodyRot : (float) Math.toDegrees(-(SceneSceptre.cap(s.genre, s.e, i, t) + s.tour)); }
	/** Où sont les gardiens à cette image, dans le repère de la scène. */
	private static void placerTroupe(EnCours s, float t, float pt) {
		var e = s.e; e.caps = new float[s.voisins.length];
		for (int i = 0; i < s.voisins.length; i++) { Entity g = monde.getEntity(s.voisins[i]); e.la[i] = g instanceof net.minecraft.world.entity.LivingEntity v && v.isAlive() && !v.isInvisible(); if (!e.la[i]) continue; var v = (net.minecraft.world.entity.LivingEntity) g; e.voisins[i] = local(s, v.getPosition(pt).add(decale(v, pt))); e.caps[i] = -lacet(s, i, v, t, pt) * Mth.DEG_TO_RAD - s.tour; }
	}
	/** Le geste du joueur suit le délai choisi, comme la scène. */
	public static float temps(Entity p, int genre, float t) { for (EnCours s : SCENES) if (s.genre == genre && s.lanceur == p.getId()) return s.scene.temps(t, s.rythme); return t; }
	/** Le sceptre arcanique est en main : la scène de l'écoute existe tant qu'il y est. */
	private static void ecouter() {
		if (monde == null) return;
		for (var p : monde.players()) { boolean tient = p.isAlive() && !p.isSpectator() && !p.isInvisible() && p.getMainHandItem().getItem() instanceof fr.chatmort.airain.armure.SceptreItem i && i.lignee == fr.chatmort.airain.armure.Lignee.ECHO && p.distanceToSqr(Minecraft.getInstance().gameRenderer.getMainCamera().getPosition()) < 48 * 48; EnCours s = null; for (EnCours q : SCENES) if (q.genre == Scene.ECOUTE && q.lanceur == p.getId() && q.finLe == 0) s = q;
			if (tient && s == null) { s = new EnCours(new ScenePaquet(Scene.ECOUTE, 0, false, p.getId(), -1, 0, p.getX(), p.getY(), p.getZ(), 0, 1, 0, new int[0])); s.base = BlockPos.ZERO; s.pose = true; SCENES.add(s); } else if (!tient && s != null) s.finLe = horloge; }
		SCENES.removeIf(s -> s.genre == Scene.ECOUTE && monde.getEntity(s.lanceur) == null);
	}

	// ------------------------------------------------------------ le Chœur des Égarés
	private static boolean choeur(int genre) { return genre >= Scene.EVEIL && genre <= Scene.HANTE; }
	/** La scène tient la bête : c'est elle qui la dessine, et le jeu ne la montre pas. */
	private static boolean joue(int genre) { return genre == Scene.EVEIL || genre == Scene.LIBERATION; }
	/** Pendant la fausse note aussi : sinon le voile sombre la noircirait. */
	private static boolean tient(int genre) { return joue(genre) || genre == Scene.FAUSSE_NOTE; }
	private static final Releve RELEVE = new Releve();
	private static void chanter(EnCours s, ClientLevel l, ScenePaquet m) {
		s.pose = true; s.cap = m.cap(); s.tour = joue(s.genre) ? -m.cap() * Mth.DEG_TO_RAD : 0; s.idBete = m.cible(); s.bete = l.getEntity(m.cible()); s.e.objet = SceneClient::objet;
		sol(s, l, new BlockPos(Mth.floor(s.x), Mth.floor(s.y - .05), Mth.floor(s.z)));
		if (s.genre == Scene.LIBERATION) SCENES.removeIf(q -> choeur(q.genre) && q.idBete == s.idBete);
		if (joue(s.genre)) { var moi = Minecraft.getInstance().player; s.vide = moi != null && ScenePaquet.emporte(new Vec3(s.x, s.y, s.z), moi.position()); }
		if (m.voisins().length == 3) { int[] v = m.voisins(); s.reso = BlockPos.containing(s.x, s.y + .1, s.z).offset(v[0], v[1], v[2]); s.e.reso.set(local(s, Vec3.atCenterOf(s.reso))); }
		s.voisins = new int[0]; SCENES.add(s);
	}
	/** Le Chœur se reconnaît à son nom : tant qu'il est là, des visages passent sous sa peau. */
	private static void hanter() {
		if (monde == null || horloge % 10 != 0) return;
		for (Entity n : monde.entitiesForRendering()) { if (!(n instanceof net.minecraft.world.entity.LivingEntity v) || !v.isAlive() || !Teinture.choeur(n)) continue;
			EnCours s = null; for (EnCours q : SCENES) if (q.genre == Scene.HANTE && q.idBete == n.getId()) s = q;
			if (s == null) { s = new EnCours(new ScenePaquet(Scene.HANTE, 0, false, -1, n.getId(), 0, n.getX(), n.getY(), n.getZ(), 0, 0, 0, new int[0])); s.pose = true; s.idBete = n.getId(); s.bete = n; SCENES.add(s); }
			if (v.getHealth() <= v.getMaxHealth() / 2) s.e.force = 1; }
		SCENES.removeIf(s -> s.genre == Scene.HANTE && (monde.getEntity(s.idBete) == null || !s.bete.isAlive()));
	}
	/** Appelé avant que le jeu dessine une créature. */
	public static boolean cachee(Entity n) { if (!SCENES.isEmpty()) for (EnCours s : SCENES) if (tient(s.genre) && s.idBete == n.getId() && s.finLe == 0) return true; return false; }
	/** On relève ses facettes : rien à teindre. */
	public static boolean teint(net.minecraft.client.renderer.MultiBufferSource b) { return !(b instanceof Releve); }
	/** Une autre scène du Chœur joue déjà avec cette bête : celle qui la hante attend. */
	private static boolean prise(EnCours h, float pt) { for (EnCours s : SCENES) if (s != h && choeur(s.genre) && s.idBete == h.idBete && s.t(pt) < s.scene.duree() && s.finLe == 0) return true; return false; }
	/** Place la bête, la dessine si la scène la tient, et relève ses facettes dans le repère de la scène. */
	private static void incarner(EnCours s, float t, float pt, Vec3 cam, net.minecraft.client.renderer.MultiBufferSource.BufferSource buf) {
		var mc = Minecraft.getInstance(); var e = s.e; e.nPeau = 0; e.eau = s.vide; var oeil = mc.getCameraEntity(); e.moi = oeil instanceof net.minecraft.world.entity.player.Player && !mc.gameRenderer.getMainCamera().isDetached();
		if (s.genre == Scene.LIBERATION) { var l = new ArrayList<Vector3f>(); Vec3 o = new Vec3(s.x, s.y, s.z); e.jMoi = -1; for (var p : monde.players()) if (!p.isSpectator() && ScenePaquet.emporte(o, p.position()) && l.size() < 16) { if (p == oeil && e.moi) e.jMoi = l.size(); Vector3f v = local(s, p.getPosition(pt)); if (s.vide) v.y = p.onGround() ? 0 : Math.max(0, v.y); l.add(v); } e.joueurs = l.toArray(new Vector3f[0]); }
		Entity n = monde.getEntity(s.idBete); if (n != null) s.bete = n; else n = s.bete;
		float[] q = SceneChoeur.bete(s.genre, t); boolean tient = tient(s.genre); if (!(n instanceof net.minecraft.world.entity.LivingEntity v) || q[3] <= 0) return;
		Vec3 vrai = v.getPosition(pt), ici = tient ? monde(s, new Vector3f(q[0], q[1], q[2])).lerp(s.vide && Math.abs(vrai.y - s.y) < 1.2 ? new Vec3(vrai.x, s.y, vrai.z) : vrai, q[5]) : vrai;
		float lacet = tient ? Mth.rotLerp(q[5], (float) -Math.toDegrees(Math.PI + s.tour), Mth.rotLerp(pt, v.yBodyRotO, v.yBodyRot)) : Mth.rotLerp(pt, v.yBodyRotO, v.yBodyRot);
		e.bete.set(local(s, ici)); e.beteCap = -lacet * Mth.DEG_TO_RAD - s.tour; e.beteH = v.getBbHeight() * q[3]; e.beteL = Math.max(1.6f, v.getBbWidth()) * q[3];
		if (ici.distanceToSqr(cam) > 96 * 96) return;
		int mort = v.deathTime, mal = v.hurtTime; float a = v.yBodyRot, b = v.yBodyRotO, c = v.yHeadRot, d = v.yHeadRotO, h = v.getYRot(), g = v.yRotO; var nom = v.getCustomName(); var disp = mc.getEntityRenderDispatcher();
		if (joue(s.genre)) { v.deathTime = 0; v.hurtTime = 0; }
		if (tient) { v.yBodyRot = v.yBodyRotO = v.yHeadRot = v.yHeadRotO = v.yRotO = lacet; v.setYRot(lacet); }
		try {
			if (tient) { PoseStack ps = new PoseStack(); ps.translate(ici.x - cam.x, ici.y - cam.y, ici.z - cam.z); cabrer(ps, lacet, q); disp.setRenderShadow(false); Teinture.blanc = SceneChoeur.blanc(s.genre, t); disp.render(v, 0, 0, 0, lacet, pt, ps, buf, s.vide ? net.minecraft.client.renderer.LightTexture.pack(9, 15) : s.genre == Scene.FAUSSE_NOTE ? net.minecraft.client.renderer.LightTexture.pack(10, 15) : disp.getPackedLightCoords(v, pt)); buf.endBatch(); Teinture.blanc = 0; }
			RELEVE.vider(); PoseStack ps = new PoseStack(); ps.mulPose(com.mojang.math.Axis.YP.rotation(-s.tour)); ps.translate(ici.x - s.x, ici.y - s.y, ici.z - s.z); cabrer(ps, lacet, q); disp.setRenderShadow(false); disp.render(v, 0, 0, 0, lacet, pt, ps, RELEVE, 15728880); RELEVE.epurer(); e.peau = RELEVE.q; e.nPeau = RELEVE.n;
		} catch (RuntimeException ex) { if (s.finLe == 0) com.mojang.logging.LogUtils.getLogger().error("[scène] la bête du Chœur ne se dessine pas", ex); e.nPeau = 0; s.finLe = tient ? 0 : Math.max(1, horloge - 100); }
		Teinture.blanc = 0; disp.setRenderShadow(mc.options.entityShadows().get());
		if (tient) { v.deathTime = mort; v.hurtTime = mal; v.yBodyRot = a; v.yBodyRotO = b; v.yHeadRot = c; v.yHeadRotO = d; v.setYRot(h); v.yRotO = g; }
	}
	/** Sa taille, et son corps qui se cabre en gardant les pattes arrière au sol. */
	private static void cabrer(PoseStack ps, float lacet, float[] q) { ps.mulPose(com.mojang.math.Axis.YP.rotationDegrees(-lacet)); ps.mulPose(com.mojang.math.Axis.XP.rotation(-q[4])); ps.mulPose(com.mojang.math.Axis.YP.rotationDegrees(lacet)); ps.scale(q[3], q[3], q[3]); }

	// ------------------------------------------------------------ le sacre et les capitales
	private static boolean sacre(int genre) { return genre >= Scene.CAPITALE && genre <= Scene.CONSECRATION || chantier(genre); }
	/** La balise consacrée et les huit améliorations : mêmes règles que les capitales. */
	private static boolean chantier(int genre) { return genre >= Scene.BALISE && genre < Scene.CIEL; }
	private static boolean nuit(int genre) { return genre == Scene.CAPITALE_ECHO || genre >= Scene.AGRANDIR_ECHO; }
	private static float loin(int genre, float t) { return chantier(genre) ? SceneAmelioration.vide(genre, t) : SceneCapitale.vide(genre, t); }
	private static boolean capitale(int genre) { return genre == Scene.CAPITALE || genre == Scene.CAPITALE_ECHO || chantier(genre); }
	/** Le joueur est à l'origine, l'étendard (ou le piédestal) devant lui. pente : sa hauteur au-dessus de l'origine, ou celle du dessus du piédestal. */
	private static void sacrer(EnCours s, ClientLevel l, ScenePaquet m) {
		s.pose = true; s.cap = m.cap(); s.tour = -m.cap() * Mth.DEG_TO_RAD; s.e.objet = SceneClient::objet; s.e.pente = 0;
		if (capitale(s.genre)) { Vec3 c = monde(s, new Vector3f(0, 0, s.genre == Scene.BALISE ? SceneBalise.ZT : Cite.CC)); s.reso = BlockPos.containing(c.x, s.y + m.pente() + .1, c.z); var moi = Minecraft.getInstance().player; s.vide = moi != null && ScenePaquet.emporte(new Vec3(s.x, s.y, s.z), moi.position());
			if (s.genre == Scene.CAPITALE_ECHO) s.e.terres = new SceneJugement.Terre[] {lire(l, s.reso, fr.chatmort.airain.AirainMod.BLOC_ECHO_ITEM.get() instanceof net.minecraft.world.item.BlockItem b ? b.getBlock().defaultBlockState() : l.getBlockState(s.reso))}; }
		else { s.ech = Mth.clamp(m.force(), .3f, 1); s.e.force = 1; s.e.coeur = m.pente() / s.ech; s.reso = BlockPos.containing(monde(s, new Vector3f(0, .1f, SceneConsecration.Z0))); }
		if (SceneAmelioration.forge(s.genre)) equiper(s, l);
		sol(s, l, new BlockPos(Mth.floor(s.x), Mth.floor(s.y - .05), Mth.floor(s.z))); SCENES.removeIf(q -> sacre(q.genre) && s.reso.equals(q.reso)); SCENES.add(s);
	}
	/** L'instant de la consécration en cours sur ce piédestal, ou -1. */
	public static float consacre(BlockPos b, float pt) { if (!SCENES.isEmpty()) for (EnCours s : SCENES) if (s.genre == Scene.CONSECRATION && b.equals(s.reso)) { float t = s.t(pt); return t > s.scene.duree() ? -1 : t; } return -1; }
	/** Le sol des deux capitales : pierre noire polie pour l'Empire, eau noire pour l'Écho (elle laisse voir ce qui est dessiné sous elle). */
	private static void parterre(EnCours s, PoseStack ps, net.minecraft.client.renderer.MultiBufferSource.BufferSource buf, Vec3 cam, float[] loin, float k) {
		boolean eau = nuit(s.genre); var type = eau ? Lumieres.CIEL : Lumieres.SOL; VertexConsumer v = buf.getBuffer(type); var m = ps.last(); float[] r = {0, 12, 30, 60, 100, 150, 220, 320}, c = eau ? new float[] {.035f, .024f, .1f} : new float[] {.06f, .043f, .036f}; float x = (float) (s.x - cam.x), y = (float) (s.y - cam.y), z = (float) (s.z - cam.z);
		for (int i = 0; i + 1 < r.length; i++) for (int j = 0; j < 48; j++) for (int q = 0; q < 4; q++) { float a = (j + (q == 1 || q == 2 ? 1 : 0)) / 48f * Mth.TWO_PI, d = q > 1 ? r[i + 1] : r[i], f = SceneJugement.S(60, 320, d); v.addVertex(m, x + Mth.sin(a) * d, y, z + Mth.cos(a) * d).setColor(Mth.lerp(f, c[0], loin[0]), Mth.lerp(f, c[1], loin[1]), Mth.lerp(f, c[2], loin[2]), k); }
		buf.endBatch(type);
	}
	/** L'étendard vient avec les joueurs, tissu compris, posé sur le même sol qu'eux. */
	private static void etendard(EnCours s, PoseStack ps, net.minecraft.client.renderer.MultiBufferSource.BufferSource buf, Vec3 cam, float pt, int lumiere) {
		var mc = Minecraft.getInstance(); double dy = (s.y - s.reso.getY()) * SceneJugement.S(0, .9f, vide(s, s.t(pt)));
		if (s.genre == Scene.BALISE) { var be = mc.level.getBlockEntity(s.reso); var r = be == null ? null : mc.getBlockEntityRenderDispatcher().getRenderer(be); if (r != null) { ps.pushPose(); ps.translate(s.reso.getX() - cam.x, s.reso.getY() + dy - cam.y, s.reso.getZ() - cam.z); r.render(be, pt, ps, buf, lumiere, net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY); ps.popPose(); } return; }
		for (int i = 0; i < 24; i++) { BlockPos p = s.reso.above(i); BlockState e = mc.level.getBlockState(p); if (!(e.getBlock() instanceof fr.chatmort.airain.fondation.FondationBlock) && !(e.getBlock() instanceof fr.chatmort.airain.fondation.GrandEtendardBlock)) break;
			ps.pushPose(); ps.translate(p.getX() - cam.x, p.getY() + dy - cam.y, p.getZ() - cam.z); mc.getBlockRenderer().renderSingleBlock(e, ps, buf, lumiere, net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY, ModelData.EMPTY, null);
			var be = mc.level.getBlockEntity(p); var r = be == null ? null : mc.getBlockEntityRenderDispatcher().getRenderer(be); if (r != null) r.render(be, pt, ps, buf, lumiere, net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY); ps.popPose(); }
	}

	// ------------------------------------------------------------ l'avant-poste rallumé, le relais apaisé
	private static boolean balisage(int genre) { return genre == Scene.POSTE || genre == Scene.RELAIS; }
	/** Le joueur est à l'origine, le centre de la structure à e.force blocs devant lui. voisins : {couleurs de la base : fond, second fond, ornement ; limite de la zone}. */
	private static void baliser(EnCours s, ClientLevel l, ScenePaquet m) {
		s.pose = true; s.cap = m.cap(); s.tour = -m.cap() * Mth.DEG_TO_RAD; s.e.tour = s.tour; s.e.objet = SceneClient::objet; s.e.donnees = new int[] {m.cible(), m.voisins()[0], m.voisins()[1], m.voisins()[2]}; s.e.limite = m.voisins()[3];
		Vec3 c = monde(s, new Vector3f(0, 0, s.e.force)); BlockPos b = BlockPos.containing(c.x, s.y - .05, c.z); sol(s, l, b); relever(s, l, b); SCENES.removeIf(q -> q.genre == s.genre && q.lanceur == s.lanceur); SCENES.add(s);
	}
	/** Les vraies vitres, lampes, bannières, comptoirs et cristaux de la zone, que la scène fera briller. */
	private static void relever(EnCours s, ClientLevel l, BlockPos b) {
		boolean poste = s.genre == Scene.POSTE; int r = 48; List<float[]> v = new ArrayList<>(), ban = new ArrayList<>(), com = new ArrayList<>(); java.util.function.Predicate<BlockState> voulu = e -> sorte(e, poste) >= 0;
		for (int cx = b.getX() - r >> 4; cx <= b.getX() + r >> 4; cx++) for (int cz = b.getZ() - r >> 4; cz <= b.getZ() + r >> 4; cz++) { if (!l.hasChunk(cx, cz)) continue; var ch = l.getChunk(cx, cz);
			if (poste) for (var be : ch.getBlockEntities().values()) { BlockPos p = be.getBlockPos(); if (ban.size() < 24 && be instanceof fr.chatmort.airain.fondation.FondationBlockEntity) ban.add(point(s, p, 0)); else if (com.size() < 12 && BuiltInRegistries.BLOCK.getKey(be.getBlockState().getBlock()).getPath().contains("vendor")) com.add(point(s, p, 0)); }
			for (int y = b.getY() - 16 >> 4; y <= b.getY() + 48 >> 4; y++) { int i = l.getSectionIndexFromSectionY(y); if (i < 0 || i >= ch.getSectionsCount()) continue; var sec = ch.getSection(i); if (sec.hasOnlyAir() || !sec.maybeHas(voulu)) continue;
				for (int k = 0; k < 4096; k++) { int x = k & 15, z = k >> 4 & 15, h = k >> 8, q = sorte(sec.getBlockState(x, h, z), poste); if (q >= 0) v.add(point(s, new BlockPos((cx << 4) + x, (y << 4) + h, (cz << 4) + z), q)); } } }
		if (v.size() > 600) { java.util.Collections.shuffle(v, new java.util.Random(5)); v.sort((p, q) -> Boolean.compare(q[3] == 1, p[3] == 1)); v = v.subList(0, 600); }
		s.e.lampes = v.toArray(new float[0][]); s.e.bannieres = ban.toArray(new float[0][]); s.e.comptoirs = com.toArray(new float[0][]);
	}
	private static float[] point(EnCours s, BlockPos p, int sorte) { Vector3f v = local(s, Vec3.atCenterOf(p)); return new float[] {v.x, v.y, v.z, sorte}; }
	private static int sorte(BlockState e, boolean poste) {
		if (!poste) return e.is(net.minecraft.world.level.block.Blocks.AMETHYST_BLOCK) ? 2 : e.getBlock() instanceof net.minecraft.world.level.block.AmethystClusterBlock ? 3 : -1;
		if (e.isAir()) return -1; if (e.getBlock() instanceof net.minecraft.world.level.block.CopperBulbBlock) return 1; String n = BuiltInRegistries.BLOCK.getKey(e.getBlock()).getPath();
		return n.contains("lamp") || n.contains("lantern") ? 1 : !n.endsWith("pane") && (n.contains("framed_glass") || n.endsWith("_window") || n.contains("airain_glass") || n.contains("leaded")) ? 0 : -1;
	}

	// ------------------------------------------------------------ les deux scènes du choix final
	// ------------------------------------------------------------ l'assaut de la balise
	private static boolean siege(int genre) { return genre >= Scene.SIEGE && genre <= Scene.VICTOIRE; }
	private static void assieger(EnCours s, ClientLevel l, int[] donnees) {
		s.pose = true; s.tour = 0; sol(s, l, new BlockPos(Mth.floor(s.x), Mth.floor(s.y - .05), Mth.floor(s.z))); s.e.loin = paysage(s, l); s.e.donnees = donnees;
		if (s.genre != Scene.FOREUSES) border(s, l);
		else { s.e.terres = new SceneJugement.Terre[donnees.length]; for (int i = 0; i < donnees.length; i++) { float[] f = SceneSiege.lire(donnees[i]); s.e.terres[i] = lire(l, BlockPos.containing(s.x - .5 + f[0], s.y + f[1] - .5, s.z - .5 + f[2])); } }
		if (s.genre == Scene.VICTOIRE) for (EnCours q : SCENES) if (q.genre == Scene.SIEGE && q.meme(s)) s.e.phare = q.e.phare;
		SCENES.removeIf(q -> q.meme(s) && (q.genre == s.genre || s.genre == Scene.VICTOIRE && siege(q.genre)));       // la victoire reprend la muraille à son compte
		if (s.genre == Scene.SIEGE) SCENES.add(0, s); else SCENES.add(s);
	}
	/** Appelé à chaque tick par une balise en alerte : sa muraille reste debout tant que dure l'assaut. depuis : âge de l'alerte, en ticks. */
	public static void siege(BlockPos b, int rayon, int depuis, float angle, float avant) {
		var l = Minecraft.getInstance().level; if (l == null || l != monde || rayon <= 0) return;
		EnCours s = null; double x = b.getX() + .5, z = b.getZ() + .5;
		for (EnCours q : SCENES) if (siege(q.genre) && q.x == x && q.z == z && Math.abs(q.y - b.getY()) < .1) { if (q.genre == Scene.VICTOIRE) return; if (q.genre == Scene.SIEGE) s = q; }
		if (s == null) { s = new EnCours(new ScenePaquet(Scene.SIEGE, 0, false, -1, -1, 0, x, b.getY(), z, 180, rayon, 0, new int[0]), horloge - depuis); assieger(s, l, new int[0]); }
		s.vuLe = horloge; s.finLe = 0; s.angle = angle; s.angleAvant = avant;
	}
	/** Le sol au pied de la muraille, lissé pour qu'elle coure d'un trait sur les bosses et les arbres. */
	private static void border(EnCours s, ClientLevel l) {
		float R = SceneSiege.rayon(s.e); int n = Math.round(Mth.TWO_PI * R / 2.5f); float[] h = new float[n], q = new float[n]; float der = 0;
		for (int k = 0; k < 2; k++) for (int i = 0; i < n; i++) { float a = i / (float) n * Mth.TWO_PI, y = s.e.loin.y((float) Math.sin(a) * R, (float) Math.cos(a) * R); if (Float.isNaN(y)) y = der; h[i] = der = y; }
		float[] v = new float[7]; for (int i = 0; i < n; i++) { for (int j = 0; j < 7; j++) v[j] = h[(i + j - 3 + n) % n]; Arrays.sort(v); q[i] = v[3]; }
		float[] b = new float[n + 1]; for (int i = 0; i <= n; i++) b[i] = (q[(i + n - 1) % n] + 2 * q[i % n] + q[(i + 1) % n]) / 4;
		s.e.bord = b; s.bordLe = horloge;
	}
	private static SceneJugement.Sol paysage(EnCours s, ClientLevel l) {
		return (x, z) -> {
			float c = Mth.cos(s.tour), n = Mth.sin(s.tour); int bx = Mth.floor(s.x + x * c + z * n), bz = Mth.floor(s.z - x * n + z * c);
			if (!l.hasChunk(bx >> 4, bz >> 4)) return RIEN;
			float y = (float) (l.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, bx, bz) - s.y);
			return Math.abs(y) > 48 ? RIEN : y;
		};
	}
	/** Ce que les scènes d'un même assaut savent les unes des autres, et la place des défenseurs. */
	private static void accorder(EnCours s, float pt) {
		SceneJugement.Etat e = s.e; e.compte = e.perce = -1;
		if (s.genre == Scene.SIEGE) { e.phare = -Mth.lerp(pt, s.angleAvant, s.angle) * .6f * Mth.DEG_TO_RAD; e.sortie = s.finLe == 0 ? 0 : Mth.clamp((horloge - s.finLe + pt) / 24f, 0, 1);
			for (EnCours q : SCENES) if (q.meme(s)) { if (q.genre == Scene.COMPTE) e.compte = q.t(pt); if (q.genre == Scene.FOREUSES) e.perce = q.t(pt); } }
		if (s.genre == Scene.VICTOIRE) { var l = new ArrayList<Vector3f>(); for (var p : monde.players()) if (!p.isSpectator() && Math.hypot(p.getX() - s.x, p.getZ() - s.z) < SceneSiege.rayon(e) + 32) l.add(local(s, p.getPosition(pt))); e.joueurs = l.toArray(new Vector3f[0]); }
	}
	/** Dans l'arène on ressent tout ; au-delà, de moins en moins. */
	private static float distance(EnCours s, Vec3 cam) { double d = Math.sqrt(cam.distanceToSqr(s.x, s.y, s.z)); return (float) (siege(s.genre) ? Math.max(0, d - s.e.force) : d); }

	private static boolean fin(int genre) { return genre == Scene.RALLUMER || genre == Scene.LIBERER; }
	/** La scène reste là où est la machine (ou le résonateur) ; elle se fait plus petite sous un plafond. */
	private static void planter(EnCours s, ClientLevel l, float cap) {
		s.tour = (float) Math.PI - cap * Mth.DEG_TO_RAD; s.pose = true;
		sol(s, l, new BlockPos(Mth.floor(s.x), Mth.floor(s.y - .05), Mth.floor(s.z)));
		var moi = Minecraft.getInstance().player;
		s.vide = moi != null && ScenePaquet.emporte(new Vec3(s.x, s.y, s.z), moi.position());
		s.e.coeur = s.e.pente; s.e.objet = SceneClient::objet; s.e.lanceur.set(0, 0, s.genre == Scene.RALLUMER ? 4.6f : 2.5f);
		var p = new BlockPos.MutableBlockPos(); int h = 2;
		for (; h < 60; h++) { p.set(s.x, s.y + h, s.z); if (!l.getBlockState(p).getCollisionShape(l, p).isEmpty()) break; }
		if (s.vide) return;                                                     // sol plat, ni murs ni plafond : la scène a toute sa taille
		s.e.couvert = h < 60; s.e.place = Mth.clamp((h - 1) / 21f, .35f, 1);
		s.e.loin = paysage(s, l);
	}
	private static final Map<String, SceneJugement.Voxels> OBJETS = new HashMap<>();
	/** Un objet du jeu pixel par pixel, lu dans sa vraie texture ; null s'il n'existe pas. */
	private static SceneJugement.Voxels objet(String id) {
		return OBJETS.computeIfAbsent(id, k -> {
			try (var in = Minecraft.getInstance().getResourceManager().open(ResourceLocation.parse(k).withPath(p -> "textures/item/" + p + ".png")); NativeImage im = NativeImage.read(in)) { return pixels(im); }
			catch (java.io.IOException ex) { return new SceneJugement.Voxels(1, new int[1]); }
		});
	}
	private static SceneJugement.Voxels pixels(NativeImage im) {
		int n = Math.min(im.getWidth(), im.getHeight()); int[] px = new int[n * n];
		for (int y = 0; y < n; y++) for (int x = 0; x < n; x++) { int c = im.getPixelRGBA(x, y); px[y * n + x] = c & 0xFF00FF00 | (c & 255) << 16 | c >> 16 & 255; }
		return new SceneJugement.Voxels(n, px);
	}

	/** Le ciel que veut la scène en cours, et sa force pour celui qui regarde (moins fort de loin). */
	private record Voulu(Scene.Ciel c, float k, float t) {}
	private static Voulu ciel(float pt) {
		Voulu v = null; Vec3 cam = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
		for (EnCours s : SCENES) { float t = s.t(pt); Scene.Ciel c = t > s.scene.duree() ? null : s.scene.ciel(s.e, t); if (c == null) continue;
			float k = Mth.clamp((380 - (float) Math.sqrt(cam.distanceToSqr(s.x, s.y, s.z))) / 160, 0, 1) * (s.finLe == 0 ? 1 : 1 - Mth.clamp((horloge - s.finLe + pt) / 24f, 0, 1)); if (v == null || k >= v.k) v = new Voulu(c, k, t); }
		return v == null || v.k < .01f ? null : v;
	}
	/** Appelé pendant le calcul des lumières du monde : l'aube ou la nuit de la scène éclaire vraiment les blocs. */
	public static void eclairer(float jour, Vector3f c) {
		if (SCENES.isEmpty()) return;
		Voulu v = ciel(1); if (v == null) return;
		float n = Mth.lerp(v.c.nuit() * v.k, 1, Math.min(1, .34f / Math.max(.34f, jour))); float[] l = v.c.lueur();
		c.set(Mth.clamp(c.x * n + l[0] * v.k, 0, 1), Mth.clamp(c.y * n + l[1] * v.k, 0, 1), Mth.clamp(c.z * n + l[2] * v.k, 0, 1));
	}
	/** L'horizon prend la couleur du ciel repeint. */
	public static void brume(ViewportEvent.ComputeFogColor ev) {
		if (SCENES.isEmpty() || ev.getCamera().getFluidInCamera() != net.minecraft.world.level.material.FogType.NONE) return;
		Voulu v = ciel((float) ev.getPartialTick()); var l = Minecraft.getInstance().level; if (v == null || l == null) return;
		float k = v.k * v.c.voile() * l.getBrightness(LightLayer.SKY, ev.getCamera().getBlockPosition()) / 15f; float[] b = v.c.bas();
		ev.setRed(Mth.lerp(k, ev.getRed(), b[0])); ev.setGreen(Mth.lerp(k, ev.getGreen(), b[1])); ev.setBlue(Mth.lerp(k, ev.getBlue(), b[2]));
	}
	public static void champ(ViewportEvent.ComputeFov ev) {
		if (SCENES.isEmpty() || !ev.usedConfiguredFov()) return;
		Plan f = plan((float) ev.getPartialTick()); float vf = f == null ? 0 : f.k;
		float k = Minecraft.getInstance().options.fovEffectScale().get().floatValue(), m = 0; Vec3 cam = ev.getCamera().getPosition();
		for (EnCours s : SCENES) m += s.scene.champ(s.t((float) ev.getPartialTick())) * Mth.clamp(1.5f - distance(s, cam) / 40, 0, 1);
		m += VolClient.champ((float) ev.getPartialTick());
		if (m != 0) ev.setFOV(ev.getFOV() * (1 + m * k * (1 - vf)));
		if (vf > 0) ev.setFOV(Mth.lerp(vf, ev.getFOV(), f.champ));
	}

	private static float[] etoiles;
	/** Repeint le ciel derrière tout le décor : dégradé, étoiles, aurores. */
	private static void ciel(RenderLevelStageEvent ev) {
		var mc = Minecraft.getInstance(); if (mc.level == null || mc.level != monde) return;
		Voulu v = ciel(ev.getPartialTick().getGameTimeDeltaPartialTick(false)); if (v == null || v.c.voile() * v.k < .01f) return;
		repere(ev, () -> peindre(v, v.c.voile() * v.k, 0));
	}
	/** Selon l'étape, le jeu a déjà tourné le repère vers la caméra, ou non : on le tourne au besoin. */
	private static void repere(RenderLevelStageEvent ev, Runnable dessin) {
		var pile = com.mojang.blaze3d.systems.RenderSystem.getModelViewStack(); Matrix4f vue = ev.getModelViewMatrix();
		boolean ajouter = !com.mojang.blaze3d.systems.RenderSystem.getModelViewMatrix().equals(vue, 1e-3f);        // selon l'étape, le jeu a déjà tourné le repère ou non
		if (ajouter) { pile.pushMatrix(); pile.mul(vue); com.mojang.blaze3d.systems.RenderSystem.applyModelViewMatrix(); }
		dessin.run();
		if (ajouter) { pile.popMatrix(); com.mojang.blaze3d.systems.RenderSystem.applyModelViewMatrix(); }
	}
	/** Peint le ciel ; « dessous » : combien de bandes descendent sous l'horizon. */
	private static void peindre(Voulu v, float a, int dessous) {
		var buf = Minecraft.getInstance().renderBuffers().bufferSource(); VertexConsumer c = buf.getBuffer(Lumieres.CIEL);
		float r = 90; float[] h = v.c.haut(), b = v.c.bas();
		for (int j = -3 - dessous; j < 18; j++) for (int i = 0; i < 24; i++) for (int s = 0; s < 4; s++) {
			float y = (j + (s > 1 ? 1 : 0)) / 18f, an = (i + (s == 1 || s == 2 ? 1 : 0)) / 24f * Mth.TWO_PI, el = y * Mth.HALF_PI, q = (float) Math.pow(Math.max(0, Mth.sin(el)), .42);
			c.addVertex(Mth.cos(an) * Mth.cos(el) * r, Mth.sin(el) * r, Mth.sin(an) * Mth.cos(el) * r).setColor(Mth.lerp(q, b[0], h[0]), Mth.lerp(q, b[1], h[1]), Mth.lerp(q, b[2], h[2]), a); }
		buf.endBatch(Lumieres.CIEL);
		if (v.c.etoiles() > .01f || v.c.aurore() > .01f) { c = buf.getBuffer(Lumieres.AURORE);
			if (etoiles == null) { var al = new java.util.Random(7); etoiles = new float[500 * 4]; for (int i = 0; i < 500; i++) { etoiles[i * 4] = al.nextFloat() * Mth.TWO_PI; etoiles[i * 4 + 1] = (float) Math.asin(.06f + al.nextFloat() * .94f); etoiles[i * 4 + 2] = .1f + al.nextFloat() * .13f; etoiles[i * 4 + 3] = .4f + al.nextFloat() * .6f; } }
			float et = v.c.etoiles() * v.k * (dessous > 0 ? a : 1); if (et > .01f) for (int i = 0; i < etoiles.length; i += 4) { float an = etoiles[i], el = etoiles[i + 1], l = etoiles[i + 2], g = et * etoiles[i + 3], ca = Mth.cos(an), sa = Mth.sin(an), ce = Mth.cos(el), se = Mth.sin(el);
				for (int s = 0; s < 4; s++) { float p = s == 0 || s == 3 ? -l : l, q = s < 2 ? -l : l; c.addVertex(ca * ce * r - sa * p - ca * se * q, se * r + ce * q, sa * ce * r + ca * p - sa * se * q).setColor(.87f * g, .9f * g, g, 1); } }
			float au = v.c.aurore() * v.k * (dessous > 0 ? a : 1); if (au > .01f) aurores(c, au, v.t, r);
			buf.endBatch(Lumieres.AURORE); }
	}
	private static float vague(float x, float t) { return Mth.sin(x) + .5f * Mth.sin(x * 2.3f + 1.7f) + .25f * Mth.sin(x * 4.9f + t * .6f); }
	/** Trois rideaux d'aurore, plissés comme dans l'aperçu. */
	private static void aurores(VertexConsumer c, float a, float t, float r) {
		float[] dd = {-.012f, .01f, .03f, .07f, .13f, .22f, .34f, .5f};
		for (int f = 0; f < 3; f++) { int N = 320; float[] px = new float[dd.length * 7], cx = new float[dd.length * 7];
			for (int i = 0; i <= N; i++) { float an = (i % N) / (float) N * Mth.TWO_PI, bas = .24f + .12f * f + .05f * vague(an * 3 + f * 2.1f + t * .25f, t), pli = .55f + .45f * Mth.sin(an * 46 + vague(an * 7 + t * .4f, t) * 5 + f);
				for (int j = 0; j < dd.length; j++) { float d = dd[j], y = Math.min(.995f, bas + d), h = Mth.sqrt(1 - y * y), k = a * (j == 0 || j == dd.length - 1 ? 0 : (float) Math.exp(-d * (7 + f * 2)) * pli), m = Mth.clamp(d * 4 + f * .25f, 0, 1); int o = j * 7;
					cx[o] = Mth.cos(an) * h * r; cx[o + 1] = y * r; cx[o + 2] = Mth.sin(an) * h * r; cx[o + 3] = k * Mth.lerp(m, .15f, .65f); cx[o + 4] = k * Mth.lerp(m, .95f, .3f); cx[o + 5] = k * Mth.lerp(m, .8f, 1); }
				if (i > 0) for (int j = 0; j + 1 < dd.length; j++) { int o = j * 7, n = o + 7; coin(c, px, o); coin(c, cx, o); coin(c, cx, n); coin(c, px, n); }
				float[] z = px; px = cx; cx = z; } }
	}
	private static void coin(VertexConsumer c, float[] p, int o) { c.addVertex(p[o], p[o + 1], p[o + 2]).setColor(Math.min(1, p[o + 3]), Math.min(1, p[o + 4]), Math.min(1, p[o + 5]), 1); }

	/** Place une scène à partir des pieds et de la direction de celui qui frappe. */
	private static void poser(EnCours s, ClientLevel l, Vec3 pied, float cap) {
		boolean suivie = s.genre == Scene.ONDE || iai(s.genre);
		double av = s.genre == Scene.TOURBILLON || s.genre == Scene.TOURBILLON_ECHO ? 0 : suivie ? 4.6 : ScenePaquet.devant(l, pied, cap, avance(s.genre, s.e.force));
		Vec3 o = pied.add(Vec3.directionFromRotation(0, cap).scale(av));
		s.x = o.x; s.z = o.z; s.cap = cap;
		s.tour = suivie || s.genre == Scene.GLAS ? (float) Math.PI - cap * Mth.DEG_TO_RAD : 0;     // le terrain soulevé du Fracas reste aligné sur les blocs
		Vec3 p = suivie ? pied : o;
		double g = dessus(l, Mth.floor(p.x), Mth.floor(pied.y + (suivie ? .3 : 1.3)), Mth.floor(p.z), Mth.floor(pied.y) - 6);
		s.e.auSol = !Double.isNaN(g); s.y = s.e.auSol ? g : pied.y;
		sol(s, l, new BlockPos(Mth.floor(s.x), Mth.floor(s.y - .05), Mth.floor(s.z)));
		s.e.decalX = (float) (Mth.floor(s.x) + .5 - s.x); s.e.decalZ = (float) (Mth.floor(s.z) + .5 - s.z);
	}
	private static boolean iai(int genre) { return genre == Scene.IAI || genre == Scene.IAI_ECHO; }
	/** Distance entre celui qui frappe et le centre du coup. */
	public static double avance(int genre, float force) { return genre == Scene.FRACAS ? 2.7 * force : 6 * force - .4; }

	private static void sol(EnCours s, ClientLevel l, BlockPos b) {
		if (b.equals(s.base)) return;
		s.base = b;
		Arrays.fill(s.sol, INCONNU); Arrays.fill(s.terres, null);
		matiere(s, l, b);
	}

	private static void oublier(ClientLevel l) { film = null; SCENES.clear(); OBJETS.clear(); POINTES.clear(); TENUES.clear(); VolClient.oublier(); monde = l; }
	public static void tick(ClientTickEvent.Post ev) {
		var mc = Minecraft.getInstance();
		if (mc.level != monde) oublier(mc.level);
		if (!mc.isPaused()) horloge++;
		ecouter(); hanter(); ecouteFinie(); VolClient.tic(monde, mc.isPaused());
		SCENES.removeIf(s -> ailes(s.genre) && (monde == null || monde.getEntity(s.lanceur) == null || VolClient.vol(monde.getEntity(s.lanceur)) != s.e.vol));
		SCENES.removeIf(s -> s.t(0) > s.scene.duree() || s.finLe > 0 && horloge - s.finLe > 24);
		for (EnCours s : SCENES) if (s.genre == Scene.SIEGE) {
			if (horloge - s.vuLe > 2 && s.finLe == 0) s.finLe = horloge;               // l'assaut s'arrête sans victoire : la muraille s'éteint
			if (horloge - s.bordLe > 100) border(s, monde);
		}
		passer(mc);
		if (SCENES.isEmpty()) { POINTES.clear(); TENUES.clear(); }
		else if (mc.player != null && emmene()) mc.player.setDeltaMovement(Vec3.ZERO);   // il ne tombe pas, il ne coule pas : le temps est arrêté pour lui aussi
	}

	// ------------------------------------------------------------ lecture du monde
	/** Sous un plafond bas, le ciel d'engrenages se fait plus petit pour tenir dans la salle. */
	private static float plafond(ClientLevel l, BlockPos p) {
		for (int h = 2; h < 16; h++) {
			BlockPos q = p.above(h);
			if (!l.getBlockState(q).getCollisionShape(l, q).isEmpty()) return Mth.clamp((h - .8f) / SceneJugement.HC, .3f, 1);
		}
		return 1;
	}

	/** Dessus du premier bloc plein en descendant depuis « haut », ou NaN. Une paroi plus haute que « haut » ne compte pas comme un sol. */
	private static double dessus(ClientLevel l, int x, int haut, int z, int bas) {
		var p = new BlockPos.MutableBlockPos(x, haut + 1, z);
		if (!l.getBlockState(p).getCollisionShape(l, p).isEmpty()) {
			p.setY(haut);
			if (!l.getBlockState(p).getCollisionShape(l, p).isEmpty()) return Double.NaN;
		}
		for (int y = haut; y >= bas; y--) {
			p.setY(y);
			var f = l.getBlockState(p).getCollisionShape(l, p);
			if (!f.isEmpty()) return y + f.max(Direction.Axis.Y);
		}
		return Double.NaN;
	}

	private static void placer(EnCours s, ClientLevel l, float t, float pt) {
		// la marque suit la cible jusqu'à la chute, puis tout se fige là où l'épée tombe
		if (ailes(s.genre)) { Entity p = l.getEntity(s.lanceur); if (p != null) { Vec3 v = p.getPosition(pt); s.x = v.x; s.y = v.y; s.z = v.z; if (s.e.vol != null) s.e.vol.cadre(pt); } return; }
		if (s.genre == Scene.ECOUTE) { Entity p = l.getEntity(s.lanceur); if (p != null) { Vec3 v = p.getPosition(pt); s.x = v.x; s.y = v.y; s.z = v.z; s.tour = 0; } s.e.sortie = s.finLe == 0 ? 0 : Mth.clamp((horloge - s.finLe + pt) / 8f, 0, 1); s.e.sobre = TOILE.oeil.lengthSquared() > 16 * 16; return; }
		if (s.genre == Scene.HANTE || s.genre == Scene.FAUSSE_NOTE && t < s.scene.fige()) { if (s.bete != null) { Vec3 v = s.bete.getPosition(pt); s.x = v.x; s.z = v.z; double g = dessus(l, Mth.floor(v.x), Mth.floor(v.y + .3), Mth.floor(v.z), Mth.floor(v.y) - 8); s.y = Double.isNaN(g) ? v.y : g; sol(s, l, new BlockPos(Mth.floor(s.x), Mth.floor(s.y - .05), Mth.floor(s.z))); } return; }
		if (s.base != null && (s.pose || t >= s.scene.fige())) return;
		if (s.genre == Scene.ONDE_SCEPTRE) { Entity p = l.getEntity(s.lanceur); if (p != null) { s.e.pente = -p.getViewXRot(pt) * Mth.DEG_TO_RAD; planter(s, l, p.getPosition(pt), p.getViewYRot(pt)); if (!p.onGround()) s.y = Math.max(s.y, p.getPosition(pt).y - .5); } return; }
		if (s.genre != Scene.JUGEMENT) {
			Entity p = l.getEntity(s.lanceur);
			if (p == null) return;
			Vec3 pied = p.getPosition(pt); float cap = p.getViewYRot(pt);
			Entity but = s.genre == Scene.ONDE ? l.getEntity(s.cible) : null;
			if (but != null && but.isAlive()) { Vec3 d = but.getPosition(pt).subtract(pied); if (d.horizontalDistanceSqr() > .3) cap = (float) (Mth.atan2(-d.x, d.z) * Mth.RAD_TO_DEG); }
			poser(s, l, pied, cap);
			return;
		}
		Entity c = l.getEntity(s.cible);
		double ty = s.y;
		if (c != null) { Vec3 p = c.getPosition(pt); s.x = p.x; s.z = p.z; ty = p.y; }
		int bx = Mth.floor(s.x), bz = Mth.floor(s.z), by = Mth.floor(ty + .3);
		double g = dessus(l, bx, by, bz, by - 8);
		s.e.auSol = !Double.isNaN(g);
		s.y = s.e.auSol ? g : ty;
		sol(s, l, new BlockPos(bx, Mth.floor(s.y - .05), bz));
	}

	/** Autour de la table, les étagères ne portent pas le sceau : il passe dessous. Pareil pour les cristaux de l'archive. */
	private static float autour(EnCours s, float h) { return s.genre == Scene.LIVRAISON && h > .5f ? -.125f : s.genre == Scene.PRESSE && h > .4f ? 0 : h; }
	private static float hauteur(EnCours s, ClientLevel l, float x, float z) {
		if (s.vide) return 0;
		float c = Mth.cos(s.tour), n = Mth.sin(s.tour);
		int bx = Mth.floor(s.x + x * c + z * n), bz = Mth.floor(s.z - x * n + z * c), i = bx - s.base.getX() + s.large, j = bz - s.base.getZ() + s.large;
		if (i < 0 || j < 0 || i >= s.cote || j >= s.cote) return RIEN;
		float v = s.sol[i * s.cote + j];
		if (v == INCONNU) {
			if (!l.hasChunk(bx >> 4, bz >> 4)) return RIEN;                       // pas encore arrivé du serveur : on relira
			double h = dessus(l, bx, s.base.getY() + 3, bz, s.base.getY() - 3);
			v = s.sol[i * s.cote + j] = Double.isNaN(h) ? RIEN : (float) (h - s.base.getY());
		}
		return (float) (v + s.base.getY() - s.y);
	}

	/** Le bloc de chaque colonne : le terrain qui se soulève garde son herbe, sa pierre ou son plancher. */
	private static SceneJugement.Terre terre(EnCours s, ClientLevel l, float x, float z) {
		float h = hauteur(s, l, x, z), c = Mth.cos(s.tour), n = Mth.sin(s.tour);
		int bx = Mth.floor(s.x + x * c + z * n), bz = Mth.floor(s.z - x * n + z * c), i = (bx - s.base.getX() + s.large) * s.cote + bz - s.base.getZ() + s.large;
		if (Float.isNaN(h) || i < 0 || i >= s.terres.length) return new SceneJugement.Terre(s.e.bloc, s.e.herbe);
		if (s.terres[i] == null) s.terres[i] = lire(l, new BlockPos(bx, Mth.floor(s.y + h - .05), bz));
		return s.terres[i];
	}

	/** Les débris et les dalles prennent la texture du bloc frappé, sa teinte (herbe) et la lumière du lieu. */
	private static void matiere(EnCours s, ClientLevel l, BlockPos b) { var m = lire(l, b); s.e.bloc = m.bloc(); s.e.herbe = m.herbe(); }

	private static SceneJugement.Terre lire(ClientLevel l, BlockPos b) { return lire(l, b, l.getBlockState(b)); }
	private static SceneJugement.Terre lire(ClientLevel l, BlockPos b, BlockState e) {
		var mc = Minecraft.getInstance();
		var modele = mc.getBlockRenderer().getBlockModel(e);
		var cote = modele.getParticleIcon(ModelData.EMPTY);
		var haut = cote;
		float[] herbe = {1, 1, 1};
		var faces = modele.getQuads(e, Direction.UP, RandomSource.create(), ModelData.EMPTY, null);
		if (!faces.isEmpty()) {
			haut = faces.get(0).getSprite();
			if (faces.get(0).isTinted()) { int c = mc.getBlockColors().getColor(e, l, b, faces.get(0).getTintIndex()); herbe = new float[] {(c >> 16 & 255) / 255f, (c >> 8 & 255) / 255f, (c & 255) / 255f}; }
		}
		return new SceneJugement.Terre(new float[][] {{cote.getU0(), cote.getV0(), cote.getU1(), cote.getV1()}, {haut.getU0(), haut.getV0(), haut.getU1(), haut.getV1()}}, herbe);
	}

	private static final Map<Integer, SceneJugement.Voxels> EPEES = new HashMap<>();
	/** L'arme pixel par pixel, lue dans sa vraie texture. */
	private static SceneJugement.Voxels voxels(int arme) {
		return EPEES.computeIfAbsent(arme, a -> {
			ResourceLocation k = BuiltInRegistries.ITEM.getKey(BuiltInRegistries.ITEM.byId(a));
			try (var in = Minecraft.getInstance().getResourceManager().open(k.withPath(p -> "textures/item/" + p + ".png")); NativeImage im = NativeImage.read(in)) {
				int n = Math.min(im.getWidth(), im.getHeight()); int[] px = new int[n * n];
				for (int y = 0; y < n; y++) for (int x = 0; x < n; x++) { int c = im.getPixelRGBA(x, y); px[y * n + x] = c & 0xFF00FF00 | (c & 255) << 16 | c >> 16 & 255; }
				return new SceneJugement.Voxels(n, px);
			} catch (java.io.IOException ex) { return new SceneJugement.Voxels(1, new int[1]); }
		});
	}

	private static final Map<String, float[]> ROUES = new HashMap<>();
	private static float[] roue(String n) {
		return ROUES.computeIfAbsent(n, k -> {
			try (var in = new DataInputStream(Minecraft.getInstance().getResourceManager().open(ResourceLocation.fromNamespaceAndPath("airain", "scene/" + k + ".bin")))) {
				byte[] b = in.readAllBytes(); float[] f = new float[b.length / 4];
				java.nio.ByteBuffer.wrap(b).asFloatBuffer().get(f);
				return f;
			} catch (java.io.IOException ex) { return new float[0]; }
		});
	}

	// ------------------------------------------------------------ la lame tenue (3e personne)
	private static final Map<Integer, Vec3[]> POINTES = new HashMap<>();
	/** La même arme avec son orientation, dans le repère du monde moins « camera ». */
	private record Tenue(Matrix4f m, Vec3 camera) {}
	private static final Map<Integer, Tenue> TENUES = new HashMap<>();
	/** Appelé pendant le rendu de l'arme en main : retient où sont la garde et la pointe. */
	public static void lame(Entity p, PoseStack ps) {
		if (SCENES.isEmpty()) return;
		var mc = Minecraft.getInstance();
		for (EnCours s : SCENES) if (s.lanceur == p.getId()) {
			Vec3 cam = mc.gameRenderer.getMainCamera().getPosition();
			Vector3f a = ps.last().pose().transformPosition(-.06f, .625f, -.25f, new Vector3f()), b = ps.last().pose().transformPosition(-.06f, .625f, s.genre == Scene.FRACAS || s.genre == Scene.GLAS ? -1.75f : -1.05f, new Vector3f());
			POINTES.put(p.getId(), new Vec3[] {cam.add(a.x, a.y, a.z), cam.add(b.x, b.y, b.z)});
			TENUES.put(p.getId(), new Tenue(new Matrix4f(ps.last().pose()).translate(-.06f, .625f, 0).rotateX(-(float) Math.PI / 2), cam));
			return;
		}
	}

	// ------------------------------------------------------------ rendu
	public static void rendu(RenderLevelStageEvent ev) {
		// après les particules et les nuages, sinon ceux-ci s'imprimeraient par-dessus les lumières (en « Fabuleux », le jeu les mélange à part)
		if (!SCENES.isEmpty() && ev.getStage() == RenderLevelStageEvent.Stage.AFTER_SKY) { ciel(ev); return; }
		// dans le vide, on dessine tout à la fin, par-dessus le monde entier, quels que soient les mods qui l'ont dessiné
		boolean vide = false; for (EnCours s : SCENES) vide |= s.vide;
		if (vide) { if (ev.getStage() == RenderLevelStageEvent.Stage.AFTER_LEVEL) repere(ev, () -> scenes(ev)); return; }
		if (SCENES.isEmpty() || ev.getStage() != (Minecraft.useShaderTransparency() ? RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS : RenderLevelStageEvent.Stage.AFTER_WEATHER)) return;
		scenes(ev);
	}

	private static void scenes(RenderLevelStageEvent ev) {
		var mc = Minecraft.getInstance();
		com.mojang.blaze3d.systems.RenderSystem.depthMask(true);
		if (mc.level == null || mc.level != monde) return;
		float pt = ev.getPartialTick().getGameTimeDeltaPartialTick(false);
		var camera = ev.getCamera();
		Vec3 cam = camera.getPosition();
		var buf = mc.renderBuffers().bufferSource();
		PoseStack ps = new PoseStack();
		for (EnCours s : SCENES) if (s.vide) vider(s, ps, buf, cam, pt);
		voile(ps, camera, buf, pt);
		for (EnCours s : SCENES) if (s.vide) presents(s, ps, buf, cam, pt);
		for (EnCours s : SCENES) {
			float t = s.t(pt);
			if (t > s.scene.duree()) continue;
			if (s.genre == Scene.HANTE && (prise(s, pt) || s.bete == null || s.bete.position().distanceToSqr(cam) > 48 * 48)) continue;
			if (ailes(s.genre) && (!(mc.level.getEntity(s.lanceur) instanceof Entity q) || q.isInvisible() || q.distanceToSqr(cam) > 160 * 160)) continue;
			placer(s, mc.level, t, pt);
			SceneJugement.Etat e = s.e;
			e.t = t;
			Entity l = mc.level.getEntity(s.lanceur);
			if (l != null) { e.lanceur.set(local(s, l.getPosition(pt))); if (s.vide) e.lanceur.y = Math.max(0, l.onGround() ? 0 : e.lanceur.y); }
			if (l != null && fin(s.genre)) { Vec3 v = Vec3.directionFromRotation(0, l.getViewYRot(pt)); Vector3f d = new Vector3f((float) v.x, 0, (float) v.z).rotateY(-s.tour); e.cap = (float) Math.atan2(-d.x, -d.z); }
			e.moi = l != null && l == mc.getCameraEntity() && !camera.isDetached();
			Vec3[] lame = e.moi ? null : POINTES.get(s.lanceur);
			e.garde = lame == null ? null : local(s, lame[0]); e.pointe = lame == null ? null : local(s, lame[1]);
			float ec = s.ech; boolean siege = trone(s.genre) && s.genre != Scene.RAPPEL || s.genre == Scene.PRESSE;       // sous le siège lui-même, le sol est celui d'à côté
			e.sol = s.genre == Scene.GRAVURE ? (x, z) -> 0 : (x, z) -> siege && Math.abs(x) * ec < .5f && Math.abs(z) * ec < .5f ? 0 : autour(s, hauteur(s, mc.level, x * ec, z * ec)) / ec;
			e.matiere = (x, z) -> terre(s, mc.level, x * ec, z * ec);
			BlockPos p = BlockPos.containing(s.x, s.y + 1, s.z);
			e.jour = .3f + .7f * Math.max(mc.level.getBrightness(LightLayer.BLOCK, p) / 15f, mc.level.getBrightness(LightLayer.SKY, p) / 15f * mc.level.getSkyDarken(pt));
			List<Vector3f> v = new ArrayList<>();
			for (int i = 0; i < s.voisins.length; i++) {
				Entity n = mc.level.getEntity(s.voisins[i]);
				if (n != null && t < (s.genre == Scene.JUGEMENT && i == 0 ? SceneJugement.V1 + .09f : s.scene.suit(s.e)) && (s.genre == Scene.JUGEMENT || n.isAlive())) s.lieux[i] = n.getPosition(pt);
				if (s.lieux[i] != null) v.add(local(s, s.lieux[i]));
			}
			e.voisins = v.toArray(new Vector3f[0]);
			TOILE.vider();
			TOILE.oeil.set(local(s, cam));
			camera.getLeftVector().negate(TOILE.droite).rotateY(-s.tour); TOILE.haut.set(camera.getUpVector()).rotateY(-s.tour);
			e.arme = arme(s, e, t, camera);
			if (troupe(s.genre)) placerTroupe(s, t, pt);
			if (siege(s.genre)) accorder(s, pt);
			if (s.genre == Scene.SONAR) relever(s, t, pt);
			if (choeur(s.genre)) incarner(s, t, pt, cam, buf);
			if (gardien(s.genre)) suivre(s, t, pt);
			if (s.genre == Scene.GUERRE || s.genre == Scene.RETOUR) { List<Float> c = new ArrayList<>(); for (int i = 0; i < s.voisins.length; i++) if (s.lieux[i] != null) c.add(monde.getEntity(s.voisins[i]) instanceof net.minecraft.world.entity.LivingEntity q ? -Mth.rotLerp(pt, q.yBodyRotO, q.yBodyRot) * Mth.DEG_TO_RAD - s.tour : 0f); e.caps = new float[c.size()]; for (int i = 0; i < e.caps.length; i++) e.caps[i] = c.get(i); }
			if (s.finLe > 0 && gardien(s.genre)) continue;
			// une scène qui échoue s'arrête, elle ne ferme jamais le jeu
			try { s.scene.dessiner(e, TOILE); if (s.genre == Scene.EVEIL) { float b = SceneChoeur.blanc(s.genre, t); SceneChoeur.peau(e, TOILE, b, b * .88f, b * .96f); } } catch (RuntimeException ex) { com.mojang.logging.LogUtils.getLogger().error("[scène] {} arrêtée à {} s", s.genre, t, ex); TOILE.vider(); s.finLe = Math.max(1, horloge - 100); }
			ps.pushPose();
			ps.translate(s.x - cam.x, s.y - cam.y, s.z - cam.z);
			if (s.tour != 0) ps.mulPose(com.mojang.math.Axis.YP.rotation(s.tour));
			if (s.ech != 1) ps.scale(s.ech, s.ech, s.ech);
			// le brouillard du jeu ne ternit pas les scènes au loin (nuages de l'assaut, tracés au sol)
			float brouillard = com.mojang.blaze3d.systems.RenderSystem.getShaderFogStart(); com.mojang.blaze3d.systems.RenderSystem.setShaderFogStart(1e6f);
			for (M m : M.values()) {
				int n = TOILE.n[m.ordinal()];
				if (n == 0) continue;
				float[] d = TOILE.d[m.ordinal()];
				var type = Lumieres.type(m);
				VertexConsumer vc = buf.getBuffer(type);
				boolean nu = Lumieres.nu(m);
				for (int i = 0; i < n; i += 9) {
					vc.addVertex(ps.last(), d[i], d[i + 1], d[i + 2]);
					float a = d[i + 8];
					if (Lumieres.eclat(m)) vc.setColor(d[i + 5] * a, d[i + 6] * a, d[i + 7] * a, 1);        // lumière pure : l'opacité est dans la couleur
					else vc.setColor(d[i + 5], d[i + 6], d[i + 7], a);
					if (!nu) vc.setUv(d[i + 3], d[i + 4]);
					if (Lumieres.decalque(m)) vc.setLight(15728880).setNormal(0, 1, 0);
				}
				buf.endBatch(type);
			}
			if (s.genre == Scene.GRAVURE && s.finLe == 0) GravureClient.dessiner(e, ps, buf);
			com.mojang.blaze3d.systems.RenderSystem.setShaderFogStart(brouillard);
			ps.popPose();
		}
	}

	private static Vector3f local(EnCours s, Vec3 p) { return new Vector3f((float) (p.x - s.x), (float) (p.y - s.y), (float) (p.z - s.z)).rotateY(-s.tour).div(s.ech); }

	// ------------------------------------------------------------ choix final : le vide
	/** De 0 (le vrai décor) à 1 (plus rien autour) : le décor se dissout au début et revient quand tout est fini. */
	private static float vide(EnCours s, float t) { return s.vide && capitale(s.genre) ? loin(s.genre, t) : s.vide ? SceneJugement.S(.05f, .9f, t) * (1 - SceneJugement.S(s.scene.duree() - 1.5f, s.scene.duree() - .1f, t)) : 0; }
	/** Vrai tant que le joueur est dans le vide : il regarde où il veut, mais ne marche pas et ne casse rien à l'aveugle. */
	public static boolean ailleurs() { for (EnCours s : SCENES) if (vide(s, s.t(0)) > .02f || s.vide && capitale(s.genre) && s.t(0) < (chantier(s.genre) ? s.scene.duree() - .8f : SceneCapitale.FIN)) return true; return emmene() || enFilm(); }

	/** Recouvre le monde d'un ciel et d'un sol nus, puis oublie sa profondeur : plus aucun mur ne cache la scène. */
	private static void vider(EnCours s, PoseStack ps, net.minecraft.client.renderer.MultiBufferSource.BufferSource buf, Vec3 cam, float pt) {
		float t = s.t(pt), k = vide(s, t); Scene.Ciel c = t > s.scene.duree() ? null : s.scene.ciel(t);
		if (k < .004f || c == null) return;
		peindre(new Voulu(c, 1, t), k, 15);
		com.mojang.blaze3d.systems.RenderSystem.clearDepth(1); com.mojang.blaze3d.systems.RenderSystem.clear(256, Minecraft.ON_OSX);
		if (capitale(s.genre)) { parterre(s, ps, buf, cam, c.bas(), k); return; }
		VertexConsumer v = buf.getBuffer(Lumieres.SOL); var m = ps.last();
		float[] h = c.bas(), l = c.lueur(); float x0 = (float) (Mth.floor(s.x) - cam.x), z0 = (float) (Mth.floor(s.z) - cam.z), y = (float) (s.y - cam.y); int D = 44;
		// des dalles d'un bloc, visibles autour des joueurs, qui se fondent dans la couleur de l'horizon
		for (int i = -D; i < D; i++) for (int j = -D; j < D; j++) {
			float r = Mth.sqrt((i + .5f) * (i + .5f) + (j + .5f) * (j + .5f)), f = SceneJugement.S(5, D - 2, r), g = 1 + (1 - f) * (((i * 73856093 ^ j * 19349663) >>> 4 & 15) / 15f - .5f) * .22f;
			for (int q = 0; q < 4; q++) v.addVertex(m, x0 + i + (q == 1 || q == 2 ? 1 : 0), y, z0 + j + (q > 1 ? 1 : 0)).setColor(teinte(h[0], l[0], f, g), teinte(h[1], l[1], f, g), teinte(h[2], l[2], f, g), k);
		}
		for (int q = 0; q < 4; q++) { float[][] p = {{-D, -D}, {D, -D}, {D, D}, {-D, D}}; float[] a = p[q], b = p[(q + 1) % 4];
			v.addVertex(m, x0 + a[0], y, z0 + a[1]).setColor(h[0], h[1], h[2], k); v.addVertex(m, x0 + b[0], y, z0 + b[1]).setColor(h[0], h[1], h[2], k);
			v.addVertex(m, x0 + b[0] * 5, y, z0 + b[1] * 5).setColor(h[0], h[1], h[2], k); v.addVertex(m, x0 + a[0] * 5, y, z0 + a[1] * 5).setColor(h[0], h[1], h[2], k); }
		buf.endBatch(Lumieres.SOL);
	}
	private static float teinte(float horizon, float lueur, float f, float g) { return Mth.clamp(Mth.lerp(f, horizon * .42f + lueur * .22f + .02f, horizon) * g, 0, 1); }

	/** Ce qui vient avec les joueurs dans le vide : eux-mêmes, et la machine ou le résonateur. */
	private static void presents(EnCours s, PoseStack ps, net.minecraft.client.renderer.MultiBufferSource.BufferSource buf, Vec3 cam, float pt) {
		var mc = Minecraft.getInstance(); if (vide(s, s.t(pt)) < .004f) return;
		int lumiere = net.minecraft.client.renderer.LightTexture.pack(8, 15); BlockPos b = BlockPos.containing(s.x, s.y + .1, s.z);
		com.mojang.blaze3d.platform.Lighting.setupLevel();
		// Chœur : le résonateur s'enfonce dans l'eau noire une fois sa note partie, et remonte à la fin
		float fond = 0; if (choeur(s.genre)) { float t = s.t(pt); b = s.reso == null ? null : s.reso.below(); fond = -2.4f * SceneJugement.S(2.4f, 3.1f, t) * (1 - SceneJugement.S(12.05f, 12.6f, t)); }
		if (capitale(s.genre)) { etendard(s, ps, buf, cam, pt, lumiere); b = null; }
		if (b != null) for (int i = 0; i < 2; i++) { BlockPos p = b.above(i); BlockState e = mc.level.getBlockState(p);
			if (!(e.getBlock() instanceof fr.chatmort.airain.choix.MachineEmpereurBlock) && !e.is(net.minecraft.world.level.block.Blocks.LODESTONE) && !e.is(net.minecraft.world.level.block.Blocks.REINFORCED_DEEPSLATE)) continue;
			ps.pushPose(); ps.translate(p.getX() - cam.x, p.getY() + fond - cam.y, p.getZ() - cam.z);
			mc.getBlockRenderer().renderSingleBlock(e, ps, buf, lumiere, net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY, ModelData.EMPTY, null); ps.popPose(); }
		var d = mc.getEntityRenderDispatcher(); d.setRenderShadow(false);
		boolean detachee = mc.gameRenderer.getMainCamera().isDetached(); Vec3 o = new Vec3(s.x, s.y, s.z);
		for (var p : mc.level.players()) { Vec3 v = p.getPosition(pt);
			if (p == mc.getCameraEntity() && !detachee || p.isSpectator() || !ScenePaquet.emporte(o, v)) continue;
			var porte = deshabiller(s, p, s.t(pt));
			try { d.render(p, v.x - cam.x, (p.onGround() ? s.y : Math.max(s.y, v.y)) - cam.y, v.z - cam.z, p.getViewYRot(pt), pt, ps, buf, lumiere); } finally { if (porte != null) rhabiller(p, porte); } }
		buf.endBatch(); d.setRenderShadow(mc.options.entityShadows().get());
	}

	// forges de garnison : l'équipement quitte le joueur, passe à la forge (ou sous l'aiguille) et lui revient pièce par pièce ; à l'image seulement
	private static final String[] PIECES = {"boots", "leggings", "chestplate", "helmet"};
	private static void equiper(EnCours s, ClientLevel l) {
		boolean echo = s.genre == Scene.FORGE_ECHO; s.e.tenue = new String[5]; if (!(l.getEntity(s.lanceur) instanceof net.minecraft.world.entity.player.Player p)) return;
		for (int i = 0; i < 4; i++) { var o = p.getInventory().armor.get(i); if (!o.isEmpty()) { s.e.tenue[i] = BuiltInRegistries.ITEM.getKey(o.getItem()).toString(); if (s.e.objet.apply(s.e.tenue[i]).n == 0) s.e.tenue[i] = null; } }
		for (int i = 0; i < 9; i++) { var o = p.getInventory().items.get(i); if (o.getItem() instanceof fr.chatmort.airain.armure.ArmeItem) { s.e.tenue[4] = BuiltInRegistries.ITEM.getKey(o.getItem()).toString(); break; } }
	}
	private static net.minecraft.world.item.ItemStack[] deshabiller(EnCours s, net.minecraft.world.entity.player.Player p, float t) {
		if (!SceneAmelioration.forge(s.genre) || s.lanceur != p.getId() || t < 1.15f || t > s.scene.duree() - 1.3f) return null;
		var inv = p.getInventory(); var r = new net.minecraft.world.item.ItemStack[5]; boolean echo = s.genre == Scene.FORGE_ECHO;
		for (int i = 0; i < 5; i++) { boolean la = t >= SceneAmelioration.habille(s.genre, i); var vrai = i < 4 ? inv.armor.get(i) : inv.getSelected(); r[i] = vrai; var o = net.minecraft.world.item.ItemStack.EMPTY;
			if (la) { String n = s.e.tenue.length > i ? s.e.tenue[i] : null; if (i < 4 && n != null && !vrai.isEmpty()) o = vrai; else o = new net.minecraft.world.item.ItemStack(BuiltInRegistries.ITEM.get(net.minecraft.resources.ResourceLocation.parse(n != null ? n : "airain:" + (echo ? "arcane_" : "imperial_") + (i < 4 ? PIECES[i] : echo ? "katana" : "sword")))); }
			if (i < 4) inv.armor.set(i, o); else inv.items.set(inv.selected, o); }
		return r;
	}
	private static void rhabiller(net.minecraft.world.entity.player.Player p, net.minecraft.world.item.ItemStack[] r) { var inv = p.getInventory(); for (int i = 0; i < 4; i++) inv.armor.set(i, r[i]); inv.items.set(inv.selected, r[4]); }

	/** Le monde s'assombrit derrière les grandes lumières, moins fort pour ceux qui regardent de loin. */
	private static void voile(PoseStack ps, net.minecraft.client.Camera c, net.minecraft.client.renderer.MultiBufferSource.BufferSource buf, float pt) {
		float a = 0; Vec3 cam = c.getPosition();
		for (EnCours s : SCENES) a = Math.max(a, s.scene.voile(s.e, s.t(pt)) * Mth.clamp(1.5f - distance(s, cam) / 40, 0, 1));
		if (a < .004f) return;
		VertexConsumer v = buf.getBuffer(Lumieres.VOILE);
		Vector3f d = c.getLookVector(), g = c.getLeftVector(), h = c.getUpVector();
		for (int i = 0; i < 4; i++) { float x = i == 0 || i == 3 ? -4 : 4, y = i < 2 ? -4 : 4; v.addVertex(ps.last(), d.x + g.x * x + h.x * y, d.y + g.y * x + h.y * y, d.z + g.z * x + h.z * y).setColor(.02f, .016f, .05f, a); }
		buf.endBatch(Lumieres.VOILE);
	}

	/** L'arme tenue, dans le repère de la scène : lue sur le corps du joueur, ou placée devant les yeux à la 1re personne. */
	private static Matrix4f arme(EnCours s, SceneJugement.Etat e, float t, net.minecraft.client.Camera c) {
		if (e.moi) {
			if (!cache(s.genre, t)) return null;
			Vector3f d = TOILE.droite, h = TOILE.haut, a = d.cross(h, new Vector3f());
			Matrix4f m = new Matrix4f(d.x, d.y, d.z, 0, h.x, h.y, h.z, 0, a.x, a.y, a.z, 0, TOILE.oeil.x, TOILE.oeil.y, TOILE.oeil.z, 1);
			float im = s.genre == Scene.FRACAS ? SceneFracas.IM : SceneGlas.CO[0], l = SceneJugement.S(0, .15f, t), b = Pinceau.vite(Mth.clamp((t - im + .19f) / .19f, 0, 1)) * (1 - SceneJugement.S(2.5f, 3.05f, t));
			if (s.genre == Scene.FRACAS) return m.translate(.1f, Mth.lerp(b, .15f, -.75f), -1.25f).rotateX(Mth.lerp(b, -.05f, -1.72f)).rotateZ(.03f);
			return m.translate(.34f, Mth.lerp(b, -.35f, -.1f), -1.1f).rotateX(Mth.lerp(b, -.1f, -2.5f)).rotateZ(.05f * l);
		}
		Tenue h = TENUES.get(s.lanceur);
		if (h == null) return null;
		return new Matrix4f().rotateY(-s.tour).translate((float) (h.camera.x - s.x), (float) (h.camera.y - s.y), (float) (h.camera.z - s.z)).mul(h.m);
	}
	/** À la 1re personne, pendant ces moments, l'arme est dessinée par la scène et non par le jeu. */
	private static boolean cache(int genre, float t) { return genre == Scene.FRACAS || genre == Scene.GLAS ? t < 3.05f : genre == Scene.TOURBILLON && t > .1f && t < SceneTourbillon.DP || genre == Scene.TOURBILLON_ECHO && t > .2f && t < SceneTourbillonEcho.RATTRAPE; }

	public static void main(net.neoforged.neoforge.client.event.RenderHandEvent ev) {
		if (enFilm()) { ev.setCanceled(true); return; }
		if (!SCENES.isEmpty() && VolClient.sansMains(ev.getPartialTick())) { ev.setCanceled(true); return; }
		if (SCENES.isEmpty() || ev.getHand() != net.minecraft.world.InteractionHand.MAIN_HAND) return;
		var p = Minecraft.getInstance().player;
		if (p != null && sousPresse(p)) { ev.setCanceled(true); return; }
		for (EnCours s : SCENES) if (p != null && s.lanceur == p.getId() && cache(s.genre, s.t(ev.getPartialTick()))) { ev.setCanceled(true); return; }
	}

	// ------------------------------------------------------------ l'Écho : le corps qui se brise, le corps qui flotte
	/** Iai de l'Écho : le joueur a volé en éclats, on ne voit plus que ses reflets. */
	public static boolean brise(Entity p, float pt) {
		if (VolClient.vol(p, pt) instanceof Vol v && v.envole()) return true;
		for (EnCours s : SCENES) if (s.genre == Scene.RAPPEL && s.t(pt) > SceneTrone.TA + .5f && tient(s, p, s.t(pt)) || s.genre == Scene.RETOUR && s.lanceur == p.getId() && s.t(pt) < SceneTrone.TC + .15f) return true;
		for (EnCours s : SCENES) if (s.genre == Scene.IAI_ECHO && s.pose && s.lanceur == p.getId()) { float t = s.t(pt); if (t > SceneIaiEcho.D && t < SceneIaiEcho.REVIENT) return true; }
		return false;
	}
	/** Tourbillon de l'Écho : hauteur où le joueur flotte dans sa tour (à l'image seulement), jamais plus haut que le plafond, et rien s'il en sort. */
	public static float vol(Entity p, float pt) {
		float h = 0;
		for (EnCours s : SCENES) if (s.genre == Scene.TOURBILLON_ECHO && s.lanceur == p.getId()) { Vec3 v = p.getPosition(pt);
			h = Math.max(h, SceneTourbillonEcho.vol(s.t(pt)) * (1 - SceneJugement.S(.8f, 2.5f, (float) Math.hypot(v.x - s.x, v.z - s.z)))); }
		for (EnCours s : SCENES) if ((s.genre == Scene.RAPPEL || s.genre == Scene.RETOUR) && tient(s, p, s.t(pt))) h = Math.max(h, SceneTrone.vol(s.genre, s.t(pt)));
		if (h < .005f) return 0;
		var b = p.getBoundingBox().deflate(.05, 0, .05); float libre = 0;
		while (libre < h && p.level().noCollision(p, b.move(0, libre + (libre < 10 ? .13 : .5), 0))) libre += libre < 10 ? .125f : .5f;
		return Math.min(h, libre);
	}

	/** La vue du joueur accompagne sa scène : elle se retourne après la ruée, se lève vers l'éclipse ou la tour (sauf si les effets de distorsion sont à zéro). */
	private static void retourner(float pt, float k) {
		var p = Minecraft.getInstance().player;
		if (p == null || k <= 0) return;
		// Chœur : tous ceux qui sont dans le vide se tournent doucement vers la portée, puis regardent où ils veulent
		for (EnCours s : SCENES) if (s.vide && (joue(s.genre) || capitale(s.genre)) || (s.genre == Scene.CONSECRATION || balisage(s.genre)) && s.lanceur == p.getId()) { float t = s.t(pt); if (t > s.scene.duree()) continue; if (!s.mene) { s.mene = true; Vec3 c = monde(s, new Vector3f(0, 0, sacre(s.genre) ? 4 : SceneChoeur.CZ)).subtract(p.position()); s.devY = Mth.wrapDegrees((float) (Mth.atan2(-c.x, c.z) * Mth.RAD_TO_DEG) - p.getYRot()); s.devX = -p.getXRot(); }
			float[] v = s.genre == Scene.POSTE ? SceneAvantPoste.vue(t) : s.genre == Scene.RELAIS ? SceneRelais.vue(t, s.e.force) : chantier(s.genre) ? SceneAmelioration.vue(s.genre, t) : sacre(s.genre) ? SceneCapitale.vue(s.genre, t) : SceneChoeur.vue(s.genre, t); float y = s.devY * v[0] - (v.length > 2 ? v[2] : 0), x = s.devX * v[0] - v[1], dy = y - s.vueY, dx = Mth.clamp(p.getXRot() + x - s.vueX, -90, 90) - p.getXRot(); s.vueY = y; s.vueX = x; p.setYRot(p.getYRot() + dy); p.yRotO += dy; p.setXRot(p.getXRot() + dx); p.xRotO += dx; }
		for (EnCours s : SCENES) if (s.lanceur == p.getId() && (iai(s.genre) || s.genre == Scene.TOURBILLON_ECHO || trone(s.genre))) {
			if ((s.genre == Scene.RAPPEL || s.genre == Scene.RETOUR) && !tient(s, p, s.t(pt)) || trone(s.genre) && s.genre != Scene.RAPPEL && s.genre != Scene.RETOUR && p.getVehicle() == null) continue;
			float t = s.t(pt), y = 0, x = 0; boolean echo = s.genre == Scene.IAI_ECHO;
			if (iai(s.genre) && s.pose) y = echo ? 169 * SceneJugement.S(SceneIaiEcho.D + .05f, 1.4f, t) : 155 * SceneJugement.S(SceneIai.D + .35f, 1.6f, t);
			if (echo) x = -24 * SceneJugement.S(.15f, .6f, t) * (1 - SceneJugement.S(.8f, .94f, t)) - (s.pose ? 20 * SceneJugement.S(1.15f, 1.5f, t) * (1 - SceneJugement.S(2.5f, 2.95f, t)) : 0);
			else if (s.genre == Scene.TOURBILLON_ECHO) x = -22 * SceneJugement.S(.1f, .4f, t) * (1 - SceneJugement.S(.8f, 1.2f, t)) + 18 * SceneJugement.S(1.2f, 1.65f, t) * (1 - SceneJugement.S(3.2f, 4, t));
			if (trone(s.genre)) { if (!s.mene) { s.mene = true; s.devY = Mth.wrapDegrees(s.cap - p.getYRot()); s.devX = -p.getXRot(); } float[] v = SceneTrone.vue(s.genre, t); y = v[0] + s.devY * v[2]; x = v[1] + s.devX * v[2]; }
			float dy = y - s.vueY, dx = Mth.clamp(p.getXRot() + x - s.vueX, -90, 90) - p.getXRot(); s.vueY = y; s.vueX = x;
			if (dy != 0) { p.setYRot(p.getYRot() + dy); p.yRotO += dy; }
			if (dx != 0) { p.setXRot(p.getXRot() + dx); p.xRotO += dx; }
		}
	}

	// ------------------------------------------------------------ la caméra de cinéma
	/** L'image à prendre : place, direction, champ ; k : 0 = les yeux du joueur, 1 = le film ; loin : on voit le joueur. */
	public record Plan(double x, double y, double z, float lacet, float tangage, float champ, float k, boolean loin) {}
	private static final class Tournage { int id; float de, a, angle = Float.NaN, libre = 1; double x, y, z; long vu; int tient; boolean relache, annonce; int faitLe = -1; float faitPt; Plan plan; }
	private static Tournage film; private static boolean lache;
	/** Le serveur a choisi ce joueur pour vivre la scène en film. */
	public static void filmer(Cinema.Paquet m) { for (EnCours s : SCENES) if (s.id == m.scene()) { Tournage f = new Tournage(); f.id = m.scene(); f.de = m.de(); f.a = m.a(); film = f; return; } }
	private static EnCours tournee() { if (film != null) for (EnCours s : SCENES) if (s.id == film.id && s.finLe == 0) return s; return null; }
	/** Vrai tant que la caméra n'est pas dans les yeux du joueur. */
	public static boolean enFilm() { EnCours s = tournee(); if (s == null) return false; float t = s.t(0); return t > film.de && t < film.a; }
	/** L'écoute du sonar s'arrête si le joueur se relève : pendant son film, il reste accroupi. */
	public static boolean accroupi() { EnCours s = tournee(); return s != null && s.genre == Scene.SONAR; }
	public static boolean lache() { return lache; }
	/** S'accroupir une demi-seconde passe le film : on revient à sa vue, et au vrai décor. */
	private static void passer(Minecraft mc) {
		boolean bas = mc.options.keyShift.isDown(); if (!bas) lache = false; EnCours s = tournee(); if (film == null) return;
		if (s == null || mc.player == null || s.t(0) > film.a) { film = null; return; }
		if (!enFilm()) return;
		if (!film.annonce) { film.annonce = true; if (film.a - film.de > 4) mc.gui.setOverlayMessage(net.minecraft.network.chat.Component.translatable("airain.film.passer", mc.options.keyShift.getTranslatedKeyMessage()), false); }
		if (!bas) { film.relache = true; film.tient = 0; } else if (film.relache && ++film.tient > 9) {
			net.neoforged.neoforge.network.PacketDistributor.sendToServer(new Cinema.Passe(film.id)); film = null; lache = true; if (s.vide) SCENES.remove(s); }
	}
	/** Le point (x, y, z) du film, dans le monde. */
	private static Vec3 cadre(EnCours s, Tournage f, float x, float y, float z) { float g = s.ech, c = Mth.cos(f.angle), n = Mth.sin(f.angle); return new Vec3(f.x + (x * c + z * n) * g, f.y + y * g, f.z + (z * c - x * n) * g); }
	public static Plan plan(float pt) {
		EnCours s = tournee(); var mc = Minecraft.getInstance(); var p = mc.player; if (s == null || p == null || mc.getCameraEntity() != p) return null; Tournage f = film;
		if (f.faitLe == horloge && f.faitPt == pt) return f.plan; f.faitLe = horloge; f.faitPt = pt; f.plan = null;
		float t = s.t(pt), k = Film.poids(f.de, f.a, t); float[] v = Film.en(s.genre, t); if (k <= 0 || v == null) return null;
		if (Float.isNaN(f.angle)) { double dx = p.getX() - s.x, dz = p.getZ() - s.z; f.x = s.x; f.y = s.y; f.z = s.z;
			f.angle = switch (s.genre) { case Scene.JUGEMENT -> (float) Math.PI - p.getYRot() * Mth.DEG_TO_RAD; case Scene.FRACAS, Scene.TOURBILLON, Scene.TOURBILLON_ECHO -> (float) Math.PI - s.cap * Mth.DEG_TO_RAD; case Scene.SONAR -> -p.getYRot() * Mth.DEG_TO_RAD;
				case Scene.COMPTE, Scene.VICTOIRE -> (float) Mth.atan2(dx, dz); case Scene.FAUSSE_NOTE -> (float) Mth.atan2(-dx, -dz); default -> s.tour; }; f.vu = System.nanoTime(); }
		// la scène glisse vers sa place définitive quand le coup porte : la caméra la suit sans à-coup
		long ici = System.nanoTime(); float dt = Math.min(.1f, (ici - f.vu) / 1e9f); f.vu = ici; double g = Math.min(1, dt * 9); f.x += (s.x - f.x) * g; f.y += (s.y - f.y) * g; f.z += (s.z - f.z) * g;
		if (s.genre == Scene.FOREUSES) { int[] d = s.e.donnees; if (d.length == 0) return null; float[] q = null; double mi = 1e9; for (int n : d) { float[] r = SceneSiege.lire(n); double e = Math.hypot(s.x + r[0] - p.getX(), s.z + r[2] - p.getZ()) + r[4] * 1000; if (e < mi) { mi = e; q = r; } }
			float l = Math.max(1, (float) Math.hypot(q[0], q[2])), ux = q[0] / l, uz = q[2] / l, e = Math.min(1, l / 42); for (int i = 0; i < 6; i += 3) { float a = v[i] + 5.6f, b = v[i + 2] + 42; b = -(b < 12 ? b : 12 + (b - 12) * e); v[i] = q[0] + ux * b - uz * a; v[i + 1] += q[1]; v[i + 2] = q[2] + uz * b + ux * a; } }
		if (s.genre == Scene.COMPTE || s.genre == Scene.VICTOIRE) { float e = Mth.clamp(s.e.force / 48, .5f, 1.4f); v[0] *= e; v[2] *= e; v[3] *= e; v[5] *= e; }
		if (s.genre == Scene.GRAVURE) { float h = s.e.pente > .7f ? .75f : 0; v[1] += h; v[4] += h; }   // colonne haute
		if (balisage(s.genre)) { float r = s.genre == Scene.POSTE ? 24 : 20, e = (s.e.force - r) * Mth.clamp(v[5] / r, 0, 1); v[2] += e; v[5] += e; }
		Vec3 oeil = p.getEyePosition(pt).add(0, vol(p, pt), 0), place = cadre(s, f, v[0], v[1], v[2]), vise = cadre(s, f, v[3], v[4], v[5]);
		if (!s.vide) place = degager(p, f, oeil, place, dt);
		Vec3 ou = oeil.lerp(place, k), regard = Vec3.directionFromRotation(p.getViewXRot(pt), p.getViewYRot(pt)), vers = vise.subtract(ou).normalize(), d = regard.lerp(vers, SceneJugement.S(0, .8f, k));
		if (d.lengthSqr() < 1e-4) d = vers; double h = Math.sqrt(d.x * d.x + d.z * d.z);
		return f.plan = new Plan(ou.x, ou.y, ou.z, (float) (Mth.atan2(d.z, d.x) * Mth.RAD_TO_DEG) - 90, (float) -(Mth.atan2(d.y, h) * Mth.RAD_TO_DEG), v[6], k, ou.distanceToSqr(oeil) > .8 * .8);
	}
	/** Dans le vrai décor, la caméra ne passe pas derrière un mur : à ciel ouvert elle va où elle veut, sinon elle se rapproche du joueur. */
	private static Vec3 degager(net.minecraft.client.player.LocalPlayer p, Tournage f, Vec3 oeil, Vec3 place, float dt) {
		BlockPos b = BlockPos.containing(place); boolean plein = false; for (BlockPos q : BlockPos.betweenClosed(BlockPos.containing(place.add(-.3, -.3, -.3)), BlockPos.containing(place.add(.3, .3, .3)))) plein |= !monde.getBlockState(q).getVisualShape(monde, q, net.minecraft.world.phys.shapes.CollisionContext.empty()).isEmpty();
		float l = 1; if (plein || !monde.canSeeSky(b)) { var r = monde.clip(new net.minecraft.world.level.ClipContext(oeil, place, net.minecraft.world.level.ClipContext.Block.VISUAL, net.minecraft.world.level.ClipContext.Fluid.NONE, p)); double d = oeil.distanceTo(place); if (r.getType() != net.minecraft.world.phys.HitResult.Type.MISS) l = (float) Math.max(0, (r.getLocation().distanceTo(oeil) - .35) / d); }
		f.libre = l < f.libre ? l : f.libre + (l - f.libre) * Math.min(1, dt * 4); return oeil.lerp(place, f.libre);
	}

	// ------------------------------------------------------------ ce que ressentent les joueurs et la cible
	/** La terre tremble pour tous ceux qui sont autour, plus fort tout près. */
	public static void camera(ViewportEvent.ComputeCameraAngles ev) {
		if (SCENES.isEmpty()) return;
		var mc = Minecraft.getInstance();
		float pt = (float) ev.getPartialTick(), k = mc.options.screenEffectScale().get().floatValue(), f = 0;
		retourner(pt, k);
		Vec3 cam = ev.getCamera().getPosition();
		for (EnCours s : SCENES) { float d = distance(s, cam); float pres = Mth.clamp(1.25f - d / 28f, 0, 1), loin = pres;
			if (s.genre == Scene.SORT) loin = Mth.clamp(1.25f - Math.max(0, local(s, cam).distance(0, (float) Math.sin(s.e.pente) * s.e.force, (float) Math.cos(s.e.pente) * s.e.force)) / 28f, 0, 1);
			if (s.genre == Scene.CANON && s.e.voisins.length > 0) loin = Mth.clamp(1.25f - local(s, cam).distance(s.e.voisins[0]) / 28f, 0, 1);
			f = Math.max(f, s.scene.secousse(s.e, s.t(pt), pres, loin)); }
		Plan vue = plan(pt); if (vue != null) { ev.setYaw(vue.lacet); ev.setPitch(vue.tangage); ev.setRoll(ev.getRoll() * (1 - vue.k)); }
		if (f * k < .01f) return;
		float b = (horloge % 72000 + pt) / 20f; if (vue != null) k *= .75f;
		ev.setPitch(ev.getPitch() + (Mth.sin(b * 61) + Mth.sin(b * 97 + 2)) * .9f * f * k);
		ev.setYaw(ev.getYaw() + (Mth.sin(b * 67 + 1) + Mth.sin(b * 89 + 4)) * .8f * f * k);
		ev.setRoll(ev.getRoll() + (Mth.sin(b * 53 + 3) + Mth.sin(b * 83)) * .7f * f * k);
	}

	/** L'onde du sceptre les traverse : ils vibrent encore un moment. */
	private static void vibrer(RenderLivingEvent.Pre<?, ?> ev) {
		for (EnCours s : SCENES) if (s.genre == Scene.ONDE_SCEPTRE && s.pose) for (int i = 0; i < s.voisins.length; i++) if (s.voisins[i] == ev.getEntity().getId()) { float a = s.t(ev.getPartialTick()) - SceneSceptreEcho.CRI - .1f; if (a > 0 && a < 2) ev.getPoseStack().translate(.06f * Math.exp(-a * 1.5) * Math.sin(a * 110 + i), 0, .04f * Math.exp(-a * 1.5) * Math.cos(a * 97 + i)); }
	}
	/** Sous l'épée, la cible se tasse puis se redresse (le jeu remet la pose à zéro juste après). */
	public static void ecraser(RenderLivingEvent.Pre<?, ?> ev) {
		if (SCENES.isEmpty()) return;
		vibrer(ev);
		for (EnCours s : SCENES) if (s.genre == Scene.JUGEMENT && s.cible == ev.getEntity().getId()) {
			float a = s.t(ev.getPartialTick()) - SceneJugement.IMPACT;
			if (a < 0 || a > .7f) continue;
			float h = Math.max(.3f, SceneJugement.ecrase(a)), l = 1 + (1 - h) * .45f;
			ev.getPoseStack().scale(l, h, l);
		}
	}
}
