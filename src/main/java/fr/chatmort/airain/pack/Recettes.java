package fr.chatmort.airain.pack;

import java.lang.reflect.Field;
import java.util.List;
import java.util.function.Predicate;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.SmithingTransformRecipe;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.OnDatapackSyncEvent;

/**
 * Équipement par paliers (autrefois airain_equipement.js) : on remplace un ingrédient dans les recettes d'armes et d'armures.
 *   Fer (ch. II)       : armures de fer et armes Simply Swords de fer/or demandent des plaques au lieu des lingots.
 *   Diamant (ch. III)  : le manche de l'épée et des armes Simply Swords de diamant devient une plaque de cuivre.
 *   Netherite (ch. IV) : la table de forgeron demande une Plaque de netherite renforcée au lieu du lingot.
 * Les armures de diamant (Sceau de la Forge) et les recettes de palier sont des fichiers de données (pack airain_donnees).
 * Les outils ne sont jamais touchés : on ne bloque pas le minage.
 */
public final class Recettes {
	private Recettes() {}

	/** Pour les objets dont l'identifiant passe le filtre : chaque ingrédient qui accepte « de » devient « vers ». */
	record Regle(Predicate<String> sortie, Item de, Ingredient vers) {}

	static Item item(String id) { return BuiltInRegistries.ITEM.get(ResourceLocation.parse(id)); }
	static Ingredient tag(String t) { return Ingredient.of(TagKey.create(Registries.ITEM, ResourceLocation.parse(t))); }

	static List<Regle> regles() {
		Ingredient fer = tag("c:plates/iron"), or = tag("c:plates/gold"), cuivre = tag("c:plates/copper");
		Ingredient netherite = Ingredient.of(item("kubejs:plaque_netherite"));
		Item lingotFer = item("minecraft:iron_ingot"), lingotOr = item("minecraft:gold_ingot"), baton = item("minecraft:stick"),
			lingotNetherite = item("minecraft:netherite_ingot");
		Predicate<String> armureFer = id -> id.equals("minecraft:iron_helmet") || id.equals("minecraft:iron_chestplate")
			|| id.equals("minecraft:iron_leggings") || id.equals("minecraft:iron_boots");
		Predicate<String> netheriteVanilla = id -> id.equals("minecraft:netherite_helmet") || id.equals("minecraft:netherite_chestplate")
			|| id.equals("minecraft:netherite_leggings") || id.equals("minecraft:netherite_boots") || id.equals("minecraft:netherite_sword");
		return List.of(
			new Regle(armureFer, lingotFer, fer),
			new Regle(id -> id.startsWith("simplyswords:iron_"), lingotFer, fer),
			new Regle(id -> id.startsWith("simplyswords:gold_"), lingotOr, or),
			new Regle(id -> id.equals("minecraft:diamond_sword") || id.startsWith("simplyswords:diamond_"), baton, cuivre),
			new Regle(netheriteVanilla.or(id -> id.startsWith("simplyswords:netherite_")), lingotNetherite, netherite));
	}

	public static void charger() {
		NeoForge.EVENT_BUS.addListener(Recettes::synchro);
	}

	// juste avant l'envoi des recettes aux joueurs (démarrage, connexion, /reload) ; sans effet la deuxième fois
	static void synchro(OnDatapackSyncEvent e) {
		appliquer(e.getPlayerList().getServer().getRecipeManager(), e.getPlayerList().getServer().registryAccess());
	}

	static Field ajout;

	static void appliquer(RecipeManager rm, net.minecraft.core.RegistryAccess acces) {
		List<Regle> regles = regles();
		int n = 0;
		for (RecipeHolder<?> h : rm.getRecipes()) {
			var r = h.value();
			ItemStack sortie;
			try { sortie = r.getResultItem(acces); } catch (Exception ex) { continue; }
			if (sortie.isEmpty()) continue;
			String id = BuiltInRegistries.ITEM.getKey(sortie.getItem()).toString();
			for (Regle g : regles) {
				if (!g.sortie.test(id)) continue;
				ItemStack de = new ItemStack(g.de);
				if (r instanceof SmithingTransformRecipe s) n += forge(s, de, g.vers);
				else {
					var ings = r.getIngredients();
					for (int i = 0; i < ings.size(); i++)
						if (!ings.get(i).isEmpty() && ings.get(i).test(de)) {
							try { ings.set(i, g.vers); n++; } catch (UnsupportedOperationException ex) { break; }
						}
				}
			}
		}
		if (n > 0) com.mojang.logging.LogUtils.getLogger().info("[Airain] équipement par paliers : {} ingrédients remplacés", n);
	}

	// l'ingrédient ajouté à la table de forgeron (champ « addition », sans accesseur modifiable)
	static int forge(SmithingTransformRecipe s, ItemStack de, Ingredient vers) {
		try {
			if (ajout == null) { ajout = SmithingTransformRecipe.class.getDeclaredField("addition"); ajout.setAccessible(true); }
			Ingredient a = (Ingredient) ajout.get(s);
			if (a.isEmpty() || !a.test(de)) return 0;
			ajout.set(s, vers);
			return 1;
		} catch (ReflectiveOperationException ex) {
			com.mojang.logging.LogUtils.getLogger().warn("[Airain] recette de forge non modifiable", ex);
			return 0;
		}
	}
}
