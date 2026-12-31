package eu.codeflash.naviraclient.mc.mixin;

import net.minecraft.client.OptionInstance;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Setzt einen Wert ohne die Prüfung, ob er im Regler erlaubt ist. */
@Mixin(OptionInstance.class)
public interface OptionAccess {
	@Accessor("value")
	void navira$set(Object value);
}
