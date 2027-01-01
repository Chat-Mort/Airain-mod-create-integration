package fr.chatmort.airain.armure;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import fr.chatmort.airain.effets.scene.Scene;
import fr.chatmort.airain.effets.scene.ScenePaquet;
import fr.chatmort.airain.effets.scene.VolPaquet;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * 2.0 : qui vole avec sa couronne, côté serveur. Le vol lui-même ne change pas (Armures.vol) : on prévient seulement les joueurs, pour les ailes.
 * La grande scène est pour le premier départ et la première arrivée depuis la connexion ; ensuite, la version courte.
 */
public final class Envol {
	private Envol() {}
	/** Règle de jeu : vitesse du vol en courant, en % (200 = deux fois plus vite, 100 = comme avant). */
	static final GameRules.Key<GameRules.IntegerValue> VITESSE = GameRules.register("airainVolVitesse", GameRules.Category.PLAYER, GameRules.IntegerValue.create(200));
	public static void charger() {}

	private record EnVol(long depuis, boolean echo) {}
	private static final Map<UUID, EnVol> VOLENT = new HashMap<>();
	private static final Set<UUID> PARTIS = new HashSet<>(), POSES = new HashSet<>();

	public static void tick(PlayerTickEvent.Post ev) {
		if (!(ev.getEntity() instanceof ServerPlayer p)) return;
		EnVol v = VOLENT.get(p.getUUID()); boolean vole = p.getAbilities().flying && !p.isSpectator() && p.isAlive(); if (v == null && !vole) return;
		Lignee l = vole ? Armures.couronne(p) : null; ServerLevel sl = p.serverLevel(); long h = sl.getServer().getTickCount();
		if (v != null && (l == null || v.echo != (l == Lignee.ECHO))) {
			VOLENT.remove(p.getUUID()); double s = sol(sl, p, 1.2); boolean pose = !Double.isNaN(s) && !p.getAbilities().flying && p.isAlive(), grand = pose && h - v.depuis > 60 && POSES.add(p.getUUID());
			PacketDistributor.sendToPlayersTrackingEntityAndSelf(p, new VolPaquet(p.getId(), (v.echo ? VolPaquet.ECHO : 0) | (pose ? VolPaquet.SOL : 0) | (grand ? VolPaquet.GRAND : 0), 0, 0));
			if (pose) ScenePaquet.envoyer(sl, v.echo ? Scene.ATTERRISSAGE_ECHO : Scene.ATTERRISSAGE, ScenePaquet.nouveau(), false, p.getId(), -1, 0, new Vec3(p.getX(), s, p.getZ()), p.yBodyRot, grand ? 1 : .3f, 0);
			v = null;
		}
		if (v == null && l != null) {
			boolean echo = l == Lignee.ECHO, grand = PARTIS.add(p.getUUID()); VOLENT.put(p.getUUID(), new EnVol(h, echo));
			PacketDistributor.sendToPlayersTrackingEntityAndSelf(p, message(p, echo, grand, 0)); double s = sol(sl, p, 3.5);
			if (!Double.isNaN(s)) ScenePaquet.envoyer(sl, echo ? Scene.ENVOL_ECHO : Scene.ENVOL, ScenePaquet.nouveau(), false, p.getId(), -1, 0, new Vec3(p.getX(), s, p.getZ()), p.yBodyRot, grand ? 1 : .3f, 0);
		}
	}
	private static VolPaquet message(ServerPlayer p, boolean echo, boolean grand, int age) { return new VolPaquet(p.getId(), VolPaquet.EN_VOL | (echo ? VolPaquet.ECHO : 0) | (grand ? VolPaquet.GRAND : 0), age, Mth.clamp(p.serverLevel().getGameRules().getInt(VITESSE), 25, 400)); }
	/** Hauteur du sol sous ses pieds, à « loin » blocs au plus, ou NaN. */
	private static double sol(ServerLevel l, ServerPlayer p, double loin) {
		for (int y = Mth.floor(p.getY() + .3); y >= Mth.floor(p.getY() - loin); y--) { BlockPos b = BlockPos.containing(p.getX(), y, p.getZ()); var f = l.getBlockState(b).getCollisionShape(l, b); if (!f.isEmpty()) { double h = y + f.max(net.minecraft.core.Direction.Axis.Y); return h <= p.getY() + .3 && h >= p.getY() - loin ? h : Double.NaN; } }
		return Double.NaN;
	}

	/** Un joueur arrive en vue d'un autre qui vole déjà : il voit ses ailes ouvertes, sans rejouer le départ. */
	public static void voir(PlayerEvent.StartTracking ev) {
		if (!(ev.getTarget() instanceof ServerPlayer p) || !(ev.getEntity() instanceof ServerPlayer qui)) return; EnVol v = VOLENT.get(p.getUUID());
		if (v != null) PacketDistributor.sendToPlayer(qui, message(p, v.echo, false, 20 + (int) Math.min(72000, p.server.getTickCount() - v.depuis)));
	}
	/** Changer de dimension efface les ailes chez tous : on les redéploie, en version courte. */
	public static void monde(PlayerEvent.PlayerChangedDimensionEvent ev) { VOLENT.remove(ev.getEntity().getUUID()); }
	public static void parti(PlayerEvent.PlayerLoggedOutEvent ev) { UUID u = ev.getEntity().getUUID(); VOLENT.remove(u); PARTIS.remove(u); POSES.remove(u); }
	public static void arret(net.neoforged.neoforge.event.server.ServerStoppedEvent ev) { VOLENT.clear(); PARTIS.clear(); POSES.clear(); }
}
