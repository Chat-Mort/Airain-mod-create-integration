package fr.chatmort.airain.plans;

import java.util.List;

import com.simibubi.create.content.processing.burner.BlazeBurnerBlock;
import com.simibubi.create.content.processing.burner.BlazeBurnerBlock.HeatLevel;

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
import net.minecraft.tags.FluidTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;
import net.neoforged.neoforge.items.ItemStackHandler;

/**
 * Raffinerie (atelier du ciel) : 1 bloc de charbon + 250 mB d'eau = 250 mB d'huile de machine, toutes les 15 secondes,
 * avec le brûleur à blaze du schéma surchauffé. Le charbon entre par les entonnoirs, l'eau et l'huile par les tuyaux.
 */
public class RaffinerieBE extends CoeurBE {
	public static final int CYCLE = 300, DOSE = 250;
	static final ResourceLocation HUILE = ResourceLocation.fromNamespaceAndPath("kubejs", "huile");

	final ItemStackHandler charbon = new ItemStackHandler(1) {
		@Override public boolean isItemValid(int slot, ItemStack s) { return s.is(Items.COAL_BLOCK); }
		@Override protected void onContentsChanged(int slot) { setChanged(); }
	};
	final FluidTank eau = new FluidTank(4000, s -> s.getFluid().is(FluidTags.WATER)) {
		@Override protected void onContentsChanged() { setChanged(); }
	};
	final FluidTank huile = new FluidTank(8000) {
		@Override protected void onContentsChanged() { setChanged(); }
	};
	/** Vu des tuyaux : l'eau entre, l'huile sort. */
	public final IFluidHandler acces = new IFluidHandler() {
		@Override public int getTanks() { return 2; }
		@Override public FluidStack getFluidInTank(int t) { return t == 0 ? eau.getFluid() : huile.getFluid(); }
		@Override public int getTankCapacity(int t) { return t == 0 ? eau.getCapacity() : huile.getCapacity(); }
		@Override public boolean isFluidValid(int t, FluidStack s) { return t == 0 && eau.isFluidValid(s); }
		@Override public int fill(FluidStack s, FluidAction a) { return eau.fill(s, a); }
		@Override public FluidStack drain(FluidStack s, FluidAction a) { return huile.drain(s, a); }
		@Override public FluidStack drain(int n, FluidAction a) { return huile.drain(n, a); }
	};
	private int progres;
	private boolean chaud;

	public RaffinerieBE(BlockPos pos, BlockState st) { super(Plans.BE.get(Machine.RAFFINERIE).get(), Machine.RAFFINERIE, pos, st); }

	@Override protected boolean cle(Gabarit.Case c) {
		return c.nom().equals("create:blaze_burner") || c.nom().equals("airain:" + machine.coeur());
	}

	@Override
	protected void travailler(ServerLevel l, Gabarit g) {
		if (l.getGameTime() % 20 == 0) {
			chaud = true;
			for (BlockPos p : ou(g, nom("create:blaze_burner")))
				if (!BlazeBurnerBlock.getHeatLevelOf(l.getBlockState(p)).isAtLeast(HeatLevel.SEETHING)) chaud = false;
		}
		Fluid f = fr.chatmort.airain.pack.ObjetsPack.HUILE.get();
		if (!chaud || f == Fluids.EMPTY || charbon.getStackInSlot(0).isEmpty() || eau.getFluidAmount() < DOSE
			|| huile.fill(new FluidStack(f, DOSE), IFluidHandler.FluidAction.SIMULATE) < DOSE) return;
		if (++progres < CYCLE) return;
		progres = 0;
		charbon.extractItem(0, 1, false);
		eau.drain(DOSE, IFluidHandler.FluidAction.EXECUTE);
		huile.fill(new FluidStack(f, DOSE), IFluidHandler.FluidAction.EXECUTE);
		l.playSound(null, worldPosition, SoundEvents.BREWING_STAND_BREW, SoundSource.BLOCKS, 0.6f, 0.6f);
	}

	@Override
	protected void etat(List<Component> t) {
		t.add(Component.translatable(chaud ? "airain.machine.raffinerie.etat" : "airain.machine.raffinerie.froid",
			charbon.getStackInSlot(0).getCount(), eau.getFluidAmount(), huile.getFluidAmount()).withStyle(ChatFormatting.GRAY));
	}

	@Override public List<ItemStack> contenu() { return List.of(charbon.getStackInSlot(0)); }
	public net.neoforged.neoforge.items.IItemHandler charbon() { return charbon; }

	@Override protected void saveAdditional(CompoundTag t, HolderLookup.Provider r) {
		super.saveAdditional(t, r);
		t.put("charbon", charbon.serializeNBT(r)); t.put("eau", eau.writeToNBT(r, new CompoundTag())); t.put("huile", huile.writeToNBT(r, new CompoundTag()));
		t.putInt("progres", progres);
	}
	@Override protected void loadAdditional(CompoundTag t, HolderLookup.Provider r) {
		super.loadAdditional(t, r);
		charbon.deserializeNBT(r, t.getCompound("charbon")); eau.readFromNBT(r, t.getCompound("eau")); huile.readFromNBT(r, t.getCompound("huile"));
		progres = t.getInt("progres");
	}
}
