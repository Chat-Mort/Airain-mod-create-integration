package fr.chatmort.airain.pack;

import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.fluids.BaseFlowingFluid;
import net.neoforged.neoforge.fluids.FluidType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/**
 * Objets du pack, autrefois créés par KubeJS. Ils gardent leur identifiant « kubejs:… »
 * pour que les mondes, les quêtes, les recettes et les butins existants restent valides.
 */
public final class ObjetsPack {
	private ObjetsPack() {}

	public static final String NS = "kubejs";
	public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(NS);
	public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(NS);
	public static final DeferredRegister<FluidType> TYPES = DeferredRegister.create(NeoForgeRegistries.Keys.FLUID_TYPES, NS);
	public static final DeferredRegister<Fluid> FLUIDES = DeferredRegister.create(Registries.FLUID, NS);

	/** Objet simple dont le nom porte une couleur (et un éclat éventuel). */
	public static class Objet extends Item {
		private final ChatFormatting[] style;
		private final boolean eclat;
		public Objet(Properties p, boolean eclat, ChatFormatting... style) { super(p); this.style = style; this.eclat = eclat; }
		@Override public Component getName(ItemStack s) { return Component.translatable(getDescriptionId(s)).withStyle(style); }
		@Override public boolean isFoil(ItemStack s) { return eclat || super.isFoil(s); }
	}

	// les clés de palier ne sont jamais consommées : la grille les rend (comme « keepIngredient » de KubeJS)
	private static Item.Properties cle(Rarity r) { return new Item.Properties().stacksTo(1).rarity(r).fireResistant(); }
	private static void cle(String id, ChatFormatting... style) {
		ITEMS.register(id, () -> new Objet(cle(Rarity.RARE), false, style) {
			@Override public boolean hasCraftingRemainingItem(ItemStack s) { return true; }
			@Override public ItemStack getCraftingRemainingItem(ItemStack s) { return s.copyWithCount(1); }
		});
	}
	private static void objet(String id, Item.Properties p, boolean eclat, ChatFormatting... style) {
		ITEMS.register(id, () -> new Objet(p, eclat, style));
	}

	static {
		// schémas (débloquent un palier) et sceau de la forge : jamais consommés
		for (String id : new String[]{"schema_cuivre", "schema_laiton", "schema_ciel", "sceau_forge"}) cle(id, ChatFormatting.GOLD);
		// fragments de mémoire, un par gardien
		for (String id : new String[]{"fragment_rouages", "fragment_marees", "fragment_forge", "fragment_vide"})
			objet(id, new Item.Properties().stacksTo(16).rarity(Rarity.UNCOMMON).fireResistant(), false, ChatFormatting.AQUA);
		objet("plaque_netherite", new Item.Properties().fireResistant(), false);
		// pièce en cours d'assemblage séquencé (déployeur + presse)
		ITEMS.register("plaque_netherite_inachevee", () -> new com.simibubi.create.content.processing.sequenced.SequencedAssemblyItem(
			new Item.Properties().stacksTo(1).fireResistant()));
		// le Cœur d'Airain et ses deux autres états
		objet("coeur_d_airain", new Item.Properties().stacksTo(1).rarity(Rarity.EPIC).fireResistant(), false, ChatFormatting.GOLD, ChatFormatting.BOLD);
		objet("coeur_brise", new Item.Properties().stacksTo(1).rarity(Rarity.RARE).fireResistant(), false, ChatFormatting.GOLD);
		objet("coeur_eteint", new Item.Properties().stacksTo(1).rarity(Rarity.EPIC).fireResistant(), false, ChatFormatting.GOLD, ChatFormatting.BOLD);
		// la voie de l'Écho
		objet("fragment_resonance", new Item.Properties().rarity(Rarity.UNCOMMON), false, ChatFormatting.LIGHT_PURPLE);
		objet("diapason_echo", new Item.Properties().stacksTo(1).rarity(Rarity.RARE), false, ChatFormatting.LIGHT_PURPLE);
		objet("echo_primordial", new Item.Properties().stacksTo(16).rarity(Rarity.EPIC).fireResistant(), true, ChatFormatting.LIGHT_PURPLE, ChatFormatting.BOLD);
		// butin des automates
		objet("ferraille", new Item.Properties(), false);
		objet("huile_machine", new Item.Properties().stacksTo(16), false);
		objet("rouage_brise", new Item.Properties(), false);
	}

	// ---- huile (fluide du banc d'entretien et de la raffinerie)
	public static final DeferredHolder<FluidType, FluidType> HUILE_TYPE = TYPES.register("huile",
		() -> new FluidType(FluidType.Properties.create().descriptionId("fluid.kubejs.huile")));
	public static final DeferredHolder<Fluid, FlowingFluid> HUILE = FLUIDES.register("huile", () -> new BaseFlowingFluid.Source(proprietes()));
	public static final DeferredHolder<Fluid, FlowingFluid> HUILE_COULANTE = FLUIDES.register("flowing_huile", () -> new BaseFlowingFluid.Flowing(proprietes()));
	public static final DeferredHolder<Block, LiquidBlock> HUILE_BLOC = BLOCKS.register("huile",
		() -> new LiquidBlock(HUILE.get(), BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BROWN).replaceable().noCollission()
			.strength(100f).noLootTable().liquid().pushReaction(PushReaction.DESTROY)));
	public static final DeferredHolder<Item, BucketItem> HUILE_SEAU = ITEMS.register("huile_bucket",
		() -> new BucketItem(HUILE.get(), new Item.Properties().craftRemainder(Items.BUCKET).stacksTo(1)));

	private static BaseFlowingFluid.Properties proprietes() {
		return new BaseFlowingFluid.Properties(HUILE_TYPE, HUILE, HUILE_COULANTE).bucket(HUILE_SEAU).block(HUILE_BLOC);
	}

	public static void charger(IEventBus bus) {
		TYPES.register(bus);
		FLUIDES.register(bus);
		BLOCKS.register(bus);
		ITEMS.register(bus);
	}
}
