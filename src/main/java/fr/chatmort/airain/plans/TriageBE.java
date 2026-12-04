package fr.chatmort.airain.plans;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import com.simibubi.create.Create;
import com.simibubi.create.content.trains.entity.Carriage;
import com.simibubi.create.content.trains.entity.Train;
import com.simibubi.create.content.trains.graph.EdgePointType;
import com.simibubi.create.content.trains.graph.TrackGraph;
import com.simibubi.create.content.trains.schedule.Schedule;
import com.simibubi.create.content.trains.schedule.ScheduleEntry;
import com.simibubi.create.content.trains.schedule.ScheduleRuntime;
import com.simibubi.create.content.trains.schedule.condition.IdleCargoCondition;
import com.simibubi.create.content.trains.schedule.condition.ScheduleWaitCondition;
import com.simibubi.create.content.trains.schedule.destination.DestinationInstruction;
import com.simibubi.create.content.trains.station.GlobalStation;
import com.simibubi.create.content.trains.station.StationBlockEntity;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.neoforged.neoforge.items.IItemHandler;

/**
 * Gare de triage (le chef de gare) : quand un train s'arrête à une gare de Create proche du poste (24 blocs),
 * le tableau d'aiguillage lit son chargement et l'envoie à la gare qui porte le nom de sa cargaison dominante :
 * « Minerai » / « Ore », « Bois » / « Wood », « Pierre » / « Stone », « Vivres » / « Food », sinon « Divers » / « Misc ».
 * Le détour est glissé dans l'horaire du train juste après la gare de triage (il attend d'être déchargé, puis reprend
 * son horaire) ; au passage suivant, l'ancien détour est remplacé. Un train sans horaire, vide, ou dont la gare
 * de cargaison n'existe pas, n'est pas touché.
 */
public class TriageBE extends CoeurBE {
	public static final int RAYON = 24;
	static final String MARQUE = "AirainTriage";

	enum Cargaison {
		MINERAI("Minerai", "Ore"), BOIS("Bois", "Wood"), PIERRE("Pierre", "Stone"), VIVRES("Vivres", "Food"), DIVERS("Divers", "Misc");
		final String fr, en;
		Cargaison(String fr, String en) { this.fr = fr; this.en = en; }
	}
	static TagKey<Item> t(String ns, String p) { return TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath(ns, p)); }
	static final TagKey<Item> ORES = t("c", "ores"), RAW = t("c", "raw_materials"), CRUSHED = t("create", "crushed_raw_materials"),
		INGOTS = t("c", "ingots"), STONES = t("c", "stones"), COBBLE = t("c", "cobblestones"), GRAVEL = t("c", "gravels"),
		SANDS = t("c", "sands"), FOODS = t("c", "foods");

	private final List<BlockPos> gares = new ArrayList<>();
	private final Map<UUID, Long> traites = new HashMap<>();
	private String dernier = "";

	public TriageBE(BlockPos pos, BlockState st) { super(Plans.BE.get(Machine.TRIAGE).get(), Machine.TRIAGE, pos, st); }

	@Override protected boolean cle(Gabarit.Case c) { return c.nom().equals("airain:" + machine.coeur()); }

	@Override
	protected void travailler(ServerLevel l, Gabarit g) {
		if (l.getGameTime() % 200 == 0 || (gares.isEmpty() && l.getGameTime() % 40 == 0)) chercherGares(l);
		if (l.getGameTime() % 20 != 0) return;
		for (BlockPos p : gares) {
			if (!(l.getBlockEntity(p) instanceof StationBlockEntity sbe)) continue;
			try { aiguiller(l, sbe); }
			catch (Exception e) { org.slf4j.LoggerFactory.getLogger("airain").warn("Gare de triage : " + e); }
		}
	}

	private void chercherGares(ServerLevel l) {
		gares.clear();
		int c0 = (worldPosition.getX() - RAYON) >> 4, c1 = (worldPosition.getX() + RAYON) >> 4;
		int d0 = (worldPosition.getZ() - RAYON) >> 4, d1 = (worldPosition.getZ() + RAYON) >> 4;
		for (int cx = c0; cx <= c1; cx++)
			for (int cz = d0; cz <= d1; cz++) {
				if (!l.hasChunk(cx, cz)) continue;
				LevelChunk ch = l.getChunk(cx, cz);
				for (BlockEntity be : ch.getBlockEntities().values())
					if (be instanceof StationBlockEntity && be.getBlockPos().distSqr(worldPosition) <= RAYON * RAYON) gares.add(be.getBlockPos());
			}
	}

	private void aiguiller(ServerLevel l, StationBlockEntity sbe) {
		GlobalStation gs = sbe.getStation();
		if (gs == null) return;
		Train train = gs.getPresentTrain();
		if (train == null || train.runtime == null) return;
		ScheduleRuntime rt = train.runtime;
		Schedule sch = rt.getSchedule();
		if (sch == null || rt.paused || rt.state != ScheduleRuntime.State.POST_TRANSIT) return;
		Long deja = traites.get(train.id);
		if (deja != null && l.getGameTime() - deja < 200) return;
		Cargaison c = cargaison(train);
		if (c == null) return;
		String cible = gare(train.graph, c);
		if (cible == null || cible.equalsIgnoreCase(gs.name)) return;
		traites.put(train.id, l.getGameTime());

		// l'horaire du train, sans nos anciens détours, avec le nouveau juste après l'arrêt actuel
		var reg = l.registryAccess();
		List<ScheduleEntry> entrees = new ArrayList<>();
		int ici = rt.currentEntry, nouvelIci = 0;
		for (int i = 0; i < sch.entries.size(); i++) {
			ScheduleEntry e = sch.entries.get(i);
			if (e.instruction != null && e.instruction.getData().getBoolean(MARQUE)) continue;
			if (i == ici) nouvelIci = entrees.size();
			entrees.add(e.clone(reg));
		}
		DestinationInstruction d = new DestinationInstruction();
		d.getData().putString("Text", cible);
		d.getData().putBoolean(MARQUE, true);
		IdleCargoCondition attente = new IdleCargoCondition();
		attente.getData().putInt("Value", 5);
		List<List<ScheduleWaitCondition>> conditions = new ArrayList<>();
		List<ScheduleWaitCondition> une = new ArrayList<>();
		une.add(attente);
		conditions.add(une);
		ScheduleEntry detour = new ScheduleEntry();
		detour.instruction = d;
		detour.conditions = conditions;
		entrees.add(nouvelIci + 1, detour);
		Schedule neuf = new Schedule(entrees, sch.cyclic, nouvelIci + 1);
		rt.setSchedule(neuf, rt.isAutoSchedule);

		dernier = train.name.getString() + " → " + cible;
		setChanged();
		for (ServerPlayer p : l.getPlayers(p -> p.distanceToSqr(worldPosition.getCenter()) < 64 * 64))
			p.displayClientMessage(Component.translatable("airain.machine.triage.aiguille", train.name, cible).withStyle(ChatFormatting.GOLD), true);
	}

	/** La cargaison dominante du train, ou null s'il est vide. */
	private static Cargaison cargaison(Train train) {
		int[] n = new int[Cargaison.values().length];
		int total = 0;
		for (Carriage car : train.carriages) {
			if (car.storage == null) continue;
			IItemHandler inv = car.storage.getAllItems();
			if (inv == null) continue;
			for (int i = 0; i < inv.getSlots(); i++) {
				ItemStack s = inv.getStackInSlot(i);
				if (s.isEmpty()) continue;
				n[sorte(s).ordinal()] += s.getCount();
				total += s.getCount();
			}
		}
		if (total == 0) return null;
		int m = 0;
		for (int i = 1; i < n.length; i++) if (n[i] > n[m]) m = i;
		return Cargaison.values()[m];
	}

	private static Cargaison sorte(ItemStack s) {
		if (s.is(ORES) || s.is(RAW) || s.is(CRUSHED) || s.is(ItemTags.COALS)) return Cargaison.MINERAI;
		if (s.is(ItemTags.LOGS) || s.is(ItemTags.PLANKS)) return Cargaison.BOIS;
		if (s.is(STONES) || s.is(COBBLE) || s.is(GRAVEL) || s.is(SANDS)) return Cargaison.PIERRE;
		if (s.is(FOODS)) return Cargaison.VIVRES;
		return Cargaison.DIVERS;
	}

	/** Le nom exact de la gare de cette cargaison sur le réseau du train (en français ou en anglais), ou null. */
	private static String gare(TrackGraph graphe, Cargaison c) {
		List<TrackGraph> graphes = new ArrayList<>();
		if (graphe != null) graphes.add(graphe);
		else graphes.addAll(Create.RAILWAYS.trackNetworks.values());
		for (TrackGraph g : graphes)
			for (GlobalStation s : g.getPoints(EdgePointType.STATION))
				if (s.name != null && (s.name.equalsIgnoreCase(c.fr) || s.name.equalsIgnoreCase(c.en))) return s.name;
		return null;
	}

	@Override
	protected void etat(List<Component> t) {
		t.add(Component.translatable("airain.machine.triage.etat", gares.size()).withStyle(ChatFormatting.GRAY));
		if (!dernier.isEmpty()) t.add(Component.translatable("airain.machine.triage.dernier", dernier).withStyle(ChatFormatting.DARK_GRAY));
		t.add(Component.translatable("airain.machine.triage.aide").withStyle(ChatFormatting.DARK_GRAY));
	}

	@Override public List<ItemStack> contenu() { return List.of(); }
}
