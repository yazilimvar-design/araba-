package me.aap.fermata.auto;

import android.os.Handler;
import android.os.Looper;

import me.aap.fermata.media.service.FermataMediaService;
import me.aap.utils.function.BooleanSupplier;
import me.aap.utils.log.Log;
import me.aap.fermata.FermataApplication;
import me.aap.utils.pref.PreferenceStore.Pref;

/**
 * Optional, off by default: when a new car session starts, continue the last radio or music.
 * Audio only, no new permission, and nothing already playing is touched.
 */
public final class CarAutoResume {
	public static final Pref<BooleanSupplier> ENABLED =
			Pref.b("CAR_AUTO_RESUME", false).withInheritance(false);
	/** After the greeting; then a few more looks while the media service is still starting. */
	private static final long DELAY_MILLIS = 4_000L;
	private static final int ATTEMPTS = 5;

	private CarAutoResume() {
	}

	/** Called once per new projection session. Never throws. */
	public static void onCarConnected() {
		try {
			if (!FermataApplication.get().getPreferenceStore().getBooleanPref(ENABLED)) return;
			schedule(new Handler(Looper.getMainLooper()), ATTEMPTS);
		} catch (Throwable failure) {
			Log.e(failure, "Car auto resume failed");
		}
	}

	private static void schedule(Handler main, int attempts) {
		main.postDelayed(() -> {
			try {
				if (!FermataMediaService.resumeActiveAudio() && (attempts > 1))
					schedule(main, attempts - 1);
			} catch (Throwable failure) {
				Log.e(failure, "Car auto resume failed");
			}
		}, DELAY_MILLIS);
	}

	public static boolean mayResume(boolean video, boolean external) {
		return !video && !external;
	}
}
