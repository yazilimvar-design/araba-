package me.aap.fermata.drive;

import android.Manifest;
import android.content.Context;
import android.content.pm.PackageManager;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.os.Bundle;
import android.os.Looper;
import android.os.SystemClock;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;

import me.aap.utils.log.Log;

/** Current speed from GPS. Positions are used for nothing else and are never stored. */
final class SpeedMonitor implements LocationListener {
	private boolean running;
	@Nullable private Location last;
	private float kmh = Float.NaN;

	static boolean hasPermission(Context ctx) {
		return ContextCompat.checkSelfPermission(ctx, Manifest.permission.ACCESS_FINE_LOCATION) ==
				PackageManager.PERMISSION_GRANTED;
	}

	void start(Context ctx) {
		if (running || !hasPermission(ctx)) return;
		LocationManager lm = ctx.getSystemService(LocationManager.class);
		if (lm == null) return;
		try {
			lm.requestLocationUpdates(LocationManager.GPS_PROVIDER, 1000L, 0f, this,
					Looper.getMainLooper());
			running = true;
			DriveLocationService.start(ctx);
		} catch (SecurityException | IllegalArgumentException ex) {
			Log.e(ex, "Speed is not available");
		}
	}

	void stop(Context ctx) {
		if (!running) return;
		running = false;
		LocationManager lm = ctx.getSystemService(LocationManager.class);
		if (lm != null) lm.removeUpdates(this);
		DriveLocationService.stop(ctx);
		reset();
	}

	float kmh() {
		return kmh;
	}

	long fixAgeMillis() {
		return (last == null) ? -1 :
				(SystemClock.elapsedRealtimeNanos() - last.getElapsedRealtimeNanos()) / 1_000_000L;
	}

	@Override
	public void onLocationChanged(@NonNull Location location) {
		if (location.hasSpeed()) {
			kmh = location.getSpeed() * 3.6f;
		} else if ((last != null) && location.hasAccuracy() && (location.getAccuracy() <= 25f)) {
			kmh = DriveSafetyPolicy.derivedKmh(last.distanceTo(location),
					(location.getElapsedRealtimeNanos() - last.getElapsedRealtimeNanos()) / 1_000_000L);
		} else {
			kmh = Float.NaN;
		}
		last = location;
	}

	@Override
	public void onProviderDisabled(@NonNull String provider) {
		reset();
	}

	@Override
	public void onProviderEnabled(@NonNull String provider) {
	}

	/** Still called by Android releases before API 30. */
	@Override
	@SuppressWarnings("deprecation")
	public void onStatusChanged(String provider, int status, Bundle extras) {
	}

	private void reset() {
		last = null;
		kmh = Float.NaN;
	}
}
