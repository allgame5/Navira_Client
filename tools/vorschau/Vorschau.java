package eu.codeflash.naviraclient;

import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.font.TextAttribute;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;
import java.io.File;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.Map;
import javax.imageio.ImageIO;

/** Zeichnet Menü und HUD ohne Minecraft in Bilddateien, um das Aussehen schnell zu prüfen. Nicht Teil der Mod. */
public final class Vorschau implements Game, Gfx {
	record Text(String text, Type type) {
	}

	static final int SCALE = 4, W = 480, H = 270;
	static File assets, vanilla;
	final Map<String, BufferedImage> images = new HashMap<>();
	final ArrayDeque<AffineTransform> stack = new ArrayDeque<>();
	final Map<String, BufferedImage> uploads = new HashMap<>();
	Graphics2D g;
	Font base;
	boolean world = true, german = true;

	public static void main(String[] args) throws Exception {
		assets = new File(args[0]);
		File out = new File(args[1]);
		Vorschau v = new Vorschau();
		v.base = Font.createFont(Font.TRUETYPE_FONT, new File(assets, "font/rubik.ttf"));
		Client.start(v);
		Social.example(java.util.Set.of("Alex_2011", "Luna_Mia"), java.util.Set.of("ErzJana"), java.util.Map.of("Notch", "1"), java.util.Set.of(java.util.UUID.nameUUIDFromBytes("BauLisa".getBytes()), java.util.UUID.nameUUIDFromBytes("Zoe".getBytes())));
		Client.testAll(false);
		Config.animations = false;
		Client.tick();
		for (int i = 0; i < 5; i++) Client.key("key.mouse.left", true);
		for (int i = 0; i < 30; i++) Client.tick();
		Notifications.show(Icon.ZOOM, "Zoom", "Eingeschaltet", Theme.current().bright);
		v.shot(out, "hud", null);
		Client.testAll(true);
		Combat.combo = 4; Combat.reach = 2.93; Combat.sinceReach = 0;
		Waypoints.ALL.clear(); Waypoints.add("Basis", 0); Waypoints.ALL.get(0).x += 20; Waypoints.ALL.get(0).z += 60; Waypoints.add("Dorf", 0);
		Waypoints.ALL.get(1).x -= 30; Waypoints.ALL.get(1).z += 90;
		for (int i = 0; i < 30; i++) { Combat.sinceReach = 0; Client.tick(); Combat.combo = 4; }
		v.shot(out, "hud-alles", null);
		v.shot(out, "editor", new HudEditor((HudModule) Client.module("coordinates")));
		HudEditor.open = null;
		Client.testAll(false);
		for (Window.Page page : Window.Page.values()) v.shot(out, "menu-" + page.name().toLowerCase(), new Window(page));
		Window w = new Window(Window.Page.PVP);
		v.frame(w); w.click(200, 100, 0);
		v.shot(out, "menu-detail", w);
		v.shot(out, "menu-fadenkreuz", new Window(Client.module("crosshair")));
		v.shot(out, "menu-logo", new Window(Client.module("badge")));
		v.shot(out, "menu-anzeige", new Window(Client.module("target")));
		w = Window.look(Client.module("coordinates"));
		v.shot(out, "menu-galerie", w);
		Client.testAll(true); Client.testStyles();
		((HudModule) Client.module("keystrokes")).style.index = 3; ((HudModule) Client.module("potions")).style.index = 1;
		for (int i = 0; i < 30; i++) { Combat.sinceReach = 0; Client.tick(); Combat.combo = 4; }
		Client.MODULES.forEach(m -> { if (m instanceof HudModule h) h.prepare(true); });
		Window.open = null;
		v.shot(out, "hud-stile", null);
		HudModule c = (HudModule) Client.module("coordinates");
		HudEditor e = new HudEditor(c); v.frame(e);
		int r = c.left(W) + c.shownWidth(), b = c.top(H) + c.shownHeight(), l = c.left(W), t = c.top(H);
		e.click(r + 1, b + 1, 0); e.frame(v, l + c.fullWidth() * 2, t + 20); e.release();
		System.out.println("Ecke unten rechts: " + c.scale + " % (soll 200), oben links " + (c.left(W) - l) + "/" + (c.top(H) - t) + " (soll 0/0)");
		r = c.left(W) + c.shownWidth(); b = c.top(H) + c.shownHeight();
		e.click(l - 2, t - 2, 0); e.frame(v, r - c.fullWidth() * 1.5F, b - 10); e.release();
		System.out.println("Ecke oben links: " + c.scale + " % (soll 150), unten rechts " + (c.left(W) + c.shownWidth() - r) + "/" + (c.top(H) + c.shownHeight() - b) + " (soll 0/0)");
		c.resetPlace(); HudEditor.open = null;
		for (int part = 0; part < 2; part++) {
			for (Module m : Client.MODULES) if (m instanceof HudModule h) h.style.index = 10 * (1 - part) + h.style.index % 10;
			Client.MODULES.forEach(m -> { if (m instanceof HudModule h) h.prepare(true); });
			if (part == 0) v.shot(out, "hud-stile2", null);
		}
		w = new Window(); v.frame(w); w.typed("zeit");
		v.shot(out, "menu-suche", w);
		Config.finish();
	}

	void frame(View view) {
		BufferedImage image = new BufferedImage(W * SCALE, H * SCALE, BufferedImage.TYPE_INT_ARGB);
		g = image.createGraphics();
		g.setTransform(AffineTransform.getScaleInstance(SCALE, SCALE));
		view.frame(this, 0, 0);
	}

	void shot(File out, String name, View view) throws Exception {
		for (int run = 0; run < (view instanceof Window ? 8 : 1); run++) {
			BufferedImage image = new BufferedImage(W * SCALE, H * SCALE, BufferedImage.TYPE_INT_RGB);
			g = image.createGraphics();
			g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
			g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
			g.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_ON);
			g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
			g.drawImage(image("textures/gui/ui/theme_winter.png"), 0, 0, W * SCALE, H * SCALE, null);
			g.setTransform(AffineTransform.getScaleInstance(SCALE, SCALE));
			Client.hud(this);
			if (view != null) view.frame(this, 300, 120);
			g.dispose();
			if (view instanceof Window) Thread.sleep(run == 0 ? 200 : 20);
			ImageIO.write(image, "png", new File(out, name + ".png"));
		}
	}

	BufferedImage image(String path) {
		if (uploads.containsKey(path)) return uploads.get(path);
		return images.computeIfAbsent(path, p -> {
			try {
				return p.startsWith("minecraft:") ? null : ImageIO.read(new File(assets, p));
			} catch (Exception e) {
				throw new RuntimeException(p, e);
			}
		});
	}

	Font font(Type type) {
		float size = switch (type) { case TINY -> 6F; case SMALL -> 7F; case NORMAL -> 8.5F; case HEAD -> 11F; case TITLE -> 15F; case PIXEL -> 9F; };
		if (type == Type.PIXEL) return new Font(Font.MONOSPACED, Font.BOLD, 9);
		return base.deriveFont(Map.of(TextAttribute.SIZE, size));
	}

	@Override public void fill(int x1, int y1, int x2, int y2, int argb) { g.setColor(new Color(argb, true)); g.fill(new Rectangle(x1, y1, x2 - x1, y2 - y1)); }

	@Override
	public void part(String path, int x, int y, int width, int height, float u, float v, int pw, int ph, int tw, int th, int argb) {
		BufferedImage image = image(path);
		if (image == null) { fill(x, y, x + width, y + height, 0x8033CCFF); return; }
		double sx = (double) image.getWidth() / tw, sy = (double) image.getHeight() / th;
		int x0 = (int) Math.round(u * sx), y0 = (int) Math.round(v * sy), x1 = (int) Math.round((u + pw) * sx), y1 = (int) Math.round((v + ph) * sy);
		BufferedImage part = new BufferedImage(Math.max(1, x1 - x0), Math.max(1, y1 - y0), BufferedImage.TYPE_INT_ARGB);
		for (int py = 0; py < part.getHeight(); py++) for (int px = 0; px < part.getWidth(); px++) {
			int c = image.getRGB(Math.min(image.getWidth() - 1, x0 + px), Math.min(image.getHeight() - 1, y0 + py));
			int a = (c >>> 24) * (argb >>> 24) / 255, r = (c >> 16 & 255) * (argb >> 16 & 255) / 255, gr = (c >> 8 & 255) * (argb >> 8 & 255) / 255, b = (c & 255) * (argb & 255) / 255;
			part.setRGB(px, py, a << 24 | r << 16 | gr << 8 | b);
		}
		Object before = g.getRenderingHint(RenderingHints.KEY_ANTIALIASING);
		g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_OFF);
		g.drawImage(part, x, y, width, height, null);
		g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, before);
	}

	@Override
	public void text(Object text, float x, float y, float scale, int argb, boolean shadow) {
		Text t = (Text) text;
		AffineTransform before = g.getTransform();
		g.translate(x, y);
		g.scale(scale, scale);
		g.setFont(font(t.type));
		if (shadow) { g.setColor(new Color(0, 0, 0, 120)); g.drawString(t.text, 1F, 8F); }
		g.setColor(new Color(argb, true));
		g.drawString(t.text, 0F, 7F);
		g.setTransform(before);
	}

	@Override public void item(int slot, int x, int y, boolean decorations) { fill(x + 1, y + 1, x + 15, y + 15, 0xFF4FC3D9); }
	@Override public void item(String id, int x, int y) { fill(x + 2, y + 2, x + 14, y + 14, 0xFFC9A24F); }
	@Override public void push(float x, float y, float scale) { stack.push(g.getTransform()); g.translate(x, y); g.scale(scale, scale); }
	@Override public void pop() { g.setTransform(stack.pop()); }
	@Override public void clip(int x1, int y1, int x2, int y2) { AffineTransform t = g.getTransform(); g.setTransform(AffineTransform.getScaleInstance(SCALE, SCALE)); g.setClip(x1, y1, x2 - x1, y2 - y1); g.setTransform(t); }
	@Override public void unclip() { g.setClip(null); }

	@Override public Object text(String text, Type type) { return new Text(text, type); }
	@Override public int width(Object text) { Text t = (Text) text; return (int) Math.ceil(font(t.type).getStringBounds(t.text, new java.awt.font.FontRenderContext(null, true, true)).getWidth()); }
	@Override public int guiWidth() { return W; }
	@Override public int guiHeight() { return H; }
	@Override public double guiScale() { return SCALE; }
	@Override public String upload(int[] argb, int width, int height) { BufferedImage i = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB); i.setRGB(0, 0, width, height, argb, 0, width); uploads.put("up" + uploads.size(), i); return "up" + (uploads.size() - 1); }
	@Override public void release(String texture) { }
	@Override public boolean german() { return german; }
	@Override public boolean inWorld() { return world; }
	@Override public boolean screenOpen() { return false; }
	@Override public boolean hudHidden() { return false; }
	@Override public int fps() { return 412; }
	@Override public int ping() { return 24; }
	@Override public String playerName() { return "Navira"; }
	@Override public String serverAddress() { return "play.example.net"; }
	@Override public String worldName() { return ""; }
	@Override public String dimension() { return "minecraft:overworld"; }
	@Override public boolean playerList() { return false; }
	@Override public long dayTime() { return 11 * 24000L + 8600; }
	@Override public int light() { return 11; }
	@Override public int food() { return 17; }
	@Override public float saturation() { return 5.2F; }
	@Override public int level() { return 27; }
	@Override public float experience() { return 0.64F; }
	@Override public int players() { return 42; }
	@Override public void hold(int action, boolean down) { }
	@Override public void respawn() { }
	@Override public String biome() { return "Verschneite Ebene"; }
	@Override public double x() { return 128.4; }
	@Override public double y() { return 71; }
	@Override public double z() { return -342.8; }
	@Override public float yaw() { return 12F; }
	@Override public float pitch() { return 0F; }
	@Override public float health() { return 14F; }
	@Override public int hurtTime() { return 3; }
	@Override public float attackCooldown() { return 0.6F; }
	@Override public double reach() { return 3; }
	@Override public boolean crosshair() { return true; }
	@Override public boolean held(int action) { return action == FORWARD || action == ATTACK; }
	@Override public boolean hasItem(int slot) { return true; }
	@Override public int itemDamage(int slot) { return new int[] { 40, 300, 420, 20, 900, 0 }[slot]; }
	@Override public int itemMaxDamage(int slot) { return new int[] { 363, 528, 495, 429, 1561, 336 }[slot]; }
	@Override public String itemId(int slot) { return slot == OFF_HAND ? "minecraft:shield" : "minecraft:bow"; }
	@Override public String itemName(int slot) { return "Diamantschwert"; }
	@Override public int itemCount(int slot) { return 3; }
	@Override public java.util.List<Online> online() {
		java.util.List<Online> all = new java.util.ArrayList<>();
		int i = 0;
		for (String n : "Alex_2011 BauLisa CreeperKalle DiamantTom ErzJana FynnPvP Holzfuchs Luna_Mia Notch RedstoneRobin Steve Zoe".split(" ")) { Online o = new Online(); o.name = n; o.id = java.util.UUID.nameUUIDFromBytes(n.getBytes()); o.ping = 18 + 23 * i % 190; o.navira = i++ % 3 == 0; all.add(o); }
		return all;
	}
	@Override public String skin() { return "minecraft:skin"; }
	@Override public boolean lookingAt(Target out, double range) { out.name = "Steve"; return true; }
	@Override public int weather() { return 1; }
	@Override public String packs() { return "Faithful 32x"; }
	@Override public boolean gliding() { return false; }
	@Override public String blockId() { return "minecraft:diamond_ore"; }
	@Override public String blockName() { return "Diamanterz"; }
	@Override public boolean horse(double[] out) { return false; }
	@Override public int tnt(double[] places, int[] fuses) { return 0; }
	@Override public float cooldown(int slot) { return 0.4F; }
	@Override public float using() { return -1F; }
	@Override public void hitboxes(boolean on) { }
	@Override public int countItem(String id) { return 7; }
	@Override public int countArrows() { return 64; }
	@Override public boolean itemExists(String id) { return true; }
	@Override public int effects(Effect[] out) { return 0; }
	@Override public boolean aimedAt(Target out) { return false; }
	@Override public boolean entity(int id, Target out) { return false; }
	@Override public double cameraX() { return x(); }
	@Override public double cameraY() { return y() + 1.6; }
	@Override public double cameraZ() { return z(); }
	@Override public float cameraYaw() { return yaw(); }
	@Override public float cameraPitch() { return pitch(); }
	@Override public void sound(String id, float volume, float pitch) { }
	@Override public void sendChat(String message) { System.out.println("CHAT " + message); }
	@Override public void sendCommand(String command) { }
	@Override public void tell(String message) { System.out.println(message); }
	@Override public void show(View view) { }
	@Override public void closeScreen() { }
	@Override public void connect(String address) { }
	@Override public void thirdPerson(boolean on) { }
	@Override public String keyLabel(String key) { return key.substring(key.lastIndexOf('.') + 1).toUpperCase(); }
	@Override public String keyConflict(String key) { return key.endsWith(".m") ? "Test" : ""; }
	@Override public String menuKey() { return "key.keyboard.right.shift"; }
	@Override public void setMenuKey(String key) { }
	@Override public String clipboard() { return ""; }
	@Override public void setClipboard(String text) { }
	@Override public Path gameDir() { return Path.of("/tmp/spiel"); }
	@Override public void openFile(Path file) { }
}
