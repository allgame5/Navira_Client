package eu.codeflash.naviraclient.mc;

import com.mojang.blaze3d.platform.InputConstants;
import eu.codeflash.naviraclient.View;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
//#if MC >= 12109
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
//#endif
import net.minecraft.network.chat.Component;

/** Zeigt eine Oberfläche des Kerns als Bildschirm und reicht Eingaben weiter. */
final class ViewScreen extends Screen {
	private static final McGfx GFX = new McGfx();
	private static final int CONTROL = InputConstants.MOD_CONTROL;

	private final View view;
	final Screen parent;
	/** Unsichtbar. Sagt Minecraft, dass getippt werden kann, sonst kommen in neuen Versionen keine Buchstaben an. */
	private EditBox typing;
	int drawn;

	ViewScreen(View view, Screen parent) {
		super(Component.literal("Navira Client"));
		this.view = view;
		this.parent = parent;
	}

	@Override
	protected void init() {
		this.typing = new EditBox(this.font, -300, -300, 20, 20, Component.literal(""));
		addWidget(this.typing);
		setFocused(this.typing);
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}

	@Override
	public void onClose() {
		McGame.open(this.parent);
	}

	@Override
	public void removed() {
		setFocused(null);
		this.view.closed();
		super.removed();
	}

	//#if MC >= 260400
	@Override
	public void extractRenderState(net.minecraft.client.gui.GuiGraphicsExtractor graphics) {
		int mouseX = graphics.mouseX();
		int mouseY = graphics.mouseY();
	//#elif MC >= 260000
	@Override
	public void extractRenderState(net.minecraft.client.gui.GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
	//#else
	@Override
	public void render(net.minecraft.client.gui.GuiGraphics graphics, int mouseX, int mouseY, float delta) {
	//#endif
		//#if MC < 12106
		if (this.minecraft.level == null) {
			super.renderBackground(graphics, mouseX, mouseY, delta);
		}

		graphics.pose().pushPose();
		graphics.pose().translate(0F, 0F, 400F);
		//#endif
		this.view.frame(GFX.on(graphics), mouseX, mouseY);
		//#if MC < 12106
		graphics.pose().popPose();
		//#endif
		this.drawn++;
	}

	// In der Welt bleibt der Blick frei: kein Weichzeichnen und kein Abdunkeln durch Minecraft.
	//#if MC >= 260400
	@Override
	public void extractBackground(net.minecraft.client.gui.GuiGraphicsExtractor graphics) {
		if (this.minecraft.level == null) {
			super.extractBackground(graphics);
		}
	}
	//#elif MC >= 260000
	@Override
	public void extractBackground(net.minecraft.client.gui.GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
		if (this.minecraft.level == null) {
			super.extractBackground(graphics, mouseX, mouseY, delta);
		}
	}
	//#elif MC >= 12106
	@Override
	public void renderBackground(net.minecraft.client.gui.GuiGraphics graphics, int mouseX, int mouseY, float delta) {
		if (this.minecraft.level == null) {
			super.renderBackground(graphics, mouseX, mouseY, delta);
		}
	}
	//#endif

	/** Klick aus dem automatischen Test. */
	void click(double x, double y) {
		this.view.click((float) x, (float) y, 0);
		this.view.release();
	}

	/** Die Nummern der Tasten im Kern: 0 links, 1 rechts, 2 Mitte. */
	private static int button(int button) {
		return button == InputConstants.MOUSE_BUTTON_LEFT ? 0 : button == InputConstants.MOUSE_BUTTON_RIGHT ? 1 : button == InputConstants.MOUSE_BUTTON_MIDDLE ? 2 : button;
	}

	private boolean pressed(InputConstants.Key key, int modifiers) {
		return this.view.key(key.getName(), (modifiers & CONTROL) != 0);
	}

	//#if MC >= 12109
	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		this.view.click((float) event.x(), (float) event.y(), button(event.button()));
		return true;
	}

	@Override
	public boolean mouseReleased(MouseButtonEvent event) {
		this.view.release();
		return true;
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		pressed(InputConstants.getKey(event), event.modifiers());
		return true;
	}

	@Override
	public boolean charTyped(CharacterEvent event) {
		this.view.typed(Character.toString(event.codepoint()));
		return true;
	}
	//#else
	@Override
	public boolean mouseClicked(double x, double y, int button) {
		this.view.click((float) x, (float) y, button(button));
		return true;
	}

	@Override
	public boolean mouseReleased(double x, double y, int button) {
		this.view.release();
		return true;
	}

	@Override
	public boolean keyPressed(int key, int scan, int modifiers) {
		pressed(InputConstants.getKey(key, scan), modifiers);
		return true;
	}

	@Override
	public boolean charTyped(char character, int modifiers) {
		this.view.typed(String.valueOf(character));
		return true;
	}
	//#endif

	@Override
	public boolean mouseScrolled(double x, double y, double horizontal, double vertical) {
		this.view.scroll((float) x, (float) y, (float) vertical);
		return true;
	}
}
