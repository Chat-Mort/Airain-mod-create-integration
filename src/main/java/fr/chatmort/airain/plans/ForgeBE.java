package fr.chatmort.airain.plans;

import java.util.List;

import fr.chatmort.airain.fonderie.MetalAirain;
import net.minecraft.ChatFormatting;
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
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;

/**
 * Forge à vapeur (Auguste Ferrand) : la coulée d'airain entre dans le répartiteur, qui la verse vers trois sorties.
 * Chaque sortie a sa vanne, repérée par la pastille de couleur posée dessous dans le schéma :
 * rouge = lingotières (tonneau rouge), jaune = moule à blocs (tonneau jaune), bleu = réserve liquide.
 * Ordre : la réserve jusqu'à sa consigne, puis les blocs, puis les lingots, puis le reste à la réserve.
 * La réserve se soutire par les tuyaux, au cœur (la colonne libre au-dessus est prévue pour ça).
 */
public class ForgeBE extends CoeurBE {
	public static final int LINGOT = 90, BLOC = 810;
	static final int[] CONSIGNES = {0, 1000, 2000, 4000, 8000, 16000};
	static final TagKey<Fluid> AIRAIN = TagKey.create(Registries.FLUID, ResourceLocation.fromNamespaceAndPath("c", "molten_airain"));
	static final String ROUGE = "minecraft:red_concrete", JAUNE = "minecraft:yellow_concrete", BLEU = "minecraft:light_blue_concrete";

	final FluidTank entree = new FluidTank(4000, s -> s.getFluid().is(AIRAIN) || s.getFluid() == MetalAirain.SOURCE.get()) {
		@Override protected void onContentsChanged() { setChanged(); }
	};
	final FluidTank reserve = new FluidTank(16000) {
		@Override protected void onContentsChanged() { setChanged(); }
	};
	private int consigne = 4000, minuterieBloc, minuterieLingot;

	/** Vu des tuyaux : on remplit l'entrée, on soutire la réserve. */
	public final IFluidHandler acces = new IFluidHandler() {
		@Override public int getTanks() { return 2; }
		@Override public FluidStack getFluidInTank(int t) { return t == 0 ? entree.getFluid() : reserve.getFluid(); }
		@Override public int getTankCapacity(int t) { return t == 0 ? entree.getCapacity() : reserve.getCapacity(); }
		@Override public boolean isFluidValid(int t, FluidStack s) { return t == 0 && entree.isFluidValid(s); }
		@Override public int fill(FluidStack s, FluidAction a) { return entree.fill(s, a); }
		@Override public FluidStack drain(FluidStack s, FluidAction a) { return reserve.drain(s, a); }
		@Override public FluidStack drain(int n, FluidAction a) { return reserve.drain(n, a); }
	};

	public ForgeBE(BlockPos pos, BlockState st) { super(Plans.BE.get(Machine.FORGE).get(), Machine.FORGE, pos, st); }

	@Override protected boolean cle(Gabarit.Case c) {
		return c.nom().equals("airain:airain_pipe_valve") || c.nom().equals("minecraft:barrel") || c.nom().equals("airain:" + machine.coeur());
	}

	/** La vanne de cette couleur est-elle ouverte ? (une vanne absente compte comme fermée) */
	private boolean ouverte(ServerLevel l, Gabarit g, String couleur) {
		for (BlockPos p : ou(g, c -> c.nom().equals("airain:airain_pipe_valve") && c.dessous().equals(couleur))) {
			BlockState s = l.getBlockState(p);
			return s.hasProperty(BlockStateProperties.OPEN) && s.getValue(BlockStateProperties.OPEN);
		}
		return false;
	}
	private BlockPos tonneau(Gabarit g, String couleur) {
		for (BlockPos p : ou(g, c -> c.nom().equals("minecraft:barrel") && c.dessous().equals(couleur))) return p;
		return null;
	}

	@Override
	protected void travailler(ServerLevel l, Gabarit g) {
		if (l.getGameTime() % 5 != 0) return;
		minuterieBloc = Math.max(0, minuterieBloc - 5); minuterieLingot = Math.max(0, minuterieLingot - 5);
		boolean bleu = ouverte(l, g, BLEU), jaune = ouverte(l, g, JAUNE), rouge = ouverte(l, g, ROUGE);
		int dispo = entree.getFluidAmount();
		if (dispo == 0) return;
		// 1. la réserve jusqu'à sa consigne
		if (bleu && reserve.getFluidAmount() < consigne) {
			transvaser(Math.min(360, consigne - reserve.getFluidAmount()));
			return;
		}
		// 2. le moule à blocs (un bloc toutes les 2 secondes)
		if (jaune && dispo >= BLOC && minuterieBloc == 0 && couler(l, tonneau(g, JAUNE), "airain_block", BLOC)) { minuterieBloc = 40; return; }
		// 3. les lingotières (un lingot par quart de seconde)
		if (rouge && dispo >= LINGOT && minuterieLingot == 0 && couler(l, tonneau(g, ROUGE), "airain_ingot", LINGOT)) { minuterieLingot = 5; return; }
		// 4. le reste à la réserve, si les moules sont fermés ou pleins
		if (bleu && !(jaune && dispo >= BLOC) && !(rouge && dispo >= LINGOT)) transvaser(360);
	}

	private void transvaser(int n) {
		FluidStack s = entree.drain(n, IFluidHandler.FluidAction.SIMULATE);
		int pris = reserve.fill(s, IFluidHandler.FluidAction.EXECUTE);
		entree.drain(pris, IFluidHandler.FluidAction.EXECUTE);
	}

	private boolean couler(ServerLevel l, BlockPos tonneau, String objet, int mb) {
		if (tonneau == null) return false;
		ItemStack piece = new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath("airain", objet)));
		if (!verser(l, tonneau, piece.copy(), true).isEmpty()) return false;       // tonneau plein : le moule attend
		verser(l, tonneau, piece, false);
		entree.drain(mb, IFluidHandler.FluidAction.EXECUTE);
		if (l.random.nextInt(3) == 0) l.playSound(null, worldPosition, SoundEvents.LAVA_EXTINGUISH, SoundSource.BLOCKS, 0.4f, 1.4f);
		return true;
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
		t.add(Component.translatable("airain.machine.forge.etat", entree.getFluidAmount(), reserve.getFluidAmount(), consigne).withStyle(ChatFormatting.GRAY));
		t.add(Component.translatable("airain.machine.forge.aide").withStyle(ChatFormatting.DARK_GRAY));
	}

	@Override public List<ItemStack> contenu() { return List.of(); }

	@Override protected void saveAdditional(CompoundTag t, HolderLookup.Provider r) {
		super.saveAdditional(t, r);
		t.put("entree", entree.writeToNBT(r, new CompoundTag())); t.put("reserve", reserve.writeToNBT(r, new CompoundTag())); t.putInt("consigne", consigne);
	}
	@Override protected void loadAdditional(CompoundTag t, HolderLookup.Provider r) {
		super.loadAdditional(t, r);
		entree.readFromNBT(r, t.getCompound("entree")); reserve.readFromNBT(r, t.getCompound("reserve"));
		consigne = t.contains("consigne") ? t.getInt("consigne") : 4000;
	}
}
