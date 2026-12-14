package fr.chatmort.airain.plans;

import java.util.List;

import com.simibubi.create.content.kinetics.press.MechanicalPressBlockEntity;
import com.simibubi.create.content.kinetics.press.PressingBehaviour;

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
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemStackHandler;

/**
 * Presse de la Monnaie (le Conseil), 1.97 : chambre forte.
 * Le poste vérifié : le cœur, un dépôt de Create collé à lui, une presse mécanique de Create deux blocs au-dessus du
 * dépôt, et la caisse (six contenants, n'importe lesquels) autour du cœur. Le reste du bâtiment est libre.
 * Un bloc d'airain posé sur le dépôt (tapis, entonnoir, à la main) devient un engrenage (cog de Numismatics) en
 * {@link #FRAPPE} ticks, tant que la presse tourne ; la presse frappe le bloc tous les {@link #COUP} ticks.
 * L'engrenage va dans la caisse ; si elle est pleine, il attend dans le cœur (on peut l'en sortir par entonnoir).
 * C'est la cadence, pas le prix, qui garde l'équilibre : environ 28 engrenages par heure au plus.
 */
public class PresseBE extends CoeurBE {
	public static final int FRAPPE = 2400, COUP = 300;
	static final ResourceLocation ENGRENAGE = ResourceLocation.fromNamespaceAndPath("numismatics", "cog");
	static final ResourceLocation BLOC = ResourceLocation.fromNamespaceAndPath("airain", "airain_block");

	/** Engrenages en attente quand la caisse est pleine, et blocs d'airain laissés dans le cœur par l'ancienne presse (≤ 1.96). */
	final ItemStackHandler sortie = new ItemStackHandler(1) {
		@Override protected void onContentsChanged(int slot) { setChanged(); }
	};
	final ItemStackHandler ancien = new ItemStackHandler(1) {
		@Override protected void onContentsChanged(int slot) { setChanged(); }
	};
	/** Vu des entonnoirs : on ne fait que reprendre ce qui attend dans le cœur. */
	public final IItemHandler acces = new IItemHandler() {
		@Override public int getSlots() { return 2; }
		@Override public ItemStack getStackInSlot(int i) { return i == 0 ? sortie.getStackInSlot(0) : ancien.getStackInSlot(0); }
		@Override public ItemStack insertItem(int i, ItemStack s, boolean sim) { return s; }
		@Override public ItemStack extractItem(int i, int n, boolean sim) { return (i == 0 ? sortie : ancien).extractItem(0, n, sim); }
		@Override public int getSlotLimit(int i) { return 64; }
		@Override public boolean isItemValid(int i, ItemStack s) { return false; }
	};
	private int progres;
	private boolean tourne, bloc, plein;

	public PresseBE(BlockPos pos, BlockState st) { super(Plans.BE.get(Machine.PRESSE).get(), Machine.PRESSE, pos, st); }

	@Override protected boolean cle(Gabarit.Case c) { return true; }   // le gabarit n'a que le poste

	/** La caisse : n'importe quel contenant tient la place d'un tonneau (tonneau vanilla, Sophisticated Storage…). */
	@Override protected boolean conforme(ServerLevel l, BlockPos p, Gabarit.Case c, String ici) {
		if (c.nom().equals("minecraft:barrel")) return l.getCapability(Capabilities.ItemHandler.BLOCK, p, null) != null;
		return super.conforme(l, p, c, ici);
	}

	private static boolean estBloc(ItemStack s) { return !s.isEmpty() && BuiltInRegistries.ITEM.getKey(s.getItem()).equals(BLOC); }

	/** Range une pile dans la caisse, tonneau après tonneau ; rend le reste. */
	private ItemStack ranger(ServerLevel l, Gabarit g, ItemStack s, boolean simuler) {
		for (BlockPos t : ou(g, nom("minecraft:barrel"))) { if (s.isEmpty()) break; s = verser(l, t, s, simuler); }
		return s;
	}

	@Override
	protected void travailler(ServerLevel l, Gabarit g) {
		List<BlockPos> depots = ou(g, nom("create:depot")), presses = ou(g, nom("create:mechanical_press"));
		if (depots.isEmpty() || presses.isEmpty()) return;
		IItemHandler depot = l.getCapability(Capabilities.ItemHandler.BLOCK, depots.get(0), null);
		MechanicalPressBlockEntity presse = l.getBlockEntity(presses.get(0)) instanceof MechanicalPressBlockEntity p ? p : null;
		if (l.getGameTime() % 20 == 0) {
			boolean t = presse != null && presse.getSpeed() != 0;
			// ce qui attend dans le cœur repart vers la caisse
			if (!sortie.getStackInSlot(0).isEmpty()) sortie.setStackInSlot(0, ranger(l, g, sortie.getStackInSlot(0), false));
			if (!ancien.getStackInSlot(0).isEmpty()) ancien.setStackInSlot(0, ranger(l, g, ancien.getStackInSlot(0), false));
			boolean b = depot != null && estBloc(depot.getStackInSlot(0));
			if (t != tourne || b != bloc) { tourne = t; bloc = b; setChanged(); }
		}
		if (!tourne || !bloc || depot == null || !estBloc(depot.getStackInSlot(0))) return;
		ItemStack piece = new ItemStack(BuiltInRegistries.ITEM.get(ENGRENAGE));
		if (piece.isEmpty()) return;
		boolean place = ranger(l, g, piece.copy(), true).isEmpty() || sortie.insertItem(0, piece.copy(), true).isEmpty();
		if (place == plein) { plein = !place; setChanged(); }
		if (!place) return;
		travail();
		if (progres % COUP == 0) frapper(presse);
		if (++progres < FRAPPE) return;
		progres = 0;
		depot.extractItem(0, 1, false);
		ItemStack reste = ranger(l, g, piece, false);
		if (!reste.isEmpty()) sortie.insertItem(0, reste, false);
		l.playSound(null, depots.get(0), SoundEvents.ANVIL_PLACE, SoundSource.BLOCKS, 0.6f, 1.6f);
		setChanged();
	}

	/** La presse de Create descend sur le dépôt (sans recette pour un bloc d'airain : elle frappe seulement). */
	private static void frapper(MechanicalPressBlockEntity p) {
		if (p == null) return;
		try {
			PressingBehaviour b = p.getPressingBehaviour();
			if (!b.running) b.start(PressingBehaviour.Mode.BELT);
		} catch (RuntimeException ignore) {}
	}

	@Override
	protected void etat(List<Component> t) {
		t.add(Component.translatable(tourne ? "airain.machine.presse.etat" : "airain.machine.presse.arret",
			Component.translatable(bloc ? "airain.machine.presse.bloc" : "airain.machine.presse.vide"), (FRAPPE - progres) / 20).withStyle(ChatFormatting.GRAY));
		if (plein) t.add(Component.translatable("airain.machine.presse.plein").withStyle(ChatFormatting.RED));
	}

	@Override public List<ItemStack> contenu() { return List.of(sortie.getStackInSlot(0), ancien.getStackInSlot(0)); }

	@Override protected void saveAdditional(CompoundTag t, HolderLookup.Provider r) {
		super.saveAdditional(t, r); t.put("sortie", sortie.serializeNBT(r)); t.put("ancien", ancien.serializeNBT(r)); t.putInt("progres", progres);
	}
	@Override protected void loadAdditional(CompoundTag t, HolderLookup.Provider r) {
		super.loadAdditional(t, r);
		sortie.deserializeNBT(r, t.getCompound("sortie")); progres = t.getInt("progres");
		if (t.contains("ancien")) ancien.deserializeNBT(r, t.getCompound("ancien"));
		else if (t.contains("entree")) ancien.deserializeNBT(r, t.getCompound("entree"));   // blocs de l'ancienne presse
	}
}
