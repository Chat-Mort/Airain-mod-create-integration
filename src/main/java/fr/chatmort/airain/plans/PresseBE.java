package fr.chatmort.airain.plans;

import java.util.List;

import com.simibubi.create.content.kinetics.base.KineticBlockEntity;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemStackHandler;

/**
 * Presse de la Monnaie (le Conseil) : un bloc d'airain devient un engrenage (cog de Numismatics, 64 éperons),
 * une frappe toutes les 2 minutes, tant que les deux balanciers (presses de Create) tournent.
 * C'est la cadence, pas le prix, qui garde l'équilibre : environ 28 engrenages par heure au plus.
 */
public class PresseBE extends CoeurBE {
	public static final int FRAPPE = 2400;
	static final ResourceLocation ENGRENAGE = ResourceLocation.fromNamespaceAndPath("numismatics", "cog");
	static final ResourceLocation BLOC = ResourceLocation.fromNamespaceAndPath("airain", "airain_block");

	final ItemStackHandler entree = new ItemStackHandler(1) {
		@Override public boolean isItemValid(int slot, ItemStack s) { return BuiltInRegistries.ITEM.getKey(s.getItem()).equals(BLOC); }
		@Override protected void onContentsChanged(int slot) { setChanged(); }
	};
	final ItemStackHandler sortie = new ItemStackHandler(1) {
		@Override protected void onContentsChanged(int slot) { setChanged(); }
	};
	public final IItemHandler acces = new IItemHandler() {
		@Override public int getSlots() { return 2; }
		@Override public ItemStack getStackInSlot(int i) { return i == 0 ? entree.getStackInSlot(0) : sortie.getStackInSlot(0); }
		@Override public ItemStack insertItem(int i, ItemStack s, boolean sim) { return i == 0 ? entree.insertItem(0, s, sim) : s; }
		@Override public ItemStack extractItem(int i, int n, boolean sim) { return i == 1 ? sortie.extractItem(0, n, sim) : ItemStack.EMPTY; }
		@Override public int getSlotLimit(int i) { return 64; }
		@Override public boolean isItemValid(int i, ItemStack s) { return i == 0 && entree.isItemValid(0, s); }
	};
	private int progres;
	private boolean tourne;

	public PresseBE(BlockPos pos, BlockState st) { super(Plans.BE.get(Machine.PRESSE).get(), Machine.PRESSE, pos, st); }

	@Override protected boolean cle(Gabarit.Case c) {
		return c.nom().equals("create:mechanical_press") || c.nom().equals("minecraft:barrel") || c.nom().equals("airain:" + machine.coeur());
	}

	@Override
	protected void travailler(ServerLevel l, Gabarit g) {
		if (l.getGameTime() % 20 == 0) {
			tourne = true;
			for (BlockPos p : ou(g, nom("create:mechanical_press")))
				if (!(l.getBlockEntity(p) instanceof KineticBlockEntity k) || k.getSpeed() == 0) tourne = false;
			ItemStack s = sortie.getStackInSlot(0);
			for (BlockPos t : ou(g, nom("minecraft:barrel"))) if (!s.isEmpty()) { s = verser(l, t, s, false); sortie.setStackInSlot(0, s); }
		}
		if (!tourne || entree.getStackInSlot(0).isEmpty()) return;
		ItemStack piece = new ItemStack(BuiltInRegistries.ITEM.get(ENGRENAGE));
		if (piece.isEmpty() || !sortie.insertItem(0, piece.copy(), true).isEmpty()) return;
		if (++progres < FRAPPE) return;
		progres = 0;
		entree.extractItem(0, 1, false);
		sortie.insertItem(0, piece, false);
		l.playSound(null, worldPosition, SoundEvents.ANVIL_PLACE, SoundSource.BLOCKS, 0.6f, 1.6f);
		setChanged();
	}

	@Override
	protected void etat(List<Component> t) {
		t.add(Component.translatable(tourne ? "airain.machine.presse.etat" : "airain.machine.presse.arret",
			entree.getStackInSlot(0).getCount(), (FRAPPE - progres) / 20).withStyle(ChatFormatting.GRAY));
	}

	@Override public List<ItemStack> contenu() { return List.of(entree.getStackInSlot(0), sortie.getStackInSlot(0)); }

	@Override protected void saveAdditional(CompoundTag t, HolderLookup.Provider r) {
		super.saveAdditional(t, r); t.put("entree", entree.serializeNBT(r)); t.put("sortie", sortie.serializeNBT(r)); t.putInt("progres", progres);
	}
	@Override protected void loadAdditional(CompoundTag t, HolderLookup.Provider r) {
		super.loadAdditional(t, r); entree.deserializeNBT(r, t.getCompound("entree")); sortie.deserializeNBT(r, t.getCompound("sortie")); progres = t.getInt("progres");
	}
}
