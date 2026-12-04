package fr.chatmort.airain.pack;

import java.util.HashMap;
import java.util.Map;

import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;

/**
 * Infobulles d'ambiance (côté client, autrefois dans airain_paliers.js) : lignes tooltip.kubejs.<clé>.<n>.
 * Les butins vanilla renommés gardent leur nom d'origine en gris, pour les reconnaître dans les recettes et sur les wikis.
 */
public final class Infobulles {
	private Infobulles() {}

	record Lignes(String cle, int n) {}
	static final Map<String, Lignes> LIGNES = new HashMap<>();
	static final Map<String, String> VANILLA = Map.of(
		"minecraft:phantom_membrane", "phantom_membrane", "minecraft:ghast_tear", "ghast_tear", "minecraft:magma_cream", "magma_cream",
		"minecraft:wither_skeleton_skull", "wither_skeleton_skull", "minecraft:nether_star", "nether_star", "minecraft:dragon_egg", "dragon_egg");

	static void l(String id, String cle, int n) { LIGNES.put(id, new Lignes(cle, n)); }
	static void k(String id, int n) { l("kubejs:" + id, id, n); }

	static {
		k("schema_cuivre", 2); k("schema_laiton", 2); k("schema_ciel", 2);
		k("fragment_rouages", 5); k("fragment_marees", 5); k("fragment_forge", 5); k("fragment_vide", 5);
		k("coeur_d_airain", 3); k("coeur_brise", 3); k("coeur_eteint", 4);
		k("sceau_forge", 2); k("plaque_netherite", 1); k("fragment_resonance", 1); k("diapason_echo", 2); k("echo_primordial", 2);
		k("ferraille", 1); k("huile_machine", 1); k("rouage_brise", 1);
		l("airain:defense_beacon", "balise_defense", 2);
		l("airain:maintenance_bench", "banc_entretien", 2);
		l("airain:fine_grindstone", "meule_fine", 1);
		l("airain:reduction_gear", "demultiplicateur", 1);
		l("airain:grease_gun", "graisseur", 1);
		l("airain:imperial_enchanting_table", "table_enchantement", 3);
		l("airain:runic_ink", "encre_runique", 2);
		l("airain:trophy_pedestal", "socle_trophee", 2);
		l("airain:foundation_stone", "pierre_fondation", 2);
		l("airain:great_standard", "grand_etendard", 2);
		l("airain:foundation_wall_banner", "banniere_murale", 2);
		l("airain:banner_template", "gabarit_banniere", 2);
		l("airain:foundation_registry", "registre_fondations", 1);
		l("airain:disenchanter", "desenchanteur", 2);
	}

	public static void infobulle(ItemTooltipEvent e) {
		String id = BuiltInRegistries.ITEM.getKey(e.getItemStack().getItem()).toString();
		Lignes l = LIGNES.get(id);
		if (l != null)
			for (int i = 1; i <= l.n; i++) e.getToolTip().add(Component.translatable("tooltip.kubejs." + l.cle + "." + i).withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
		String v = VANILLA.get(id);
		if (v != null) e.getToolTip().add(Component.translatable("tooltip.kubejs.vanilla." + v).withStyle(ChatFormatting.DARK_GRAY, ChatFormatting.ITALIC));
	}
}
