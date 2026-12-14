package fr.chatmort.airain.plans;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import fr.chatmort.airain.fonderie.MetalAirain;
import fr.chatmort.airain.stockage.CasierBlockEntity;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;

/**
 * Forge à vapeur (Auguste Ferrand), 1.93 : le magasin d'airain.
 * La coulée entre dans le répartiteur. Deux volants, repérés par le béton posé dessous dans le schéma :
 *   bleu  = la réserve : le réservoir de Create du schéma, rempli jusqu'à la consigne, en priorité ;
 *   jaune = les moules : la forge coule les pièces tout en airain qui manquent dans les casiers réservés de l'usine
 *           (le moins rempli d'abord), au prix exact de leur recette. La presse de Create doit tourner (vapeur).
 * Chaque pièce sort sur le tapis de Create posé après la presse ; sans tapis, elle va droit au rayonnage.
 */
public class ForgeBE extends CoeurBE {
	static final int[] CONSIGNES = {0, 1000, 2000, 4000, 8000, 16000, 32000, 64000};
	static final TagKey<Fluid> AIRAIN = TagKey.create(Registries.FLUID, ResourceLocation.fromNamespaceAndPath("c", "molten_airain"));
	static final String JAUNE = "minecraft:yellow_concrete", BLEU = "minecraft:light_blue_concrete";
	/** Les pièces tout en airain et leur prix en mB (90 mB = 1 lingot), calculés sur les recettes (outils/lot39/pur.py).
	 *  Seule exception : le rouage d'airain, coulé d'une pièce pour 2 lingots (choix de Liam, 5 déc. 2026). */
	public static final Map<String, Integer> MOULES = Map.ofEntries(
		Map.entry("airain_air_duct", 68), Map.entry("airain_air_vent", 281), Map.entry("airain_bars", 34), Map.entry("airain_beam", 52),
		Map.entry("airain_block", 810), Map.entry("airain_catwalk", 131), Map.entry("airain_catwalk_gate", 158),
		Map.entry("airain_catwalk_landing", 464), Map.entry("airain_catwalk_ramp", 176), Map.entry("airain_catwalk_stairs", 197),
		Map.entry("airain_chain", 110), Map.entry("airain_chute", 68), Map.entry("airain_door", 180), Map.entry("airain_downpipe", 68),
		Map.entry("airain_gear", 180), Map.entry("airain_grate", 202), Map.entry("airain_gutter", 68), Map.entry("airain_hanger", 77),
		Map.entry("airain_ingot", 90), Map.entry("airain_knee_brace", 26), Map.entry("airain_ladder", 38), Map.entry("airain_lattice_girder", 26),
		Map.entry("airain_lift_mast", 107), Map.entry("airain_mesh_fence", 74), Map.entry("airain_nugget", 10), Map.entry("airain_pillar", 810),
		Map.entry("airain_pipe", 45), Map.entry("airain_pipe_valve", 135), Map.entry("airain_pylon", 73), Map.entry("airain_rafter", 52),
		Map.entry("airain_railing", 35), Map.entry("airain_raised_floor", 73), Map.entry("airain_sheet", 90), Map.entry("airain_slab", 405),
		Map.entry("airain_sliding_gate", 238), Map.entry("airain_stairs", 810), Map.entry("airain_support", 135), Map.entry("airain_trapdoor", 360),
		Map.entry("chiseled_airain", 202), Map.entry("cut_airain", 202), Map.entry("cut_airain_slab", 101), Map.entry("cut_airain_stairs", 202),
		Map.entry("riveted_airain", 202));
	/** Rayon de recherche des casiers autour du cœur (l'usine du plan tient dans 24 blocs). */
	static final int RAYON = 28;

	final FluidTank entree = new FluidTank(8000, s -> s.getFluid().is(AIRAIN) || s.getFluid() == MetalAirain.SOURCE.get()) {
		@Override protected void onContentsChanged() { setChanged(); }
	};
	private int consigne = 4000, minuterie, rescan;
	private String dernier = "";
	private boolean arret;
	private final List<BlockPos> casiers = new ArrayList<>();
	private final List<BlockPos> fourneaux = new ArrayList<>();
	/** Pièces parties sur le tapis et pas encore rangées : objet -> {nombre, tick du dernier départ}. */
	private final Map<String, long[]> enRoute = new HashMap<>();

	/** Vu des tuyaux : on remplit l'entrée (la réserve se soutire au réservoir de Create). */
	public final IFluidHandler acces = new IFluidHandler() {
		@Override public int getTanks() { return 1; }
		@Override public FluidStack getFluidInTank(int t) { return entree.getFluid(); }
		@Override public int getTankCapacity(int t) { return entree.getCapacity(); }
		@Override public boolean isFluidValid(int t, FluidStack s) { return entree.isFluidValid(s); }
		@Override public int fill(FluidStack s, FluidAction a) { return entree.fill(s, a); }
		@Override public FluidStack drain(FluidStack s, FluidAction a) { return FluidStack.EMPTY; }
		@Override public FluidStack drain(int n, FluidAction a) { return FluidStack.EMPTY; }
	};

	public ForgeBE(BlockPos pos, BlockState st) { super(Plans.BE.get(Machine.FORGE).get(), Machine.FORGE, pos, st); }

	@Override protected boolean cle(Gabarit.Case c) {
		return c.nom().equals("create:mechanical_press") || c.nom().equals("airain:" + machine.coeur());
	}

	/** Le volant de cette couleur est-il ouvert ? (un volant absent compte comme fermé) */
	private boolean ouverte(ServerLevel l, Gabarit g, String couleur) {
		for (BlockPos p : ou(g, c -> c.nom().equals("airain:airain_pipe_valve") && c.dessous().equals(couleur))) {
			BlockState s = l.getBlockState(p);
			return s.hasProperty(BlockStateProperties.OPEN) && s.getValue(BlockStateProperties.OPEN);
		}
		return false;
	}

	/** Le réservoir de Create de la réserve (premier bloc de réservoir du schéma). */
	private IFluidHandler reservoir(ServerLevel l, Gabarit g) {
		for (BlockPos p : ou(g, nom("create:fluid_tank"))) {
			IFluidHandler h = l.getCapability(Capabilities.FluidHandler.BLOCK, p, null);
			if (h != null) return h;
		}
		return null;
	}

	@Override
	protected void travailler(ServerLevel l, Gabarit g) {
		if (l.getGameTime() % 5 != 0) return;
		minuterie = Math.max(0, minuterie - 5);
		long t = l.getGameTime();
		enRoute.values().removeIf(v -> t - v[1] > 400);                      // au bout de 20 s, la pièce est rangée
		// 0. (1.93.3) la coulée vient toute seule des hauts-fourneaux de l'usine : pas besoin de tuyaux
		if (--rescan <= 0) { rescan = 20; chercherCasiers(l); }
		for (BlockPos p : fourneaux) {
			if (entree.getSpace() <= 0) break;
			if (!(l.getBlockEntity(p) instanceof fr.chatmort.airain.fonderie.HautFourneauBlockEntity f) || !f.forme()) continue;
			FluidStack s = f.cuve.drain(Math.min(250, entree.getSpace()), IFluidHandler.FluidAction.SIMULATE);
			if (s.isEmpty()) continue;
			int pris = entree.fill(s, IFluidHandler.FluidAction.EXECUTE);
			if (pris > 0) f.cuve.drain(pris, IFluidHandler.FluidAction.EXECUTE);
		}
		if (entree.getFluidAmount() == 0) return;
		// 1. la réserve jusqu'à sa consigne
		{                                                                   // 1.93.7 : plus de volants, la réserve passe toujours en premier
			IFluidHandler r = reservoir(l, g);
			if (r != null) {
				int dedans = 0;
				for (int i = 0; i < r.getTanks(); i++) dedans += r.getFluidInTank(i).getAmount();
				if (dedans < consigne) {
					FluidStack s = entree.drain(Math.min(500, consigne - dedans), IFluidHandler.FluidAction.SIMULATE);
					int pris = r.fill(s, IFluidHandler.FluidAction.EXECUTE);
					entree.drain(pris, IFluidHandler.FluidAction.EXECUTE);
					if (pris > 0) { travail(); return; }
				}
			}
		}
		// 2. les moules
		if (minuterie > 0) return;
		BlockPos presse = premier(g, "create:mechanical_press");
		BlockEntity pb = presse == null ? null : l.getBlockEntity(presse);
		boolean tourne = pb instanceof com.simibubi.create.content.kinetics.base.KineticBlockEntity k && k.getSpeed() != 0;
		if (arret != !tourne) { arret = !tourne; setChanged(); }
		if (arret) return;
		CasierBlockEntity cible = null; String id = null; double mieux = 1;
		for (BlockPos p : casiers) {
			if (!(l.getBlockEntity(p) instanceof CasierBlockEntity c) || !c.reserve() || c.modele().isEmpty()) continue;
			String n = BuiltInRegistries.ITEM.getKey(c.modele().getItem()).toString();
			if (!n.startsWith("airain:") || !MOULES.containsKey(n.substring(7))) continue;
			long route = enRoute.containsKey(n) ? enRoute.get(n)[0] : 0;
			double r = (double) (c.quantite() + route) / Math.max(1, c.capacite());
			if (r < mieux) { mieux = r; cible = c; id = n; }
		}
		if (cible == null) return;
		int prix = MOULES.get(id.substring(7));
		if (entree.getFluidAmount() < prix) return;
		Item objet = BuiltInRegistries.ITEM.get(ResourceLocation.parse(id));
		ItemStack piece = new ItemStack(objet);
		// sur le tapis posé juste après la presse ; sans tapis (ou tapis plein), droit au rayonnage
		boolean surTapis = false;
		BlockPos tapis = tapis(l, g);
		if (tapis != null && verser(l, tapis, piece.copy(), true).isEmpty()) { verser(l, tapis, piece.copy(), false); surTapis = true; }
		else if (!verser(l, cible.getBlockPos(), piece.copy(), true).isEmpty()) return;
		else verser(l, cible.getBlockPos(), piece.copy(), false);
		if (surTapis) { long[] v = enRoute.computeIfAbsent(id, k -> new long[2]); v[0]++; v[1] = t; }
		entree.drain(prix, IFluidHandler.FluidAction.EXECUTE);
		minuterie = Math.max(10, prix / 9);                                   // un lingot : 1/2 s ; un bloc : 4,5 s
		dernier = id;
		coup(l, presse, pb);
	}

	private BlockPos premier(Gabarit g, String n) { List<BlockPos> l = ou(g, nom(n)); return l.isEmpty() ? null : l.get(0); }

	/** Le tapis : le bloc de tapis de Create à deux cases du dépôt de la presse, au sol, à l'opposé du répartiteur. */
	private BlockPos tapis(ServerLevel l, Gabarit g) {
		BlockPos depot = premier(g, "create:depot");
		if (depot == null) return null;
		Direction d = Direction.getNearest(depot.getX() - worldPosition.getX(), 0, depot.getZ() - worldPosition.getZ());
		for (Direction e : new Direction[]{d, d.getClockWise(), d.getCounterClockWise()}) {
			BlockPos p = depot.below().relative(e, 2);
			if (BuiltInRegistries.BLOCK.getKey(l.getBlockState(p).getBlock()).toString().equals("create:belt")) return p;
		}
		return null;
	}

	/** Les casiers de l'usine (cherchés dans les chunks autour du cœur). */
	private void chercherCasiers(ServerLevel l) {
		casiers.clear(); fourneaux.clear();
		ChunkPos c = new ChunkPos(worldPosition);
		for (int dx = -2; dx <= 2; dx++)
			for (int dz = -2; dz <= 2; dz++) {
				if (!l.hasChunk(c.x + dx, c.z + dz)) continue;
				for (BlockEntity be : l.getChunk(c.x + dx, c.z + dz).getBlockEntities().values())
					if (!be.getBlockPos().closerThan(worldPosition, RAYON)) continue;
					else if (be instanceof CasierBlockEntity) casiers.add(be.getBlockPos());
					else if (be instanceof fr.chatmort.airain.fonderie.HautFourneauBlockEntity) fourneaux.add(be.getBlockPos());
			}
	}

	/** Le coup de presse : la presse de Create descend (sans rien transformer), la coulée siffle dans le moule. */
	private void coup(ServerLevel l, BlockPos presse, BlockEntity pb) {
		try {
			Object comportement = pb.getClass().getField("pressingBehaviour").get(pb);
			Class<?> mode = Class.forName("com.simibubi.create.content.kinetics.press.PressingBehaviour$Mode");
			Object bassin = null;
			for (Object o : mode.getEnumConstants()) if (o.toString().equals("BASIN")) bassin = o;
			boolean enCours = (boolean) comportement.getClass().getField("running").get(comportement);
			if (!enCours && bassin != null) comportement.getClass().getMethod("start", mode).invoke(comportement, bassin);
		} catch (ReflectiveOperationException | RuntimeException ignore) {}
		travail();
		BlockPos s = presse.below(2);
		l.playSound(null, s, SoundEvents.LAVA_EXTINGUISH, SoundSource.BLOCKS, 0.35f, 1.3f);
		l.sendParticles(ParticleTypes.LARGE_SMOKE, s.getX() + 0.5, s.getY() + 1.1, s.getZ() + 0.5, 3, 0.2, 0.1, 0.2, 0.01);
	}

	/** Accroupi, clic droit à main nue : consigne suivante de la réserve. */
	public void changerConsigne(Player p) {
		int i = 0;
		while (i < CONSIGNES.length && CONSIGNES[i] != consigne) i++;
		consigne = CONSIGNES[(i + 1) % CONSIGNES.length];
		setChanged();
		p.displayClientMessage(Component.translatable("airain.machine.forge.consigne", consigne).withStyle(ChatFormatting.GOLD), true);
	}

	@Override
	protected void etat(List<Component> t) {
		t.add(Component.translatable("airain.machine.forge.etat", entree.getFluidAmount(), consigne).withStyle(ChatFormatting.GRAY));
		if (arret) t.add(Component.translatable("airain.machine.forge.arret").withStyle(ChatFormatting.RED));
		else if (!dernier.isEmpty()) t.add(Component.translatable("airain.machine.forge.dernier",
			new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse(dernier))).getHoverName()).withStyle(ChatFormatting.GRAY));
		t.add(Component.translatable("airain.machine.forge.aide").withStyle(ChatFormatting.DARK_GRAY));
	}

	@Override public List<ItemStack> contenu() { return List.of(); }

	@Override protected void saveAdditional(CompoundTag t, HolderLookup.Provider r) {
		super.saveAdditional(t, r);
		t.put("entree", entree.writeToNBT(r, new CompoundTag())); t.putInt("consigne", consigne);
	}
	@Override protected void loadAdditional(CompoundTag t, HolderLookup.Provider r) {
		super.loadAdditional(t, r);
		entree.readFromNBT(r, t.getCompound("entree"));
		consigne = t.contains("consigne") ? t.getInt("consigne") : 4000;
	}
}
