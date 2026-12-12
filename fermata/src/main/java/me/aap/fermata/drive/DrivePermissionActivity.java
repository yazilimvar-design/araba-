package me.aap.fermata.drive;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.provider.Settings;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import me.aap.fermata.R;
import me.aap.fermata.ui.activity.MainActivityPrefs;
import me.aap.utils.log.Log;
import me.aap.utils.pref.PreferenceStore.Pref;
import me.aap.utils.function.BooleanSupplier;

/** Phone screen that explains and requests the precise location needed for the speed lock. */
public final class DrivePermissionActivity extends Activity {
	private static final Pref<BooleanSupplier> ASKED = Pref.b("DRIVE_LOCATION_ASKED", false);
	private static final int REQUEST = 90432;
	private AlertDialog dialog;

	/** True once, on a phone that has the speed lock on but has not granted location. */
	public static boolean shouldAskAtStart(Context ctx) {
		return !SpeedMonitor.hasPermission(ctx) &&
				MainActivityPrefs.get().getBooleanPref(DriveGuard.SPEED_LOCK) &&
				!MainActivityPrefs.get().getBooleanPref(ASKED);
	}

	public static void open(Context ctx) {
		try {
			ctx.getApplicationContext().startActivity(new Intent(ctx, DrivePermissionActivity.class)
					.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
		} catch (RuntimeException ex) {
			Log.e(ex, "Unable to open the location request");
		}
	}

	@Override
	protected void onCreate(@Nullable Bundle state) {
		super.onCreate(state);
		if (SpeedMonitor.hasPermission(this)) {
			finish();
			return;
		}
		MainActivityPrefs.get().applyBooleanPref(ASKED, true);
		// Also after a re-creation: returning here with no dialog left an empty translucent window.
		dialog = new AlertDialog.Builder(this, android.R.style.Theme_DeviceDefault_Dialog_Alert)
				.setTitle(R.string.drive_location_title)
				.setMessage(R.string.drive_location_text)
				.setPositiveButton(R.string.drive_location_allow, (d, w) -> requestPermissions(
						new String[]{Manifest.permission.ACCESS_FINE_LOCATION,
								Manifest.permission.ACCESS_COARSE_LOCATION}, REQUEST))
				.setNegativeButton(android.R.string.cancel, (d, w) -> finish())
				.setOnCancelListener(d -> finish())
				.show();
	}

	@Override
	protected void onDestroy() {
		if (dialog != null) {
			dialog.dismiss();
			dialog = null;
		}
		super.onDestroy();
	}

	@Override
	public void onRequestPermissionsResult(int code, @NonNull String[] permissions,
			@NonNull int[] results) {
		super.onRequestPermissionsResult(code, permissions, results);
		// Denied before with "don't ask again": the system shows nothing, so open app settings.
		if (!SpeedMonitor.hasPermission(this) &&
				!shouldShowRequestPermissionRationale(Manifest.permission.ACCESS_FINE_LOCATION)) {
			startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
					Uri.parse("package:" + getPackageName())));
		}
		finish();
	}
}
