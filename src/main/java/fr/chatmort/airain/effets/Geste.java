package fr.chatmort.airain.effets;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * 2.0 : les poses du corps pendant les capacités d'armes. Le serveur annonce le geste au joueur et à ceux qui le voient ;
 * chaque client le joue (GestesClient), si bien que l'ami voit la même pose que celui qui frappe.
 */
public enum Geste {
	JUGEMENT, ONDE, IAI, TOURBILLON, DOUBLE, FRACAS, RAPPEL, CHARGE, ONDE_SCEPTRE,
	/** Outils : changement de mode et coups du marteau-pilon, clé, cordeau ; écholocation (1re personne seulement). */
	MARTEAU_BASCULE, MARTEAU_COUP, MARTEAU_LOURD, CLE, CORDEAU, ECHO,
	/** Les pouvoirs propres à l'Écho : la lune qui refrappe, la tour de cercles. */
	IAI_ECHO, TOURBILLON_ECHO,
	/** Le choix final : loger l'étoile et accueillir la couronne ; frapper le résonateur et accueillir le diadème. */
	RALLUMER, LIBERER,
	/** L'assaut : actionner la balise ; le poing levé à la victoire. */
	BALISE, VICTOIRE,
	/** Le trône et le solium : les trois décrets, le chant, le rappel (le coup de trop, puis la retombée au trône). */
	DECRET_GUERRE, DECRET_FORGE, DECRET_PROSPERITE, CHANT, MORT_TRONE, RETOUR_TRONE,
	/** Un sort lancé avec le sceptre arcanique. */
	SORT,
	/** Le Chœur des Égarés : frapper le résonateur puis reculer sous le cri ; le voir naître ; recevoir les huit échos. */
	CHOEUR_EVEIL, CHOEUR_VOIR, CHOEUR_LIBERE,
	/** Le sacre : poser la plaque et saluer sa ville ; offrir le bloc d'écho et ouvrir les bras ; lancer la plaque sacrée. */
	SACRER, SACRER_ECHO, CONSACRER,
	/** La suite : tendre la charte à la poste puis saluer le gardien ; frapper le diapason puis dire au revoir à la baleine. */
	POSTE, RELAIS,
	/** La table d'enchantement : reculer sous les coups de presse, puis recevoir l'arme et la lever. */
	PRESSE,
	/** La balise consacrée, puis les quatre améliorations de capitale de chaque camp. */
	BALISE_SACREE, AGRANDIR, INFIRMERIE, METEO, FORGE_GARNISON, AGRANDIR_ECHO, INFIRMERIE_ECHO, METEO_ECHO, FORGE_ECHO;

	public record Paquet(int entite, int geste) implements CustomPacketPayload {
		public static final Type<Paquet> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath("airain", "geste"));
		public static final StreamCodec<ByteBuf, Paquet> CODEC = StreamCodec.composite(
			ByteBufCodecs.VAR_INT, Paquet::entite, ByteBufCodecs.VAR_INT, Paquet::geste, Paquet::new);
		@Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
	}

	public void envoyer(ServerPlayer p) { PacketDistributor.sendToPlayersTrackingEntityAndSelf(p, new Paquet(p.getId(), ordinal())); }
}
