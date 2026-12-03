package fr.chatmort.airain.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Les blocs du mod sans rotation propre tournent avec la structure (ou le schéma Create) qui les pose.
 * Ne touche que l'implémentation par défaut de Minecraft (qui ne tourne rien) et seulement pour les blocs « airain: ».
 */
@Mixin(BlockBehaviour.class)
public abstract class RotationBlocsMixin {
	@Inject(method = "rotate(Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/world/level/block/Rotation;)Lnet/minecraft/world/level/block/state/BlockState;", at = @At("HEAD"), cancellable = true)
	private void airain$tourner(BlockState s, Rotation r, CallbackInfoReturnable<BlockState> cir) {
		if (airain$duMod()) cir.setReturnValue(fr.chatmort.airain.fonderie.Orientation.tourner(s, r));
	}

	@Inject(method = "mirror(Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/world/level/block/Mirror;)Lnet/minecraft/world/level/block/state/BlockState;", at = @At("HEAD"), cancellable = true)
	private void airain$refleter(BlockState s, Mirror m, CallbackInfoReturnable<BlockState> cir) {
		if (airain$duMod()) cir.setReturnValue(fr.chatmort.airain.fonderie.Orientation.refleter(s, m));
	}

	private boolean airain$duMod() {
		return (Object) this instanceof Block b && "airain".equals(BuiltInRegistries.BLOCK.getKey(b).getNamespace());
	}
}
