package fr.chatmort.airain.effets.scene;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/**
 * 2.0 : un joueur couronné décolle ou se pose. Le jeu ne dit pas aux autres joueurs qui vole : ce message le fait, et chacun anime ensuite les ailes chez lui.
 * etat : bits EN_VOL, ECHO, GRAND (première fois depuis la connexion), SOL (il s'est posé, au lieu de replier ses ailes en l'air). age : ticks depuis le décollage ; vitesse : vitesse en courant, en %.
 */
public record VolPaquet(int joueur, int etat, int age, int vitesse) implements CustomPacketPayload {
	public static final int EN_VOL = 1, ECHO = 2, GRAND = 4, SOL = 8;
	public static final Type<VolPaquet> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath("airain", "vol"));
	public static final StreamCodec<FriendlyByteBuf, VolPaquet> CODEC = StreamCodec.of((b, m) -> { b.writeVarInt(m.joueur); b.writeByte(m.etat); b.writeVarInt(m.age); b.writeVarInt(m.vitesse); }, b -> new VolPaquet(b.readVarInt(), b.readByte(), b.readVarInt(), b.readVarInt()));
	@Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
}
