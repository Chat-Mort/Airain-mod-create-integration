package fr.chatmort.airain.plans;

import java.util.ArrayList;
import java.util.List;

import com.simibubi.create.content.kinetics.mixer.MechanicalMixerBlockEntity;
import com.simibubi.create.content.processing.basin.BasinBlockEntity;
import com.simibubi.create.content.processing.burner.BlazeBurnerBlock;
import com.simibubi.create.content.processing.burner.BlazeBurnerBlock.HeatLevel;
import com.simibubi.create.foundation.item.SmartInventory;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;

/**
 * Raffinerie (atelier du ciel), 1.96 : halle des alambics.
 * Un alambic = un brûleur à blaze surchauffé, un bassin de Create posé dessus et un malaxeur de Create qui tourne au-dessus.
 * Le gabarit ne vérifie que le cœur et l'alambic collé à lui ; jusqu'à deux autres alambics complets, à moins de
 * {@link #RAYON} blocs du cœur, travaillent en même temps (production ×2, ×3).
 * Le charbon (charbon, charbon de bois, bloc de charbon = 9 pelletées) arrive dans le bassin par tapis ou entonnoir.
 * L'eau entre dans le cœur par les tuyaux. Chaque pelletée et {@link #DOSE} mB d'eau donnent {@link #DOSE} mB d'huile,
 * en {@link #CYCLE} ticks, versés dans le bassin de l'alambic (sortie : on la pompe avec les tuyaux de Create).
 * Si le bassin est plein, l'huile attend dans le cœur, qu'on peut pomper aussi.
 */
public class RaffinerieBE extends CoeurBE {
	public static final int CYCLE = 300, DOSE = 250, MAX = 3, RAYON = 16;

	final FluidTank eau = new FluidTank(8000, s -> s.getFluid().is(FluidTags.WATER)) {
		@Override protected void onContentsChanged() { setChanged(); }
	};
	final FluidTank huile = new FluidTank(8000) {
		@Override protected void onContentsChanged() { setChanged(); }
	};
	/** Vu des tuyaux : l'eau entre, l'huile en attente sort. */
	public final IFluidHandler acces = new IFluidHandler() {
		@Override public int getTanks() { return 2; }
		@Override public FluidStack getFluidInTank(int t) { return t == 0 ? eau.getFluid() : huile.getFluid(); }
		@Override public int getTankCapacity(int t) { return t == 0 ? eau.getCapacity() : huile.getCapacity(); }
		@Override public boolean isFluidValid(int t, FluidStack s) { return t == 0 && eau.isFluidValid(s); }
		@Override public int fill(FluidStack s, FluidAction a) { return eau.fill(s, a); }
		@Override public FluidStack drain(FluidStack s, FluidAction a) { return huile.drain(s, a); }
		@Override public FluidStack drain(int n, FluidAction a) { return huile.drain(n, a); }
	};
	/** Pour chaque alambic actif (dans l'ordre de {@link #alambics}) : avancement et pelletées en réserve. */
	private final int[] progres = new int[MAX], pelletees = new int[MAX];
	private final List<BlockPos> alambics = new ArrayList<>();
	private int actifs, attente;
	private String bloque = "";

	public RaffinerieBE(BlockPos pos, BlockState st) { super(Plans.BE.get(Machine.RAFFINERIE).get(), Machine.RAFFINERIE, pos, st); }

	@Override protected boolean cle(Gabarit.Case c) { return true; }   // le gabarit n'a que le cœur et son alambic

	/** Le bassin d'un alambic complet, ou null : brûleur dessous, malaxeur deux blocs au-dessus. */
	private static BasinBlockEntity alambic(ServerLevel l, BlockPos bassin) {
		if (!(l.getBlockEntity(bassin) instanceof BasinBlockEntity b)) return null;
		if (!(l.getBlockState(bassin.below()).getBlock() instanceof BlazeBurnerBlock)) return null;
		if (!(l.getBlockEntity(bassin.above(2)) instanceof MechanicalMixerBlockEntity)) return null;
		return b;
	}

	/** Le bassin du gabarit d'abord, puis les autres alambics des environs (au plus {@link #MAX} en tout). */
	private void chercher(ServerLevel l, Gabarit g) {
		alambics.clear();
		for (BlockPos p : ou(g, nom("create:basin"))) if (alambic(l, p) != null) alambics.add(p);
		if (alambics.isEmpty()) return;
		ChunkPos c = new ChunkPos(worldPosition);
		List<BlockPos> autres = new ArrayList<>();
		for (int dx = -1; dx <= 1; dx++)
			for (int dz = -1; dz <= 1; dz++) {
				if (!l.hasChunk(c.x + dx, c.z + dz)) continue;
				for (BlockEntity be : l.getChunk(c.x + dx, c.z + dz).getBlockEntities().values())
					if (be instanceof BasinBlockEntity && !alambics.contains(be.getBlockPos()) && be.getBlockPos().closerThan(worldPosition, RAYON)
						&& alambic(l, be.getBlockPos()) != null) autres.add(be.getBlockPos().immutable());
			}
		autres.sort((a, b) -> Double.compare(a.distSqr(worldPosition), b.distSqr(worldPosition)));
		for (BlockPos p : autres) if (alambics.size() < MAX) alambics.add(p);
	}

	@Override
	protected void travailler(ServerLevel l, Gabarit g) {
		if (--attente <= 0) { attente = 40; chercher(l, g); }
		Fluid f = fr.chatmort.airain.pack.ObjetsPack.HUILE.get();
		if (f == Fluids.EMPTY) return;
		// l'huile en attente dans le cœur repart d'abord vers les bassins
		int n = 0; String raison = "";
		for (int i = 0; i < alambics.size(); i++) {
			BlockPos p = alambics.get(i);
			BasinBlockEntity b = alambic(l, p);
			if (b == null) continue;
			var sortie = b.getTanks().getSecond().getPrimaryHandler();
			if (!huile.isEmpty()) huile.drain(sortie.fill(huile.getFluid().copy(), IFluidHandler.FluidAction.EXECUTE), IFluidHandler.FluidAction.EXECUTE);
			if (!BlazeBurnerBlock.getHeatLevelOf(l.getBlockState(p.below())).isAtLeast(HeatLevel.SEETHING)) { raison = "chaleur"; continue; }
			MechanicalMixerBlockEntity m = (MechanicalMixerBlockEntity) l.getBlockEntity(p.above(2));
			if (m.getSpeed() == 0) { raison = "rotation"; continue; }
			if (pelletees[i] <= 0 && !pelleter(b, i)) { raison = "charbon"; continue; }
			if (eau.getFluidAmount() < DOSE) { raison = "eau"; continue; }
			n++;
			if (++progres[i] < CYCLE) {
				if (progres[i] % 100 == 1) brasser(l, p, m);
				continue;
			}
			progres[i] = 0;
			FluidStack dose = new FluidStack(f, DOSE);
			int entre = sortie.fill(dose, IFluidHandler.FluidAction.EXECUTE);
			if (entre < DOSE && huile.fill(new FluidStack(f, DOSE - entre), IFluidHandler.FluidAction.SIMULATE) < DOSE - entre) {
				sortie.drain(entre, IFluidHandler.FluidAction.EXECUTE); progres[i] = CYCLE; raison = "plein"; n--; continue;
			}
			if (entre < DOSE) huile.fill(new FluidStack(f, DOSE - entre), IFluidHandler.FluidAction.EXECUTE);
			pelletees[i]--;
			eau.drain(DOSE, IFluidHandler.FluidAction.EXECUTE);
			b.notifyChangeOfContents(); b.setChanged();
			l.playSound(null, p, SoundEvents.BREWING_STAND_BREW, SoundSource.BLOCKS, 0.6f, 0.6f);
		}
		if (n > 0) travail();
		if (n != actifs || !raison.equals(bloque)) { actifs = n; bloque = raison; setChanged(); }
	}

	/** Prend une poignée de charbon dans le bassin : 1 pelletée (charbon, charbon de bois) ou 9 (bloc). */
	private boolean pelleter(BasinBlockEntity b, int i) {
		SmartInventory inv = b.getInputInventory();
		for (int s = 0; s < inv.getSlots(); s++) {
			ItemStack st = inv.getStackInSlot(s);
			int v = st.is(Items.COAL_BLOCK) ? 9 : st.is(Items.COAL) || st.is(Items.CHARCOAL) ? 1 : 0;
			if (v == 0) continue;
			ItemStack reste = st.copy(); reste.shrink(1);
			inv.setStackInSlot(s, reste);
			pelletees[i] += v;
			setChanged();
			return true;
		}
		return false;
	}

	/** Le malaxeur de Create plonge dans le bassin (sans recette : il brasse seulement), la vapeur s'échappe. */
	private void brasser(ServerLevel l, BlockPos bassin, MechanicalMixerBlockEntity m) {
		try { m.startProcessingBasin(); m.sendData(); } catch (RuntimeException ignore) {}
		l.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, bassin.getX() + 0.5, bassin.getY() + 1.2, bassin.getZ() + 0.5, 2, 0.2, 0.1, 0.2, 0.01);
	}

	@Override
	protected void etat(List<Component> t) {
		t.add(Component.translatable("airain.machine.raffinerie.etat", actifs, alambics.size(), eau.getFluidAmount(), huile.getFluidAmount()).withStyle(ChatFormatting.GRAY));
		if (!bloque.isEmpty()) t.add(Component.translatable("airain.machine.raffinerie.bloque." + bloque).withStyle(ChatFormatting.RED));
	}

	@Override public List<ItemStack> contenu() { return List.of(); }

	@Override protected void saveAdditional(CompoundTag t, HolderLookup.Provider r) {
		super.saveAdditional(t, r);
		t.put("eau", eau.writeToNBT(r, new CompoundTag())); t.put("huile", huile.writeToNBT(r, new CompoundTag()));
		t.putIntArray("progres", progres); t.putIntArray("pelletees", pelletees);
	}
	@Override protected void loadAdditional(CompoundTag t, HolderLookup.Provider r) {
		super.loadAdditional(t, r);
		eau.readFromNBT(r, t.getCompound("eau")); huile.readFromNBT(r, t.getCompound("huile"));
		int[] a = t.getIntArray("progres"), b = t.getIntArray("pelletees");
		for (int i = 0; i < MAX; i++) { progres[i] = i < a.length ? a[i] : 0; pelletees[i] = i < b.length ? b[i] : 0; }
	}
}
