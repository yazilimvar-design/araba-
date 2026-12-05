package me.aap.fermata.drive;

import static me.aap.fermata.drive.ParkedGate.Status.MOVING;
import static me.aap.fermata.drive.ParkedGate.Status.NO_PERMISSION;
import static me.aap.fermata.drive.ParkedGate.Status.PARKED;
import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class ParkedPolicyTest {
	@Test
	public void inACarMovementOrMissingPermissionBlocks() {
		assertEquals(PARKED, ParkedPolicy.evaluate(true, true, false));
		assertEquals(MOVING, ParkedPolicy.evaluate(true, true, true));
		assertEquals(NO_PERMISSION, ParkedPolicy.evaluate(true, false, false));
	}

	@Test
	public void aPhoneOutsideACarIsNotRestricted() {
		assertEquals(PARKED, ParkedPolicy.evaluate(false, false, true));
	}
}
