package eu.codeflash.naviraclient.mc.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import eu.codeflash.naviraclient.Hooks;
//#if MC >= 260000
import net.minecraft.client.ClientClockManager;
//#else
import net.minecraft.client.multiplayer.ClientLevel;
//#endif
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Eigene Tageszeit. Der Server merkt davon nichts. */
//#if MC >= 260300
@Mixin(ClientClockManager.ClientClockInstance.class)
//#elif MC >= 260000
@Mixin(ClientClockManager.class)
//#else
@Mixin(ClientLevel.ClientLevelData.class)
//#endif
abstract class TimeMixin {
	//#if MC >= 260300
	@ModifyReturnValue(method = "totalTicks", at = @At("RETURN"))
	//#elif MC >= 260000
	@ModifyReturnValue(method = "getTotalTicks", at = @At("RETURN"))
	//#else
	@ModifyReturnValue(method = "getDayTime", at = @At("RETURN"))
	//#endif
	private long navira$time(long time) {
		return Hooks.time < 0L ? time : Hooks.time;
	}
}
