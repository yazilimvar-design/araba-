package me.aap.fermata.drive;

import static me.aap.fermata.drive.DriveWarningPolicy.Warning.NONE;
import static me.aap.fermata.drive.DriveWarningPolicy.Warning.OPENED;
import static me.aap.fermata.drive.DriveWarningPolicy.Warning.SPEEDING;
import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class DriveWarningPolicyTest {
	@Test
	public void warnsOnOpenAndOnEachPassOfTheLimit() {
		DriveWarningPolicy p = new DriveWarningPolicy();
		assertEquals(OPENED, p.update(true, true, false));
		assertEquals(NONE, p.update(true, true, false));
		assertEquals(SPEEDING, p.update(true, true, true));
		assertEquals(NONE, p.update(true, true, true));
		assertEquals(NONE, p.update(true, true, false));
		assertEquals(SPEEDING, p.update(true, true, true));
		assertEquals(NONE, p.update(true, false, true));
		assertEquals(SPEEDING, p.update(true, true, true));
	}

	@Test
	public void silentWhenDisabled() {
		DriveWarningPolicy p = new DriveWarningPolicy();
		assertEquals(NONE, p.update(false, true, true));
	}
}
