package fr.chatmort.airain.enchant;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;

import fr.chatmort.airain.AirainMod;
import net.minecraft.ChatFormatting;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.SmithingRecipe;
import net.minecraft.world.item.crafting.SmithingRecipeInput;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * 1.79 : cristaux de reflet. Posés à la table de forge (emplacement du gabarit) avec un objet enchanté, ils changent la
 * couleur de son reflet d'enchantement ; le cristal est consommé. Le cristal violet rend le reflet d'origine.
 * Les cristaux se fabriquent à l'appareil d'enchantement d'Ars Nouveau (amas d'améthyste au centre).
 */
public final class Reflets {
	private Reflets() {}

	/** Les 15 cristaux classiques (couleurs des colorants, sans le marron) puis les 5 spéciaux. */
	public static final List<String> NOMS = List.of("white", "light_gray", "gray", "black", "red", "orange", "yellow", "lime",
		"green", "cyan", "light_blue", "blue", "purple", "magenta", "pink", "ember", "abyss", "aurora", "eclipse", "prism");
	/** Le violet n'a pas de reflet à lui : il remet le reflet vanilla. */
	public static final String VANILLA = "purple";

	public static final DeferredRegister<DataComponentType<?>> COMPOSANTS = DeferredRegister.create(Registries.DATA_COMPONENT_TYPE, AirainMod.ID);
	/** Couleur du reflet portée par l'objet (nom du cristal). */
	public static final DeferredHolder<DataComponentType<?>, DataComponentType<String>> REFLET = COMPOSANTS.register("glint",
		() -> DataComponentType.<String>builder().persistent(Codec.STRING).networkSynchronized(ByteBufCodecs.STRING_UTF8).build());

	public static final Map<String, DeferredItem<Item>> CRISTAUX = new LinkedHashMap<>();

	/** Cristal de reflet : brille de son propre reflet, et explique son usage dans sa bulle d'aide. */
	public static class Cristal extends Item {
		public final String nom;
		public Cristal(String nom, Properties p) { super(p); this.nom = nom; }

		@Override
		public boolean isFoil(ItemStack s) { return true; }

		@Override
		public void appendHoverText(ItemStack s, TooltipContext ctx, List<Component> l, TooltipFlag f) {
			l.add(Component.translatable(nom.equals(VANILLA) ? "airain.reflet.retour" : "airain.reflet.usage").withStyle(ChatFormatting.GRAY));
		}
	}

	/** Couleur de reflet d'un objet : celle du cristal lui-même, sinon celle posée à la table de forge (null = vanilla). */
	public static String reflet(ItemStack s) {
		if (s.getItem() instanceof Cristal c) return c.nom.equals(VANILLA) ? null : c.nom;
		return s.get(REFLET.get());
	}

	/** Recette de la table de forge : cristal (gabarit) + objet enchanté (base), emplacement d'ajout vide. */
	public static class Recette implements SmithingRecipe {
		public static final Recette INSTANCE = new Recette();

		private static boolean cristal(ItemStack s) { return s.getItem() instanceof Cristal; }

		private static boolean base(ItemStack s) { return !s.isEmpty() && !cristal(s) && s.hasFoil(); }

		@Override
		public boolean matches(SmithingRecipeInput in, Level level) {
			if (!(in.template().getItem() instanceof Cristal c) || !base(in.base()) || !in.addition().isEmpty()) return false;
			String actuel = in.base().get(REFLET.get());
			// rien à faire : même couleur, ou violet sur un objet qui a déjà le reflet d'origine
			return c.nom.equals(VANILLA) ? actuel != null : !c.nom.equals(actuel);
		}

		@Override
		public ItemStack assemble(SmithingRecipeInput in, HolderLookup.Provider r) {
			ItemStack sortie = in.base().copyWithCount(1);
			String nom = ((Cristal) in.template().getItem()).nom;
			if (nom.equals(VANILLA)) sortie.remove(REFLET.get());
			else sortie.set(REFLET.get(), nom);
			return sortie;
		}

		@Override
		public ItemStack getResultItem(HolderLookup.Provider r) { return ItemStack.EMPTY; }

		@Override
		public boolean isSpecial() { return true; }

		@Override
		public boolean isTemplateIngredient(ItemStack s) { return cristal(s); }

		@Override
		public boolean isBaseIngredient(ItemStack s) { return base(s); }

		@Override
		public boolean isAdditionIngredient(ItemStack s) { return false; }

		@Override
		public RecipeSerializer<?> getSerializer() { return SERIALISEUR; }
	}

	public static final RecipeSerializer<Recette> SERIALISEUR = new RecipeSerializer<>() {
		private final MapCodec<Recette> codec = MapCodec.unit(Recette.INSTANCE);
		private final StreamCodec<RegistryFriendlyByteBuf, Recette> flux = StreamCodec.unit(Recette.INSTANCE);

		@Override
		public MapCodec<Recette> codec() { return codec; }

		@Override
		public StreamCodec<RegistryFriendlyByteBuf, Recette> streamCodec() { return flux; }
	};

	/** Ligne « Reflet : Braise » sous les objets teintés. */
	public static void infobulle(ItemTooltipEvent e) {
		String n = e.getItemStack().get(REFLET.get());
		if (n == null || e.getItemStack().getItem() instanceof Cristal) return;
		e.getToolTip().add(Component.translatable("airain.reflet.objet", Component.translatable("airain.reflet.nom." + n))
			.withStyle(ChatFormatting.DARK_GRAY));
	}

	public static void charger(IEventBus bus) {
		for (String n : NOMS) {
			boolean special = NOMS.indexOf(n) >= NOMS.indexOf("ember");
			CRISTAUX.put(n, AirainMod.ITEMS.register(n + "_glint_crystal", () -> new Cristal(n, new Item.Properties()
				.rarity(special ? net.minecraft.world.item.Rarity.RARE : net.minecraft.world.item.Rarity.UNCOMMON))));
		}
		COMPOSANTS.register(bus);
		AirainMod.SERIALISEURS.register("glint_crystal", () -> SERIALISEUR);
		net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(Reflets::infobulle);
	}
}
