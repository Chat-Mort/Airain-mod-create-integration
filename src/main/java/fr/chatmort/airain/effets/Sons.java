package fr.chatmort.airain.effets;

import fr.chatmort.airain.AirainMod;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * 2.0 (lot 45) : les sons propres du mod. Pour l'instant, chacun reprend un son du jeu de base réglé dans
 * assets/airain/sounds.json (outils/lot45/sons.py) : on y remplacera les fichiers par des bruitages faits pour le pack.
 */
public final class Sons {
	private Sons() {}

	public static final DeferredRegister<SoundEvent> SONS = DeferredRegister.create(Registries.SOUND_EVENT, AirainMod.ID);

	private static DeferredHolder<SoundEvent, SoundEvent> son(String id) {
		return SONS.register(id, () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath(AirainMod.ID, id)));
	}

	public static final DeferredHolder<SoundEvent, SoundEvent> MARTEAU_5 = son("steam_hammer.mode_on");
	public static final DeferredHolder<SoundEvent, SoundEvent> MARTEAU_3 = son("steam_hammer.mode_off");
	public static final DeferredHolder<SoundEvent, SoundEvent> VAPEUR = son("steam_hammer.hiss");
	public static final DeferredHolder<SoundEvent, SoundEvent> COUP_LOURD = son("steam_hammer.heavy");
	public static final DeferredHolder<SoundEvent, SoundEvent> COULEE = son("blast_furnace.pour");
	public static final DeferredHolder<SoundEvent, SoundEvent> JUGEMENT = son("weapon.judgement");
	public static final DeferredHolder<SoundEvent, SoundEvent> AUBE = son("weapon.dawn");
	public static final DeferredHolder<SoundEvent, SoundEvent> GLAS = son("weapon.toll");
	public static final DeferredHolder<SoundEvent, SoundEvent> CORDEAU = son("chalk_line.snap");
}
