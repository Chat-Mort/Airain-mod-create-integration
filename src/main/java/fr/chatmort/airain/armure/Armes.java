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

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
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
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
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
		fr.chatmort.airain.effets.Geste.ONDE.envoyer(p);                       // 2.0 : la lame se tend devant
		Vec3 visee = centre(cible).subtract(p.getEyePosition()).normalize();
		fr.chatmort.airain.effets.Spectacle.plusTard(sl, 5, () -> ondeFrappe(sl, p, cible, palier, visee));   // l'onde part au bout de la poussée
	}

	private static void ondeFrappe(ServerLevel sl, ServerPlayer p, LivingEntity cible, int palier, Vec3 visee) {
		if (!p.isAlive() || p.level() != sl) return;
		Vec3 de = p.getEyePosition(), dir = cible.isAlive() ? centre(cible).subtract(de).normalize() : visee;
		double portee = palier == 2 ? 12 : 6;
		for (int i = 1; i <= (int) portee; i++) {
			Vec3 q = de.add(dir.scale(i));
			sl.sendParticles(ParticleTypes.SONIC_BOOM, q.x, q.y, q.z, 1, 0, 0, 0, 0);
		}
		fr.chatmort.airain.effets.Spectacle.onde(sl, de, dir, portee);
		// l'onde traverse : tout ce qui est sur la ligne est touché, armure ignorée
		var boite = new net.minecraft.world.phys.AABB(de, de.add(dir.scale(portee))).inflate(1);
		for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, boite, e -> ennemi(p, e) || e == cible)) {
			Vec3 v = centre(e).subtract(de);
			if (v.cross(dir).length() > 1.2) continue;
			e.invulnerableTime = 0;
			e.hurt(sl.damageSources().sonicBoom(p), palier == 2 ? 10f : 6f);
			e.addEffect(new MobEffectInstance(MobEffects.GLOWING, 15, 0));   // 2.0 : la cible traversée s'illumine d'un contour
		}
		sl.playSound(null, p.blockPosition(), SoundEvents.WARDEN_SONIC_BOOM, SoundSource.PLAYERS, 0.8f, 1.3f);
	}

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
			sl.sendParticles(ParticleTypes.SCULK_SOUL, p.getX(), p.getY() + 0.3, p.getZ(), 0, Math.cos(a), 0.02, Math.sin(a), 0.3);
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
			sl.sendParticles(ParticleTypes.ELECTRIC_SPARK, q.x + (sl.random.nextDouble() - .5) * .3, q.y + (sl.random.nextDouble() - .5) * .3,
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
		for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(3.5, 1, 3.5), e -> ennemi(p, e))) {
			e.invulnerableTime = 0;
			e.hurt(sl.damageSources().playerAttack(p), degats(p) * 0.8f);
			e.knockback(0.5, p.getX() - e.getX(), p.getZ() - e.getZ());
			sl.sendParticles(arme.echo() ? ParticleTypes.SCULK_CHARGE_POP : ParticleTypes.CRIT, e.getX(), e.getY() + e.getBbHeight() * .6, e.getZ(), 10, .3, .3, .3, .2);
		}
		TOURBILLONS.add(new Tourbillon(sl, p.getUUID(), sl.getGameTime(), arme.echo()));
		fr.chatmort.airain.effets.Geste.TOURBILLON.envoyer(p);                 // 2.0 : la lame tournoie au-dessus de la tête (le joueur ne tourne plus)
		if (arme.echo()) sl.playSound(null, p.blockPosition(), SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 1f, 1.5f);
		for (int k = 0; k < 12; k++) {
			double a = k * Math.PI / 6;
			sl.sendParticles(ParticleTypes.SWEEP_ATTACK, p.getX() + Math.cos(a) * 2.2, p.getY() + 1, p.getZ() + Math.sin(a) * 2.2, 1, 0, 0, 0, 0);
		}
		sl.playSound(null, p.blockPosition(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 1f, 0.7f);
		sl.playSound(null, p.blockPosition(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 1f, 1.2f);
		p.getCooldowns().addCooldown(arme, 80);
		p.swing(net.minecraft.world.InteractionHand.MAIN_HAND, true);
	}

	// ------------------------------------------------------------ katana : Iai (ruée) et Second souffle
	private static final Map<UUID, Long> RUEE = new HashMap<>();          // fin de la ruée
	private static final Map<UUID, Set<Integer>> TOUCHES = new HashMap<>();
	private static final Map<UUID, Long> CRITIQUE = new HashMap<>();      // coup critique garanti jusqu'à
	private static final Map<UUID, Vec3> DEPART = new HashMap<>();        // 2.0 : d'où part la ruée (trait de lumière)

	static void iai(ServerPlayer p, ArmeItem arme, int palier) {
		if (p.getCooldowns().isOnCooldown(arme)) return;
		Vec3 v = p.getLookAngle().multiply(1, 0, 1);
		if (v.lengthSqr() < 1e-4) return;
		v = v.normalize().scale(palier == 2 ? 1.9 : 1.3);
		p.setDeltaMovement(v.x, 0.12, v.z);
		p.hurtMarked = true;
		long t = p.serverLevel().getGameTime();
		RUEE.put(p.getUUID(), t + 8);
		TOUCHES.put(p.getUUID(), new HashSet<>());
		DEPART.put(p.getUUID(), p.position().add(0, p.getBbHeight() * 0.6, 0));
		fr.chatmort.airain.effets.Geste.IAI.envoyer(p);                        // 2.0 : coupe à deux mains, de bas à droite vers haut à gauche
		CRITIQUE.put(p.getUUID(), t + 8 + 60);
		p.getCooldowns().addCooldown(arme, palier == 2 ? 60 : 100);
		p.serverLevel().playSound(null, p.blockPosition(), fr.chatmort.airain.effets.Sons.AUBE.get(), SoundSource.PLAYERS, 1f, 1f);
		p.swing(net.minecraft.world.InteractionHand.MAIN_HAND, true);
	}

	/** Pendant la ruée : tranche tout ce que le joueur traverse. */
	public static void joueur(PlayerTickEvent.Post e) {
		if (!(e.getEntity() instanceof ServerPlayer p)) return;
		Long fin = RUEE.get(p.getUUID());
		if (fin == null) return;
		ServerLevel sl = p.serverLevel();
		if (sl.getGameTime() > fin) {
			// 2.0 : fin de la ruée, le trait de lumière relie le départ à l'arrivée, les cibles éclatent un instant après
			Vec3 de = DEPART.remove(p.getUUID());
			Set<Integer> ids = TOUCHES.get(p.getUUID());
			if (de != null && p.getMainHandItem().getItem() instanceof ArmeItem a && !a.echo()) {
				List<Vec3> cibles = new ArrayList<>();
				if (ids != null) for (int id : ids) { var en = sl.getEntity(id); if (en instanceof LivingEntity le) cibles.add(centre(le)); }
				fr.chatmort.airain.effets.Spectacle.tranche(sl, de, p.position().add(0, p.getBbHeight() * 0.6, 0), cibles);
			}
			RUEE.remove(p.getUUID()); TOUCHES.remove(p.getUUID()); return;
		}
		ItemStack s = p.getMainHandItem();
		if (!(s.getItem() instanceof ArmeItem arme) || arme.type != ArmeItem.Type.KATANA) { RUEE.remove(p.getUUID()); DEPART.remove(p.getUUID()); return; }
		sl.sendParticles(ParticleTypes.SWEEP_ATTACK, p.getX(), p.getY() + 1, p.getZ(), 1, 0, 0, 0, 0);
		if (arme.echo()) sl.sendParticles(fr.chatmort.airain.effets.Effets.FUMEE_ECHO.get(), p.getX(), p.getY() + 1, p.getZ(), 6, 0.2, 0.5, 0.2, 0.01);
		else fr.chatmort.airain.effets.Spectacle.ruee(sl, p.position(), p.getBbHeight());   // 2.0 : images rémanentes
		Set<Integer> deja = TOUCHES.get(p.getUUID());
		for (LivingEntity c : sl.getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(1.2), c -> ennemi(p, c) && !deja.contains(c.getId()))) {
			deja.add(c.getId());
			c.invulnerableTime = 0;
			c.hurt(sl.damageSources().playerAttack(p), degats(p));
			sl.sendParticles(ParticleTypes.CRIT, c.getX(), c.getY() + c.getBbHeight() * .6, c.getZ(), 8, .3, .3, .3, .2);
			if (!c.isAlive() && arme.palier == 2 && !arme.echo()) p.getCooldowns().removeCooldown(arme);    // achevé : on peut enchaîner
			if (arme.echo() && c.isAlive())                                                  // écho de lame : la ruée refrappe
				COUPS.add(new Coup(p.getUUID(), c, degats(p) * (arme.palier == 2 ? 0.8f : 0.5f), sl.getGameTime() + 20));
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
		fr.chatmort.airain.effets.Geste.FRACAS.envoyer(p);                     // 2.0 : bond et abattage ; l'impact tombe avec la lame
		fr.chatmort.airain.effets.Spectacle.plusTard(p.serverLevel(), 5, () -> fracasFrappe(p, arme, palier));
	}

	private static void fracasFrappe(ServerPlayer p, ArmeItem arme, int palier) {
		ServerLevel sl = p.serverLevel();
		if (!p.isAlive()) return;
		double r = palier == 2 ? 6 : 4;
		float force = palier == 2 ? 10f : 6f;
		for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(r, 1.5, r), e -> ennemi(p, e) && e.distanceTo(p) <= r)) {
			e.invulnerableTime = 0;
			e.hurt(sl.damageSources().playerAttack(p), force);
			e.knockback(1.2, p.getX() - e.getX(), p.getZ() - e.getZ());
			e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 2));
		}
		BlockState sol = sl.getBlockState(p.blockPosition().below());
		if (!sol.isAir())
			for (int k = 0; k < 40; k++) {
				double a = k * Math.PI * 2 / 40, d = r * (0.4 + sl.random.nextDouble() * 0.6);
				sl.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, sol), p.getX() + Math.cos(a) * d, p.getY() + 0.1, p.getZ() + Math.sin(a) * d, 4, 0.1, 0.3, 0.1, 0.2);
			}
		sl.sendParticles(ParticleTypes.EXPLOSION, p.getX(), p.getY() + 0.2, p.getZ(), 1, 0, 0, 0, 0);
		fr.chatmort.airain.effets.Spectacle.fracas(sl, p.position(), r, arme.echo());   // 2.0 : sol fendu, onde de choc
		sl.playSound(null, p.blockPosition(), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 0.8f, 0.6f);
		sl.playSound(null, p.blockPosition(), SoundEvents.ANVIL_LAND, SoundSource.PLAYERS, 0.6f, 0.5f);
		if (arme.echo())                                                        // résonance : une zone qui ralentit (les ennemis seulement)
			ZONES.add(new Zone(sl, p.getUUID(), p.position(), r - 1, sl.getGameTime() + (palier == 2 ? 120 : 80), palier));
		p.swing(net.minecraft.world.InteractionHand.MAIN_HAND, true);
		if (p.getMainHandItem().getItem() == arme) p.getMainHandItem().hurtAndBreak(2, p, EquipmentSlot.MAINHAND);
	}

	private record Zone(ServerLevel sl, UUID joueur, Vec3 c, double r, long fin, int palier) {}
	private static final List<Zone> ZONES = new ArrayList<>();
	private record Tourbillon(ServerLevel sl, UUID joueur, long debut, boolean echo) {}
	private static final List<Tourbillon> TOURBILLONS = new ArrayList<>();

	private static void zones() {
		Iterator<Zone> iz = ZONES.iterator();
		while (iz.hasNext()) {
			Zone z = iz.next();
			long t = z.sl().getGameTime();
			if (t >= z.fin()) { iz.remove(); continue; }
			if (t % 4 == 0)
				for (int k = 0; k < 6; k++) {
					double a = z.sl().random.nextDouble() * Math.PI * 2, d = Math.sqrt(z.sl().random.nextDouble()) * z.r();
					z.sl().sendParticles(ParticleTypes.SCULK_SOUL, z.c().x + Math.cos(a) * d, z.c().y + 0.2, z.c().z + Math.sin(a) * d, 1, 0, 0.05, 0, 0.01);
				}
			if (t % 20 == 0) fr.chatmort.airain.effets.Spectacle.glas(z.sl(), z.c(), z.r());   // 2.0 : la cloche résonne
			if (t % 10 != 0) continue;
			Player p = z.sl().getPlayerByUUID(z.joueur());
			for (LivingEntity e : z.sl().getEntitiesOfClass(LivingEntity.class, new net.minecraft.world.phys.AABB(z.c(), z.c()).inflate(z.r(), 2, z.r()),
					e -> (p != null ? ennemi(p, e) : e instanceof net.minecraft.world.entity.monster.Enemy) && e.position().distanceTo(z.c()) <= z.r())) {
				e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 30, z.palier() == 2 ? 2 : 1));
				if (z.palier() == 2) e.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 30, 0));
			}
		}
	}

	/** Les lames du tourbillon tournent autour du joueur pendant une demi-seconde. */
	private static void tourbillons() {
		Iterator<Tourbillon> it = TOURBILLONS.iterator();
		while (it.hasNext()) {
			Tourbillon w = it.next();
			long t = w.sl().getGameTime() - w.debut();
			Player p = w.sl().getPlayerByUUID(w.joueur());
			if (t > 10 || p == null) { it.remove(); continue; }
			fr.chatmort.airain.effets.Spectacle.tourbillon(w.sl(), p.position(), t, w.echo());   // 2.0 : traînées et couronne d'engrenage
			for (int lame = 0; lame < 2; lame++) {
				double a = t * 0.75 + lame * Math.PI;
				for (double r : new double[] {1.4, 2.4}) {
					double x = p.getX() + Math.cos(a) * r, z = p.getZ() + Math.sin(a) * r;
					w.sl().sendParticles(ParticleTypes.SWEEP_ATTACK, x, p.getY() + 0.9, z, 1, 0, 0, 0, 0);
					w.sl().sendParticles(w.echo() ? ParticleTypes.SCULK_SOUL : ParticleTypes.ENCHANTED_HIT, x, p.getY() + 0.9, z, 2, 0.1, 0.1, 0.1, 0.02);
				}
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
		COUPS.clear(); ZONES.clear(); TOURBILLONS.clear(); REPERES.clear(); RUEE.clear(); TOUCHES.clear(); CRITIQUE.clear(); DEPART.clear();
	}

	// ------------------------------------------------------------ tick serveur : seconds coups de la twinblade
	public static void tick(ServerTickEvent.Post e) {
		if (!ZONES.isEmpty()) zones();
		if (!TOURBILLONS.isEmpty()) tourbillons();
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
			sl.sendParticles(echo ? ParticleTypes.SCULK_CHARGE_POP : ParticleTypes.ENCHANTED_HIT, c.cible().getX(), cy, c.cible().getZ(), 12, .35, .35, .35, .15);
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
				sl.sendParticles(ParticleTypes.ELECTRIC_SPARK, b.getX() + .5, b.getY() + .5, b.getZ() + .5, 3, .3, .3, .3, .05);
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
