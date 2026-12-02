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

	// ---- 1.80 : le nom d'un objet à reflet coloré prend la couleur du reflet, la police impériale et un éclat qui passe
	private static final net.minecraft.resources.ResourceLocation POLICE = net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(AirainMod.ID, "imperiale");
	/** Dégradés des noms (un peu plus clairs que ceux du reflet, pour rester lisibles sur le fond sombre). */
	private static final Map<String, int[]> DEGRADES_NOM = Map.of(
		"ember", new int[] {0xffd23a, 0xff8a1e, 0xff3b1a, 0xc4202a},
		"abyss", new int[] {0xb8f4ff, 0x3ab3da, 0x2f6ae8, 0x4a5ee0},
		"aurora", new int[] {0xffb3e0, 0xf06ac0, 0xc05ae8, 0x8a5cf0});

	private static double tri(double u) { return Math.abs(((u % 1 + 1) % 1) * 2 - 1); }

	private static double[] rgb(int c) { return new double[] {(c >> 16 & 255) / 255.0, (c >> 8 & 255) / 255.0, (c & 255) / 255.0}; }

	/** Éclaircit une couleur trop sombre pour le fond de la bulle d'aide. */
	private static double[] lisible(double[] c) {
		double l = c[0] * .3 + c[1] * .59 + c[2] * .11;
		if (l < .45) for (int k = 0; k < 3; k++) c[k] += (1 - c[k]) * (.45 - l) * 1.4;
		return c;
	}

	/** Couleur de la lettre à la position u (défile avec le temps). */
	private static double[] couleurNom(String n, double u) {
		switch (n) {
			case "black": return new double[] {.33, .33, .37};
			case "gray": return new double[] {.58, .58, .62};
			case "prism": return rgb(net.minecraft.util.Mth.hsvToRgb((float) (((u % 1) + 1) % 1), .55f, 1f));
			case "eclipse": { double v = .3 + .7 * tri(u); return new double[] {v, v, Math.min(1, v * 1.03)}; }
			default: break;
		}
		int[] p = DEGRADES_NOM.get(n);
		if (p == null) {
			net.minecraft.world.item.DyeColor d = net.minecraft.world.item.DyeColor.byName(n, net.minecraft.world.item.DyeColor.WHITE);
			double[] c = rgb(d.getTextureDiffuseColor());
			for (int k = 0; k < 3; k++) c[k] = c[k] * .8 + .2;
			return lisible(c);
		}
		double x = tri(u) * (p.length - 1);
		int i = Math.min((int) x, p.length - 2);
		double f = x - i;
		double[] a = rgb(p[i]), b = rgb(p[i + 1]);
		return lisible(new double[] {a[0] * (1 - f) + b[0] * f, a[1] * (1 - f) + b[1] * f, a[2] * (1 - f) + b[2] * f});
	}

	/** Nom stylé d'un objet à reflet coloré (renommé ou non) ; sinon le nom donné tel quel. Recalculé à chaque image. */
	public static Component nomReflet(ItemStack s, Component defaut) {
		String n = s.get(REFLET.get());
		if (n == null || s.getItem() instanceof Cristal) return defaut;
		int[] lettres = s.getHoverName().getString().codePoints().toArray();
		int len = lettres.length;
		double t = (net.minecraft.Util.getMillis() % 2880L) / 2880.0;
		double eclat = t * 1.6 * (len + 6) - 3;                 // l'éclat balaie le nom puis marque une pause
		net.minecraft.network.chat.MutableComponent nom = Component.empty();
		for (int i = 0; i < len; i++) {
			double[] c = couleurNom(n, (double) i / Math.max(1, len) * .7 - t * .5);
			double e = Math.max(0, 1 - Math.abs(i - eclat) / 1.6);
			int rgb = 0;
			for (int k = 0; k < 3; k++) rgb = rgb << 8 | (int) Math.round(Math.min(1, Math.max(0, c[k] + (1 - c[k]) * e * .75)) * 255);
			nom.append(Component.literal(new String(Character.toChars(lettres[i]))).withStyle(net.minecraft.network.chat.Style.EMPTY
				.withColor(net.minecraft.network.chat.TextColor.fromRgb(rgb)).withFont(POLICE).withItalic(false)));
		}
		return nom;
	}

	/** Nom stylé en tête de la bulle d'aide, et ligne « Reflet : Braise » sous les objets teintés. */
	public static void infobulle(ItemTooltipEvent e) {
		String n = e.getItemStack().get(REFLET.get());
		if (n == null || e.getItemStack().getItem() instanceof Cristal) return;
		if (!e.getToolTip().isEmpty()) e.getToolTip().set(0, nomReflet(e.getItemStack(), e.getToolTip().get(0)));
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
