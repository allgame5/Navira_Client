package eu.codeflash.naviraclient.mc.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import eu.codeflash.naviraclient.Hooks;
import net.minecraft.client.Camera;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Ruhige Kamera bei Schaden, dazu das Sichtfeld beim Zoomen bis 1.21.11. Die Hand hat ein eigenes, festes Sichtfeld und bleibt gleich. */
@Mixin(GameRenderer.class)
abstract class GameRendererMixin {
	@Inject(method = "bobHurt", at = @At("HEAD"), cancellable = true)
	private void navira$still(CallbackInfo ci) {
		if (Hooks.noHurtCam) {
			ci.cancel();
		}
	}

	//#if MC < 12106
	@Inject(method = "renderItemActivationAnimation", at = @At("HEAD"), cancellable = true)
	private void navira$totem(CallbackInfo ci) {
		if (Hooks.noTotem) {
			ci.cancel();
		}
	}
	//#endif

	//#if MC < 12102
	@ModifyReturnValue(method = "getFov", at = @At("RETURN"))
	private double navira$fov(double fov, Camera camera, float delta, boolean setting) {
		return setting ? Hooks.fov((float) fov) : fov;
	}
	//#elif MC < 260000
	@ModifyReturnValue(method = "getFov", at = @At("RETURN"))
	private float navira$fov(float fov, Camera camera, float delta, boolean setting) {
		return setting ? Hooks.fov(fov) : fov;
	}
	//#endif
}
