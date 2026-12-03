package fr.chatmort.airain.fonderie;

import com.mojang.serialization.MapCodec;
import com.simibubi.create.api.behaviour.display.DisplaySource;
import com.simibubi.create.content.redstone.displayLink.DisplayLinkContext;
import com.simibubi.create.content.redstone.displayLink.target.DisplayTargetStats;
import com.simibubi.create.foundation.gui.ModularGuiLineBuilder;
import fr.chatmort.airain.AirainMod;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemHandlerHelper;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;

import java.util.ArrayList;
import java.util.List;

/**
 * 1.77 : compteur de cadence. Ce qui entre (objets ou fluides, par tous les côtés sauf l'avant) ressort aussitôt à l'avant ;
 * si la sortie refuse, le compteur refuse aussi. Il compte le total et la cadence (fenêtre glissante de 60 s), les montre
 * (rouleaux et cadran) et sert de source à la liaison d'affichage. Accroupi + clic droit : remise à zéro du total.
 * Comparateur : 15 tant que quelque chose est passé dans les 2 dernières secondes.
 */
public final class Compteur {
	private Compteur() {}

	public static final DirectionProperty FACING = BlockStateProperties.FACING;

	public static final DeferredBlock<Bloc> BLOC = AirainMod.BLOCKS.register("cadence_meter", () -> new Bloc(BlockBehaviour.Properties.of()
		.mapColor(MapColor.METAL).strength(2.5f, 6f).sound(SoundType.COPPER).noOcclusion().requiresCorrectToolForDrops()));
	@SuppressWarnings("DataFlowIssue")
	public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<BE>> BE_TYPE = AirainMod.BLOCK_ENTITIES.register("cadence_meter",
		() -> BlockEntityType.Builder.of(BE::new, BLOC.get()).build(null));

	public static void charger() { AirainMod.ITEMS.register("cadence_meter", () -> new BlockItem(BLOC.get(), new Item.Properties())); }

	/** Nombre lisible : 1 280, 12,4 k, 3,1 M. */
	public static String nombre(long n) {
		if (n < 10_000) return String.valueOf(n);
		if (n < 1_000_000) return String.format(java.util.Locale.ROOT, "%.1fk", n / 1000.0);
		return String.format(java.util.Locale.ROOT, "%.1fM", n / 1_000_000.0);
	}

	public static class Bloc extends BaseEntityBlock {
		public static final MapCodec<Bloc> CODEC = simpleCodec(Bloc::new);
		public Bloc(Properties p) { super(p); registerDefaultState(defaultBlockState().setValue(FACING, Direction.NORTH)); }
		@Override protected MapCodec<? extends BaseEntityBlock> codec() { return CODEC; }
		@Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(FACING); }
		@Override protected RenderShape getRenderShape(BlockState s) { return RenderShape.MODEL; }
		@Override public BlockEntity newBlockEntity(BlockPos p, BlockState s) { return new BE(p, s); }
		/** L'avant (la sortie) regarde à l'opposé du joueur, comme un entonnoir posé : ce qui vient de lui part devant. */
		@Override public BlockState getStateForPlacement(BlockPlaceContext c) { return defaultBlockState().setValue(FACING, c.getNearestLookingDirection()); }
		@Override protected boolean hasAnalogOutputSignal(BlockState s) { return true; }
		@Override protected int getAnalogOutputSignal(BlockState s, Level l, BlockPos p) { return l.getBlockEntity(p) instanceof BE be && be.actif() ? 15 : 0; }
		@Override
		public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level l, BlockState s, BlockEntityType<T> t) {
			return l.isClientSide ? null : createTickerHelper(t, BE_TYPE.get(), (lv, p, st, be) -> be.tick());
		}
		@Override
		protected InteractionResult useWithoutItem(BlockState s, Level l, BlockPos p, Player j, BlockHitResult h) {
			if (l.isClientSide || !(l.getBlockEntity(p) instanceof BE be)) return InteractionResult.sidedSuccess(l.isClientSide);
			if (j.isShiftKeyDown()) {
				be.objets = 0; be.fluide = 0; be.maj();
				l.playSound(null, p, SoundEvents.UI_BUTTON_CLICK.value(), SoundSource.BLOCKS, 0.5f, 1.4f);
				j.displayClientMessage(Component.translatable("airain.compteur.zero").withStyle(ChatFormatting.GOLD), true);
			} else j.displayClientMessage(be.resume(), true);
			return InteractionResult.SUCCESS;
		}
	}

	public static class BE extends BlockEntity {
		public long objets, fluide;                           // totaux (objets, mB)
		private final int[] parSecO = new int[60], parSecF = new int[60];
		private int seconde;                                   // case courante de la fenêtre glissante
		public int cadenceO, cadenceF;                         // par minute (synchronisé)
		private long dernierPassage = -1000;
		private boolean change;
		/** Revue 1.81 : compteurs bouclés en cercle (chaque sortie dans l'entrée du suivant) : on refuse au lieu de tourner sans fin. */
		private boolean enCours;
		public BE(BlockPos p, BlockState s) { super(BE_TYPE.get(), p, s); }

		Direction avant() { return getBlockState().getValue(FACING); }
		boolean actif() { return level != null && level.getGameTime() - dernierPassage <= 40; }
		void passage(int n, boolean fl) {
			if (n <= 0 || level == null) return;
			if (fl) { fluide += n; parSecF[seconde] += n; } else { objets += n; parSecO[seconde] += n; }
			boolean etait = actif();
			dernierPassage = level.getGameTime(); change = true;
			if (!etait) level.updateNeighbourForOutputSignal(worldPosition, getBlockState().getBlock());
		}
		void tick() {
			if (level == null) return;
			if (level.getGameTime() % 20 == 0) {
				int o = 0, f = 0;
				for (int i = 0; i < 60; i++) { o += parSecO[i]; f += parSecF[i]; }
				boolean c = o != cadenceO || f != cadenceF || change;
				cadenceO = o; cadenceF = f;
				seconde = (seconde + 1) % 60; parSecO[seconde] = 0; parSecF[seconde] = 0;
				if (c) { change = false; maj(); }
			}
			if (level.getGameTime() - dernierPassage == 41) level.updateNeighbourForOutputSignal(worldPosition, getBlockState().getBlock());
		}
		void maj() { setChanged(); if (level != null) level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3); }
		/** Ce qu'il y a devant (la sortie). */
		IItemHandler sortieObjets() { return level == null ? null : level.getCapability(Capabilities.ItemHandler.BLOCK, worldPosition.relative(avant()), avant().getOpposite()); }
		IFluidHandler sortieFluide() { return level == null ? null : level.getCapability(Capabilities.FluidHandler.BLOCK, worldPosition.relative(avant()), avant().getOpposite()); }
		boolean fluideAffiche() { return fluide > 0 && (cadenceF > 0 || objets == 0); }
		public Component resume() {
			return fluideAffiche() ? Component.translatable("airain.compteur.resume_f", nombre(cadenceF), nombre(fluide))
				: Component.translatable("airain.compteur.resume", nombre(cadenceO), nombre(objets));
		}
		@Override
		protected void saveAdditional(CompoundTag t, HolderLookup.Provider r) {
			super.saveAdditional(t, r); t.putLong("objets", objets); t.putLong("fluide", fluide); t.putInt("co", cadenceO); t.putInt("cf", cadenceF);
		}
		@Override
		protected void loadAdditional(CompoundTag t, HolderLookup.Provider r) {
			super.loadAdditional(t, r); objets = t.getLong("objets"); fluide = t.getLong("fluide"); cadenceO = t.getInt("co"); cadenceF = t.getInt("cf");
		}
		@Override public CompoundTag getUpdateTag(HolderLookup.Provider r) { return saveWithoutMetadata(r); }
		@Override public Packet<ClientGamePacketListener> getUpdatePacket() { return ClientboundBlockEntityDataPacket.create(this); }

		/** Objets : on accepte seulement ce que la sortie accepte, et on compte ce qui passe vraiment. */
		public final IItemHandler entreeObjets = new IItemHandler() {
			@Override public int getSlots() { return 1; }
			@Override public ItemStack getStackInSlot(int i) { return ItemStack.EMPTY; }
			@Override
			public ItemStack insertItem(int i, ItemStack s, boolean simuler) {
				IItemHandler h = sortieObjets();
				if (h == null || s.isEmpty() || enCours) return s;
				enCours = true;
				try {
					ItemStack reste = ItemHandlerHelper.insertItemStacked(h, s, simuler);
					if (!simuler) passage(s.getCount() - reste.getCount(), false);
					return reste;
				} finally { enCours = false; }
			}
			@Override public ItemStack extractItem(int i, int n, boolean simuler) { return ItemStack.EMPTY; }
			@Override public int getSlotLimit(int i) { return 64; }
			@Override public boolean isItemValid(int i, ItemStack s) { return true; }
		};
		/** Fluides : même principe. */
		public final IFluidHandler entreeFluide = new IFluidHandler() {
			@Override public int getTanks() { return 1; }
			@Override public FluidStack getFluidInTank(int t) { return FluidStack.EMPTY; }
			@Override public int getTankCapacity(int t) { return 1000; }
			@Override public boolean isFluidValid(int t, FluidStack s) { return true; }
			@Override
			public int fill(FluidStack s, FluidAction a) {
				IFluidHandler h = sortieFluide();
				if (h == null || s.isEmpty() || enCours) return 0;
				enCours = true;
				try {
					int n = h.fill(s, a);
					if (a.execute()) passage(n, true);
					return n;
				} finally { enCours = false; }
			}
			@Override public FluidStack drain(FluidStack s, FluidAction a) { return FluidStack.EMPTY; }
			@Override public FluidStack drain(int n, FluidAction a) { return FluidStack.EMPTY; }
		};
	}

	/** Source de la liaison d'affichage : cadence par minute, par heure (estimée), ou total. */
	public static class Source extends DisplaySource {
		@Override
		public List<MutableComponent> provideText(DisplayLinkContext ctx, DisplayTargetStats stats) {
			if (!(ctx.getSourceBlockEntity() instanceof BE be)) return EMPTY;
			boolean f = be.fluideAffiche();
			long c = f ? be.cadenceF : be.cadenceO, t = f ? be.fluide : be.objets;
			String u = f ? " mB" : "";
			return switch (ctx.sourceConfig().getInt("Valeur")) {
				case 1 -> List.of(Component.literal(nombre(c * 60) + u + "/h"));
				case 2 -> List.of(Component.literal(nombre(t) + u));
				default -> List.of(Component.literal(nombre(c) + u + "/min"));
			};
		}
		@Override protected String getTranslationKey() { return "cadence_meter"; }
		@Override
		@OnlyIn(Dist.CLIENT)
		public void initConfigurationWidgets(DisplayLinkContext ctx, ModularGuiLineBuilder b, boolean premiere) {
			if (!premiere) return;
			List<Component> o = new ArrayList<>();
			for (int i = 0; i < 3; i++) o.add(Component.translatable("airain.display.compteur.valeur." + i));
			b.addSelectionScrollInput(0, 137, (si, l) -> si.forOptions(o).titled(Component.translatable("airain.display.compteur.valeur")), "Valeur");
		}
	}
}
