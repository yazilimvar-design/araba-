package me.aap.fermata.privileged;

import androidx.annotation.NonNull;

import java.util.Arrays;
import java.util.regex.Pattern;

/**
 * The only commands Boreal ever runs with shell rights. There is no free text: every command is
 * built here from a fixed type and checked arguments, both by the caller and again inside the
 * privileged process.
 */
public final class ShellCommand {
	public static final String INSTALLER = "com.android.vending";
	private static final int MAX_COORDINATE = 20_000;
	private static final int MAX_SWIPE_MILLIS = 2_000;
	private static final long MAX_APK_BYTES = 2L << 30;
	private static final Pattern APK_PATH = Pattern.compile(
			"/(data|mnt/expand/[0-9a-f-]+)/app/[A-Za-z0-9._=~/-]+\\.apk");

	public enum Type { CREATE_SESSION, WRITE_APK, COMMIT_SESSION, ABANDON_SESSION, TAP, SWIPE, BACK,
		HOME }

	private final Type type;
	private final String[] args;
	private final String[] argv;

	private ShellCommand(Type type, String[] args, String... argv) {
		this.type = type;
		this.args = args;
		this.argv = argv;
	}

	/** @throws IllegalArgumentException for anything outside the allowed forms. */
	@NonNull
	public static ShellCommand of(@NonNull Type type, @NonNull String... values) {
		String[] a = values.clone();
		switch (type) {
			case CREATE_SESSION -> {
				count(a, 1);
				return new ShellCommand(type, a, "pm", "install-create", "-r", "-i", INSTALLER, "-S",
						number(a[0], 1, MAX_APK_BYTES));
			}
			case WRITE_APK -> {
				// session, size, index, path
				count(a, 4);
				if (!APK_PATH.matcher(a[3]).matches() || a[3].contains("..")) {
					throw new IllegalArgumentException("Not an installed APK path");
				}
				return new ShellCommand(type, a, "pm", "install-write", "-S",
						number(a[1], 1, MAX_APK_BYTES), session(a[0]),
						"part" + number(a[2], 0, 100) + ".apk", a[3]);
			}
			case COMMIT_SESSION -> {
				count(a, 1);
				return new ShellCommand(type, a, "pm", "install-commit", session(a[0]));
			}
			case ABANDON_SESSION -> {
				count(a, 1);
				return new ShellCommand(type, a, "pm", "install-abandon", session(a[0]));
			}
			case TAP -> {
				count(a, 2);
				return new ShellCommand(type, a, "input", "tap", coordinate(a[0]), coordinate(a[1]));
			}
			case SWIPE -> {
				count(a, 5);
				return new ShellCommand(type, a, "input", "swipe", coordinate(a[0]), coordinate(a[1]),
						coordinate(a[2]), coordinate(a[3]), number(a[4], 1, MAX_SWIPE_MILLIS));
			}
			case BACK -> {
				count(a, 0);
				return new ShellCommand(type, a, "input", "keyevent", "4");
			}
			case HOME -> {
				count(a, 0);
				return new ShellCommand(type, a, "input", "keyevent", "3");
			}
			default -> throw new IllegalArgumentException("Unknown command");
		}
	}

	public static ShellCommand of(Type type, long... values) {
		String[] a = new String[values.length];
		for (int i = 0; i < a.length; i++) a[i] = Long.toString(values[i]);
		return of(type, a);
	}

	public static ShellCommand back() {
		return of(Type.BACK, new String[0]);
	}

	public static ShellCommand home() {
		return of(Type.HOME, new String[0]);
	}

	public Type type() {
		return type;
	}

	String[] args() {
		return args.clone();
	}

	String[] argv() {
		return argv.clone();
	}

	/** For a remote shell; safe because no argument can contain shell syntax. */
	public String line() {
		return String.join(" ", argv);
	}

	@NonNull
	@Override
	public String toString() {
		return type.name();
	}

	@Override
	public boolean equals(Object o) {
		return (o instanceof ShellCommand c) && Arrays.equals(argv, c.argv);
	}

	@Override
	public int hashCode() {
		return Arrays.hashCode(argv);
	}

	private static void count(String[] a, int n) {
		if (a.length != n) throw new IllegalArgumentException("Wrong argument count");
	}

	private static String number(String value, long min, long max) {
		long n = Long.parseLong(value);
		if ((n < min) || (n > max)) throw new IllegalArgumentException("Number out of range");
		return Long.toString(n);
	}

	private static String session(String value) {
		return number(value, 1, Integer.MAX_VALUE);
	}

	private static String coordinate(String value) {
		return number(value, 0, MAX_COORDINATE);
	}
}
