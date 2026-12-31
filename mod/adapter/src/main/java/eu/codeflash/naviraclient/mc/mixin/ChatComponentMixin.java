package eu.codeflash.naviraclient.mc.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import eu.codeflash.naviraclient.Hooks;
import eu.codeflash.naviraclient.mc.Tweaks;
import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Uhrzeit, Hervorhebung und längerer Verlauf. */
@Mixin(ChatComponent.class)
abstract class ChatComponentMixin {
	//#if MC >= 260000
	@ModifyVariable(method = "addMessage", at = @At("HEAD"), argsOnly = true)
	//#else
	@ModifyVariable(method = "addMessage(Lnet/minecraft/network/chat/Component;Lnet/minecraft/network/chat/MessageSignature;Lnet/minecraft/client/GuiMessageTag;)V", at = @At("HEAD"), argsOnly = true)
	//#endif
	private Component navira$message(Component message) {
		return Tweaks.chat(message);
	}

	@ModifyExpressionValue(method = { "addMessageToQueue", "addMessageToDisplayQueue" }, at = @At(value = "CONSTANT", args = "intValue=100"))
	private int navira$history(int lines) {
		return Hooks.chatHistory;
	}
}
