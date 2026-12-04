package fr.chatmort.airain.pack;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStartedEvent;

/**
 * Diagnostic au démarrage (autrefois airain_diagnostic.js) : chaque objet, créature et structure utilisés par les quêtes,
 * recettes, butins et distributeurs existe-t-il dans cette installation ? Liste : airain_diagnostic.json dans le jar.
 * Résultat dans le journal, et un message aux joueurs s'il manque quelque chose (ou si KubeJS est encore là).
 */
public final class Diagnostic {
	private Diagnostic() {}

	static final List<String> MANQUANTS = new ArrayList<>();

	public static void charger() {
		NeoForge.EVENT_BUS.addListener(Diagnostic::demarrage);
		NeoForge.EVENT_BUS.addListener(Diagnostic::connexion);
	}

	static void demarrage(ServerStartedEvent e) {
		MANQUANTS.clear();
		var log = com.mojang.logging.LogUtils.getLogger();
		try (var in = Diagnostic.class.getResourceAsStream("/airain_diagnostic.json")) {
			JsonObject o = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
			var structures = e.getServer().registryAccess().registryOrThrow(Registries.STRUCTURE);
			int n = 0;
			for (var id : o.getAsJsonArray("items")) { n++; if (!BuiltInRegistries.ITEM.containsKey(ResourceLocation.parse(id.getAsString()))) MANQUANTS.add("objet " + id.getAsString()); }
			for (var id : o.getAsJsonArray("entites")) { n++; if (!BuiltInRegistries.ENTITY_TYPE.containsKey(ResourceLocation.parse(id.getAsString()))) MANQUANTS.add("créature " + id.getAsString()); }
			for (var id : o.getAsJsonArray("structures")) { n++; if (!structures.containsKey(ResourceLocation.parse(id.getAsString()))) MANQUANTS.add("structure " + id.getAsString()); }
			if (MANQUANTS.isEmpty()) log.info("[Airain] Diagnostic : les {} identifiants du pack existent tous.", n);
			else for (String m : MANQUANTS) log.warn("[Airain] MANQUANT : {}", m);
		} catch (Exception ex) {
			MANQUANTS.add("diagnostic impossible : " + ex);
		}
		if (net.neoforged.fml.ModList.get().isLoaded("kubejs")) MANQUANTS.add(0, "KubeJS est encore installé : retire-le, ainsi que le dossier kubejs/ (tout est dans le mod airain)");
	}

	static void connexion(PlayerEvent.PlayerLoggedInEvent e) {
		if (MANQUANTS.isEmpty() || !(e.getEntity() instanceof ServerPlayer p)) return;
		p.sendSystemMessage(Component.literal("[Airain] " + MANQUANTS.size() + " souci(s) dans cette installation :").withStyle(ChatFormatting.RED));
		for (String m : MANQUANTS.subList(0, Math.min(12, MANQUANTS.size()))) p.sendSystemMessage(Component.literal(" - " + m).withStyle(ChatFormatting.GRAY));
		if (MANQUANTS.size() > 12) p.sendSystemMessage(Component.literal(" … liste complète dans logs/latest.log").withStyle(ChatFormatting.GRAY));
	}
}
