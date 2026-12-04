package fr.chatmort.airain.pack;

import java.util.Map;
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
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * Portails et Grands Chantiers (étiquettes posées par les récompenses de quête), salles scellées des avant-postes,
 * distributeurs protégés, règles du monde et créatures bannies. (Autrefois airain_verrous.js et airain_sceaux.js.)
 *
 *   airain_nether / airain_end : portails ; airain_waystones, airain_gare, airain_atelier, airain_pneumatique : Grands Chantiers.
 *   En cas de souci, un administrateur pose l'étiquette à la main : /tag <joueur> add airain_nether
 */
public final class Verrous {
	private Verrous() {}

	public static void charger() {
		NeoForge.EVENT_BUS.addListener(Verrous::clic);
		NeoForge.EVENT_BUS.addListener(Verrous::tick);
		NeoForge.EVENT_BUS.addListener(Verrous::pose);
		NeoForge.EVENT_BUS.addListener(Verrous::casse);
		NeoForge.EVENT_BUS.addListener(Verrous::demarrage);
		NeoForge.EVENT_BUS.addListener(Verrous::arrivee);
	}

	static String id(Block b) { return BuiltInRegistries.BLOCK.getKey(b).toString(); }
	static String id(net.minecraft.world.item.Item i) { return BuiltInRegistries.ITEM.getKey(i).toString(); }
	static void message(Player p, String cle) { p.displayClientMessage(Component.translatable(cle).withStyle(ChatFormatting.GOLD), true); }

	// marque au-dessus de la porte -> schéma qui l'ouvre
	static final Map<Block, String> SCEAUX = Map.of(
		Blocks.WAXED_COPPER_BLOCK, "kubejs:schema_cuivre",
		Blocks.LIGHT_BLUE_GLAZED_TERRACOTTA, "kubejs:schema_ciel");
	static final String LAITON = "create:brass_block";
	// matériaux des salles : seuls ceux-là cherchent un sceau proche avant d'être cassés
	static final Set<String> MATERIAUX_SALLE = Set.of("create:industrial_iron_block", "minecraft:tuff_bricks", "minecraft:iron_door",
		"minecraft:cut_sandstone", "minecraft:stone_bricks", "minecraft:mud_bricks",
		"minecraft:waxed_copper_block", "create:brass_block", "minecraft:light_blue_glazed_terracotta",
		"minecraft:waxed_cut_copper", "create:brass_casing", "minecraft:waxed_copper_bulb", "minecraft:spruce_wall_sign",
		"create:large_cogwheel", "create:fluid_pipe", "create:weathered_iron_block", "minecraft:campfire");
	static final Set<String> BANNIS = Set.of("minecraft:villager", "minecraft:wandering_trader", "minecraft:trader_llama",
		"minecraft:zombie_villager", "minecraft:witch", "minecraft:pillager", "minecraft:vindicator", "minecraft:evoker",
		"minecraft:illusioner", "minecraft:ravager");

	static String schema(Block marque) {
		if (id(marque).equals(LAITON)) return "kubejs:schema_laiton";
		return SCEAUX.get(marque);
	}

	/** Bas de la porte scellée et schéma qui l'ouvre, ou null. */
	record Sceau(BlockPos bas, String schema) {}
	static Sceau sceau(Level l, BlockPos pos) {
		BlockState b = l.getBlockState(pos);
		if (!b.is(Blocks.IRON_DOOR)) return null;
		BlockPos haut = b.getValue(DoorBlock.HALF) == DoubleBlockHalf.UPPER ? pos : pos.above();
		String s = schema(l.getBlockState(haut.above()).getBlock());
		return s == null ? null : new Sceau(haut.below(), s);
	}

	static boolean sceauProche(Level l, BlockPos pos) {
		for (BlockPos p : BlockPos.betweenClosed(pos.offset(-4, -4, -4), pos.offset(4, 4, 4)))
			if (sceau(l, p) != null) return true;
		return false;
	}

	// ---------- clic droit : portails et portes scellées ----------
	static void clic(PlayerInteractEvent.RightClickBlock e) {
		if (e.getLevel().isClientSide) return;
		Player p = e.getEntity();
		Level l = e.getLevel();
		BlockState b = l.getBlockState(e.getPos());
		var objet = e.getItemStack();
		if (b.is(Blocks.OBSIDIAN) && (objet.is(net.minecraft.world.item.Items.FLINT_AND_STEEL) || objet.is(net.minecraft.world.item.Items.FIRE_CHARGE))
				&& !p.getTags().contains("airain_nether")) { message(p, "airain.portail.nether"); e.setCanceled(true); return; }
		if (b.is(Blocks.END_PORTAL_FRAME) && objet.is(net.minecraft.world.item.Items.ENDER_EYE) && !p.getTags().contains("airain_end")) {
			message(p, "airain.portail.end"); e.setCanceled(true); return;
		}
		if (e.getHand() != InteractionHand.MAIN_HAND || !b.is(Blocks.IRON_DOOR)) return;
		Sceau s = sceau(l, e.getPos());
		if (s == null) return;
		e.setCanceled(true);
		if (!id(p.getMainHandItem().getItem()).equals(s.schema)) {
			p.displayClientMessage(Component.translatable("airain.sceau.refus",
				Component.translatable("item.kubejs." + s.schema.substring(7))).withStyle(ChatFormatting.GOLD), true);
			return;
		}
		// 2 (clients) + 16 (pas de réaction des voisins) + 32 (pas d'objet lâché)
		l.setBlock(s.bas.above(), Blocks.AIR.defaultBlockState(), 50);
		l.setBlock(s.bas, Blocks.AIR.defaultBlockState(), 50);
		ServerLevel sl = (ServerLevel) l;
		BlockPos c = s.bas.above();
		sl.playSound(null, c, SoundEvents.VAULT_OPEN_SHUTTER, SoundSource.BLOCKS, 1f, 0.7f);
		sl.sendParticles(ParticleTypes.WAX_OFF, c.getX() + 0.5, c.getY() + 0.5, c.getZ() + 0.5, 40, 0.4, 0.8, 0.4, 0);
		p.sendSystemMessage(Component.translatable("airain.sceau.ouvert").withStyle(ChatFormatting.GREEN));
	}

	// ---------- filet de sécurité : un joueur arrivé dans une dimension fermée est renvoyé ----------
	static void tick(PlayerTickEvent.Post e) {
		if (!(e.getEntity() instanceof ServerPlayer p) || p.tickCount % 40 != 0) return;
		var dim = p.level().dimension();
		boolean ferme = (dim == Level.NETHER && !p.getTags().contains("airain_nether")) || (dim == Level.END && !p.getTags().contains("airain_end"));
		if (!ferme) return;
		ServerLevel monde = p.server.overworld();
		BlockPos spawn = monde.getSharedSpawnPos();
		p.teleportTo(monde, spawn.getX(), spawn.getY(), spawn.getZ(), p.getYRot(), p.getXRot());
		message(p, "airain.renvoi");
	}

	// ---------- blocs réservés aux Grands Chantiers ----------
	static String[] chantier(String bloc) {
		if (bloc.startsWith("waystones:")) return new String[]{"airain_waystones", "airain.chantier.waystones"};
		if (bloc.equals("create:portable_storage_interface") || bloc.equals("create:portable_fluid_interface"))
			return new String[]{"airain_gare", "airain.chantier.gare"};
		if (bloc.equals("create_enchantment_industry:blaze_enchanter") || bloc.equals("create_enchantment_industry:blaze_forger")
				|| bloc.equals("create_enchantment_industry:printer")) return new String[]{"airain_atelier", "airain.chantier.atelier"};
		if (bloc.equals("create_hypertube:hypertube_entrance")) return new String[]{"airain_pneumatique", "airain.chantier.pneumatique"};
		return null;
	}

	static void pose(BlockEvent.EntityPlaceEvent e) {
		if (!(e.getEntity() instanceof Player p) || p.level().isClientSide) return;
		String[] r = chantier(id(e.getPlacedBlock().getBlock()));
		if (r != null && !p.getTags().contains(r[0])) { message(p, r[1]); e.setCanceled(true); }
	}

	// ---------- distributeurs et salles scellées incassables en survie ----------
	static void casse(BlockEvent.BreakEvent e) {
		Player p = e.getPlayer();
		if (p == null || p.isCreative() || e.getLevel().isClientSide()) return;
		String id = id(e.getState().getBlock());
		if (id.equals("numismatics:creative_vendor")) { message(p, "airain.distributeur.protege"); e.setCanceled(true); return; }
		if (MATERIAUX_SALLE.contains(id) && e.getLevel() instanceof Level l && sceauProche(l, e.getPos())) {
			message(p, "airain.sceau.protege"); e.setCanceled(true);
		}
	}

	// ---------- règles du monde : plus de marchand ambulant, de patrouilles ni de raids ----------
	static void demarrage(ServerStartedEvent e) {
		GameRules r = e.getServer().getGameRules();
		r.getRule(GameRules.RULE_DO_TRADER_SPAWNING).set(false, e.getServer());
		r.getRule(GameRules.RULE_DO_PATROL_SPAWNING).set(false, e.getServer());
		r.getRule(GameRules.RULE_DISABLE_RAIDS).set(true, e.getServer());
	}

	// ---------- aucun humain dans le monde de l'Empire ----------
	static void arrivee(EntityJoinLevelEvent e) {
		if (e.getLevel().isClientSide()) return;
		ResourceLocation t = BuiltInRegistries.ENTITY_TYPE.getKey(e.getEntity().getType());
		if (BANNIS.contains(t.toString())) e.setCanceled(true);
	}
}
