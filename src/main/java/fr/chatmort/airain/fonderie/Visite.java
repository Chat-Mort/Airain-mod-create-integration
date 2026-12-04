package fr.chatmort.airain.fonderie;

import java.util.Optional;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.datafixers.util.Pair;

import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureStart;

/**
 * 1.86 : la tournée d'inspection. « /airain visite » liste toutes les structures du pack (cliquables) ;
 * « /airain visite <nom> » téléporte au-dessus de la plus proche ; « /airain visite suivante » enchaîne dans l'ordre de la liste.
 * Pour tester dans un monde neuf, en créatif ; la recherche peut prendre quelques secondes pour les giga-structures.
 */
public final class Visite {
	private Visite() {}

	/** Ordre de la tournée : avant-postes et cités, stations et épaves, ruines, réfractaires et fronts, giga-structures, Nether. */
	static final String[] LISTE = {
		"avant_poste_tempere", "avant_poste_desert", "avant_poste_froid", "avant_poste_savane",
		"cite_mecanique", "cite_mecanique_desert", "cite_mecanique_froid", "cite_mecanique_savane",
		"station_observation", "station_capsules", "dirigeable", "relais_brise", "grand_relais",
		"ruine_atelier", "ruine_atelier_desert", "ruine_atelier_froid", "ruine_atelier_savane",
		"ruine_atelier_grand", "ruine_atelier_grand_desert", "ruine_atelier_grand_froid", "ruine_atelier_grand_savane",
		"ruine_reservoir", "ruine_reservoir_desert", "ruine_reservoir_froid", "ruine_reservoir_savane",
		"ruine_conduite", "ruine_conduite_desert", "ruine_conduite_froid", "ruine_conduite_savane",
		"avant_poste_refractaire", "sanctuaire_refractaire", "cache_refractaire", "champ_bataille",
		"rouage_geant", "roue_relevee", "titan_foudroye", "dirigeable_echoue", "foreuse_abyssale", "viaduc_ferroviaire",
		"abri_nether"};
	static final String CLE = "airain_visite";

	public static LiteralArgumentBuilder<CommandSourceStack> commande() {
		return Commands.literal("visite")
			.executes(c -> liste(c.getSource()))
			.then(Commands.literal("suivante").executes(c -> {
				ServerPlayer p = c.getSource().getPlayerOrException();
				int i = Math.floorMod(p.getPersistentData().getInt(CLE), LISTE.length);
				return aller(c.getSource(), p, i);
			}))
			.then(Commands.argument("structure", StringArgumentType.word())
				.suggests((c, b) -> { for (String s : LISTE) b.suggest(s); return b.buildFuture(); })
				.executes(c -> {
					String n = StringArgumentType.getString(c, "structure");
					for (int i = 0; i < LISTE.length; i++) if (LISTE[i].equals(n)) return aller(c.getSource(), c.getSource().getPlayerOrException(), i);
					c.getSource().sendFailure(Component.literal("Structure inconnue : " + n));
					return 0;
				}));
	}

	static int liste(CommandSourceStack src) {
		MutableComponent m = Component.literal("Tournée d'inspection (" + LISTE.length + " structures, clic pour y aller) :").withStyle(ChatFormatting.GOLD);
		for (int i = 0; i < LISTE.length; i++) {
			String n = LISTE[i];
			m.append(Component.literal(i == 0 ? "\n" : " · "));
			m.append(Component.literal(n).withStyle(s -> s.withColor(ChatFormatting.AQUA)
				.withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, "/airain visite " + n))
				.withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, Component.literal("Aller à la plus proche")))));
		}
		m.append(Component.literal("\n/airain visite suivante : la suivante dans l'ordre").withStyle(ChatFormatting.GRAY));
		src.sendSuccess(() -> m, false);
		return 1;
	}

	static int aller(CommandSourceStack src, ServerPlayer p, int i) {
		String nom = LISTE[i];
		boolean nether = nom.equals("abri_nether");
		ServerLevel lvl = src.getServer().getLevel(nether ? Level.NETHER : Level.OVERWORLD);
		Registry<Structure> reg = src.getServer().registryAccess().registryOrThrow(Registries.STRUCTURE);
		Optional<Holder.Reference<Structure>> h = reg.getHolder(ResourceKey.create(Registries.STRUCTURE, ResourceLocation.fromNamespaceAndPath("kubejs", nom)));
		if (lvl == null || h.isEmpty()) { src.sendFailure(Component.literal("Structure absente du pack : " + nom)); return 0; }
		BlockPos depart = p.level() == lvl ? p.blockPosition() : nether ? new BlockPos(p.getBlockX() / 8, 64, p.getBlockZ() / 8) : new BlockPos(p.getBlockX() * 8, 64, p.getBlockZ() * 8);
		Pair<BlockPos, Holder<Structure>> r = lvl.getChunkSource().getGenerator().findNearestMapStructure(lvl, HolderSet.direct(h.get()), depart, 100, false);
		if (r == null) { src.sendFailure(Component.literal("Aucune " + nom + " trouvée à moins de 1600 blocs : avancez un peu et réessayez.")); return 0; }
		BlockPos b = r.getFirst();
		lvl.getChunk(b.getX() >> 4, b.getZ() >> 4);                       // génère le chunk de départ
		StructureStart st = lvl.structureManager().getStructureWithPieceAt(b, h.get().value());
		if (!st.isValid()) st = lvl.structureManager().getStartForStructure(net.minecraft.core.SectionPos.of(b), h.get().value(), lvl.getChunk(b.getX() >> 4, b.getZ() >> 4));
		int x = b.getX(), z = b.getZ(), y;
		if (st != null && st.isValid()) {
			BoundingBox bb = st.getBoundingBox();
			x = bb.getCenter().getX(); z = bb.getCenter().getZ();
			lvl.getChunk(x >> 4, z >> 4);
		}
		if (nether) {
			// une poche d'air au-dessus d'un sol, en montant depuis le bas de la structure
			int y0 = st != null && st.isValid() ? st.getBoundingBox().minY() : 32;
			y = y0 + 1;
			for (int yy = Math.max(lvl.getMinBuildHeight() + 1, y0 - 4); yy < 120; yy++) {
				BlockPos q = new BlockPos(x, yy, z);
				if (lvl.getBlockState(q).isAir() && lvl.getBlockState(q.above()).isAir() && !lvl.getBlockState(q.below()).isAir()) { y = yy; break; }
			}
		} else y = lvl.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z) + 2;
		p.teleportTo(lvl, x + .5, y, z + .5, p.getYRot(), 30f);
		p.getPersistentData().putInt(CLE, i + 1);
		final int fx = x, fy = y, fz = z;
		src.sendSuccess(() -> Component.literal("Visite " + (i + 1) + "/" + LISTE.length + " : " + nom + " (" + fx + ", " + fy + ", " + fz + ")")
			.withStyle(ChatFormatting.GOLD), false);
		return 1;
	}
}
