package fr.chatmort.airain.suite;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import fr.chatmort.airain.AirainMod;
import fr.chatmort.airain.effets.Geste;
import fr.chatmort.airain.effets.Spectacle;
import fr.chatmort.airain.effets.scene.Scene;
import fr.chatmort.airain.effets.scene.SceneAvantPoste;
import fr.chatmort.airain.effets.scene.ScenePaquet;
import fr.chatmort.airain.effets.scene.SceneRelais;
import fr.chatmort.airain.fondation.Apparence;
import fr.chatmort.airain.fondation.FondationBlockEntity;
import fr.chatmort.airain.fondation.FondationRegistre;
import fr.chatmort.airain.gardien.GardienEntity;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.block.CopperBulbBlock;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * 2.0 : le déroulé de l'avant-poste rallumé et du relais apaisé côté serveur. La zone, la remise et le gardien sont acquis dès le clic ;
 * les bannières et les lampes changent au passage de la lumière, et au plus tard à l'arrêt du serveur.
 */
public final class SuiteScenes {
	private SuiteScenes() {}

	/** Règle de jeu : la lumière du phare détruit les monstres de la zone. Éteinte par défaut : /gamerule airainPhareBrule true. */
	static final GameRules.Key<GameRules.BooleanValue> BRULE = GameRules.register("airainPhareBrule", GameRules.Category.MOBS, GameRules.BooleanValue.create(false));
	public static void charger() {}

	/** Les changements promis, faits à leur heure ou avant l'arrêt du serveur. */
	private static final List<Runnable> PROMIS = new ArrayList<>();
	private static void promis(ServerLevel sl, float t, Runnable r) { PROMIS.add(r); Spectacle.plusTard(sl, Math.round(t * 20), () -> { if (PROMIS.remove(r)) r.run(); }); }
	public static void arret(ServerStoppingEvent e) { for (Runnable r : List.copyOf(PROMIS)) r.run(); PROMIS.clear(); ABRITES.clear(); ACCORDENT.clear(); }

	/** Les gardiens qui sortent de terre : immobiles et intouchables jusqu'à la fin de leur salut. */
	private static final Map<UUID, Long> ABRITES = new HashMap<>();
	private static boolean abrite(net.minecraft.world.entity.Entity g) { if (ABRITES.isEmpty() || g.level().isClientSide) return false; Long t = ABRITES.get(g.getUUID()); if (t == null) return false; if (g.level().getGameTime() < t) return true; ABRITES.remove(g.getUUID()); return false; }
	public static void temps(EntityTickEvent.Pre e) { if (e.getEntity() instanceof GardienEntity g && abrite(g)) e.setCanceled(true); }
	public static void degats(LivingIncomingDamageEvent e) { if (e.getEntity() instanceof GardienEntity g && abrite(g)) e.setCanceled(true); }

	/** Ceux qui viennent d'accorder un relais : ils sont accroupis, mais ce n'est pas pour écouter ; leur sonar se tait pendant la scène. */
	private static final Map<UUID, Long> ACCORDENT = new HashMap<>();
	public static boolean joue(ServerPlayer p) { Long t = ACCORDENT.get(p.getUUID()); if (t == null) return false; if (p.level().getGameTime() < t) return true; ACCORDENT.remove(p.getUUID()); return false; }

	private static void son(ServerLevel sl, Vec3 p, float t, SoundEvent s, float volume, float ton) { Spectacle.plusTard(sl, Math.round(t * 20), () -> sl.playSound(null, p.x, p.y, p.z, s, SoundSource.BLOCKS, volume, ton)); }
	private static float note(int n) { return (float) Math.pow(2, n / 12f); }
	private static boolean vide(ServerLevel l, BlockPos p) { return l.getBlockState(p).getCollisionShape(l, p).isEmpty() && l.getFluidState(p).isEmpty(); }
	/** Le sol le plus proche de y à cet endroit, avec trois blocs libres au-dessus ; NaN s'il n'y en a pas. */
	private static double sol(ServerLevel l, double x, double y, double z) {
		for (int d : new int[] {0, -1, 1, -2, 2}) { BlockPos p = BlockPos.containing(x, y + d + .1, z); if (vide(l, p) && vide(l, p.above()) && vide(l, p.above(2)) && !vide(l, p.below())) return p.getY(); } return Double.NaN;
	}
	private static float cap(ServerPlayer p, Vec3 c) { double x = c.x - p.getX(), z = c.z - p.getZ(); return x * x + z * z < 4 ? p.getYRot() : (float) (Mth.atan2(-x, z) * Mth.RAD_TO_DEG); }

	static void poste(ServerPlayer p, ServerLevel sl, BoundingBox bb, BlockPos centre, int nombre, int comptoirs) {
		Vec3 o = p.position(), c = centre.getCenter(); float cap = cap(p, c), d = (float) Math.hypot(c.x - o.x, c.z - o.z); if (d < 18 || d > 34) d = 24;
		Vec3 av = Vec3.directionFromRotation(0, cap), g = Vec3.directionFromRotation(0, cap - 90), phare = o.add(av.scale(d)); final float dist = d;
		// le gardien attend sous sa trappe, sur un vrai sol, entre le joueur et le phare
		float zg = 0; double yg = o.y; for (float z : new float[] {8.2f, 7.2f, 9.2f, 6.2f, 10.2f, 5.2f, 11.2f, 4.2f, 12.2f, 3.2f}) { Vec3 q = o.add(av.scale(z)); double y = sol(sl, q.x, o.y, q.z); if (!Double.isNaN(y)) { zg = z; yg = y; break; } }
		GardienEntity garde = AirainMod.GARDIEN.get().create(sl); Vec3 pg = o.add(av.scale(zg)); int id = -1;
		if (garde != null) { garde.moveTo(pg.x, yg, pg.z, cap + 180, 0); garde.setYBodyRot(cap + 180); garde.setYHeadRot(cap + 180); garde.setPlayerCreated(true); garde.setPersistenceRequired(); ABRITES.put(garde.getUUID(), sl.getGameTime() + 288); sl.addFreshEntity(garde); id = garde.getId(); }
		// les couleurs de la base la plus proche
		FondationRegistre.Fondation base = null; for (FondationRegistre.Fondation f : FondationRegistre.de(sl.getServer()).toutes()) if (!f.decorative() && (base == null || f.distance(p.getX(), p.getZ()) < base.distance(p.getX(), p.getZ()))) base = f;
		int[] v = base == null ? null : Apparence.unpack(base.apparence(), base.ext()).valeurs(); int fond = v == null ? 0x1F6A78 : Apparence.FONDS[v[1]], orn = v == null ? 0xF0C04A : Apparence.ORNEMENTS[v[2]], sombre = (fond >> 16 & 255) * 3 / 5 << 16 | (fond >> 8 & 255) * 3 / 5 << 8 | (fond & 255) * 3 / 5;
		int limite = Mth.clamp(Math.max(bb.getXSpan(), bb.getZSpan()) / 2, 30, 64), bannieres = 0;
		PacketDistributor.sendToPlayersNear(sl, null, o.x, o.y, o.z, 384, new ScenePaquet(Scene.POSTE, ScenePaquet.nouveau(), false, p.getId(), id, 0, o.x, o.y, o.z, cap, d, zg, new int[] {fond, sombre, orn, limite})); Geste.POSTE.envoyer(p);
		// bannières, lampes éteintes et monstres : chacun à l'instant où la lumière passe sur lui
		for (int cx = bb.minX() >> 4; cx <= bb.maxX() >> 4; cx++) for (int cz = bb.minZ() >> 4; cz <= bb.maxZ() >> 4; cz++) { if (!sl.hasChunk(cx, cz)) continue;
			if (v != null) for (var be : List.copyOf(sl.getChunk(cx, cz).getBlockEntities().values())) if (be instanceof FondationBlockEntity f) { bannieres++; promis(sl, quand(dist, o, av, g, Vec3.atCenterOf(f.getBlockPos())) + .05f, () -> { if (!f.isRemoved()) peindre(f, v); }); } }
		for (BlockPos b : BlockPos.betweenClosed(bb.minX(), Math.max(bb.minY(), sl.getMinBuildHeight()), bb.minZ(), bb.maxX(), bb.maxY(), bb.maxZ())) { if (!sl.hasChunkAt(b)) continue; var e = sl.getBlockState(b); if (!(e.getBlock() instanceof CopperBulbBlock) || e.getValue(CopperBulbBlock.LIT)) continue;
			BlockPos q = b.immutable(); promis(sl, quand(dist, o, av, g, Vec3.atCenterOf(q)) + .05f + sl.random.nextFloat() * .15f, () -> { var n = sl.getBlockState(q); if (n.getBlock() instanceof CopperBulbBlock && !n.getValue(CopperBulbBlock.LIT)) { sl.setBlock(q, n.setValue(CopperBulbBlock.LIT, true), 2); sl.playSound(null, q, SoundEvents.COPPER_BULB_TURN_ON, SoundSource.BLOCKS, 1, .8f + sl.random.nextFloat() * .4f); } }); }
		for (Mob m : sl.getEntitiesOfClass(Mob.class, AABB.of(bb).inflate(0, 8, 0), x -> x instanceof Enemy && x.isAlive())) Spectacle.plusTard(sl, Math.round(quand(dist, o, av, g, m.position()) * 20), () -> { if (!m.isAlive()) return; Vec3 q = m.position();
			sl.sendParticles(ParticleTypes.FLAME, q.x, q.y + m.getBbHeight() / 2, q.z, 24, .3, .5, .3, .06); sl.sendParticles(ParticleTypes.LARGE_SMOKE, q.x, q.y + m.getBbHeight() / 2, q.z, 8, .3, .5, .3, .02); if (sl.getGameRules().getBoolean(BRULE) && !m.hasCustomName() && m.getMaxHealth() <= 100) { sl.playSound(null, m.blockPosition(), SoundEvents.FIRECHARGE_USE, SoundSource.HOSTILE, 1, .8f); m.hurt(sl.damageSources().magic(), 1000); } });
		int n = bannieres;
		Spectacle.plusTard(sl, Math.round(SceneAvantPoste.TO * 20), () -> p.displayClientMessage(Component.translatable("airain.suite.poste_ok", nombre, n, comptoirs).withStyle(ChatFormatting.GOLD), false));
		sonsPoste(sl, o.add(av.scale(2.5)), phare, pg.add(0, .5, 0));
	}
	private static float quand(float d, Vec3 o, Vec3 av, Vec3 g, Vec3 q) { Vec3 r = q.subtract(o); return SceneAvantPoste.quand(d, (float) r.dot(g), (float) r.dot(av)); }
	/** Une bannière prend les couleurs de la base (taille, forme et usure gardées). */
	private static void peindre(FondationBlockEntity f, int[] couleurs) { int[] v = f.apparence().valeurs(); for (int k : new int[] {1, 2, 3, 13, 14, 15}) v[k] = couleurs[k]; f.configurer(f.nom(), f.devise(), Apparence.depuis(v)); }

	private static void sonsPoste(ServerLevel l, Vec3 b, Vec3 f, Vec3 g) {
		// la borne, la capsule dans son tube
		son(l, b, .1f, SoundEvents.BOOK_PAGE_TURN, 1.4f, .8f); son(l, b, SceneAvantPoste.TB, SoundEvents.PISTON_EXTEND, 1.6f, .8f); son(l, b, SceneAvantPoste.TB + .3f, SoundEvents.COPPER_PLACE, 1.4f, .7f); son(l, b, SceneAvantPoste.TG, SoundEvents.BUNDLE_INSERT, 2, .5f); son(l, b, SceneAvantPoste.TG, SoundEvents.FIRE_EXTINGUISH, 1.2f, 1.4f);
		for (int i = 0; i < 12; i++) son(l, b.lerp(f, i / 14.0), SceneAvantPoste.TG + .1f + i * .12f, i % 2 == 0 ? SoundEvents.COPPER_GRATE_STEP : SoundEvents.MINECART_INSIDE, i % 2 == 0 ? 1.6f : .25f, .7f + i * .07f);
		// le phare se déplie, étage par étage
		son(l, f, SceneAvantPoste.TM, SoundEvents.ANVIL_LAND, 4, .5f); son(l, f, SceneAvantPoste.TM, SoundEvents.GENERIC_EXPLODE.value(), 2, .6f); for (int i = 0; i < 3; i++) { son(l, f, SceneAvantPoste.etage(i), SoundEvents.PISTON_EXTEND, 5, .5f + i * .12f); son(l, f, SceneAvantPoste.etage(i) + .3f, SoundEvents.NETHERITE_BLOCK_PLACE, 5, .5f + i * .1f); son(l, f, SceneAvantPoste.etage(i) + .3f, SoundEvents.FIRE_EXTINGUISH, 2, .6f); }
		for (int i = 0; i < 10; i++) son(l, f, SceneAvantPoste.lentille(i) + .18f, SoundEvents.GLASS_PLACE, 3.5f, .6f + i * .09f); son(l, f, SceneAvantPoste.TD + .25f, SoundEvents.BELL_BLOCK, 4, .5f); son(l, f, SceneAvantPoste.TD + .25f, SoundEvents.IRON_DOOR_CLOSE, 4, .5f); for (int i = 0; i < 4; i++) son(l, f, 6.75f + i * .07f, SoundEvents.COPPER_BULB_TURN_ON, 4, .6f + i * .2f);
		son(l, f, SceneAvantPoste.TF, SoundEvents.BEACON_ACTIVATE, 6, .7f); son(l, f, SceneAvantPoste.TF, SoundEvents.TRIDENT_THUNDER.value(), 4, .9f); son(l, f, SceneAvantPoste.TF, SoundEvents.RAID_HORN.value(), 24, 1); for (int i = 0; i < 3; i++) son(l, f, SceneAvantPoste.T0 + i * 1.1f, SoundEvents.BEACON_AMBIENT, 5, 1.2f);
		for (int i = 0; i < 8; i++) son(l, b, SceneAvantPoste.T0 + .25f + i * .4f, SoundEvents.FIRECHARGE_USE, .7f, 1.2f + i * .06f);
		// la trappe, le gardien, le salut
		son(l, g, SceneAvantPoste.TG0, SoundEvents.IRON_TRAPDOOR_OPEN, 2, .5f); son(l, g, SceneAvantPoste.TG0 + .3f, SoundEvents.PISTON_EXTEND, 2, .5f); son(l, g, SceneAvantPoste.TG0 + .6f, SoundEvents.CHAIN_PLACE, 2, .6f); son(l, g, SceneAvantPoste.TS, SoundEvents.ANVIL_LAND, 1.6f, .6f); son(l, g, SceneAvantPoste.TS, SoundEvents.IRON_GOLEM_REPAIR, 2, .7f); son(l, g, 13.15f, SoundEvents.ARMOR_EQUIP_NETHERITE.value(), 2, .6f);
		son(l, f, SceneAvantPoste.TO, SoundEvents.BELL_BLOCK, 6, .7f); son(l, f, SceneAvantPoste.TO, SoundEvents.BEACON_POWER_SELECT, 5, .8f); son(l, b, SceneAvantPoste.TO, SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 1.2f, 1); for (int i = 0; i < 3; i++) son(l, f, SceneAvantPoste.TR + .15f + i * .28f, SoundEvents.PISTON_CONTRACT, 4, .9f - i * .12f); son(l, f, 15.5f, SoundEvents.IRON_TRAPDOOR_CLOSE, 3, .5f);
	}

	static void relais(ServerPlayer p, ServerLevel sl, BlockPos centre, int nombre) {
		Vec3 o = p.position(), c = centre.getCenter(); float cap = cap(p, c), d = (float) Math.hypot(c.x - o.x, c.z - o.z); if (d < 14 || d > 30) d = 20; Vec3 av = Vec3.directionFromRotation(0, cap), r = o.add(av.scale(d)), h = o.add(av.scale(d - 9.5)).add(0, 4, 0), s = o.add(0, 1, 0);
		PacketDistributor.sendToPlayersNear(sl, null, o.x, o.y, o.z, 384, new ScenePaquet(Scene.RELAIS, ScenePaquet.nouveau(), false, p.getId(), -1, 0, o.x, o.y, o.z, cap, d, 0, new int[] {0, 0, 0, Suites.RAYON_RELAIS})); Geste.RELAIS.envoyer(p); ACCORDENT.put(p.getUUID(), sl.getGameTime() + Math.round(SceneRelais.D * 20));
		Spectacle.plusTard(sl, Math.round(SceneRelais.TE * 20), () -> p.displayClientMessage(Component.translatable("airain.suite.relais_ok", nombre).withStyle(ChatFormatting.DARK_AQUA), false));
		son(sl, s, SceneRelais.TN0, SoundEvents.AMETHYST_BLOCK_RESONATE, 2.4f, .5f); son(sl, s, SceneRelais.TN0, SoundEvents.BELL_RESONATE, 2, 1.4f); for (int i = 0; i < 8; i++) { son(sl, s, SceneRelais.TN0 + .1f + i * .1f, SoundEvents.NOTE_BLOCK_CHIME.value(), 1, note(i * 5 % 12 - 6) * 1.03f); son(sl, r, SceneRelais.TP + i * .03f, SoundEvents.AMETHYST_CLUSTER_PLACE, 3, .5f + i * .05f); } son(sl, s, SceneRelais.TV, SoundEvents.TRIDENT_RIPTIDE_2.value(), 1.4f, 1.2f);
		// la tempête hurle, faux
		son(sl, r, SceneRelais.TP, SoundEvents.GENERIC_EXPLODE.value(), 2, .6f); son(sl, r, 3, SoundEvents.ELYTRA_FLYING, 2.5f, .5f); for (int i = 0; i < 6; i++) { son(sl, r, 3.1f + i * .5f, SoundEvents.PHANTOM_SWOOP, 4, .5f + i * .04f); son(sl, r, 3.3f + i * .5f, i % 2 == 0 ? SoundEvents.GHAST_SCREAM : SoundEvents.SOUL_ESCAPE.value(), i % 2 == 0 ? 1.2f : 4, .5f); } son(sl, r, 3.8f, SoundEvents.LIGHTNING_BOLT_THUNDER, 1.5f, 1.4f);
		son(sl, h, SceneRelais.TH, SoundEvents.CONDUIT_ACTIVATE, 4, .6f); son(sl, h, SceneRelais.TH + .7f, SoundEvents.BELL_RESONATE, 4, .7f); for (int i = 0; i < 6; i++) son(sl, h, SceneRelais.TH + .7f + i * .07f, SoundEvents.NOTE_BLOCK_HARP.value(), 2, note(-12 + i * 4));
		// la gamme d'Ada : huit notes justes, puis l'accord
		int[] gamme = {-12, -8, -5, -1, 0, 4, 7, 11}; for (int i = 0; i < 8; i++) { float t = SceneRelais.note(i); son(sl, h, t, SoundEvents.NOTE_BLOCK_HARP.value(), 4, note(gamme[i])); son(sl, h, t, SoundEvents.NOTE_BLOCK_CHIME.value(), 2.5f, note(gamme[i])); son(sl, r, t + .05f, SoundEvents.AMETHYST_BLOCK_CHIME, 4, .7f + i * .1f); }
		for (int i = 0; i < 8; i += 2) { son(sl, h, SceneRelais.TA, SoundEvents.NOTE_BLOCK_HARP.value(), 5, note(gamme[i])); son(sl, h, SceneRelais.TA, SoundEvents.NOTE_BLOCK_BELL.value(), 3, note(gamme[i])); } son(sl, r, SceneRelais.TA, SoundEvents.BELL_BLOCK, 5, .6f); son(sl, r, SceneRelais.TA + .1f, SoundEvents.BEACON_DEACTIVATE, 4, 1.4f); son(sl, r, SceneRelais.TG, SoundEvents.POINTED_DRIPSTONE_DRIP_WATER_INTO_CAULDRON, 5, .6f);
		// la baleine naît, chante en passant au-dessus du joueur, et plonge
		son(sl, r, SceneRelais.TW, SoundEvents.BEACON_ACTIVATE, 5, .6f); son(sl, r, SceneRelais.TW, SoundEvents.PLAYER_SPLASH_HIGH_SPEED, 5, .6f); son(sl, r, SceneRelais.TW + .5f, SoundEvents.DOLPHIN_AMBIENT_WATER, 6, .5f); son(sl, r, SceneRelais.TW + 1.3f, SoundEvents.ENDER_DRAGON_FLAP, 4, .5f); son(sl, s, 12.3f, SoundEvents.DOLPHIN_AMBIENT, 2.5f, .5f); son(sl, s, 12.7f, SoundEvents.ENDER_DRAGON_FLAP, 2, .6f); son(sl, s, 12.9f, SoundEvents.ELDER_GUARDIAN_AMBIENT, 1.4f, .6f); son(sl, r, 14, SoundEvents.DOLPHIN_AMBIENT_WATER, 6, .5f);
		son(sl, r, SceneRelais.TE, SoundEvents.PLAYER_SPLASH_HIGH_SPEED, 8, .5f); son(sl, r, SceneRelais.TE, SoundEvents.AMETHYST_BLOCK_RESONATE, 6, .6f); son(sl, s, SceneRelais.TE, SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 1, .8f); for (int i = 0; i < 6; i++) son(sl, s, 15.6f + i * .25f, SoundEvents.AMETHYST_BLOCK_CHIME, 1.2f, 1.6f - i * .12f);
	}
}
