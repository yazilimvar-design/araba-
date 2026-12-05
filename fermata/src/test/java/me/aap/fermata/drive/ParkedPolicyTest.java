package me.aap.fermata.drive;

import static me.aap.fermata.drive.ParkedGate.Status.MOVING;
import static me.aap.fermata.drive.ParkedGate.Status.NO_PERMISSION;
import static me.aap.fermata.drive.ParkedGate.Status.NO_SPEED;
import static me.aap.fermata.drive.ParkedGate.Status.PARKED;
import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class ParkedPolicyTest {
	@Test
	public void inACarAnythingUnknownBlocks() {
		assertEquals(NO_PERMISSION, ParkedPolicy.evaluate(true, false, 0f, 0, PARKED));
		assertEquals(NO_SPEED, ParkedPolicy.evaluate(true, true, Float.NaN, 0, PARKED));
		assertEquals(NO_SPEED, ParkedPolicy.evaluate(true, true, 0f, -1, PARKED));
		assertEquals(NO_SPEED, ParkedPolicy.evaluate(true, true, 0f, 60_000, PARKED));
	}

	@Test
	public void anyMovementBlocksAndNeedsAStandstillToRelease() {
		assertEquals(PARKED, ParkedPolicy.evaluate(true, true, 3f, 0, PARKED));
		assertEquals(MOVING, ParkedPolicy.evaluate(true, true, 3.5f, 0, PARKED));
		assertEquals(MOVING, ParkedPolicy.evaluate(true, true, 2.5f, 0, MOVING));
		assertEquals(MOVING, ParkedPolicy.evaluate(true, true, 2.5f, 0, NO_SPEED));
		assertEquals(PARKED, ParkedPolicy.evaluate(true, true, 2f, 0, MOVING));
	}

	@Test
	public void aPhoneOutsideACarIsNotRestricted() {
		assertEquals(PARKED, ParkedPolicy.evaluate(false, false, Float.NaN, -1, NO_SPEED));
	}
}
