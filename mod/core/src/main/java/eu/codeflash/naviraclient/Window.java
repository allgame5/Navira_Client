package eu.codeflash.naviraclient;

import java.text.DateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Das zentrale Menü mit allen Funktionen, Tasten, Profilen und Designs. */
final class Window implements View {
	enum Page {
		HOME(Icon.MONITOR, T.of("Start", "Home"), null),
		HUD(Icon.GRID, Module.Category.HUD.title, Module.Category.HUD),
		PVP(Module.Category.PVP.icon, Module.Category.PVP.title, Module.Category.PVP),
		VISUALS(Module.Category.VISUALS.icon, Module.Category.VISUALS.title, Module.Category.VISUALS),
		UTILITY(Module.Category.UTILITY.icon, Module.Category.UTILITY.title, Module.Category.UTILITY),
		PLAYERS(Icon.USERS, T.of("Spieler", "Players"), null),
		WAYPOINTS(Icon.FLAG, T.of("Wegpunkte", "Waypoints"), null),
		SCREENSHOTS(Icon.CAMERA, T.same("Screenshots"), null),
		KEYS(Icon.KEYBOARD, T.of("Tasten", "Keys"), null),
		PROFILES(Icon.USER, T.of("Profile", "Profiles"), null),
		DESIGN(Icon.PALETTE, T.same("Design"), null);

		final Icon icon;
		final T title;
		final Module.Category category;

		Page(Icon icon, T title, Module.Category category) {
			this.icon = icon;
			this.title = title;
			this.category = category;
		}
	}

	private interface Action {
		void run();
	}

	private record Hit(int x, int y, int width, int height, Action action, Action second) {
		boolean contains(float px, float py) {
			return px >= this.x && py >= this.y && px < this.x + this.width && py < this.y + this.height;
		}
	}

	private static final int WIDTH = 620;
	private static final int HEIGHT = 346;
	private static final int SIDE = 124;
	private static final int PAD = 14;
	private static final int CARD = 46;
	private static final int COLUMNS = 3;
	private static final int GAP = 6;
	private static final int ROW = 24;
	private static final int CONTROL = 168;
	private static final long CONFIRM_NANOS = 3_000_000_000L;

	private static final int STAGE = 82;
	private static final int ALL = 0, ENABLED = 1, FAVORITES = 2;
	private static final int OPTIONS = 0, LOOK = 1, PLACE = 2;
	/** Vorschläge auf der Startseite, solange es noch keine Favoriten gibt. */
	private static final String[] POPULAR = { "keystrokes", "togglesprint", "friendrequest", "blockinfo", "lowhealth", "zoom" };
	private static final long PLAYERS_NANOS = 1_000_000_000L;

	/** Beim nächsten Öffnen geht es dort weiter, wo man war. */
	private static Page last = Page.HOME;
	private static int filter;
	/** Solange das Menü offen ist, bleibt das HUD dahinter weg. */
	static Window open;

	private Page page;
	private Module module;
	/** Reiter in den Einstellungen einer Anzeige. */
	private int tab;
	private List<Game.Online> players = List.of();
	private long playersLoaded;
	private float scroll;
	private float scrollTarget;
	private int contentHeight;
	private int viewHeight = 1;

	private final List<Hit> hits = new ArrayList<>();
	private final Map<Object, Field> fields = new HashMap<>();
	private final Field search = new Field("", T.t("Suchen", "Search"), 30, text -> this.scrollTarget = 0F);
	private final Field newProfile = new Field("", T.t("Name des neuen Profils", "Name of the new profile"), 20, null);
	private final Field friend = new Field("", T.t("Spielername", "Player name"), 16, null);
	private final Field newPlace = new Field("", T.t("Name, z. B. Basis", "Name, e.g. Base"), 24, null);
	private Field focus;
	private Setting.Key capturing;
	private boolean capturingMenu;
	private Setting.Slider dragged;
	private int dragX, dragWidth;
	private boolean barDragged;
	private Object confirm;
	private long confirmed;
	private Pictures pictures;
	private String status = "";
	private int statusColor = Ui.MUTED;

	private final Setting.Slider background = new Setting.Slider("background", "Hintergrund der Anzeigen", "Background of displays", 0, 100, 5, 75, value -> value + " %");
	private final Setting.Toggle shadow = new Setting.Toggle("shadow", "Textschatten", "Text shadow", false);
	private final Setting.Toggle notifications = new Setting.Toggle("notifications", "Hinweise oben rechts", "Notifications at the top right", true);
	private final Setting.Toggle pause = new Setting.Toggle("pause", "Knopf im ESC-Menü", "Button in the pause menu", true);
	private final Setting.Toggle animations = new Setting.Toggle("animations", "Animationen", "Animations", true);

	private final long opened = System.nanoTime();
	/** Seit wann der jetzige Inhalt zu sehen ist. Die Karten gleiten nacheinander herein. */
	private long entered = System.nanoTime();
	private long sampled;
	/** Größe der gerade bearbeiteten Anzeige. */
	private final Setting.Slider size = new Setting.Slider("size", "Größe", "Size", HudModule.MIN_SCALE, HudModule.MAX_SCALE, 5, 100, value -> value + " %");
	private long frame = System.nanoTime();
	private float zoom = 1F;
	private float originX, originY;
	private int x, y;
	private float mouseX, mouseY;
	private float step;
	/** Ausschnitt, in dem gerade gezeichnet und geklickt werden darf. */
	private int clipTop = Integer.MIN_VALUE, clipBottom = Integer.MAX_VALUE;

	Window() {
		this(last);
	}

	Window(Page page) {
		open = this;
		open(page);
		this.background.number = Config.background;
		this.shadow.on = Config.shadow;
		this.notifications.on = Config.notifications;
		this.animations.on = Config.animations;
		this.pause.on = Config.pauseButton;

		for (Module each : Client.MODULES) {
			each.shown = each.on() ? 1F : 0F;
		}
	}

	/** Gleich mit den Einstellungen einer Funktion, etwa aus dem HUD-Editor. */
	Window(Module module) {
		this(page(module));
		this.module = module;
	}

	/** Gleich mit der Auswahl der Stile. */
	static Window look(Module module) {
		Window window = new Window(module);
		window.tab = LOOK;
		return window;
	}

	private static Page page(Module module) {
		for (Page page : Page.values()) {
			if (page.category == module.category) {
				return page;
			}
		}

		return Page.HUD;
	}

	private void open(Page page) {
		this.page = last = page;
		this.module = null;
		this.tab = OPTIONS;
		this.status = "";
		scrollBack();

		if (page == Page.SCREENSHOTS && this.pictures == null) {
			this.pictures = new Pictures();
		}
	}

	private void scrollBack() {
		this.entered = System.nanoTime();
		this.scroll = this.scrollTarget = 0F;
		this.confirm = null;
		this.capturing = null;
		this.capturingMenu = false;
	}

	// ---------------------------------------------------------------- Zeichnen

	@Override
	public void frame(Gfx gfx, float mouseX, float mouseY) {
		Game game = Client.game();
		long now = System.nanoTime();
		this.step = Math.min(0.1F, (now - this.frame) / 1.0E9F);
		this.frame = now;
		// Die Größe hängt am Bildschirm, nicht an der GUI-Größe. Halbe Schritte halten Schrift und Linien scharf.
		double gui = game.guiScale();
		double pixels = Math.min(game.guiWidth() * gui / (WIDTH + 20.0), game.guiHeight() * gui / (HEIGHT + 14.0));
		double unit = pixels >= 1.0 ? Math.floor(pixels * 2.0) / 2.0 : Math.max(0.5, pixels);
		this.zoom = (float) (unit / gui);
		float open = Config.animations ? Ease.out((now - this.opened) / 1.0E9F / 0.28F) : 1F;
		int screenWidth = Math.round(game.guiWidth() / this.zoom);
		int screenHeight = Math.round(game.guiHeight() / this.zoom);
		this.x = (screenWidth - WIDTH) / 2;
		this.y = (screenHeight - HEIGHT) / 2;
		this.originX = 0F;
		this.originY = (1F - open) * 10F * this.zoom;
		this.mouseX = mouseX / this.zoom;
		this.mouseY = mouseY / this.zoom;
		this.hits.clear();
		this.scroll += (this.scrollTarget - this.scroll) * (Config.animations ? 1F - (float) Math.exp(-18F * this.step) : 1F);
		Ui.fade = open;
		gfx.fill(0, 0, game.guiWidth(), game.guiHeight(), Ui.faded(0x70080A10));
		gfx.push(this.originX, this.originY, this.zoom);
		Ui.sprite(gfx, "window", this.x, this.y, WIDTH, HEIGHT);
		side(gfx);
		content(gfx);
		gfx.pop();
		Ui.fade = 1F;
	}

	private boolean over(int x, int y, int width, int height) {
		return this.mouseX >= x && this.mouseY >= y && this.mouseX < x + width && this.mouseY < y + height && this.mouseY >= this.clipTop && this.mouseY < this.clipBottom;
	}

	private void hit(int x, int y, int width, int height, Action action) {
		hit(x, y, width, height, action, null);
	}

	private void hit(int x, int y, int width, int height, Action action, Action second) {
		int top = Math.max(y, this.clipTop);
		int bottom = Math.min(y + height, this.clipBottom);

		if (bottom > top) {
			this.hits.add(new Hit(x, top, width, bottom - top, action, second));
		}
	}

	private void side(Gfx gfx) {
		int left = this.x + 10;
		int width = SIDE - 16;
		Ui.image(gfx, "textures/gui/mark.png", left + 2, this.y + 13, 18, 18, Ui.WHITE);
		Ui.left(gfx, "Navira", Type.HEAD, left + 26, this.y + 18F, 70, Ui.INK);
		Ui.left(gfx, "Client", Type.SMALL, left + 26, this.y + 28F, 70, Ui.MUTED);
		int top = this.y + 42;

		for (Page each : Page.values()) {
			if (each == Page.HUD || each == Page.PLAYERS || each == Page.KEYS) {
				Ui.fill(gfx, left + 4, top + 2, width - 8, 1, Ui.LINE);
				top += 6;
			}

			boolean selected = each == this.page && this.search.text().isEmpty();
			boolean hovered = over(left, top, width, 20);

			if (selected) {
				Ui.sprite(gfx, "primary", left, top, width, 20, Ui.alpha(Theme.current().accent, 0.32F));
				Ui.fill(gfx, left, top + 5, 2, 10, Theme.current().bright);
			} else if (hovered) {
				Ui.sprite(gfx, "field", left, top, width, 20);
			}

			each.icon.paint(gfx, left + 8, top + 5, 10, selected ? Theme.current().bright : hovered ? Ui.INK : Ui.MUTED);
			Ui.left(gfx, each.title.get(), Type.NORMAL, left + 24, top + 10F, width - 28, selected || hovered ? Ui.INK : Ui.SOFT);
			if (each.category != null) {
				Ui.right(gfx, String.valueOf(enabled(each.category)), Type.SMALL, left + width - 8, top + 10F, 20, selected ? Theme.current().bright : Ui.OFF);
			}

			hit(left, top, width, 20, () -> {
				this.search.set("");
				open(each);
			});
			top += 21;
		}

		button(gfx, left, this.y + HEIGHT - 32, width, 20, Icon.MOVE, T.t("HUD bearbeiten", "Edit HUD"), true, () -> Client.editHud(null));
	}

	private void content(Gfx gfx) {
		int left = this.x + SIDE + 4;
		int width = WIDTH - SIDE - 4 - PAD;
		int top = this.y + 12;
		boolean searching = !this.search.text().isBlank();
		int titleX = left;

		if (this.module != null && !searching) {
			small(gfx, left, top, Icon.BACK, Ui.INK, () -> {
				this.module = null;
				scrollBack();
			});
			titleX += 26;
		}

		String title = searching ? T.t("Suche", "Search") : this.module != null ? this.module.name.get() : this.page.title.get();
		Ui.left(gfx, title, Type.TITLE, titleX, top + 7F, 280, Ui.INK);
		Ui.left(gfx, subtitle(searching), Type.SMALL, titleX + 1, top + 21F, 300, Ui.MUTED);
		small(gfx, left + width - 20, top, Icon.CLOSE, Ui.INK, () -> Client.game().closeScreen());
		field(gfx, this.search, left + width - 24 - 140, top, 140, 20);

		if (this.search.text().isEmpty()) {
			Icon.SEARCH.paint(gfx, left + width - 24 - 16, top + 5, 10, Ui.OFF);
		} else {
			int clearX = left + width - 24 - 18;
			Icon.CLOSE.paint(gfx, clearX + 3, top + 6, 8, over(clearX, top, 16, 20) ? Ui.INK : Ui.MUTED);
			hit(clearX, top, 16, 20, () -> this.search.set(""));
		}

		int viewTop = this.y + 46;

		if (!searching && this.module != null) {
			viewTop = head(gfx, this.module, left, viewTop, width);
		} else if (!searching && this.page.category != null) {
			viewTop = filters(gfx, left, viewTop);
		}

		this.viewHeight = this.y + HEIGHT - 12 - viewTop;
		float limit = Math.max(0, this.contentHeight - this.viewHeight);
		this.scrollTarget = Math.max(0F, Math.min(limit, this.scrollTarget));
		this.clipTop = viewTop;
		this.clipBottom = viewTop + this.viewHeight;
		gfx.clip((int) Math.floor(left * this.zoom + this.originX) - 1, (int) Math.floor(viewTop * this.zoom + this.originY), (int) Math.ceil((left + width + PAD) * this.zoom + this.originX),
				(int) Math.ceil(this.clipBottom * this.zoom + this.originY));
		int start = viewTop - Math.round(this.scroll);
		int end;

		if (searching) {
			end = modules(gfx, left, start, width, null);
		} else if (this.module != null) {
			end = settings(gfx, left, start, width);
		} else {
			end = switch (this.page) {
				case HOME -> home(gfx, left, start, width);
				case PLAYERS -> players(gfx, left, start, width);
				case WAYPOINTS -> waypoints(gfx, left, start, width);
				case SCREENSHOTS -> screenshots(gfx, left, start, width);
				case KEYS -> keys(gfx, left, start, width);
				case PROFILES -> profiles(gfx, left, start, width);
				case DESIGN -> design(gfx, left, start, width);
				default -> modules(gfx, left, start, width, this.page.category);
			};
		}

		gfx.unclip();
		this.clipTop = Integer.MIN_VALUE;
		this.clipBottom = Integer.MAX_VALUE;
		this.contentHeight = end - start;
		bar(gfx, left + width + 5, viewTop, limit);
	}

	private String subtitle(boolean searching) {
		if (searching) {
			return T.t("Durchsucht alle ", "Searches all ") + Client.MODULES.size() + T.t(" Funktionen", " modules");
		}

		if (this.module != null) {
			return this.module.info.get();
		}

		if (this.page.category != null) {
			long all = Client.MODULES.stream().filter(each -> each.category == this.page.category).count();
			return enabled(this.page.category) + T.t(" von ", " of ") + all + T.t(" eingeschaltet", " enabled");
		}

		return switch (this.page) {
			case HOME -> T.t("Alles Wichtige auf einen Blick", "Everything important at a glance");
			case PLAYERS -> T.t("Wer hier Navira Client oder NaviraSOCIALS benutzt", "Who uses Navira Client or NaviraSOCIALS here");
			case WAYPOINTS -> T.t("Orte in dieser Welt", "Places in this world");
			case SCREENSHOTS -> T.t("Ein Klick öffnet das Bild", "Click a picture to open it");
			case KEYS -> T.t("Klicken und neue Taste drücken. Esc oder Rechtsklick entfernt sie", "Click and press a new key. Esc or right-click removes it");
			case PROFILES -> T.t("Jedes Profil merkt sich Funktionen, Plätze und Tasten", "Each profile remembers modules, positions and keys");
			default -> T.t("Gilt für alle Navira-Mods und den Launcher", "Applies to all Navira mods and the launcher");
		};
	}

	private static int enabled(Module.Category category) {
		int count = 0;

		for (Module each : Client.MODULES) {
			if (each.on() && (category == null || each.category == category)) {
				count++;
			}
		}

		return count;
	}

	/** Runder Schalter in einer Reihe. Gibt zurück, wo der nächste beginnt. */
	private int chip(Gfx gfx, int x, int y, String text, boolean selected, Action action) {
		Label label = Label.of(text, Type.SMALL);
		int width = label.width + 18;
		boolean hovered = over(x, y, width, 18);
		Ui.sprite(gfx, selected ? "primary" : hovered ? "soft_hover" : "soft", x, y, width, 18);
		label.left(gfx, x + 9, y + 9F, selected ? Ui.WHITE : hovered ? Ui.INK : Ui.SOFT, false);
		hit(x, y, width, 18, action);
		return x + width + 4;
	}

	private int filters(Gfx gfx, int left, int top) {
		String[] names = { T.t("Alle", "All"), T.t("Eingeschaltet", "Enabled"), T.t("Favoriten", "Favorites") };
		int x = left;

		for (int i = 0; i < names.length; i++) {
			int index = i;
			x = chip(gfx, x, top, names[i], filter == i, () -> {
				filter = index;
				scrollBack();
			});
		}

		return top + 24;
	}

	/** Bleibt beim Scrollen stehen: Vorschau, Reiter und der Schalter. */
	private int head(Gfx gfx, Module each, int left, int top, int width) {
		slide(each);

		if (each instanceof HudModule hud) {
			sample(hud);
			backdrop(gfx, left, top, width, STAGE);
			fit(gfx, hud, left, top, width, STAGE, 2F * hud.zoom());
			top += STAGE + GAP;
		} else if (each.previews) {
			backdrop(gfx, left, top, width, STAGE);
			each.preview(gfx, left + width / 2F, top + STAGE / 2F);
			top += STAGE + GAP;
		}

		int x = left;

		if (each instanceof HudModule) {
			String[] names = { T.t("Einstellungen", "Settings"), T.t("Design", "Design"), T.t("Platz und Taste", "Position and key") };

			for (int i = 0; i < names.length; i++) {
				int index = i;
				x = chip(gfx, x, top, names[i], this.tab == i, () -> {
					this.tab = index;
					scrollBack();
				});
			}
		}

		int right = left + width;
		Label state = Label.of(each.on() ? T.t("Eingeschaltet", "Enabled") : T.t("Ausgeschaltet", "Disabled"), Type.SMALL);
		Ui.toggle(gfx, right - 20, top + 4, each.shown);
		state.left(gfx, right - 26 - state.width, top + 9F, each.on() ? Ui.INK : Ui.MUTED, false);
		hit(right - 30 - state.width, top, 30 + state.width, 18, () -> switchModule(each));
		star(gfx, each, right - 46 - state.width, top + 4);
		return top + 24;
	}

	private void star(Gfx gfx, Module each, int x, int y) {
		boolean favorite = Config.FAVORITES.contains(each.id);
		boolean hovered = over(x - 2, y - 2, 14, 14);
		Icon.STAR.paint(gfx, x, y, 10, favorite ? Ui.YELLOW : hovered ? Ui.INK : Ui.OFF);
		hit(x - 2, y - 2, 14, 14, () -> Config.favorite(each));
	}

	// ---------------------------------------------------------------- Startseite

	private int home(Gfx gfx, int left, int top, int width) {
		if (seen(top, 70)) {
			Ui.picture(gfx, "textures/gui/ui/theme_" + Theme.current().key + ".png", 512, 320, left, top, width, 70, 0.35F);
			Ui.sprite(gfx, "ring", left, top, width, 70);
			String skin = Client.game().skin();
			Ui.sprite(gfx, "window", left + 12, top + 13, 44, 44);

			if (skin.isEmpty()) {
				Ui.image(gfx, "textures/gui/mark.png", left + 20, top + 21, 28, 28, Ui.WHITE);
			} else {
				face(gfx, skin, left + 18, top + 19, 32);
			}

			Ui.left(gfx, T.t("Hallo, ", "Hi, ") + Client.game().playerName(), Type.TITLE, left + 68, top + 24F, 210, Ui.WHITE);
			Ui.left(gfx, enabled(null) + T.t(" von ", " of ") + Client.MODULES.size() + T.t(" Funktionen an", " modules on") + "  ·  " + T.t("Profil ", "Profile ") + Config.profile, Type.SMALL, left + 69, top + 40F, 230, 0xE6EEF2FA);

			if (Social.installed()) {
				Ui.left(gfx, Social.ready() ? Social.count() + T.t(Social.count() == 1 ? " Freund in NaviraSOCIALS" : " Freunde in NaviraSOCIALS", Social.count() == 1 ? " friend in NaviraSOCIALS" : " friends in NaviraSOCIALS") : T.t("NaviraSOCIALS ist nicht verbunden", "NaviraSOCIALS is not connected"), Type.SMALL, left + 69, top + 51F, 230, 0xB3EEF2FA);
			}

			button(gfx, left + width - 132, top + 13, 120, 20, Icon.USERS, T.t("Freund hinzufügen", "Add friend"), true, () -> open(Page.PLAYERS));
			button(gfx, left + width - 132, top + 37, 120, 20, Icon.PALETTE, T.t("Design ändern", "Change design"), false, () -> open(Page.DESIGN));
		}

		top = heading(gfx, T.t("Pakete", "Presets"), left, top + 74, width);
		Presets[] presets = Presets.values();
		int wide = (width - (presets.length - 1) * GAP) / presets.length;

		for (int i = 0; i < presets.length; i++) {
			Presets preset = presets[i];
			int x = left + i * (wide + GAP);
			boolean active = preset.active();
			boolean hovered = over(x, top, wide, 36);
			Ui.sprite(gfx, hovered ? "soft_hover" : "soft", x, top, wide, 36);

			if (active) {
				Ui.sprite(gfx, "ring_on", x, top, wide, 36);
			}

			preset.icon.paint(gfx, x + 10, top + 11, 14, active ? Theme.current().bright : Ui.SOFT);
			Ui.left(gfx, preset.title.get(), Type.NORMAL, x + 32, top + 13F, wide - 38, Ui.INK);
			Ui.left(gfx, preset.info.get(), Type.TINY, x + 32, top + 24F, wide - 38, Ui.MUTED);
			hit(x, top, wide, 36, () -> {
				boolean done = preset.use();
				this.fields.clear();
				Notifications.show(preset.icon, preset.title.get(), done ? T.t("Eigenes Profil, dein altes bleibt erhalten", "Its own profile, your old one is kept") : T.t("Lösche zuerst ein Profil, mehr als 12 gehen nicht", "Delete a profile first, 12 is the limit"), done ? Theme.current().bright : Ui.DANGER);
			});
		}

		top += 40;
		List<Module> shown = new ArrayList<>();

		for (Module each : Client.MODULES) {
			if (Config.FAVORITES.contains(each.id)) {
				shown.add(each);
			}
		}

		boolean none = shown.isEmpty();

		if (none) {
			for (String id : POPULAR) {
				shown.add(Client.module(id));
			}
		}

		top = heading(gfx, none ? T.t("Beliebt", "Popular") : T.t("Favoriten", "Favorites"), left, top, width);

		if (none) {
			Ui.right(gfx, T.t("Der Stern an jeder Funktion legt sie hier ab", "The star on any module puts it here"), Type.SMALL, left + width, top - 11F, 220, Ui.MUTED);
		}

		return cards(gfx, shown, left, top, width);
	}

	private static void face(Gfx gfx, String skin, int x, int y, int size) {
		// Gesicht und darüber die zweite Schicht mit Haaren oder Helm.
		gfx.part(skin, x, y, size, size, 8F, 8F, 8, 8, 64, 64, Ui.faded(Ui.WHITE));
		gfx.part(skin, x, y, size, size, 40F, 8F, 8, 8, 64, 64, Ui.faded(Ui.WHITE));
	}

	// ---------------------------------------------------------------- Spieler

	private int players(Gfx gfx, int left, int top, int width) {
		field(gfx, this.friend, left, top, width - 146, 20);
		button(gfx, left + width - 140, top, 140, 20, Icon.PLUS, T.t("Anfrage schicken", "Send request"), true, this::addFriend);
		top += 26;

		if (!Social.installed()) {
			Ui.sprite(gfx, "soft", left, top, width, ROW);
			Icon.ALERT.paint(gfx, left + 9, top + 7, 10, Ui.YELLOW);
			Ui.left(gfx, T.t("Für Freundschaftsanfragen brauchst du die Mod NaviraSOCIALS", "Friend requests need the mod NaviraSOCIALS"), Type.NORMAL, left + 26, top + ROW / 2F, width - 34, Ui.INK);
			top += ROW + GAP;
		} else if (!Social.ready()) {
			Ui.sprite(gfx, "soft", left, top, width, ROW);
			Icon.WIFI.paint(gfx, left + 9, top + 7, 10, Ui.YELLOW);
			Ui.left(gfx, T.t("NaviraSOCIALS ist gerade nicht verbunden", "NaviraSOCIALS is not connected right now"), Type.NORMAL, left + 26, top + ROW / 2F, width - 34, Ui.INK);
			top += ROW + GAP;
		}

		if (System.nanoTime() - this.playersLoaded > PLAYERS_NANOS) {
			this.playersLoaded = System.nanoTime();

			// Ist das Logo aus, läuft die Liste der Navira-Spieler nur, solange diese Seite offen ist.
			if (!VisualModules.BADGE.on() && !Client.game().serverAddress().isEmpty()) {
				Link.players().watch(false);
			}

			this.players = friendly(Client.game().online());
		}

		if (!Link.KNOWS_PLAYERS && !Client.game().serverAddress().isEmpty()) {
			Ui.sprite(gfx, "soft", left, top, width, ROW);
			Icon.ALERT.paint(gfx, left + 9, top + 7, 10, Ui.YELLOW);
			Ui.left(gfx, T.t("Andere mit Navira Client erkennt die Mod nur zusammen mit NaviraCORE", "Recognizing others with Navira Client needs the mod NaviraCORE"), Type.NORMAL, left + 26, top + ROW / 2F, width - 34, Ui.INK);
			top += ROW + GAP;
		}

		if (this.players.isEmpty()) {
			Ui.center(gfx, T.t("Hier benutzt gerade niemand sonst Navira Client oder NaviraSOCIALS", "Nobody else here uses Navira Client or NaviraSOCIALS"), Type.NORMAL, left + width / 2F, top + 40F, width, Ui.MUTED);
			return top + 60;
		}

		int wide = (width - GAP) / 2;

		for (int i = 0; i < this.players.size(); i++) {
			int x = left + i % 2 * (wide + GAP);
			int y = top + i / 2 * 36;

			if (seen(y, 30)) {
				player(gfx, this.players.get(i), x, y, wide);
			}
		}

		return top + (this.players.size() + 1) / 2 * 36;
	}

	/** Nur wer Navira Client oder NaviraSOCIALS benutzt. Offene Anfragen an mich stehen oben. */
	private static List<Game.Online> friendly(List<Game.Online> all) {
		java.util.Set<java.util.UUID> users = Social.users(all.stream().map(each -> each.id).toList());
		List<Game.Online> shown = new ArrayList<>();

		for (Game.Online each : all) {
			Social.Relation relation = Social.of(each.name);
			each.socials = relation != Social.Relation.NONE || users.contains(each.id);

			if (each.navira || each.socials) {
				shown.add(each);
			}
		}

		shown.sort(java.util.Comparator.comparing(each -> Social.of(each.name) != Social.Relation.RECEIVED));
		return shown;
	}

	private void player(Gfx gfx, Game.Online each, int x, int y, int width) {
		Ui.sprite(gfx, over(x, y, width, 30) ? "soft_hover" : "soft", x, y, width, 30);

		if (each.skin.isEmpty()) {
			Icon.USER.paint(gfx, x + 9, y + 7, 16, Ui.MUTED);
		} else {
			face(gfx, each.skin, x + 7, y + 6, 18);
		}

		Label name = Label.of(each.name, Type.NORMAL);
		int space = width - 32 - 92;
		name.left(gfx, x + 32, y + 11F, space - 14, Ui.INK);

		if (each.navira) {
			VisualModules.BADGE.logo(gfx, x + 36 + Math.min(space - 14, name.width), y + 6, 9);
		}

		Ui.left(gfx, each.ping + " ms" + (each.navira ? "  ·  Navira Client" : "  ·  NaviraSOCIALS"), Type.TINY, x + 32, y + 21F, space, each.ping < 100 ? Ui.GREEN : each.ping < 200 ? Ui.YELLOW : Ui.DANGER);
		int right = x + width - 6;

		if (!Social.ready()) {
			return;
		}

		Social.Relation relation = Social.of(each.name);

		if (relation == Social.Relation.FRIEND || relation == Social.Relation.SENT) {
			boolean friends = relation == Social.Relation.FRIEND;
			(friends ? Icon.HEART : Icon.CLOCK).paint(gfx, right - 10, y + 10, 9, friends ? Ui.GREEN : Ui.MUTED);
			Ui.right(gfx, friends ? T.t("Befreundet", "Friends") : T.t("Angefragt", "Requested"), Type.SMALL, right - 14, y + 15F, 70, friends ? Ui.GREEN : Ui.MUTED);
			return;
		}

		boolean received = relation == Social.Relation.RECEIVED;
		button(gfx, right - 84, y + 6, 84, 18, received ? Icon.CHECK : Icon.PLUS, received ? T.t("Annehmen", "Accept") : T.t("Anfragen", "Add friend"), received, () -> Social.add(each.name));
	}

	private void addFriend() {
		String name = this.friend.text().strip();

		if (name.matches("[A-Za-z0-9_]{1,16}")) {
			Social.add(name);
			this.friend.set("");
			this.focus = null;
		}
	}

	private void bar(Gfx gfx, int x, int top, float limit) {
		if (limit <= 0F) {
			this.barDragged = false;
			return;
		}

		int size = Math.max(20, this.viewHeight * this.viewHeight / Math.max(1, this.contentHeight));
		int place = top + Math.round((this.viewHeight - size) * this.scroll / limit);
		boolean active = this.barDragged || over(x - 3, top, 9, this.viewHeight);

		if (this.barDragged) {
			this.scrollTarget = this.scroll = Math.max(0F, Math.min(limit, (this.mouseY - top - size / 2F) / Math.max(1, this.viewHeight - size) * limit));
		}

		Ui.fill(gfx, x, place, 3, size, active ? 0x66FFFFFF : 0x2EFFFFFF);
		hit(x - 3, top, 9, this.viewHeight, () -> this.barDragged = true);
	}

	/** Nur sichtbare Zeilen zeichnen. */
	private boolean seen(int y, int height) {
		return y + height > this.clipTop && y < this.clipBottom;
	}

	private int modules(Gfx gfx, int left, int top, int width, Module.Category category) {
		String wanted = this.search.text().strip().toLowerCase(Locale.ROOT);
		List<Module> shown = new ArrayList<>();

		for (Module each : Client.MODULES) {
			if (category == null ? matches(each, wanted) : each.category == category && (filter == ALL || filter == ENABLED && each.on() || filter == FAVORITES && Config.FAVORITES.contains(each.id))) {
				shown.add(each);
			}
		}

		if (shown.isEmpty()) {
			String text = category == null ? T.t("Nichts gefunden", "Nothing found") : filter == FAVORITES ? T.t("Klicke auf den Stern an einer Funktion, dann steht sie hier", "Click the star on a module to put it here") : T.t("Hier ist noch nichts eingeschaltet", "Nothing enabled here yet");
			Ui.center(gfx, text, Type.NORMAL, left + width / 2F, top + 60F, width, Ui.MUTED);
			return top + 80;
		}

		return cards(gfx, shown, left, top, width);
	}

	private int cards(Gfx gfx, List<Module> shown, int left, int top, int width) {
		int wide = (width - (COLUMNS - 1) * GAP) / COLUMNS;

		for (int i = 0; i < shown.size(); i++) {
			int cardX = left + i % COLUMNS * (wide + GAP);
			int cardY = top + i / COLUMNS * (CARD + GAP);

			if (seen(cardY, CARD)) {
				float in = entrance(i);
				float before = Ui.fade;
				Ui.fade = before * in;
				gfx.push(0F, (1F - in) * 10F, 1F);
				card(gfx, shown.get(i), cardX, cardY, wide);
				gfx.pop();
				Ui.fade = before;
			}
		}

		return top + (shown.size() + COLUMNS - 1) / COLUMNS * (CARD + GAP);
	}

	/** Von 0 bis 1, für jede weitere Karte etwas später. */
	private float entrance(int index) {
		return Config.animations ? Ease.out(((System.nanoTime() - this.entered) / 1.0E9F - Math.min(index, 14) * 0.022F) / 0.32F) : 1F;
	}

	private static boolean matches(Module module, String wanted) {
		return (module.name.german() + " " + module.name.english() + " " + module.info.get()).toLowerCase(Locale.ROOT).contains(wanted);
	}

	private void card(Gfx gfx, Module each, int x, int y, int width) {
		boolean hovered = over(x, y, width, CARD);
		slide(each);
		Ui.sprite(gfx, hovered ? "soft_hover" : "soft", x, y, width, CARD);

		if (each.shown > 0F) {
			Ui.sprite(gfx, "primary", x, y, width, CARD, Ui.alpha(Theme.current().accent, 0.13F * each.shown));
		}

		Ui.sprite(gfx, "inset", x + 7, y + 7, 20, 20);

		if (each.shown > 0F) {
			Ui.sprite(gfx, "primary", x + 7, y + 7, 20, 20, Ui.alpha(Theme.current().accent, each.shown));
		}

		each.icon.paint(gfx, x + 12, y + 12, 10, each.on() ? Ui.WHITE : Ui.MUTED);
		List<String> name = Ui.wrap(each.name.get(), Type.NORMAL, width - 33 - 30, 2);

		for (int i = 0; i < name.size(); i++) {
			Ui.left(gfx, name.get(i), Type.NORMAL, x + 33, y + (name.size() == 1 ? 17F : 12F + i * 10F), width - 33 - 30, Ui.INK);
		}

		// Regler und Stern brauchen nur unter der Maus Platz. Zu lange Beschreibungen stehen ganz in den Einstellungen.
		boolean favorite = Config.FAVORITES.contains(each.id);
		int space = width - (hovered ? 42 : favorite ? 26 : 16);
		Ui.left(gfx, Ui.wrap(each.info.get(), Type.TINY, space, 1).get(0), Type.TINY, x + 8, y + 37F, space, Ui.MUTED);
		Ui.toggle(gfx, x + width - 27, y + 8, each.shown);
		Action details = () -> {
			this.module = each;
			this.search.set("");
			this.page = last = page(each);
			this.tab = OPTIONS;
			scrollBack();
		};

		hit(x, y, width, CARD, details, () -> switchModule(each));
		hit(x + width - 34, y, 34, 26, () -> switchModule(each));

		if (hovered || favorite) {
			star(gfx, each, x + width - 15, y + 31);
		}

		if (hovered) {
			Icon.SLIDERS.paint(gfx, x + width - 29, y + 31, 9, Ui.INK);
		}
	}

	private void slide(Module each) {
		float target = each.on() ? 1F : 0F;
		float way = Config.animations ? this.step / 0.13F : 1F;
		each.shown = target > each.shown ? Math.min(target, each.shown + way) : Math.max(target, each.shown - way);
	}

	private void switchModule(Module each) {
		Client.set(each, !each.on());
	}

	// ---------------------------------------------------------------- Einstellungen einer Funktion

	private int settings(Gfx gfx, int left, int top, int width) {
		Module each = this.module;
		Action changed = () -> {
			each.changed();
			Config.touch();
		};
		List<Setting> styling = each instanceof HudModule hud ? hud.styling : List.of();

		for (Setting setting : this.tab == OPTIONS ? each.settings : List.<Setting>of()) {
			if (setting == each.pictured) {
				top = pictures(gfx, each, left, top, width, changed);
			} else if (!styling.contains(setting)) {
				top = row(gfx, setting, left, top, width, changed);
			}
		}

		if (this.tab == OPTIONS && each instanceof HudModule && each.settings.size() == styling.size()) {
			Ui.center(gfx, T.t("Hier gibt es nichts einzustellen. Aussehen und Platz findest du in den anderen Reitern", "Nothing to set here. See the other tabs for look and position"), Type.NORMAL, left + width / 2F, top + 30F, width - 20, Ui.MUTED);
			return top + 50;
		}

		if (this.tab == OPTIONS && each instanceof HudModule) {
			return top;
		}

		if (this.tab == LOOK && each instanceof HudModule hud) {
			top = gallery(gfx, hud, left, top, width, hud.style.index, index -> {
				hud.style.index = index;
				changed.run();
			});
			button(gfx, left, top, 190, 20, Icon.LAYERS, T.t("Für alle Anzeigen übernehmen", "Apply to all displays"), false, () -> {
				styleAll(hud.style.index);
				Notifications.show(Icon.PALETTE, hud.look().title.get(), T.t("Gilt jetzt für alle Anzeigen", "Now used by all displays"), Theme.current().bright);
			});
			top += 26;
			top = row(gfx, hud.tone, left, top, width, changed);
			return row(gfx, hud.cover, left, top, width, changed);
		}

		if (each instanceof HudModule hud) {
			this.size.number = hud.scale;
			top = row(gfx, this.size, left, top, width, () -> {
				hud.scale(this.size.number);
				Config.touch();
			});
		}

		top = row(gfx, each.key, left, top, width, Config::touch);
		int buttons = left;

		if (each instanceof HudModule) {
			button(gfx, buttons, top + 2, 130, 20, Icon.MOVE, T.t("Platz ändern", "Change position"), false, () -> {
				if (!each.on()) {
					Client.set(each, true);
				}

				Client.editHud((HudModule) each);
			});
			buttons += 136;
		}

		button(gfx, buttons, top + 2, 130, 20, Icon.UNDO, T.t("Zurücksetzen", "Reset"), false, () -> {
			each.settings.forEach(Setting::reset);
			each.key.reset();
			this.fields.clear();

			if (each instanceof HudModule hud) {
				hud.resetPlace();
			}

			each.changed();
			Config.touch();
		});
		return top + 26;
	}

	private int heading(Gfx gfx, String text, int left, int top, int width) {
		Ui.left(gfx, text, Type.HEAD, left, top + 9F, width, Ui.INK);
		return top + 20;
	}

	private static void backdrop(Gfx gfx, int left, int top, int width, int tall) {
		Ui.picture(gfx, "textures/gui/ui/theme_" + Theme.current().key + ".png", 512, 320, left, top, width, tall, 0.12F);
		Ui.sprite(gfx, "ring", left, top, width, tall);
	}

	/** Auswahl aus kleinen Bildern, etwa die Formen des Logos. */
	private int pictures(Gfx gfx, Module each, int left, int top, int width, Action changed) {
		Setting.Choice choice = each.pictured;
		int columns = 6;
		int wide = (width - (columns - 1) * GAP) / columns;
		int tall = 44;

		for (int i = 0; i < choice.keys.length; i++) {
			int index = i;
			int x = left + i % columns * (wide + GAP);
			int y = top + i / columns * (tall + GAP);

			if (!seen(y, tall)) {
				continue;
			}

			boolean selected = i == choice.index;
			boolean hovered = over(x, y, wide, tall);
			Ui.sprite(gfx, hovered || selected ? "soft_hover" : "soft", x, y, wide, tall);

			if (selected) {
				Ui.sprite(gfx, "ring_on", x, y, wide, tall);
			}

			each.picture(gfx, i, x + wide / 2, y + 17);
			Ui.center(gfx, choice.names[i].get(), Type.SMALL, x + wide / 2F, y + tall - 8.5F, wide - 6, selected ? Ui.WHITE : Ui.SOFT);
			hit(x, y, wide, tall, () -> {
				choice.index = index;
				changed.run();
			});
		}

		return top + (choice.keys.length + columns - 1) / columns * (tall + GAP);
	}

	/** Alle Stile, gezeichnet mit der echten Anzeige. */
	private int gallery(Gfx gfx, HudModule hud, int left, int top, int width, int chosen, java.util.function.IntConsumer choose) {
		Look[] looks = Look.values();
		int wide = (width - 4 * GAP) / 5;
		int tall = 56;
		sample(hud);

		for (int i = 0; i < looks.length; i++) {
			int index = i;
			int x = left + i % 5 * (wide + GAP);
			int y = top + i / 5 * (tall + GAP);

			if (!seen(y, tall)) {
				continue;
			}

			boolean selected = i == chosen;
			boolean hovered = over(x, y, wide, tall);
			Ui.picture(gfx, "textures/gui/ui/theme_" + Theme.current().key + ".png", 512, 320, x, y, wide, tall, hovered || selected ? 0.05F : 0.3F);
			int before = hud.style.index;
			hud.style.index = i;

			// Die Schrift von Minecraft ist breiter, dafür muss die Anzeige neu rechnen.
			if (looks[i].pixel != looks[before].pixel) {
				HudModule.still = true;
				hud.prepare(true);
				fit(gfx, hud, x, y, wide, tall - 13, hovered ? 1.12F : 1F);
				hud.style.index = before;
				hud.prepare(true);
				HudModule.still = false;
			} else {
				fit(gfx, hud, x, y, wide, tall - 13, hovered ? 1.12F : 1F);
				hud.style.index = before;
			}

			Ui.sprite(gfx, selected ? "ring_on" : hovered ? "ring_hover" : "ring", x, y, wide, tall);
			Label name = Label.of(looks[i].title.get(), Type.SMALL);
			Ui.sprite(gfx, selected ? "tag" : "hud", x + (wide - name.width) / 2 - 5, y + tall - 14, name.width + 10, 11);
			name.left(gfx, x + (wide - name.width) / 2F, y + tall - 8.5F, selected ? Ui.WHITE : Ui.INK, false);
			hit(x, y, wide, tall, () -> choose.accept(index));
		}

		return top + (looks.length + 4) / 5 * (tall + GAP);
	}

	/** Mittig in eine Fläche, höchstens so groß wie {@code most}. */
	private static void fit(Gfx gfx, HudModule hud, int x, int y, int width, int height, float most) {
		float zoom = Math.min(most, Math.min((width - 12F) / Math.max(1, hud.fullWidth()), (height - 10F) / Math.max(1, hud.height)));
		gfx.push(x + (width - hud.fullWidth() * zoom) / 2F, y + (height - hud.height * zoom) / 2F, zoom);
		hud.render(gfx);
		gfx.pop();
	}

	private void sample(HudModule hud) {
		if (System.nanoTime() - this.sampled > 100_000_000L) {
			this.sampled = System.nanoTime();
			hud.prepare(true);
		}
	}

	private static void styleAll(int index) {
		for (Module each : Client.MODULES) {
			if (each instanceof HudModule hud) {
				hud.style.index = index;
				hud.changed();
			}
		}

		Config.touch();
	}

	/** Zeile mit Name links und dem passenden Bedienelement rechts. */
	private int row(Gfx gfx, Setting setting, int left, int top, int width, Action changed) {
		if (!seen(top, ROW)) {
			return top + ROW + GAP;
		}

		boolean hovered = over(left, top, width, ROW);
		Ui.sprite(gfx, "soft", left, top, width, ROW);
		int right = left + width - 9;
		int control = right - CONTROL;
		int nameSpace = width - CONTROL - 28;
		float middle = top + ROW / 2F;

		if (setting instanceof Setting.Toggle toggle) {
			nameSpace = width - 50;
			Ui.toggle(gfx, right - 20, top + 7, toggle.on ? 1F : 0F);
			hit(left, top, width, ROW, () -> {
				toggle.on = !toggle.on;
				changed.run();
			});
		} else if (setting instanceof Setting.Slider slider) {
			int track = CONTROL - 48;

			if (this.dragged == slider) {
				int before = slider.number;
				slider.set(slider.min + Math.round((this.mouseX - this.dragX) / this.dragWidth * (slider.max - slider.min)));

				if (slider.number != before) {
					changed.run();
				}
			}

			float part = (slider.number - slider.min) / (float) (slider.max - slider.min);
			int knob = control + Math.round(part * track);
			Ui.sprite(gfx, "track", control, top + 11, track, 3);
			Ui.sprite(gfx, "track_fill", control, top + 11, Math.max(1, knob - control), 3);
			boolean active = this.dragged == slider || hovered && over(control - 4, top, track + 8, ROW);
			int size = active ? 9 : 8;
			Ui.image(gfx, "textures/gui/ui/switch_dot.png", knob - size / 2, top + 12 - size / 2, size, size, Ui.WHITE);
			Ui.right(gfx, slider.format.apply(slider.number), Type.SMALL, right, middle, 44, Ui.INK);
			hit(control - 5, top, track + 10, ROW, () -> {
				this.dragged = slider;
				this.dragX = control;
				this.dragWidth = track;
			});
		} else if (setting instanceof Setting.Choice choice) {
			segments(gfx, choice, right, top + 3, CONTROL + 60, changed);
			nameSpace = width - Math.min(CONTROL + 60, total(choice)) - 28;
		} else if (setting instanceof Setting.Color color) {
			swatches(gfx, color, right, top, changed);
			nameSpace = width - 226;
		} else if (setting instanceof Setting.Text text) {
			Field field = this.fields.computeIfAbsent(text, key -> new Field(text.text, "", text.limit, value -> {
				text.text = value;
				changed.run();
			}));
			field(gfx, field, right - CONTROL - 30, top + 3, CONTROL + 30, ROW - 6);
			nameSpace = width - CONTROL - 58;
		} else if (setting instanceof Setting.Key key) {
			keyButton(gfx, key, right, top + 3);
			nameSpace = width - 130;
			String conflict = conflict(key, key.bound);

			if (!conflict.isEmpty() && this.capturing != key) {
				Ui.right(gfx, T.t("auch: ", "also: ") + conflict, Type.TINY, right - 104, middle, 120, Ui.YELLOW);
				nameSpace -= 124;
			}
		}

		Ui.left(gfx, setting.name.get(), Type.NORMAL, left + 9, middle, nameSpace, Ui.INK);
		return top + ROW + GAP;
	}

	private void segments(Gfx gfx, Setting.Choice choice, int right, int top, int space, Action changed) {
		int height = ROW - 6;

		if (choice.keys.length > 4 || total(choice) > space) {
			// Zu viele Möglichkeiten für eine Leiste: Knopf, der weiterschaltet, rechts herum oder links herum.
			int x = right - 120;
			boolean hovered = over(x, top, 120, height);
			Ui.sprite(gfx, hovered ? "field_hover" : "field", x, top, 120, height);
			Ui.center(gfx, choice.names[choice.index].get(), Type.SMALL, x + 60F, top + height / 2F, 104, Ui.INK);
			hit(x, top, 120, height, () -> next(choice, 1, changed), () -> next(choice, -1, changed));
			return;
		}

		int x = right - total(choice);
		Ui.sprite(gfx, "inset", x, top, right - x, height);

		for (int i = 0; i < choice.keys.length; i++) {
			int index = i;
			Label label = Label.of(choice.names[i].get(), Type.SMALL);
			int width = label.width + 14;
			boolean selected = choice.index == i;

			if (selected) {
				Ui.sprite(gfx, "primary", x + 1, top + 1, width - 2, height - 2);
			}

			label.left(gfx, x + 7, top + height / 2F, selected ? Ui.WHITE : over(x, top, width, height) ? Ui.INK : Ui.MUTED, false);
			hit(x, top, width, height, () -> {
				choice.index = index;
				changed.run();
			});
			x += width;
		}
	}

	private static int total(Setting.Choice choice) {
		int width = 0;

		for (T name : choice.names) {
			width += Label.of(name.get(), Type.SMALL).width + 14;
		}

		return width;
	}

	private static void next(Setting.Choice choice, int way, Action changed) {
		choice.index = Math.floorMod(choice.index + way, choice.keys.length);
		changed.run();
	}

	private void swatches(Gfx gfx, Setting.Color color, int right, int top, Action changed) {
		int x = right - 50;
		Field field = this.fields.computeIfAbsent(color, key -> new Field(hex(color), "#RRGGBB", 7, value -> {
			if (color.set(value.startsWith("#") ? value : "#" + value)) {
				changed.run();
			}
		}));

		if (this.focus != field && !field.text().equals(hex(color))) {
			field.set(hex(color));
		}

		field(gfx, field, x, top + 3, 50, ROW - 6);
		x -= 4 + Setting.Color.SWATCHES.length * 14;

		for (String swatch : Setting.Color.SWATCHES) {
			boolean theme = swatch.equals(Setting.Color.THEME);
			boolean selected = color.value().equalsIgnoreCase(swatch);
			int argb = theme ? Theme.current().bright : 0xFF000000 | Integer.parseInt(swatch.substring(1), 16);
			int size = selected || over(x, top, 14, ROW) ? 12 : 10;
			int place = x + 7 - size / 2;

			if (selected) {
				Ui.image(gfx, "textures/gui/dot.png", place - 1, top + 12 - size / 2 - 1, size + 2, size + 2, Ui.INK);
			}

			Ui.image(gfx, "textures/gui/dot.png", place, top + 12 - size / 2, size, size, argb);

			if (theme) {
				Icon.PALETTE.paint(gfx, x + 4, top + 9, 6, 0xC0101318);
			}

			hit(x, top, 14, ROW, () -> {
				color.set(swatch);
				changed.run();
			});
			x += 14;
		}
	}

	private static String hex(Setting.Color color) {
		return String.format("#%06X", color.argb() & 0xFFFFFF);
	}

	// ---------------------------------------------------------------- Tasten

	private void keyButton(Gfx gfx, Setting.Key key, int right, int top) {
		boolean active = this.capturing == key;
		String text = active ? T.t("Taste drücken", "Press a key") : key.bound.isEmpty() ? T.t("Keine", "None") : Client.game().keyLabel(key.bound);
		keyButton(gfx, text, active, key.bound.isEmpty(), right, top, () -> {
			this.focus = null;
			this.capturingMenu = false;
			this.capturing = active ? null : key;
		}, () -> {
			key.bound = "";
			Config.touch();
		});
	}

	private void keyButton(Gfx gfx, String text, boolean active, boolean none, int right, int top, Action action, Action second) {
		int x = right - 96;
		boolean hovered = over(x, top, 96, ROW - 6);
		Ui.sprite(gfx, active ? "primary" : hovered ? "field_hover" : "field", x, top, 96, ROW - 6);
		Ui.center(gfx, text, Type.SMALL, x + 48F, top + (ROW - 6) / 2F, 88, active ? Ui.WHITE : none ? Ui.OFF : Ui.INK);
		hit(x, top, 96, ROW - 6, action, second);
	}

	/** Wer dieselbe Taste benutzt, leer ohne Doppelbelegung. */
	private static String conflict(Setting.Key own, String key) {
		if (key.isEmpty()) {
			return "";
		}

		for (Module each : Client.MODULES) {
			if (each.key != own && each.key.bound.equals(key)) {
				return each.name.get();
			}

			for (Setting setting : each.settings) {
				if (setting != own && setting instanceof Setting.Key other && other.bound.equals(key)) {
					return each.name.get();
				}
			}
		}

		return Client.game().keyConflict(key);
	}

	private int keys(Gfx gfx, int left, int top, int width) {
		int right = left + width - 9;
		Ui.sprite(gfx, "soft", left, top, width, ROW);
		Icon.MONITOR.paint(gfx, left + 9, top + 7, 10, Theme.current().bright);
		Ui.left(gfx, T.t("Dieses Menü öffnen", "Open this menu"), Type.NORMAL, left + 26, top + ROW / 2F, 200, Ui.INK);
		keyButton(gfx, this.capturingMenu ? T.t("Taste drücken", "Press a key") : Client.game().keyLabel(Client.game().menuKey()), this.capturingMenu, false, right, top + 3, () -> {
			this.capturing = null;
			this.focus = null;
			this.capturingMenu = !this.capturingMenu;
		}, null);
		top += ROW + GAP;

		for (Module each : Client.MODULES) {
			top = keyRow(gfx, each, each.key, "", left, top, width);

			for (Setting setting : each.settings) {
				// Leere Plätze von Auto Text stehen nur bei der Funktion selbst.
				if (setting instanceof Setting.Key key && (!key.bound.isEmpty() || !key.initial.isEmpty() || this.capturing == key)) {
					top = keyRow(gfx, each, key, setting.name.get(), left, top, width);
				}
			}
		}

		return top;
	}

	private int keyRow(Gfx gfx, Module each, Setting.Key key, String what, int left, int top, int width) {
		if (seen(top, ROW)) {
			int right = left + width - 9;
			Ui.sprite(gfx, "soft", left, top, width, ROW);
			each.icon.paint(gfx, left + 9, top + 7, 10, each.on() ? Theme.current().bright : Ui.OFF);
			Label name = Label.of(each.name.get(), Type.NORMAL);
			name.left(gfx, left + 26, top + ROW / 2F, 150, Ui.INK);
			Ui.left(gfx, what, Type.SMALL, left + 32 + Math.min(150, name.width), top + ROW / 2F + 0.5F, 100, Ui.MUTED);
			String conflict = conflict(key, key.bound);

			if (!conflict.isEmpty() && this.capturing != key) {
				Ui.right(gfx, T.t("auch: ", "also: ") + conflict, Type.TINY, right - 102, top + ROW / 2F, 110, Ui.YELLOW);
			}

			keyButton(gfx, key, right, top + 3);
		}

		return top + ROW + 3;
	}

	// ---------------------------------------------------------------- Profile

	private int profiles(Gfx gfx, int left, int top, int width) {

		for (String name : new ArrayList<>(Config.PROFILES)) {
			boolean active = name.equals(Config.profile);
			boolean hovered = over(left, top, width, ROW + 2);
			Ui.sprite(gfx, hovered && !active ? "soft_hover" : "soft", left, top, width, ROW + 2);
			Icon.USER.paint(gfx, left + 9, top + 8, 10, active ? Theme.current().bright : Ui.MUTED);
			Ui.left(gfx, name, Type.NORMAL, left + 26, top + 13F, 200, Ui.INK);

			if (active) {
				Label label = Label.of(T.t("Aktiv", "Active"), Type.SMALL);
				Ui.sprite(gfx, "tag", left + width - 42 - label.width, top + 6, label.width + 12, 14);
				label.left(gfx, left + width - 36 - label.width, top + 13F, Ui.WHITE, false);
			}

			hit(left, top, width, ROW + 2, () -> {
				Config.select(name);
				this.fields.clear();
				status(T.t("Profil geladen: ", "Profile loaded: ") + name, Ui.GREEN);
			});

			if (Config.PROFILES.size() > 1) {
				delete(gfx, "profile " + name, left + width - 26, top + 3, () -> {
					Config.delete(name);
					this.fields.clear();
				});
			}

			top += ROW + 2 + 4;
		}

		top += 6;
		field(gfx, this.newProfile, left, top, width - 126, 20);
		button(gfx, left + width - 120, top, 120, 20, Icon.PLUS, T.t("Profil anlegen", "Create profile"), true, this::createProfile);
		top += 28;
		int third = (width - 2 * GAP) / 3;
		button(gfx, left, top, third, 20, Icon.COPY, T.t("Kopieren", "Copy"), false, () -> {
			Client.game().setClipboard(Config.export());
			status(T.t("Als Text in der Zwischenablage, zum Weitergeben", "In the clipboard as text, ready to share"), Ui.GREEN);
		});
		button(gfx, left + third + GAP, top, third, 20, Icon.PASTE, T.t("Einfügen", "Paste"), false, () -> {
			boolean done = Config.restore(Client.game().clipboard());
			this.fields.clear();
			status(done ? T.t("Profil übernommen", "Profile imported") : T.t("In der Zwischenablage ist kein Navira-Profil", "There is no Navira profile in the clipboard"), done ? Ui.GREEN : Ui.DANGER);
		});
		boolean sure = confirming("reset");
		button(gfx, left + 2 * (third + GAP), top, third, 20, Icon.UNDO, sure ? T.t("Wirklich?", "Really?") : T.t("Zurücksetzen", "Reset"), false, () -> {
			if (sure) {
				Config.reset();
				this.fields.clear();
				this.confirm = null;
				status(T.t("Alles steht wieder auf Anfang", "Everything is back to the start"), Ui.GREEN);
			} else {
				ask("reset");
			}
		});
		top += 28;
		Ui.left(gfx, this.status, Type.SMALL, left, top + 4F, width, this.statusColor);
		return top + 12;
	}

	private void createProfile() {
		String name = this.newProfile.text().strip();

		if (Config.create(name)) {
			this.newProfile.set("");
			this.focus = null;
			status(T.t("Angelegt als Kopie des vorigen Profils", "Created as a copy of the previous profile"), Ui.GREEN);
		} else {
			status(Config.PROFILES.size() >= Config.MAX_PROFILES ? T.t("Mehr als 12 Profile gehen nicht", "No more than 12 profiles") : T.t("Der Name ist vergeben oder ungültig", "The name is taken or invalid"), Ui.DANGER);
		}
	}

	private void status(String text, int argb) {
		this.status = text;
		this.statusColor = argb;
	}

	// ---------------------------------------------------------------- Design

	private int design(Gfx gfx, int left, int top, int width) {
		Theme[] themes = Theme.values();
		int wide = (width - (themes.length - 1) * GAP) / themes.length;

		for (int i = 0; i < themes.length; i++) {
			Theme theme = themes[i];
			int x = left + i * (wide + GAP);
			boolean selected = theme == Theme.current();
			boolean hovered = over(x, top, wide, 52);
			Ui.image(gfx, "textures/gui/ui/theme_" + theme.key + ".png", x + 1, top + 1, wide - 2, 50, Ui.WHITE);
			Ui.sprite(gfx, selected ? "ring_on" : hovered ? "ring_hover" : "ring", x, top, wide, 52);
			Ui.left(gfx, theme.title.get(), Type.SMALL, x + 7, top + 43F, wide - 12, selected || hovered ? Ui.WHITE : Ui.SOFT);
			hit(x, top, wide, 52, () -> Theme.select(theme));
		}

		top += 58;
		top = heading(gfx, T.t("Stil aller Anzeigen", "Style of all displays"), left, top, width);
		HudModule example = (HudModule) Client.module("coordinates");
		int common = example.style.index;

		for (Module each : Client.MODULES) {
			if (each instanceof HudModule hud && hud.style.index != common) {
				common = -1;
			}
		}

		top = gallery(gfx, example, left, top, width, common, Window::styleAll);
		Action changed = () -> {
			Config.background = this.background.number;
			Config.shadow = this.shadow.on;
			Config.notifications = this.notifications.on;
			Config.animations = this.animations.on;
			Config.pauseButton = this.pause.on;
			Config.touch();
		};
		top = row(gfx, this.background, left, top, width, changed);
		top = row(gfx, this.shadow, left, top, width, changed);
		top = row(gfx, this.notifications, left, top, width, changed);
		top = row(gfx, this.animations, left, top, width, changed);
		return row(gfx, this.pause, left, top, width, changed);
	}

	// ---------------------------------------------------------------- Wegpunkte

	private int waypoints(Gfx gfx, int left, int top, int width) {
		if (!Client.game().inWorld()) {
			Ui.center(gfx, T.t("Betritt zuerst eine Welt oder einen Server", "Join a world or server first"), Type.NORMAL, left + width / 2F, top + 60F, width, Ui.MUTED);
			return top + 80;
		}

		field(gfx, this.newPlace, left, top, width - 126, 20);
		button(gfx, left + width - 120, top, 120, 20, Icon.PLUS, T.t("Hier speichern", "Save here"), true, this::createPlace);
		top += 28;

		if (Waypoints.ALL.isEmpty()) {
			Ui.center(gfx, T.t("Noch keine Orte in dieser Welt", "No places in this world yet"), Type.NORMAL, left + width / 2F, top + 40F, width, Ui.MUTED);
			return top + 60;
		}

		for (Waypoints.Waypoint point : new ArrayList<>(Waypoints.ALL)) {
			if (seen(top, ROW + 6)) {
				Ui.sprite(gfx, "soft", left, top, width, ROW + 6);
				boolean colorHovered = over(left + 5, top + 5, 20, 20);
				Icon.FLAG.paint(gfx, left + 9, top + 9, colorHovered ? 13 : 12, point.argb);
				Ui.left(gfx, point.name, Type.NORMAL, left + 30, top + 11F, 200, point.shown ? Ui.INK : Ui.OFF);
				String dimension = point.dimension.substring(point.dimension.indexOf(':') + 1).replace('_', ' ');
				Ui.left(gfx, point.x + " / " + point.y + " / " + point.z + "   " + dimension, Type.TINY, left + 30, top + 21.5F, 240, Ui.MUTED);
				hit(left, top, 28, ROW + 6, () -> Waypoints.nextColor(point));
				Ui.toggle(gfx, left + width - 54, top + 10, point.shown ? 1F : 0F);
				hit(left + width - 60, top, 32, ROW + 6, () -> {
					point.shown = !point.shown;
					Waypoints.save();
				});
				delete(gfx, point, left + width - 26, top + 5, () -> {
					Waypoints.ALL.remove(point);
					Waypoints.save();
				});
			}

			top += ROW + 6 + 4;
		}

		return top;
	}

	private void createPlace() {
		if (Waypoints.add(this.newPlace.text(), 0) != null) {
			this.newPlace.set("");
		}
	}

	// ---------------------------------------------------------------- Screenshots

	private int screenshots(Gfx gfx, int left, int top, int width) {
		this.pictures.frame();
		button(gfx, left, top, 130, 20, Icon.FOLDER, T.t("Ordner öffnen", "Open folder"), false, () -> Client.game().openFile(Pictures.folder()));
		int count = this.pictures.all.size();
		Ui.right(gfx, count + (count == 1 ? T.t(" Bild", " picture") : T.t(" Bilder", " pictures")), Type.SMALL, left + width, top + 10F, 120, Ui.MUTED);
		top += 28;

		if (count == 0) {
			Ui.center(gfx, this.pictures.ready ? T.t("Noch keine Screenshots. F2 macht im Spiel einen", "No screenshots yet. Press F2 in game") : T.t("Lädt …", "Loading …"), Type.NORMAL,
					left + width / 2F, top + 40F, width, Ui.MUTED);
			return top + 60;
		}

		int wide = (width - 2 * GAP) / 3;
		int tall = wide * 9 / 16;
		DateFormat dates = DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT, Client.game().german() ? Locale.GERMAN : Locale.ENGLISH);

		for (int i = 0; i < count && i < this.pictures.all.size(); i++) {
			Pictures.Picture picture = this.pictures.all.get(i);
			int x = left + i % 3 * (wide + GAP);
			int y = top + i / 3 * (tall + 16);

			if (!seen(y, tall + 14)) {
				continue;
			}

			this.pictures.want(picture);
			boolean hovered = over(x, y, wide, tall);

			if (picture.texture == null) {
				Ui.sprite(gfx, "inset", x, y, wide, tall);
			} else {
				Ui.image(gfx, picture.texture, x + 1, y + 1, wide - 2, tall - 2, Ui.WHITE);
			}

			Ui.sprite(gfx, hovered ? "ring_hover" : "ring", x, y, wide, tall);
			Ui.left(gfx, dates.format(new Date(picture.time)), Type.TINY, x + 2, y + tall + 6F, wide - 4, Ui.MUTED);
			hit(x, y, wide, tall, () -> Client.game().openFile(picture.file));

			if (hovered || confirming(picture)) {
				delete(gfx, picture, x + wide - 23, y + 3, () -> {
					if (!this.pictures.delete(picture)) {
						Notifications.show(Icon.ALERT, T.t("Screenshot", "Screenshot"), T.t("Ließ sich nicht löschen", "Could not be deleted"), Ui.DANGER);
					}
				});
			}
		}

		return top + (count + 2) / 3 * (tall + 16);
	}

	// ---------------------------------------------------------------- Bausteine

	private void button(Gfx gfx, int x, int y, int width, int height, Icon icon, String text, boolean primary, Action action) {
		boolean hovered = over(x, y, width, height);
		Ui.sprite(gfx, primary ? hovered ? "primary_hover" : "primary" : hovered ? "soft_hover" : "soft", x, y, width, height);
		Label label = Label.of(text, Type.NORMAL);
		int space = Math.min(width - 28, label.width);
		int start = x + (width - space - 14) / 2;
		icon.paint(gfx, start, y + (height - 10) / 2, 10, Ui.INK);
		label.left(gfx, start + 14, y + height / 2F, space, primary ? Ui.WHITE : Ui.INK);
		hit(x, y, width, height, action);
	}

	private void small(Gfx gfx, int x, int y, Icon icon, int argb, Action action) {
		boolean hovered = over(x, y, 20, 20);
		Ui.sprite(gfx, hovered ? "field_hover" : "field", x, y, 20, 20);
		icon.paint(gfx, x + 5, y + 5, 10, hovered ? argb : Ui.MUTED);
		hit(x, y, 20, 20, action);
	}

	/** Papierkorb, der beim zweiten Klick löscht. */
	private void delete(Gfx gfx, Object what, int x, int y, Action action) {
		boolean sure = confirming(what);
		boolean hovered = over(x, y, 20, 20);
		Ui.sprite(gfx, sure || hovered ? "danger_hover" : "danger", x, y, 20, 20);
		(sure ? Icon.CHECK : Icon.TRASH).paint(gfx, x + 5, y + 5, 10, sure ? Ui.WHITE : Ui.DANGER);
		hit(x, y, 20, 20, () -> {
			if (sure) {
				this.confirm = null;
				action.run();
			} else {
				ask(what);
			}
		});
	}

	private void ask(Object what) {
		this.confirm = what;
		this.confirmed = System.nanoTime();
	}

	private boolean confirming(Object what) {
		return what.equals(this.confirm) && System.nanoTime() - this.confirmed < CONFIRM_NANOS;
	}

	private void field(Gfx gfx, Field field, int x, int y, int width, int height) {
		field.paint(gfx, x, y, width, height, this.focus == field, over(x, y, width, height));
		hit(x, y, width, height, () -> this.focus = field);
	}

	// ---------------------------------------------------------------- Eingaben

	@Override
	public void click(float x, float y, int button) {
		if (button > 1 || this.capturing != null && button != 0 || this.capturingMenu && button != 0) {
			// Auch Maustasten lassen sich belegen.
			capture("key.mouse." + switch (button) {
				case 1 -> "right";
				case 2 -> "middle";
				default -> String.valueOf(button + 1);
			});
			return;
		}

		float px = (x - this.originX) / this.zoom;
		float py = (y - this.originY) / this.zoom;
		Field before = this.focus;
		this.focus = null;

		for (int i = this.hits.size() - 1; i >= 0; i--) {
			Hit hit = this.hits.get(i);

			if (hit.contains(px, py)) {
				Action action = button == 0 ? hit.action : hit.second;

				if (action != null) {
					action.run();

					if (this.focus == null && this.dragged == null && !this.barDragged) {
						Client.game().sound("ui.button.click", 0.2F, 1F);
					}
				}

				return;
			}
		}

		if (before == null) {
			this.capturing = null;
			this.capturingMenu = false;
		}
	}

	@Override
	public void release() {
		this.dragged = null;
		this.barDragged = false;
	}

	@Override
	public void scroll(float x, float y, float amount) {
		this.scrollTarget -= amount * 34F;
	}

	private boolean capture(String key) {
		boolean escape = key.equals("key.keyboard.escape");

		if (this.capturingMenu) {
			if (!escape) {
				Client.game().setMenuKey(key);
			}

			this.capturingMenu = false;
			return true;
		}

		if (this.capturing != null) {
			this.capturing.bound = escape ? "" : key;
			this.capturing = null;
			Config.touch();
			return true;
		}

		return false;
	}

	@Override
	public boolean key(String key, boolean control) {
		if (capture(key)) {
			return true;
		}

		boolean escape = key.equals("key.keyboard.escape");

		if (this.focus != null) {
			if (this.focus.key(key, control)) {
				return true;
			}

			if (key.endsWith(".enter")) {
				if (this.focus == this.newProfile) {
					createProfile();
				} else if (this.focus == this.friend) {
					addFriend();
				} else if (this.focus == this.newPlace) {
					createPlace();
				}
			}

			this.focus = null;
			return true;
		}

		if (control && key.equals("key.keyboard.f")) {
			this.focus = this.search;
			return true;
		}

		if (escape && !this.search.text().isEmpty()) {
			this.search.set("");
			return true;
		}

		if (escape && this.module != null) {
			this.module = null;
			scrollBack();
			return true;
		}

		if (escape || key.equals(Client.game().menuKey())) {
			Client.game().closeScreen();
			return true;
		}

		return false;
	}

	@Override
	public void typed(String text) {
		if (this.capturing != null || this.capturingMenu) {
			return;
		}

		// Einfach lostippen sucht nach einer Funktion.
		if (this.focus == null && !text.isBlank()) {
			this.focus = this.search;
		}

		if (this.focus != null) {
			this.focus.typed(text);
		}
	}

	@Override
	public void closed() {
		if (open == this) {
			open = null;
		}

		if (this.pictures != null) {
			this.pictures.close();
			this.pictures = null;
		}

		Client.refreshDisplays();
		Config.save();
	}
}
