package fr.chatmort.airain.fondation;

import fr.chatmort.airain.choix.ChoixFinal;
import fr.chatmort.airain.effets.Geste;
import fr.chatmort.airain.effets.Spectacle;
import fr.chatmort.airain.effets.scene.Scene;
import fr.chatmort.airain.effets.scene.SceneCapitale;
import fr.chatmort.airain.effets.scene.SceneCapitaleEcho;
import fr.chatmort.airain.effets.scene.SceneConsecration;
import fr.chatmort.airain.effets.scene.ScenePaquet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * 2.0 : le déroulé des trois scènes du sacre côté serveur : capitale impériale, capitale arcanique, consécration d'un piédestal.
 * L'effet est acquis dès le clic (rien n'est perdu si l'on quitte en route) ; la scène n'en est que la cérémonie, la même chez tous les joueurs proches.
 */
public final class SacreScenes {
	private SacreScenes() {}

	private static void son(ServerLevel sl, Vec3 p, float t, SoundEvent s, float volume, float ton) { Spectacle.plusTard(sl, Math.round(t * 20), () -> sl.playSound(null, p.x, p.y, p.z, s, SoundSource.BLOCKS, volume, ton)); }
	private static void envoyer(ServerLevel sl, int genre, Player p, Vec3 o, double portee, float cap, float force, float pente) {
		PacketDistributor.sendToPlayersNear(sl, null, o.x, o.y, o.z, portee, new ScenePaquet(genre, ScenePaquet.nouveau(), false, p.getId(), -1, 0, o.x, o.y, o.z, cap, force, pente, new int[0]));
	}
	private static float cap(Player p, Vec3 c) { double x = c.x - p.getX(), z = c.z - p.getZ(); return x * x + z * z < .04 ? p.getYRot() : (float) (Mth.atan2(-x, z) * Mth.RAD_TO_DEG); }

	/** b : le bas de l'étendard, déjà sacré ; sa nouvelle couleur attend que la plaque soit vissée. */
	static void capitale(ServerLevel sl, BlockPos b, FondationBlockEntity f, Player p, ItemStack pile, boolean arcane) {
		if (!p.getAbilities().instabuild) pile.shrink(1);
		Vec3 c = Vec3.atBottomCenterOf(b); float cap = cap(p, c); double y = p.onGround() && Math.abs(p.getY() - c.y) < 4 ? p.getY() : c.y;
		Vec3 o = new Vec3(c.x, y, c.z).subtract(Vec3.directionFromRotation(0, cap).scale(4.5)), s = c.add(0, 1, 0); int genre = arcane ? Scene.CAPITALE_ECHO : Scene.CAPITALE;
		envoyer(sl, genre, p, o, 384, cap, f.rayon(), (float) (b.getY() - y)); ChoixFinal.abriter(sl, o, genre);
		if (p instanceof ServerPlayer q) (arcane ? Geste.SACRER_ECHO : Geste.SACRER).envoyer(q);
		Spectacle.plusTard(sl, Math.round((arcane ? SceneCapitaleEcho.TF : SceneCapitale.TF) * 20), () -> { if (sl.getBlockEntity(b) instanceof FondationBlockEntity g) g.couleurs(); });
		if (arcane) sonsEcho(sl, s); else sonsEmpire(sl, s);
		Spectacle.plusTard(sl, Math.round((arcane ? 15.3f : 14.9f) * 20), () -> {
			p.displayClientMessage(Component.translatable(arcane ? "airain.sacre.fondation_echo" : "airain.sacre.fondation"), true); if (!(sl.getBlockEntity(b) instanceof FondationBlockEntity g)) return;
			for (int k = 0; k < 96; k++) { double a = k * Math.PI * 2 / 96; sl.sendParticles(ParticleTypes.END_ROD, c.x + Math.cos(a) * g.rayon(), c.y + 1.2, c.z + Math.sin(a) * g.rayon(), 1, 0, .2, 0, 0); } });
	}
	private static void sonsEmpire(ServerLevel l, Vec3 s) {
		son(l, s, .3f, SoundEvents.ARMOR_EQUIP_NETHERITE.value(), 1.5f, .8f); for (int i = 0; i < 5; i++) son(l, s, .95f + i * .08f, SoundEvents.IRON_TRAPDOOR_CLOSE, 1.2f, .7f + i * .12f); son(l, s, SceneCapitale.TF, SoundEvents.ANVIL_USE, 1.5f, .7f); son(l, s, SceneCapitale.TF, SoundEvents.BEACON_POWER_SELECT, 2, .8f);
		// le compas descend, se plante, et trace
		son(l, s, 1.75f, SoundEvents.PISTON_EXTEND, 4, .5f); son(l, s, 2, SoundEvents.CHAIN_PLACE, 4, .5f); son(l, s, SceneCapitale.TP, SoundEvents.ANVIL_LAND, 4, .5f); son(l, s, SceneCapitale.TP, SoundEvents.GENERIC_EXPLODE.value(), 2, .7f);
		for (int i = 0; i < 20; i++) son(l, s, SceneCapitale.TC0 + i * .1f, i % 2 == 0 ? SoundEvents.UI_STONECUTTER_TAKE_RESULT : SoundEvents.COPPER_BULB_TURN_ON, 2.5f, .6f + i * .05f); son(l, s, SceneCapitale.TC1, SoundEvents.BELL_BLOCK, 4, .6f); son(l, s, SceneCapitale.TC1, SoundEvents.BEACON_ACTIVATE, 3, 1.2f);
		// un coup sourd et une cloche par quartier : la ville monte sa gamme
		int[] gamme = {-12, -8, -5, 0, 4, 7};
		for (int i = 0; i < 6; i++) { float t = SceneCapitale.quartier(i); son(l, s, t, SoundEvents.PISTON_EXTEND, 4, .5f + i * .04f); son(l, s, t + .2f, SoundEvents.NETHERITE_BLOCK_PLACE, 4, .5f); son(l, s, t + .42f, SoundEvents.ANVIL_LAND, 1.6f, .55f + i * .05f); son(l, s, t + .42f, SoundEvents.NOTE_BLOCK_BELL.value(), 4, (float) Math.pow(2, gamme[i] / 12f)); son(l, s, t + .42f, SoundEvents.GENERIC_EXPLODE.value(), 1.4f, .6f); if (i % 2 == 1) son(l, s, t + .7f, SoundEvents.FIRE_EXTINGUISH, 2, .6f); }
		for (int i = 0; i < 9; i++) son(l, s, SceneCapitale.TM + i * .08f, SoundEvents.DEEPSLATE_BRICKS_PLACE, 4, .5f + i * .05f); son(l, s, SceneCapitale.TM + .72f, SoundEvents.IRON_DOOR_CLOSE, 4, .5f);
		for (int i = 0; i < 6; i++) son(l, s, SceneCapitale.garde(i) + .3f, SoundEvents.IRON_GOLEM_REPAIR, 3, .5f + i * .03f); son(l, s, SceneCapitale.TS, SoundEvents.ANVIL_PLACE, 4, .5f); son(l, s, SceneCapitale.TS, SoundEvents.RAID_HORN.value(), 20, 1);
		son(l, s, SceneCapitale.TMA, SoundEvents.PISTON_EXTEND, 4, .6f); son(l, s, SceneCapitale.TMA + .4f, SoundEvents.PISTON_EXTEND, 4, .9f); son(l, s, SceneCapitale.TB, SoundEvents.ENDER_DRAGON_FLAP, 3, .8f); son(l, s, SceneCapitale.TB + .35f, SoundEvents.WOOL_PLACE, 4, .6f);
		son(l, s, SceneCapitale.TK - .9f, SoundEvents.BEACON_AMBIENT, 4, 1.4f); son(l, s, SceneCapitale.TK, SoundEvents.BELL_BLOCK, 5, .5f); son(l, s, SceneCapitale.TK, SoundEvents.GENERIC_EXPLODE.value(), 4, .6f); son(l, s, SceneCapitale.TK, SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 2, 1);
		for (int i = 0; i < 7; i++) son(l, s.add(Math.sin(i * 2.4 + .5) * 12, 8, Math.cos(i * 2.4 + .5) * 12), SceneCapitale.TK + .25f + i * .3f, i % 2 == 0 ? SoundEvents.FIREWORK_ROCKET_LARGE_BLAST : SoundEvents.FIREWORK_ROCKET_TWINKLE, 4, .8f + i * .05f);
		son(l, s, SceneCapitale.TO, SoundEvents.TRIDENT_THUNDER.value(), 3, .7f); for (int i = 0; i < 4; i++) son(l, s, 13.4f + i * .18f, SoundEvents.PISTON_CONTRACT, 3.5f, .8f - i * .08f); son(l, s, 14.5f, SoundEvents.BEACON_DEACTIVATE, 2, .8f);
	}
	private static void sonsEcho(ServerLevel l, Vec3 s) {
		son(l, s, .3f, SoundEvents.AMETHYST_BLOCK_CHIME, 2, .6f); son(l, s, .9f, SoundEvents.AMETHYST_BLOCK_RESONATE, 2, .8f); son(l, s, SceneCapitaleEcho.TF, SoundEvents.POINTED_DRIPSTONE_DRIP_WATER_INTO_CAULDRON, 4, .6f); son(l, s, SceneCapitaleEcho.TF, SoundEvents.SCULK_CATALYST_BLOOM, 3, .6f);
		// la cité dans l'eau : des notes étouffées, puis la lune
		son(l, s, 2, SoundEvents.AMBIENT_UNDERWATER_ENTER, 2.5f, .5f); for (int i = 0; i < 5; i++) son(l, s, 2.3f + i * .42f, SoundEvents.NOTE_BLOCK_CHIME.value(), 2.5f, .5f + i * .07f); son(l, s, SceneCapitaleEcho.TL, SoundEvents.CONDUIT_ACTIVATE, 4, .5f); son(l, s, SceneCapitaleEcho.TL, SoundEvents.BELL_RESONATE, 4, .6f);
		int[] gamme = {-12, -5, 0, 3, 7}; for (int i = 0; i < 5; i++) { son(l, s, SceneCapitaleEcho.cercle(i), SoundEvents.NOTE_BLOCK_BELL.value(), 4, (float) Math.pow(2, gamme[i] / 12f)); son(l, s, SceneCapitaleEcho.cercle(i), SoundEvents.ENCHANTMENT_TABLE_USE, 2, .6f + i * .1f); }
		for (int i = 0; i < 6; i++) son(l, s, 6.1f + i * .08f, SoundEvents.CHAIN_PLACE, 3, .6f + i * .12f);
		// le monde se retourne
		son(l, s, SceneCapitaleEcho.TR0, SoundEvents.WARDEN_SONIC_CHARGE, 3, .5f); son(l, s, SceneCapitaleEcho.TR0 + .1f, SoundEvents.PLAYER_SPLASH_HIGH_SPEED, 4, .5f); son(l, s, 7.8f, SoundEvents.ELYTRA_FLYING, .7f, .6f); son(l, s, 8.4f, SoundEvents.PLAYER_SPLASH, 4, .6f); son(l, s, SceneCapitaleEcho.TE, SoundEvents.GENERIC_EXPLODE.value(), 5, .5f); son(l, s, SceneCapitaleEcho.TE, SoundEvents.AMETHYST_CLUSTER_BREAK, 4, .5f); son(l, s, SceneCapitaleEcho.TE, SoundEvents.PLAYER_SPLASH_HIGH_SPEED, 4, .7f);
		for (int i = 0; i < 6; i++) { son(l, s, SceneCapitaleEcho.veilleur(i) + .4f, SoundEvents.BEACON_POWER_SELECT, 2, .6f + i * .08f); son(l, s, SceneCapitaleEcho.veilleur(i) + .3f, SoundEvents.SOUL_ESCAPE.value(), 4, .6f + i * .07f); }
		son(l, s, SceneCapitaleEcho.TB, SoundEvents.ENDER_DRAGON_FLAP, 3, .7f); son(l, s, 11.7f, SoundEvents.BEACON_AMBIENT, 4, 1.6f); son(l, s, SceneCapitaleEcho.TK, SoundEvents.BELL_BLOCK, 5, .8f); son(l, s, SceneCapitaleEcho.TK, SoundEvents.AMETHYST_BLOCK_RESONATE, 5, .6f); son(l, s, SceneCapitaleEcho.TK, SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 2, .8f); son(l, s, SceneCapitaleEcho.TK, SoundEvents.TRIDENT_THUNDER.value(), 3, .9f);
		son(l, s, SceneCapitaleEcho.TO + .3f, SoundEvents.POINTED_DRIPSTONE_DRIP_WATER_INTO_CAULDRON, 5, .5f); son(l, s, SceneCapitaleEcho.TO + .3f, SoundEvents.BELL_RESONATE, 5, .7f); for (int i = 0; i < 8; i++) son(l, s, 14.1f + i * .15f, SoundEvents.AMETHYST_BLOCK_CHIME, 4, .8f + i * .12f);
	}

	/** Un piédestal consacré. La rosace se fait plus petite sous un plafond bas ou devant un mur proche. */
	public static void piedestal(ServerLevel sl, BlockPos b, boolean haute, Player p, ItemStack pile) {
		if (!p.getAbilities().instabuild) pile.shrink(1);
		Vec3 c = Vec3.atBottomCenterOf(b); float cap = cap(p, c), h = 1, d = .5f, top = haute ? 1.82f : .82f; Vec3 av = Vec3.directionFromRotation(0, cap);
		for (h = haute ? 2 : 1; h < 11; h += .5f) if (plein(sl, c.add(0, h + .25, 0)) && h > 1.9f) break; for (; d < 3; d += .25f) if (plein(sl, c.add(av.x * d, 2.5, av.z * d))) break;
		float ech = Mth.clamp(Math.min((h - .3f) / (9.2f + top - 1), d / 2.8f), .35f, 1); Vec3 o = c.subtract(av.scale(SceneConsecration.Z0 * ech)), s = c.add(0, 1.5, 0);
		envoyer(sl, Scene.CONSECRATION, p, o, 128, cap, ech, top); if (p instanceof ServerPlayer q) Geste.CONSACRER.envoyer(q);
		son(sl, s, .45f, SoundEvents.TRIDENT_THROW.value(), 1, .8f); for (int i = 0; i < 5; i++) son(sl, s, .8f + i * .18f, SoundEvents.AMETHYST_BLOCK_CHIME, 1, .6f + i * .2f); son(sl, s, SceneConsecration.TC, SoundEvents.GLASS_BREAK, 1.6f, .8f); son(sl, s, SceneConsecration.TC, SoundEvents.TOTEM_USE, .5f, 1.6f);
		int[] gamme = {-5, 0, 4, 7}; for (int k = 0; k < 4; k++) { for (int i = 0; i < 4; i++) son(sl, s, SceneConsecration.TC + .15f + k * .5f + i * .11f, SoundEvents.GLASS_PLACE, 1, .8f + k * .15f + i * .05f); son(sl, s, SceneConsecration.TC + .55f + k * .5f, SoundEvents.NOTE_BLOCK_BELL.value(), 1.4f, (float) Math.pow(2, gamme[k] / 12f)); }
		son(sl, s, SceneConsecration.TL, SoundEvents.BEACON_ACTIVATE, 1.6f, 1.2f); son(sl, s, SceneConsecration.TL, SoundEvents.BELL_BLOCK, 1.6f, .9f); son(sl, s, SceneConsecration.TS, SoundEvents.ENCHANTMENT_TABLE_USE, 1.4f, 1.4f); son(sl, s, SceneConsecration.TS + .4f, SoundEvents.ENDER_DRAGON_FLAP, .8f, 1.6f);
		son(sl, s, SceneConsecration.TF, SoundEvents.BEACON_POWER_SELECT, 1.6f, 1.2f); son(sl, s, SceneConsecration.TF, SoundEvents.SMITHING_TABLE_USE, 1.4f, .7f); son(sl, s, SceneConsecration.TF, SoundEvents.PLAYER_LEVELUP, 1, .8f);
		Spectacle.plusTard(sl, Math.round(SceneConsecration.TF * 20), () -> p.displayClientMessage(Component.translatable("airain.sacre.socle"), true));
	}
	private static boolean plein(ServerLevel l, Vec3 p) { BlockPos b = BlockPos.containing(p); return !l.getBlockState(b).getCollisionShape(l, b).isEmpty(); }
}
