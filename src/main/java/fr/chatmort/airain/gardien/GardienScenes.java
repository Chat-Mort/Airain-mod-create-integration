package fr.chatmort.airain.gardien;

import java.util.List;

import fr.chatmort.airain.effets.Sons;
import fr.chatmort.airain.effets.Spectacle;
import fr.chatmort.airain.effets.scene.Scene;
import fr.chatmort.airain.effets.scene.SceneGardien;
import fr.chatmort.airain.effets.scene.ScenePaquet;
import fr.chatmort.airain.effets.scene.SceneSacre;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.phys.Vec3;

/**
 * 2.0 : le côté serveur des grandes scènes de gardiens : il annonce la scène à tous les joueurs proches, joue les sons
 * et fait tomber les dégâts au moment où l'obus ou l'éclair touche vraiment.
 */
final class GardienScenes {
	private GardienScenes() {}

	private static int ticks(float s) { return Math.round(s * 20); }
	private static void son(ServerLevel sl, Entity g, float quand, SoundEvent s, float volume, float ton) { Spectacle.plusTard(sl, ticks(quand), () -> { if (!g.isRemoved()) sl.playSound(null, g.getX(), g.getY() + 1, g.getZ(), s, SoundSource.NEUTRAL, volume, ton); }); }
	private static int[] ids(List<? extends Entity> l) { return l.stream().mapToInt(Entity::getId).toArray(); }

	/** Le message du réveil arrive quand il frappe le sol. */
	static void dire(ServerLevel sl, Player p, float quand, Component c) { Spectacle.plusTard(sl, ticks(quand), () -> p.displayClientMessage(c, true)); }

	/** 2.0 : la réparation ordinaire, courte ; la grande scène de la clé est gardée pour le tout premier gardien du joueur. */
	static int reparation(GardienEntity g, ServerLevel sl, Player p) {
		float cap = g.faireFace(p.getX(), p.getZ()); ScenePaquet.envoyer(sl, Scene.REPARATION, ScenePaquet.nouveau(), false, p.getId(), g.getId(), 0, g.position(), cap, 1, 0);
		son(sl, g, 0, SoundEvents.CHAIN_PLACE, .8f, .8f); for (int i = 0; i < 4; i++) { float t = fr.chatmort.airain.effets.scene.SceneReparation.TP[i]; son(sl, g, t, SoundEvents.IRON_TRAPDOOR_CLOSE, .8f, .9f + .1f * i); son(sl, g, t, SoundEvents.IRON_GOLEM_REPAIR, .5f, 1 + .1f * i); }
		son(sl, g, 1.3f, Sons.VAPEUR.get(), .8f, 1); son(sl, g, 2.05f, SoundEvents.IRON_GOLEM_STEP, 1.2f, .7f); return ticks(fr.chatmort.airain.effets.scene.SceneReparation.LIBRE);
	}

	/** Rend le nombre de ticks pendant lesquels le gardien ne bouge pas. */
	static int reveil(GardienEntity g, ServerLevel sl, Player p) {
		ScenePaquet.envoyer(sl, Scene.REVEIL, ScenePaquet.nouveau(), false, p.getId(), g.getId(), 0, g.position(), g.yBodyRot, 1, 0);
		son(sl, g, 0, SoundEvents.ANVIL_USE, .7f, .7f); son(sl, g, .8f, SoundEvents.BEACON_ACTIVATE, 1, 1.4f); son(sl, g, 1.35f, SoundEvents.ANVIL_LAND, .9f, .55f);
		for (int i = 0; i < 3; i++) { float t = SceneGardien.CRANS[i]; son(sl, g, t, SoundEvents.IRON_TRAPDOOR_CLOSE, 1, .6f + .12f * i); son(sl, g, t + .1f, SoundEvents.CHAIN_PLACE, 1.4f, .5f + .1f * i); son(sl, g, t + .15f, SoundEvents.IRON_GOLEM_STEP, 1, .7f + .15f * i); }
		son(sl, g, SceneGardien.T_CHAUDIERE, SoundEvents.FIRECHARGE_USE, 1.2f, .5f); son(sl, g, SceneGardien.T_CHAUDIERE + .1f, Sons.VAPEUR.get(), 1.4f, .7f);
		for (int i = 0; i < 4; i++) { son(sl, g, SceneGardien.A_COUPS[i], SoundEvents.PISTON_EXTEND, .9f, .6f + .1f * i); son(sl, g, SceneGardien.A_COUPS[i] + .15f, SoundEvents.IRON_GOLEM_REPAIR, 1, .7f + .1f * i); }
		son(sl, g, 5.55f, SoundEvents.BEACON_POWER_SELECT, 1, 1.5f); son(sl, g, SceneGardien.T_POING, Sons.COUP_LOURD.get(), 1.6f, .7f); son(sl, g, SceneGardien.T_POING, SoundEvents.GENERIC_EXPLODE.value(), .8f, .7f);
		return ticks(SceneGardien.T_LIBRE);
	}

	/** Le tir : il vise, l'obus part, vole selon la distance, et frappe là où est la cible à cet instant. */
	static void canon(GardienEntity g, ServerLevel sl, LivingEntity t, float degats) {
		boolean court = sl.getGameRules().getBoolean(COURTS); int coupe = court ? ticks(SceneGardien.COURT) : 0, part = ticks(SceneGardien.TT) - coupe, id = ScenePaquet.nouveau();
		float cap = g.faireFace(t.getX(), t.getZ()); g.gele = part + 7;
		ScenePaquet.envoyer(sl, Scene.CANON, id, false, -1, g.getId(), 0, g.position(), cap, SceneGardien.vol(g.distanceTo(t)), court ? 1 : 0, t.getId());
		for (int i = 0; i < 3; i++) if (part - 14 + i * 4 >= 0) son(sl, g, (part - 14 + i * 4) / 20f, SoundEvents.IRON_TRAPDOOR_OPEN, .6f, 1.2f + .2f * i);
		Spectacle.plusTard(sl, part, () -> {
			if (!g.isAlive()) return;
			float vol = SceneGardien.vol(g.distanceTo(t));
			ScenePaquet.envoyer(sl, Scene.CANON, id, true, -1, g.getId(), 0, g.position(), cap, vol, court ? 1 : 0, t.getId());
			sl.playSound(null, g.blockPosition(), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.NEUTRAL, 1.2f, 1.4f); sl.playSound(null, g.blockPosition(), SoundEvents.FIREWORK_ROCKET_LAUNCH, SoundSource.NEUTRAL, 1.5f, .6f);
			Spectacle.plusTard(sl, ticks(vol), () -> {
				sl.playSound(null, t.blockPosition(), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.NEUTRAL, 1.4f, .8f);
				if (!t.isAlive() || t.level() != sl) return;
				Vec3 d = t.position().subtract(g.position()).multiply(1, 0, 1).normalize();
				t.hurt(g.damageSources().mobAttack(g), degats); pousser(t, d, .45, .42);
				// le souffle fait trébucher les ennemis voisins, sans les blesser
				for (Mob m : sl.getEntitiesOfClass(Mob.class, t.getBoundingBox().inflate(3), m -> m != t && GardienEntity.hostile(m))) pousser(m, m.position().subtract(t.position()).multiply(1, 0, 1).normalize(), .35, .15);
			});
		});
		son(sl, g, Math.max(0, (part + 37) / 20f), Sons.VAPEUR.get(), .5f, 1.2f);
	}
	private static void pousser(LivingEntity t, Vec3 d, double loin, double haut) { double k = 1 - t.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE); if (k > 0) { t.push(d.x * loin * k, haut * k, d.z * loin * k); t.hasImpulse = true; } }

	/** La bobine : elle charge, la foudre tombe sur le premier, saute de l'un à l'autre et revient au gardien. */
	static void tesla(GardienEntity g, ServerLevel sl, List<Mob> debut, int niveau, float degats) {
		boolean court = sl.getGameRules().getBoolean(COURTS); int coupe = court ? ticks(SceneGardien.COURT) : 0, part = ticks(SceneGardien.T_ARC) - coupe, id = ScenePaquet.nouveau();
		g.gele = ticks(1.9f) - coupe; g.getNavigation().stop(); g.setDeltaMovement(0, g.getDeltaMovement().y, 0);
		ScenePaquet.envoyer(sl, Scene.TESLA, id, false, -1, g.getId(), 0, g.position(), g.yBodyRot, 1, court ? 1 : 0, ids(debut));
		son(sl, g, 0, SoundEvents.BEACON_ACTIVATE, 1, 1.8f);
		Spectacle.plusTard(sl, part, () -> {
			if (!g.isAlive()) return;
			List<Mob> ici = GardienModules.chaine(g, sl, niveau), suite = ici.isEmpty() ? debut : ici;            // ceux qui sont encore là quand la foudre part
			ScenePaquet.envoyer(sl, Scene.TESLA, id, true, -1, g.getId(), 0, g.position(), g.yBodyRot, 1, court ? 1 : 0, ids(suite));
			sl.playSound(null, g.blockPosition(), SoundEvents.LIGHTNING_BOLT_IMPACT, SoundSource.NEUTRAL, 1.2f, 1.2f); sl.playSound(null, g.blockPosition(), SoundEvents.TRIDENT_THUNDER.value(), SoundSource.NEUTRAL, .5f, 1.6f);
			for (int i = 0; i < suite.size(); i++) { Mob m = suite.get(i); float ton = 1.5f + .1f * i;
				Spectacle.plusTard(sl, Math.max(1, ticks(SceneGardien.T_TOUCHE - SceneGardien.T_ARC + SceneGardien.T_SAUT * i)), () -> {
					if (!m.isAlive() || m.level() != sl) return;
					m.hurt(g.damageSources().indirectMagic(g, g), degats); m.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 1));
					sl.playSound(null, m.blockPosition(), SoundEvents.LIGHTNING_BOLT_IMPACT, SoundSource.NEUTRAL, .6f, ton);
				}); }
		});
	}

	/** L'adoubement : le rang est déjà pris ; la taille et la vie viennent quand il se relève. */
	static int capitaine(GardienEntity g, ServerLevel sl, Player p, List<GardienEntity> soldats) {
		float cap = g.faireFace(p.getX(), p.getZ()); ScenePaquet.envoyer(sl, Scene.CAPITAINE, ScenePaquet.nouveau(), false, p.getId(), g.getId(), 0, g.position(), cap, 1, 0, ids(soldats));
		son(sl, g, .3f, SoundEvents.BEACON_ACTIVATE, 1, 1.2f); son(sl, g, 1.3f, Sons.COULEE.get(), 1, 1.2f); son(sl, g, 2, SoundEvents.ARMOR_EQUIP_NETHERITE.value(), 1.4f, .6f);
		son(sl, g, SceneSacre.T1, SoundEvents.BELL_BLOCK, 1.6f, .8f); son(sl, g, SceneSacre.T1, SoundEvents.ANVIL_LAND, .5f, 1.4f); son(sl, g, SceneSacre.T2, SoundEvents.BELL_BLOCK, 1.6f, .95f); son(sl, g, SceneSacre.T2, SoundEvents.ANVIL_LAND, .5f, 1.5f);
		son(sl, g, SceneSacre.T3, SoundEvents.BELL_BLOCK, 2, 1.2f); son(sl, g, SceneSacre.T3, SoundEvents.BEACON_POWER_SELECT, 1.4f, .8f); son(sl, g, SceneSacre.T_CAPE, SoundEvents.WOOL_PLACE, 1.6f, .5f); son(sl, g, SceneSacre.T_CAPE + .9f, SoundEvents.ARMOR_EQUIP_LEATHER.value(), 1.6f, .6f);
		son(sl, g, SceneSacre.T_LEVE + .45f, Sons.COUP_LOURD.get(), 1.4f, .8f); son(sl, g, SceneSacre.T_LEVE + .5f, SoundEvents.RAID_HORN.value(), 6, 1.1f);
		finir(sl, g, p, SceneSacre.T_LEVE + .1f, "airain.gardien.promu_capitaine"); return ticks(10.4f);
	}

	static int echo(GardienEntity g, ServerLevel sl, Player p, List<GardienEntity> abimes) {
		float cap = g.faireFace(p.getX(), p.getZ()); ScenePaquet.envoyer(sl, Scene.ECHO, ScenePaquet.nouveau(), false, p.getId(), g.getId(), 0, g.position(), cap, 1, 0, ids(abimes));
		son(sl, g, .1f, SoundEvents.AMETHYST_BLOCK_RESONATE, 1.5f, .6f); son(sl, g, SceneSacre.T_OUVRE, SoundEvents.SCULK_SHRIEKER_SHRIEK, .5f, 1.4f); float[] ton = {.6f, .75f, .9f, 1.2f};
		for (int i = 0; i < 4; i++) { son(sl, g, SceneSacre.NOTES[i], SoundEvents.AMETHYST_CLUSTER_BREAK, 1.6f, ton[i]); son(sl, g, SceneSacre.NOTES[i], SoundEvents.NOTE_BLOCK_CHIME.value(), 1.6f, ton[i]); son(sl, g, SceneSacre.NOTES[i] + .5f, SoundEvents.GLASS_BREAK, .8f, ton[i]); son(sl, g, SceneSacre.FERME[i], SoundEvents.AMETHYST_BLOCK_CHIME, 1.6f, ton[i]); }
		son(sl, g, SceneSacre.T_AMES, SoundEvents.SOUL_ESCAPE.value(), 2, .8f); son(sl, g, SceneSacre.T_AMES + .7f, SoundEvents.SOUL_ESCAPE.value(), 2, 1); for (int i = 0; i < 4; i++) son(sl, g, 5.7f + i * .6f, SoundEvents.WARDEN_HEARTBEAT, 2, 1 + .1f * i);
		son(sl, g, SceneSacre.T_RETOMBE, SoundEvents.WARDEN_SONIC_BOOM, 1, .8f); son(sl, g, SceneSacre.T_RETOMBE, Sons.COUP_LOURD.get(), 1.2f, .6f);
		Spectacle.plusTard(sl, ticks(10), () -> { for (GardienEntity o : abimes) if (o.isAlive()) { o.setHealth(o.getMaxHealth()); sl.playSound(null, o.blockPosition(), SoundEvents.IRON_GOLEM_REPAIR, SoundSource.NEUTRAL, 1, 1.2f); } });
		finir(sl, g, p, SceneSacre.T_RETOMBE, "airain.gardien.promu_echo"); return ticks(9.6f);
	}
	private static void finir(ServerLevel sl, GardienEntity g, Player p, float quand, String texte) {
		Spectacle.plusTard(sl, ticks(quand), () -> { if (g.isRemoved()) return; Elite.attributs(g); g.setHealth(g.getMaxHealth()); p.displayClientMessage(Component.translatable(texte), true); });
	}

	/** Règle de jeu : tirs du canon et de la bobine en version courte (visée abrégée, fin plus rapide). Éteinte par défaut : /gamerule airainTirsCourts true. */
	static final GameRules.Key<GameRules.BooleanValue> COURTS = GameRules.register("airainTirsCourts", GameRules.Category.MOBS, GameRules.BooleanValue.create(false));
	static void charger() {}
}
