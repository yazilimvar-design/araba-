package me.aap.fermata.privileged;

import android.content.Context;
import android.os.Build;

import androidx.annotation.NonNull;
import androidx.annotation.WorkerThread;

import java.io.IOException;

/** A way to run {@link ShellCommand}s with the rights of the ADB shell. */
public interface PrivilegedChannel extends AutoCloseable {

	/** Runs the command and returns what it printed. */
	@WorkerThread
	@NonNull
	String run(@NonNull ShellCommand command) throws IOException;

	@Override
	void close();

	/** Shizuku when it is running and allowed, otherwise the paired wireless debugging. */
	@WorkerThread
	@NonNull
	static PrivilegedChannel open(@NonNull Context context) throws IOException {
		Context app = context.getApplicationContext();
		if (ShizukuChannel.isReady()) return ShizukuChannel.connect(app);
		if ((Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) && AdbChannel.isPaired(app)) {
			return AdbChannel.connect(app);
		}
		throw new IOException("No privileged channel is set up");
	}

	static boolean isAvailable(@NonNull Context context) {
		return ShizukuChannel.isReady() || ((Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) &&
				AdbChannel.isPaired(context));
	}
}
