package fr.chatmort.airain.effets.scene;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import fr.chatmort.airain.choix.ChoixFinal;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * 2.0 : côté serveur, la caméra de cinéma. À chaque grande scène, le serveur choisit qui la vit en film (celui qui la déclenche, ou tous ceux qui l'accompagnent),
 * le protège tant que dure le film, et le laisse libre aussitôt après. Réglage : /gamerule airainCamera false garde la vue normale partout.
 */
public final class Cinema {
	private Cinema() {}
	static final GameRules.Key<GameRules.BooleanValue> REGLE = GameRules.register("airainCamera", GameRules.Category.PLAYER, GameRules.BooleanValue.create(true));
	/** À appeler au chargement du mod : une règle de jeu se déclare avant l'ouverture du monde. */
	public static void regles() {}

	/** Ce joueur voit la scène « scene » en film, de l'instant « de » à l'instant « a » de la scène. */
	public record Paquet(int scene, float de, float a) implements CustomPacketPayload {
		public static final Type<Paquet> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath("airain", "film"));
		public static final StreamCodec<FriendlyByteBuf, Paquet> CODEC = StreamCodec.of((b, m) -> { b.writeVarInt(m.scene); b.writeFloat(m.de); b.writeFloat(m.a); }, b -> new Paquet(b.readVarInt(), b.readFloat(), b.readFloat()));
		@Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
	}
	/** Le joueur a passé le film : il est de nouveau vulnérable. */
	public record Passe(int scene) implements CustomPacketPayload {
		public static final Type<Passe> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath("airain", "film_passe"));
		public static final StreamCodec<FriendlyByteBuf, Passe> CODEC = StreamCodec.of((b, m) -> b.writeVarInt(m.scene), b -> new Passe(b.readVarInt()));
		@Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
		public static void traiter(Passe m, IPayloadContext ctx) { ctx.enqueueWork(() -> { if (ctx.player() instanceof ServerPlayer p && EN_COURS.get(p.getUUID()) instanceof Jeu j && j.scene == m.scene) { EN_COURS.remove(p.getUUID()); ChoixFinal.rendre(p); } }); }
	}

	private record Jeu(int scene, int fin) {}
	private static final Map<UUID, Jeu> EN_COURS = new HashMap<>();
	/** Les pouvoirs déjà vus en entier depuis la connexion. */
	private static final Map<UUID, Set<Integer>> VUS = new HashMap<>();
	public static void parti(PlayerEvent.PlayerLoggedOutEvent e) { EN_COURS.remove(e.getEntity().getUUID()); VUS.remove(e.getEntity().getUUID()); }
	public static void oublier(net.neoforged.neoforge.event.server.ServerStoppedEvent e) { EN_COURS.clear(); VUS.clear(); }

	/** Envoie une scène à tous les joueurs proches, puis le film à ceux qui la vivent. */
	public static void diffuser(ServerLevel sl, double portee, ScenePaquet m) {
		PacketDistributor.sendToPlayersNear(sl, null, m.x(), m.y(), m.z(), portee, m);
		if (m.suite() || !sl.getGameRules().getBoolean(REGLE)) return;
		int g = m.genre(); Film.Public qui = Film.spectateurs(g); if (qui == Film.Public.PERSONNE) return;
		// le cadran qui revient entre deux vagues, et les versions courtes de la table, du sonar et de la coulée : pas de film
		if (g == Scene.COMPTE && m.pente() > .5f || g == Scene.PRESSE && m.force() < .9f || g == Scene.COULEE && m.force() < .1f || g == Scene.GRAVURE && m.force() < .5f) return;
		Vec3 o = new Vec3(m.x(), m.y(), m.z()); int ici = sl.getServer().getTickCount();
		for (ServerPlayer p : java.util.List.copyOf(sl.players())) {
			if (p.isSpectator() || p.hasDisconnected()) continue; boolean lui = p.getId() == m.lanceur(); double h = Math.hypot(p.getX() - o.x, p.getZ() - o.z), dy = Math.abs(p.getY() - o.y);
			if (!switch (qui) { case TOUS -> ScenePaquet.emporte(o, p.position()); case ARENE -> h < m.force() + 4 && dy < 40; case PROCHES -> lui || h < (g == Scene.FAUSSE_NOTE ? 24 : 14) && dy < 8; case VOISINS -> h < 9 && dy < 5; default -> lui; }) continue;
			Jeu j = EN_COURS.get(p.getUUID()); if (j != null && j.fin > ici && qui != Film.Public.TOUS && g != Scene.RETOUR) continue;
			float[] f = Film.fenetre(g, !Film.repete(g) || VUS.computeIfAbsent(p.getUUID(), u -> new HashSet<>()).add(g)); if (f == null) continue;
			float lent = g == Scene.RAPPEL_SCEPTRE || g == Scene.ONDE_SCEPTRE ? Math.max(1, m.force()) : 1, depuis = g == Scene.RETOUR ? f[0] : 0; int fin = Math.round((f[1] - depuis) * 20 * lent) + 4;
			EN_COURS.put(p.getUUID(), new Jeu(m.id(), ici + fin)); ChoixFinal.abriter(p, fin); PacketDistributor.sendToPlayer(p, new Paquet(m.id(), f[0], f[1]));
		}
	}
}
