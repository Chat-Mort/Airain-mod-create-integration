package fr.chatmort.airain.effets.scene;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * 2.0 : annonce une grande scène à tous les joueurs proches ; chacun la dessine chez lui avec les mêmes calculs, donc tous voient
 * la même chose. suite = second envoi, au moment de l'impact, avec la place exacte du coup et les ennemis touchés.
 * genre : voir Scene ; cap : direction de celui qui frappe (degrés) ; force : taille ou portée ; pente : l'onde monte ou descend.
 */
public record ScenePaquet(int genre, int id, boolean suite, int lanceur, int cible, int arme, double x, double y, double z, float cap, float force, float pente, int[] voisins) implements CustomPacketPayload {
	public static final int MAX = 12;
	public static final Type<ScenePaquet> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath("airain", "scene"));
	public static final StreamCodec<FriendlyByteBuf, ScenePaquet> CODEC = StreamCodec.of((b, m) -> {
		b.writeByte(m.genre); b.writeVarInt(m.id); b.writeBoolean(m.suite); b.writeVarInt(m.lanceur); b.writeVarInt(m.cible); b.writeVarInt(m.arme);
		b.writeDouble(m.x); b.writeDouble(m.y); b.writeDouble(m.z); b.writeFloat(m.cap); b.writeFloat(m.force); b.writeFloat(m.pente); b.writeVarIntArray(m.voisins);
	}, b -> new ScenePaquet(b.readByte(), b.readVarInt(), b.readBoolean(), b.readVarInt(), b.readVarInt(), b.readVarInt(), b.readDouble(), b.readDouble(), b.readDouble(), b.readFloat(), b.readFloat(), b.readFloat(), b.readVarIntArray(48)));
	@Override public Type<? extends CustomPacketPayload> type() { return TYPE; }

	/** Nombre d'ennemis montrés au plus. */
	/** Portée d'affichage : l'épée fait onze blocs, on la voit de loin. */
	private static final double PORTEE = 128;
	private static int suivant;
	public static int nouveau() { return suivant = suivant + 1 & 0xFFFFFF; }

	public static void envoyer(ServerLevel sl, int id, boolean suite, int lanceur, int cible, int arme, Vec3 p, int... voisins) {
		envoyer(sl, 0, id, suite, lanceur, cible, arme, p, 0, 1, 0, voisins);
	}
	public static void envoyer(ServerLevel sl, int genre, int id, boolean suite, int lanceur, int cible, int arme, Vec3 p, float cap, float force, float pente, int... voisins) {
		if (voisins.length > MAX) voisins = java.util.Arrays.copyOf(voisins, MAX);
		PacketDistributor.sendToPlayersNear(sl, null, p.x, p.y, p.z, PORTEE, new ScenePaquet(genre, id, suite, lanceur, cible, arme, p.x, p.y, p.z, cap, force, pente, voisins));
	}

	/** Les deux fins se voient de très loin : la tour monte à cinquante blocs, l'onde traverse le paysage. */
	public static void fin(ServerLevel sl, int genre, int lanceur, Vec3 p, float cap, float coeur) {
		PacketDistributor.sendToPlayersNear(sl, null, p.x, p.y, p.z, 384, new ScenePaquet(genre, nouveau(), false, lanceur, -1, 0, p.x, p.y, p.z, cap, 1, coeur, new int[0]));
	}

	/** 2.0 : l'assaut de la balise. rayon : celui du cercle d'arrivée ; suite : 1 si le compte à rebours reprend entre deux vagues ; donnees : foreuses ou noyaux (SceneSiege.coder). */
	public static void siege(ServerLevel sl, int genre, int lanceur, Vec3 p, int rayon, float suite, int... donnees) {
		if (donnees.length > 48) donnees = java.util.Arrays.copyOf(donnees, 48);
		PacketDistributor.sendToPlayersNear(sl, null, p.x, p.y, p.z, 384, new ScenePaquet(genre, nouveau(), false, lanceur, -1, 0, p.x, p.y, p.z, 180, rayon, suite, donnees));
	}

	/** 2.0 : les scènes des sceptres. force : délai choisi (1 = comme l'aperçu) ou distance du sort ; pente : visée, en radians vers le haut ; donnees : quatre nombres par gardien {lui, arrivée, hauteur, départ ou cible}, ou les ennemis touchés. */
	public static void sceptre(ServerLevel sl, int genre, int id, boolean suite, int lanceur, Vec3 p, float cap, float force, float pente, int... donnees) {
		if (donnees.length > 48) donnees = java.util.Arrays.copyOf(donnees, 48);
		PacketDistributor.sendToPlayersNear(sl, null, p.x, p.y, p.z, PORTEE, new ScenePaquet(genre, id, suite, lanceur, -1, 0, p.x, p.y, p.z, cap, force, pente, donnees));
	}
	/** 2.0 : les petites retouches (livraison, sonar, table, coulée). force : la grande version (1) ou la courte ; pente : portée du sonar, ou inclinaison de l'objet ; donnees : étagères ou créatures. */
	public static void retouche(ServerLevel sl, int genre, int id, boolean suite, int lanceur, int arme, Vec3 p, float cap, float force, float pente, int... donnees) {
		PacketDistributor.sendToPlayersNear(sl, null, p.x, p.y, p.z, PORTEE, new ScenePaquet(genre, id, suite, lanceur, -1, arme, p.x, p.y, p.z, cap, force, pente, donnees));
	}
	/** Un écart horizontal dans un seul nombre, au trente-deuxième de bloc. */
	public static int plier(double dx, double dz) { return (int) Math.round(net.minecraft.util.Mth.clamp(dx, -1000, 1000) * 32) << 16 | (int) Math.round(net.minecraft.util.Mth.clamp(dz, -1000, 1000) * 32) & 0xFFFF; }
	public static Vec3 deplier(int n) { return new Vec3((n >> 16) / 32.0, 0, (short) n / 32.0); }

	/** Ceux qui sont autour du lieu du choix sont emmenés dans le vide pendant la scène. Même règle au serveur (protection) et chez les joueurs (image). */
	public static boolean emporte(Vec3 lieu, Vec3 joueur) {
		double dy = joueur.y - lieu.y;
		return dy > -2 && dy < 40 && Math.hypot(joueur.x - lieu.x, joueur.z - lieu.z) < 64;
	}

	/** Distance libre devant celui qui frappe, au plus « loin » : la scène ne se pose pas dans un mur. Même calcul au serveur et chez les joueurs. */
	public static double devant(net.minecraft.world.level.Level l, Vec3 pied, float cap, double loin) {
		Vec3 d = Vec3.directionFromRotation(0, cap);
		for (double k = .5; k <= loin; k += .25) {
			var b = net.minecraft.core.BlockPos.containing(pied.x + d.x * k, pied.y + 1.2, pied.z + d.z * k);
			if (!l.getBlockState(b).getCollisionShape(l, b).isEmpty()) return Math.max(0, k - .75);
		}
		return loin;
	}
}
