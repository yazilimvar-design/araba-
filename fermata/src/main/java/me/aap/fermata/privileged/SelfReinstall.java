package me.aap.fermata.privileged;

import android.content.pm.ApplicationInfo;

import androidx.annotation.NonNull;
import androidx.annotation.WorkerThread;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Installs the already installed Boreal again over itself, naming the Play Store as installer,
 * which Android Auto asks for. Data and settings stay. On success Android closes the app.
 */
public final class SelfReinstall {
	private static final Pattern SESSION = Pattern.compile("Success:[^\\[]*\\[(\\d+)]");

	private SelfReinstall() {
	}

	public static List<File> apks(@NonNull ApplicationInfo info) {
		List<File> files = new ArrayList<>();
		files.add(new File(info.sourceDir));
		if (info.splitSourceDirs != null) {
			for (String split : info.splitSourceDirs) files.add(new File(split));
		}
		return files;
	}

	@WorkerThread
	public static void run(@NonNull PrivilegedChannel channel, @NonNull List<File> apks)
			throws IOException {
		long total = 0;
		for (File f : apks) total += f.length();
		int session = session(channel.run(ShellCommand.of(ShellCommand.Type.CREATE_SESSION, total)));
		boolean done = false;
		try {
			for (int i = 0; i < apks.size(); i++) {
				File f = apks.get(i);
				expectSuccess(channel.run(ShellCommand.of(ShellCommand.Type.WRITE_APK,
						Integer.toString(session), Long.toString(f.length()), Integer.toString(i),
						f.getAbsolutePath())));
			}
			expectSuccess(channel.run(ShellCommand.of(ShellCommand.Type.COMMIT_SESSION, session)));
			done = true;
		} finally {
			if (!done) {
				try {
					channel.run(ShellCommand.of(ShellCommand.Type.ABANDON_SESSION, session));
				} catch (IOException ignored) {
					// The system drops abandoned sessions by itself.
				}
			}
		}
	}

	static int session(String output) throws IOException {
		Matcher m = SESSION.matcher(output);
		if (!m.find()) throw new IOException(shorten(output));
		try {
			return Integer.parseInt(m.group(1));
		} catch (NumberFormatException e) {
			throw new IOException(shorten(output));
		}
	}

	static void expectSuccess(String output) throws IOException {
		if (!output.trim().startsWith("Success")) throw new IOException(shorten(output));
	}

	private static String shorten(String output) {
		String s = output.trim();
		if (s.isEmpty()) return "No answer from the system";
		return (s.length() > 300) ? s.substring(0, 300) : s;
	}
}
