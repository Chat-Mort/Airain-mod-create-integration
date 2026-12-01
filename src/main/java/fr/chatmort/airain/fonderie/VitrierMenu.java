package fr.chatmort.airain.fonderie;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.ResultContainer;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.common.Tags;

/**
 * 1.73 : table du vitrier. Vitres (une par bloc) et pépites d'airain (une pour deux blocs) ; le vitrail dessiné à l'écran
 * apparaît dans la case de sortie dès que les matières suffisent (comme sur un métier à tisser), et les consomme quand on le prend.
 */
public class VitrierMenu extends AbstractContainerMenu {
	public static final int VITRES = 0, PEPITES = 1, SORTIE = 2;
	final Container matieres;
	private final ResultContainer resultat = new ResultContainer();
	private final ContainerLevelAccess acces;
	CompoundTag dessin = VitrailDessin.defaut();
	private final net.minecraft.world.ContainerListener ecoute = this::slotsChanged;

	public VitrierMenu(int id, Inventory inv, RegistryFriendlyByteBuf buf) { this(id, inv, new SimpleContainer(2), buf.readBlockPos()); }

	public VitrierMenu(int id, Inventory inv, Container c, BlockPos pos) {
		super(GrandVitrail.MENU.get(), id);
		matieres = c;
		if (c instanceof SimpleContainer sc) sc.addListener(ecoute);   // vitres ou pépites changées : sortie recalculée
		acces = ContainerLevelAccess.create(inv.player.level(), pos);
		addSlot(new Slot(c, 0, 9, 182) { @Override public boolean mayPlace(ItemStack s) { return s.is(Tags.Items.GLASS_PANES); } });
		addSlot(new Slot(c, 1, 71, 182) { @Override public boolean mayPlace(ItemStack s) { return estPepite(s); } });
		addSlot(new Slot(resultat, 0, 237, 182) {
			@Override public boolean mayPlace(ItemStack s) { return false; }
			@Override public void onTake(Player p, ItemStack s) { consommer(); super.onTake(p, s); }
		});
		for (int r = 0; r < 3; r++) for (int col = 0; col < 9; col++) addSlot(new Slot(inv, 9 + r * 9 + col, 52 + col * 18, 207 + r * 18));
		for (int col = 0; col < 9; col++) addSlot(new Slot(inv, col, 52 + col * 18, 265));
	}

	// 1.75 : le plomb se fournit en pépites d'airain ou en fil d'airain (un fil vaut 4 pépites)
	static boolean estPepite(ItemStack s) { return s.is(MetalAirain.PEPITE.get()) || s.is(Telepherique.FIL.get()); }
	static int valeur(ItemStack s) { return s.is(Telepherique.FIL.get()) ? 4 : 1; }
	int vitres() { return VitrailDessin.largeur(dessin) * VitrailDessin.hauteur(dessin); }
	// nombre d'objets demandés selon ce qui est posé dans la case (pépites par défaut)
	int pepites() { int u = (vitres() + 1) / 2, v = valeur(matieres.getItem(PEPITES)); return (u + v - 1) / v; }

	void choisir(CompoundTag d) { dessin = d; maj(); }
	private void maj() {
		boolean ok = matieres.getItem(VITRES).getCount() >= vitres() && matieres.getItem(PEPITES).getCount() >= pepites();
		resultat.setItem(0, ok ? GrandVitrail.objet(dessin) : ItemStack.EMPTY);
		broadcastChanges();
	}
	private void consommer() {
		matieres.removeItem(VITRES, vitres()); matieres.removeItem(PEPITES, pepites());
		acces.execute((l, p) -> l.playSound(null, p, net.minecraft.sounds.SoundEvents.GLASS_PLACE, net.minecraft.sounds.SoundSource.BLOCKS, 0.8f, 1.2f));
		maj();
	}
	@Override public void slotsChanged(Container c) { super.slotsChanged(c); if (c == matieres) maj(); }

	@Override
	public ItemStack quickMoveStack(Player p, int index) {
		Slot s = slots.get(index);
		if (!s.hasItem()) return ItemStack.EMPTY;
		ItemStack st = s.getItem(), copie = st.copy();
		if (index == SORTIE) {
			if (!moveItemStackTo(st, 3, slots.size(), true)) return ItemStack.EMPTY;
			s.onTake(p, copie);
			return copie;
		}
		if (index < 3) { if (!moveItemStackTo(st, 3, slots.size(), true)) return ItemStack.EMPTY; }
		else if (st.is(Tags.Items.GLASS_PANES)) { if (!moveItemStackTo(st, VITRES, VITRES + 1, false)) return ItemStack.EMPTY; }
		else if (estPepite(st)) { if (!moveItemStackTo(st, PEPITES, PEPITES + 1, false)) return ItemStack.EMPTY; }
		else return ItemStack.EMPTY;
		if (st.isEmpty()) s.setByPlayer(ItemStack.EMPTY); else s.setChanged();
		return copie;
	}
	@Override public void removed(Player p) { super.removed(p); if (matieres instanceof SimpleContainer sc) sc.removeListener(ecoute); }
	@Override public boolean stillValid(Player p) { return stillValid(acces, p, GrandVitrail.TABLE.get()); }
}
