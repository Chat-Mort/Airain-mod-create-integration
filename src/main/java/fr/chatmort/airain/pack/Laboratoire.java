package fr.chatmort.airain.pack;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.scores.Objective;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * Laboratoire 7, point de départ (autrefois airain_laboratoire.js).
 * 1. Au premier démarrage du monde, le laboratoire (structure kubejs:laboratoire) est posé sous le point d'apparition,
 *    avec un puits à échelle jusqu'à la surface.
 * 2. À sa première connexion, chaque joueur se réveille dans une des deux capsules, qui devient son point de réapparition.
 * 3. « Refermer le carnet » lance /trigger airain_journal : le joueur reçoit l'étape airain_journal_lu (quête « Comprendre ce qui s'est passé »).
 */
public final class Laboratoire {
	private Laboratoire() {}

	static final String ETAPE_JOURNAL = "airain_journal_lu";
	static final int[] SORTIE = {11, 15};              // puits dans la structure
	static final int[][] CAPSULES = {{3, 2}, {6, 2}};  // capsules de réveil

	public static void charger() {
		NeoForge.EVENT_BUS.addListener(Laboratoire::demarrage);
		NeoForge.EVENT_BUS.addListener(Laboratoire::connexion);
		NeoForge.EVENT_BUS.addListener(Laboratoire::tick);
	}

	static void cmd(MinecraftServer s, String c) { DonneesPack.cmd(s, "execute in minecraft:overworld run " + c); }

	static boolean poser(MinecraftServer s) {
		CompoundTag d = DonneesPack.tag(s);
		if (d.getBoolean("airain_labo")) return true;
		ServerLevel monde = s.overworld();
		BlockPos spawn = monde.getSharedSpawnPos();
		int sx = spawn.getX(), sy = spawn.getY(), sz = spawn.getZ();
		int x0 = sx - SORTIE[0], z0 = sz - SORTIE[1], y0 = Math.max(sy - 13, -56);
		cmd(s, "place template kubejs:laboratoire " + x0 + " " + y0 + " " + z0);
		// « place template » refuse une zone pas encore chargée : sans pupitre, on réessaiera
		if (!monde.getBlockState(new BlockPos(x0 + 17, y0 + 1, z0 + 3)).is(Blocks.LECTERN)) return false;

		// puits vers la surface : parois, vide, échelle, margelle
		int bas = y0 + 6, haut = sy;
		if (haut > bas) {
			cmd(s, "fill " + (sx - 1) + " " + bas + " " + (sz - 1) + " " + (sx + 1) + " " + haut + " " + (sz + 1) + " minecraft:cobbled_deepslate");
			cmd(s, "fill " + sx + " " + bas + " " + sz + " " + sx + " " + (haut + 2) + " " + sz + " minecraft:air");
			cmd(s, "fill " + sx + " " + bas + " " + sz + " " + sx + " " + haut + " " + sz + " minecraft:ladder[facing=north]");
		}
		cmd(s, "fill " + (sx - 1) + " " + (haut + 1) + " " + (sz - 1) + " " + (sx + 1) + " " + (haut + 1) + " " + (sz + 1) + " minecraft:mossy_cobblestone_wall");
		cmd(s, "fill " + sx + " " + (haut + 1) + " " + (sz - 1) + " " + sx + " " + (haut + 2) + " " + sz + " minecraft:air");

		d.putBoolean("airain_labo", true);
		d.putInt("airain_x0", x0); d.putInt("airain_y0", y0); d.putInt("airain_z0", z0);
		DonneesPack.modifie(s);
		com.mojang.logging.LogUtils.getLogger().info("[Airain] Laboratoire 7 posé en {} {} {}", x0, y0, z0);
		return true;
	}

	static void reveiller(MinecraftServer s, ServerPlayer p) {
		if (p.getTags().contains("airain_reveil")) return;
		CompoundTag d = DonneesPack.tag(s);
		int n = d.getInt("airain_reveils");
		int[] cap = CAPSULES[n % CAPSULES.length];
		int x = d.getInt("airain_x0") + cap[0], y = d.getInt("airain_y0") + 1, z = d.getInt("airain_z0") + cap[1];
		p.teleportTo(s.overworld(), x + 0.5, y, z + 0.5, 0f, 0f);
		p.setRespawnPosition(net.minecraft.world.level.Level.OVERWORLD, new BlockPos(x, y, z), 0f, true, false);
		d.putInt("airain_reveils", n + 1);
		DonneesPack.modifie(s);
		DonneesPack.etape(p, "airain_reveil");
	}

	static void demarrage(ServerStartedEvent e) {
		MinecraftServer s = e.getServer();
		DonneesPack.cmd(s, "scoreboard objectives add airain_journal trigger");
		// nom affiché dans le message « Triggered [...] » qui confirme le clic
		DonneesPack.cmd(s, "scoreboard objectives modify airain_journal displayname {\"translate\":\"airain.journal.lu\"}");
		poser(s);
	}

	static void connexion(PlayerEvent.PlayerLoggedInEvent e) {
		if (!(e.getEntity() instanceof ServerPlayer p)) return;
		Objective o = p.server.getScoreboard().getObjective("airain_journal");
		if (o != null) p.server.getScoreboard().getOrCreatePlayerScore(p, o).unlock();
		if (DonneesPack.tag(p.server).getBoolean("airain_labo")) reveiller(p.server, p);
	}

	static void tick(ServerTickEvent.Post e) {
		MinecraftServer s = e.getServer();
		if (s.getTickCount() % 20 != 0) return;
		// laboratoire pas encore posé (zone pas chargée au démarrage) : on réessaie
		if (!DonneesPack.tag(s).getBoolean("airain_labo") && !poser(s)) return;
		var sb = s.getScoreboard();
		Objective o = sb.getObjective("airain_journal");
		for (ServerPlayer p : s.getPlayerList().getPlayers()) {
			reveiller(s, p);
			if (o == null) continue;
			// lecture du journal : le clic sur « Refermer le carnet » met le score à 1
			var info = sb.getPlayerScoreInfo(p, o);
			if (info != null && info.value() >= 1) {
				DonneesPack.etape(p, ETAPE_JOURNAL);
				var sc = sb.getOrCreatePlayerScore(p, o);
				sc.set(0);
				sc.unlock();
			}
		}
	}
}
