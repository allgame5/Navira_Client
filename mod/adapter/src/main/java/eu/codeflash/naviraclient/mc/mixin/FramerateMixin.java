package eu.codeflash.naviraclient.mc.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import eu.codeflash.naviraclient.Hooks;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Weniger Bilder, solange ein anderes Fenster vorn ist. */
//#if MC >= 12102
@Mixin(com.mojang.blaze3d.platform.FramerateLimitTracker.class)
//#else
@Mixin(Minecraft.class)
//#endif
abstract class FramerateMixin {
	@ModifyReturnValue(method = "getFramerateLimit", at = @At("RETURN"))
	private int navira$idle(int limit) {
		return Hooks.idleFps > 0 && !Minecraft.getInstance().isWindowActive() ? Math.min(limit, Hooks.idleFps) : limit;
	}
}
