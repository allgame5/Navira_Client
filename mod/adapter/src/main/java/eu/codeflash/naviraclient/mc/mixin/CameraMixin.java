package eu.codeflash.naviraclient.mc.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import eu.codeflash.naviraclient.Hooks;
import net.minecraft.client.Camera;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Freelook und, ab 26.1, das Sichtfeld beim Zoomen. */
@Mixin(Camera.class)
abstract class CameraMixin {
	//#if MC >= 260000
	@ModifyExpressionValue(method = "alignWithEntity", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;getViewYRot(F)F"))
	//#else
	@ModifyExpressionValue(method = "setup", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;getViewYRot(F)F"))
	//#endif
	private float navira$yaw(float yaw) {
		return Hooks.freelook ? Hooks.lookYaw : yaw;
	}

	//#if MC >= 260000
	@ModifyExpressionValue(method = "alignWithEntity", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;getViewXRot(F)F"))
	//#else
	@ModifyExpressionValue(method = "setup", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;getViewXRot(F)F"))
	//#endif
	private float navira$pitch(float pitch) {
		return Hooks.freelook ? Hooks.lookPitch : pitch;
	}

	//#if MC >= 260000
	@ModifyReturnValue(method = "calculateFov", at = @At("RETURN"))
	private float navira$fov(float fov) {
		return Hooks.fov(fov);
	}
	//#endif
}
