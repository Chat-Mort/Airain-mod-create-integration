package fr.chatmort.airain.armure;

import java.util.ArrayList;
import java.util.List;

import fr.chatmort.airain.effets.Geste;
import fr.chatmort.airain.effets.Spectacle;
import fr.chatmort.airain.effets.scene.Scene;
import fr.chatmort.airain.effets.scene.ScenePaquet;
import fr.chatmort.airain.effets.scene.SceneSceptreEcho;
import fr.chatmort.airain.gardien.SceptreGardiens;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Sceptre impérial (rappel et charge des gardiens) ou sceptre arcanique (onde sonique, sorts renforcés en main). */
public class SceptreItem extends Item {
	public final Lignee lignee;

	public SceptreItem(Lignee lignee, Properties p) { super(p); this.lignee = lignee; }

	@Override
	public void appendHoverText(ItemStack s, TooltipContext c, List<Component> l, TooltipFlag f) {
		l.add(Component.translatable("airain.lignee." + lignee.cle()).withStyle(ChatFormatting.DARK_RED, ChatFormatting.ITALIC));
		String k = "airain.sceptre." + lignee.cle();
		l.add(Component.translatable(k + ".l1").withStyle(ChatFormatting.GOLD));
		l.add(Component.translatable(k + ".l2").withStyle(ChatFormatting.GRAY));
	}

	@Override
	public InteractionResultHolder<ItemStack> use(Level level, Player p, InteractionHand main) {
		ItemStack s = p.getItemInHand(main);
		if (level.isClientSide) return InteractionResultHolder.success(s);
		if (!Armes.autorise(p, lignee) || p.getCooldowns().isOnCooldown(this)) return InteractionResultHolder.fail(s);
		ServerPlayer sp = (ServerPlayer) p;
		if (lignee == Lignee.EMPIRE) {
			boolean charge = p.isShiftKeyDown(); int n = charge ? SceptreGardiens.charge(sp) : SceptreGardiens.rappel(sp);
			SceptreGardiens.dire(sp, charge ? "charge" : "rappel", n); p.getCooldowns().addCooldown(this, charge ? 2400 : 200); geste(sp, main, charge ? Geste.CHARGE : Geste.RAPPEL);
		} else {                                                    // 2.0 : l'arc de lune se bande, l'onde part quand la corde claque
			ServerLevel sl = sp.serverLevel(); int delai = Math.max(2, Math.min(100, sl.getGameRules().getInt(DELAI_ONDE))), id = ScenePaquet.nouveau();
			geste(sp, main, Geste.ONDE_SCEPTRE); p.getCooldowns().addCooldown(this, 60);
			ScenePaquet.sceptre(sl, Scene.ONDE_SCEPTRE, id, false, sp.getId(), sp.position(), sp.getYRot(), delai / (SceneSceptreEcho.CRI * 20), -sp.getXRot() * Mth.DEG_TO_RAD);
			for (int i = 0; i < 4; i++) { float ton = .7f + .2f * i; Spectacle.plusTard(sl, 1 + delai * i / 4, () -> sl.playSound(null, sp.blockPosition(), SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 1.4f, ton)); }
			Spectacle.plusTard(sl, delai, () -> { if (sp.isAlive() && sp.serverLevel() == sl) onde(sp, id); });
		}
		p.swing(main, false);                                       // 2.0 : les autres joueurs voient le geste (le lanceur le voit déjà chez lui)
		return InteractionResultHolder.consume(s);
	}

	/** La pose du corps lève le bras principal : sceptre en main gauche, on garde le geste du jeu. */
	private static void geste(ServerPlayer p, InteractionHand main, Geste g) { if (main == InteractionHand.MAIN_HAND) g.envoyer(p); }

	/** Ticks entre le geste et le départ de l'onde (20 = comme l'aperçu, 5 = comme avant) : /gamerule airainOndeDelai 5 */
	private static final GameRules.Key<GameRules.IntegerValue> DELAI_ONDE = GameRules.register("airainOndeDelai", GameRules.Category.PLAYER, GameRules.IntegerValue.create(Math.round(SceneSceptreEcho.CRI * 20)));
	public static void regles() {}

	/** Onde sonique lancée droit devant : 16 blocs, 10 dégâts, traverse les armures. */
	private static void onde(ServerPlayer p, int id) {
		ServerLevel sl = p.serverLevel(); Vec3 de = p.getEyePosition(), dir = p.getLookAngle(); List<LivingEntity> l = new ArrayList<>();
		for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, new AABB(de, de.add(dir.scale(16))).inflate(1.5), e -> Armes.ennemi(p, e))) if (Armes.centre(e).subtract(de).cross(dir).length() <= 1.5) l.add(e);
		ScenePaquet.sceptre(sl, Scene.ONDE_SCEPTRE, id, true, p.getId(), p.position(), p.getYRot(), 1, -p.getXRot() * Mth.DEG_TO_RAD, l.stream().mapToInt(LivingEntity::getId).toArray());
		for (LivingEntity e : l) { e.invulnerableTime = 0; e.hurt(sl.damageSources().sonicBoom(p), 10f); }
		sl.playSound(null, p.blockPosition(), SoundEvents.WARDEN_SONIC_BOOM, SoundSource.PLAYERS, 1.4f, 1.1f); Vec3 bout = de.add(dir.scale(16));
		Spectacle.plusTard(sl, 7, () -> sl.playSound(null, bout.x, bout.y, bout.z, SoundEvents.BELL_RESONATE, SoundSource.PLAYERS, 2, 1.4f));
		Spectacle.plusTard(sl, 18, () -> sl.playSound(null, bout.x, bout.y, bout.z, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 2, .6f)); Spectacle.plusTard(sl, 33, () -> sl.playSound(null, p.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 2, 1.4f));
	}

	/** Un sort part avec le sceptre arcanique en main : les trois lentilles, puis la fleur de cristal là où il frappe. */
	public static void sort(ServerPlayer p, double portee) {
		if (!(p.getMainHandItem().getItem() instanceof SceptreItem s) || s.lignee != Lignee.ECHO || !Lignee.ECHO.autorisee(p.server)) return;
		long h = p.serverLevel().getGameTime(); var d = p.getPersistentData(); if (d.contains("airain_sort") && Math.abs(h - d.getLong("airain_sort")) < 6) return; d.putLong("airain_sort", h);
		ServerLevel sl = p.serverLevel(); Vec3 o = p.position(), de = p.getEyePosition(), dir = p.getLookAngle(), fin = de.add(dir.scale(portee)); var b = sl.clip(new ClipContext(de, fin, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p)); boolean touche = b.getType() != HitResult.Type.MISS; if (touche) fin = b.getLocation();
		var e = ProjectileUtil.getEntityHitResult(sl, p, de, fin, new AABB(de, fin).inflate(1), n -> n instanceof LivingEntity && n != p && n.isAlive() && !n.isSpectator()); if (e != null) { touche = true; fin = e.getEntity().position().add(0, .1, 0); }
		Vec3 v = fin.subtract(o.add(0, 1.45, 0)); double l = Math.max(2.5, v.length()); float cap = (float) (Mth.atan2(-v.x, v.z) * Mth.RAD_TO_DEG), pente = (float) Math.asin(Mth.clamp(v.y / Math.max(.01, v.length()), -1, 1)); Vec3 but = fin;
		ScenePaquet.sceptre(sl, Scene.SORT, ScenePaquet.nouveau(), false, p.getId(), o, cap, touche ? (float) l : 0, pente); Geste.SORT.envoyer(p);
		for (int i = 0; i < 3; i++) { float ton = 1 + .3f * i; Spectacle.plusTard(sl, 4 + 2 * i, () -> sl.playSound(null, p.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.6f, ton)); }
		if (!touche) return; int t = Math.round(SceneSceptreEcho.ECLOSION * 20); Spectacle.plusTard(sl, t, () -> { sl.playSound(null, but.x, but.y, but.z, SoundEvents.AMETHYST_CLUSTER_BREAK, SoundSource.PLAYERS, 2, .6f); sl.playSound(null, but.x, but.y, but.z, SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 2, .8f); }); Spectacle.plusTard(sl, t + 25, () -> sl.playSound(null, but.x, but.y, but.z, SoundEvents.GLASS_BREAK, SoundSource.PLAYERS, .8f, 1.4f));
	}
}
