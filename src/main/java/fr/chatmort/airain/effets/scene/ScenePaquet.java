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
 * la même chose. suite = second envoi, au moment de l'impact, avec les ennemis voisins touchés.
 */
public record ScenePaquet(int id, boolean suite, int lanceur, int cible, int arme, double x, double y, double z, int[] voisins) implements CustomPacketPayload {
	public static final Type<ScenePaquet> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath("airain", "scene"));
	public static final StreamCodec<FriendlyByteBuf, ScenePaquet> CODEC = StreamCodec.of((b, m) -> {
		b.writeVarInt(m.id); b.writeBoolean(m.suite); b.writeVarInt(m.lanceur); b.writeVarInt(m.cible); b.writeVarInt(m.arme);
		b.writeDouble(m.x); b.writeDouble(m.y); b.writeDouble(m.z); b.writeVarIntArray(m.voisins);
	}, b -> new ScenePaquet(b.readVarInt(), b.readBoolean(), b.readVarInt(), b.readVarInt(), b.readVarInt(), b.readDouble(), b.readDouble(), b.readDouble(), b.readVarIntArray(8)));
	@Override public Type<? extends CustomPacketPayload> type() { return TYPE; }

	/** Portée d'affichage : l'épée fait onze blocs, on la voit de loin. */
	private static final double PORTEE = 128;
	private static int suivant;
	public static int nouveau() { return suivant = suivant + 1 & 0xFFFFFF; }

	public static void envoyer(ServerLevel sl, int id, boolean suite, int lanceur, int cible, int arme, Vec3 p, int... voisins) {
		PacketDistributor.sendToPlayersNear(sl, null, p.x, p.y, p.z, PORTEE, new ScenePaquet(id, suite, lanceur, cible, arme, p.x, p.y, p.z, voisins));
	}
}
