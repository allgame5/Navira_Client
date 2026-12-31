package eu.codeflash.naviraclient;

/** Rechnet Punkte der Welt auf den Bildschirm um. */
final class Projector {
	private double cameraX, cameraY, cameraZ;
	private double forwardX, forwardY, forwardZ, rightX, rightZ, upX, upY, upZ;
	private double zoom;
	private int width, height;

	float x, y;
	double distance;

	/** Einmal je Bild. */
	void prepare(int width, int height) {
		Game game = Client.game();
		this.cameraX = game.cameraX();
		this.cameraY = game.cameraY();
		this.cameraZ = game.cameraZ();
		double yaw = Math.toRadians(game.cameraYaw());
		double pitch = Math.toRadians(game.cameraPitch());
		double sinYaw = Math.sin(yaw), cosYaw = Math.cos(yaw), sinPitch = Math.sin(pitch), cosPitch = Math.cos(pitch);
		this.forwardX = -sinYaw * cosPitch;
		this.forwardY = -sinPitch;
		this.forwardZ = cosYaw * cosPitch;
		this.rightX = -cosYaw;
		this.rightZ = -sinYaw;
		this.upX = -sinYaw * sinPitch;
		this.upY = cosPitch;
		this.upZ = cosYaw * sinPitch;
		this.zoom = height / 2.0 / Math.tan(Math.toRadians(Math.max(1F, Hooks.fov)) / 2.0);
		this.width = width;
		this.height = height;
	}

	/** {@code false}: Der Punkt liegt hinter der Kamera oder außerhalb des Bildes. */
	boolean project(double worldX, double worldY, double worldZ) {
		double dx = worldX - this.cameraX, dy = worldY - this.cameraY, dz = worldZ - this.cameraZ;
		double depth = dx * this.forwardX + dy * this.forwardY + dz * this.forwardZ;
		this.distance = Math.sqrt(dx * dx + dy * dy + dz * dz);

		if (depth < 0.05) {
			return false;
		}

		this.x = (float) (this.width / 2.0 + (dx * this.rightX + dz * this.rightZ) / depth * this.zoom);
		this.y = (float) (this.height / 2.0 - (dx * this.upX + dy * this.upY + dz * this.upZ) / depth * this.zoom);
		return this.x > -60F && this.y > -20F && this.x < this.width + 60F && this.y < this.height + 20F;
	}
}
