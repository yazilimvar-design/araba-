package me.aap.fermata.drive;

/** Decides whether picture may be shown in the car; see {@link MotionTracker} for "moving". */
final class DriveSafetyPolicy {
	static final float LIMIT_KMH = 20f;
	/** A blocked picture returns only at or below this, so it does not flicker around the limit. */
	static final float RELEASE_KMH = 18f;

	private DriveSafetyPolicy() {
	}

	enum Verdict { ALLOW, NO_PERMISSION, TOO_FAST }

	static Verdict evaluate(boolean lockEnabled, boolean permission, boolean moving) {
		if (!lockEnabled) return Verdict.ALLOW;
		if (!permission) return Verdict.NO_PERMISSION;
		return moving ? Verdict.TOO_FAST : Verdict.ALLOW;
	}
}
