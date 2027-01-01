package eu.codeflash.naviraclient.mc;

import java.util.List;

import com.mojang.blaze3d.platform.InputConstants;
import eu.codeflash.naviraclient.Client;
import eu.codeflash.naviraclient.T;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
//#if MC >= 260000
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.LivingEntityRenderLayerRegistrationCallback;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
//#else
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.client.rendering.v1.LivingEntityFeatureRendererRegistrationCallback;
//#endif
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.message.v1.ClientSendMessageEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenKeyboardEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.DisconnectedScreen;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.world.InteractionResult;
//#if MC >= 260200
import net.minecraft.world.entity.EntityTypes;
//#else
import net.minecraft.world.entity.EntityType;
//#endif

/** Verbindet den versionsunabhängigen Kern mit dieser Minecraft-Version. */
public final class ClientEntry implements ClientModInitializer {
	//#if MC >= 12109
	private static final KeyMapping.Category CATEGORY = KeyMapping.Category.register(Ids.of("main"));
	//#else
	private static final String CATEGORY = "key.categories.naviraclient";
	//#endif

	private static final McGfx GFX = new McGfx();

	private KeyMapping menu;
	/** Im Menü gedrückt, geöffnet wird erst im nächsten Tick. */
	private boolean requested;

	@Override
	public void onInitializeClient() {
		//#if MC >= 260000
		this.menu = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.naviraclient.menu", InputConstants.KEY_RSHIFT, CATEGORY));
		//#else
		this.menu = KeyBindingHelper.registerKeyBinding(new KeyMapping("key.naviraclient.menu", InputConstants.KEY_RSHIFT, CATEGORY));
		//#endif
		ClientLifecycleEvents.CLIENT_STARTED.register(client -> Client.start(new McGame(this.menu)));
		ClientLifecycleEvents.CLIENT_STOPPING.register(client -> {
			Tweaks.restoreBrightness();
			Client.stop();
		});
		ClientTickEvents.END_CLIENT_TICK.register(client -> tick());

		//#if MC >= 260400
		HudElementRegistry.addLast(Ids.of("hud"), graphics -> Client.hud(GFX.on(graphics)));
		//#elif MC >= 260000
		HudElementRegistry.addLast(Ids.of("hud"), (graphics, delta) -> Client.hud(GFX.on(graphics)));
		//#else
		HudRenderCallback.EVENT.register((graphics, delta) -> Client.hud(GFX.on(graphics)));
		//#endif

		AttackEntityCallback.EVENT.register((player, level, hand, entity, hit) -> {
			if (player == Minecraft.getInstance().player) {
				Client.attacked(entity.getId(), Math.sqrt(entity.getBoundingBox().distanceToSqr(player.getEyePosition())));
			}

			return InteractionResult.PASS;
		});
		ClientReceiveMessageEvents.ALLOW_CHAT.register((message, signed, sender, type, time) -> Client.allow(message.getString(300)));
		ClientReceiveMessageEvents.ALLOW_GAME.register((message, overlay) -> overlay || Client.allow(message.getString(300)));
		ClientReceiveMessageEvents.CHAT.register((message, signed, sender, type, time) -> Client.received(message.getString(300)));
		ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
			if (!overlay) {
				Client.message(message.getString(300));
				Client.received(message.getString(300));
			}
		});
		ClientSendMessageEvents.ALLOW_CHAT.register(Client::send);
		wings();
		ScreenEvents.AFTER_INIT.register((client, screen, width, height) -> screen(screen, width));
	}

	@SuppressWarnings({ "unchecked", "rawtypes" })
	private static void wings() {
		//#if MC >= 260000
		LivingEntityRenderLayerRegistrationCallback.EVENT.register((type, renderer, helper, context) -> {
		//#else
		LivingEntityFeatureRendererRegistrationCallback.EVENT.register((type, renderer, helper, context) -> {
		//#endif
			//#if MC >= 260200
			if (type == EntityTypes.PLAYER) {
			//#else
			if (type == EntityType.PLAYER) {
			//#endif
				helper.register((net.minecraft.client.renderer.entity.layers.RenderLayer) new Wings((net.minecraft.client.renderer.entity.RenderLayerParent) renderer));
			}
		});
	}

	private void screen(Screen screen, int width) {
		if (screen instanceof TitleScreen || screen instanceof PauseScreen) {
			// Minecraft zählt Tasten nur im Spiel, in Haupt- und Pausemenü hören wir selbst hin.
			//#if MC >= 12109
			ScreenKeyboardEvents.afterKeyPress(screen).register((current, event) -> this.requested |= this.menu.matches(event));
			//#else
			ScreenKeyboardEvents.afterKeyPress(screen).register((current, key, scan, modifiers) -> this.requested |= this.menu.matches(key, scan));
			//#endif
		}

		if (screen instanceof PauseScreen && Client.pauseButton()) {
			pause(screen);
		}

		if (screen instanceof DisconnectedScreen) {
			int seconds = Client.reconnectSeconds();

			if (seconds > 0) {
				reconnect(screen, width, seconds);
			}
		}

		//#if MC >= 260400
		ScreenEvents.afterExtract(screen).register((current, graphics) -> Client.overScreen(GFX.on(graphics)));
		//#elif MC >= 260000
		ScreenEvents.afterExtract(screen).register((current, graphics, mouseX, mouseY, delta) -> Client.overScreen(GFX.on(graphics)));
		//#else
		ScreenEvents.afterRender(screen).register((current, graphics, mouseX, mouseY, delta) -> Client.overScreen(GFX.on(graphics)));
		//#endif
	}

	/**
	 * Knopf zum Menü über „Verlassen“, alles darunter rückt nach. NaviraMENUS ordnet ihn selbst in sein Raster ein.
	 * Mit F3 + Esc pausiert das Spiel ohne Knöpfe, dann kommt auch keiner dazu.
	 */
	private void pause(Screen screen) {
		//#if MC >= 260000
		List<AbstractWidget> widgets = Screens.getWidgets(screen);
		//#else
		List<AbstractWidget> widgets = Screens.getButtons(screen);
		//#endif
		AbstractWidget leave = null;

		for (AbstractWidget widget : widgets) {
			if (widget.getMessage().getContents() instanceof TranslatableContents contents && (contents.getKey().equals("menu.returnToMenu") || contents.getKey().equals("menu.disconnect"))) {
				leave = widget;
			}
		}

		if (leave == null) {
			return;
		}

		int top = leave.getY();

		for (AbstractWidget widget : widgets) {
			if (widget.getY() >= top) {
				widget.setY(widget.getY() + 24);
			}
		}

		widgets.add(Button.builder(Component.literal("Navira Client"), pressed -> this.requested = true).bounds(leave.getX(), top, leave.getWidth(), 20).build());
	}

	/** Knopf mit Countdown. Ein Klick hält ihn an. */
	private static void reconnect(Screen screen, int width, int seconds) {
		long end = System.currentTimeMillis() + seconds * 1000L;
		boolean[] stopped = { false };
		Button button = Button.builder(Component.empty(), pressed -> {
			stopped[0] = true;
			pressed.active = false;
			pressed.setMessage(Component.literal(T.t("Neu verbinden abgebrochen", "Reconnect cancelled")));
		}).bounds(width / 2 - 100, 12, 200, 20).build();
		//#if MC >= 260000
		Screens.getWidgets(screen).add(button);
		//#else
		Screens.getButtons(screen).add(button);
		//#endif
		ScreenEvents.afterTick(screen).register(current -> {
			if (stopped[0]) {
				return;
			}

			long left = end - System.currentTimeMillis();

			if (left <= 0L) {
				stopped[0] = true;
				Client.reconnect();
			} else {
				button.setMessage(Component.literal(T.t("Neu verbinden in ", "Reconnecting in ") + (left / 1000L + 1L) + T.t(" s – abbrechen", " s – cancel")));
			}
		});
	}

	private void tick() {
		while (this.menu.consumeClick()) {
			this.requested = true;
		}

		if (this.requested) {
			this.requested = false;
			Client.openMenu();
		}

		Client.tick();
		Tweaks.tick();

		if (SelfTest.WANTED) {
			SelfTest.tick();
		}
	}
}
