package eu.codeflash.naviraclient;

/** Funktion mit einer Anzeige, die man im HUD-Editor verschieben und vergrößern kann. */
abstract class HudModule extends Module {
	static final int PAD = 5;
	static final int ROW = 14;

	/** Bezugspunkt: 0 links oder oben, 1 Mitte, 2 rechts oder unten. So bleibt die Anzeige bei jeder Fenstergröße am Rand. */
	int anchorX, anchorY;
	int offsetX, offsetY;
	/** In Prozent. */
	int scale = 100;
	private final int firstAnchorX, firstAnchorY, firstOffsetX, firstOffsetY;

	int width = 40;
	int height = ROW;
	/** Ob es gerade etwas zu zeigen gibt. */
	boolean visible = true;
	private int wait;

	HudModule(String id, Category category, Icon icon, boolean initial, int anchorX, int anchorY, int offsetX, int offsetY, T name, T info) {
		super(id, category, icon, initial, "", name, info);
		this.firstAnchorX = this.anchorX = anchorX;
		this.firstAnchorY = this.anchorY = anchorY;
		this.firstOffsetX = this.offsetX = offsetX;
		this.firstOffsetY = this.offsetY = offsetY;
	}

	final void resetPlace() {
		this.anchorX = this.firstAnchorX;
		this.anchorY = this.firstAnchorY;
		this.offsetX = this.firstOffsetX;
		this.offsetY = this.firstOffsetY;
		this.scale = 100;
	}

	final boolean placeIsDefault() {
		return this.anchorX == this.firstAnchorX && this.anchorY == this.firstAnchorY && this.offsetX == this.firstOffsetX
				&& this.offsetY == this.firstOffsetY && this.scale == 100;
	}

	final String place() {
		return this.anchorX + "," + this.anchorY + "," + this.offsetX + "," + this.offsetY + "," + this.scale;
	}

	final void place(String text) {
		resetPlace();
		String[] parts = text.split(",");

		if (parts.length != 5) {
			return;
		}

		try {
			this.anchorX = Math.max(0, Math.min(2, Integer.parseInt(parts[0])));
			this.anchorY = Math.max(0, Math.min(2, Integer.parseInt(parts[1])));
			this.offsetX = Integer.parseInt(parts[2]);
			this.offsetY = Integer.parseInt(parts[3]);
			this.scale = Math.max(50, Math.min(250, Integer.parseInt(parts[4])));
		} catch (NumberFormatException e) {
			resetPlace();
		}
	}

	final float zoom() {
		return this.scale / 100F;
	}

	final int left(int screen) {
		int size = Math.round(this.width * zoom());
		return clamp(this.anchorX * (screen - size) / 2 + this.offsetX, screen - size);
	}

	final int top(int screen) {
		int size = Math.round(this.height * zoom());
		return clamp(this.anchorY * (screen - size) / 2 + this.offsetY, screen - size);
	}

	private static int clamp(int value, int max) {
		return Math.max(0, Math.min(Math.max(0, max), value));
	}

	/** Setzt die Anzeige an eine Stelle und wählt den nächsten Bezugspunkt. */
	final void moveTo(int x, int y, int screenWidth, int screenHeight) {
		int freeWidth = Math.max(0, screenWidth - Math.round(this.width * zoom()));
		int freeHeight = Math.max(0, screenHeight - Math.round(this.height * zoom()));
		int left = clamp(x, freeWidth);
		int top = clamp(y, freeHeight);
		this.anchorX = left < freeWidth / 3 ? 0 : left > freeWidth * 2 / 3 ? 2 : 1;
		this.anchorY = top < freeHeight / 3 ? 0 : top > freeHeight * 2 / 3 ? 2 : 1;
		this.offsetX = left - this.anchorX * freeWidth / 2;
		this.offsetY = top - this.anchorY * freeHeight / 2;
	}

	/** So viele Ticks vergehen zwischen zwei Aktualisierungen. */
	int every() {
		return 2;
	}

	/** Rechnet Texte und Größe neu aus. Läuft nicht in jedem Bild, sondern höchstens zwanzigmal in der Sekunde. */
	abstract void refresh();

	/** Zeichnet ab 0/0. Hier wird nichts mehr berechnet. */
	abstract void paint(Gfx gfx);

	/** Beispielwerte für den Editor, wenn es gerade nichts zu zeigen gibt. */
	void sample() {
		refresh();
	}

	@Override
	final boolean ticks() {
		return true;
	}

	@Override
	void enabled() {
		this.wait = 0;
		super.enabled();
	}

	@Override
	void changed() {
		this.wait = 0;
	}

	@Override
	void tick() {
		if (--this.wait <= 0) {
			this.wait = every();
			refresh();
		}
	}

	static void box(Gfx gfx, int x, int y, int width, int height) {
		if (Config.background > 0) {
			Ui.sprite(gfx, "hud", x, y, width, height, Math.round(Config.background * 2.55F) << 24 | 0xFFFFFF);
		}
	}

	static void write(Gfx gfx, Label label, float x, float middle, int argb) {
		if (label != null) {
			label.left(gfx, x, middle, argb, Config.shadow);
		}
	}

	/** Anzeige aus einem Wert und einer kleinen Beschriftung. */
	abstract static class Value extends HudModule {
		private final String unit;
		private Label value;
		private Label label;

		Value(String id, Category category, Icon icon, boolean initial, int anchorX, int anchorY, int offsetX, int offsetY, String unit, T name, T info) {
			super(id, category, icon, initial, anchorX, anchorY, offsetX, offsetY, name, info);
			this.unit = unit;
		}

		/** Der Wert als Text oder {@code null}, wenn nichts gezeigt werden soll. */
		abstract String value();

		String example() {
			return "0";
		}

		int tint() {
			return Ui.INK;
		}

		String unit() {
			return this.unit;
		}

		@Override
		void refresh() {
			show(value());
		}

		@Override
		void sample() {
			String now = value();
			show(now == null ? example() : now);
		}

		private void show(String text) {
			this.visible = text != null;

			if (text != null) {
				this.value = Label.update(this.value, text, Type.NORMAL);
				this.label = Label.update(this.label, unit(), Type.SMALL);
				this.width = 2 * PAD + this.value.width + (this.label.width > 0 ? this.label.width + 3 : 0);
			}
		}

		@Override
		void paint(Gfx gfx) {
			box(gfx, 0, 0, this.width, this.height);
			write(gfx, this.value, PAD, ROW / 2F, tint());
			write(gfx, this.label, PAD + (this.value == null ? 0 : this.value.width) + 3, ROW / 2F + 0.5F, Ui.MUTED);
		}
	}
}
