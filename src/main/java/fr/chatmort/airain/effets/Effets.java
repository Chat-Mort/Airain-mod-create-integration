package fr.chatmort.airain.effets;

import fr.chatmort.airain.AirainMod;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.Registries;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * 2.0 : les particules propres au mod (lot 45, animations). Elles luisent dans le noir et sortent volontiers
 * des codes du jeu de base (choix de Liam : le visuel avant le réalisme vanilla).
 *   étincelle : éclat d'airain doré, pleine lumière, qui retombe et rapetisse ;
 *   vapeur    : bouffée blanche qui gonfle et se dissipe ;
 *   goutte    : perle de métal en fusion qui tombe en laissant une lueur orange ;
 *   bulle     : bulle d'eau claire qui monte en tremblant.
 */
public final class Effets {
	private Effets() {}

	public static final DeferredRegister<ParticleType<?>> PARTICULES = DeferredRegister.create(Registries.PARTICLE_TYPE, AirainMod.ID);

	public static final DeferredHolder<ParticleType<?>, SimpleParticleType> ETINCELLE = PARTICULES.register("spark", () -> new SimpleParticleType(false));
	public static final DeferredHolder<ParticleType<?>, SimpleParticleType> VAPEUR = PARTICULES.register("steam", () -> new SimpleParticleType(false));
	public static final DeferredHolder<ParticleType<?>, SimpleParticleType> GOUTTE = PARTICULES.register("molten_drop", () -> new SimpleParticleType(false));
	public static final DeferredHolder<ParticleType<?>, SimpleParticleType> BULLE = PARTICULES.register("bubble", () -> new SimpleParticleType(false));
	/** Paillette d'or qui flotte et scintille autour des armes impériales. */
	public static final DeferredHolder<ParticleType<?>, SimpleParticleType> PAILLETTE = PARTICULES.register("gold_mote", () -> new SimpleParticleType(false));
	/** Fumée cyan de l'Écho, lumineuse, qui traîne derrière les armes arcaniques et leurs pouvoirs. */
	public static final DeferredHolder<ParticleType<?>, SimpleParticleType> FUMEE_ECHO = PARTICULES.register("echo_wisp", () -> new SimpleParticleType(false));
	/** Éclat de lumière d'aube (rose-orangé) : traînée et pétales du katana impérial. */
	public static final DeferredHolder<ParticleType<?>, SimpleParticleType> AUBE = PARTICULES.register("dawn_petal", () -> new SimpleParticleType(false));
	// ------------------------------------------------------------ 1.99.26 : les six particules qui remplacent celles de Minecraft (aperçu validé)
	private static DeferredHolder<ParticleType<?>, SimpleParticleType> ajout(String nom) { return PARTICULES.register(nom, () -> new SimpleParticleType(false)); }
	/** Fumée noire, une braise au cœur. */
	public static final DeferredHolder<ParticleType<?>, SimpleParticleType> SUIE = ajout("soot");
	/** Petits rouages et limaille qui tournent en tombant. */
	public static final DeferredHolder<ParticleType<?>, SimpleParticleType> COPEAU = ajout("brass_chip");
	/** Langue de feu, ou braise qui monte. */
	public static final DeferredHolder<ParticleType<?>, SimpleParticleType> FLAMMECHE = ajout("ember_flame");
	/** Rune de l'Écho qui se trace trait par trait ; avec une grande vitesse, elle vole de là jusqu'au point donné, comme celles de la table d'enchantement. */
	public static final DeferredHolder<ParticleType<?>, SimpleParticleType> RUNE = ajout("echo_rune");
	/** Papillon de lune qui bat des ailes. */
	public static final DeferredHolder<ParticleType<?>, SimpleParticleType> PHALENE = ajout("moon_moth");
	/** Cristal à facettes qui tourne et scintille. */
	public static final DeferredHolder<ParticleType<?>, SimpleParticleType> ECLAT_LUNE = ajout("moon_shard");
}
