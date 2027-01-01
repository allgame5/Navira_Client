package eu.codeflash.naviraclient;

import java.util.ArrayList;
import java.util.List;

/** Anzeigen mit der Maus verschieben, an den Ecken größer ziehen und in einer kleinen Leiste gestalten. */
final class HudEditor implements View {
	private record Hit(float x, float y, float width, float height, Runnable action) {
		boolean contains(float px, float py) {
			return px >= this.x && py >= this.y && px < this.x + this.width && py < this.y + this.height;
		}
	}

	private static final int SNAP = 4;
	private static final int GRIP = 5;
	private static final int BAR = 22;

	/** Solange der Editor offen ist, zeichnet er die Anzeigen selbst. */
	static HudEditor open;

	private final List<Hit> hits = new ArrayList<>();
	private HudModule selected;
	private HudModule held;
	/** Gezogene Ecke: 0 oben links, 1 oben rechts, 2 unten links, 3 unten rechts, -1 keine. */
	private int corner = -1;
	private float fixedX, fixedY;
	private float grabX, grabY;
	private float mouseX, mouseY;
	private int lineX = -1, lineY = -1;
	private long refreshed;
	private long frame = System.nanoTime();

	HudEditor(HudModule selected) {
		open = this;
		this.selected = selected;
	}

	private static List<HudModule> shown() {
		List<HudModule> shown = new ArrayList<>();

		for (Module module : Client.MODULES) {
			if (module.on() && module instanceof HudModule hud) {
				shown.add(hud);
			}
		}

		return shown;
	}

	// ---------------------------------------------------------------- Zeichnen

	@Override
	public void frame(Gfx gfx, float mouseX, float mouseY) {
		int width = Client.game().guiWidth();
		int height = Client.game().guiHeight();
		long now = System.nanoTime();
		HudModule.delta = Math.min(0.1F, (now - this.frame) / 1.0E9F);
		this.frame = now;
		this.mouseX = mouseX;
		this.mouseY = mouseY;
		this.hits.clear();
		List<HudModule> modules = shown();
		gfx.fill(0, 0, width, height, 0x59080A10);
		guides(gfx, width, height);

		if (now - this.refreshed > 100_000_000L) {
			this.refreshed = now;
			modules.forEach(module -> module.prepare(true));
		}

		if (this.corner >= 0) {
			resize(width, height);
		} else if (this.held != null) {
			drag(modules, width, height);
		}

		HudModule over = this.held != null ? this.held : at(modules, mouseX, mouseY);

		for (HudModule hud : modules) {
			int x = hud.left(width);
			int y = hud.top(height);
			gfx.push(x, y, hud.zoom());
			hud.render(gfx);
			gfx.pop();

			if (hud != this.selected) {
				outline(gfx, x - 2, y - 2, x + hud.shownWidth() + 2, y + hud.shownHeight() + 2, hud == over ? Theme.current().bright : 0x2EFFFFFF);
			}
		}

		if (this.selected != null && this.selected.on()) {
			grips(gfx, this.selected, width, height);

			if (this.held == null) {
				tools(gfx, this.selected, width, height);
			}
		}

		if (over != null && over != this.selected) {
			name(gfx, over, width, height);
		}

		bottom(gfx, width, height);
	}

	/** Feines Raster in Dritteln und die Mittellinien. Beim Einrasten leuchtet die passende Linie. */
	private void guides(Gfx gfx, int width, int height) {
		for (int i = 1; i < 6; i++) {
			gfx.fill(width * i / 6, 0, width * i / 6 + 1, height, i == 3 ? 0x24FFFFFF : 0x0DFFFFFF);
		}

		for (int i = 1; i < 4; i++) {
			gfx.fill(0, height * i / 4, width, height * i / 4 + 1, i == 2 ? 0x24FFFFFF : 0x0DFFFFFF);
		}

		if (this.lineX >= 0) {
			gfx.fill(this.lineX, 0, this.lineX + 1, height, Theme.current().bright);
		}

		if (this.lineY >= 0) {
			gfx.fill(0, this.lineY, width, this.lineY + 1, Theme.current().bright);
		}
	}

	private static void outline(Gfx gfx, int left, int top, int right, int bottom, int argb) {
		gfx.fill(left, top, right, top + 1, argb);
		gfx.fill(left, bottom - 1, right, bottom, argb);
		gfx.fill(left, top + 1, left + 1, bottom - 1, argb);
		gfx.fill(right - 1, top + 1, right, bottom - 1, argb);
	}

	private void grips(Gfx gfx, HudModule hud, int width, int height) {
		int left = hud.left(width) - 2;
		int top = hud.top(height) - 2;
		int right = left + hud.shownWidth() + 4;
		int bottom = top + hud.shownHeight() + 4;
		outline(gfx, left, top, right, bottom, Theme.current().bright);

		for (int i = 0; i < 4; i++) {
			int x = i % 2 == 0 ? left : right - 1;
			int y = i < 2 ? top : bottom - 1;
			boolean active = this.corner == i || this.held == null && corner(hud, this.mouseX, this.mouseY) == i;
			int size = active ? 9 : 7;
			Ui.image(gfx, "textures/gui/dot.png", x - size / 2, y - size / 2, size, size, Theme.current().bright);
			Ui.image(gfx, "textures/gui/dot.png", x - size / 2 + 1, y - size / 2 + 1, size - 2, size - 2, Ui.WHITE);
		}

		if (this.corner >= 0) {
			Label label = Label.of(hud.scale + " %", Type.SMALL);
			int x = Math.max(2, Math.min(width - label.width - 14, (left + right - label.width) / 2 - 6));
			int y = top > 18 ? top - 16 : bottom + 4;
			Ui.sprite(gfx, "tag", x, y, label.width + 12, 13);
			label.left(gfx, x + 6, y + 6.5F, Ui.WHITE, false);
		}
	}

	private static void name(Gfx gfx, HudModule hud, int width, int height) {
		Label label = Label.of(hud.name.get(), Type.SMALL);
		int x = Math.max(2, Math.min(width - label.width - 14, hud.left(width)));
		int y = hud.top(height) > 18 ? hud.top(height) - 17 : hud.top(height) + hud.shownHeight() + 4;
		Ui.sprite(gfx, "tag", x, y, label.width + 12, 13);
		label.left(gfx, x + 6, y + 6.5F, Ui.WHITE, false);
	}

	/** Leiste an der ausgewählten Anzeige: Stil, Größe, Einstellungen, zurücksetzen, ausschalten. */
	private void tools(Gfx gfx, HudModule hud, int width, int height) {
		int wide = 232;
		int left = hud.left(width);
		int top = hud.top(height);
		int x = Math.max(4, Math.min(width - wide - 4, left + hud.shownWidth() / 2 - wide / 2));
		int y = top + hud.shownHeight() + 8;

		if (y + BAR > height - 46) {
			y = top - BAR - 8;
		}

		if (y < 4) {
			// Sehr hohe Anzeige: daneben statt darüber oder darunter.
			y = Math.max(4, Math.min(height - BAR - 50, top + 8));
			x = left > width / 2 ? Math.max(4, left - wide - 8) : Math.min(width - wide - 4, left + hud.shownWidth() + 8);
		}

		Ui.sprite(gfx, "window", x, y, wide, BAR);
		// Die Leiste selbst soll keine Klicks zur Anzeige dahinter durchlassen.
		this.hits.add(new Hit(x, y, wide, BAR, () -> { }));
		int place = x + 4;
		tool(gfx, place, y, Icon.BACK, false, () -> style(hud, -1));
		Ui.center(gfx, hud.look().title.get(), Type.NORMAL, place + 46F, y + BAR / 2F, 54, Ui.INK);
		next(gfx, place + 74, y, () -> style(hud, 1));
		place += 96;
		Ui.fill(gfx, place, y + 6, 1, BAR - 12, 0x26FFFFFF);
		place += 4;
		sign(gfx, place, y, "–", () -> scale(hud, -10));
		Ui.center(gfx, hud.scale + " %", Type.SMALL, place + 32F, y + BAR / 2F, 34, Ui.INK);
		sign(gfx, place + 47, y, "+", () -> scale(hud, 10));
		place += 68;
		Ui.fill(gfx, place, y + 6, 1, BAR - 12, 0x26FFFFFF);
		place += 3;
		tool(gfx, place, y, Icon.SLIDERS, false, () -> Client.game().show(new Window(hud)));
		tool(gfx, place + 19, y, Icon.UNDO, false, () -> {
			hud.resetPlace();
			hud.styling.forEach(Setting::reset);
			hud.changed();
			Config.touch();
		});
		tool(gfx, place + 38, y, Icon.CLOSE, true, () -> {
			Client.set(hud, false);
			this.selected = null;
		});
	}

	private void tool(Gfx gfx, int x, int y, Icon icon, boolean danger, Runnable action) {
		boolean hovered = inside(x, y + 2, 18, 18);

		if (hovered) {
			Ui.sprite(gfx, danger ? "danger_hover" : "field_hover", x, y + 2, 18, 18);
		}

		icon.paint(gfx, x + 4, y + 6, 10, hovered ? Ui.WHITE : danger ? Ui.DANGER : Ui.SOFT);
		this.hits.add(new Hit(x, y + 2, 18, 18, action));
	}

	private void sign(Gfx gfx, int x, int y, String text, Runnable action) {
		boolean hovered = inside(x, y + 2, 18, 18);

		if (hovered) {
			Ui.sprite(gfx, "field_hover", x, y + 2, 18, 18);
		}

		Ui.center(gfx, text, Type.HEAD, x + 9F, y + BAR / 2F, 16, hovered ? Ui.WHITE : Ui.SOFT);
		this.hits.add(new Hit(x, y + 2, 18, 18, action));
	}

	private void next(Gfx gfx, int x, int y, Runnable action) {
		boolean hovered = inside(x, y + 2, 18, 18);

		if (hovered) {
			Ui.sprite(gfx, "field_hover", x, y + 2, 18, 18);
		}

		Icon.NEXT.paint(gfx, x + 4, y + 6, 10, hovered ? Ui.WHITE : Ui.SOFT);
		this.hits.add(new Hit(x, y + 2, 18, 18, action));
	}

	private static void style(HudModule hud, int way) {
		hud.style.index = Math.floorMod(hud.style.index + way, Look.values().length);
		hud.changed();
		Config.touch();
	}

	/** Größer oder kleiner um die eigene Mitte. */
	private static void scale(HudModule hud, int by) {
		int width = Client.game().guiWidth();
		int height = Client.game().guiHeight();
		float centerX = hud.left(width) + hud.shownWidth() / 2F;
		float centerY = hud.top(height) + hud.shownHeight() / 2F;
		hud.scale(hud.scale + by);
		hud.moveTo(Math.round(centerX - hud.shownWidth() / 2F), Math.round(centerY - hud.shownHeight() / 2F), width, height);
		Config.touch();
	}

	private void bottom(Gfx gfx, int width, int height) {
		// Beim Ziehen aus dem Weg, damit darunter alles erreichbar ist.
		Ui.fade = this.held != null ? 0.15F : 1F;
		int x = width / 2 - 125;
		int y = height - 30;
		Ui.sprite(gfx, "window", x - 6, y - 17, 262, 43);
		Ui.center(gfx, T.t("Ziehen verschiebt  ·  Ecken und Mausrad ändern die Größe  ·  Rechtsklick: Einstellungen", "Drag to move  ·  Corners and wheel resize  ·  Right-click: settings"), Type.TINY, width / 2F, y - 8F, 252, Ui.MUTED);
		button(gfx, x, y, 122, "soft", Icon.SLIDERS, T.t("Funktionen", "Modules"), () -> Client.game().show(new Window()));
		button(gfx, x + 128, y, 122, "primary", Icon.CHECK, T.t("Fertig", "Done"), () -> Client.game().closeScreen());
		Ui.fade = 1F;
	}

	private void button(Gfx gfx, int x, int y, int width, String sprite, Icon icon, String text, Runnable action) {
		boolean hovered = inside(x, y, width, 20);
		Ui.sprite(gfx, hovered ? sprite + "_hover" : sprite, x, y, width, 20);
		Label label = Label.of(text, Type.NORMAL);
		int start = x + (width - label.width - 14) / 2;
		icon.paint(gfx, start, y + 5, 10, Ui.INK);
		label.left(gfx, start + 14, y + 10F, Ui.INK, false);
		this.hits.add(new Hit(x, y, width, 20, action));
	}

	private boolean inside(int x, int y, int width, int height) {
		return this.held == null && this.mouseX >= x && this.mouseX < x + width && this.mouseY >= y && this.mouseY < y + height;
	}

	// ---------------------------------------------------------------- Ziehen

	/** Die oberste Anzeige unter der Maus. */
	private static HudModule at(List<HudModule> modules, float x, float y) {
		int width = Client.game().guiWidth();
		int height = Client.game().guiHeight();

		for (int i = modules.size() - 1; i >= 0; i--) {
			HudModule hud = modules.get(i);
			int left = hud.left(width);
			int top = hud.top(height);

			if (x >= left - 2 && y >= top - 2 && x < left + hud.shownWidth() + 2 && y < top + hud.shownHeight() + 2) {
				return hud;
			}
		}

		return null;
	}

	private static int corner(HudModule hud, float x, float y) {
		int left = hud.left(Client.game().guiWidth()) - 2;
		int top = hud.top(Client.game().guiHeight()) - 2;

		for (int i = 0; i < 4; i++) {
			float cx = i % 2 == 0 ? left : left + hud.shownWidth() + 3;
			float cy = i < 2 ? top : top + hud.shownHeight() + 3;

			if (Math.abs(x - cx) <= GRIP && Math.abs(y - cy) <= GRIP) {
				return i;
			}
		}

		return -1;
	}

	/** Die gegenüberliegende Ecke bleibt stehen. */
	private void resize(int width, int height) {
		float wide = Math.abs(this.mouseX - this.fixedX) / this.held.fullWidth();
		float tall = Math.abs(this.mouseY - this.fixedY) / this.held.height;
		int percent = Math.round(Math.max(wide, tall) * 100F);
		// In Schritten von 5, dadurch sind glatte Größen leicht zu treffen.
		this.held.scale(Math.round(percent / 5F) * 5);
		int x = Math.round(this.corner % 2 == 0 ? this.fixedX - this.held.shownWidth() : this.fixedX);
		int y = Math.round(this.corner < 2 ? this.fixedY - this.held.shownHeight() : this.fixedY);
		this.held.moveTo(x, y, width, height);
	}

	private void drag(List<HudModule> modules, int width, int height) {
		int x = Math.round(this.mouseX - this.grabX);
		int y = Math.round(this.mouseY - this.grabY);
		int wide = this.held.shownWidth();
		int tall = this.held.shownHeight();
		this.lineX = this.lineY = -1;
		// Einrasten: Bildschirmrand, Mitte und die Kanten der anderen Anzeigen.
		x = snap(x, 6);
		x = snap(x, width - wide - 6);
		y = snap(y, 6);
		y = snap(y, height - tall - 6);

		for (HudModule other : modules) {
			if (other != this.held) {
				int left = other.left(width);
				int right = left + other.shownWidth();
				int top = other.top(height);
				int bottom = top + other.shownHeight();
				int beforeX = x, beforeY = y;
				x = snap(snap(x, left), right - wide);
				y = snap(snap(snap(y, bottom + 2), top - tall - 2), top);

				if (x != beforeX) {
					this.lineX = x == left ? left : right - 1;
				}

				if (y != beforeY) {
					this.lineY = y == top ? top : y > top ? bottom : top - 1;
				}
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

	// ---------------------------------------------------------------- Eingaben

	@Override
	public void click(float x, float y, int button) {
		int width = Client.game().guiWidth();
		int height = Client.game().guiHeight();
		this.mouseX = x;
		this.mouseY = y;

		if (button == 0) {
			int grip = this.selected != null && this.selected.on() ? corner(this.selected, x, y) : -1;

			if (grip >= 0) {
				this.held = this.selected;
				this.corner = grip;
				int left = this.held.left(width);
				int top = this.held.top(height);
				this.fixedX = grip % 2 == 0 ? left + this.held.shownWidth() : left;
				this.fixedY = grip < 2 ? top + this.held.shownHeight() : top;
				return;
			}

			for (int i = this.hits.size() - 1; i >= 0; i--) {
				if (this.hits.get(i).contains(x, y)) {
					this.hits.get(i).action.run();
					Client.game().sound("ui.button.click", 0.2F, 1F);
					return;
				}
			}
		}

		HudModule hud = at(shown(), x, y);

		if (button == 1 && hud != null) {
			Client.game().show(new Window(hud));
			return;
		}

		this.selected = hud;

		if (hud != null && button == 0) {
			this.held = hud;
			this.grabX = x - hud.left(width);
			this.grabY = y - hud.top(height);
		}
	}

	@Override
	public void release() {
		if (this.held != null) {
			this.held = null;
			this.corner = -1;
			this.lineX = this.lineY = -1;
			Config.touch();
		}
	}

	@Override
	public void scroll(float x, float y, float amount) {
		HudModule hud = this.held != null ? this.held : at(shown(), x, y);

		if (hud != null && this.corner < 0) {
			scale(hud, amount > 0F ? 5 : -5);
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

			if (key.equals("key.keyboard.tab")) {
				style(this.selected, 1);
				return true;
			}

			if (key.equals("key.keyboard.delete")) {
				Client.set(this.selected, false);
				this.selected = null;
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
		Client.refreshDisplays();
		Config.save();
	}
}
