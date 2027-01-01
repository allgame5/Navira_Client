package eu.codeflash.naviraclient;

import java.util.List;

/** Funktion mit einer Anzeige, die man im HUD-Editor verschieben, vergrößern und gestalten kann. */
abstract class HudModule extends Module {
	static final int PAD = 5;
	static final int ROW = 14;
	static final int MIN_SCALE = 50;
	static final int MAX_SCALE = 300;
	private static final float SHOW_SECONDS = 0.16F;
	private static final float PULSE_SECONDS = 0.28F;

	/** Seit dem letzten Bild vergangene Zeit, gleich für alle Anzeigen. */
	static float delta;
	/** Stil der Anzeige, die gerade gezeichnet wird. */
	private static Look look = Look.NAVIRA;
	private static int accent = 0xFFFFFFFF;
	private static float opacity = 1F;
	/** Beim Zeichnen der Auswahl: Verlaufskurven laufen nicht weiter. */
	static boolean still;

	/** Bezugspunkt: 0 links oder oben, 1 Mitte, 2 rechts oder unten. So bleibt die Anzeige bei jeder Fenstergröße am Rand. */
	int anchorX, anchorY;
	int offsetX, offsetY;
	/** In Prozent. */
	int scale = 100;
	private final int firstAnchorX, firstAnchorY, firstOffsetX, firstOffsetY;

	final Setting.Choice style = choice("look", "Design", "Design", Look.options());
	final Setting.Color tone = color("accent", "Akzentfarbe", "Accent color", Setting.Color.THEME);
	final Setting.Slider cover = percent("opacity", "Deckkraft der Fläche", "Background opacity", 0, 100, 100);
	/** Einstellungen, die jede Anzeige hat. Das Menü zeigt sie getrennt von den eigenen. */
	final List<Setting> styling = List.of(this.style, this.tone, this.cover);

	/** Größe des Inhalts ohne den Rand, den manche Stile brauchen. */
	int width = 40;
	int height = ROW;
	/** Ob es gerade etwas zu zeigen gibt. */
	boolean visible = true;
	private int wait;
	private float presence;
	private float pulse;

	HudModule(String id, Category category, Icon icon, boolean initial, int anchorX, int anchorY, int offsetX, int offsetY, T name, T info) {
		super(id, category, icon, initial, "", name, info);
		this.firstAnchorX = this.anchorX = anchorX;
		this.firstAnchorY = this.anchorY = anchorY;
		this.firstOffsetX = this.offsetX = offsetX;
		this.firstOffsetY = this.offsetY = offsetY;
	}

	// ---------------------------------------------------------------- Platz und Größe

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
			scale(Integer.parseInt(parts[4]));
		} catch (NumberFormatException e) {
			resetPlace();
		}
	}

	final void scale(int percent) {
		this.scale = Math.max(MIN_SCALE, Math.min(MAX_SCALE, percent));
	}

	final float zoom() {
		return this.scale / 100F;
	}

	final Look look() {
		return Look.values()[this.style.index];
	}

	/** Breite samt Rand des Stils. */
	final int fullWidth() {
		return this.width + (boxed() ? look().left + look().right : 0);
	}

	/** Breite und Höhe auf dem Bildschirm. */
	final int shownWidth() {
		return Math.round(fullWidth() * zoom());
	}

	final int shownHeight() {
		return Math.round(this.height * zoom());
	}

	final int left(int screen) {
		int free = screen - shownWidth();
		return clamp(this.anchorX * free / 2 + this.offsetX, free);
	}

	final int top(int screen) {
		int free = screen - shownHeight();
		return clamp(this.anchorY * free / 2 + this.offsetY, free);
	}

	private static int clamp(int value, int max) {
		return Math.max(0, Math.min(Math.max(0, max), value));
	}

	/** Setzt die Anzeige an eine Stelle und wählt den nächsten Bezugspunkt. */
	final void moveTo(int x, int y, int screenWidth, int screenHeight) {
		int freeWidth = Math.max(0, screenWidth - shownWidth());
		int freeHeight = Math.max(0, screenHeight - shownHeight());
		int left = clamp(x, freeWidth);
		int top = clamp(y, freeHeight);
		this.anchorX = left < freeWidth / 3 ? 0 : left > freeWidth * 2 / 3 ? 2 : 1;
		this.anchorY = top < freeHeight / 3 ? 0 : top > freeHeight * 2 / 3 ? 2 : 1;
		this.offsetX = left - this.anchorX * freeWidth / 2;
		this.offsetY = top - this.anchorY * freeHeight / 2;
	}

	// ---------------------------------------------------------------- Inhalt

	/** So viele Ticks vergehen zwischen zwei Aktualisierungen. */
	int every() {
		return 2;
	}

	/** Rechnet Texte und Größe neu aus. Läuft nicht in jedem Bild, sondern höchstens zwanzigmal in der Sekunde. */
	abstract void refresh();

	/** Zeichnet den Inhalt ab 0/0, die Fläche dahinter ist schon da. Hier wird nichts mehr berechnet. */
	abstract void paint(Gfx gfx);

	/** Ob die Anzeige eine Fläche als Ganzes hat. Die Tastenanzeige zeichnet jede Taste einzeln. */
	boolean boxed() {
		return true;
	}

	/** Beispielwerte für Menü und Editor, wenn es gerade nichts zu zeigen gibt. */
	void sample() {
		refresh();
	}

	/** Aktualisiert die Texte in der Schrift des gewählten Stils. {@code example}: notfalls mit Beispielwerten. */
	final void prepare(boolean example) {
		Label.pixel = look().pixel;

		if (example) {
			sample();
		} else {
			refresh();
		}

		Label.pixel = false;
	}

	/** Kurz größer werden, etwa bei einem neuen Treffer. */
	final void bump() {
		this.pulse = 1F;
	}

	@Override
	final boolean ticks() {
		return true;
	}

	@Override
	void enabled() {
		this.wait = 0;
		this.presence = 0F;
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
			prepare(false);
		}
	}

	// ---------------------------------------------------------------- Zeichnen

	/** Zeichnet die Anzeige an ihrem Platz. Sie blendet weich ein und aus. */
	final void draw(Gfx gfx, int screenWidth, int screenHeight) {
		if (!this.visible && this.presence <= 0F) {
			return;
		}

		float way = Config.animations ? delta / SHOW_SECONDS : 1F;
		this.presence = Ease.clamp(this.presence + (this.visible ? way : -way));

		if (this.presence <= 0F) {
			return;
		}

		float shown = Ease.smooth(this.presence);
		float grow = 0.9F + 0.1F * shown;

		if (this.pulse > 0F) {
			this.pulse = Config.animations ? Math.max(0F, this.pulse - delta / PULSE_SECONDS) : 0F;
			grow += 0.18F * Ease.smooth(this.pulse);
		}

		float zoom = zoom();
		// Aus der Mitte heraus wachsen, nicht aus der Ecke.
		float shift = (1F - grow) / 2F * zoom;
		Ui.fade = shown;
		gfx.push(left(screenWidth) + fullWidth() * shift, top(screenHeight) + this.height * shift, zoom * grow);
		render(gfx);
		gfx.pop();
		Ui.fade = 1F;
	}

	/** Fläche und Inhalt ab 0/0, ohne Platz, Größe und Bewegung. */
	final void render(Gfx gfx) {
		look = look();
		Label.pixel = look.pixel;
		surface(gfx);
		Label.pixel = false;
	}

	private void surface(Gfx gfx) {
		accent = this.tone.argb();
		opacity = this.cover.number / 100F * Config.background / 100F;

		if (boxed()) {
			look.paint(gfx, 0, 0, fullWidth(), this.height, accent, opacity);

			if (look.left > 0) {
				gfx.push(look.left, 0F, 1F);
				paint(gfx);
				gfx.pop();
				return;
			}
		}

		paint(gfx);
	}

	/** Eigene kleine Fläche im Stil der Anzeige. */
	static void box(Gfx gfx, int x, int y, int width, int height) {
		look.paint(gfx, x, y, width, height, accent, opacity);
	}

	/** Volle Form in der Akzentfarbe. */
	static void pressed(Gfx gfx, int x, int y, int width, int height, float strength) {
		look.shape(gfx, x, y, width, height, Ui.alpha(look == Look.GRADIENT ? 0xFFFFFFFF : accent, strength * (look == Look.GRADIENT ? 0.55F : 0.92F)));
	}

	static int accent() {
		return accent;
	}

	static int ink(int argb) {
		return look.ink(argb, accent);
	}

	static void write(Gfx gfx, Label label, float x, float middle, int argb) {
		if (label != null) {
			label.left(gfx, x, middle, ink(argb), Config.shadow || look.shadow);
		}
	}

	static void icon(Gfx gfx, Icon icon, int x, int y, int size, int argb) {
		icon.paint(gfx, x, y, size, ink(argb));
	}

	/** Balken mit hellem Rest dahinter, der einem Verlust langsam folgt. */
	static void bar(Gfx gfx, int x, int y, int width, int height, float part, float trail, int argb) {
		Ui.fill(gfx, x, y, width, height, look.track());
		int filled = Math.round(width * Ease.clamp(part));
		int behind = Math.round(width * Ease.clamp(trail));

		if (behind > filled) {
			Ui.fill(gfx, x + filled, y, behind - filled, height, ink(0xC0FFFFFF));
		}

		Ui.fill(gfx, x, y, filled, height, ink(argb));
	}

	/** Nähert sich dem Ziel unabhängig von der Bildrate. */
	static float follow(float value, float target, float speed) {
		return !Config.animations || Math.abs(target - value) < 0.002F ? target : value + (target - value) * (1F - (float) Math.exp(-speed * delta));
	}

	/** Anzeige aus Symbol, Wert und kleiner Beschriftung, auf Wunsch mit Verlaufskurve. */
	abstract static class Value extends HudModule {
		private static final int POINTS = 36;
		private static final int CURVE = 16;

		private final String unit;
		private final Setting.Toggle symbol = toggle("symbol", "Symbol", "Icon", true);
		private final Setting.Toggle curve;
		private final float[] history;
		private int filled;
		private int next;
		private float highest;
		private Label value;
		private Label label;

		Value(String id, Category category, Icon icon, boolean initial, int anchorX, int anchorY, int offsetX, int offsetY, String unit, boolean curve, T name, T info) {
			super(id, category, icon, initial, anchorX, anchorY, offsetX, offsetY, name, info);
			this.unit = unit;
			this.curve = curve ? toggle("curve", "Verlaufskurve", "History graph", false) : null;
			this.history = curve ? new float[POINTS] : null;
		}

		/** Der Wert als Text oder {@code null}, wenn nichts gezeigt werden soll. */
		abstract String value();

		/** Zahl für die Verlaufskurve. */
		float number() {
			return 0F;
		}

		/** Anteil für einen feinen Balken am unteren Rand, negativ ohne Balken. */
		float progress() {
			return -1F;
		}

		String example() {
			return "0";
		}

		int tint() {
			return Ui.INK;
		}

		/** Farbe des Symbols. */
		int symbolTint() {
			return accent();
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

			if (this.history != null && this.filled < POINTS) {
				// Noch kein Verlauf da: eine Kurve, an der man das Aussehen beurteilen kann.
				for (int i = 0; i < POINTS; i++) {
					this.history[i] = (float) (6.0 + 2.0 * Math.sin(i * 0.45) + Math.sin(i * 1.3));
				}

				this.next = 0;
				this.filled = POINTS;
				this.highest = 9F;
			}
		}

		private void show(String text) {
			this.visible = text != null;

			if (text == null) {
				return;
			}

			this.value = Label.update(this.value, text, Type.NORMAL);
			this.label = Label.update(this.label, unit(), Type.SMALL);
			this.width = 2 * PAD + (this.symbol.on ? 12 : 0) + this.value.width + (this.label.width > 0 ? this.label.width + 3 : 0);
			this.height = ROW;

			if (this.curve != null && this.curve.on) {
				this.width = Math.max(this.width, 2 * PAD + 2 * POINTS);
				this.height = ROW + CURVE + 3;
				if (!still) {
					this.history[this.next] = number();
					this.next = (this.next + 1) % POINTS;
					this.filled = Math.min(POINTS, this.filled + 1);
				}

				this.highest = 0F;

				for (float point : this.history) {
					this.highest = Math.max(this.highest, point);
				}
			}
		}

		@Override
		void paint(Gfx gfx) {
			if (this.value == null) {
				return;
			}

			int x = PAD;

			if (this.symbol.on) {
				icon(gfx, this.icon, x - 1, 3, 8, symbolTint());
				x += 11;
			}

			write(gfx, this.value, x, ROW / 2F, tint());
			write(gfx, this.label, x + this.value.width + 3, ROW / 2F + 0.5F, Ui.MUTED);
			float progress = progress();

			if (progress >= 0F) {
				Ui.fill(gfx, PAD, ROW - 2, this.width - 2 * PAD, 1, look.track());
				Ui.fill(gfx, PAD, ROW - 2, Math.round((this.width - 2 * PAD) * Ease.clamp(progress)), 1, ink(accent()));
			}

			if (this.curve != null && this.curve.on && this.highest > 0F) {
				int wide = (this.width - 2 * PAD) / POINTS;
				int left = this.width - PAD - POINTS * wide;
				int bottom = ROW + CURVE;
				int color = ink(accent());

				for (int i = 0; i < this.filled; i++) {
					float point = this.history[Math.floorMod(this.next - this.filled + i, POINTS)] / this.highest;
					int tall = Math.max(1, Math.round(point * CURVE));
					int at = left + (POINTS - this.filled + i) * wide;
					Ui.fill(gfx, at, bottom - tall, wide, 1, color);
					Ui.fill(gfx, at, bottom - tall + 1, wide, tall - 1, Ui.alpha(color, 0.28F));
				}
			}
		}
	}
}
