package fr.chatmort.airain.fusion;

import com.hollingsworth.arsnouveau.api.event.SpellCastEvent;
import fr.chatmort.airain.armure.SceptreItem;
import net.minecraft.server.level.ServerPlayer;

/** 2.0 : un sort d'Ars Nouveau lancé avec le sceptre arcanique en main : la scène des trois lentilles l'accompagne. */
public final class SortAmplifie {
	private SortAmplifie() {}

	public static void lance(SpellCastEvent e) {
		if (e.isCanceled() || !(e.context.getUnwrappedCaster() instanceof ServerPlayer p)) return;
		var forme = e.spell.getCastMethod(); String n = forme == null ? "" : forme.getRegistryName().getPath();
		if (n.endsWith("self") || n.endsWith("underfoot")) return;             // un sort sur soi ne part pas : pas de lentilles devant les yeux
		SceptreItem.sort(p, n.endsWith("touch") ? 6 : 28);
	}
}
