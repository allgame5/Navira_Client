package eu.codeflash.naviraclient.mc.mixin;

import eu.codeflash.naviraclient.Hooks;
import eu.codeflash.naviraclient.mc.Tweaks;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Mausbewegungen: Bei Freelook dreht sich nur die Kamera, beim Zoomen geht es langsamer. */
@Mixin(Entity.class)
abstract class EntityMixin {
	@Inject(method = "turn", at = @At("HEAD"), cancellable = true)
	private void navira$look(double yaw, double pitch, CallbackInfo ci) {
		if (Hooks.freelook && Tweaks.own(this)) {
			Hooks.look(yaw, pitch);
			ci.cancel();
		}
	}

	@ModifyVariable(method = "turn", at = @At("HEAD"), ordinal = 0, argsOnly = true)
	private double navira$slowYaw(double yaw) {
		return Hooks.zoom != 1F && Tweaks.own(this) ? yaw / Hooks.zoom : yaw;
	}

	@ModifyVariable(method = "turn", at = @At("HEAD"), ordinal = 1, argsOnly = true)
	private double navira$slowPitch(double pitch) {
		return Hooks.zoom != 1F && Tweaks.own(this) ? pitch / Hooks.zoom : pitch;
	}
}
