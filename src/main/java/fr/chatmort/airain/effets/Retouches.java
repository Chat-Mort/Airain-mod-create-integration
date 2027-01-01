package fr.chatmort.airain.effets;

import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

import fr.chatmort.airain.effets.scene.Scene;
import fr.chatmort.airain.effets.scene.SceneCoulee;
import fr.chatmort.airain.effets.scene.SceneLivraison;
import fr.chatmort.airain.effets.scene.ScenePaquet;
import fr.chatmort.airain.effets.scene.ScenePresse;
import fr.chatmort.airain.effets.scene.SceneSonar;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Equipable;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.entity.ChiseledBookShelfBlockEntity;
import net.minecraft.world.phys.Vec3;

/** 2.0 : côté serveur, les petites retouches : livraison de l'Écho, sonar, table d'enchantement, coulée du haut-fourneau. Annonce la scène à tous et joue ses sons. */
public final class Retouches {
	private Retouches() {}

	private static void son(ServerLevel sl, Vec3 p, float t, SoundEvent s, float volume, float ton) { Spectacle.plusTard(sl, Math.round(t * 20), () -> sl.playSound(null, p.x, p.y, p.z, s, SoundSource.BLOCKS, volume, ton)); }

	// ------------------------------------------------------------ la livraison de l'Écho
	/** Ticks entre le début de la scène et la vraie caisse. */
	public static final int LIVRAISON = Math.round(SceneLivraison.TP * 20);
	/** p : le milieu de la zone ; vers : où est l'archive. */
	public static void livraison(ServerLevel sl, Vec3 p, Direction vers) {
		ScenePaquet.retouche(sl, Scene.LIVRAISON, ScenePaquet.nouveau(), false, -1, 0, p, vers.toYRot(), 1, 0);
		son(sl, p, .15f, SoundEvents.AMETHYST_BLOCK_RESONATE, 1.2f, .6f); son(sl, p, .4f, SoundEvents.CONDUIT_AMBIENT_SHORT, 1, .8f);
		for (int i = 0; i < 6; i++) son(sl, p, SceneLivraison.TD + .05f + i * .13f, SoundEvents.AMETHYST_CLUSTER_STEP, .8f, .7f + i * .08f);
		// le bruit de l'explosion arrive à l'envers : d'abord l'écho, puis l'aspiration, puis le coup
		son(sl, p, SceneLivraison.TR - .1f, SoundEvents.RESPAWN_ANCHOR_DEPLETE.value(), .7f, 1.5f); son(sl, p, SceneLivraison.TR, SoundEvents.PORTAL_TRIGGER, .35f, 1.9f); son(sl, p, SceneLivraison.TR + .7f, SoundEvents.ILLUSIONER_PREPARE_MIRROR, .9f, .7f);
		son(sl, p, SceneLivraison.TA, SoundEvents.GENERIC_EXPLODE.value(), .45f, 1.6f); son(sl, p, SceneLivraison.TA, SoundEvents.AMETHYST_BLOCK_CHIME, 1.6f, .6f); son(sl, p, SceneLivraison.TA + .1f, SoundEvents.BELL_RESONATE, .8f, 1.3f);
		son(sl, p, SceneLivraison.TP, SoundEvents.WOOD_PLACE, 1, .7f); son(sl, p, SceneLivraison.TP, SoundEvents.PLAYER_SPLASH, .5f, .8f); son(sl, p, SceneLivraison.TP, SoundEvents.AMETHYST_BLOCK_RESONATE, 1, 1.2f);
		for (int i = 0; i < 7; i++) son(sl, p, 5.9f + i * .26f, SoundEvents.AMETHYST_BLOCK_CHIME, .45f, 1.6f - i * .12f);
	}

	// ------------------------------------------------------------ le sonar
	/** Ticks entre la première goutte et le départ de l'onde. */
	public static final int ECOUTE = Math.round(SceneSonar.ECOUTE * 20);
	/** Ceux qui ont déjà vu la grande version depuis leur connexion. */
	private static final Map<Object, Boolean> ENTENDU = new WeakHashMap<>();
	private static final Map<Object, Integer> SONARS = new WeakHashMap<>();
	/** Le joueur écoute : trois gouttes, le cadran s'ouvre. */
	public static void ecoute(ServerPlayer p, int rayon) {
		ServerLevel sl = p.serverLevel(); int id = ScenePaquet.nouveau(); SONARS.put(p.connection, id);
		ScenePaquet.retouche(sl, Scene.SONAR, id, false, p.getId(), 0, p.position(), 0, ENTENDU.containsKey(p.connection) ? .5f : 1, rayon);
		for (int i = 0; i < 3; i++) { float ton = .7f + i * .25f; Spectacle.plusTard(sl, 3 + i * 6, () -> { if (p.isShiftKeyDown()) sl.playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.POINTED_DRIPSTONE_DRIP_WATER_INTO_CAULDRON, SoundSource.PLAYERS, 1.2f, ton); }); }
	}
	/** L'onde part : elle touche chaque créature quand elle passe sur elle, et chaque écho rend une note. */
	public static void sonar(ServerPlayer p, int rayon, int duree, List<LivingEntity> touches) {
		ServerLevel sl = p.serverLevel(); Integer id = SONARS.remove(p.connection); ENTENDU.put(p.connection, true); Vec3 o = p.position(); float v = SceneSonar.vitesse(rayon);
		touches.sort(java.util.Comparator.comparingDouble(c -> c.distanceToSqr(o)));
		if (id != null) ScenePaquet.retouche(sl, Scene.SONAR, id, true, p.getId(), 0, o, 0, 1, rayon, touches.stream().limit(48).mapToInt(LivingEntity::getId).toArray());
		int n = 0; for (LivingEntity c : touches) { float d = (float) Math.sqrt(c.distanceToSqr(o));
			Spectacle.plusTard(sl, Math.round(20 * d / v), () -> { if (c.isAlive() && c.level() == sl) c.addEffect(new MobEffectInstance(MobEffects.GLOWING, duree, 0, true, false)); });
			if (n++ < 10) { float ton = Mth.clamp(1.9f - d / rayon * 1.2f, .5f, 2); Spectacle.plusTard(sl, Math.round(20 * (2 * d / v + .15f)), () -> sl.playSound(null, o.x, o.y, o.z, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, .8f, ton)); } }
		sl.playSound(null, p.blockPosition(), SoundEvents.SCULK_SHRIEKER_SHRIEK, SoundSource.PLAYERS, .5f, 1.6f); sl.playSound(null, p.blockPosition(), SoundEvents.WARDEN_HEARTBEAT, SoundSource.PLAYERS, 1, 1); sl.playSound(null, p.blockPosition(), SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 1, .6f);
	}

	// ------------------------------------------------------------ la table d'enchantement
	/** Le joueur referme la table après avoir enchanté. grande : tome ancien ou niveau hors norme ; sinon un seul coup de presse. */
	public static void presse(ServerLevel sl, BlockPos b, ServerPlayer p, Item objet, boolean grande) {
		Vec3 o = Vec3.atBottomCenterOf(b); int[] d = new int[48]; int n = 0;
		if (grande) for (BlockPos q : BlockPos.betweenClosed(b.offset(-3, -1, -3), b.offset(3, 2, 3))) if (n < 48 && sl.getBlockEntity(q) instanceof ChiseledBookShelfBlockEntity e && !e.isEmpty()) d[n++] = q.getX() - b.getX() + 8 | q.getY() - b.getY() + 8 << 4 | q.getZ() - b.getZ() + 8 << 8;
		Direction cap = Direction.getNearest(o.x - p.getX(), 0, o.z - p.getZ()); if (cap.getAxis() == Direction.Axis.Y) cap = p.getDirection();
		ScenePaquet.retouche(sl, Scene.PRESSE, ScenePaquet.nouveau(), false, p.getId(), BuiltInRegistries.ITEM.getId(objet), o, cap.toYRot(), grande ? 1 : .5f, Equipable.get(objet.getDefaultInstance()) != null ? 0 : Mth.PI / 4, java.util.Arrays.copyOf(d, n));
		if (!grande) { son(sl, o, .1f, SoundEvents.PISTON_EXTEND, .4f, 1.3f); son(sl, o, ScenePresse.COUP, Sons.COUP_LOURD.get(), .5f, 1.4f); son(sl, o, ScenePresse.COUP, SoundEvents.ANVIL_LAND, .3f, 1.5f); son(sl, o, 1.35f, SoundEvents.ARMOR_EQUIP_IRON.value(), .7f, 1.2f); return; }
		Geste.PRESSE.envoyer(p);
		son(sl, o, .25f, SoundEvents.PISTON_EXTEND, .9f, .6f); son(sl, o, .5f, SoundEvents.CHAIN_PLACE, 1, .6f); son(sl, o, .85f, SoundEvents.GRINDSTONE_USE, .5f, .6f);
		for (int i = 0; i < 9; i++) { son(sl, o, 1.2f + i * .18f, SoundEvents.BOOK_PAGE_TURN, 1, .8f + (i % 4) * .15f); if (i % 2 == 0) son(sl, o, 1.9f + i * .14f, SoundEvents.FIRECHARGE_USE, .18f, 1.7f); }
		for (int i = 0; i < 3; i++) { float t = ScenePresse.TS[i]; son(sl, o, t - .6f, SoundEvents.COPPER_BULB_TURN_ON, .9f, .6f); son(sl, o, t, Sons.COUP_LOURD.get(), .7f + .25f * i, 1.1f - .15f * i); son(sl, o, t, SoundEvents.ANVIL_LAND, .4f + .15f * i, .9f - .15f * i); son(sl, o, t + .1f, Sons.VAPEUR.get(), .6f, 1); }
		son(sl, o, ScenePresse.TS[2], SoundEvents.BELL_BLOCK, 1.2f, .6f); son(sl, o, ScenePresse.TS[2] + .1f, SoundEvents.AMETHYST_BLOCK_RESONATE, 1, .7f);
		son(sl, o, ScenePresse.TF, SoundEvents.PISTON_CONTRACT, .9f, .6f); son(sl, o, ScenePresse.TH, SoundEvents.ARMOR_EQUIP_NETHERITE.value(), 1, 1); son(sl, o, ScenePresse.TH + .8f, SoundEvents.BEACON_POWER_SELECT, .6f, 1.5f);
	}

	// ------------------------------------------------------------ la coulée du haut-fourneau
	/** Ticks pendant lesquels la grande coulée occupe la place. */
	public static final int COULEE = Math.round(SceneCoulee.D * 20);
	/** La taille que permet la place devant le trou de coulée, ou 0 s'il n'y en a pas assez pour le moule. */
	public static float place(ServerLevel sl, BlockPos trou, Direction avant) {
		float[] taille = {1, .8f, .62f}; int[][] aire = {{2, 6}, {2, 5}, {1, 4}}; Direction cote = avant.getClockWise();
		for (int i = 0; i < 3; i++) { int n = 0, pris = 0, sol = 0;
			for (int z = 1; z <= aire[i][1]; z++) for (int x = -aire[i][0]; x <= aire[i][0]; x++) { BlockPos q = trou.relative(avant, z).relative(cote, x); n++; if (!sl.getBlockState(q).getCollisionShape(sl, q).isEmpty() || !sl.getBlockState(q.above()).getCollisionShape(sl, q.above()).isEmpty()) pris++; if (sl.getBlockState(q.below()).isFaceSturdy(sl, q.below(), Direction.UP)) sol++; }
			if (pris <= n * .2f && sol >= n * .8f) return taille[i]; }
		return 0;
	}
	/** taille : celle de la grande coulée, ou 0 pour le jet d'une coulée ordinaire. */
	public static void coulee(ServerLevel sl, BlockPos trou, Direction avant, float taille) {
		Vec3 p = Vec3.atBottomCenterOf(trou).add(avant.getStepX() * .5, 0, avant.getStepZ() * .5);
		ScenePaquet.retouche(sl, Scene.COULEE, ScenePaquet.nouveau(), false, -1, 0, p, avant.getOpposite().toYRot(), taille, 0);
		if (taille < .1f) { son(sl, p, 0, Sons.COULEE.get(), 1, 1); son(sl, p, 0, SoundEvents.LAVA_POP, 1, .8f); return; }
		son(sl, p, .2f, SoundEvents.PISTON_EXTEND, .8f, .6f); for (int i = 0; i < 3; i++) son(sl, p, 1.05f + i * .35f, SoundEvents.GRINDSTONE_USE, .7f, 1.1f + .2f * i);
		son(sl, p, SceneCoulee.TB, SoundEvents.GENERIC_EXPLODE.value(), .5f, 1.1f); son(sl, p, SceneCoulee.TB, Sons.COULEE.get(), 1.4f, .8f); son(sl, p, SceneCoulee.TB + .1f, SoundEvents.FIRECHARGE_USE, .8f, .6f); son(sl, p, SceneCoulee.TB + 1.2f, Sons.COULEE.get(), 1, .9f);
		son(sl, p, SceneCoulee.TQ, SoundEvents.FIRE_EXTINGUISH, 1, .7f); son(sl, p, SceneCoulee.TQ, Sons.VAPEUR.get(), 1.2f, .8f);
		son(sl, p, SceneCoulee.TL, SoundEvents.CHAIN_PLACE, 1, .6f); son(sl, p, SceneCoulee.TL, Sons.COUP_LOURD.get(), .6f, .9f); son(sl, p, SceneCoulee.TL + .4f, SoundEvents.BELL_BLOCK, .7f, .7f);
		son(sl, p, SceneCoulee.TV, SoundEvents.ELYTRA_FLYING, .35f, 1.6f); son(sl, p, SceneCoulee.TK, SoundEvents.ANVIL_LAND, .6f, .7f); son(sl, p, SceneCoulee.TK, SoundEvents.BUCKET_EMPTY_LAVA, 1, .8f); son(sl, p, SceneCoulee.TK + .1f, Sons.VAPEUR.get(), .8f, 1);
	}
}
