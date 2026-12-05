package me.aap.fermata.drive;

import android.content.Context;
import android.view.View;

import java.util.HashSet;
import java.util.Set;

import me.aap.fermata.auto.AutomotiveConnectionState;

/**
 * Tells parked-only content whether it may be used, sharing the speed lock's GPS reading.
 * A phone that is not connected to a car is never restricted. Main thread only.
 */
public final class ParkedGate {
	public enum Status { PARKED, NO_PERMISSION, NO_SPEED, MOVING }

	private static final Set<View> watchers = new HashSet<>();

	private ParkedGate() {
	}

	/** Call repeatedly while the content is visible, and {@link #release} when it is not. */
	public static Status check(View watcher, boolean carScreen, Status previous) {
		Context app = watcher.getContext().getApplicationContext();
		boolean inCar = carScreen || DriveGuard.isCarScreenActive() ||
				AutomotiveConnectionState.get().isProjectionConnected();
		if (!inCar) {
			release(watcher);
			return Status.PARKED;
		}
		watchers.add(watcher);
		DriveGuard.speed.start(app);
		return ParkedPolicy.evaluate(true, SpeedMonitor.hasPermission(app), DriveGuard.speed.kmh(),
				DriveGuard.speed.fixAgeMillis(), previous);
	}

	public static void release(View watcher) {
		if (watchers.remove(watcher) && watchers.isEmpty() && !DriveGuard.isCarScreenActive()) {
			DriveGuard.speed.stop(watcher.getContext().getApplicationContext());
		}
	}

	static boolean isWatching() {
		return !watchers.isEmpty();
	}
}
