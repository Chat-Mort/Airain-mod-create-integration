package fr.chatmort.airain.effets;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.function.BiFunction;
import java.util.function.IntFunction;

import fr.chatmort.airain.effets.scene.Scene;
import fr.chatmort.airain.effets.scene.SceneBattement;
import fr.chatmort.airain.effets.scene.SceneGravure;
import fr.chatmort.airain.effets.scene.SceneLargage;
import fr.chatmort.airain.effets.scene.ScenePaquet;
import fr.chatmort.airain.effets.scene.ScenePatrouille;
import fr.chatmort.airain.effets.scene.ScenePorte;
import fr.chatmort.airain.trophee.SocleBlock;
import fr.chatmort.airain.trophee.SocleBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/** 2.0 : côté serveur, les derniers moments : premier battement du Cœur, patrouilles, gravure, porte scellée. Annonce chaque scène à tous et joue ses sons. */
public final class DerniersMoments {
	private DerniersMoments() {}
	private static void son(ServerLevel sl, Vec3 p, float t, SoundEvent s, float volume, float ton) { Spectacle.plusTard(sl, Math.round(t * 20), () -> sl.playSound(null, p.x, p.y, p.z, s, SoundSource.BLOCKS, volume, ton)); }

	// ------------------------------------------------------------ le premier battement du Cœur d'airain
	private static final String BATTU = "airain_coeur_battu"; private static final ResourceLocation COEUR = ResourceLocation.fromNamespaceAndPath("kubejs", "coeur_d_airain");
	private static CompoundTag garde(Player p) { CompoundTag d = p.getPersistentData(), g = d.getCompound(Player.PERSISTED_NBT_TAG); d.put(Player.PERSISTED_NBT_TAG, g); return g; }
	/** Une fois par joueur : dès qu'il tient le Cœur qu'il vient de forger, debout et sans écran ouvert. */
	public static void tick(PlayerTickEvent.Post e) {
		if (!(e.getEntity() instanceof ServerPlayer p) || p.tickCount % 10 != 3 || p.tickCount < 60 || p.isSpectator() || !p.isAlive() || p.isPassenger() || !p.onGround() || p.containerMenu != p.inventoryMenu) return;
		Item c = BuiltInRegistries.ITEM.get(COEUR); if (p.getInventory().countItem(c) == 0 || garde(p).getBoolean(BATTU)) return; battre(p);
	}
	public static void battre(ServerPlayer p) {
		ServerLevel sl = p.serverLevel(); Vec3 o = p.position(); for (ServerPlayer q : sl.players()) if (ScenePaquet.emporte(o, q.position()) && (q == p || q.getInventory().countItem(BuiltInRegistries.ITEM.get(COEUR)) > 0)) garde(q).putBoolean(BATTU, true);
		ScenePaquet.retouche(sl, Scene.BATTEMENT, ScenePaquet.nouveau(), false, p.getId(), 0, o, p.getYRot(), 1, 0);
		son(sl, o, .3f, SoundEvents.BEACON_ACTIVATE, .8f, .5f); son(sl, o, SceneBattement.T0, Sons.COUP_LOURD.get(), 1.4f, .6f); for (int i = 0; i < 4; i++) { son(sl, o, SceneBattement.TT[i] + .2f, SoundEvents.IRON_TRAPDOOR_CLOSE, 1, .7f + .12f * i); son(sl, o, SceneBattement.TT[i] + .1f, SoundEvents.CHAIN_PLACE, 1, .6f + .1f * i); }
		son(sl, o, SceneBattement.TV + .3f, SoundEvents.GLASS_PLACE, 1.2f, .5f); son(sl, o, SceneBattement.TC, Sons.COUP_LOURD.get(), 1.7f, .5f); son(sl, o, SceneBattement.TC, SoundEvents.ANVIL_LAND, .7f, .5f); son(sl, o, SceneBattement.BA[0], SoundEvents.FIRECHARGE_USE, 1.2f, .5f);
		for (float b : SceneBattement.BA) { son(sl, o, b, SoundEvents.WARDEN_HEARTBEAT, 3, .7f); son(sl, o, b + .27f, SoundEvents.WARDEN_HEARTBEAT, 2.2f, .8f); } son(sl, o, 7.3f, SoundEvents.BEACON_POWER_SELECT, .8f, .5f); son(sl, o, SceneBattement.TM, SoundEvents.BEACON_DEACTIVATE, .8f, .9f); son(sl, o, 10.4f, SoundEvents.ARMOR_EQUIP_NETHERITE.value(), 1, 1.1f);
	}

	// ------------------------------------------------------------ les patrouilles
	/** naitre : fait entrer l'automate i dans sa capsule ouverte ; eveil : ils passent à l'attaque. */
	public static void larguer(ServerLevel sl, ServerPlayer p, float cap, List<BlockPos> lieux, BiFunction<Integer, BlockPos, Mob> naitre, Runnable eveil) {
		Vec3 o = p.position(), av = Vec3.directionFromRotation(0, cap); int n = Math.min(4, lieux.size()), id = ScenePaquet.nouveau(); int[] d = new int[n]; double s = sl.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, p.getBlockX(), p.getBlockZ()); Vec3 base = new Vec3(o.x, p.onGround() ? o.y : Math.max(s, o.y - 6), o.z);
		for (int i = 0; i < n; i++) { Vec3 v = Vec3.atBottomCenterOf(lieux.get(i)).subtract(base); d[i] = SceneLargage.coder((float) (v.x * av.z - v.z * av.x), (float) v.y, (float) (v.x * av.x + v.z * av.z)); }
		ScenePaquet.retouche(sl, Scene.LARGAGE, id, false, p.getId(), 0, base, cap, 1, 0, d); Vec3 h = base.add(av.scale(9)).add(0, 12, 0); List<Mob> sortis = new ArrayList<>();
		for (int i = 0; i < 9; i++) son(sl, h, i * .5f, SoundEvents.ENDER_DRAGON_FLAP, 2.5f, .5f); son(sl, h, .2f, SoundEvents.ELYTRA_FLYING, 2, .5f); son(sl, h, 1.9f, SoundEvents.BEACON_ACTIVATE, 2, 1.6f);
		for (int i = 0; i < n; i++) { BlockPos b = lieux.get(i); Vec3 c = Vec3.atBottomCenterOf(b); int k = i; son(sl, c, SceneLargage.TL[i] - SceneLargage.CH, SoundEvents.FIREWORK_ROCKET_LAUNCH, 2, .5f); son(sl, c, SceneLargage.TL[i], SoundEvents.GENERIC_EXPLODE.value(), 1.2f, .7f); son(sl, c, SceneLargage.TL[i], Sons.COUP_LOURD.get(), 1.4f, .7f); son(sl, c, SceneLargage.TO[i], Sons.VAPEUR.get(), 1.2f, .8f); son(sl, c, SceneLargage.TO[i], SoundEvents.IRON_TRAPDOOR_OPEN, 1.2f, .6f);
			// qui se tient sous la capsule est écarté, sans dégât
			Spectacle.plusTard(sl, Math.round(SceneLargage.TL[i] * 20), () -> { for (LivingEntity q : sl.getEntitiesOfClass(LivingEntity.class, new AABB(c, c).inflate(2.2, 2, 2.2))) { Vec3 v = q.position().subtract(c).multiply(1, 0, 1); v = v.lengthSqr() < .01 ? av.reverse() : v.normalize(); q.push(v.x * .8, .3, v.z * .8); q.hurtMarked = true; } });
			Spectacle.plusTard(sl, Math.round(SceneLargage.TO[i] * 20), () -> { Mob m = naitre.apply(k, b); if (m != null) sortis.add(m); }); }
		Spectacle.plusTard(sl, Math.round(5.7f * 20), () -> ScenePaquet.retouche(sl, Scene.LARGAGE, id, true, p.getId(), 0, base, cap, 1, 0, sortis.stream().mapToInt(Entity::getId).toArray())); Spectacle.plusTard(sl, Math.round(SceneLargage.TY * 20), eveil);
	}
	public static void approcher(ServerLevel sl, ServerPlayer p, float cap, int n, IntFunction<Mob> naitre) {
		Vec3 o = p.position(), loin = o.add(Vec3.directionFromRotation(0, cap).scale(26)).add(0, 8, 0); int id = ScenePaquet.nouveau(); ScenePaquet.retouche(sl, Scene.PATROUILLE, id, false, p.getId(), 0, o, cap, 1, 0);
		son(sl, loin, 0, SoundEvents.FIREWORK_ROCKET_LAUNCH, 4, .6f); son(sl, loin, ScenePatrouille.TE, SoundEvents.FIREWORK_ROCKET_BLAST_FAR, 5, .8f); son(sl, o, ScenePatrouille.TE, SoundEvents.RAID_HORN.value(), .6f, 1.4f);
		Spectacle.plusTard(sl, Math.round(ScenePatrouille.TE * 20), () -> { List<Mob> l = new ArrayList<>(); for (int i = 0; i < n; i++) { Mob m = naitre.apply(i); if (m != null) l.add(m); } Spectacle.plusTard(sl, 8, () -> ScenePaquet.retouche(sl, Scene.PATROUILLE, id, true, p.getId(), 0, o, cap, 1, 0, l.stream().mapToInt(Entity::getId).toArray())); });
	}

	// ------------------------------------------------------------ la gravure d'un trophée
	private static final Map<Object, Boolean> GRAVE = new WeakHashMap<>();
	/** pieces : le nombre de couronnes demandé, celui qu'on voit fondre. Complète la première fois depuis la connexion, une seconde ensuite. */
	public static void graver(ServerLevel sl, SocleBlockEntity socle, Player p, int pieces) {
		BlockPos b = socle.getBlockPos(); var s = socle.getBlockState(); Direction avant = s.hasProperty(SocleBlock.FACING) ? s.getValue(SocleBlock.FACING) : Direction.NORTH; var a = socle.apparence(); boolean haute = a.haute(), plaque = a.avecPlaque() && !socle.plaque().isBlank();
		boolean grande = plaque && p instanceof ServerPlayer j && GRAVE.put(j.connection, true) == null; Vec3 c = Vec3.atBottomCenterOf(b), o = c.add(avant.getStepX() * SceneGravure.Z0, 0, avant.getStepZ() * SceneGravure.Z0), q = c.add(0, 1, 0);
		ScenePaquet.retouche(sl, Scene.GRAVURE, ScenePaquet.nouveau(), false, p.getId(), 0, o, avant.getOpposite().toYRot(), grande ? 1 : 0, ((haute ? 13.5f : 5.5f) + 1.8f) / 16, pieces, haute ? 29 : 13);
		float fonte = grande ? 1 : .3f; son(sl, q, .05f, SoundEvents.CHAIN_PLACE, .7f, 1.7f); son(sl, q, fonte, SoundEvents.LAVA_POP, 1, 1.2f); son(sl, q, fonte, SoundEvents.FIRECHARGE_USE, .3f, 1.5f);
		if (grande) { son(sl, q, 1.4f, SoundEvents.AMETHYST_BLOCK_RESONATE, 1, 1.2f); for (int i = 0; i < 6; i++) son(sl, q, 2.7f + 1.07f * i / 5, SoundEvents.SMITHING_TABLE_USE, .5f, 1.4f + .08f * i); }
		float coup = grande ? SceneGravure.HL : SceneGravure.HC; son(sl, q, coup, SoundEvents.ANVIL_LAND, .35f, 1.6f); son(sl, q, coup, SoundEvents.SMITHING_TABLE_USE, 1, 1.1f); son(sl, q, coup + .1f, SoundEvents.AMETHYST_BLOCK_CHIME, 1.2f, 1.2f);
	}

	// ------------------------------------------------------------ la porte scellée
	private static final Set<GlobalPos> OUVRE = new HashSet<>();
	/** Faux si cette porte est déjà en train de s'ouvrir. age : 0 cuivre, 1 laiton, 2 ciel. */
	public static boolean porte(ServerLevel sl, BlockPos bas, Player p, int age) {
		GlobalPos g = GlobalPos.of(sl.dimension(), bas.immutable()); if (!OUVRE.add(g)) return false; var e = sl.getBlockState(bas); Direction f = e.getValue(DoorBlock.FACING); boolean ouverte = e.getValue(DoorBlock.OPEN); if (ouverte) f = e.getValue(DoorBlock.HINGE) == net.minecraft.world.level.block.state.properties.DoorHingeSide.LEFT ? f.getClockWise() : f.getCounterClockWise();
		Vec3 c = Vec3.atBottomCenterOf(bas), v = p.position().subtract(c); boolean devant = v.x * f.getStepX() + v.z * f.getStepZ() > 0; Direction cap = devant ? f.getOpposite() : f; float tole = .5f - 1.5f / 16;   // la tôle est du côté opposé à la façade
		ScenePaquet.retouche(sl, Scene.PORTE, ScenePaquet.nouveau(), false, p.getId(), 0, c, cap.toYRot(), age, devant ? tole : -tole);
		son(sl, c, .15f, SoundEvents.AMETHYST_BLOCK_CHIME, .6f, 1.1f); for (int i = 0; i < 3; i++) son(sl, c, ScenePorte.TV[i], SoundEvents.IRON_TRAPDOOR_CLOSE, .7f, 1.1f + .15f * i); son(sl, c, ScenePorte.TO, SoundEvents.VAULT_OPEN_SHUTTER, 1, .7f); son(sl, c, ScenePorte.TO, Sons.VAPEUR.get(), .5f, 1.2f);
		// 2 (clients) + 16 (pas de réaction des voisins) + 32 (pas d'objet lâché)
		Spectacle.plusTard(sl, Math.round(ScenePorte.TO * 20), () -> { OUVRE.remove(g); if (!sl.getBlockState(bas).is(Blocks.IRON_DOOR)) return; sl.setBlock(bas.above(), Blocks.AIR.defaultBlockState(), 50); sl.setBlock(bas, Blocks.AIR.defaultBlockState(), 50); });
		return true;
	}
	public static void arret(net.neoforged.neoforge.event.server.ServerStoppedEvent e) { OUVRE.clear(); GRAVE.clear(); }
}
