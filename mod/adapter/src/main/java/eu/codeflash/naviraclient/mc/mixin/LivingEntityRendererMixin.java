package eu.codeflash.naviraclient.mc.mixin;

import eu.codeflash.naviraclient.mc.Tweaks;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Auf Wunsch steht auch über der eigenen Figur der Name. */
@Mixin(LivingEntityRenderer.class)
abstract class LivingEntityRendererMixin {
	//#if MC >= 12102
	@Inject(method = "shouldShowName(Lnet/minecraft/world/entity/LivingEntity;D)Z", at = @At("HEAD"), cancellable = true)
	private void navira$own(LivingEntity entity, double distance, CallbackInfoReturnable<Boolean> cir) {
	//#else
	@Inject(method = "shouldShowName(Lnet/minecraft/world/entity/LivingEntity;)Z", at = @At("HEAD"), cancellable = true)
	private void navira$own(LivingEntity entity, CallbackInfoReturnable<Boolean> cir) {
	//#endif
		if (Tweaks.ownName(entity)) {
			cir.setReturnValue(true);
		}
	}
}
