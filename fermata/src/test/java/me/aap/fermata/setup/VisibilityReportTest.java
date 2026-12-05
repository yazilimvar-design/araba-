package me.aap.fermata.setup;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class VisibilityReportTest {
	@Test
	public void judgesTheInstallRecord() {
		assertEquals(VisibilityReport.Verdict.NO_ANDROID_AUTO,
				VisibilityReport.verdict(false, true, "com.android.vending"));
		assertEquals(VisibilityReport.Verdict.NO_CAR_ENTRY,
				VisibilityReport.verdict(true, false, "com.android.vending"));
		assertEquals(VisibilityReport.Verdict.WRONG_INSTALLER,
				VisibilityReport.verdict(true, true, null));
		assertEquals(VisibilityReport.Verdict.WRONG_INSTALLER,
				VisibilityReport.verdict(true, true, "com.google.android.packageinstaller"));
		assertEquals(VisibilityReport.Verdict.OK,
				VisibilityReport.verdict(true, true, "com.android.vending"));
	}
}
