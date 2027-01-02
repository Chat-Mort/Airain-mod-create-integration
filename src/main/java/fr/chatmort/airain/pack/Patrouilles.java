package fr.chatmort.airain.pack;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import fr.chatmort.airain.effets.DerniersMoments;
import fr.chatmort.airain.effets.scene.SceneLargage;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetActionBarTextPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.Entity.RemovalReason;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * Patrouilles de l'Empire, chapitre VII (autrefois airain_patrouilles.js).
 * Entre la réactivation du Cœur (étiquette airain_coeur_reveille) et la chute de l'Empereur (airain_fin), une patrouille d'automates
 * vient de temps en temps à la rencontre d'un joueur en surface ; parfois elle est larguée par un dirigeable.
 * Une seule patrouille à la fois ; elle repart si on s'éloigne ou au bout de cinq minutes.
 */
public final class Patrouilles {
	private Patrouilles() {}

	static final String ARAIGNEE = "mebahelcreaturesdwarven:dwarven_spider", SPHERE = "mebahelcreaturesdwarven:dwarven_sphere",
		GARDIENNE = "mebahelcreaturesdwarven:dwarven_spider_guardian";
	static final List<String> BASE = new ArrayList<>(List.of(ARAIGNEE, ARAIGNEE, SPHERE));   // modifiable, pour les photos sans le mod des automates
	static final long PREMIERE = 12000, ECART_MIN = 18000, ECART_MAX = 30000;  // en ticks de jeu du joueur
	static final int DUREE = 6000;           // une patrouille repart au bout de 5 min
	static final double LARGAGE = 0.35;      // part des patrouilles larguées du ciel
	static final String[] DIRECTIONS = {"est", "sud_est", "sud", "sud_ouest", "ouest", "nord_ouest", "nord", "nord_est"};

	/** La patrouille en cours. */
	static final class Patrouille { UUID joueur; int debut, attend; final List<Mob> membres = new ArrayList<>(); }
	static Patrouille PAT;

	public static void charger() {
		NeoForge.EVENT_BUS.addListener(Patrouilles::tick);
		NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.server.ServerStoppingEvent e) -> PAT = null);
	}

	static Integer surface(ServerLevel l, int x, int z) {
		if (!l.hasChunk(x >> 4, z >> 4)) return null;
		return l.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
	}

	static boolean eligible(ServerPlayer p) {
		if (!p.getTags().contains("airain_coeur_reveille") || p.getTags().contains("airain_fin")) return false;
		if (p.isSpectator() || p.isCreative() || p.level().dimension() != Level.OVERWORLD) return false;
		Integer sol = surface(p.serverLevel(), p.getBlockX(), p.getBlockZ());
		return sol != null && p.getY() >= sol - 6;
	}

	static void barre(ServerLevel l, ServerPlayer p, Component c) {
		for (ServerPlayer q : Echo.proches(l, p.position(), 64)) q.connection.send(new ClientboundSetActionBarTextPacket(c));
	}

	/** Les compteurs survivent à la mort du joueur : ils sont dans la part que NeoForge recopie. Les anciens y sont déplacés. */
	static CompoundTag garde(ServerPlayer p) {
		CompoundTag d = p.getPersistentData(), g = d.getCompound(net.minecraft.world.entity.player.Player.PERSISTED_NBT_TAG);
		for (String k : new String[] {"airain_patrouille_temps", "airain_patrouille_prochaine"}) if (d.contains(k)) { if (!g.contains(k)) g.putLong(k, d.getLong(k)); d.remove(k); }
		d.put(net.minecraft.world.entity.player.Player.PERSISTED_NBT_TAG, g); return g;
	}

	static boolean lancer(ServerPlayer p) { return lancer(p, p.getRandom().nextDouble() < LARGAGE); }
	static boolean lancer(ServerPlayer p, boolean largage) {
		ServerLevel l = p.serverLevel();
		RandomSource r = p.getRandom();
		List<String> groupe = new ArrayList<>(BASE);
		if (r.nextDouble() < 0.3) groupe.add(GARDIENNE);
		Patrouille pat = new Patrouille(); pat.joueur = p.getUUID(); pat.debut = p.server.getTickCount(); pat.attend = pat.debut + 300;
		List<BlockPos> lieux = new ArrayList<>(); List<String> qui = new ArrayList<>();
		// 2.0 : larguée, elle tombe devant le joueur, chaque capsule à sa place ; à pied, elle arrive sous une fusée rouge
		float cap = largage ? p.getYRot() : p.getYRot() + (r.nextFloat() - .5f) * 80; var av = net.minecraft.world.phys.Vec3.directionFromRotation(0, cap); double cx = av.z, cz = -av.x;   // (cx, cz) : vers +x de la scène
		for (int i = 0; i < groupe.size(); i++) {
			float[] o = largage ? SceneLargage.LIEUX[i] : new float[] {(i % 2 == 0 ? -1 : 1) * (i + 1) * 1.6f, 28 + i % 2 * 2};
			int x = (int) Math.floor(p.getX() + av.x * o[1] + cx * o[0]), z = (int) Math.floor(p.getZ() + av.z * o[1] + cz * o[0]); Integer sol = surface(l, x, z); if (sol == null) continue;
			lieux.add(new BlockPos(x, sol, z)); qui.add(groupe.get(i));
		}
		if (lieux.isEmpty() || BuiltInRegistries.ENTITY_TYPE.getOptional(ResourceLocation.parse(qui.get(0))).isEmpty()) return false;
		PAT = pat; if (largage) DerniersMoments.larguer(l, p, cap, lieux, (i, b) -> naitre(l, pat, qui.get(i), b, true), () -> eveiller(pat)); else DerniersMoments.approcher(l, p, cap, lieux.size(), i -> naitre(l, pat, qui.get(i), lieux.get(i), false));
		if (largage) barre(l, p, Component.translatable("airain.patrouille.largage").withStyle(ChatFormatting.RED));
		else {
			String dir = DIRECTIONS[((Math.round((cap + 90) / 45) % 8) + 8) % 8];     // 0 = est, 2 = sud
			barre(l, p, Component.translatable("airain.patrouille.approche", Component.translatable("airain.direction." + dir)).withStyle(ChatFormatting.RED));
		}
		return true;
	}
	/** Un automate entre en jeu, s'il reste une patrouille à rejoindre. Dans sa capsule, il attend que ses yeux s'allument. */
	private static Mob naitre(ServerLevel l, Patrouille pat, String id, BlockPos b, boolean capsule) {
		if (PAT != pat || !(BuiltInRegistries.ENTITY_TYPE.get(ResourceLocation.parse(id)).create(l) instanceof Mob m)) return null; ServerPlayer p = l.getServer().getPlayerList().getPlayer(pat.joueur);
		m.moveTo(b.getX() + 0.5, b.getY() + (capsule ? .2 : 0), b.getZ() + 0.5, p == null ? 0 : (float) (Math.toDegrees(Math.atan2(p.getZ() - b.getZ(), p.getX() - b.getX())) - 90), 0f); m.setYBodyRot(m.getYRot()); m.setYHeadRot(m.getYRot());
		m.addTag("airain_patrouille"); m.setPersistenceRequired(); if (capsule) { m.setNoAi(true); m.setInvulnerable(true); }
		if (!l.addFreshEntity(m)) return null; pat.membres.add(m); return m;
	}
	private static void eveiller(Patrouille pat) { for (Mob m : pat.membres) { m.setNoAi(false); m.setInvulnerable(false); } pat.attend = 0; }

	// les membres restants repartent sous terre, sans rien laisser
	static void retirer() {
		for (Mob m : PAT.membres) if (m.isAlive()) m.discard();
		PAT = null;
	}

	static void tick(ServerTickEvent.Post e) {
		MinecraftServer s = e.getServer();
		int t = s.getTickCount();
		if (t % 20 != 7) return;
		// la patrouille en cours : elle marche vers son joueur, repart si elle le perd, est notée si elle tombe
		if (PAT != null) {
			ServerPlayer p = s.getPlayerList().getPlayer(PAT.joueur);
			// tombés au combat : retirés de la liste ; déchargés avec leur chunk : la patrouille repart
			PAT.membres.removeIf(m -> m.isDeadOrDying() || m.getRemovalReason() == RemovalReason.KILLED);
			boolean decharges = PAT.membres.stream().anyMatch(Entity::isRemoved);
			if (PAT.membres.isEmpty() && t < PAT.attend) return;             // le dirigeable arrive
			if (PAT.membres.isEmpty()) {
				if (p != null) {
					fr.chatmort.airain.chronique.Chronique.noter(s, "airain.chronique.j.patrouille", p.getGameProfile().getName());
					p.sendSystemMessage(Component.translatable("airain.patrouille.repoussee").withStyle(ChatFormatting.GOLD));
					Echo.donner(p, new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse("numismatics:sprocket"))));
				}
				PAT = null;
				return;
			}
			if (t < PAT.attend && p != null && !decharges && PAT.membres.stream().anyMatch(Mob::isNoAi)) return;   // pas encore sortis de leurs capsules
			if (p == null || decharges || t - PAT.debut > DUREE || p.level().dimension() != Level.OVERWORLD) { retirer(); return; }
			boolean proche = false;
			for (Mob m : PAT.membres) {
				if (m.getTarget() == null) { m.setTarget(p); m.getNavigation().moveTo(p.getX(), p.getY(), p.getZ(), 1.0); }
				if (m.distanceToSqr(p) <= 96 * 96) proche = true;
			}
			if (!proche) retirer();
			return;
		}
		// sinon : une chance qu'un joueur éligible voie arriver une patrouille
		if (t % 200 != 7) return;
		for (ServerPlayer p : s.getPlayerList().getPlayers()) {
			if (!eligible(p)) continue;
			// temps de jeu compté par joueur (avance de 200 à chaque vérification), gardé dans ses données
			CompoundTag d = garde(p);
			long temps = d.getLong("airain_patrouille_temps") + 200;
			d.putLong("airain_patrouille_temps", temps);
			if (PAT != null) continue;
			if (!d.contains("airain_patrouille_prochaine")) { d.putLong("airain_patrouille_prochaine", temps + PREMIERE); continue; }
			if (temps < d.getLong("airain_patrouille_prochaine")) continue;
			if (lancer(p)) d.putLong("airain_patrouille_prochaine", temps + ECART_MIN + p.getRandom().nextInt((int) (ECART_MAX - ECART_MIN)));
		}
	}
}
