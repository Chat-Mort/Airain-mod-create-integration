package fr.chatmort.airain.pack;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetActionBarTextPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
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
	static final long PREMIERE = 12000, ECART_MIN = 18000, ECART_MAX = 30000;  // en ticks de jeu du joueur
	static final int DUREE = 6000;           // une patrouille repart au bout de 5 min
	static final double LARGAGE = 0.35;      // part des patrouilles larguées du ciel
	static final String[] DIRECTIONS = {"est", "sud_est", "sud", "sud_ouest", "ouest", "nord_ouest", "nord", "nord_est"};

	/** La patrouille en cours. */
	static final class Patrouille { UUID joueur; int debut; final List<Mob> membres = new ArrayList<>(); }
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

	static boolean lancer(ServerPlayer p) {
		ServerLevel l = p.serverLevel();
		RandomSource r = p.getRandom();
		boolean largage = r.nextDouble() < LARGAGE;
		List<String> groupe = new ArrayList<>(List.of(ARAIGNEE, ARAIGNEE, SPHERE));
		if (r.nextDouble() < 0.3) groupe.add(GARDIENNE);
		double a = r.nextDouble() * 2 * Math.PI;
		int rayon = largage ? 0 : 28;
		int cx = (int) Math.floor(p.getX() + Math.cos(a) * rayon), cz = (int) Math.floor(p.getZ() + Math.sin(a) * rayon);
		Patrouille pat = new Patrouille();
		for (int i = 0; i < groupe.size(); i++) {
			double b = a + (i - 1.5) * 0.6;
			int x = (int) Math.floor(cx + Math.cos(b) * (largage ? 7 : 3)), z = (int) Math.floor(cz + Math.sin(b) * (largage ? 7 : 3));
			Integer sol = surface(l, x, z);
			if (sol == null) continue;
			int y = largage ? Math.max(sol, p.getBlockY()) + 24 : sol;
			Entity e = BuiltInRegistries.ENTITY_TYPE.get(ResourceLocation.parse(groupe.get(i))).create(l);
			if (!(e instanceof Mob m)) continue;
			m.moveTo(x + 0.5, y, z + 0.5, r.nextFloat() * 360f, 0f);
			m.addTag("airain_patrouille");
			m.setPersistenceRequired();
			if (largage) m.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 300, 0));
			if (l.addFreshEntity(m)) pat.membres.add(m);
		}
		if (pat.membres.isEmpty()) return false;
		pat.joueur = p.getUUID();
		pat.debut = p.server.getTickCount();
		PAT = pat;
		if (largage) {
			l.playSound(null, p.getX(), p.getY() + 20, p.getZ(), SoundEvents.ELYTRA_FLYING, SoundSource.HOSTILE, 3f, 0.4f);
			l.playSound(null, p.getX(), p.getY() + 20, p.getZ(), SoundEvents.ENDER_DRAGON_FLAP, SoundSource.HOSTILE, 2f, 0.5f);
			l.sendParticles(ParticleTypes.LARGE_SMOKE, p.getX(), p.getY() + 26, p.getZ(), 60, 8, 1, 8, 0.02);
			barre(l, p, Component.translatable("airain.patrouille.largage").withStyle(ChatFormatting.RED));
		} else {
			l.playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.RAID_HORN.value(), SoundSource.HOSTILE, 0.6f, 1.4f);
			double ang = Math.atan2(cz - p.getZ(), cx - p.getX()) * 180 / Math.PI;     // 0 = est, 90 = sud
			String dir = DIRECTIONS[(((int) Math.round(ang / 45) % 8) + 8) % 8];
			barre(l, p, Component.translatable("airain.patrouille.approche", Component.translatable("airain.direction." + dir)).withStyle(ChatFormatting.RED));
		}
		return true;
	}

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
			if (PAT.membres.isEmpty()) {
				if (p != null) {
					fr.chatmort.airain.chronique.Chronique.noter(s, "airain.chronique.j.patrouille", p.getGameProfile().getName());
					p.sendSystemMessage(Component.translatable("airain.patrouille.repoussee").withStyle(ChatFormatting.GOLD));
					Echo.donner(p, new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse("numismatics:sprocket"))));
				}
				PAT = null;
				return;
			}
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
			CompoundTag d = p.getPersistentData();
			long temps = d.getLong("airain_patrouille_temps") + 200;
			d.putLong("airain_patrouille_temps", temps);
			if (PAT != null) continue;
			if (!d.contains("airain_patrouille_prochaine")) { d.putLong("airain_patrouille_prochaine", temps + PREMIERE); continue; }
			if (temps < d.getLong("airain_patrouille_prochaine")) continue;
			if (lancer(p)) d.putLong("airain_patrouille_prochaine", temps + ECART_MIN + p.getRandom().nextInt((int) (ECART_MAX - ECART_MIN)));
		}
	}
}
