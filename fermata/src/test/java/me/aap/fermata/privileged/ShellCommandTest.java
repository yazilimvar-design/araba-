package me.aap.fermata.privileged;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertThrows;

import org.junit.Test;

public class ShellCommandTest {
	private static final String APK =
			"/data/app/~~Ab1_-x==/me.app.fermataX.auto.boreal.debug-Zz9==/base.apk";

	@Test
	public void buildsOnlyTheKnownForms() {
		assertEquals("pm install-create -r -i com.android.vending -S 100",
				ShellCommand.of(ShellCommand.Type.CREATE_SESSION, 100).line());
		assertEquals("pm install-write -S 100 7 part0.apk " + APK,
				ShellCommand.of(ShellCommand.Type.WRITE_APK, "7", "100", "0", APK).line());
		assertEquals("pm install-commit 7",
				ShellCommand.of(ShellCommand.Type.COMMIT_SESSION, 7).line());
		assertEquals("input tap 1 2", ShellCommand.of(ShellCommand.Type.TAP, 1, 2).line());
		assertEquals("input swipe 1 2 3 4 500",
				ShellCommand.of(ShellCommand.Type.SWIPE, 1, 2, 3, 4, 500).line());
		assertEquals("input keyevent 4", ShellCommand.back().line());
		assertEquals("input keyevent 3", ShellCommand.home().line());
	}

	@Test
	public void rejectsEverythingElse() {
		for (String path : new String[]{"/sdcard/Download/x.apk", "/data/app/x.apk; reboot",
				"/data/app/../local/tmp/x.apk", "/data/app/a b.apk", "/data/app/$(id).apk"}) {
			assertThrows(IllegalArgumentException.class,
					() -> ShellCommand.of(ShellCommand.Type.WRITE_APK, "7", "100", "0", path));
		}
		assertThrows(IllegalArgumentException.class,
				() -> ShellCommand.of(ShellCommand.Type.TAP, "1", "2;reboot"));
		assertThrows(IllegalArgumentException.class,
				() -> ShellCommand.of(ShellCommand.Type.TAP, -1, 2));
		assertThrows(IllegalArgumentException.class,
				() -> ShellCommand.of(ShellCommand.Type.SWIPE, 1, 2, 3, 4, 60_000));
		assertThrows(IllegalArgumentException.class,
				() -> ShellCommand.of(ShellCommand.Type.BACK, 26));
	}
}
