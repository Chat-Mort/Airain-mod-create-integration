package fr.chatmort.airain.plans;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.simibubi.create.content.kinetics.base.KineticBlockEntity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemStackHandler;

/**
 * Lavoir n°3 : chaque minerai versé (bloc, brut ou concassé) donne 3 lingots, et parfois une pépite d'airain.
 * Il faut que les ventilateurs du schéma tournent : leur vitesse règle la cadence.
 * 1.95 : les lingots sont triés par métal dans le mur de tonneaux du schéma. Chaque lingot va au tonneau qui contient déjà
 * ce métal (lingot, pépite ou bloc : les tonneaux à compression de Sophisticated Storage marchent), sinon au premier
 * tonneau vide. N'importe quel contenant tient la place d'un tonneau. S'il n'y a plus de place, les lingots attendent
 * dans le cœur (on peut les reprendre à l'entonnoir).
 */
public class LavoirBE extends CoeurBE {
	public static final int TRAVAIL = 100, LINGOTS = 3;
	static final TagKey<Item> MINERAIS = tag("c", "ores"), BRUTS = tag("c", "raw_materials"), CONCASSES = tag("create", "crushed_raw_materials"),
		LINGOTS_TAG = tag("c", "ingots");
	private static TagKey<Item> tag(String ns, String p) { return TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath(ns, p)); }

	final ItemStackHandler entree = new ItemStackHandler(1) {
		@Override public boolean isItemValid(int slot, ItemStack s) { return !lingot(s).isEmpty(); }
		@Override protected void onContentsChanged(int slot) { setChanged(); }
	};
	final ItemStackHandler sortie = new ItemStackHandler(9) {
		@Override protected void onContentsChanged(int slot) { setChanged(); }
	};
	/** Vu des entonnoirs : on verse le minerai, on reprend les lingots. */
	public final IItemHandler acces = new IItemHandler() {
		@Override public int getSlots() { return 10; }
		@Override public ItemStack getStackInSlot(int i) { return i == 0 ? entree.getStackInSlot(0) : sortie.getStackInSlot(i - 1); }
		@Override public ItemStack insertItem(int i, ItemStack s, boolean sim) { return i == 0 ? entree.insertItem(0, s, sim) : s; }
		@Override public ItemStack extractItem(int i, int n, boolean sim) { return i == 0 ? ItemStack.EMPTY : sortie.extractItem(i - 1, n, sim); }
		@Override public int getSlotLimit(int i) { return 64; }
		@Override public boolean isItemValid(int i, ItemStack s) { return i == 0 && entree.isItemValid(0, s); }
	};

	private int progres, vitesse;
	private static final Map<Item, ItemStack> RESULTATS = new HashMap<>();

	public LavoirBE(BlockPos pos, BlockState st) { super(Plans.BE.get(Machine.LAVOIR).get(), Machine.LAVOIR, pos, st); }

	/** Le lingot que donne ce minerai (au four), ou rien si ce n'est pas un minerai. */
	ItemStack lingot(ItemStack s) {
		if (s.isEmpty() || level == null) return ItemStack.EMPTY;
		boolean minerai = s.is(MINERAIS) || s.is(BRUTS) || s.is(CONCASSES) || BuiltInRegistries.ITEM.getKey(s.getItem()).getPath().startsWith("crushed_raw_");
		if (!minerai) return ItemStack.EMPTY;
		return RESULTATS.computeIfAbsent(s.getItem(), it -> resultat(level, new ItemStack(it))).copy();
	}
	private static ItemStack resultat(Level l, ItemStack s) {
		var r = l.getRecipeManager().getRecipeFor(RecipeType.SMELTING, new SingleRecipeInput(s), l);
		if (r.isEmpty()) return ItemStack.EMPTY;
		ItemStack out = r.get().value().getResultItem(l.registryAccess());
		return out.is(LINGOTS_TAG) ? new ItemStack(out.getItem()) : ItemStack.EMPTY;
	}

	/** Tonneaux du schéma : n'importe quel contenant fait l'affaire (tonneau vanilla, Sophisticated Storage…). */
	@Override protected boolean conforme(ServerLevel l, BlockPos p, Gabarit.Case c, String ici) {
		if (c.nom().equals("minecraft:barrel")) return l.getCapability(net.neoforged.neoforge.capabilities.Capabilities.ItemHandler.BLOCK, p, null) != null;
		return super.conforme(l, p, c, ici);
	}

	private static final Map<Item, String> METAUX = new HashMap<>();
	/** Le métal d'un objet (« iron » pour le lingot, la pépite, le bloc et le minerai de fer), ou son identifiant à défaut. */
	static String metal(ItemStack s) {
		return METAUX.computeIfAbsent(s.getItem(), it -> {
			for (TagKey<Item> t : (Iterable<TagKey<Item>>) s.getTags()::iterator) {
				if (!t.location().getNamespace().equals("c")) continue;
				String p = t.location().getPath();
				for (String pre : new String[]{"ingots/", "nuggets/", "storage_blocks/"})
					if (p.startsWith(pre) && p.length() > pre.length()) return p.substring(pre.length());
			}
			return BuiltInRegistries.ITEM.getKey(it).toString();
		});
	}

	/** Range une pile : d'abord dans les tonneaux qui ont déjà ce métal, puis dans un tonneau vide. Rend le reste. */
	private ItemStack ranger(ServerLevel l, List<BlockPos> tonneaux, ItemStack s) {
		String m = metal(s);
		List<IItemHandler> vides = new ArrayList<>();
		for (BlockPos t : tonneaux) {
			IItemHandler h = l.getCapability(net.neoforged.neoforge.capabilities.Capabilities.ItemHandler.BLOCK, t, null);
			if (h == null) continue;
			boolean vide = true, meme = false;
			for (int i = 0; i < h.getSlots(); i++) {
				ItemStack d = h.getStackInSlot(i);
				if (d.isEmpty()) continue;
				vide = false;
				if (metal(d).equals(m)) { meme = true; break; }
			}
			if (meme) { s = net.neoforged.neoforge.items.ItemHandlerHelper.insertItemStacked(h, s, false); if (s.isEmpty()) return s; }
			else if (vide) vides.add(h);
		}
		for (IItemHandler h : vides) { s = net.neoforged.neoforge.items.ItemHandlerHelper.insertItemStacked(h, s, false); if (s.isEmpty()) return s; }
		return s;
	}

	@Override protected boolean cle(Gabarit.Case c) {
		return c.nom().equals("create:encased_fan") || c.nom().equals("minecraft:barrel") || c.nom().equals("minecraft:water") || c.nom().equals("airain:" + machine.coeur());
	}

	@Override
	protected void travailler(ServerLevel l, Gabarit g) {
		if (l.getGameTime() % 20 == 0) {
			vitesse = 0;
			for (BlockPos p : ou(g, nom("create:encased_fan")))
				if (l.getBlockEntity(p) instanceof KineticBlockEntity k) vitesse += (int) Math.abs(k.getSpeed());
			// les lingots qui attendent partent aux tonneaux, triés par métal
			List<BlockPos> tonneaux = ou(g, nom("minecraft:barrel"));
			for (int i = 0; i < sortie.getSlots(); i++) {
				ItemStack s = sortie.getStackInSlot(i);
				if (!s.isEmpty()) sortie.setStackInSlot(i, ranger(l, tonneaux, s.copy()));
			}
		}
		ItemStack m = entree.getStackInSlot(0);
		if (m.isEmpty() || vitesse == 0) { progres = 0; return; }
		ItemStack lingots = lingot(m);
		if (lingots.isEmpty()) return;
		lingots.setCount(LINGOTS);
		// de la place pour les lingots (et la pépite) ?
		ItemStack reste = lingots.copy();
		for (int i = 0; i < sortie.getSlots() && !reste.isEmpty(); i++) reste = sortie.insertItem(i, reste, true);
		if (!reste.isEmpty()) return;
		progres += Math.max(1, Math.min(10, vitesse / 64));
		travail();
		if (progres < TRAVAIL) return;
		progres = 0;
		entree.extractItem(0, 1, false);
		reste = lingots;
		for (int i = 0; i < sortie.getSlots() && !reste.isEmpty(); i++) reste = sortie.insertItem(i, reste, false);
		if (l.random.nextFloat() < 0.1f) {
			ItemStack pepite = new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath("airain", "airain_nugget")));
			for (int i = 0; i < sortie.getSlots() && !pepite.isEmpty(); i++) pepite = sortie.insertItem(i, pepite, false);
		}
		if (l.random.nextInt(4) == 0) l.playSound(null, worldPosition, SoundEvents.GENERIC_SPLASH, SoundSource.BLOCKS, 0.5f, 1.2f);
	}

	@Override
	protected void etat(List<Component> t) {
		t.add(Component.translatable("airain.machine.lavoir.etat", vitesse, entree.getStackInSlot(0).getCount()).withStyle(net.minecraft.ChatFormatting.GRAY));
	}

	@Override
	public List<ItemStack> contenu() {
		List<ItemStack> l = new ArrayList<>();
		l.add(entree.getStackInSlot(0));
		for (int i = 0; i < sortie.getSlots(); i++) l.add(sortie.getStackInSlot(i));
		return l;
	}

	@Override protected void saveAdditional(CompoundTag t, HolderLookup.Provider r) {
		super.saveAdditional(t, r); t.put("entree", entree.serializeNBT(r)); t.put("sortie", sortie.serializeNBT(r)); t.putInt("progres", progres);
	}
	@Override protected void loadAdditional(CompoundTag t, HolderLookup.Provider r) {
		super.loadAdditional(t, r); entree.deserializeNBT(r, t.getCompound("entree")); sortie.deserializeNBT(r, t.getCompound("sortie")); progres = t.getInt("progres");
	}
}
