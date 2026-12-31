package fr.chatmort.airain.plans;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import com.simibubi.create.Create;
import com.simibubi.create.content.logistics.filter.FilterItem;
import com.simibubi.create.content.logistics.filter.FilterItemStack;
import com.simibubi.create.content.trains.display.FlapDisplayBlockEntity;
import com.simibubi.create.content.trains.entity.Carriage;
import com.simibubi.create.content.trains.entity.Train;
import com.simibubi.create.content.trains.graph.EdgePointType;
import com.simibubi.create.content.trains.graph.TrackGraph;
import com.simibubi.create.content.trains.schedule.Schedule;
import com.simibubi.create.content.trains.schedule.ScheduleEntry;
import com.simibubi.create.content.trains.schedule.ScheduleRuntime;
import com.simibubi.create.content.trains.schedule.condition.ScheduledDelay;
import com.simibubi.create.content.trains.schedule.condition.TimedWaitCondition;
import com.simibubi.create.content.trains.schedule.condition.ScheduleWaitCondition;
import com.simibubi.create.content.trains.schedule.destination.DestinationInstruction;
import com.simibubi.create.content.trains.station.GlobalStation;
import com.simibubi.create.content.trains.station.StationBlockEntity;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.neoforged.neoforge.items.IItemHandler;

/**
 * Gare de triage (le chef de gare), 1.98 : la rotonde. Quand un train s'arrête à une gare de Create proche du poste
 * (24 blocs), le tableau d'aiguillage lit son chargement et l'envoie vers une gare de sortie, choisie par les fiches
 * d'aiguillage réglées en jeu : un filtre de Create (liste, attributs…) renommé à l'enclume du nom d'une gare, glissé
 * dans le tableau (9 fiches au plus). Chaque objet du train va à la première fiche qui l'accepte ; la plus grosse part
 * décide. Ce qu'aucune fiche n'accepte (ou un train vide) part vers la gare « Toutes directions » / « All directions »,
 * pour qu'aucun train ne reste bloqué. Une gare introuvable sur le réseau est sautée ; sans gare du tout, le train garde
 * son horaire.
 * Les gares de sortie sont des gares de passage : le détour est glissé dans l'horaire juste après l'arrêt actuel, avec
 * un départ immédiat, puis le train reprend son horaire depuis cette voie. Des rotondes à la suite affinent ainsi la
 * destination ; à chaque passage, l'ancien détour est remplacé. Le départ s'affiche sur le tableau d'affichage de
 * Create collé devant le cœur.
 */
public class TriageBE extends CoeurBE {
	public static final int RAYON = 24, FICHES = 9;
	static final String MARQUE = "AirainTriage";
	/** Le tableau (position du cœur) qui a posé le détour. */
	static final String PAR = "AirainTriagePar";

	static final String TOUTES = "Toutes directions", ALL = "All directions";

	private final List<BlockPos> gares = new ArrayList<>();
	private final Map<UUID, Long> traites = new HashMap<>();
	private String dernier = "";
	private final List<ItemStack> fiches = new ArrayList<>();
	private final List<String> departs = new ArrayList<>();

	public TriageBE(BlockPos pos, BlockState st) { super(Plans.BE.get(Machine.TRIAGE).get(), Machine.TRIAGE, pos, st); }

	@Override protected boolean cle(Gabarit.Case c) { return c.nom().equals("airain:" + machine.coeur()) || c.nom().equals("create:display_board"); }

	@Override
	protected void travailler(ServerLevel l, Gabarit g) {
		if (!gares.isEmpty()) travail();          // 2.0 : le tableau tourne dès qu'il surveille au moins une gare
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
		// 1.99.10 : arrivé à la gare de sortie choisie par ce même tableau : il est à destination, on ne le renvoie pas ailleurs
		// (sinon, une sortie à moins de 24 blocs du cœur le faisait tourner en rond)
		if (rt.currentEntry >= 0 && rt.currentEntry < sch.entries.size()) {
			ScheduleEntry arret = sch.entries.get(rt.currentEntry);
			if (arret.instruction != null && arret.instruction.getData().getBoolean(MARQUE)
				&& arret.instruction.getData().contains(PAR) && arret.instruction.getData().getLong(PAR) == worldPosition.asLong()) return;
		}
		Long deja = traites.get(train.id);
		if (deja != null && l.getGameTime() - deja < 200) return;
		String cible = destination(l, train, gs.name);
		if (cible == null) return;
		traites.put(train.id, l.getGameTime());

		// l'horaire du train, sans nos anciens détours, avec le nouveau juste après l'arrêt actuel
		var reg = l.registryAccess();
		List<ScheduleEntry> entrees = new ArrayList<>();
		int ici = rt.currentEntry, nouvelIci = 0;
		for (int i = 0; i < sch.entries.size(); i++) {
			ScheduleEntry e = sch.entries.get(i);
			if (e.instruction != null && e.instruction.getData().getBoolean(MARQUE)) {
				// 1.99.10 : à quai sur le détour d'une autre rotonde : on reprendra l'horaire après l'arrêt qui le précède, pas au début
				if (i == ici) nouvelIci = entrees.size() - 1;
				continue;
			}
			if (i == ici) nouvelIci = entrees.size();
			entrees.add(e.clone(reg));
		}
		DestinationInstruction d = new DestinationInstruction();
		d.getData().putString("Text", cible);
		d.getData().putBoolean(MARQUE, true);
		d.getData().putLong(PAR, worldPosition.asLong());
		ScheduledDelay attente = new ScheduledDelay();           // gare de passage : départ immédiat
		attente.getData().putInt("Value", 0);
		attente.getData().putInt("TimeUnit", TimedWaitCondition.TimeUnit.TICKS.ordinal());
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
		afficherDepart(l, train.name.getString(), cible);
		setChanged();
		for (ServerPlayer p : l.getPlayers(p -> p.distanceToSqr(worldPosition.getCenter()) < 64 * 64))
			p.displayClientMessage(Component.translatable("airain.machine.triage.aiguille", train.name, cible).withStyle(ChatFormatting.GOLD), true);
	}

	/** La gare où envoyer ce train : la plus grosse part de son chargement selon les fiches, ce qui n'en a pas allant
	 *  vers « Toutes directions » ; null si aucune gare ne convient (une gare introuvable, ou celle où il est déjà, est sautée). */
	private String destination(ServerLevel l, Train train, String ici) {
		List<FilterItemStack> filtres = new ArrayList<>();
		for (ItemStack f : fiches) filtres.add(FilterItemStack.of(f));
		Map<String, Integer> parts = new HashMap<>();          // clé : « fiche:Nom » ou « toutes »
		for (Carriage car : train.carriages) {
			if (car.storage == null) continue;
			IItemHandler inv = car.storage.getAllItems();
			if (inv == null) continue;
			for (int i = 0; i < inv.getSlots(); i++) {
				ItemStack s = inv.getStackInSlot(i);
				if (s.isEmpty()) continue;
				String cle = null;
				for (int k = 0; k < filtres.size() && cle == null; k++)
					if (filtres.get(k).test(l, s)) cle = "fiche:" + nomFiche(fiches.get(k));
				if (cle == null) cle = "toutes";
				parts.merge(cle, s.getCount(), Integer::sum);
			}
		}
		if (parts.isEmpty()) parts.put("toutes", 0);              // train vide : toutes directions
		List<Map.Entry<String, Integer>> ordre = new ArrayList<>(parts.entrySet());
		ordre.sort((a, b) -> b.getValue() - a.getValue());
		for (Map.Entry<String, Integer> e : ordre) {
			String k = e.getKey(), nom;
			if (k.startsWith("fiche:")) nom = gareNommee(train.graph, k.substring(6));
			else { nom = gareNommee(train.graph, TOUTES); if (nom == null) nom = gareNommee(train.graph, ALL); }
			if (nom != null && !nom.equalsIgnoreCase(ici)) return nom;
		}
		String nom = gareNommee(train.graph, TOUTES);              // toutes les gares des fiches manquent : toutes directions
		if (nom == null) nom = gareNommee(train.graph, ALL);
		return nom != null && !nom.equalsIgnoreCase(ici) ? nom : null;
	}

	static String nomFiche(ItemStack f) { return f.has(DataComponents.CUSTOM_NAME) ? f.getHoverName().getString().trim() : ""; }

	/** Le nom exact d'une gare qui porte ce nom (sans tenir compte des majuscules) sur le réseau du train, ou null. */
	private static String gareNommee(TrackGraph graphe, String nom) {
		if (nom.isEmpty()) return null;
		for (TrackGraph g : graphes(graphe))
			for (GlobalStation s : g.getPoints(EdgePointType.STATION))
				if (s.name != null && s.name.equalsIgnoreCase(nom)) return s.name;
		return null;
	}

	private static List<TrackGraph> graphes(TrackGraph graphe) {
		List<TrackGraph> graphes = new ArrayList<>();
		if (graphe != null) graphes.add(graphe);
		else graphes.addAll(Create.RAILWAYS.trackNetworks.values());
		return graphes;
	}

	// ------------------------------------------------------------------ tableau des départs (tableau d'affichage de Create collé au cœur)
	private void afficherDepart(ServerLevel l, String train, String cible) {
		String t = train.length() > 8 ? train.substring(0, 8) : train;
		departs.add(0, t + " > " + cible);
		while (departs.size() > 8) departs.remove(departs.size() - 1);
		BlockPos p = worldPosition.relative(getBlockState().getValue(CoeurBlock.FACING));
		if (!(l.getBlockEntity(p) instanceof FlapDisplayBlockEntity flap)) return;
		FlapDisplayBlockEntity ctrl = flap.getController();
		if (ctrl == null) return;
		int n = ctrl.getLines().size();
		for (int i = 0; i < n; i++) ctrl.applyTextManually(i, i < departs.size() ? Component.literal(departs.get(i)) : null);
	}

	// ------------------------------------------------------------------ fiches d'aiguillage
	/** Clic droit avec un filtre de Create : il devient une fiche (son nom donne la gare). */
	public void ajouterFiche(Player p, ItemStack main) {
		if (!(main.getItem() instanceof FilterItem)) return;
		String nom = nomFiche(main);
		if (nom.isEmpty()) { p.displayClientMessage(Component.translatable("airain.machine.triage.fiche_sans_nom").withStyle(ChatFormatting.RED), true); return; }
		if (fiches.size() >= FICHES) { p.displayClientMessage(Component.translatable("airain.machine.triage.fiche_pleine", FICHES).withStyle(ChatFormatting.RED), true); return; }
		fiches.add(main.copyWithCount(1));
		if (!p.getAbilities().instabuild) main.shrink(1);
		p.displayClientMessage(Component.translatable("airain.machine.triage.fiche_ajoutee", nom, fiches.size()).withStyle(ChatFormatting.GOLD), true);
		setChanged();
	}

	/** Accroupi, main nue : reprendre la dernière fiche glissée. */
	public void retirerFiche(Player p) {
		if (fiches.isEmpty()) { afficher(p); return; }
		ItemStack f = fiches.remove(fiches.size() - 1);
		p.displayClientMessage(Component.translatable("airain.machine.triage.fiche_retiree", nomFiche(f)).withStyle(ChatFormatting.GRAY), true);
		if (!p.getInventory().add(f)) p.drop(f, false);
		setChanged();
	}



	@Override
	protected void etat(List<Component> t) {
		t.add(Component.translatable("airain.machine.triage.etat", gares.size()).withStyle(ChatFormatting.GRAY));
		if (fiches.isEmpty()) t.add(Component.translatable("airain.machine.triage.sans_fiche").withStyle(ChatFormatting.GRAY));
		for (int i = 0; i < fiches.size(); i++)
			t.add(Component.translatable("airain.machine.triage.fiche", i + 1, fiches.get(i).getHoverName(), nomFiche(fiches.get(i))).withStyle(ChatFormatting.GRAY));
		if (!dernier.isEmpty()) t.add(Component.translatable("airain.machine.triage.dernier", dernier).withStyle(ChatFormatting.DARK_GRAY));
		t.add(Component.translatable("airain.machine.triage.aide").withStyle(ChatFormatting.DARK_GRAY));
	}

	@Override public List<ItemStack> contenu() { List<ItemStack> l = new ArrayList<>(); for (ItemStack f : fiches) l.add(f.copy()); return l; }

	@Override
	protected void saveAdditional(CompoundTag t, HolderLookup.Provider r) {
		super.saveAdditional(t, r);
		ListTag l = new ListTag();
		for (ItemStack f : fiches) l.add(f.save(r));
		t.put("fiches", l);
		ListTag d = new ListTag();
		for (String s : departs) d.add(net.minecraft.nbt.StringTag.valueOf(s));
		t.put("departs", d);
		t.putString("dernier", dernier);
	}
	@Override
	protected void loadAdditional(CompoundTag t, HolderLookup.Provider r) {
		super.loadAdditional(t, r);
		fiches.clear();
		ListTag l = t.getList("fiches", Tag.TAG_COMPOUND);
		for (int i = 0; i < l.size(); i++) ItemStack.parse(r, l.getCompound(i)).ifPresent(fiches::add);
		departs.clear();
		ListTag d = t.getList("departs", Tag.TAG_STRING);
		for (int i = 0; i < d.size(); i++) departs.add(d.getString(i));
		dernier = t.getString("dernier");
	}
}
