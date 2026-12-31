package eu.codeflash.naviraclient.mc.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import eu.codeflash.naviraclient.Hooks;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Eigenes Wetter, nur in der Welt des Clients. */
@Mixin(Level.class)
abstract class LevelMixin {
	@ModifyReturnValue(method = "getRainLevel", at = @At("RETURN"))
	private float navira$rain(float level) {
		return Hooks.rain >= 0F && (Object) this instanceof ClientLevel ? Hooks.rain : level;
	}

	@ModifyReturnValue(method = "getThunderLevel", at = @At("RETURN"))
	private float navira$thunder(float level) {
		return Hooks.thunder >= 0F && (Object) this instanceof ClientLevel ? Hooks.thunder : level;
	}
}
