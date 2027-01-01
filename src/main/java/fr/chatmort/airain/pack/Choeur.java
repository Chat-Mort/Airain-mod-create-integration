package fr.chatmort.airain.pack;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import fr.chatmort.airain.choix.ChoixFinal;
import fr.chatmort.airain.effets.Geste;
import fr.chatmort.airain.effets.Spectacle;
import fr.chatmort.airain.effets.scene.Scene;
import fr.chatmort.airain.effets.scene.SceneChoeur;
import fr.chatmort.airain.effets.scene.SceneChoeur.Eveil;
import fr.chatmort.airain.effets.scene.SceneChoeur.Fausse;
import fr.chatmort.airain.effets.scene.SceneChoeur.Libere;
import fr.chatmort.airain.effets.scene.ScenePaquet;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/** 2.0 : le déroulé du combat du Chœur des Égarés côté serveur : l'éveil, la fausse note à mi-vie, la libération et ses huit échos. Les images sont dans SceneChoeur. */
public final class Choeur {
	private Choeur() {}

	/** Les cercles de la fausse note repoussent-ils les joueurs ? Par défaut, c'est seulement beau : /gamerule airainFausseNotePousse true */
	static final GameRules.Key<GameRules.BooleanValue> POUSSEE = GameRules.register("airainFausseNotePousse", GameRules.Category.MOBS, GameRules.BooleanValue.create(false));
	static final String CHOEUR = "airain_choeur", NAISSANT = "airain_choeur_naissant", FAUSSE = "airain_choeur_fausse", DUS = "airain_echos_dus";

	/** La bête est plus grande qu'une Chimère ordinaire quand l'endroit le permet. */
	private static final double TAILLE = 1.4;

	private static final class Naissance {
		ServerLevel sl; Vec3 origine, place, centre; float cap; int id; UUID auteur; boolean paye, finie; double taille = TAILLE; Mob bete;
	}
	private static final List<Naissance> EN_COURS = new ArrayList<>();

	static void charger() {
		NeoForge.EVENT_BUS.addListener(Choeur::blessure);
		NeoForge.EVENT_BUS.addListener(Choeur::retour);
		NeoForge.EVENT_BUS.addListener(Choeur::arret);
		NeoForge.EVENT_BUS.addListener(Choeur::tick);
		NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedOutEvent e) -> { if (e.getEntity() instanceof ServerPlayer p) regler(p, true); });
	}

	static boolean naissant(ServerLevel l, Vec3 c) { for (Naissance n : EN_COURS) if (n.sl == l && n.centre.distanceToSqr(c) < 96 * 96) return true; return false; }

	private static void son(ServerLevel sl, Vec3 p, float t, SoundEvent s, float volume, float ton) { Spectacle.plusTard(sl, Math.round(t * 20), () -> sl.playSound(null, p.x, p.y, p.z, s, SoundSource.HOSTILE, volume, ton)); }
	private static void envoyer(ServerLevel sl, int genre, int id, boolean suite, int lanceur, int bete, Vec3 p, float cap, int... v) { PacketDistributor.sendToPlayersNear(sl, null, p.x, p.y, p.z, 384, new ScenePaquet(genre, id, suite, lanceur, bete, 0, p.x, p.y, p.z, cap, 1, 0, v)); }
	private static void dire(ServerLevel sl, Vec3 c, String cle) { for (ServerPlayer q : Echo.proches(sl, c, 64)) q.sendSystemMessage(Component.translatable(cle).withStyle(ChatFormatting.LIGHT_PURPLE, ChatFormatting.ITALIC)); }
	/** Le sol sous un point, ou sa propre hauteur s'il n'y en a pas. */
	private static double sol(ServerLevel sl, Vec3 p, int bas) {
		for (int y = Mth.floor(p.y + .3); y >= Mth.floor(p.y) - bas; y--) { BlockPos b = BlockPos.containing(p.x, y, p.z); var f = sl.getBlockState(b).getCollisionShape(sl, b); if (!f.isEmpty()) return y + f.max(net.minecraft.core.Direction.Axis.Y); }
		return Double.NaN;
	}
	private static Vec3 pied(ServerLevel sl, ServerPlayer p) { double y = p.onGround() ? p.getY() : sol(sl, p.position(), 24); return new Vec3(p.getX(), Double.isNaN(y) ? p.getY() : y, p.getZ()); }
	private static float cap(Vec3 d, float defaut) { return d.horizontalDistanceSqr() < .04 ? defaut : (float) (Mth.atan2(-d.x, d.z) * Mth.RAD_TO_DEG); }

	// ---------------------------------------------------------------- l'éveil
	static void eveiller(ServerLevel sl, BlockPos reso, ServerPlayer p) {
		Naissance n = new Naissance(); n.sl = sl; n.auteur = p.getUUID(); n.centre = Vec3.atCenterOf(reso); n.origine = pied(sl, p); n.id = ScenePaquet.nouveau(); EN_COURS.add(n);
		placer(n, p);
		BlockPos o = BlockPos.containing(n.origine.x, n.origine.y + .1, n.origine.z);
		envoyer(sl, Scene.EVEIL, n.id, false, p.getId(), -1, n.origine, n.cap, reso.getX() - o.getX(), reso.getY() - o.getY(), reso.getZ() - o.getZ());
		ChoixFinal.abriter(sl, n.origine, Scene.EVEIL);
		for (ServerPlayer q : sl.players()) if (q == p || ScenePaquet.emporte(n.origine, q.position())) (q == p ? Geste.CHOEUR_EVEIL : Geste.CHOEUR_VOIR).envoyer(q);
		Spectacle.plusTard(sl, 52, () -> payer(n));                                   // le diapason se brise une fois sa note partie
		Spectacle.plusTard(sl, Math.round((Eveil.TB - .3f) * 20), () -> naitre(n));
		Spectacle.plusTard(sl, Math.round((Eveil.D - .3f) * 20), () -> finir(n));
		Spectacle.plusTard(sl, Math.round((Eveil.TR + .1f) * 20), () -> { for (ServerPlayer q : List.copyOf(sl.players())) if (ScenePaquet.emporte(n.origine, q.position())) reculer(sl, q, n.origine.add(Vec3.directionFromRotation(0, n.cap).scale(SceneChoeur.CZ)), .5); });
		Spectacle.plusTard(sl, 58, () -> dire(sl, n.origine, "airain.boss.reveil"));
		Vec3 r = n.centre, c = n.origine.add(Vec3.directionFromRotation(0, n.cap).scale(6)).add(0, 2, 0);
		son(sl, r, Eveil.TN, SoundEvents.AMETHYST_BLOCK_RESONATE, 4, .5f); son(sl, r, Eveil.TN, SoundEvents.BELL_RESONATE, 4, .9f);
		for (int j = 0; j < 5; j++) son(sl, c, 1.6f + j * .24f, SoundEvents.NOTE_BLOCK_CHIME.value(), 4, GAMME[j * 2 % 8] * (j == 4 ? 2 : 1) * .5f + .25f);
		for (int i = 0; i < 9; i++) son(sl, c, 2.9f + i * .33f, SoundEvents.SOUL_ESCAPE.value(), 4, .6f + i * .09f);
		for (int i = 0; i < 7; i++) { son(sl, c, 5.8f + i * .2f, SoundEvents.NOTE_BLOCK_FLUTE.value(), 4, i % 2 == 0 ? .71f + i * .03f : .75f + i * .05f); son(sl, c, 5.85f + i * .2f, SoundEvents.NOTE_BLOCK_DIDGERIDOO.value(), 3, .5f + i * .07f); }
		son(sl, c, 7.3f, SoundEvents.WARDEN_SONIC_CHARGE, 5, .6f); son(sl, c, 7.4f, SoundEvents.CONDUIT_DEACTIVATE, 4, .5f);
		son(sl, c, Eveil.TB, SoundEvents.GENERIC_EXPLODE.value(), 5, .6f); son(sl, c, Eveil.TB, SoundEvents.GLASS_BREAK, 5, .5f); son(sl, c, Eveil.TB + .1f, SoundEvents.ENDER_DRAGON_FLAP, 4, .6f);
		son(sl, c, Eveil.TS, SoundEvents.ANVIL_LAND, 3, .5f); son(sl, c, Eveil.TS, SoundEvents.RAVAGER_STEP, 5, .5f);
		son(sl, c, Eveil.TR, SoundEvents.ENDER_DRAGON_GROWL, 5, .8f); son(sl, c, Eveil.TR, SoundEvents.WARDEN_ROAR, 5, 1.3f);
	}
	/** Do majeur : huit notes, huit échos. */
	private static final float[] GAMME = new float[8];
	static { int[] n = {0, 2, 4, 5, 7, 9, 11, 12}; for (int i = 0; i < 8; i++) GAMME[i] = (float) Math.pow(2, (n[i] - 6) / 12.0); }

	/** Où la bête tombera : un endroit vraiment libre devant celui qui frappe, à côté du résonateur ; sinon, au-dessus du résonateur comme avant. */
	private static void placer(Naissance n, ServerPlayer p) {
		float vers = cap(n.centre.subtract(n.origine), p.getYRot()); for (double k : new double[] {TAILLE, 1}) { var taille = type().getDimensions().scale((float) k); for (int a : new int[] {-40, 40, -65, 65, -90, 90, -120, 120, -150, 150, 180, 0}) for (double d : new double[] {10, 8.5, 7, 12}) {
			Vec3 q = n.origine.add(Vec3.directionFromRotation(0, vers + a).scale(d)); double y = sol(n.sl, q.add(0, 2, 0), 5); if (Double.isNaN(y)) continue;
			q = new Vec3(q.x, y, q.z); AABB b = taille.makeBoundingBox(q).inflate(.6, 0, .6).move(0, .05, 0);
			if (!n.sl.noCollision(b) || n.sl.containsAnyLiquid(b) || n.sl.clip(new ClipContext(p.getEyePosition(), q.add(0, 1.5, 0), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p)).getType() != HitResult.Type.MISS) continue;
			n.cap = vers + a; n.place = q; n.taille = k; return;
		} }
		n.cap = vers - 40; n.taille = 1; n.place = n.centre.add(0, 1.5, 0);
	}
	private static net.minecraft.world.entity.EntityType<?> type() { return BuiltInRegistries.ENTITY_TYPE.get(ResourceLocation.parse("ars_nouveau:wilden_boss")); }

	private static void payer(Naissance n) {
		if (n.paye) return; n.paye = true;
		ServerPlayer p = n.sl.getServer().getPlayerList().getPlayer(n.auteur); if (p == null || p.isCreative()) return;
		if (Verrous.id(p.getMainHandItem().getItem()).equals("kubejs:diapason_echo")) { p.getMainHandItem().shrink(1); return; }
		for (int i = 0; i < p.getInventory().getContainerSize(); i++) { var s = p.getInventory().getItem(i); if (Verrous.id(s.getItem()).equals("kubejs:diapason_echo")) { s.shrink(1); return; } }
	}
	private static void naitre(Naissance n) {
		if (n.bete != null || n.finie || !(type().create(n.sl) instanceof Mob m)) return;
		float c = Mth.wrapDegrees(n.cap + 180); m.moveTo(n.place.x, n.place.y, n.place.z, c, 0); m.setYBodyRot(c); m.setYHeadRot(c);
		m.addTag(CHOEUR); m.addTag(NAISSANT); m.setNoAi(true); m.setInvulnerable(true); m.setSilent(true); m.setPersistenceRequired();
		m.setCustomName(Component.translatable("airain.boss.choeur").withStyle(ChatFormatting.LIGHT_PURPLE));
		var vie = m.getAttribute(Attributes.MAX_HEALTH); if (vie != null) vie.setBaseValue(Echo.VIE_CHOEUR);
		var grand = m.getAttribute(Attributes.SCALE); if (grand != null) grand.setBaseValue(n.taille);
		m.setHealth(Echo.VIE_CHOEUR); nommer(m); n.bete = m; n.sl.addFreshEntity(m);
		envoyer(n.sl, Scene.EVEIL, n.id, true, -1, m.getId(), n.origine, n.cap);
	}
	private static void finir(Naissance n) { if (n.finie) return; payer(n); naitre(n); n.finie = true; EN_COURS.remove(n); if (n.bete != null) lacher(n.bete); }
	/** Sa barre de vie porte son nom, et non celui de la Chimère sauvage. */
	private static void nommer(Mob m) {
		for (Class<?> c = m.getClass(); c != null && c != Mob.class; c = c.getSuperclass()) for (var f : c.getDeclaredFields()) if (net.minecraft.server.level.ServerBossEvent.class.isAssignableFrom(f.getType()))
			try { f.setAccessible(true); if (f.get(m) instanceof net.minecraft.server.level.ServerBossEvent b) b.setName(m.getDisplayName()); } catch (ReflectiveOperationException | RuntimeException ex) { /* la barre garde son nom d'origine */ }
	}
	/** La bête est née : elle se bat. */
	private static void lacher(Mob m) { m.removeTag(NAISSANT); m.setNoAi(false); m.setInvulnerable(false); m.setSilent(false); }
	/** Une partie fermée brutalement pendant l'éveil : la bête rechargée ne reste pas figée. */
	private static void retour(EntityJoinLevelEvent e) { if (e.loadedFromDisk() && e.getEntity() instanceof Mob m && m.getTags().contains(CHOEUR)) { nommer(m); if (m.getTags().contains(NAISSANT)) lacher(m); } }
	private static void arret(ServerStoppingEvent e) { for (Naissance n : List.copyOf(EN_COURS)) finir(n); EN_COURS.clear(); }

	/** Le souffle repousse un joueur d'un pas, s'il a de quoi poser le pied derrière lui. */
	private static void reculer(ServerLevel sl, ServerPlayer p, Vec3 de, double force) {
		Vec3 d = p.position().subtract(de).multiply(1, 0, 1); if (p.isRemoved() || p.isSpectator() || !p.onGround() || p.level() != sl || d.lengthSqr() < .01) return; d = d.normalize();
		for (int k = 1; k < 3; k++) if (sl.noCollision(p, p.getBoundingBox().move(d.x * k, -1, d.z * k))) return;
		p.push(d.x * force, .1, d.z * force); p.hurtMarked = true;
	}

	// ---------------------------------------------------------------- la fausse note, une seule fois, à mi-vie
	/** On regarde sa vie plutôt que ses coups : la Chimère la corrige elle-même quand elle change de phase. */
	private static void blessure(EntityTickEvent.Post e) {
		if (!(e.getEntity() instanceof Mob x) || x.tickCount % 5 != 0) return; if (x.getHealth() <= 0 || x.getHealth() > x.getMaxHealth() / 2 || !(x.level() instanceof ServerLevel sl) || !x.getTags().contains(CHOEUR) || !x.addTag(FAUSSE)) return;
		Vec3 o = x.position(); envoyer(sl, Scene.FAUSSE_NOTE, ScenePaquet.nouveau(), false, x.getId(), x.getId(), o, x.getYRot());
		suivre(x, .35f, SoundEvents.GLASS_BREAK, 4, .5f); suivre(x, .4f, SoundEvents.AMETHYST_BLOCK_BREAK, 4, .5f);
		for (int i = 0; i < 6; i++) suivre(x, 1 + i * .25f, SoundEvents.SOUL_ESCAPE.value(), 4, .7f + i * .1f);
		float[] faux = {.53f, .75f, 1.06f, 1.5f, 1.89f}; for (int i = 0; i < 5; i++) { suivre(x, Fausse.TF + i * .2f, SoundEvents.NOTE_BLOCK_BIT.value(), 4, faux[i]); suivre(x, Fausse.TF + i * .2f, SoundEvents.NOTE_BLOCK_DIDGERIDOO.value(), 4, faux[4 - i]); }
		suivre(x, Fausse.TA, SoundEvents.WARDEN_SONIC_CHARGE, 4, 1.4f); suivre(x, Fausse.TR, SoundEvents.WARDEN_ROAR, 5, 1.1f); suivre(x, Fausse.TR, SoundEvents.ENDER_DRAGON_GROWL, 4, .7f);
		if (sl.getGameRules().getBoolean(POUSSEE)) Spectacle.plusTard(sl, Math.round(Fausse.TF * 20) + 4, () -> { if (x.isAlive()) for (ServerPlayer q : List.copyOf(sl.players())) if (q.distanceToSqr(x) < 81 && !q.isCreative()) reculer(sl, q, x.position(), .9); });
	}
	private static void suivre(LivingEntity x, float t, SoundEvent s, float volume, float ton) { ServerLevel sl = (ServerLevel) x.level(); Spectacle.plusTard(sl, Math.round(t * 20), () -> { if (x.isAlive()) sl.playSound(null, x.getX(), x.getY(), x.getZ(), s, SoundSource.HOSTILE, volume, ton); }); }

	// ---------------------------------------------------------------- la libération
	static void liberer(ServerLevel sl, LivingEntity x) {
		Vec3 b = x.position(); var l = Echo.proches(sl, b, 64); if (l.isEmpty()) return;
		ServerPlayer p = null; double d = 1e9; for (ServerPlayer q : l) { double k = q.distanceToSqr(x) + (q.isSpectator() ? 1e7 : q.isAlive() ? 0 : 1e6); if (k < d) { d = k; p = q; } }
		Vec3 o = pied(sl, p); float cap = cap(b.subtract(o), p.getYRot());
		promettre(sl, l);
		envoyer(sl, Scene.LIBERATION, ScenePaquet.nouveau(), false, p.getId(), x.getId(), o, cap); ChoixFinal.abriter(sl, o, Scene.LIBERATION);
		for (ServerPlayer q : sl.players()) if (ScenePaquet.emporte(o, q.position())) Geste.CHOEUR_LIBERE.envoyer(q);
		for (int i = 0; i < Echo.ECHO_PAR_JOUEUR; i++) { int n = i; Spectacle.plusTard(sl, Math.round(Libere.echo(i) * 20), () -> { for (ServerPlayer q : l) { ServerPlayer r = sl.getServer().getPlayerList().getPlayer(q.getUUID()); if (r != null && r.isAlive() && donner(r, 1)) r.playNotifySound(SoundEvents.NOTE_BLOCK_BELL.value(), SoundSource.HOSTILE, 1, GAMME[n]); } }); }
		Spectacle.plusTard(sl, Math.round(Libere.TV * 20), () -> dire(sl, o, "airain.boss.libere"));
		Vec3 c = o.add(Vec3.directionFromRotation(0, cap).scale(6)).add(0, 2, 0);
		son(sl, c, .1f, SoundEvents.GLASS_BREAK, 4, .6f); son(sl, c, .8f, SoundEvents.BEACON_ACTIVATE, 4, .6f); son(sl, c, Libere.TB, SoundEvents.TRIDENT_THUNDER.value(), 4, 1.2f); son(sl, c, Libere.TB, SoundEvents.AMETHYST_BLOCK_BREAK, 5, .6f);
		for (int i = 0; i < 8; i++) son(sl, c, 2.5f + i * .2f, SoundEvents.SOUL_ESCAPE.value(), 4, .8f + i * .08f);
		for (int i = 0; i < 6; i++) son(sl, c, 3.6f + i * .3f, SoundEvents.AMETHYST_BLOCK_CHIME, 4, .6f + i * .1f);
		int[] chant = {0, 2, 4, 7, 7}; for (int j = 0; j < 5; j++) { son(sl, c, Libere.note(j), SoundEvents.NOTE_BLOCK_CHIME.value(), 5, j == 4 ? GAMME[7] : GAMME[chant[j]]); son(sl, c, Libere.note(j), SoundEvents.NOTE_BLOCK_FLUTE.value(), 4, j == 4 ? GAMME[7] : GAMME[chant[j]]); }
		for (int k : new int[] {0, 2, 4, 7}) { son(sl, c, Libere.TU, SoundEvents.NOTE_BLOCK_BELL.value(), 5, GAMME[k]); son(sl, c, Libere.TU, SoundEvents.NOTE_BLOCK_HARP.value(), 5, GAMME[k]); } son(sl, c, Libere.TU, SoundEvents.BELL_BLOCK, 4, .7f);
		for (int i = 0; i < 6; i++) son(sl, c, Libere.TV + i * .35f, SoundEvents.BEACON_AMBIENT, 4, .9f + i * .15f);
		son(sl, c, 11.9f, SoundEvents.AMETHYST_BLOCK_RESONATE, 4, 1); son(sl, c, 15, SoundEvents.SOUL_ESCAPE.value(), 5, 1.4f); son(sl, c, 15.6f, SoundEvents.AMETHYST_BLOCK_CHIME, 4, 1.4f);
	}

	// les échos promis sont sauvegardés avec la partie : ni une déconnexion, ni une mort, ni un arrêt du serveur ne les fait perdre
	private static void promettre(ServerLevel sl, List<ServerPlayer> l) {
		CompoundTag d = DonneesPack.tag(sl.getServer()), t = d.getCompound(DUS);
		for (ServerPlayer q : l) { CompoundTag u = t.getCompound(q.getStringUUID()); u.putInt("n", u.getInt("n") + Echo.ECHO_PAR_JOUEUR); u.putLong("quand", sl.getServer().overworld().getGameTime() + Math.round(Libere.D * 20)); t.put(q.getStringUUID(), u); }
		d.put(DUS, t); DonneesPack.modifie(sl.getServer());
	}
	private static boolean donner(ServerPlayer p, int n) {
		CompoundTag t = DonneesPack.tag(p.server).getCompound(DUS), u = t.getCompound(p.getStringUUID()); n = Math.min(n, u.getInt("n")); if (n <= 0) return false;
		if (u.getInt("n") == n) t.remove(p.getStringUUID()); else u.putInt("n", u.getInt("n") - n);
		DonneesPack.modifie(p.server); Echo.donner(p, Echo.pile("kubejs:echo_primordial", n)); return true;
	}
	/** Ce qui reste dû : rendu à la fin de la scène, au retour du joueur, ou juste avant qu'il parte. */
	private static void regler(ServerPlayer p, boolean toutDeSuite) {
		CompoundTag t = DonneesPack.tag(p.server).getCompound(DUS); if (!t.contains(p.getStringUUID()) || !p.isAlive()) return;
		if (toutDeSuite || p.server.overworld().getGameTime() >= t.getCompound(p.getStringUUID()).getLong("quand")) donner(p, 999);
	}
	private static void tick(PlayerTickEvent.Post e) { if (e.getEntity() instanceof ServerPlayer p && p.tickCount % 40 == 7) regler(p, false); }
}
