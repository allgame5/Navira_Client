package eu.codeflash.naviraclient.mc.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.vertex.PoseStack;
import eu.codeflash.naviraclient.Hooks;
import net.minecraft.client.renderer.ScreenEffectRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Feuer vor den Augen tiefer setzen oder weglassen, dazu ab 1.21.6 die Animation des Totems. */
@Mixin(ScreenEffectRenderer.class)
abstract class ScreenEffectMixin {
	private static final float LOWER = 0.28F;

	//#if MC >= 260200
	@Inject(method = "submitFire", at = @At("HEAD"), cancellable = true)
	//#else
	@Inject(method = "renderFire", at = @At("HEAD"), cancellable = true)
	//#endif
	private static void navira$lower(CallbackInfo ci, @Local(argsOnly = true) PoseStack pose) {
		if (Hooks.fire == 2) {
			ci.cancel();
		} else if (Hooks.fire == 1) {
			pose.translate(0F, -LOWER, 0F);
		}
	}

	//#if MC >= 260200
	@Inject(method = "submitFire", at = @At("TAIL"))
	//#else
	@Inject(method = "renderFire", at = @At("TAIL"))
	//#endif
	private static void navira$back(CallbackInfo ci, @Local(argsOnly = true) PoseStack pose) {
		if (Hooks.fire == 1) {
			pose.translate(0F, LOWER, 0F);
		}
	}

	//#if MC >= 12106
	@Inject(method = "renderItemActivationAnimation", at = @At("HEAD"), cancellable = true)
	private void navira$totem(CallbackInfo ci) {
		if (Hooks.noTotem) {
			ci.cancel();
		}
	}
	//#endif
}
