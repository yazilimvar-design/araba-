package me.aap.fermata.drive;

import android.content.Context;
import android.content.pm.PackageManager;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;

/**
 * The speed that the car itself tells Android Auto, several times a second. Not every car hands it
 * out, and it needs a permission of its own. Only for the eye: the locks measure with the receiver.
 */
public final class CarSpeed {
	/** Belongs to Google's services, which ask for it like for any other permission. */
	public static final String PERMISSION = "com.google.android.gms.permission.CAR_SPEED";
	private static final long FRESH_MILLIS = 1_500L;
	private static final float MAX_KMH = 260f;
	private static volatile float last = Float.NaN;
	private static volatile long at;

	private CarSpeed() {
	}

	public static boolean isAllowed(@NonNull Context ctx) {
		return ContextCompat.checkSelfPermission(ctx, PERMISSION) == PackageManager.PERMISSION_GRANTED;
	}

	/** @param metersPerSecond as the car sends it, negative while it goes backwards */
	public static void tell(float metersPerSecond, long now) {
		float kmh = Math.abs(metersPerSecond) * 3.6f;
		if (!(kmh <= MAX_KMH)) return;
		last = kmh;
		at = now;
	}

	public static void forget() {
		last = Float.NaN;
	}

	static float kmh(long now) {
		return (now - at <= FRESH_MILLIS) ? last : Float.NaN;
	}
}
