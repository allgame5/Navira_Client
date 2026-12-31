package eu.codeflash.naviraclient;

import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Iterator;
import java.util.List;
import java.util.concurrent.ConcurrentLinkedQueue;
import javax.imageio.ImageIO;
import javax.imageio.ImageReadParam;
import javax.imageio.ImageReader;
import javax.imageio.stream.FileImageInputStream;

/** Lädt kleine Vorschaubilder der Screenshots, solange die Übersicht offen ist. Danach ist der Speicher wieder frei. */
final class Pictures {
	static final int WIDTH = 384;
	static final int HEIGHT = 216;

	static final class Picture {
		Path file;
		long time;
		String texture;
		boolean asked;
	}

	private record Loaded(Picture picture, int[] pixels) {
	}

	private final ConcurrentLinkedQueue<Loaded> loaded = new ConcurrentLinkedQueue<>();
	private volatile List<Picture> found;
	private volatile boolean closed;
	List<Picture> all = new ArrayList<>();
	boolean ready;

	static Path folder() {
		return Client.game().gameDir().resolve("screenshots");
	}

	Pictures() {
		Path folder = folder();
		Config.later(() -> {
			List<Picture> list = new ArrayList<>();

			try (DirectoryStream<Path> files = Files.newDirectoryStream(folder, "*.png")) {
				for (Path file : files) {
					Picture picture = new Picture();
					picture.file = file;
					picture.time = Files.getLastModifiedTime(file).toMillis();
					list.add(picture);
				}
			} catch (IOException e) {
				// Den Ordner gibt es erst nach dem ersten Bild.
			}

			list.sort(Comparator.comparingLong((Picture picture) -> picture.time).reversed());
			this.found = list;
		});
	}

	/** Einmal je Bild: höchstens eine Vorschau hochladen, damit nichts ruckelt. */
	void frame() {
		if (!this.ready && this.found != null) {
			this.all = this.found;
			this.ready = true;
		}

		Loaded next = this.loaded.poll();

		if (next != null && !this.closed && this.all.contains(next.picture)) {
			next.picture.texture = Client.game().upload(next.pixels, WIDTH, HEIGHT);
		}
	}

	void want(Picture picture) {
		if (!picture.asked) {
			picture.asked = true;
			Config.later(() -> {
				if (!this.closed) {
					int[] pixels = read(picture.file);

					if (pixels != null) {
						this.loaded.add(new Loaded(picture, pixels));
					}
				}
			});
		}
	}

	private static int[] read(Path file) {
		try (FileImageInputStream input = new FileImageInputStream(file.toFile())) {
			Iterator<ImageReader> readers = ImageIO.getImageReadersBySuffix("png");

			if (!readers.hasNext()) {
				return null;
			}

			ImageReader reader = readers.next();

			try {
				reader.setInput(input, true, true);
				int width = reader.getWidth(0);
				int height = reader.getHeight(0);
				// Schon beim Lesen verkleinern, dann braucht ein 4K-Bild kaum Speicher.
				int step = Math.max(1, Math.min(width / WIDTH, height / HEIGHT) / 2);
				ImageReadParam param = reader.getDefaultReadParam();
				param.setSourceSubsampling(step, step, 0, 0);
				BufferedImage image = reader.read(0, param);
				BufferedImage small = new BufferedImage(WIDTH, HEIGHT, BufferedImage.TYPE_INT_ARGB);
				Graphics2D graphics = small.createGraphics();
				graphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
				double scale = Math.max((double) WIDTH / image.getWidth(), (double) HEIGHT / image.getHeight());
				int wide = (int) Math.ceil(image.getWidth() * scale);
				int tall = (int) Math.ceil(image.getHeight() * scale);
				graphics.drawImage(image, (WIDTH - wide) / 2, (HEIGHT - tall) / 2, wide, tall, null);
				graphics.dispose();
				return small.getRGB(0, 0, WIDTH, HEIGHT, null, 0, WIDTH);
			} finally {
				reader.dispose();
			}
		} catch (IOException | RuntimeException e) {
			return null;
		}
	}

	boolean delete(Picture picture) {
		try {
			Files.deleteIfExists(picture.file);
		} catch (IOException e) {
			return false;
		}

		release(picture);
		this.all.remove(picture);
		return true;
	}

	private static void release(Picture picture) {
		if (picture.texture != null) {
			Client.game().release(picture.texture);
			picture.texture = null;
		}
	}

	void close() {
		this.closed = true;
		this.all.forEach(Pictures::release);
		this.all = new ArrayList<>();
		this.loaded.clear();
	}
}
