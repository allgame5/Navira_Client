package eu.codeflash.naviraclient;

/** Alle eingeschalteten Anzeigen mit der Maus verschieben und mit dem Mausrad vergrößern. */
final class HudEditor implements View {
	private static final int SNAP = 4;
	private static final int BAR = 24;

	/** Solange der Editor offen ist, zeichnet er die Anzeigen selbst. */
	static HudEditor open;

	private HudModule held;
	private HudModule selected;
	private float grabX, grabY;
	private float mouseX, mouseY;
	private int lineX = -1, lineY = -1;
	private long refreshed;

	HudEditor() {
		open = this;
	}

	@Override
	public void frame(Gfx gfx, float mouseX, float mouseY) {
		Game game = Client.game();
		int width = game.guiWidth();
		int height = game.guiHeight();
		this.mouseX = mouseX;
		this.mouseY = mouseY;
		gfx.fill(0, 0, width, height, 0x66080A10);
		gfx.fill(width / 2, 0, width / 2 + 1, height, this.lineX == width / 2 ? Theme.current().bright : 0x18FFFFFF);
		gfx.fill(0, height / 2, width, height / 2 + 1, this.lineY == height / 2 ? Theme.current().bright : 0x18FFFFFF);

		if (System.nanoTime() - this.refreshed > 100_000_000L) {
			this.refreshed = System.nanoTime();
			Client.MODULES.stream().filter(module -> module.on() && module instanceof HudModule).forEach(module -> ((HudModule) module).sample());
		}

		if (this.held != null) {
			drag(width, height);
		}

		HudModule over = this.held != null ? this.held : at(mouseX, mouseY);

		for (Module module : Client.MODULES) {
			if (module.on() && module instanceof HudModule hud) {
				int x = hud.left(width);
				int y = hud.top(height);
				int right = x + Math.round(hud.width * hud.zoom());
				int bottom = y + Math.round(hud.height * hud.zoom());
				gfx.push(x, y, hud.zoom());
				hud.paint(gfx);
				gfx.pop();
				boolean marked = hud == over || hud == this.selected;
				frame(gfx, x - 1, y - 1, right + 1, bottom + 1, marked ? Theme.current().bright : 0x40FFFFFF);
			}
		}

		if (over != null) {
			String text = over.name.get() + "  " + over.scale + " %";
			Label label = Label.of(text, Type.SMALL);
			int x = Math.max(2, Math.min(width - label.width - 14, over.left(width)));
			int y = over.top(height) > 18 ? over.top(height) - 17 : over.top(height) + Math.round(over.height * over.zoom()) + 4;
			Ui.sprite(gfx, "tag", x, y, label.width + 12, 13);
			label.left(gfx, x + 6, y + 6.5F, Ui.WHITE, false);
		}

		bar(gfx, width, height);
	}

	private static void frame(Gfx gfx, int left, int top, int right, int bottom, int argb) {
		gfx.fill(left, top, right, top + 1, argb);
		gfx.fill(left, bottom - 1, right, bottom, argb);
		gfx.fill(left, top + 1, left + 1, bottom - 1, argb);
		gfx.fill(right - 1, top + 1, right, bottom - 1, argb);
	}

	private int barX(int width) {
		return width / 2 - 110;
	}

	private int barY(int height) {
		return height - 36;
	}

	private void bar(Gfx gfx, int width, int height) {
		// Beim Ziehen aus dem Weg, damit darunter alles erreichbar ist.
		Ui.fade = this.held != null ? 0.2F : 1F;
		int x = barX(width);
		int y = barY(height);
		Ui.sprite(gfx, "window", x - 8, y - 22, 236, BAR + 30);
		Ui.center(gfx, T.t("Ziehen: verschieben  ·  Mausrad: Größe  ·  Rechtsklick: zurücksetzen", "Drag: move  ·  Wheel: size  ·  Right-click: reset"), Type.SMALL, width / 2F, y - 11F, 224, Ui.MUTED);
		button(gfx, x, y, 107, "soft", Icon.SLIDERS, T.t("Funktionen", "Modules"));
		button(gfx, x + 113, y, 107, "primary", Icon.CHECK, T.t("Fertig", "Done"));
		Ui.fade = 1F;
	}

	private void button(Gfx gfx, int x, int y, int width, String sprite, Icon icon, String text) {
		boolean hovered = inside(x, y, width);
		Ui.sprite(gfx, hovered ? sprite + "_hover" : sprite, x, y, width, 20);
		Label label = Label.of(text, Type.NORMAL);
		int start = x + (width - label.width - 14) / 2;
		icon.paint(gfx, start, y + 5, 10, Ui.INK);
		label.left(gfx, start + 14, y + 10F, Ui.INK, false);
	}

	private boolean inside(int x, int y, int width) {
		return this.mouseX >= x && this.mouseX < x + width && this.mouseY >= y && this.mouseY < y + 20;
	}

	/** Die oberste Anzeige unter der Maus. */
	private HudModule at(float x, float y) {
		int width = Client.game().guiWidth();
		int height = Client.game().guiHeight();

		for (int i = Client.MODULES.size() - 1; i >= 0; i--) {
			if (Client.MODULES.get(i) instanceof HudModule hud && hud.on()) {
				int left = hud.left(width);
				int top = hud.top(height);

				if (x >= left - 1 && y >= top - 1 && x < left + hud.width * hud.zoom() + 1 && y < top + hud.height * hud.zoom() + 1) {
					return hud;
				}
			}
		}

		return null;
	}

	private void drag(int width, int height) {
		int x = Math.round(this.mouseX - this.grabX);
		int y = Math.round(this.mouseY - this.grabY);
		int wide = Math.round(this.held.width * this.held.zoom());
		int tall = Math.round(this.held.height * this.held.zoom());
		this.lineX = this.lineY = -1;
		// Einrasten: Bildschirmrand, Mitte und die Kanten der anderen Anzeigen.
		x = snap(x, 6);
		x = snap(x, width - wide - 6);
		y = snap(y, 6);
		y = snap(y, height - tall - 6);

		for (Module module : Client.MODULES) {
			if (module != this.held && module.on() && module instanceof HudModule other) {
				int left = other.left(width);
				int right = left + Math.round(other.width * other.zoom());
				int top = other.top(height);
				int bottom = top + Math.round(other.height * other.zoom());
				x = snap(snap(x, left), right - wide);
				y = snap(snap(snap(y, bottom + 2), top - tall - 2), top);
			}
		}

		if (Math.abs(x + wide / 2 - width / 2) <= SNAP) {
			x = (width - wide) / 2;
			this.lineX = width / 2;
		}

		if (Math.abs(y + tall / 2 - height / 2) <= SNAP) {
			y = (height - tall) / 2;
			this.lineY = height / 2;
		}

		this.held.moveTo(x, y, width, height);
	}

	private static int snap(int value, int line) {
		return Math.abs(value - line) <= SNAP ? line : value;
	}

	@Override
	public void click(float x, float y, int button) {
		int width = Client.game().guiWidth();
		int height = Client.game().guiHeight();
		HudModule hud = at(x, y);
		this.mouseX = x;
		this.mouseY = y;

		if (button == 0 && inside(barX(width), barY(height), 107)) {
			Client.game().show(new Window());
		} else if (button == 0 && inside(barX(width) + 113, barY(height), 107)) {
			Client.game().closeScreen();
		} else if (hud != null && button == 1) {
			hud.resetPlace();
			Config.touch();
		} else {
			this.selected = hud;

			if (hud != null && button == 0) {
				this.held = hud;
				this.grabX = x - hud.left(width);
				this.grabY = y - hud.top(height);
			}
		}
	}

	@Override
	public void release() {
		if (this.held != null) {
			this.held = null;
			this.lineX = this.lineY = -1;
			Config.touch();
		}
	}

	@Override
	public void scroll(float x, float y, float amount) {
		HudModule hud = this.held != null ? this.held : at(x, y);

		if (hud != null) {
			int width = Client.game().guiWidth();
			int height = Client.game().guiHeight();
			int left = hud.left(width);
			int top = hud.top(height);
			hud.scale = Math.max(50, Math.min(250, hud.scale + (amount > 0F ? 5 : -5)));
			hud.moveTo(left, top, width, height);
			Config.touch();
		}
	}

	@Override
	public boolean key(String key, boolean control) {
		if (this.selected != null) {
			int width = Client.game().guiWidth();
			int height = Client.game().guiHeight();
			int dx = key.equals("key.keyboard.left") ? -1 : key.equals("key.keyboard.right") ? 1 : 0;
			int dy = key.equals("key.keyboard.up") ? -1 : key.equals("key.keyboard.down") ? 1 : 0;

			if (dx != 0 || dy != 0) {
				this.selected.moveTo(this.selected.left(width) + dx, this.selected.top(height) + dy, width, height);
				Config.touch();
				return true;
			}
		}

		if (key.equals("key.keyboard.escape") || key.equals(Client.game().menuKey())) {
			Client.game().closeScreen();
			return true;
		}

		return false;
	}

	@Override
	public void typed(String text) {
	}

	@Override
	public void closed() {
		if (open == this) {
			open = null;
		}

		// Anzeigen ohne echten Inhalt zeigten im Editor Beispiele.
		if (Client.game().inWorld()) {
			Client.MODULES.stream().filter(module -> module.on() && module instanceof HudModule).forEach(module -> ((HudModule) module).refresh());
		}

		Config.save();
	}
}
