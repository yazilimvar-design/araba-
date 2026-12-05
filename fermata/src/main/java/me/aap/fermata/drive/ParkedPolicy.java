package me.aap.fermata.drive;

/**
 * Stricter than the picture lock: games are for a car that stands still. Independent of the speed
 * lock setting; see {@link MotionTracker} for "moving".
 */
final class ParkedPolicy {
	/** Above this the car is moving; a standing GPS receiver can report a little noise. */
	static final float MOVING_KMH = 3f;
	/** After a block, only speeds at or below this count towards standing still. */
	static final float PARKED_KMH = 2f;

	private ParkedPolicy() {
	}

	static ParkedGate.Status evaluate(boolean inCar, boolean permission, boolean moving) {
		if (!inCar) return ParkedGate.Status.PARKED;
		if (!permission) return ParkedGate.Status.NO_PERMISSION;
		return moving ? ParkedGate.Status.MOVING : ParkedGate.Status.PARKED;
	}
}
