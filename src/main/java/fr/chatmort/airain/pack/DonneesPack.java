package fr.chatmort.airain.pack;

import java.nio.file.Files;
import java.nio.file.Path;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackSource;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.storage.LevelResource;
import net.neoforged.neoforge.event.AddPackFindersEvent;

/**
 * Données de partie du pack (laboratoire posé, réveils, balises, Cœur brisé…).
 * Au premier lancement sans KubeJS, on reprend les valeurs « airain… » que KubeJS gardait dans kubejs_persistent_data.nbt.
 */
public class DonneesPack extends SavedData {
	public CompoundTag d = new CompoundTag();

	public static DonneesPack de(MinecraftServer s) {
		return s.overworld().getDataStorage().computeIfAbsent(new SavedData.Factory<>(() -> reprendre(s), DonneesPack::charger, null), "airain_pack");
	}

	public static CompoundTag tag(MinecraftServer s) { return de(s).d; }
	public static void modifie(MinecraftServer s) { de(s).setDirty(); }

	private static DonneesPack charger(CompoundTag t, HolderLookup.Provider r) {
		DonneesPack x = new DonneesPack();
		x.d = t.getCompound("d");
		return x;
	}

	@Override
	public CompoundTag save(CompoundTag t, HolderLookup.Provider r) {
		t.put("d", d);
		return t;
	}

	// reprise des données de KubeJS (une seule fois : ensuite, airain_pack.dat existe)
	private static DonneesPack reprendre(MinecraftServer s) {
		DonneesPack x = new DonneesPack();
		Path p = s.getWorldPath(new LevelResource("kubejs_persistent_data.nbt"));
		if (Files.exists(p)) {
			try {
				CompoundTag t = NbtIo.readCompressed(p, NbtAccounter.unlimitedHeap());
				for (String k : t.getAllKeys()) if (k.startsWith("airain")) x.d.put(k, t.get(k).copy());
				com.mojang.logging.LogUtils.getLogger().info("[Airain] {} valeurs reprises de KubeJS", x.d.size());
			} catch (Exception e) {
				com.mojang.logging.LogUtils.getLogger().warn("[Airain] reprise des données KubeJS impossible", e);
			}
		}
		x.setDirty();
		return x;
	}

	/** Étape de quête (FTB Quests lit les étiquettes du joueur quand KubeJS est absent, comme KubeJS les rangeait). */
	public static void etape(ServerPlayer p, String etape) {
		p.addTag(etape);
	}

	/** Commande serveur silencieuse, avec tous les droits. */
	public static void cmd(MinecraftServer s, String c) {
		s.getCommands().performPrefixedCommand(s.createCommandSourceStack().withSuppressedOutput().withPermission(4), c);
	}

	/** Les données du monde (structures, butins, recettes…) : pack intégré, au-dessus des autres mods, comme KubeJS. */
	public static void packs(AddPackFindersEvent e) {
		e.addPackFinders(ResourceLocation.fromNamespaceAndPath("airain", "resourcepacks/airain_donnees"), PackType.SERVER_DATA,
			Component.literal("L'Empire d'Airain : données"), PackSource.BUILT_IN, true, Pack.Position.TOP);
	}
}
