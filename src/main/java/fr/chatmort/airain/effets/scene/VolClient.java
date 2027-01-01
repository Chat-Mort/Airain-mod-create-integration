package fr.chatmort.airain.effets.scene;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import fr.chatmort.airain.effets.Sons;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.RenderNameTagEvent;

/** 2.0 : les joueurs qui volent, vus d'ici : leurs ailes, leur pose, leurs bruits, et la vitesse doublée du joueur lui-même. */
public final class VolClient {
	private VolClient() {}
	private static final Map<Integer, Vol> VOLS = new HashMap<>();
	/** Ceux dont on a déjà vu le premier élan, depuis la connexion. */
	private static final Set<UUID> ELANCES = new HashSet<>();
	private static int vitesse = 200; private static float avant = -1;

	public static void recevoir(VolPaquet m) {
		var l = Minecraft.getInstance().level; if (l == null) return; SceneClient.surLeMonde(l); int e = m.etat(); boolean grand = (e & VolPaquet.GRAND) != 0;
		Vol v = VOLS.get(m.joueur());
		if ((e & VolPaquet.EN_VOL) == 0) { if (v != null) v.poser((e & VolPaquet.SOL) != 0, grand); return; }
		v = new Vol((e & VolPaquet.ECHO) != 0, grand, m.age() / 20f); VOLS.put(m.joueur(), v);
		if (l.getEntity(m.joueur()) instanceof Player p) v.elanVu = ELANCES.contains(p.getUUID());
		if (Minecraft.getInstance().player != null && Minecraft.getInstance().player.getId() == m.joueur()) vitesse = m.vitesse();
	}
	static void oublier() { VOLS.clear(); rendre(); }
	public static void deconnexion(ClientPlayerNetworkEvent.LoggingOut ev) { VOLS.clear(); ELANCES.clear(); avant = -1; }

	/** Une fois par tick, jeu non arrêté : chaque vol avance, et sa scène existe tant qu'il dure. */
	static void tic(ClientLevel l, boolean arrete) {
		if (VOLS.isEmpty() || l == null) { rendre(); return; }
		if (!arrete) for (var i = VOLS.entrySet().iterator(); i.hasNext(); ) { var n = i.next(); Vol v = n.getValue();
			if (v.fini() || !(l.getEntity(n.getKey()) instanceof Player p) || !p.isAlive() || p.isSpectator()) { i.remove(); continue; }
			v.moi = p == Minecraft.getInstance().getCameraEntity() && Minecraft.getInstance().options.getCameraType().isFirstPerson();       // par ses propres yeux, les ailes suivent le regard
			v.tic(p.getX(), p.getY(), p.getZ(), v.moi ? p.getYRot() : p.yBodyRot, p.isSprinting()); if (v.elanVu) ELANCES.add(p.getUUID());
			bruits(l, p, v); SceneClient.ailes(p, v); }
		// la pleine vitesse : le joueur va deux fois plus vite en courant dans les airs (réglage airainVolVitesse)
		LocalPlayer moi = Minecraft.getInstance().player; Vol v = moi == null ? null : VOLS.get(moi.getId());
		if (v != null && v.elance() && moi.getAbilities().flying && vitesse != 100) { if (avant < 0) avant = moi.getAbilities().getFlyingSpeed(); moi.getAbilities().setFlyingSpeed(avant * vitesse / 100f); } else rendre();
	}
	private static void rendre() { if (avant < 0) return; var p = Minecraft.getInstance().player; if (p != null) p.getAbilities().setFlyingSpeed(avant); avant = -1; }

	private static void bruit(ClientLevel l, Player p, SoundEvent s, float vol, float ton) { l.playLocalSound(p.getX(), p.getY() + 1, p.getZ(), s, SoundSource.PLAYERS, vol, ton * (.95f + l.random.nextFloat() * .1f), false); }
	private static void bruits(ClientLevel l, Player p, Vol v) {
		int s = v.sons; v.sons = 0; if (s == 0) return; float g = v.grand ? 1 : .35f, e = v.grandElan ? 1 : .35f;
		if (v.echo) {
			if ((s & Vol.ASSEMBLE) != 0) bruit(l, p, SoundEvents.AMETHYST_BLOCK_RESONATE, 1, .7f);
			if ((s & Vol.ECLOSION) != 0) { bruit(l, p, SoundEvents.AMETHYST_CLUSTER_BREAK, 1.2f, .7f); bruit(l, p, SoundEvents.GLASS_BREAK, .5f, .6f); }
			if ((s & Vol.ENVOL) != 0) { bruit(l, p, SoundEvents.PHANTOM_FLAP, .8f * g, .7f); bruit(l, p, SoundEvents.AMETHYST_BLOCK_CHIME, g, .8f); }
			if ((s & Vol.BATTEMENT) != 0) bruit(l, p, SoundEvents.PHANTOM_FLAP, .22f, .8f);
			if ((s & Vol.ELAN) != 0) { bruit(l, p, SoundEvents.BAT_TAKEOFF, .35f * e, 1.3f); bruit(l, p, SoundEvents.AMETHYST_BLOCK_RESONATE, e, 1.4f); }
			if ((s & Vol.FREIN) != 0) bruit(l, p, SoundEvents.AMETHYST_BLOCK_CHIME, e, 1.2f);
			if ((s & Vol.POSE) != 0) { bruit(l, p, SoundEvents.AMETHYST_BLOCK_CHIME, v.grandePose ? 1 : .4f, .6f); bruit(l, p, SoundEvents.PLAYER_SPLASH, v.grandePose ? .25f : .08f, 1.4f); }
			if ((s & Vol.PLI) != 0) bruit(l, p, SoundEvents.PHANTOM_FLAP, .3f, 1.4f);
			return; }
		if ((s & Vol.ASSEMBLE) != 0) { bruit(l, p, Sons.VAPEUR.get(), .7f, .8f); bruit(l, p, SoundEvents.ANVIL_PLACE, .3f, .7f); }
		if ((s & Vol.PLUMES) != 0) bruit(l, p, SoundEvents.CHAIN_PLACE, v.grand ? 1 : .4f, .8f);
		if ((s & Vol.ENVOL) != 0) { bruit(l, p, Sons.VAPEUR.get(), .8f * g, .6f); bruit(l, p, SoundEvents.ENDER_DRAGON_FLAP, .6f * g, .8f); if (v.grand) bruit(l, p, SoundEvents.GENERIC_EXPLODE.value(), .5f, .7f); }
		if ((s & Vol.BATTEMENT) != 0) bruit(l, p, SoundEvents.ENDER_DRAGON_FLAP, .16f, 1.3f);
		if ((s & Vol.ELAN) != 0) { bruit(l, p, SoundEvents.FIREWORK_ROCKET_LAUNCH, e, .6f); if (v.grandElan) bruit(l, p, SoundEvents.FIREWORK_ROCKET_LARGE_BLAST, 1, .6f); }
		if ((s & Vol.FRANCHI) != 0) bruit(l, p, SoundEvents.ANVIL_LAND, .18f * (v.grandElan ? 1 : .5f), 1.6f);
		if ((s & Vol.FREIN) != 0) bruit(l, p, Sons.VAPEUR.get(), .5f * e, 1);
		if ((s & Vol.POSE) != 0) { bruit(l, p, Sons.COUP_LOURD.get(), v.grandePose ? .9f : .2f, .8f); bruit(l, p, Sons.VAPEUR.get(), v.grandePose ? .6f : .2f, .9f); }
		if ((s & Vol.PLI) != 0) bruit(l, p, SoundEvents.CHAIN_BREAK, .35f, 1);
	}

	static Vol vol(Entity p) { return VOLS.isEmpty() ? null : VOLS.get(p.getId()); }
	/** Le vol de ce joueur, prêt pour cette image, ou null. Un joueur invisible le reste. */
	public static Vol vol(Entity p, float pt) { Vol v = vol(p); if (v == null || p.isInvisible()) return null; v.cadre(pt); return v; }

	/** La pleine vitesse ouvre un peu la vue de celui qui vole. */
	static float champ(float pt) { var p = Minecraft.getInstance().player; Vol v = p == null ? null : vol(p, pt); return v == null ? 0 : v.pleine * (v.echo ? .08f : .12f); }
	/** La nuée n'a plus de mains ; elles reviennent dès qu'on s'en sert. */
	static boolean sansMains(float pt) { var p = Minecraft.getInstance().player; Vol v = p == null || p.swinging || p.isUsingItem() ? null : vol(p, pt); return v != null && v.envole(); }
	/** Couché à pleine vitesse, le nom se retrouverait de travers ; il revient au ralentissement. */
	public static void nom(RenderNameTagEvent ev) { if (!VOLS.isEmpty() && ev.getEntity() instanceof Player p) { Vol v = vol(p, ev.getPartialTick()); if (v != null && (v.pleine > .4f || v.grandePose && v.tl >= 0)) ev.setCanRender(net.neoforged.neoforge.common.util.TriState.FALSE); } }
}
