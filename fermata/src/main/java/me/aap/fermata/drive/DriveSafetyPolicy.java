package me.aap.fermata.drive;

/** Decides whether picture may be shown in the car. Anything unknown counts as unsafe. */
final class DriveSafetyPolicy {
	static final float LIMIT_KMH = 20f;
	/** A blocked picture returns only below this, so it does not flicker around the limit. */
	static final float RELEASE_KMH = 18f;
	static final long MAX_FIX_AGE_MILLIS = 8_000L;
	private static final long MAX_DERIVE_INTERVAL_MILLIS = 5_000L;

	private DriveSafetyPolicy() {
	}

	enum Verdict { ALLOW, NO_PERMISSION, NO_SPEED, TOO_FAST }

	static Verdict evaluate(boolean lockEnabled, boolean permission, float kmh, long fixAgeMillis,
			Verdict previous) {
		if (!lockEnabled) return Verdict.ALLOW;
		if (!permission) return Verdict.NO_PERMISSION;
		if (!isKnown(kmh, fixAgeMillis)) return Verdict.NO_SPEED;
		return isFast(kmh, previous == Verdict.TOO_FAST) ? Verdict.TOO_FAST : Verdict.ALLOW;
	}

	static boolean isKnown(float kmh, long fixAgeMillis) {
		return !Float.isNaN(kmh) && (kmh >= 0) && (fixAgeMillis >= 0) &&
				(fixAgeMillis <= MAX_FIX_AGE_MILLIS);
	}

	static boolean isFast(float kmh, boolean wasFast) {
		return kmh > (wasFast ? RELEASE_KMH : LIMIT_KMH);
	}

	/** Speed from two positions, for receivers that report none; NaN if it cannot be trusted. */
	static float derivedKmh(float meters, long intervalMillis) {
		if ((intervalMillis <= 0) || (intervalMillis > MAX_DERIVE_INTERVAL_MILLIS)) return Float.NaN;
		return meters * 3600f / intervalMillis;
	}
}
