package me.aap.fermata.drive;

/**
 * Stricter than the picture lock: games are for a car that stands still. In a car, anything
 * unknown counts as moving. Independent of the speed lock setting.
 */
final class ParkedPolicy {
	/** Above this the car is moving; a standing GPS receiver can report a little noise. */
	static final float MOVING_KMH = 3f;
	/** After a block, the car counts as parked again only at or below this. */
	static final float PARKED_KMH = 2f;

	private ParkedPolicy() {
	}

	static ParkedGate.Status evaluate(boolean inCar, boolean permission, float kmh, long fixAgeMillis,
			ParkedGate.Status previous) {
		if (!inCar) return ParkedGate.Status.PARKED;
		if (!permission) return ParkedGate.Status.NO_PERMISSION;
		if (!DriveSafetyPolicy.isKnown(kmh, fixAgeMillis)) return ParkedGate.Status.NO_SPEED;
		float limit = (previous == ParkedGate.Status.PARKED) ? MOVING_KMH : PARKED_KMH;
		return (kmh > limit) ? ParkedGate.Status.MOVING : ParkedGate.Status.PARKED;
	}
}
