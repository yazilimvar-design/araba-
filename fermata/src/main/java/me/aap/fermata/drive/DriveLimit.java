package me.aap.fermata.drive;

/** Read only view of the video speed limit, for texts that must name the real value. */
public final class DriveLimit {
	private DriveLimit() {
	}

	/** Above this speed (km/h) the car blanks video; the lock itself lives in the drive package. */
	public static int kmh() {
		return Math.round(DriveSafetyPolicy.LIMIT_KMH);
	}
}
