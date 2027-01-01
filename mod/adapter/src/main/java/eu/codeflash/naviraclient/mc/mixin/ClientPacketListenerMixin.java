package eu.codeflash.naviraclient.mc.mixin;

import eu.codeflash.naviraclient.Client;
import net.minecraft.client.multiplayer.ClientPacketListener;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Am Zeitsignal lässt sich ablesen, wie schnell der Server läuft. */
@Mixin(ClientPacketListener.class)
abstract class ClientPacketListenerMixin {
	@Inject(method = "handleSetTime", at = @At("TAIL"))
	private void navira$time(CallbackInfo ci) {
		Client.serverTime();
	}
}
