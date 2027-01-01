package eu.codeflash.naviraclient.mc;

import eu.codeflash.naviraclient.Client;
import eu.codeflash.naviraclient.Hooks;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.Screen;
//#if MC >= 12109
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.MouseButtonInfo;
//#endif
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;

/**
 * Nur für den automatischen Test auf GitHub: legt eine Welt an, schaltet alles ein, benutzt es und beendet das Spiel.
 * Der Arbeitsablauf macht dabei Bilder, sobald eine Zeile mit „NAVIRA_BILD“ erscheint.
 */
final class SelfTest {
	static final boolean WANTED = Boolean.getBoolean("naviraclient.selftest");
	private static final Minecraft MC = Minecraft.getInstance();
	private static final String[] PAGES = { "HOME", "PLAYERS", "HUD", "PVP", "VISUALS", "UTILITY", "WAYPOINTS", "KEYS", "PROFILES", "DESIGN", "EDITOR", "target", "badge", "friendrequest", "coordinates#look" };

	private static int step;
	private static int wait;
	private static int age;
	private static int page;
	private static int tries;
	private static int missed;
	private static Runnable after;

	private SelfTest() {
	}

	private static void next(int ticks) {
		step++;
		wait = ticks;
	}

	private static void picture(String name) {
		System.out.println("NAVIRA_BILD " + name);
	}

	/** Erst weitermachen, wenn das Bild sicher im Kasten ist. */
	private static void picture(String name, Runnable then) {
		picture(name);
		after = then;
		wait = 30;
	}

	private static void command(String command) {
		IntegratedServer server = MC.getSingleplayerServer();
		server.execute(() -> server.getCommands().performPrefixedCommand(server.createCommandSourceStack().withSuppressedOutput(), command));
	}

	private static boolean press(String key) {
		Screen screen = McGame.screen();

		if (screen == null) {
			return false;
		}

		for (GuiEventListener child : screen.children()) {
			if (child instanceof AbstractWidget widget && widget.active && widget.getMessage().getContents() instanceof TranslatableContents contents && contents.getKey().equals(key)) {
				click(widget);
				return true;
			}
		}

		return false;
	}

	private static void click(AbstractWidget widget) {
		double x = widget.getX() + widget.getWidth() / 2.0;
		double y = widget.getY() + widget.getHeight() / 2.0;
		//#if MC >= 12109
		widget.mouseClicked(new MouseButtonEvent(x, y, new MouseButtonInfo(com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT, 0)), false);
		//#else
		widget.mouseClicked(x, y, 0);
		//#endif
	}

	private static LivingEntity zombie() {
		for (Entity entity : MC.level.entitiesForRendering()) {
			// Tiere weit unter der Plattform kennt der Client ebenfalls, sie zählen nicht.
			if (entity instanceof LivingEntity living && entity != MC.player && Math.abs(entity.getY() - 200.0) < 3.0) {
				return living;
			}
		}

		return null;
	}

	static void tick() {
		if (step < 0) {
			return;
		}

		if (++age > 6000) {
			finish(false, "Zeit abgelaufen");
		}

		if (--wait > 0) {
			return;
		}

		if (after != null) {
			Runnable then = after;
			after = null;
			then.run();
			return;
		}

		switch (step) {
			case 0 -> {
				if (press("menu.singleplayer")) {
					next(20);
				}
			}
			case 1 -> {
				if (press("selectWorld.create")) {
					next(20);
				}
			}
			case 2 -> {
				// Ohne vorhandene Welten öffnet Minecraft gleich „Neue Welt erstellen“.
				if (MC.level != null && MC.player != null && McGame.screen() == null) {
					next(60);
				} else {
					press("selectWorld.create");
					wait = 40;
				}
			}
			case 3 -> {
				if (tries++ == 0) {
					missed = 0;
					// Erst schweben, bis die Umgebung geladen ist, dann den Boden bauen.
					command("gamemode spectator @a");
					command("tp @a 0 200 0 0 0");
					wait = 80;
					return;
				}

				tries = 0;
				command("fill -8 199 -8 8 199 8 minecraft:grass_block");
				command("tp @a 0 200 0 0 0");

				for (String command : new String[] { "gamerule doDaylightCycle false", "gamerule doMobSpawning false", "gamerule advance_time false", "gamerule spawn_mobs false", "time set 6000", "kill @e[type=!player]", "item replace entity @a armor.head with minecraft:diamond_helmet",
						"item replace entity @a armor.chest with minecraft:diamond_chestplate", "item replace entity @a armor.legs with minecraft:iron_leggings", "item replace entity @a armor.feet with minecraft:golden_boots",
						"item replace entity @a weapon.mainhand with minecraft:bow", "give @a minecraft:arrow 40", "give @a minecraft:golden_apple 5", "give @a minecraft:ender_pearl 3", "effect give @a minecraft:speed 90 1",
						"effect give @a minecraft:regeneration 60 4", "say <Navira> Hallo aus dem Test" }) {
					command(command);
				}

				next(60);
			}
			case 4 -> {
				if (MC.level.getBlockState(new BlockPos(0, 199, 0)).isAir()) {
					// Auf langsamen Testrechnern war die Umgebung noch nicht geladen, also noch einmal bauen.
					if (++missed > 10) {
						finish(false, "Kein Boden");
						return;
					}

					tries = 1;
					step = 3;
					wait = 40;
					return;
				}

				missed = 0;
				// Erst jetzt landen: vorher würde die Spielfigur durch den noch unbekannten Boden fallen.
				command("tp @a 0 200 0 0 0");
				command("gamemode survival @a");
				command("summon minecraft:husk 0 200 2.4 {NoAI:1b,Silent:1b}");
				command("summon minecraft:item 2.5 200.2 4 {Item:{id:\"minecraft:diamond_sword\",count:1},PickupDelay:32767}");
				command("summon minecraft:item -2.5 200.2 4 {Item:{id:\"minecraft:gold_block\",count:1},PickupDelay:32767}");
				next(60);
			}
			case 5 -> {
				picture("standard");
				Client.measure();
				next(60);
			}
			case 6 -> {
				double[] measured = Client.measure();
				System.out.printf(java.util.Locale.ROOT, "NAVIRA_MESSUNG Standard: %.1f us je Bild, %.1f us je Tick%n", measured[0], measured[1]);
				Client.testAll(true);
				command("summon minecraft:tnt 2.6 200 5 {fuse:32000}");
				command("summon minecraft:horse -3 200 5 {NoAI:1b,Silent:1b,Tame:1b}");
				// Alles gleichzeitig soll nicht dunkel, vernebelt oder voller Regen sein.
				next(40);
			}
			case 7 -> {
				LivingEntity zombie = zombie();

				if (tries++ < 1 || zombie == null) {
					// Auf langsamen Testrechnern kommt der Gegner manchmal erst spät an.
					if (tries > 30) {
						finish(false, "Kein Gegner da");
					}

					wait = 20;
					return;
				}

				Client.key("key.mouse.left", true);
				Client.key("key.mouse.left", false);
				MC.gameMode.attack(MC.player, zombie);
				next(4);
			}
			case 8 -> {
				if (Client.testCombo() < 1) {
					if (++missed > 30) {
						LivingEntity target = zombie();
						finish(false, "Treffer nicht erkannt, Leben " + (target == null ? "-" : target.getHealth() + ", hurtTime " + target.hurtTime + ", Entfernung " + target.distanceTo(MC.player) + ", " + target) + ", " + Client.testCombat());
					} else if (missed % 5 == 0) {
						step = 7;
						wait = 20;
					} else {
						wait = 3;
					}

					return;
				}

				picture("alles");
				System.out.println("NAVIRA_COMBO " + Client.testCombo());

				Client.measure();
				next(60);
			}
			case 9 -> {
				tries = 0;
				double[] measured = Client.measure();
				System.out.printf(java.util.Locale.ROOT, "NAVIRA_MESSUNG Alles: %.1f us je Bild, %.1f us je Tick%n", measured[0], measured[1]);
				LivingEntity target = zombie();

				if (target != null) {
					target.hurtTime = 40; // für das Bild: länger in der Trefferfarbe
				}

				wait = 6;
				after = () -> picture("treffer", () -> {
					MC.options.setCameraType(CameraType.THIRD_PERSON_BACK);
					next(20);
				});
			}
			case 10 -> picture("ruecken", () -> {
				// Allein zeigt Minecraft die Spielerliste nur, wenn darin auch etwas gezählt wird.
				command("scoreboard objectives add navira dummy");
				command("scoreboard objectives setdisplay list navira");
				MC.options.keyPlayerList.setDown(true);
				wait = 20;
				after = () -> picture("tab", () -> {
					MC.options.keyPlayerList.setDown(false);
					command("scoreboard objectives remove navira");
					String own = Tweaks.tab(MC.getConnection().getPlayerInfo(MC.player.getUUID()), net.minecraft.network.chat.Component.literal("x")).getString();
					String other = Tweaks.badge(new java.util.UUID(1L, 2L), net.minecraft.network.chat.Component.literal("x"), 2).getString();

					if (!own.endsWith("\uE010x") || own.length() != 5 || !other.equals("x")) {
						finish(false, "Navira-Logo " + own + " / " + other);
						return;
					}

					next(10);
				});
			});
			case 11 -> {
				MC.options.setCameraType(CameraType.FIRST_PERSON);
				MC.player.setXRot(55F);
				next(20);
			}
			case 12 -> picture("boden", () -> {
				Client.key("key.keyboard.left.alt", true);
				MC.player.turn(400.0, 0.0);
				next(20);
			});
			case 13 -> picture("freelook", () -> {
				boolean ok = Hooks.freelook && Math.abs(MC.player.getYRot()) < 1F && Hooks.lookYaw > 50F;
				Client.key("key.keyboard.left.alt", false);

				if (!ok || Hooks.freelook || !MC.options.getCameraType().isFirstPerson()) {
					finish(false, "Freelook");
					return;
				}

				MC.player.setXRot(0F);
				Client.key("key.keyboard.c", true);
				next(30);
			});
			case 14 -> picture("zoom", () -> {
				boolean ok = Hooks.zoom > 3F;
				Client.key("key.keyboard.c", false);

				if (!ok) {
					finish(false, "Zoom " + Hooks.zoom);
					return;
				}

				Client.key("key.keyboard.m", true);
				Client.key("key.keyboard.m", false);
				// Der Block steht dort, wo der Wegpunkt sein muss.
				command("tp @a 3 200 -6 20 5");
				command("setblock 0 200 0 minecraft:emerald_block");
				wait = 50;
				after = () -> picture("wegpunkt", () -> next(1));
			});
			case 15 -> {
				if (page < PAGES.length) {
					Client.testView(PAGES[page]);
					step = 16;
					wait = 30;
				} else {
					McGame.open(null);
					Client.testStyles();
					wait = 30;
					after = () -> picture("stile", () -> {
						Client.testAll(false);
						step = 17;
						wait = 40;
					});
				}
			}
			case 16 -> {
				if (!(McGame.screen() instanceof ViewScreen view) || view.drawn < 3) {
					finish(false, "Seite " + PAGES[page]);
					return;
				}

				picture("seite-" + PAGES[page++].toLowerCase(java.util.Locale.ROOT).replace("#", "-"));
				step = 15;
				wait = 30;
			}
			case 17 -> {
				picture("aus");
				boolean socials = net.fabricmc.loader.api.FabricLoader.getInstance().isModLoaded("navirasocials");

				if (eu.codeflash.naviraclient.Social.installed() != socials) {
					finish(false, "NaviraSOCIALS " + socials);
					return;
				}

				tries = 0;
				boolean clean = Hooks.time == -1L && Hooks.rain < 0F && Hooks.wings == 0 && !Hooks.noHurtCam && !Hooks.hideScoreboard && !MC.options.keyShift.isDown() && !MC.options.keySprint.isDown() && Hooks.brightness == 0.0 && Hooks.fogDistance == 1F && Hooks.fire == 0 && !Hooks.noTotem && !Hooks.noPumpkin && !Hooks.noToasts && !Hooks.tabPing && Hooks.idleFps == 0 && MC.options.gamma().get() <= 1.0;

				if (!clean) {
					finish(false, "Ausschalten räumt nicht auf");
					return;
				}

				command("bossbar add navira:test \"Boss\"");
				command("bossbar set navira:test players @a");
				McGame.open(new net.minecraft.client.gui.screens.PauseScreen(true));
				next(30);
			}
			case 18 -> picture("esc", () -> {
				for (GuiEventListener child : McGame.screen().children()) {
					if (child instanceof AbstractWidget widget && widget.getMessage().getString().equals("Navira Client")) {
						click(widget);
					}
				}

				next(20);
			});
			case 19 -> {
				// Das Menü muss offen sein und danach zurück ins ESC-Menü führen.
				if (!(McGame.screen() instanceof ViewScreen view) || !(view.parent instanceof net.minecraft.client.gui.screens.PauseScreen)) {
					finish(false, "Knopf im ESC-Menü");
					return;
				}

				McGame.open(null);
				Client.testModule("togglesneak");
				Client.testModule("respawn");
				Client.testModule("cleanhud");
				next(20);
			}
			case 20 -> {
				if (!MC.player.isShiftKeyDown()) {
					finish(false, "Dauerschleichen");
					return;
				}

				command("kill @a");
				next(100);
			}
			case 21 -> {
				if (MC.player.isDeadOrDying() || McGame.screen() != null) {
					if (++tries < 10) {
						wait = 20;
						return;
					}

					finish(false, "Sofort wiederbeleben");
					return;
				}

				next(10);
			}
			default -> finish(true, "");
		}
	}

	private static void finish(boolean ok, String why) {
		System.out.println(ok ? "NAVIRA_SELBSTTEST_OK" : "NAVIRA_SELBSTTEST_FEHLER bei Schritt " + step + ": " + why + ", " + McGame.screen());
		step = -1;
		MC.stop();
	}
}
