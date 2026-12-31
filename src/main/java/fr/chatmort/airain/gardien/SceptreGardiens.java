package fr.chatmort.airain.gardien;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import fr.chatmort.airain.effets.Sons;
import fr.chatmort.airain.effets.Spectacle;
import fr.chatmort.airain.effets.scene.Scene;
import fr.chatmort.airain.effets.scene.ScenePaquet;
import fr.chatmort.airain.effets.scene.SceneSceptre;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** 2.0 : le sceptre impérial côté serveur : quand les gardiens arrivent, comment ils chargent, et les sons. Les images sont dans SceneSceptre. */
public final class SceptreGardiens {
	private SceptreGardiens() {}

	// ------------------------------------------------------------ réglages, modifiables en jeu
	/** Ticks entre l'appel et l'arrivée du premier gardien (61 = comme l'aperçu) : /gamerule airainRappelDelai 20 */
	static final GameRules.Key<GameRules.IntegerValue> DELAI = GameRules.register("airainRappelDelai", GameRules.Category.MOBS, GameRules.IntegerValue.create(Math.round(SceneSceptre.ARRIVEE * 20)));
	/** Les gardiens foncent-ils sur les ennemis à l'ordre de charge ? Sinon ils ne reçoivent que Force II et Vitesse II : /gamerule airainRuee false */
	static final GameRules.Key<GameRules.BooleanValue> RUEE = GameRules.register("airainRuee", GameRules.Category.MOBS, GameRules.BooleanValue.create(true));
	/** Portées du rappel et de la charge, et distance d'un ennemi pour qu'on lui fonce dessus. */
	private static final double PORTEE_RAPPEL = 256, PORTEE_CHARGE = 32, PRES = 3.5, LOIN = 24;
	/** Dégâts du choc, en part de l'attaque du gardien : pour l'ennemi visé, pour ses voisins. */
	private static final float CHOC = 1, SOUFFLE = .5f;
	static void charger() {}

	private static int ticks(float s) { return Math.round(s * 20); }
	private static void son(ServerLevel sl, Vec3 p, float quand, SoundEvent s, float volume, float ton) { Spectacle.plusTard(sl, ticks(quand), () -> sl.playSound(null, p.x, p.y + 1, p.z, s, SoundSource.PLAYERS, volume, ton)); }

	/** Le sol sous un gardien posé en (x, z), cherché de « haut » à « bas » ; NaN s'il n'y a pas la place ou pas de sol. */
	private static double sol(ServerLevel sl, GardienEntity g, double x, double z, double haut, double bas) {
		double l = g.getBbWidth() / 2 - .05, h = g.getBbHeight(); if (!libre(sl, g, x, haut, z, l, h)) return Double.NaN;
		for (double y = haut; y > bas; y -= .125) if (!libre(sl, g, x, y - .125, z, l, h)) return y; return Double.NaN;
	}
	private static boolean libre(ServerLevel sl, GardienEntity g, double x, double y, double z, double l, double h) { return sl.noBlockCollision(g, new AABB(x - l, y, z - l, x + l, y + h, z + l)); }

	// ------------------------------------------------------------ le rappel
	/** Tous les gardiens chargés proches accourent : la sirène, puis une trappe pour chacun. Rend leur nombre. */
	public static int rappel(ServerPlayer p) {
		ServerLevel sl = p.serverLevel(); Vec3 o = p.position(); float k = Mth.clamp(sl.getGameRules().getInt(DELAI), 6, 200) / (SceneSceptre.ARRIVEE * 20), cap = p.getYRot(), tour = -cap * Mth.DEG_TO_RAD, c = Mth.cos(tour), s = Mth.sin(tour);
		List<GardienEntity> l = new ArrayList<>(sl.getEntitiesOfClass(GardienEntity.class, new AABB(p.blockPosition()).inflate(PORTEE_RAPPEL), g -> !g.enPanne() && !g.enScene())); l.sort(Comparator.comparingDouble(g -> g.distanceToSqr(p)));
		int n = Math.min(12, l.size()); int[] d = new int[n * 4]; Vec3[] ou = new Vec3[l.size()];
		for (int i = 0; i < l.size(); i++) { GardienEntity g = l.get(i); ou[i] = o; float[] v = SceneSceptre.place(i % 12);
			for (double r = 1; r > .3; r -= .22) { double x = o.x + (v[0] * c + v[1] * s) * r, z = o.z + (-v[0] * s + v[1] * c) * r, y = sol(sl, g, x, z, o.y + 2.2, o.y - 5); if (!Double.isNaN(y)) { ou[i] = new Vec3(x, y, z); break; } }
			if (i < n) { d[i * 4] = g.getId(); d[i * 4 + 1] = ScenePaquet.plier(ou[i].x - o.x, ou[i].z - o.z); d[i * 4 + 2] = (int) Math.round((ou[i].y - o.y) * 32); d[i * 4 + 3] = ScenePaquet.plier(g.getX() - o.x, g.getZ() - o.z); } }
		ScenePaquet.sceptre(sl, Scene.RAPPEL_SCEPTRE, ScenePaquet.nouveau(), false, p.getId(), o, cap, k, 0, d);
		son(sl, o, .1f, SoundEvents.BEACON_ACTIVATE, 1.4f, .8f); son(sl, o, .45f * k, SoundEvents.PISTON_EXTEND, 1.6f, .5f); son(sl, o, .75f * k, SoundEvents.ANVIL_LAND, .9f, .5f);
		for (int i = 0; i < 3; i++) { float h = SceneSceptre.SIRENES[i] * k; son(sl, o, h, SoundEvents.RAID_HORN.value(), 5, 1.3f + .1f * i); son(sl, o, h, Sons.VAPEUR.get(), 2, .5f + .1f * i); son(sl, o, h, SoundEvents.BELL_BLOCK, 2, .8f + .1f * i); }
		son(sl, o, 2.2f * k, SoundEvents.FIREWORK_ROCKET_LAUNCH, 2, .6f);
		float debut = SceneSceptre.ARRIVEE * k, apres = debut - SceneSceptre.ARRIVEE;           // après la première trappe, le temps de la scène est le temps réel
		for (int i = 0; i < l.size(); i++) { GardienEntity g = l.get(i); Vec3 v = ou[i]; float T = SceneSceptre.trappe(Math.min(i, 11)) + apres;
			Spectacle.plusTard(sl, ticks(T), () -> {
				if (g.isRemoved() || !g.isAlive() || g.enPanne() || g.level() != sl) return;
				g.stopRiding(); g.teleportTo(v.x, v.y, v.z); g.fallDistance = 0; g.faireFace(o.x, o.z);
				boolean combat = !sl.getEntitiesOfClass(Mob.class, new AABB(v, v).inflate(12, 5, 12), GardienEntity::hostile).isEmpty();
				g.gele = combat ? ticks(1.1f) : ticks(SceneSceptre.LIBRE + apres - T);                       // des ennemis tout près : il ne perd pas de temps à saluer
				sl.playSound(null, v.x, v.y, v.z, SoundEvents.IRON_TRAPDOOR_OPEN, SoundSource.PLAYERS, 1.4f, .6f); sl.playSound(null, v.x, v.y, v.z, SoundEvents.PISTON_EXTEND, SoundSource.PLAYERS, 1.4f, .6f);
			});
			if (i >= 12) continue; son(sl, v, T + .7f, SoundEvents.ANVIL_LAND, .7f, .7f + .05f * i); son(sl, v, T + .15f, Sons.VAPEUR.get(), 1, .9f);
			Spectacle.plusTard(sl, ticks(SceneSceptre.LIBRE + apres) - 1, () -> { if (g.isAlive() && g.gele > 0) g.faireFace(2 * g.getX() - o.x, 2 * g.getZ() - o.z); });
		}
		if (!l.isEmpty()) { son(sl, o, SceneSceptre.SALUT + apres, Sons.COUP_LOURD.get(), 1.8f, .7f); son(sl, o, SceneSceptre.SALUT + apres, SoundEvents.IRON_GOLEM_ATTACK, 2, .6f); son(sl, o, SceneSceptre.SALUT + apres + .5f, SoundEvents.IRON_GOLEM_REPAIR, 1.4f, .7f); }
		son(sl, o, 6.9f + apres, SoundEvents.PISTON_CONTRACT, 1.4f, .5f);
		return l.size();
	}

	// ------------------------------------------------------------ la charge
	/** Un gardien et l'ennemi qu'il va percuter : le lieu du choc, sa direction. */
	private record Assaut(GardienEntity g, Vec3 de, LivingEntity cible, Vec3 vers, Vec3 dir) {}
	/** Ordre de charge : la pression monte, puis Force II et Vitesse II pendant 30 s, et chacun fonce sur un ennemi. Rend leur nombre. */
	public static int charge(ServerPlayer p) {
		ServerLevel sl = p.serverLevel(); Vec3 o = p.position(); float cap = p.getYRot(); int id = ScenePaquet.nouveau();
		List<GardienEntity> l = new ArrayList<>(sl.getEntitiesOfClass(GardienEntity.class, new AABB(p.blockPosition()).inflate(PORTEE_CHARGE), g -> !g.enPanne() && !g.enScene())); l.sort(Comparator.comparingDouble(g -> g.distanceToSqr(p)));
		boolean ruee = sl.getGameRules().getBoolean(RUEE); List<GardienEntity> prets = new ArrayList<>(l.subList(0, Math.min(12, l.size())));
		ScenePaquet.sceptre(sl, Scene.CHARGE, id, false, p.getId(), o, cap, 1, 0, donnees(o, viser(sl, p, prets, ruee)));
		for (GardienEntity g : prets) if (ruee) { g.gele = ticks(SceneSceptre.ORDRE) + 2; g.getNavigation().stop(); g.setDeltaMovement(0, g.getDeltaMovement().y, 0); }
		son(sl, o, .1f, SoundEvents.BEACON_ACTIVATE, 1.4f, .7f); son(sl, o, .4f, SoundEvents.PISTON_EXTEND, 1.6f, .5f); for (int i = 0; i < 5; i++) son(sl, o, .8f + i * .3f, Sons.VAPEUR.get(), .8f + .2f * i, .6f + .15f * i); for (int i = 0; i < 8; i++) son(sl, o, 1.2f + i * .11f, SoundEvents.ARMOR_EQUIP_NETHERITE.value(), 1.4f, .7f + .06f * i);
		son(sl, o, SceneSceptre.ORDRE, SoundEvents.RAID_HORN.value(), 6, 1.1f); son(sl, o, SceneSceptre.ORDRE, SoundEvents.ANVIL_LAND, 1.2f, .6f); for (int i = 0; i < 4; i++) son(sl, o, SceneSceptre.ORDRE + .05f + i * .1f, SoundEvents.CHAIN_PLACE, 1.6f, .6f + .1f * i);
		Spectacle.plusTard(sl, ticks(SceneSceptre.ORDRE) - 2, () -> {
			for (GardienEntity g : l) if (g.isAlive()) { int d = ticks(SceneSceptre.FIN_CHARGE - SceneSceptre.ORDRE); g.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, d, 1)); g.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, d, 1)); }
			prets.removeIf(g -> !g.isAlive() || g.enPanne() || g.level() != sl); List<Assaut> a = viser(sl, p, prets, ruee); boolean un = false;
			ScenePaquet.sceptre(sl, Scene.CHARGE, id, true, p.getId(), o, cap, 1, 0, donnees(o, a));
			for (int i = 0; i < a.size(); i++) if (a.get(i).cible != null) { foncer(sl, a.get(i), i); un = true; } else a.get(i).g.gele = 0;
			if (un) { son(sl, o, .5f, SoundEvents.FIRECHARGE_USE, 1.8f, .5f); son(sl, o, .5f, SoundEvents.FIREWORK_ROCKET_LAUNCH, 2, .5f); }
		});
		return l.size();
	}
	/** À chacun son ennemi : devant le joueur, en vue, avec un chemin praticable ; deux gardiens ne prennent le même que s'il n'y en a pas d'autre. */
	private static List<Assaut> viser(ServerLevel sl, ServerPlayer p, List<GardienEntity> l, boolean ruee) {
		List<Assaut> r = new ArrayList<>(); Set<LivingEntity> pris = new HashSet<>(); Vec3 av = Vec3.directionFromRotation(0, p.getYRot());
		List<Mob> e = !ruee ? List.of() : sl.getEntitiesOfClass(Mob.class, p.getBoundingBox().inflate(PORTEE_CHARGE, 8, PORTEE_CHARGE), m -> m.isAlive() && GardienEntity.hostile(m) && m.position().subtract(p.position()).multiply(1, 0, 1).normalize().dot(av) > .2);
		for (GardienEntity g : l) { Assaut a = null; for (int tour = 0; tour < 2 && a == null; tour++) { boolean deja = tour == 1; List<Mob> c = new ArrayList<>(e); c.removeIf(m -> pris.contains(m) != deja); c.sort(Comparator.comparingDouble(m -> m.distanceToSqr(g))); int essais = 0;
				for (Mob m : c) { if (++essais > 5) break; a = voie(sl, g, m, deja); if (a != null) { pris.add(m); break; } } }
			r.add(a == null ? new Assaut(g, g.position(), null, g.position(), Vec3.ZERO) : a); }
		return r;
	}
	private static Assaut voie(ServerLevel sl, GardienEntity g, Mob m, boolean cote) {
		Vec3 de = g.position(), but = m.position(), d = but.subtract(de).multiply(1, 0, 1); double l = d.length(); if (l < PRES || l > LOIN || Math.abs(but.y - de.y) > 5 || !g.hasLineOfSight(m)) return null; d = d.scale(1 / l); if (cote) but = but.add(d.z * 1.5, 0, -d.x * 1.5);
		Vec3 v = but.subtract(d.scale(1.1)), k = v.subtract(de).multiply(1, 0, 1); double n = k.length(), y = de.y; k = k.scale(1 / n);
		for (double q = 1; q < n + 1; q++) { double x = Math.min(q, n); y = sol(sl, g, de.x + k.x * x, de.z + k.z * x, y + 1.05, y - 1.3); if (Double.isNaN(y)) return null; }
		return new Assaut(g, de, m, new Vec3(v.x, y, v.z), k);
	}
	private static int[] donnees(Vec3 o, List<Assaut> l) {
		int[] d = new int[l.size() * 4]; for (int i = 0; i < l.size(); i++) { Assaut a = l.get(i); d[i * 4] = a.g.getId(); d[i * 4 + 1] = ScenePaquet.plier(a.vers.x - o.x, a.vers.z - o.z); d[i * 4 + 2] = (int) Math.round((a.vers.y - o.y) * 32); if (a.cible == null) continue; int b = ScenePaquet.plier(a.de.x - o.x, a.de.z - o.z); d[i * 4 + 3] = b == 0 ? 1 : b; } return d;
	}
	/** Il court sur sa voie, puis percute : l'ennemi visé et ceux qui l'entourent s'envolent. L'ordre a été donné il y a deux ticks de moins que ORDRE. */
	private static void foncer(ServerLevel sl, Assaut a, int i) {
		int fin = ticks(SceneSceptre.choc(i)), ici = ticks(SceneSceptre.ORDRE) - 2; GardienEntity g = a.g; g.gele = fin - ici + 8; g.faireFace(a.vers.x + a.dir.x * 3, a.vers.z + a.dir.z * 3); if (a.cible instanceof Mob) a.cible.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, fin - ici, 5));
		for (int t = ticks(SceneSceptre.RUEE); t <= fin; t++) { float k = SceneSceptre.course(i, t / 20f), h = t / 20f;
			Spectacle.plusTard(sl, t - ici, () -> { if (!g.isAlive() || g.gele <= 0) return; Vec3 v = a.de.lerp(a.vers, k).subtract(g.position()); g.move(MoverType.SELF, new Vec3(v.x, 0, v.z)); g.setDeltaMovement(0, Math.min(0, g.getDeltaMovement().y), 0); g.fallDistance = 0; if ((int) (h * 20) % 3 == 0) sl.playSound(null, g.blockPosition(), SoundEvents.IRON_GOLEM_STEP, SoundSource.NEUTRAL, 1.6f, .8f); }); }
		Spectacle.plusTard(sl, fin - ici, () -> {
			if (!g.isAlive() || g.level() != sl || g.position().subtract(a.vers).horizontalDistance() > 3) return;                  // arrêté en route
			Vec3 q = a.vers.add(a.dir.scale(1.1)); float force = (float) g.getAttributeValue(Attributes.ATTACK_DAMAGE);
			sl.playSound(null, q.x, q.y, q.z, Sons.COUP_LOURD.get(), SoundSource.NEUTRAL, 1.6f, .7f + .06f * i); sl.playSound(null, q.x, q.y, q.z, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.NEUTRAL, .8f, 1.1f);
			for (Mob m : sl.getEntitiesOfClass(Mob.class, new AABB(q, q).inflate(2.8, 2.5, 2.8), m -> m.isAlive() && GardienEntity.hostile(m))) { m.invulnerableTime = 0; m.hurt(g.damageSources().mobAttack(g), force * (m == a.cible ? CHOC : SOUFFLE)); double r = 1 - m.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE); if (r <= 0) continue;
				Vec3 cote = m.position().subtract(q).multiply(1, 0, 1).scale(.12); m.setDeltaMovement((a.dir.x * .55 + cote.x) * r, .72 * r, (a.dir.z * .55 + cote.z) * r); m.hasImpulse = true; m.hurtMarked = true; }
			if (a.cible.isAlive()) g.setTarget(a.cible);
		});
	}
	public static void dire(ServerPlayer p, String cle, int n) { p.displayClientMessage(Component.translatable("airain.sceptre.empire." + cle, n), true); }
}
