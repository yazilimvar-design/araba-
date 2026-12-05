package me.aap.fermata.drive;

import static me.aap.fermata.drive.DriveSafetyPolicy.Verdict.ALLOW;
import static me.aap.fermata.drive.DriveSafetyPolicy.Verdict.NO_PERMISSION;
import static me.aap.fermata.drive.DriveSafetyPolicy.Verdict.NO_SPEED;
import static me.aap.fermata.drive.DriveSafetyPolicy.Verdict.TOO_FAST;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class DriveSafetyPolicyTest {
	@Test
	public void blocksAboveTwentyAndReleasesBelowEighteen() {
		assertEquals(ALLOW, DriveSafetyPolicy.evaluate(true, true, 20f, 0, ALLOW));
		assertEquals(TOO_FAST, DriveSafetyPolicy.evaluate(true, true, 20.5f, 0, ALLOW));
		assertEquals(TOO_FAST, DriveSafetyPolicy.evaluate(true, true, 19f, 0, TOO_FAST));
		assertEquals(ALLOW, DriveSafetyPolicy.evaluate(true, true, 18f, 0, TOO_FAST));
	}

	@Test
	public void unknownSpeedAndMissingPermissionFailSafely() {
		assertEquals(NO_PERMISSION, DriveSafetyPolicy.evaluate(true, false, 0f, 0, ALLOW));
		assertEquals(NO_SPEED, DriveSafetyPolicy.evaluate(true, true, Float.NaN, 0, ALLOW));
		assertEquals(NO_SPEED, DriveSafetyPolicy.evaluate(true, true, 0f, -1, ALLOW));
		assertEquals(NO_SPEED, DriveSafetyPolicy.evaluate(true, true, 0f, 8_001, ALLOW));
	}

	@Test
	public void switchedOffNeverBlocks() {
		assertEquals(ALLOW, DriveSafetyPolicy.evaluate(false, false, Float.NaN, -1, TOO_FAST));
	}

	@Test
	public void derivesSpeedOnlyFromCloseFixes() {
		assertEquals(36f, DriveSafetyPolicy.derivedKmh(10f, 1000), 0.01f);
		assertTrue(Float.isNaN(DriveSafetyPolicy.derivedKmh(10f, 0)));
		assertTrue(Float.isNaN(DriveSafetyPolicy.derivedKmh(10f, 60_000)));
	}
}
