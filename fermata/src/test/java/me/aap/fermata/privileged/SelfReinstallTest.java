package me.aap.fermata.privileged;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertThrows;

import androidx.annotation.NonNull;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;

public class SelfReinstallTest {
	@Rule public final TemporaryFolder folder = new TemporaryFolder();

	@Test
	public void readsTheSession() throws IOException {
		assertEquals(42, SelfReinstall.session("Success: created install session [42]\n"));
		assertThrows(IOException.class, () -> SelfReinstall.session("Failure [nope]"));
		assertThrows(IOException.class, () -> SelfReinstall.expectSuccess("Failure"));
	}

	@Test
	public void abandonsWhenTheSystemRefuses() throws IOException {
		File apk = folder.newFile("base.apk");
		Files.write(apk.toPath(), new byte[]{1});
		List<ShellCommand.Type> ran = new ArrayList<>();
		PrivilegedChannel channel = new PrivilegedChannel() {
			@NonNull
			@Override
			public String run(@NonNull ShellCommand command) {
				ran.add(command.type());
				return "Success: created install session [5]";
			}

			@Override
			public void close() {
			}
		};
		// A temporary file is not an installed APK, so the allowlist stops after the session.
		assertThrows(IllegalArgumentException.class,
				() -> SelfReinstall.run(channel, List.of(apk)));
		assertEquals(List.of(ShellCommand.Type.CREATE_SESSION, ShellCommand.Type.ABANDON_SESSION),
				ran);
	}
}
