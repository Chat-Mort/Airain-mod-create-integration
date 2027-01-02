package fr.chatmort.airain.armure;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import fr.chatmort.airain.effets.Geste;
import fr.chatmort.airain.effets.Spectacle;
import fr.chatmort.airain.effets.scene.Scene;
import fr.chatmort.airain.effets.scene.ScenePaquet;
import fr.chatmort.airain.effets.scene.SceneIaiEcho;
import fr.chatmort.airain.effets.scene.SceneTourbillonEcho;
import fr.chatmort.airain.effets.scene.SceneTourbillon;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.event.entity.player.CriticalHitEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/** Effets des armes sacrées et impériales, et Filon de la pioche. */
public final class Armes {
	private Armes() {}

	/** Ce qu'une attaque de zone peut toucher : les monstres et ce qui vise le joueur, jamais un gardien ni un animal apprivoisé. */
	static boolean ennemi(Player p, LivingEntity e) {
		if (e == p || !e.isAlive() || e instanceof Player || e instanceof fr.chatmort.airain.gardien.GardienEntity) return false;
		if (e instanceof OwnableEntity o && o.getOwnerUUID() != null) return false;
		return e instanceof Enemy || (e instanceof Mob m && m.getTarget() == p);
	}

	/** Une arme de lignée ne livre ses pouvoirs qu'à ceux qui ont choisi sa fin. */
	static boolean autorise(Player p, Lignee l) {
		if (Armures.autorise(p, l)) return true;
		p.displayClientMessage(net.minecraft.network.chat.Component.translatable("airain.lignee.refus_" + l.cle()), true);
		return false;
	}

	// ------------------------------------------------------------ épée de l'Écho : Onde sonique
	static void onde(ServerLevel sl, ServerPlayer p, LivingEntity cible, int palier) {
		var d = cible.getPersistentData();
		long t = sl.getGameTime();
		int n = (t - d.getLong("airain_onde_t") > 100 ? 0 : d.getInt("airain_onde")) + 1;
		d.putLong("airain_onde_t", t);
		if (n < (palier == 2 ? 4 : 5)) { d.putInt("airain_onde", n); return; }
		d.putInt("airain_onde", 0);
		Geste.ONDE.envoyer(p);                                                 // 2.0 : la lame se tend, l'œil d'Écho s'ouvre au bout
		int id = scene(sl, Scene.ONDE, p, cible.getId(), palier == 2 ? 1 : .5f);
		Vec3 visee = centre(cible).subtract(p.getEyePosition()).normalize();
		son(sl, p, 2, SoundEvents.SCULK_CLICKING, 1f, 0.6f);
		son(sl, p, 6, SoundEvents.WARDEN_SONIC_CHARGE, 0.9f, 1.6f);
		son(sl, p, 10, SoundEvents.SCULK_CLICKING, 0.8f, 0.9f);
		son(sl, p, 13, SoundEvents.SCULK_CLICKING, 0.8f, 1.1f);
		Spectacle.plusTard(sl, 20, () -> ondeFrappe(sl, p, cible, palier, visee, id));   // l'œil hurle à 1 s
		son(sl, p, 49, SoundEvents.SCULK_CLICKING, 0.7f, 0.5f);
		son(sl, p, 69, SoundEvents.POINTED_DRIPSTONE_DRIP_WATER_INTO_CAULDRON, 1f, 0.7f);
	}

	private static void ondeFrappe(ServerLevel sl, ServerPlayer p, LivingEntity cible, int palier, Vec3 visee, int id) {
		if (!p.isAlive() || p.level() != sl) return;
		Vec3 de = p.getEyePosition(), dir = cible.isAlive() && cible.level() == sl ? centre(cible).subtract(de).normalize() : visee;
		double portee = palier == 2 ? 12 : 6;
		// l'onde traverse : tout ce qui est sur la ligne est touché, armure ignorée
		var boite = new net.minecraft.world.phys.AABB(de, de.add(dir.scale(portee))).inflate(1);
		List<LivingEntity> touches = sl.getEntitiesOfClass(LivingEntity.class, boite, e -> (ennemi(p, e) || e == cible) && centre(e).subtract(de).cross(dir).length() <= 1.2);
		touches.sort(java.util.Comparator.comparingDouble(p::distanceToSqr));
		float cap = (float) (Mth.atan2(-dir.x, dir.z) * Mth.RAD_TO_DEG), pente = (float) Mth.clamp(dir.y / Math.max(.2, dir.horizontalDistance()), -1, 1);
		ScenePaquet.envoyer(sl, Scene.ONDE, id, true, p.getId(), -1, 0, p.position(), cap, palier == 2 ? 1 : .5f, pente, ids(touches));
		for (LivingEntity e : touches)
			Spectacle.plusTard(sl, 1 + (int) (Math.max(0, e.distanceTo(p) - 2.6) / 1.7), () -> {      // l'onde met un instant à les atteindre, puis les souffle
				if (!e.isAlive() || e.level() != sl || !p.isAlive()) return;
				e.invulnerableTime = 0;
				e.hurt(sl.damageSources().sonicBoom(p), palier == 2 ? 10f : 6f);
				e.knockback(1.1, -dir.x, -dir.z);
			});
		sl.playSound(null, p.blockPosition(), SoundEvents.WARDEN_SONIC_BOOM, SoundSource.PLAYERS, 1f, 1.1f);
	}

	/** Annonce la scène d'un pouvoir à tous les joueurs proches et rend son numéro. */
	private static int scene(ServerLevel sl, int genre, ServerPlayer p, int cible, float force) {
		int id = ScenePaquet.nouveau();
		ScenePaquet.envoyer(sl, genre, id, false, p.getId(), cible, net.minecraft.core.registries.BuiltInRegistries.ITEM.getId(p.getMainHandItem().getItem()), p.position(), p.getYRot(), force, 0);
		return id;
	}
	private static int[] ids(List<LivingEntity> l) { return l.stream().limit(ScenePaquet.MAX).mapToInt(LivingEntity::getId).toArray(); }

	// ------------------------------------------------------------ pioche de l'Écho : Écholocation
	private record Reperes(ServerLevel sl, String tag, long fin) {}
	private static final List<Reperes> REPERES = new ArrayList<>();

	// Loupe de la couronne (1.69.1) : un bloc marqué devient un repère lumineux, retiré au bout de « duree » ticks
	public static void repere(ServerLevel sl, BlockPos b, String tag, int duree) {
		String etat = net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(sl.getBlockState(b).getBlock()).toString();
		sl.getServer().getCommands().performPrefixedCommand(sl.getServer().createCommandSourceStack().withLevel(sl).withSuppressedOutput().withPermission(4),
			"summon minecraft:block_display " + b.getX() + " " + b.getY() + " " + b.getZ()
				+ " {block_state:{Name:\"" + etat + "\"},Glowing:1b,glow_color_override:16045716,brightness:{sky:15,block:15},Tags:[\"" + tag + "\"]}");
		REPERES.add(new Reperes(sl, tag, sl.getGameTime() + duree));
	}

	static void echolocation(ServerPlayer p, PiocheItem pioche) {
		if (p.getCooldowns().isOnCooldown(pioche)) return;
		ServerLevel sl = p.serverLevel();
		int r = pioche.rayonEcho(), nb = 0;
		String tag = "airain_eclo_" + p.getId() + "_" + sl.getGameTime();
		BlockPos c = p.blockPosition();
		for (BlockPos b : BlockPos.betweenClosed(c.offset(-r, -r, -r), c.offset(r, r, r))) {
			if (nb >= 48) break;
			BlockState s = sl.getBlockState(b);
			if (!s.is(Tags.Blocks.ORES)) continue;
			nb++;
			String etat = net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(s.getBlock()).toString();
			sl.getServer().getCommands().performPrefixedCommand(sl.getServer().createCommandSourceStack().withLevel(sl).withSuppressedOutput().withPermission(4),
				"summon minecraft:block_display " + b.getX() + " " + b.getY() + " " + b.getZ()
					+ " {block_state:{Name:\"" + etat + "\"},Glowing:1b,glow_color_override:12492543,brightness:{sky:15,block:15},Tags:[\"" + tag + "\"]}");
		}
		REPERES.add(new Reperes(sl, tag, sl.getGameTime() + 100));
		sl.playSound(null, p.blockPosition(), SoundEvents.WARDEN_HEARTBEAT, SoundSource.PLAYERS, 1f, 1.4f);
		sl.playSound(null, p.blockPosition(), SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 1f, 0.8f);
		for (int i = 0; i < 32; i++) {
			double a = i * Math.PI * 2 / 32;
			sl.sendParticles(fr.chatmort.airain.effets.Effets.PHALENE.get(), p.getX(), p.getY() + 0.3, p.getZ(), 0, Math.cos(a), 0.02, Math.sin(a), 0.3);
		}
		p.displayClientMessage(net.minecraft.network.chat.Component.translatable("airain.arme.pioche_echo.trouve", nb), true);
		fr.chatmort.airain.effets.Geste.ECHO.envoyer(p);                     // 2.0 : l'onde passe aussi dans la vue
		p.getCooldowns().addCooldown(pioche, 100);
	}

	static float degats(Player p) { return (float) p.getAttributeValue(Attributes.ATTACK_DAMAGE); }

	static void arc(ServerLevel sl, Vec3 de, Vec3 a) {
		int pas = Math.max(2, (int) (de.distanceTo(a) * 3));
		for (int i = 0; i <= pas; i++) {
			Vec3 q = de.lerp(a, i / (double) pas);
			sl.sendParticles(fr.chatmort.airain.effets.Effets.ECLAT_LUNE.get(), q.x + (sl.random.nextDouble() - .5) * .3, q.y + (sl.random.nextDouble() - .5) * .3,
				q.z + (sl.random.nextDouble() - .5) * .3, 1, 0, 0, 0, 0);
		}
	}

	static Vec3 centre(LivingEntity e) { return e.position().add(0, e.getBbHeight() * 0.55, 0); }

	// ------------------------------------------------------------ épée : Jugement
	static void jugement(ServerLevel sl, ServerPlayer p, LivingEntity cible, int palier) {
		var d = cible.getPersistentData();
		long t = sl.getGameTime();
		int n = (t - d.getLong("airain_jugement_t") > 100 ? 0 : d.getInt("airain_jugement")) + 1;
		d.putLong("airain_jugement_t", t);
		int seuil = palier == 2 ? 4 : 5;
		if (n < seuil) { d.putInt("airain_jugement", n); return; }
		d.putInt("airain_jugement", 0);
		fr.chatmort.airain.effets.Geste.JUGEMENT.envoyer(p);                   // 2.0 : la lame levée, puis abattue avec l'épée du ciel
		int id = fr.chatmort.airain.effets.scene.ScenePaquet.nouveau();
		int arme = net.minecraft.core.registries.BuiltInRegistries.ITEM.getId(p.getMainHandItem().getItem());
		fr.chatmort.airain.effets.scene.ScenePaquet.envoyer(sl, id, false, p.getId(), cible.getId(), arme, cible.position());
		// la scène en sons : le sceau, les engrenages, la tension, la chute
		son(sl, cible, 0, SoundEvents.BEACON_ACTIVATE, 0.9f, 1.5f);
		for (int k = 0; k < 4; k++) son(sl, cible, 5 + k * 3, SoundEvents.CHAIN_PLACE, 0.8f, 0.6f + k * 0.08f);
		son(sl, cible, 10, SoundEvents.PISTON_EXTEND, 0.7f, 0.5f);
		son(sl, cible, 18, SoundEvents.BELL_BLOCK, 1f, 0.6f);
		son(sl, cible, 20, SoundEvents.TRIDENT_RIPTIDE_3.value(), 0.7f, 0.7f);
		fr.chatmort.airain.effets.Spectacle.plusTard(sl, 23, () -> jugementFrappe(sl, p, cible, palier, id));   // l'épée touche le sol à 1,16 s
		son(sl, cible, 54, SoundEvents.BEACON_DEACTIVATE, 0.8f, 1.3f);
	}

	private static void son(ServerLevel sl, LivingEntity c, int ticks, net.minecraft.sounds.SoundEvent s, float volume, float hauteur) {
		Runnable r = () -> sl.playSound(null, c.getX(), c.getY(), c.getZ(), s, SoundSource.PLAYERS, volume, hauteur);
		if (ticks == 0) r.run(); else fr.chatmort.airain.effets.Spectacle.plusTard(sl, ticks, r);
	}

	/** L'impact. Si la cible est morte ou partie entre-temps, l'épée tombe quand même : au palier 2, les voisins sont touchés. */
	private static void jugementFrappe(ServerLevel sl, ServerPlayer p, LivingEntity cible, int palier, int id) {
		if (cible.level() != sl) return;
		sl.playSound(null, cible.blockPosition(), fr.chatmort.airain.effets.Sons.JUGEMENT.get(), SoundSource.PLAYERS, 1.2f, 0.7f);
		sl.playSound(null, cible.blockPosition(), SoundEvents.ANVIL_LAND, SoundSource.PLAYERS, 0.7f, 0.5f);
		sl.playSound(null, cible.blockPosition(), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 0.8f, 0.6f);
		if (!p.isAlive() || p.level() != sl) return;
		if (cible.isAlive()) jugementTouche(sl, p, cible, palier == 2 ? 8f : 5f);
		if (palier < 2) return;
		List<LivingEntity> voisins = sl.getEntitiesOfClass(LivingEntity.class, cible.getBoundingBox().inflate(6), e -> e != cible && ennemi(p, e));
		voisins.sort(java.util.Comparator.comparingDouble(cible::distanceToSqr));
		voisins = voisins.subList(0, Math.min(2, voisins.size()));
		if (voisins.isEmpty()) return;
		fr.chatmort.airain.effets.scene.ScenePaquet.envoyer(sl, id, true, p.getId(), cible.getId(), 0, cible.position(), voisins.stream().mapToInt(LivingEntity::getId).toArray());
		int k = 0;
		for (LivingEntity v : voisins)                                          // les petites épées tombent à 1,51 s puis 1,65 s
			fr.chatmort.airain.effets.Spectacle.plusTard(sl, k++ == 0 ? 7 : 10, () -> {
				if (!v.isAlive() || v.level() != sl || !p.isAlive()) return;
				jugementTouche(sl, p, v, 6f);
				sl.playSound(null, v.blockPosition(), SoundEvents.TRIDENT_THUNDER.value(), SoundSource.PLAYERS, 0.35f, 1.7f);
			});
	}

	private static void jugementTouche(ServerLevel sl, ServerPlayer p, LivingEntity e, float force) {
		e.invulnerableTime = 0;
		e.hurt(sl.damageSources().indirectMagic(p, p), force);
	}

	// ------------------------------------------------------------ twinblade : second coup différé, tourbillon
	private record Coup(UUID joueur, LivingEntity cible, float degats, long quand) {}
	private static final List<Coup> COUPS = new ArrayList<>();

	static void doubleCoup(ServerPlayer p, LivingEntity cible, int palier) {
		COUPS.add(new Coup(p.getUUID(), cible, degats(p) * (palier == 2 ? 0.5f : 0.25f), cible.level().getGameTime() + 4));
		fr.chatmort.airain.effets.Geste.DOUBLE.envoyer(p);                     // 2.0 : le revers avec l'autre bout
	}

	static void tourbillon(ServerPlayer p, ArmeItem arme) {
		if (p.getCooldowns().isOnCooldown(arme)) return;
		ServerLevel sl = p.serverLevel();
		p.getCooldowns().addCooldown(arme, 80);
		if (arme.echo()) { tour(sl, p); return; }
		Geste.TOURBILLON.envoyer(p);                                           // 2.0 : la lame tournoie au-dessus de la tête (le joueur ne tourne plus)
		int id = scene(sl, Scene.TOURBILLON, p, -1, 1);
		for (int k = 0; k < 7; k++) son(sl, p, new int[] {0, 6, 11, 16, 20, 24, 28}[k], SoundEvents.PLAYER_ATTACK_SWEEP, 0.9f, 0.6f + k * 0.13f);
		son(sl, p, 22, SoundEvents.CHAIN_PLACE, 1f, 0.6f);
		son(sl, p, 25, SoundEvents.ANVIL_PLACE, 0.5f, 0.8f);
		Spectacle.plusTard(sl, 17, () -> {                                      // les rubans dessinent la roue : les ennemis proches sont entaillés
			if (!p.isAlive() || p.level() != sl) return;
			List<LivingEntity> l = sl.getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(5, 1.5, 5), e -> ennemi(p, e) && e.distanceTo(p) <= 5);
			for (LivingEntity e : l) { e.invulnerableTime = 0; e.hurt(sl.damageSources().playerAttack(p), degats(p) * 0.4f); }
			if (!l.isEmpty()) ScenePaquet.envoyer(sl, Scene.TOURBILLON, id, true, p.getId(), 0, 0, p.position(), 0, 1, 0, ids(l));
		});
		Spectacle.plusTard(sl, 32, () -> roue(sl, p, arme, id));
	}

	/** Tourbillon de l'Écho : la tour de cercles s'effondre deux fois ; la première vague fige les ennemis, la seconde les emporte. */
	private static void tour(ServerLevel sl, ServerPlayer p) {
		Geste.TOURBILLON_ECHO.envoyer(p);
		int id = scene(sl, Scene.TOURBILLON_ECHO, p, -1, 1);
		son(sl, p, 3, SoundEvents.TRIDENT_THROW.value(), 1f, 0.7f);
		for (int k = 0; k < 5; k++) son(sl, p, 7 + k * 3, SoundEvents.AMETHYST_BLOCK_CHIME, 1.4f, 0.6f + k * 0.2f);     // un étage, une note
		son(sl, p, 9, SoundEvents.BEACON_ACTIVATE, 0.9f, 1.3f);
		son(sl, p, 42, SoundEvents.BEACON_POWER_SELECT, 0.8f, 0.7f);                                                  // la tour remonte à rebours
		son(sl, p, 62, SoundEvents.CHAIN_PLACE, 1f, 0.8f);
		son(sl, p, 63, SoundEvents.AMETHYST_CLUSTER_BREAK, 0.8f, 0.6f);
		Spectacle.plusTard(sl, 6, () -> {                                       // la tour se plante ici, la même place pour tous
			if (!p.isAlive() || p.level() != sl) return;
			Vec3 c = p.position();
			ScenePaquet.envoyer(sl, Scene.TOURBILLON_ECHO, id, true, p.getId(), -1, 0, c, 0, 1, 0);
			Set<LivingEntity> vus = new java.util.LinkedHashSet<>();
			for (int n = 0; n < 2; n++) { boolean seconde = n == 1; Spectacle.plusTard(sl, Math.round(((seconde ? SceneTourbillonEcho.T2 : SceneTourbillonEcho.T1) + SceneTourbillonEcho.PART) * 20) - 6, () -> vague(sl, p, c, id, vus, seconde)); }
		});
	}

	/** Une vague tranchante : elle frappe chaque ennemi au moment où elle l'atteint, jusqu'à dix blocs. */
	private static void vague(ServerLevel sl, ServerPlayer p, Vec3 c, int id, Set<LivingEntity> vus, boolean seconde) {
		if (!p.isAlive() || p.level() != sl) return;
		sl.playSound(null, c.x, c.y, c.z, SoundEvents.TRIDENT_RIPTIDE_3.value(), SoundSource.PLAYERS, seconde ? 1.2f : 0.9f, seconde ? 0.6f : 0.8f);
		sl.playSound(null, c.x, c.y, c.z, SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 1.4f, seconde ? 0.6f : 0.9f);
		if (seconde) sl.playSound(null, c.x, c.y, c.z, SoundEvents.WARDEN_SONIC_BOOM, SoundSource.PLAYERS, 0.4f, 1.6f);
		java.util.function.Function<Double, List<LivingEntity>> autour = r -> sl.getEntitiesOfClass(LivingEntity.class, new net.minecraft.world.phys.AABB(c, c).inflate(r, 0, r).expandTowards(0, 2.2, 0).expandTowards(0, -.5, 0),
			e -> ennemi(p, e) && e.position().subtract(c).horizontalDistance() <= r && e.hasLineOfSight(p));
		for (LivingEntity e : autour.apply(10.8)) vus.add(e);
		if (!vus.isEmpty()) ScenePaquet.envoyer(sl, Scene.TOURBILLON_ECHO, id, true, p.getId(), 0, 0, c, 0, 1, 0, ids(new ArrayList<>(vus)));
		Set<Integer> deja = new HashSet<>();
		for (int k = 0; k <= 13; k++) {
			double r = SceneTourbillonEcho.ray((k + 1) / 20f) + .3;
			Spectacle.plusTard(sl, k, () -> {
				if (!p.isAlive() || p.level() != sl) return;
				for (LivingEntity e : autour.apply(r)) {
					if (!deja.add(e.getId())) continue;
					e.invulnerableTime = 0;
					e.hurt(sl.damageSources().playerAttack(p), degats(p) * 0.4f);
					if (!seconde) { e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 22, 6, false, false)); e.setDeltaMovement(0, Math.min(0, e.getDeltaMovement().y), 0); }      // figé jusqu'à l'écho
					else { Vec3 d = e.position().subtract(c).multiply(1, 0, 1).normalize(); double f = 1 - Mth.clamp(e.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.KNOCKBACK_RESISTANCE), 0, 1);
						e.setDeltaMovement(new Vec3(-d.z * .7 + d.x * .35, .48, d.x * .7 + d.z * .35).scale(f)); }                    // emporté en spirale
					e.hurtMarked = true;
				}
			});
		}
	}

	/** La roue se détache et s'élargit : elle fauche chaque ennemi au moment où elle passe sur lui. */
	private static void roue(ServerLevel sl, ServerPlayer p, ArmeItem arme, int id) {
		if (!p.isAlive() || p.level() != sl) return;
		Vec3 c = p.position();
		ScenePaquet.envoyer(sl, Scene.TOURBILLON, id, true, p.getId(), -1, 0, c, 0, 1, 0);
		sl.playSound(null, p.blockPosition(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 1.2f, 0.5f);
		sl.playSound(null, p.blockPosition(), SoundEvents.TRIDENT_RIPTIDE_2.value(), SoundSource.PLAYERS, 0.8f, 0.8f);
		Set<Integer> deja = new HashSet<>();
		for (int k = 0; k <= 14; k++) {
			double r = SceneTourbillon.rayon((k + 1) / 20f) + .5;
			Spectacle.plusTard(sl, k, () -> {
				if (!p.isAlive() || p.level() != sl) return;
				for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, new net.minecraft.world.phys.AABB(c, c).inflate(r, 0, r).expandTowards(0, 2.2, 0).expandTowards(0, -.5, 0),
						e -> !deja.contains(e.getId()) && ennemi(p, e) && e.position().subtract(c).horizontalDistance() <= r && e.hasLineOfSight(p))) {
					deja.add(e.getId());
					e.invulnerableTime = 0;
					e.hurt(sl.damageSources().playerAttack(p), degats(p) * 0.4f);
					e.knockback(0.9, c.x - e.getX(), c.z - e.getZ());
				}
			});
		}
		son(sl, p, 14, SoundEvents.ANVIL_BREAK, 0.4f, 1.4f);
		son(sl, p, 18, SoundEvents.AMETHYST_CLUSTER_BREAK, 0.8f, 0.8f);
	}

	// ------------------------------------------------------------ katana : Iai (ruée) et Second souffle
	private static final Map<UUID, Long> CRITIQUE = new HashMap<>();      // coup critique garanti jusqu'à

	static void iai(ServerPlayer p, ArmeItem arme, int palier) {
		if (p.getCooldowns().isOnCooldown(arme)) return;
		ServerLevel sl = p.serverLevel();
		p.getCooldowns().addCooldown(arme, palier == 2 ? 60 : 100);
		boolean echo = arme.echo();
		(echo ? Geste.IAI_ECHO : Geste.IAI).envoyer(p);                                                  // 2.0 : la garde, la ruée, puis on rengaine
		int id = scene(sl, echo ? Scene.IAI_ECHO : Scene.IAI, p, -1, palier == 2 ? 12 : 8);
		son(sl, p, 0, SoundEvents.BEACON_AMBIENT, 1f, 0.7f);
		son(sl, p, 4, SoundEvents.BELL_RESONATE, 0.8f, 1.2f);
		Spectacle.plusTard(sl, 19, () -> ruee(sl, p, arme, palier, id));        // 0,95 s
	}

	/** La ruée : on traverse tout ce qui est devant, d'un seul trait. Rien ne se passe encore : la coupe s'ouvrira en rengainant. */
	private static void ruee(ServerLevel sl, ServerPlayer p, ArmeItem arme, int palier, int id) {
		if (!p.isAlive() || p.level() != sl || p.getMainHandItem().getItem() != arme || p.isPassenger() || p.isSleeping()) return;
		Vec3 de = p.position(), dir = Vec3.directionFromRotation(0, p.getYRot()), a = arrivee(sl, p, dir, palier == 2 ? 12 : 8);
		double loin = a.subtract(de).horizontalDistance();
		List<LivingEntity> touches = sl.getEntitiesOfClass(LivingEntity.class, new net.minecraft.world.phys.AABB(de, a).inflate(2.2, 1.5, 2.2), e -> {
			if (!ennemi(p, e)) return false;
			Vec3 v = e.position().subtract(de);
			double k = v.x * dir.x + v.z * dir.z;
			return k > -.8 && k < loin + 1 && Math.abs(v.x * dir.z - v.z * dir.x) < 1.6 + e.getBbWidth() / 2;
		});
		touches.sort(java.util.Comparator.comparingDouble(e -> e.distanceToSqr(de)));
		ScenePaquet.envoyer(sl, arme.echo() ? Scene.IAI_ECHO : Scene.IAI, id, true, p.getId(), -1, 0, de, p.getYRot(), (float) loin, (float) (a.y - de.y), ids(touches));
		p.connection.teleport(a.x, a.y, a.z, p.getYRot(), p.getXRot(), java.util.EnumSet.of(net.minecraft.world.entity.RelativeMovement.Y_ROT, net.minecraft.world.entity.RelativeMovement.X_ROT));
		p.fallDistance = 0;
		for (LivingEntity e : touches) e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 24, 6, false, false));   // le temps retient son souffle
		CRITIQUE.put(p.getUUID(), sl.getGameTime() + 22 + 60);
		sl.playSound(null, a.x, a.y, a.z, fr.chatmort.airain.effets.Sons.AUBE.get(), SoundSource.PLAYERS, 1f, 1f);
		sl.playSound(null, a.x, a.y, a.z, SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 1f, 1.6f);
		son(sl, p, 21, SoundEvents.FLINTANDSTEEL_USE, 0.9f, 0.6f);             // la garde touche le fourreau
		Spectacle.plusTard(sl, 22, () -> coupe(sl, p, arme, touches, de.lerp(a, .5), de, dir, (float) loin));
		if (arme.echo()) {                                                    // l'écho : cinq reflets, puis la lune
			for (int k = 0; k < 5; k++) son(sl, p, 3 + Math.round(k * 2.6f), SoundEvents.AMETHYST_BLOCK_CHIME, 1.2f, 0.8f + k * 0.22f);
			son(sl, p, 1, SoundEvents.GLASS_BREAK, 0.9f, 0.7f);
			son(sl, p, 38, SoundEvents.WARDEN_SONIC_CHARGE, 0.5f, 1.7f);
			son(sl, p, 41, SoundEvents.TRIDENT_RIPTIDE_3.value(), 1.2f, 0.6f);
			son(sl, p, 50, SoundEvents.GLASS_BREAK, 1f, 0.5f);
		}
	}

	/** Jusqu'où va la ruée : on monte une marche, on suit la pente, on s'arrête au mur, et jamais au-dessus du vide ou de la lave. */
	private static Vec3 arrivee(ServerLevel sl, ServerPlayer p, Vec3 dir, double loin) {
		Vec3 o = p.position(), q = o, sur = o;
		var boite = p.getBoundingBox().deflate(.05, 0, .05).move(0, .01, 0);
		for (double k = .25; k <= loin; k += .25) {
			Vec3 n = new Vec3(o.x + dir.x * k, q.y, o.z + dir.z * k);
			double haut = 0;
			while (haut <= 1.01 && !sl.noCollision(p, boite.move(n.subtract(o).add(0, haut, 0)))) haut += .25;
			if (haut > 1.01 || !sl.getWorldBorder().isWithinBounds(n.x, n.z)) break;
			n = n.add(0, haut, 0);
			double bas = 0;
			while (bas < 1.25 && sl.noCollision(p, boite.move(n.subtract(o).add(0, -bas - .0625, 0)))) bas += .0625;
			boolean sol = bas < 1.25;
			q = sol ? n.add(0, -bas, 0) : n;
			BlockPos b = BlockPos.containing(q);
			if (sol && !sl.getFluidState(b).is(net.minecraft.tags.FluidTags.LAVA) && !sl.getFluidState(b.below()).is(net.minecraft.tags.FluidTags.LAVA)) sur = q;
		}
		return sur;
	}

	/** Le déclic : tout ce qui a été traversé est tranché d'un coup. */
	private static void coupe(ServerLevel sl, ServerPlayer p, ArmeItem arme, List<LivingEntity> touches, Vec3 milieu, Vec3 de, Vec3 dir, float loin) {
		sl.playSound(null, milieu.x, milieu.y, milieu.z, SoundEvents.PLAYER_ATTACK_CRIT, SoundSource.PLAYERS, 1.2f, 0.7f);
		sl.playSound(null, milieu.x, milieu.y, milieu.z, SoundEvents.TRIDENT_THUNDER.value(), SoundSource.PLAYERS, 0.4f, 1.6f);
		sl.playSound(null, milieu.x, milieu.y, milieu.z, SoundEvents.CHERRY_LEAVES_BREAK, SoundSource.PLAYERS, 1.2f, 0.8f);
		if (!p.isAlive() || p.level() != sl) return;
		for (LivingEntity c : touches) {
			if (!c.isAlive() || c.level() != sl) continue;
			c.invulnerableTime = 0;
			c.hurt(sl.damageSources().playerAttack(p), degats(p));
			if (!c.isAlive() && arme.palier == 2 && !arme.echo()) p.getCooldowns().removeCooldown(arme);    // achevé : on peut enchaîner
			if (arme.echo() && c.isAlive()) {                                               // écho de lame : la lune refrappe, au moment où elle passe sur lui
				Vec3 v = c.position().subtract(de);
				float quand = SceneIaiEcho.passe(4.6f - (float) (v.x * dir.x + v.z * dir.z), loin) - SceneIaiEcho.C;
				COUPS.add(new Coup(p.getUUID(), c, degats(p) * (arme.palier == 2 ? 0.8f : 0.5f), sl.getGameTime() + Math.round(quand * 20)));
			}
		}
	}

	/** Second souffle : le premier coup après une ruée est critique ; les critiques du katana frappent plus fort. */
	public static void critique(CriticalHitEvent e) {
		if (!(e.getEntity().getMainHandItem().getItem() instanceof ArmeItem arme) || arme.type != ArmeItem.Type.KATANA) return;
		Long jusqua = CRITIQUE.get(e.getEntity().getUUID());
		if (jusqua != null && e.getEntity().level().getGameTime() <= jusqua) {
			e.setCriticalHit(true);
			CRITIQUE.remove(e.getEntity().getUUID());
		}
		if (e.isCriticalHit()) e.setDamageMultiplier(arme.palier == 2 ? 2.0f : 1.75f);
	}

	// ------------------------------------------------------------ espadon : Fracas
	static void fracas(ServerPlayer p, ArmeItem arme, int palier) {
		if (p.getCooldowns().isOnCooldown(arme)) return;
		p.getCooldowns().addCooldown(arme, palier == 2 ? 100 : 140);
		Geste.FRACAS.envoyer(p);                                               // 2.0 : les plaques se verrouillent, puis tout le corps abat le marteau
		ServerLevel sl = p.serverLevel();
		float q = palier == 2 ? 1 : 2 / 3f;
		int id = scene(sl, arme.echo() ? Scene.GLAS : Scene.FRACAS, p, -1, q);
		if (arme.echo()) {
			son(sl, p, 0, SoundEvents.SOUL_ESCAPE.value(), 1.5f, 0.7f);
			son(sl, p, 7, SoundEvents.CHAIN_PLACE, 1f, 0.5f);
			son(sl, p, 11, SoundEvents.CHAIN_FALL, 1f, 0.5f);
			Spectacle.plusTard(sl, 22, () -> glas(sl, p, arme, palier, id, q));    // la cloche sonne à 1,1 s, 1,95 s et 2,8 s
			return;
		}
		for (int k = 0; k < 6; k++) son(sl, p, 6 + k * 2, SoundEvents.ANVIL_PLACE, 0.35f, 1.1f + k * 0.1f);
		son(sl, p, 15, SoundEvents.FIRECHARGE_USE, 0.6f, 0.5f);
		Spectacle.plusTard(sl, 23, () -> fracasFrappe(sl, p, arme, palier, id, q));  // 1,14 s
	}

	/** Le centre du coup : devant celui qui frappe, ou contre le mur s'il y en a un. */
	private static Vec3 devant(ServerLevel sl, ServerPlayer p, int genre, float q) {
		return p.position().add(Vec3.directionFromRotation(0, p.getYRot()).scale(ScenePaquet.devant(sl, p.position(), p.getYRot(), genre == Scene.FRACAS ? 2.7 * q : 6 * q - .4)));
	}
	private static List<LivingEntity> autour(ServerLevel sl, ServerPlayer p, Vec3 c, double r) {
		return sl.getEntitiesOfClass(LivingEntity.class, new net.minecraft.world.phys.AABB(c, c).inflate(r, 2.5, r), e -> ennemi(p, e) && e.position().subtract(c).horizontalDistance() <= r);
	}
	private static void use(ServerPlayer p, ArmeItem arme) { if (p.getMainHandItem().getItem() == arme) p.getMainHandItem().hurtAndBreak(2, p, EquipmentSlot.MAINHAND); }

	private static void fracasFrappe(ServerLevel sl, ServerPlayer p, ArmeItem arme, int palier, int id, float q) {
		if (!p.isAlive() || p.level() != sl) return;
		double r = palier == 2 ? 6 : 4;
		Vec3 c = devant(sl, p, Scene.FRACAS, q);
		List<LivingEntity> touches = autour(sl, p, c, r);
		ScenePaquet.envoyer(sl, Scene.FRACAS, id, true, p.getId(), -1, 0, p.position(), p.getYRot(), q, 0, ids(touches));
		for (LivingEntity e : touches) {
			e.invulnerableTime = 0;
			e.hurt(sl.damageSources().playerAttack(p), palier == 2 ? 10f : 6f);
			e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 2));
			// le piston le plus proche le projette en l'air
			Vec3 v = e.position().subtract(c);
			int i = Math.floorMod(Math.round((float) ((Math.atan2(v.z, v.x) + Math.PI / 2) / (Math.PI * 2) * 10)), 10);
			Spectacle.plusTard(sl, 6 + (int) (i * 3 % 10 * 1.1), () -> {
				if (!e.isAlive() || e.level() != sl) return;
				double tient = 1 - e.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE);
				if (tient <= 0) return;
				Vec3 d = v.multiply(1, 0, 1).normalize().scale(.18 * tient);
				e.setDeltaMovement(d.x, .78 * tient, d.z);
				e.hasImpulse = true; e.hurtMarked = true;
			});
		}
		sl.playSound(null, c.x, c.y, c.z, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 1f, 0.6f);
		sl.playSound(null, c.x, c.y, c.z, SoundEvents.ANVIL_LAND, SoundSource.PLAYERS, 1f, 0.5f);
		for (int k = 0; k < 10; k++) son(sl, p, 6 + (int) (k * 1.1), SoundEvents.PISTON_EXTEND, 0.8f, 0.6f + k * 0.04f);
		son(sl, p, 29, SoundEvents.PISTON_CONTRACT, 1f, 0.6f);
		son(sl, p, 30, SoundEvents.FIRE_EXTINGUISH, 0.8f, 0.6f);
		use(p, arme);
	}

	/** Glas : trois coups de cloche. Le total des dégâts ne change pas, il se répartit ; chaque coup ralentit un peu plus. */
	private static void glas(ServerLevel sl, ServerPlayer p, ArmeItem arme, int palier, int id, float q) {
		if (!p.isAlive() || p.level() != sl) return;
		double r = palier == 2 ? 6 : 4;
		float force = palier == 2 ? 10f : 6f;
		Vec3 c = devant(sl, p, Scene.GLAS, q);
		ScenePaquet.envoyer(sl, Scene.GLAS, id, true, p.getId(), -1, 0, p.position(), p.getYRot(), q, 0, ids(autour(sl, p, c, r)));
		sl.playSound(null, c.x, c.y, c.z, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 0.7f, 0.6f);
		for (int k = 0; k < 3; k++) {
			final int n = k;
			Spectacle.plusTard(sl, k * 17, () -> {
				sl.playSound(null, c.x, c.y + 6, c.z, fr.chatmort.airain.effets.Sons.GLAS.get(), SoundSource.PLAYERS, 1.4f, n == 2 ? 0.8f : 1f);
				sl.playSound(null, c.x, c.y + 6, c.z, SoundEvents.BELL_BLOCK, SoundSource.PLAYERS, 1.6f, n == 2 ? 0.45f : 0.55f);
				if (n == 2) sl.playSound(null, c.x, c.y, c.z, SoundEvents.SOUL_ESCAPE.value(), SoundSource.PLAYERS, 2f, 0.6f);
				if (!p.isAlive() || p.level() != sl) return;
				for (LivingEntity e : autour(sl, p, c, r)) {
					e.invulnerableTime = 0;
					e.hurt(sl.damageSources().playerAttack(p), force * (n == 2 ? .4f : .3f));
					e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 2 + n));
				}
			});
		}
		// résonance : une zone qui ralentit (les ennemis seulement)
		ZONES.add(new Zone(sl, p.getUUID(), c, r - 1, sl.getGameTime() + 85, sl.getGameTime() + (palier == 2 ? 120 : 80), palier));
		use(p, arme);
	}

	private record Zone(ServerLevel sl, UUID joueur, Vec3 c, double r, long calme, long fin, int palier) {}   // calme : tant que la grande cloche est là, elle suffit
	private static final List<Zone> ZONES = new ArrayList<>();

	private static void zones() {
		Iterator<Zone> iz = ZONES.iterator();
		while (iz.hasNext()) {
			Zone z = iz.next();
			long t = z.sl().getGameTime();
			if (t >= z.fin()) { iz.remove(); continue; }
			if (t % 4 == 0)
				for (int k = 0; k < 6; k++) {
					double a = z.sl().random.nextDouble() * Math.PI * 2, d = Math.sqrt(z.sl().random.nextDouble()) * z.r();
					z.sl().sendParticles(fr.chatmort.airain.effets.Effets.PHALENE.get(), z.c().x + Math.cos(a) * d, z.c().y + 0.2, z.c().z + Math.sin(a) * d, 1, 0, 0.05, 0, 0.01);
				}
			if (t % 20 == 0 && t > z.calme()) fr.chatmort.airain.effets.Spectacle.glas(z.sl(), z.c(), z.r());   // 2.0 : la cloche résonne
			if (t % 10 != 0) continue;
			Player p = z.sl().getPlayerByUUID(z.joueur());
			for (LivingEntity e : z.sl().getEntitiesOfClass(LivingEntity.class, new net.minecraft.world.phys.AABB(z.c(), z.c()).inflate(z.r(), 2, z.r()),
					e -> (p != null ? ennemi(p, e) : e instanceof net.minecraft.world.entity.monster.Enemy) && e.position().distanceTo(z.c()) <= z.r())) {
				e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 30, z.palier() == 2 ? 2 : 1));
				if (z.palier() == 2) e.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 30, 0));
			}
		}
	}

	// Écholocation : un repère lumineux encore là quand la partie a été quittée (ou son chunk déchargé) avant d'être effacé
	// réapparaît au chargement ; on l'écarte à ce moment-là, sinon il brillerait pour toujours
	public static void repereRecharge(net.neoforged.neoforge.event.entity.EntityJoinLevelEvent e) {
		if (e.loadedFromDisk() && e.getEntity() instanceof net.minecraft.world.entity.Display.BlockDisplay
			&& e.getEntity().getTags().stream().anyMatch(t -> t.startsWith("airain_eclo_"))) e.setCanceled(true);
	}

	// À l'arrêt du serveur : les coups, zones, tourbillons et repères en attente sont oubliés (ils visaient l'ancien monde)
	public static void arret(net.neoforged.neoforge.event.server.ServerStoppedEvent e) {
		COUPS.clear(); ZONES.clear(); REPERES.clear(); CRITIQUE.clear();
	}

	// ------------------------------------------------------------ tick serveur : seconds coups de la twinblade
	public static void tick(ServerTickEvent.Post e) {
		if (!ZONES.isEmpty()) zones();
		if (!REPERES.isEmpty()) {
			Iterator<Reperes> ir = REPERES.iterator();
			while (ir.hasNext()) {
				Reperes r = ir.next();
				if (r.sl().getGameTime() < r.fin()) continue;
				ir.remove();
				r.sl().getServer().getCommands().performPrefixedCommand(r.sl().getServer().createCommandSourceStack().withLevel(r.sl()).withSuppressedOutput().withPermission(4),
					"kill @e[type=minecraft:block_display,tag=" + r.tag() + "]");
			}
		}
		if (COUPS.isEmpty()) return;
		Iterator<Coup> it = COUPS.iterator();
		while (it.hasNext()) {
			Coup c = it.next();
			if (!(c.cible().level() instanceof ServerLevel sl)) { it.remove(); continue; }
			if (sl.getGameTime() < c.quand()) continue;
			it.remove();
			if (!c.cible().isAlive()) continue;
			Player p = sl.getPlayerByUUID(c.joueur());
			if (p == null) continue;
			c.cible().invulnerableTime = 0;
			c.cible().hurt(sl.damageSources().playerAttack(p), c.degats());
			double cy = c.cible().getY() + c.cible().getBbHeight() * .6;
			sl.sendParticles(ParticleTypes.SWEEP_ATTACK, c.cible().getX(), cy, c.cible().getZ(), 1, 0, 0, 0, 0);
			boolean echo = p.getMainHandItem().getItem() instanceof ArmeItem a && a.echo();
			sl.sendParticles(echo ? fr.chatmort.airain.effets.Effets.ECLAT_LUNE.get() : fr.chatmort.airain.effets.Effets.COPEAU.get(), c.cible().getX(), cy, c.cible().getZ(), 12, .35, .35, .35, .15);
			sl.playSound(null, c.cible().blockPosition(), SoundEvents.PLAYER_ATTACK_STRONG, SoundSource.PLAYERS, 0.7f, 1.4f);
			if (echo) sl.playSound(null, c.cible().blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.8f, 1.6f);
		}
	}

	// ------------------------------------------------------------ pioche : Filon
	private static boolean filonEnCours;

	public static void filon(BlockEvent.BreakEvent e) {
		if (filonEnCours || !(e.getPlayer() instanceof ServerPlayer p) || !p.isShiftKeyDown()) return;
		ItemStack outil = p.getMainHandItem();
		if (!(outil.getItem() instanceof PiocheItem pioche) || pioche.lignee != Lignee.EMPIRE || !e.getState().is(Tags.Blocks.ORES)) return;
		if (!autorise(p, pioche.lignee)) return;
		if (!(e.getLevel() instanceof ServerLevel sl)) return;
		BlockState type = e.getState();
		ArrayDeque<BlockPos> file = new ArrayDeque<>();
		Set<BlockPos> vus = new HashSet<>();
		file.add(e.getPos()); vus.add(e.getPos());
		List<BlockPos> filon = new ArrayList<>();
		while (!file.isEmpty() && filon.size() < pioche.filon()) {
			BlockPos b = file.poll();
			for (int dx = -1; dx <= 1; dx++)
				for (int dy = -1; dy <= 1; dy++)
					for (int dz = -1; dz <= 1; dz++) {
						BlockPos v = b.offset(dx, dy, dz);
						if (vus.add(v) && sl.getBlockState(v).is(type.getBlock())) { file.add(v); if (filon.size() < pioche.filon()) filon.add(v); }
					}
		}
		filonEnCours = true;
		try {
			for (BlockPos b : filon) {
				if (outil.isEmpty() || !(outil.getItem() instanceof PiocheItem)) break;
				BlockState s = sl.getBlockState(b);
				if (!s.is(type.getBlock())) continue;
				var be = sl.getBlockEntity(b);
				net.minecraft.world.level.block.Block.dropResources(s, sl, b, be, p, outil);
				int xp = s.getExpDrop(sl, b, be, p, outil);
				sl.destroyBlock(b, false, p);
				if (xp > 0) s.getBlock().popExperience(sl, b, xp);
				sl.sendParticles(fr.chatmort.airain.effets.Effets.COPEAU.get(), b.getX() + .5, b.getY() + .5, b.getZ() + .5, 3, .3, .3, .3, .05);
				outil.hurtAndBreak(1, p, EquipmentSlot.MAINHAND);
			}
		} finally { filonEnCours = false; }
		if (!filon.isEmpty()) sl.playSound(null, e.getPos(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1f, 0.8f);
		List<BlockPos> pulsation = new ArrayList<>(); pulsation.add(e.getPos()); pulsation.addAll(filon);
		fr.chatmort.airain.effets.Spectacle.filon(sl, pulsation);   // 2.0 : la pulsation dorée remonte le filon
	}

	/** Écart d'angle utile aux tests (non utilisé en jeu). */
	static float angle(float a) { return Mth.wrapDegrees(a); }
}
