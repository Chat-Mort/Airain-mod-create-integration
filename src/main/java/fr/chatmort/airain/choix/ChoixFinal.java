package fr.chatmort.airain.choix;

import java.util.List;

import fr.chatmort.airain.effets.Geste;
import fr.chatmort.airain.effets.Spectacle;
import fr.chatmort.airain.effets.scene.Scene;
import fr.chatmort.airain.effets.scene.SceneLiberer;
import fr.chatmort.airain.effets.scene.ScenePaquet;
import fr.chatmort.airain.effets.scene.SceneRallumer;
import fr.chatmort.airain.gardien.Fin;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * Le choix final, dans le monde :
 * - à la mort de l'Empereur, sa machine reste là, éteinte, et le Cœur d'Airain s'éteint (dès qu'un joueur le porte) ;
 * - fin Empire : poser le Cœur éteint dans la machine, puis l'allumer avec un cœur du Gardien des enfers ;
 * - fin Écho : poser le Cœur éteint sur le résonateur d'un Grand Relais (magnétite sur ardoise renforcée),
 *   puis frapper avec le diapason d'Ada, un Écho primordial sur soi.
 * Le choix vaut pour tout le monde et ne se fait qu'une fois (voir {@link Fin}).
 */
public final class ChoixFinal {
	private ChoixFinal() {}

	static final ResourceLocation COEUR = id("kubejs", "coeur_d_airain"), ETEINT = id("kubejs", "coeur_eteint"),
		DIAPASON = id("kubejs", "diapason_echo"), ECHO = id("kubejs", "echo_primordial"), EMPEREUR = id("cataclysm", "the_harbinger");
	/** Marque de l'affichage du Cœur posé sur un résonateur. */
	static final String POSE = "airain_coeur_pose";

	private static ResourceLocation id(String ns, String p) { return ResourceLocation.fromNamespaceAndPath(ns, p); }
	private static boolean est(ItemStack s, ResourceLocation r) { return !s.isEmpty() && BuiltInRegistries.ITEM.getKey(s.getItem()).equals(r); }
	/** Le Cœur, éteint ou non (l'ancien Cœur se change de toute façon en Cœur éteint en le portant). */
	static boolean coeur(ItemStack s) { return est(s, ETEINT) || est(s, COEUR); }
	static ItemStack coeurEteint() { return new ItemStack(BuiltInRegistries.ITEM.get(ETEINT)); }

	// ---------------------------------------------------------------- l'Empereur tombe
	public static void mort(LivingDeathEvent e) {
		if (!(e.getEntity().level() instanceof ServerLevel sl) || !BuiltInRegistries.ENTITY_TYPE.getKey(e.getEntity().getType()).equals(EMPEREUR)) return;
		Fin.de(sl.getServer()).empereurTombe();
		// la machine se pose au sol, sous l'endroit où il est tombé, tournée vers le joueur le plus proche
		BlockPos p = e.getEntity().blockPosition();
		for (int k = 0; k < 40 && p.getY() > sl.getMinBuildHeight() && sl.getBlockState(p.below()).canBeReplaced(); k++) p = p.below();
		if (!sl.getBlockState(p).canBeReplaced() || !sl.getBlockState(p.above()).canBeReplaced()) p = p.above();
		var j = sl.getNearestPlayer(e.getEntity(), 64);
		Direction face = j == null ? Direction.NORTH : Direction.getNearest(j.getX() - p.getX(), 0, j.getZ() - p.getZ());
		sl.setBlock(p, fr.chatmort.airain.AirainMod.MACHINE_EMPEREUR.get().defaultBlockState().setValue(MachineEmpereurBlock.FACING, face), 3);
		sl.playSound(null, p, SoundEvents.IRON_GOLEM_DEATH, SoundSource.HOSTILE, 2f, 0.4f);
		for (ServerPlayer q : sl.getServer().getPlayerList().getPlayers()) {   // la voix d'Elias, dans le Cœur qui s'éteint
			q.sendSystemMessage(Component.translatable("airain.choix.elias").withStyle(ChatFormatting.AQUA, ChatFormatting.ITALIC));
			q.sendSystemMessage(Component.translatable("airain.choix.indice").withStyle(ChatFormatting.GRAY));
		}
	}

	// ---------------------------------------------------------------- toutes les 2 s : le Cœur s'éteint, les âmes tournent
	public static void tick(PlayerTickEvent.Post e) {
		if (!(e.getEntity() instanceof ServerPlayer p) || p.tickCount % 40 != 21) return;
		Fin fin = Fin.de(p.server);
		if (fin.du(p)) tenir(p, false);                                              // absent ou mort au moment du couronnement
		if (fin.empereurMort()) {
			var inv = p.getInventory();
			for (int i = 0; i < inv.getContainerSize(); i++)
				if (est(inv.getItem(i), COEUR)) { inv.setItem(i, coeurEteint()); p.displayClientMessage(Component.translatable("airain.choix.eteint").withStyle(ChatFormatting.GOLD), true); }
		}
		if (!fin.choix().isEmpty()) return;
		for (Display.ItemDisplay d : poses(p.serverLevel(), p.getBoundingBox().inflate(32)))
			p.serverLevel().sendParticles(ParticleTypes.SOUL, d.getX(), d.getY(), d.getZ(), 6, 0.6, 0.4, 0.6, 0.01);
	}

	private static List<Display.ItemDisplay> poses(ServerLevel l, AABB zone) {
		return l.getEntities(EntityType.ITEM_DISPLAY, zone, d -> d.getTags().contains(POSE));
	}

	// ---------------------------------------------------------------- le résonateur du Grand Relais
	public static void resonateur(PlayerInteractEvent.RightClickBlock e) {
		if (e.getHand() != InteractionHand.MAIN_HAND || !(e.getLevel() instanceof ServerLevel sl) || !(e.getEntity() instanceof ServerPlayer p)) return;
		BlockPos pos = e.getPos();
		if (!sl.getBlockState(pos).is(Blocks.LODESTONE) || !sl.getBlockState(pos.below()).is(Blocks.REINFORCED_DEEPSLATE)) return;
		ItemStack main = p.getMainHandItem();
		List<Display.ItemDisplay> ici = poses(sl, new AABB(pos).inflate(1, 2, 1));
		Fin fin = Fin.de(sl.getServer());
		// revue 1.68.21 : tant que l'Empereur vit, le Cœur bat encore ; on ne peut pas le poser (sinon la fin Écho se choisissait
		// avant le combat, et le Cœur d'Airain repris du résonateur revenait éteint)
		if (ici.isEmpty() && coeur(main) && fin.choix().isEmpty() && !fin.empereurMort()) {
			p.displayClientMessage(Component.translatable("airain.choix.resonateur.vivant"), true);
			annuler(e);
			return;
		}
		if (ici.isEmpty() && coeur(main) && fin.choix().isEmpty()) {                 // poser le Cœur
			if (!p.getAbilities().instabuild) main.shrink(1);
			commande(sl, pos, "summon minecraft:item_display ~0.5 ~1.9 ~0.5 {Tags:[\"" + POSE + "\"],billboard:\"vertical\",item:{id:\"" + ETEINT + "\",count:1},brightness:{sky:15,block:15}}");
			sl.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.BLOCKS, 1f, 0.5f);
			p.displayClientMessage(Component.translatable("airain.choix.resonateur.pose"), true);
			annuler(e);
		} else if (!ici.isEmpty() && main.isEmpty()) {                               // le reprendre
			ici.forEach(d -> d.discard());
			p.getInventory().placeItemBackInInventory(coeurEteint());
			annuler(e);
		} else if (!ici.isEmpty() && est(main, DIAPASON)) {                           // frapper : fin Écho
			int k = -1;
			for (int i = 0; i < p.getInventory().getContainerSize() && k < 0; i++) if (est(p.getInventory().getItem(i), ECHO)) k = i;
			if (k < 0 && !p.getAbilities().instabuild) p.displayClientMessage(Component.translatable("airain.choix.resonateur.echo"), true);
			else if (choisir(p, "echo", DIADEME)) {
				if (k >= 0 && !p.getAbilities().instabuild) p.getInventory().getItem(k).shrink(1);
				ici.forEach(d -> d.discard());
				liberer(sl, pos, p);
			}
			annuler(e);
		}
	}

	private static void annuler(PlayerInteractEvent.RightClickBlock e) {
		e.setCanceled(true);
		e.setCancellationResult(net.minecraft.world.InteractionResult.SUCCESS);
	}

	private static void commande(ServerLevel sl, BlockPos pos, String c) {
		MinecraftServer s = sl.getServer();
		s.getCommands().performPrefixedCommand(s.createCommandSourceStack().withLevel(sl).withPosition(net.minecraft.world.phys.Vec3.atLowerCornerOf(pos))
			.withSuppressedOutput().withPermission(4), c);
	}

	// ---------------------------------------------------------------- le choix
	/**
	 * Enregistre la fin tout de suite, et promet à chaque joueur connecté ses livres et sa coiffe. Ils arrivent quand la couronne (ou le diadème)
	 * touche la tête, « apres » ticks plus tard ; la promesse est sauvegardée : une déconnexion, une mort ou un arrêt du serveur n'y changent rien.
	 */
	static boolean choisir(ServerPlayer auteur, String v, int apres) {
		Fin fin = Fin.de(auteur.server);
		if (!fin.enregistrer(v)) {
			auteur.displayClientMessage(Component.translatable("airain.fin.deja", Component.translatable("airain.fin." + fin.choix())), true);
			return false;
		}
		ServerLevel sl = auteur.serverLevel();
		fin.promettre(auteur.server.getPlayerList().getPlayers(), sl.getGameTime() + apres);
		var id = auteur.getUUID();
		Spectacle.plusTard(sl, apres, () -> { for (ServerPlayer q : List.copyOf(sl.getServer().getPlayerList().getPlayers())) tenir(q, q.getUUID().equals(id)); });
		return true;
	}

	/** Donne à un joueur ce qui lui a été promis, si l'heure est venue ; celui qui a fait le choix se retrouve coiffé si sa tête est nue. */
	private static void tenir(ServerPlayer q, boolean auteur) {
		Fin fin = Fin.de(q.server);
		if (!q.isAlive() || fin.choix().isEmpty() || !fin.tenir(q)) return;
		String v = fin.choix();
		Fin.recompenser(q, v);
		for (String etape : new String[] {"airain_fin", "airain_fin_" + v})          // quêtes « Le choix final » et la fin choisie
			fr.chatmort.airain.pack.DonneesPack.etape(q, etape);
		if (!auteur || !q.getItemBySlot(EquipmentSlot.HEAD).isEmpty()) return;
		var coiffe = v.equals("empire") ? fr.chatmort.airain.AirainMod.COURONNE.get() : fr.chatmort.airain.AirainMod.DIADEME.get();
		for (int i = 0; i < q.getInventory().items.size(); i++) if (q.getInventory().items.get(i).is(coiffe)) {
			q.setItemSlot(EquipmentSlot.HEAD, q.getInventory().removeItem(i, 1));
			q.inventoryMenu.sendAllDataToRemote();                                   // sinon le joueur la voit encore dans son sac
			return;
		}
	}

	/** Une réplique, pour tout le monde, à l'instant de la scène où on l'entend. */
	private static void voix(ServerLevel sl, float t, String cle, ChatFormatting c) {
		Spectacle.plusTard(sl, Math.round(t * 20), () -> { for (ServerPlayer q : sl.getServer().getPlayerList().getPlayers()) q.sendSystemMessage(Component.translatable(cle).withStyle(c, ChatFormatting.ITALIC)); });
	}
	private static void son(ServerLevel sl, BlockPos pos, float t, SoundEvent s, float volume, float ton) {
		Spectacle.plusTard(sl, Math.round(t * 20), () -> sl.playSound(null, pos, s, SoundSource.BLOCKS, volume, ton));
	}

	/** Instants (en ticks) où la couronne et le diadème se posent. */
	static final int COURONNE = Math.round(SceneRallumer.COURONNE * 20), DIADEME = Math.round(SceneLiberer.DIADEME * 20);

	// ---------------------------------------------------------------- dans le vide, rien ne peut blesser les joueurs
	private static final java.util.Map<java.util.UUID, Long> ABRITES = new java.util.HashMap<>();
	public static void abriter(ServerLevel sl, Vec3 o, int genre) {
		long fin = sl.getServer().getTickCount() + Math.round(Scene.TOUTES[genre].duree() * 20) + 20;
		ABRITES.values().removeIf(q -> q < sl.getServer().getTickCount());
		for (ServerPlayer q : sl.players()) if (ScenePaquet.emporte(o, q.position())) { ABRITES.put(q.getUUID(), fin); q.clearFire(); }
	}
	/** Le temps d'un film (Cinema), ce joueur ne peut pas être blessé. */
	public static void abriter(ServerPlayer p, int ticks) { ABRITES.merge(p.getUUID(), (long) p.server.getTickCount() + ticks, Math::max); p.clearFire(); }
	/** Il a passé le film : il redevient vulnérable après une demi-seconde. */
	public static void rendre(ServerPlayer p) { ABRITES.computeIfPresent(p.getUUID(), (u, q) -> Math.min(q, p.server.getTickCount() + 10)); }
	public static void degats(net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent e) {
		if (ABRITES.isEmpty() || !(e.getEntity() instanceof ServerPlayer p) || e.getSource().is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY)) return;
		Long q = ABRITES.get(p.getUUID());
		if (q == null) return;
		if (p.server.getTickCount() < q) e.setCanceled(true); else ABRITES.remove(p.getUUID());
	}
	public static void oublier(net.neoforged.neoforge.event.server.ServerStoppedEvent e) { ABRITES.clear(); }

	/** Fin Empire : la machine repart. Chaque joueur dessine la scène chez lui (SceneRallumer) ; ici, les sons, la voix et le recul. */
	static void rallumer(ServerLevel sl, BlockPos pos, Direction face, ServerPlayer p) {
		ScenePaquet.fin(sl, Scene.RALLUMER, p.getId(), Vec3.atBottomCenterOf(pos), face.getOpposite().toYRot(), 0);
		abriter(sl, Vec3.atBottomCenterOf(pos), Scene.RALLUMER);
		Geste.RALLUMER.envoyer(p);
		son(sl, pos, .4f, SoundEvents.RESPAWN_ANCHOR_CHARGE, 1.5f, 1.4f);
		// le Cœur bat de plus en plus vite, et le mécanisme répond
		float[] bt = SceneRallumer.BT;
		for (int i = 0; i < bt.length; i++) {
			float ton = i < 16 ? .6f + i * .03f : .6f;
			son(sl, pos, bt[i], SoundEvents.WARDEN_HEARTBEAT, 3, ton);
			if (i > 0 && i < 16) son(sl, pos, bt[i] + .05f, i % 2 == 0 ? SoundEvents.PISTON_EXTEND : SoundEvents.PISTON_CONTRACT, 1.6f, .5f + i * .03f);
		}
		son(sl, pos, SceneRallumer.T1, SoundEvents.IRON_DOOR_OPEN, 3, .5f);
		for (int i = 0; i < 12; i++) son(sl, pos, SceneRallumer.clac(i), SoundEvents.ANVIL_LAND, .7f, .8f + i * .07f);
		son(sl, pos, SceneRallumer.T3, SoundEvents.BEACON_DEACTIVATE, 2, .5f);
		son(sl, pos, SceneRallumer.T4, SoundEvents.GENERIC_EXPLODE.value(), 5, .6f);
		son(sl, pos, SceneRallumer.T4, SoundEvents.BEACON_ACTIVATE, 5, .6f);
		son(sl, pos, SceneRallumer.T4 + .1f, SoundEvents.BELL_BLOCK, 5, .5f);
		son(sl, pos, SceneRallumer.T4 + .6f, SoundEvents.FIRECHARGE_USE, 3, .6f);
		son(sl, pos, SceneRallumer.T5 + .15f, SoundEvents.IRON_GOLEM_REPAIR, 3, .6f);
		son(sl, pos, SceneRallumer.T5 + 1.2f, SoundEvents.ARMOR_EQUIP_NETHERITE.value(), 3, .6f);
		son(sl, pos, SceneRallumer.COURONNE, SoundEvents.ARMOR_EQUIP_GOLD.value(), 3, .8f);
		son(sl, pos, SceneRallumer.COURONNE, SoundEvents.BELL_BLOCK, 3, .8f);
		son(sl, pos, SceneRallumer.T6 + 1, SoundEvents.IRON_DOOR_CLOSE, 3, .5f);
		voix(sl, SceneRallumer.T4 + 1.4f, "airain.choix.empire.1", ChatFormatting.GOLD);
		// le premier battement repousse d'un pas celui qui vient d'allumer, s'il a de quoi poser le pied derrière lui
		Spectacle.plusTard(sl, Math.round(bt[0] * 20), () -> {
			Vec3 d = p.position().subtract(Vec3.atBottomCenterOf(pos)).multiply(1, 0, 1);
			if (p.isRemoved() || !p.onGround() || p.level() != sl || d.lengthSqr() < .01 || d.lengthSqr() > 25) return;
			d = d.normalize();
			for (int k = 1; k < 3; k++) if (sl.noCollision(p, p.getBoundingBox().move(d.x * k, -1, d.z * k))) return;
			p.push(d.x * .5, .1, d.z * .5); p.hurtMarked = true;
		});
	}

	/** Fin Écho : la tour de cercles, les chaînes, la libération, Elias et Ada (SceneLiberer). */
	static void liberer(ServerLevel sl, BlockPos pos, ServerPlayer p) {
		// l'ardoise renforcée est au ras du sol dans le Grand Relais ; ailleurs, elle peut être posée dessus
		boolean enterree = !sl.getBlockState(pos.below().relative(Direction.NORTH)).getCollisionShape(sl, pos.below().north()).isEmpty() && !sl.getBlockState(pos.below().south()).getCollisionShape(sl, pos.below().south()).isEmpty();
		Vec3 o = Vec3.atBottomCenterOf(enterree ? pos : pos.below());
		Direction vers = Direction.getNearest(o.x - p.getX(), 0, o.z - p.getZ());
		ScenePaquet.fin(sl, Scene.LIBERER, p.getId(), o, vers.getAxis().isHorizontal() ? vers.toYRot() : 180, enterree ? 2.05f : 3.05f);
		abriter(sl, o, Scene.LIBERER);
		Geste.LIBERER.envoyer(p);
		son(sl, pos, SceneLiberer.N0, SoundEvents.AMETHYST_BLOCK_RESONATE, 4, .5f);
		son(sl, pos, SceneLiberer.N0, SoundEvents.BELL_RESONATE, 4, .8f);
		// neuf notes qui montent, une par cercle
		int[] gamme = {-12, -9, -5, 0, 3, 7, 12, 15, 19};
		for (int i = 0; i < 9; i++) son(sl, pos, SceneLiberer.note(i), i < 7 ? SoundEvents.NOTE_BLOCK_CHIME.value() : SoundEvents.NOTE_BLOCK_BELL.value(), 4, (float) Math.pow(2, Math.min(12, gamme[i]) / 12f));
		son(sl, pos, SceneLiberer.T1, SoundEvents.ENCHANTMENT_TABLE_USE, 3, .6f);
		son(sl, pos, SceneLiberer.T2, SoundEvents.CONDUIT_ACTIVATE, 5, .5f);
		for (int i = 0; i < 7; i++) { son(sl, pos, SceneLiberer.CH[i], SoundEvents.CHAIN_BREAK, 4, .5f + i * .08f); son(sl, pos, SceneLiberer.CH[i], SoundEvents.ANVIL_PLACE, .8f, .6f + i * .1f); }
		son(sl, pos, SceneLiberer.T4, SoundEvents.GLASS_BREAK, 5, .5f);
		son(sl, pos, SceneLiberer.T4, SoundEvents.TRIDENT_THUNDER.value(), 4, .8f);
		for (int i = 0; i < 9; i++) son(sl, pos, SceneLiberer.T4 + .2f + i * .4f, SoundEvents.SOUL_ESCAPE.value(), 4, .6f + i * .07f);
		son(sl, pos, 10.95f, SoundEvents.AMETHYST_BLOCK_CHIME, 4, .8f);
		son(sl, pos, 11.2f, SoundEvents.BEACON_AMBIENT, 4, 1.4f);
		son(sl, pos, SceneLiberer.T6, SoundEvents.BELL_BLOCK, 5, .5f);
		son(sl, pos, SceneLiberer.T6 + .1f, SoundEvents.BEACON_DEACTIVATE, 5, .7f);
		son(sl, pos, SceneLiberer.DIADEME, SoundEvents.AMETHYST_BLOCK_CHIME, 4, 1.2f);
		voix(sl, 9.1f, "airain.choix.echo.1", ChatFormatting.AQUA);
		voix(sl, 10.9f, "airain.choix.echo.2", ChatFormatting.LIGHT_PURPLE);
	}
}
