package fr.chatmort.airain.pack;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * Sons d'ambiance des structures (autrefois airain_ambiance.js).
 * Toutes les secondes, chaque joueur a une petite chance (au plus un son toutes les 25 s) d'entendre un son du lieu :
 * vapeur, rouages et tôle chez l'Empire ; murmures aux relais ; feu et toile chez les Réfractaires.
 * Les lieux sont des prédicats de données : kubejs:ambiance/<lieu>.
 */
public final class Ambiance {
	private Ambiance() {}

	record Son(String id, float volume, float min, float max) {}
	record Lieu(String nom, double chance, Son[] sons) {}

	// le premier lieu reconnu l'emporte
	static final Lieu[] LIEUX = {
		new Lieu("echo", 0.05, new Son[]{
			new Son("block.sculk.spread", 0.5f, 0.6f, 0.9f), new Son("block.amethyst_block.chime", 0.6f, 0.5f, 0.8f),
			new Son("particle.soul_escape", 0.8f, 0.5f, 0.9f), new Son("ambient.soul_sand_valley.additions", 0.4f, 0.8f, 1.0f),
			new Son("block.respawn_anchor.ambient", 0.35f, 0.6f, 0.8f), new Son("entity.allay.ambient_without_item", 0.15f, 0.4f, 0.5f)}),
		new Lieu("refractaires", 0.05, new Son[]{
			new Son("block.campfire.crackle", 0.7f, 0.8f, 1.1f), new Son("entity.phantom.flap", 0.25f, 0.6f, 0.8f),
			new Son("block.wool.step", 0.4f, 0.6f, 0.8f), new Son("block.barrel.open", 0.25f, 0.8f, 1.0f),
			new Son("block.ladder.step", 0.3f, 0.7f, 0.9f)}),
		new Lieu("empire", 0.05, new Son[]{
			new Son("block.lava.extinguish", 0.25f, 0.6f, 0.9f), new Son("block.fire.extinguish", 0.2f, 0.5f, 0.7f),
			new Son("block.grindstone.use", 0.18f, 0.4f, 0.6f), new Son("block.chain.step", 0.5f, 0.5f, 0.8f),
			new Son("block.iron_trapdoor.close", 0.3f, 0.5f, 0.7f), new Son("block.copper_door.close", 0.25f, 0.6f, 0.8f),
			new Son("block.piston.contract", 0.2f, 0.5f, 0.6f), new Son("block.copper_bulb.turn_on", 0.3f, 0.5f, 0.7f),
			new Son("entity.iron_golem.step", 0.4f, 0.5f, 0.6f)})
	};
	static final int ATTENTE = 25 * 20;
	static final Map<UUID, Integer> DERNIER = new HashMap<>();

	public static void charger() {
		NeoForge.EVENT_BUS.addListener(Ambiance::tick);
	}

	/** Le joueur est-il dans le lieu décrit par le prédicat de données ? */
	public static boolean dans(ServerPlayer p, String predicat) {
		var cle = ResourceKey.create(Registries.PREDICATE, ResourceLocation.parse(predicat));
		Optional<? extends net.minecraft.core.Holder<LootItemCondition>> h = p.server.reloadableRegistries().lookup().lookupOrThrow(Registries.PREDICATE).get(cle);
		if (h.isEmpty()) return false;
		LootItemCondition c = h.get().value();
		LootParams params = new LootParams.Builder(p.serverLevel()).withParameter(LootContextParams.ORIGIN, p.position())
			.withOptionalParameter(LootContextParams.THIS_ENTITY, p).create(LootContextParamSets.COMMAND);
		LootContext ctx = new LootContext.Builder(params).create(Optional.empty());
		ctx.pushVisitedElement(LootContext.createVisitedEntry(c));
		return c.test(ctx);
	}

	static void tick(ServerTickEvent.Post e) {
		MinecraftServer s = e.getServer();
		int t = s.getTickCount();
		if (t % 20 != 7) return;
		for (ServerPlayer p : s.getPlayerList().getPlayers()) {
			if (p.isSpectator()) continue;
			Integer d = DERNIER.get(p.getUUID());
			if (d != null && t - d < ATTENTE) continue;
			var r = p.getRandom();
			for (Lieu lieu : LIEUX) {
				if (r.nextDouble() >= lieu.chance) continue;
				if (!dans(p, "kubejs:ambiance/" + lieu.nom)) continue;
				Son son = lieu.sons[r.nextInt(lieu.sons.length)];
				var ev = BuiltInRegistries.SOUND_EVENT.getHolder(ResourceLocation.withDefaultNamespace(son.id));
				if (ev.isEmpty()) break;
				// le son vient de quelques blocs autour, jamais sur le joueur
				double a = r.nextDouble() * 2 * Math.PI, dist = 5 + r.nextDouble() * 9;
				double x = p.getX() + Math.cos(a) * dist, y = p.getY() + r.nextDouble() * 4 - 1, z = p.getZ() + Math.sin(a) * dist;
				float h = son.min + r.nextFloat() * (son.max - son.min);
				p.connection.send(new ClientboundSoundPacket(ev.get(), SoundSource.AMBIENT, x, y, z, son.volume, h, r.nextLong()));
				DERNIER.put(p.getUUID(), t);
				break;
			}
		}
	}
}
