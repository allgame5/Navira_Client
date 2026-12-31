package eu.codeflash.naviraclient.mc.mixin;

import eu.codeflash.naviraclient.mc.Tweaks;
import net.minecraft.client.Options;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Fullbright soll nie in der options.txt landen. Der nächste Tick stellt es wieder an. */
@Mixin(Options.class)
abstract class OptionsMixin {
	@Inject(method = "save", at = @At("HEAD"))
	private void navira$save(CallbackInfo ci) {
		Tweaks.restoreBrightness();
	}
}
