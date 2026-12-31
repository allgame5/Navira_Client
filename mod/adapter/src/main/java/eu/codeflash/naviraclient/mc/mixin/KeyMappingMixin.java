package eu.codeflash.naviraclient.mc.mixin;

import com.mojang.blaze3d.platform.InputConstants;
import eu.codeflash.naviraclient.Client;
import net.minecraft.client.KeyMapping;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Hier kommen alle Tasten und Maustasten im Spiel vorbei. */
@Mixin(KeyMapping.class)
abstract class KeyMappingMixin {
	@Inject(method = "set", at = @At("HEAD"))
	private static void navira$key(InputConstants.Key key, boolean down, CallbackInfo ci) {
		Client.key(key.getName(), down);
	}
}
