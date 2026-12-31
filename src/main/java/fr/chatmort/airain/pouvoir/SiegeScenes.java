package fr.chatmort.airain.pouvoir;

import java.util.ArrayList;
import java.util.List;

import fr.chatmort.airain.effets.Geste;
import fr.chatmort.airain.effets.Sons;
import fr.chatmort.airain.effets.Spectacle;
import fr.chatmort.airain.effets.scene.Scene;
import fr.chatmort.airain.effets.scene.SceneChant;
import fr.chatmort.airain.effets.scene.ScenePaquet;
import fr.chatmort.airain.effets.scene.SceneTrone;
import fr.chatmort.airain.gardien.GardienEntity;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;

/** 2.0 : le déroulé serveur des scènes du trône et du solium : annonce à tous les joueurs proches, sons, et le rappel au trône. L'image est dans SceneTrone et SceneChant. */
public final class SiegeScenes {
	private SiegeScenes() {}

	private static int ticks(float t) { return Math.round(t * 20); }
	private static void son(ServerLevel sl, Vec3 p, float t, SoundEvent s, float volume, float ton) {
		Spectacle.plusTard(sl, ticks(t), () -> sl.playSound(null, p.x, p.y, p.z, s, SoundSource.BLOCKS, volume, ton));
	}
	private static boolean plein(Level l, Vec3 p) { BlockPos b = BlockPos.containing(p); return !l.getBlockState(b).getCollisionShape(l, b).isEmpty(); }
	private static double libre(Level l, Vec3 p, Vec3 d, double max) { double k = .75; for (; k < max; k += .5) if (plein(l, p.add(d.scale(k)))) break; return k; }

	/** Taille de la scène : entière en plein air ou dans une grande salle, réduite pour tenir dans une petite. */
	static float echelle(Level l, Vec3 siege, Direction face) {
		Vec3 av = Vec3.atLowerCornerOf(face.getNormal()), co = Vec3.atLowerCornerOf(face.getClockWise().getNormal()), haut = new Vec3(0, 1, 0), o = siege.add(0, 1.5, 0), m = o.add(av.scale(2));
		double h = Math.min(libre(l, o, haut, 9), libre(l, m, haut, 9)) + 1.5, f = libre(l, o, av, 9.5), c = Math.min(libre(l, m, co, 7), libre(l, m, co.reverse(), 7));
		return (float) Math.clamp(Math.min(h / 8.5, Math.min(f / 9, c / 6.5)), .5, 1);
	}
	private static int[] gardiens(ServerLevel l, Vec3 p, double r, int max) {
		return l.getEntitiesOfClass(GardienEntity.class, new AABB(p, p).inflate(r, 6, r), LivingEntity::isAlive).stream().sorted(java.util.Comparator.comparingDouble(g -> g.distanceToSqr(p))).limit(max).mapToInt(Entity::getId).toArray();
	}

	/** Un décret est promulgué ou un chant entonné ; rend l'instant (en ticks) où il est scellé. */
	static int promulguer(ServerPlayer p, ServerLevel l, BlockPos pos, Direction face, String effet) {
		Vec3 s = Vec3.atBottomCenterOf(pos); int genre = switch (effet) { case "guerre" -> Scene.GUERRE; case "forge" -> Scene.FORGE; case "prosperite" -> Scene.PROSPERITE; case "ames" -> Scene.AMES; case "croissance" -> Scene.CROISSANCE; default -> Scene.RESONANCE; };
		ScenePaquet.envoyer(l, genre, ScenePaquet.nouveau(), false, p.getId(), -1, 0, s, face.toYRot(), 1, echelle(l, s, face), genre == Scene.GUERRE ? gardiens(l, s, 20, 8) : new int[0]);
		switch (genre) { case Scene.GUERRE -> Geste.DECRET_GUERRE.envoyer(p); case Scene.FORGE -> Geste.DECRET_FORGE.envoyer(p); case Scene.PROSPERITE -> Geste.DECRET_PROSPERITE.envoyer(p); default -> Geste.CHANT.envoyer(p); }
		if (genre <= Scene.PROSPERITE) {                                        // l'ouverture des décrets
			son(l, s, .2f, SoundEvents.BEACON_ACTIVATE, 1.6f, .7f); for (int i = 0; i < 6; i++) son(l, s, .5f + i * .13f, SoundEvents.PISTON_EXTEND, 1.4f, .5f + i * .06f);
			son(l, s, 1.1f, SoundEvents.CHAIN_PLACE, 1.5f, .6f); son(l, s, 1.2f, SoundEvents.BOOK_PAGE_TURN, 2, .5f); son(l, s, 1.7f, SoundEvents.PISTON_CONTRACT, 1.5f, .5f);
			son(l, s, SceneTrone.TD, Sons.COUP_LOURD.get(), 1.8f, .7f); son(l, s, SceneTrone.TD, SoundEvents.ANVIL_LAND, 1.2f, .5f); son(l, s, SceneTrone.TD + .05f, SoundEvents.RAID_HORN.value(), 6, 1.1f);
		} else {                                                                // l'ouverture des chants
			son(l, s, .2f, SoundEvents.AMETHYST_BLOCK_RESONATE, 2, .5f); for (int i = 0; i < 6; i++) { son(l, s, .5f + i * .36f, SoundEvents.AMETHYST_BLOCK_CHIME, 2, .6f + i * .12f); son(l, s, .5f + i * .36f, SoundEvents.NOTE_BLOCK_CHIME.value(), 1.6f, .6f + i * .12f); }
			son(l, s, SceneChant.TC, SoundEvents.BELL_RESONATE, 2, 1.4f); son(l, s, SceneChant.TC, SoundEvents.AMETHYST_CLUSTER_BREAK, 2, .5f); son(l, s, SceneChant.TC, SoundEvents.NOTE_BLOCK_CHIME.value(), 2, 1.4f);
		}
		switch (genre) {
			case Scene.GUERRE -> { for (int i = 0; i < 10; i++) son(l, s, SceneTrone.TD + .57f + i * .12f, SoundEvents.TRIDENT_HIT_GROUND, 1.6f, .5f + i * .03f); son(l, s, 4, SoundEvents.TRIDENT_THUNDER.value(), 1, 1.3f); son(l, s, 4.7f, SoundEvents.IRON_GOLEM_REPAIR, 2, .6f); son(l, s, 4.75f, SoundEvents.RAID_HORN.value(), 8, .9f);
				son(l, s, 5.75f, SoundEvents.TRIDENT_RETURN, 2, .6f); son(l, s, 6.15f, SoundEvents.ANVIL_LAND, 1.6f, .8f); son(l, s, 6.15f, Sons.COUP_LOURD.get(), 1.6f, 1.1f); }
			case Scene.FORGE -> { son(l, s, 2.95f, SoundEvents.PISTON_EXTEND, 1.8f, .5f); son(l, s, 3.2f, SoundEvents.LAVA_POP, 2, .6f); son(l, s, 3.5f, SoundEvents.BUCKET_FILL_LAVA, 1.6f, .7f); for (int i = 0; i < 4; i++) { float h = SceneTrone.COUPS[i]; son(l, s, h, SoundEvents.ANVIL_LAND, 1.2f + .15f * i, .75f - .05f * i); son(l, s, h, Sons.COUP_LOURD.get(), 1.2f + .2f * i, .8f); son(l, s, h + .08f, SoundEvents.FIRE_EXTINGUISH, .9f, 1.3f); }
				son(l, s, 7.1f, SoundEvents.BEACON_POWER_SELECT, 1.4f, .8f); son(l, s, 8, SoundEvents.LAVA_EXTINGUISH, 1.2f, .9f); }
			case Scene.PROSPERITE -> { son(l, s, 3.55f, SoundEvents.BELL_BLOCK, 2, .7f); son(l, s, 4.05f, SoundEvents.BELL_BLOCK, 1.4f, .9f); for (int i = 0; i < 9; i++) { float k = (float) Math.sqrt((i + 1) / 10f); son(l, s, 4.05f + 1.9f * k, SoundEvents.COPPER_PLACE, 1.2f, .7f + i * .12f); }
				son(l, s, SceneTrone.TP, SoundEvents.ANVIL_LAND, 1.4f, .6f); son(l, s, SceneTrone.TP, Sons.COUP_LOURD.get(), 1.6f, .8f); for (int i = 0; i < 16; i++) son(l, s, SceneTrone.TP + .15f + i * .1f, SoundEvents.CHAIN_PLACE, .8f, 1.3f + i % 4 * .15f); for (int i = 0; i < 7; i++) son(l, s, SceneTrone.TM + i * .1f, SoundEvents.EXPERIENCE_ORB_PICKUP, 1.2f, .7f + i * .12f); }
			case Scene.AMES -> { son(l, s, 3, SoundEvents.PORTAL_TRIGGER, .5f, 1.5f); for (int i = 0; i < 10; i++) { float h = SceneChant.AMES_T + i * 3 * SceneChant.AMES_PAS; son(l, s, h, SoundEvents.SOUL_ESCAPE.value(), 2, .7f + i * .06f); son(l, s, h + 2.55f, SoundEvents.EXPERIENCE_ORB_PICKUP, 1, .6f + i * .1f); }
				son(l, s, SceneChant.TF, SoundEvents.BELL_RESONATE, 2, 1.1f); son(l, s, SceneChant.TF, SoundEvents.WARDEN_SONIC_BOOM, .8f, 1.3f); }
			case Scene.CROISSANCE -> { son(l, s, SceneChant.TG, SoundEvents.GENERIC_SPLASH, 1.2f, .8f); for (int i = 0; i < 3; i++) { float h = SceneChant.BAT[i]; son(l, s, h, SoundEvents.WARDEN_HEARTBEAT, 3, .8f + .15f * i); son(l, s, h, SoundEvents.BONE_MEAL_USE, 2, .7f + .15f * i); son(l, s, h + .05f, SoundEvents.CHERRY_LEAVES_PLACE, 2, .6f + .15f * i); son(l, s, h, SoundEvents.AMETHYST_BLOCK_CHIME, 2, .7f + .25f * i); }
				son(l, s, SceneChant.FL, SoundEvents.AMETHYST_BLOCK_RESONATE, 2, 1.2f); son(l, s, SceneChant.FL, SoundEvents.CHERRY_LEAVES_BREAK, 2, .7f); son(l, s, SceneChant.FL, SoundEvents.NOTE_BLOCK_CHIME.value(), 2, 1.6f); }
			default -> { son(l, s, 2.9f, SoundEvents.AMETHYST_BLOCK_PLACE, 2, .5f); float[] ton = {.7f, .94f, 1.4f}; for (int i = 0; i < 3; i++) { son(l, s, SceneChant.NOTES[i], SoundEvents.NOTE_BLOCK_BELL.value(), 2, ton[i]); son(l, s, SceneChant.NOTES[i], SoundEvents.AMETHYST_BLOCK_RESONATE, 2, ton[i]); }
				son(l, s, SceneChant.TS2, SoundEvents.GENERIC_SPLASH, 1, 1.3f); son(l, s, SceneChant.TS2, SoundEvents.AMETHYST_CLUSTER_BREAK, 2, .8f); son(l, s, SceneChant.TE, SoundEvents.PLAYER_SPLASH_HIGH_SPEED, 1.4f, .8f); son(l, s, SceneChant.TE, SoundEvents.BELL_RESONATE, 2, 1.5f); }
		}
		return ticks(genre <= Scene.PROSPERITE ? SceneTrone.TD : SceneChant.TC);
	}

	// ------------------------------------------------------------------ le rappel au trône
	/** Marque gardée avec le joueur : il est entre la mort et le trône (il y arrivera même s'il se déconnecte ou si le serveur s'arrête). */
	private static final String EN_ROUTE = "airain_rappel", ABRI = "airain_abri";
	/** Rayon où le temps s'arrête autour de celui que l'Empereur rappelle. */
	public static final double ARRET = 8;
	private record Arret(ServerLevel sl, Vec3 p, long de, long a) {}
	private static final List<Arret> ARRETS = new ArrayList<>();

	/** Le coup de trop : le joueur est déjà sauvé et ne craint plus rien ; le temps s'arrête, puis les chaînes l'emportent. */
	static void rappeler(ServerPlayer p, DamageSource coup) {
		ServerLevel l = p.serverLevel(); Vec3 ici = p.position(); Entity par = coup.getEntity(); float cap = p.getYRot();
		if (par != null && par != p) { Vec3 d = par.position().subtract(ici); if (d.horizontalDistanceSqr() > .09) cap = (float) Math.toDegrees(Math.atan2(-d.x, d.z)); }
		p.getPersistentData().putBoolean(EN_ROUTE, true); p.getPersistentData().putLong(ABRI, Pouvoir.maintenant(p.server) + ticks(SceneTrone.TC) + 100);
		p.stopRiding(); if (p.isSleeping()) p.stopSleepInBed(true, true); p.stopUsingItem(); p.setDeltaMovement(Vec3.ZERO);
		ScenePaquet.envoyer(l, Scene.RAPPEL, ScenePaquet.nouveau(), false, p.getId(), par == null ? -1 : par.getId(), 0, ici, cap, 1, 1); Geste.MORT_TRONE.envoyer(p);
		long t = l.getGameTime(); ARRETS.removeIf(a -> a.a < a.sl.getGameTime()); ARRETS.add(new Arret(l, ici, t + ticks(SceneTrone.TS), t + ticks(SceneTrone.TA)));
		son(l, ici, SceneTrone.TS, SoundEvents.BELL_BLOCK, 2, .5f); son(l, ici, SceneTrone.TS, SoundEvents.BEACON_DEACTIVATE, 1.6f, .6f); for (int i = 0; i < 9; i++) son(l, ici, SceneTrone.TR + 1.1f * (float) Math.sqrt((i + 1) / 9f), SoundEvents.UI_BUTTON_CLICK.value(), .7f, .8f + i * .12f);
		for (int i = 0; i < 4; i++) son(l, ici, 1.75f + i * .07f, SoundEvents.CHAIN_PLACE, 1.6f, .6f + i * .08f); son(l, ici, 2.4f, SoundEvents.CHAIN_BREAK, 1.6f, .6f);
		son(l, ici, SceneTrone.TA, SoundEvents.TRIDENT_RIPTIDE_3.value(), 1.6f, .7f); son(l, ici, SceneTrone.TA, Sons.COUP_LOURD.get(), 1.4f, .9f);
		Spectacle.plusTard(l, ticks(SceneTrone.TA) + 1, () -> { for (Mob m : l.getEntitiesOfClass(Mob.class, new AABB(ici, ici).inflate(5, 3, 5))) { Vec3 d = m.position().subtract(ici); double n = Math.max(.3, d.horizontalDistance()); m.setDeltaMovement(d.x / n * .85, .38, d.z / n * .85); m.hasImpulse = true; if (m.getTarget() == p) m.setTarget(null); } });
		Spectacle.plusTard(l, ticks(SceneTrone.TC), () -> { if (!p.hasDisconnected()) arriver(p); });
	}
	/** Il retombe devant son trône. */
	private static void arriver(ServerPlayer p) {
		var d = p.getPersistentData(); if (!d.getBoolean(EN_ROUTE)) return; d.remove(EN_ROUTE);
		Pouvoir pv = Pouvoir.de(p.server); ServerLevel l = pv.niveau(p.server); d.putLong(ABRI, Pouvoir.maintenant(p.server) + ticks(SceneTrone.TB - SceneTrone.TC) + 60);
		if (l == null) return;                                                  // le trône a été détruit entre-temps : il reste où il est, soigné
		var st = l.getBlockState(pv.pos); boolean siege = st.getBlock() instanceof SiegeBlock; Direction face = siege ? st.getValue(SiegeBlock.FACING) : Direction.SOUTH; Vec3 s = Vec3.atBottomCenterOf(pv.pos), av = Vec3.atLowerCornerOf(face.getNormal());
		// deux blocs devant s'il y a la place et un sol, sinon juste devant
		Vec3 deux = s.add(av.scale(2)); int n = siege && !plein(l, deux.add(0, .5, 0)) && !plein(l, deux.add(0, 1.5, 0)) && plein(l, deux.add(0, -.5, 0)) && !plein(l, s.add(av).add(0, 1.5, 0)) ? 2 : 1; Vec3 la = siege ? s.add(av.scale(n)) : s.add(0, 1, 0);
		p.teleportTo(l, la.x, la.y, la.z, face.getOpposite().toYRot(), 0); p.setDeltaMovement(Vec3.ZERO); p.fallDistance = 0; p.clearFire(); p.invulnerableTime = 60;
		double h = libre(l, la.add(0, 1.5, 0), new Vec3(0, 1, 0), 9.5) - .5;
		ScenePaquet.envoyer(l, Scene.RETOUR, ScenePaquet.nouveau(), false, p.getId(), -1, 0, siege ? s : la.subtract(av), face.toYRot(), siege ? n : 1, (float) h, gardiens(l, s, 14, 6)); Geste.RETOUR_TRONE.envoyer(p);
		float t0 = SceneTrone.TC; son(l, la, .05f, SoundEvents.PISTON_EXTEND, 1.6f, .5f); son(l, la, .2f, SoundEvents.BEACON_ACTIVATE, 1.6f, 1.2f); son(l, la, SceneTrone.TB - t0, SoundEvents.TOTEM_USE, 1, 1.2f); son(l, la, SceneTrone.TB - t0, Sons.COUP_LOURD.get(), 1.6f, .7f); son(l, la, 5.05f - t0, SoundEvents.GLASS_BREAK, 1.4f, 1.2f); son(l, la, 6 - t0, SoundEvents.IRON_GOLEM_REPAIR, 1.2f, .7f);
		p.sendSystemMessage(Component.translatable("airain.siege.sauve").withStyle(ChatFormatting.GOLD));
	}
	public static void connexion(PlayerEvent.PlayerLoggedInEvent e) {
		if (e.getEntity() instanceof ServerPlayer p && p.getPersistentData().getBoolean(EN_ROUTE)) { p.getPersistentData().putLong(ABRI, Pouvoir.maintenant(p.server) + 200); Spectacle.plusTard(p.serverLevel(), 20, () -> { if (!p.hasDisconnected()) arriver(p); }); }
	}
	/** Entre la mort et le trône, et le temps de se relever, rien ne peut le blesser. */
	public static void degats(LivingIncomingDamageEvent e) {
		if (!(e.getEntity() instanceof ServerPlayer p) || !p.getPersistentData().contains(ABRI) || e.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY) && !e.getSource().is(DamageTypes.FELL_OUT_OF_WORLD)) return;
		if (Pouvoir.maintenant(p.server) < p.getPersistentData().getLong(ABRI)) e.setCanceled(true); else p.getPersistentData().remove(ABRI);
	}
	/** Le temps arrêté fige les créatures et les projectiles, jamais les joueurs. */
	public static boolean figeable(Entity e) { return !(e instanceof Player) && (e instanceof LivingEntity || e instanceof Projectile) && !e.hasControllingPassenger(); }
	public static void temps(EntityTickEvent.Pre e) {
		if (ARRETS.isEmpty() || !(e.getEntity().level() instanceof ServerLevel l) || !figeable(e.getEntity())) return;
		long t = l.getGameTime();
		for (Arret a : ARRETS) if (a.sl == l && t >= a.de && t < a.a && a.p.distanceToSqr(e.getEntity().position()) < ARRET * ARRET) { e.setCanceled(true); return; }
	}
	public static void oublier(net.neoforged.neoforge.event.server.ServerStoppedEvent e) { ARRETS.clear(); }
}
