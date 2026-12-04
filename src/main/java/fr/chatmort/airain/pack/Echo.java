package fr.chatmort.airain.pack;

import java.util.List;
import java.util.Set;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

/**
 * La voie de l'Écho (autrefois airain_echo.js).
 * 1. Le Chœur des Égarés : diapason d'Écho sur le résonateur (magnétite sur ardoise renforcée) au Grand Relais : la Chimère d'Ars renforcée s'éveille.
 * 2. À sa mort, chaque joueur proche reçoit de l'Écho primordial.
 * 3. « Les machines ne sentent pas l'Écho » : les sorts font 50 % de dégâts en plus aux créatures de l'Empire.
 * Et : une étoile du Nether par joueur à la mort du Wither ; le Cœur brisé, une seule fois, à la chute du gardien du Vide.
 */
public final class Echo {
	private Echo() {}

	static final int VIE_CHOEUR = 600;
	static final int ECHO_PAR_JOUEUR = 8;
	static final Set<String> DEGATS_ECHO = Set.of("ars_nouveau:spell", "ars_nouveau:frost", "ars_nouveau:flare", "ars_nouveau:crush", "ars_nouveau:windshear");
	static final Set<String> MACHINES = Set.of("cataclysm:the_harbinger", "cataclysm:the_prowler", "cataclysm:the_watcher", "cataclysm:netherite_monstrosity",
		"cataclysm:ender_golem", "cataclysm:ender_guardian", "mowziesmobs:ferrous_wroughtnaut",
		"minecraft:skeleton", "minecraft:stray", "minecraft:wither_skeleton", "minecraft:creeper", "minecraft:spider", "minecraft:cave_spider");

	public static void charger() {
		NeoForge.EVENT_BUS.addListener(Echo::diapason);
		NeoForge.EVENT_BUS.addListener(Echo::mort);
		NeoForge.EVENT_BUS.addListener(Echo::degats);
	}

	static boolean machine(Entity e) {
		String t = BuiltInRegistries.ENTITY_TYPE.getKey(e.getType()).toString();
		return MACHINES.contains(t) || t.contains("dwarven");
	}

	static ItemStack pile(String id, int n) {
		return new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse(id)), n);
	}

	static List<ServerPlayer> proches(ServerLevel l, Vec3 c, double r) {
		return l.getPlayers(p -> p.position().distanceToSqr(c) <= r * r);
	}

	static void donner(ServerPlayer p, ItemStack s) {
		if (!p.getInventory().add(s)) p.drop(s, false);
	}

	// ---------- le Chœur des Égarés ----------
	static void diapason(PlayerInteractEvent.RightClickBlock e) {
		if (e.getHand() != InteractionHand.MAIN_HAND || !(e.getLevel() instanceof ServerLevel l)) return;
		Player p = e.getEntity();
		BlockPos pos = e.getPos();
		if (!l.getBlockState(pos).is(Blocks.LODESTONE) || !Verrous.id(p.getMainHandItem().getItem()).equals("kubejs:diapason_echo")) return;
		if (!l.getBlockState(pos.below()).is(Blocks.REINFORCED_DEEPSLATE)) {
			p.displayClientMessage(Component.translatable("airain.boss.pas_ici").withStyle(ChatFormatting.LIGHT_PURPLE), true);
			e.setCanceled(true); return;
		}
		Vec3 c = new Vec3(pos.getX() + 0.5, pos.getY() + 2, pos.getZ() + 0.5);
		// le Cœur éteint est posé sur le résonateur : le diapason sert au choix final (ChoixFinal), pas au boss
		if (!l.getEntities((Entity) null, new AABB(c, c).inflate(3), x -> x.getTags().contains("airain_coeur_pose")).isEmpty()) return;
		e.setCanceled(true);
		// un seul Chœur à la fois autour du résonateur
		if (!l.getEntities((Entity) null, new AABB(c, c).inflate(96), x -> x.getTags().contains("airain_choeur") && x.isAlive()).isEmpty()) {
			p.displayClientMessage(Component.translatable("airain.boss.deja").withStyle(ChatFormatting.LIGHT_PURPLE), true); return;
		}
		EntityType<?> type = BuiltInRegistries.ENTITY_TYPE.get(ResourceLocation.parse("ars_nouveau:wilden_boss"));
		Entity b = type.create(l);
		if (!(b instanceof Mob m)) return;
		if (!p.isCreative()) p.getMainHandItem().shrink(1);
		m.moveTo(c.x, c.y, c.z, l.random.nextFloat() * 360f, 0f);
		m.addTag("airain_choeur");
		m.setPersistenceRequired();
		m.setCustomName(Component.translatable("airain.boss.choeur").withStyle(ChatFormatting.LIGHT_PURPLE));
		var vie = m.getAttribute(Attributes.MAX_HEALTH);
		if (vie != null) vie.setBaseValue(VIE_CHOEUR);
		m.setHealth(VIE_CHOEUR);
		l.addFreshEntity(m);
		l.playSound(null, c.x, c.y, c.z, SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.HOSTILE, 4f, 0.5f);
		l.sendParticles(ParticleTypes.SOUL, c.x, c.y, c.z, 300, 4, 3, 4, 0.02);
		for (ServerPlayer q : proches(l, c, 64))
			q.sendSystemMessage(Component.translatable("airain.boss.reveil").withStyle(ChatFormatting.LIGHT_PURPLE, ChatFormatting.ITALIC));
	}

	// ---------- morts : Chœur, Wither, gardien du Vide ----------
	static void mort(LivingDeathEvent e) {
		LivingEntity x = e.getEntity();
		if (!(x.level() instanceof ServerLevel l)) return;
		Vec3 c = x.position();
		if (x.getTags().contains("airain_choeur")) {
			for (ServerPlayer q : proches(l, c, 64)) {
				donner(q, pile("kubejs:echo_primordial", ECHO_PAR_JOUEUR));
				q.sendSystemMessage(Component.translatable("airain.boss.libere").withStyle(ChatFormatting.LIGHT_PURPLE, ChatFormatting.ITALIC));
			}
			l.sendParticles(ParticleTypes.SOUL, c.x, c.y + 1, c.z, 500, 5, 4, 5, 0.05);
			l.playSound(null, c.x, c.y, c.z, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.HOSTILE, 4f, 0.6f);
			return;
		}
		String t = BuiltInRegistries.ENTITY_TYPE.getKey(x.getType()).toString();
		if (t.equals("minecraft:wither")) {
			// une étoile par joueur à 64 blocs, au moins une au sol s'il n'y a personne
			var ps = proches(l, c, 64);
			for (ServerPlayer q : ps) donner(q, new ItemStack(Items.NETHER_STAR));
			if (ps.isEmpty()) l.addFreshEntity(new ItemEntity(l, c.x, c.y + 1, c.z, new ItemStack(Items.NETHER_STAR)));
		} else if (t.equals("cataclysm:ender_guardian")) {
			// le premier Cœur, volé par Morgana : il n'en existe qu'un
			var d = DonneesPack.tag(l.getServer());
			if (d.getBoolean("airain_coeur_brise")) return;
			d.putBoolean("airain_coeur_brise", true);
			DonneesPack.modifie(l.getServer());
			ItemEntity it = new ItemEntity(l, c.x, c.y + 0.5, c.z, pile("kubejs:coeur_brise", 1));
			it.setInvulnerable(true);
			it.setGlowingTag(true);
			it.setUnlimitedLifetime();
			l.addFreshEntity(it);
			l.playSound(null, c.x, c.y, c.z, SoundEvents.ANVIL_LAND, SoundSource.HOSTILE, 1f, 0.5f);
		}
	}

	// ---------- « Les machines ne sentent pas l'Écho » ----------
	static void degats(LivingIncomingDamageEvent e) {
		if (!machine(e.getEntity())) return;
		var cle = e.getSource().typeHolder().unwrapKey();
		if (cle.isPresent() && DEGATS_ECHO.contains(cle.get().location().toString())) e.setAmount(e.getAmount() * 1.5f);
	}
}
