package me.aap.fermata.drive;

import static me.aap.fermata.drive.DriveSafetyPolicy.Verdict.ALLOW;
import static me.aap.fermata.drive.DriveSafetyPolicy.Verdict.NO_PERMISSION;
import static me.aap.fermata.drive.DriveSafetyPolicy.Verdict.TOO_FAST;
import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class DriveSafetyPolicyTest {
	@Test
	public void blocksWhenDrivingOrWithoutPermission() {
		assertEquals(ALLOW, DriveSafetyPolicy.evaluate(true, true, false));
		assertEquals(TOO_FAST, DriveSafetyPolicy.evaluate(true, true, true));
		assertEquals(NO_PERMISSION, DriveSafetyPolicy.evaluate(true, false, false));
	}

	@Test
	public void switchedOffNeverBlocks() {
		assertEquals(ALLOW, DriveSafetyPolicy.evaluate(false, false, true));
	}
}
