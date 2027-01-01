package eu.codeflash.naviraclient;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Mitte der Mod: kennt alle Funktionen und verteilt, was der Adapter meldet. */
public final class Client {
	/** Zeichnet über das Spiel, ohne einen festen Platz zu haben, etwa Wegpunkte. */
	interface Overlay {
		void overlay(Gfx gfx, int width, int height);
	}

	/** Will jede Nachricht im Chat sehen. */
	interface Chat {
		/** {@code false}: nicht anzeigen. */
		default boolean allow(String text) {
			return true;
		}

		default void received(String text) {
		}
	}

	static final List<Module> MODULES = new ArrayList<>();
	private static final int CHECK_TICKS = 40;
	private static final Module[] NONE = {};
	private static final HudModule[] NO_HUD = {};
	private static final Overlay[] NO_OVERLAY = {};

	private static Game game;
	private static boolean ready;
	/** Nur die eingeschalteten Funktionen. Alles andere wird im Spiel gar nicht erst angefasst. */
	private static Module[] ticking = NONE;
	private static Module[] enabled = NONE;
	private static HudModule[] hud = NO_HUD;
	private static Overlay[] overlays = NO_OVERLAY;
	private static final Set<String> HELD = new HashSet<>();
	private static int ticks;
	private static boolean inWorld;
	private static Runnable next;

	/** Dauer des eigenen Zeichnens, für „.leistung“. */
	private static long lastFrame;
	private static long drawNanos;
	private static long tickNanos;
	private static int drawn;
	private static int ticked;

	private Client() {
	}

	static Game game() {
		return game;
	}

	/** Einmal beim Start, sobald das Fenster steht. */
	public static void start(Game with) {
		game = with;
		T.language(game.german());
		HudModules.add(MODULES);
		StatusModules.add(MODULES);
		PvpModules.add(MODULES);
		VisualModules.add(MODULES);
		UtilityModules.add(MODULES);
		ExtraModules.add(MODULES);
		Theme.load();
		Config.load();
		ready = true;
	}

	public static void stop() {
		if (ready) {
			Config.finish();
		}
	}

	static Module module(String name) {
		String wanted = name.toLowerCase(java.util.Locale.ROOT).replaceAll("[ _-]", "");

		for (Module module : MODULES) {
			if (module.id.equals(wanted) || simple(module.name.german()).equals(wanted) || simple(module.name.english()).equals(wanted)) {
				return module;
			}
		}

		return null;
	}

	private static String simple(String name) {
		return name.toLowerCase(java.util.Locale.ROOT).replaceAll("[ _-]", "");
	}

	static void set(Module module, boolean on) {
		module.switchTo(on);
		rebuild();
		Config.touch();
	}

	static void rebuild() {
		List<Module> all = new ArrayList<>();
		List<Module> tick = new ArrayList<>();
		List<HudModule> shown = new ArrayList<>();
		List<Overlay> over = new ArrayList<>();

		for (Module module : MODULES) {
			if (!module.on()) {
				continue;
			}

			all.add(module);

			if (module.ticks()) {
				tick.add(module);
			}

			if (module instanceof HudModule display) {
				shown.add(display);
			}

			if (module instanceof Overlay overlay) {
				over.add(overlay);
			}
		}

		enabled = all.toArray(NONE);
		ticking = tick.toArray(NONE);
		hud = shown.toArray(NO_HUD);
		overlays = over.toArray(NO_OVERLAY);
		Combat.wanted(all);
	}

	/** Zwanzigmal in der Sekunde. */
	public static void tick() {
		if (!ready) {
			return;
		}

		if (next != null) {
			Runnable action = next;
			next = null;
			action.run();
		}

		long start = System.nanoTime();
		Config.tick();
		Notifications.tick();
		boolean world = game.inWorld();

		if (world != inWorld) {
			inWorld = world;
			HELD.clear();

			if (world) {
				Combat.reset();
				ServerClock.reset();
				Waypoints.enter();
				welcome();
			}
		}

		if (!world) {
			// Mitten im Spiel wird die Festplatte nie gefragt.
			if (++ticks >= CHECK_TICKS) {
				ticks = 0;
				T.language(game.german());
				Theme.refresh();
				Config.refresh();
			}

			return;
		}

		if (game.screenOpen() && !HELD.isEmpty()) {
			for (String key : HELD.toArray(new String[0])) {
				key(key, false);
			}
		}

		Combat.tick();

		for (Module module : ticking) {
			module.tick();
		}

		tickNanos += System.nanoTime() - start;
		ticked++;
	}

	/** Beim allerersten Mal: sagen, wo das Menü ist. */
	private static void welcome() {
		if (Config.read("welcomed", "").isEmpty()) {
			Config.write("welcomed", "1");
			Notifications.show(Icon.KEYBOARD, "Navira Client", game.keyLabel(game.menuKey()) + T.t(" öffnet das Menü", " opens the menu"), Theme.current().bright);
		}
	}

	/** Taste oder Maustaste im Spiel. Das Wiederholen beim Halten zählt nicht. */
	public static void key(String key, boolean down) {
		if (!ready || !(down ? HELD.add(key) : HELD.remove(key))) {
			return;
		}

		if (!down) {
			for (Module module : enabled) {
				module.released(key);
			}

			return;
		}

		if (!inWorld || game.screenOpen()) {
			return;
		}

		for (Module module : MODULES) {
			module.pressed(key);
		}
	}

	static void openPlayers() {
		game.show(new Window(Window.Page.PLAYERS));
	}

	/** Mausrad im Spiel. {@code true}: Die Hotbar soll sich nicht bewegen. */
	public static boolean scroll(double amount) {
		return ready && inWorld && !game.screenOpen() && UtilityModules.ZOOM.scroll(amount);
	}

	/** Der Spieler hat ein Lebewesen angegriffen. */
	public static void attacked(int entity, double distance) {
		if (ready) {
			Combat.attacked(entity, distance);
		}
	}

	/** Ping als Zahl in der Spielerliste, rechtsbündig. */
	public static void tabPing(Gfx gfx, int right, int y, int ping) {
		Label label = Label.of(String.valueOf(Math.max(0, ping)), Type.TINY);
		label.left(gfx, right - label.width, y + 4F, ping < 80 ? Ui.GREEN : ping < 160 ? Ui.YELLOW : Ui.DANGER, false);
	}

	/** Der Server hat seine Uhrzeit geschickt. */
	public static void serverTime() {
		ServerClock.signal();
	}

	/** Ob eine Nachricht im Chat erscheinen soll. */
	public static boolean allow(String text) {
		if (ready) {
			for (Module module : enabled) {
				if (module instanceof Chat chat && !chat.allow(text)) {
					return false;
				}
			}
		}

		return true;
	}

	/** Neue Nachricht im Chat, von Spielern oder vom Server. */
	public static void received(String text) {
		if (ready) {
			for (Module module : enabled) {
				if (module instanceof Chat chat) {
					chat.received(text);
				}
			}
		}
	}

	/** Neue Nachricht des Servers, ohne Formatierung. */
	public static void message(String text) {
		if (ready && UtilityModules.AUTO_GG.on()) {
			UtilityModules.AUTO_GG.message(text);
		}
	}

	/** Ob eine Nachricht gesendet werden soll. Eigene Befehle bleiben hier. */
	public static boolean send(String message) {
		return !ready || !Commands.run(message);
	}

	/** Die Verbindung ist weg. Gibt die Sekunden bis zum neuen Versuch zurück, 0: gar nicht. */
	public static int reconnectSeconds() {
		return ready ? UtilityModules.RECONNECT.seconds() : 0;
	}

	public static void reconnect() {
		UtilityModules.RECONNECT.connect();
	}

	public static void openMenu() {
		if (ready) {
			Theme.refresh();
			T.language(game.german());
			game.show(new Window());
		}
	}

	/** Ob das Pausemenü einen Knopf zum Menü bekommt. */
	public static boolean pauseButton() {
		return ready && Config.pauseButton;
	}

	/** Anzeigen, die in Menü oder Editor Beispiele zeigten, bekommen wieder echte Werte. */
	static void refreshDisplays() {
		for (Module module : MODULES) {
			if (module instanceof HudModule display) {
				if (inWorld && module.on() && game.inWorld()) {
					display.prepare(false);
				}
			}
		}
	}

	/** {@code selected}: gleich ausgewählt, oder {@code null}. */
	static void editHud(HudModule selected) {
		if (game.inWorld()) {
			game.show(new HudEditor(selected));
		} else {
			Notifications.show(Icon.MOVE, T.t("HUD bearbeiten", "Edit HUD"), T.t("Betritt zuerst eine Welt", "Join a world first"), Ui.YELLOW);
		}
	}

	/** Im nächsten Tick, etwa wenn sich der Chat gerade noch schließt. */
	static void next(Runnable action) {
		next = action;
	}

	/** Zeichnet alles über dem Spiel. */
	public static void hud(Gfx gfx) {
		if (!ready || !inWorld || Window.open != null || game.hudHidden()) {
			return;
		}

		long start = System.nanoTime();
		int width = game.guiWidth();
		int height = game.guiHeight();
		Ui.fade = 1F;
		HudModule.delta = Math.min(0.1F, (start - lastFrame) / 1.0E9F);
		lastFrame = start;

		for (Overlay overlay : overlays) {
			overlay.overlay(gfx, width, height);
		}

		if (HudEditor.open == null) {
			boolean list = game.playerList();

			for (HudModule module : hud) {
				// Oben in der Mitte steht die Spielerliste, solange Tab gedrückt ist.
				if (list && module.top(height) < height / 2 && module.left(width) < width * 0.7F && module.left(width) + module.shownWidth() > width * 0.3F) {
					continue;
				}

				module.draw(gfx, width, height);
			}
		}

		if (!game.screenOpen()) {
			Notifications.paint(gfx, width);
		}

		drawNanos += System.nanoTime() - start;
		drawn++;
	}

	/** Hinweise über einem geöffneten Bildschirm. */
	public static void overScreen(Gfx gfx) {
		if (ready) {
			Notifications.paint(gfx, game.guiWidth());
		}
	}

	/** Gemessene eigene Zeit seit der letzten Abfrage: Mikrosekunden je Bild und je Tick. */
	public static double[] measure() {
		double[] result = { drawn == 0 ? 0 : drawNanos / 1000.0 / drawn, ticked == 0 ? 0 : tickNanos / 1000.0 / ticked };
		drawNanos = tickNanos = 0L;
		drawn = ticked = 0;
		return result;
	}

	public static int moduleCount() {
		return MODULES.size();
	}

	/** Für den automatischen Test: eine Seite des Menüs oder den HUD-Editor öffnen. */
	public static void testView(String page) {
		if (page.equals("EDITOR")) {
			editHud((HudModule) module("coordinates"));
		} else {
			boolean look = page.endsWith("#look");
			// Großgeschrieben sind Seiten, manche Funktionen heißen genauso.
			Module module = page.equals(page.toUpperCase(java.util.Locale.ROOT)) ? null : module(look ? page.substring(0, page.length() - 5) : page);
			game.show(look ? Window.look(module) : module != null ? new Window(module) : new Window(Window.Page.valueOf(page)));
		}
	}

	/** Für den automatischen Test: jede Anzeige in einem anderen Stil. */
	public static void testStyles() {
		int index = 0;

		for (Module module : MODULES) {
			if (module instanceof HudModule display) {
				display.style.index = index++ % Look.values().length;
			}
		}
	}

	/** Für den automatischen Test: schaltet eine einzelne Funktion ein. */
	public static void testModule(String id) {
		set(module(id), true);
	}

	public static int testCombo() {
		return Combat.combo;
	}

	public static String testCombat() {
		return Combat.describe();
	}

	/** Für den automatischen Test: alles an oder zurück auf den Anfang. */
	public static void testAll(boolean on) {
		for (Module module : MODULES) {
			// Geduckt wäre auf den Bildern das Namensschild kaum zu sehen.
			module.switchTo(on && !module.id.equals("togglesneak") || module.initial);
		}

		rebuild();
	}
}
