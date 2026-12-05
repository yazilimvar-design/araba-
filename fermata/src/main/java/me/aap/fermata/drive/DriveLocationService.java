package me.aap.fermata.drive;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.os.Build;
import android.os.IBinder;

import androidx.annotation.Nullable;
import androidx.core.app.NotificationCompat;

import me.aap.fermata.R;
import me.aap.utils.log.Log;

/**
 * Keeps location available while Boreal is on the car screen and the phone app is not visible.
 * It is best effort: if Android refuses it, no new fixes arrive and the last state is kept.
 */
public final class DriveLocationService extends Service {
	private static final int NOTIFICATION = 90431;
	private static final String CHANNEL = "drive_safety";

	static void start(Context ctx) {
		try {
			// startService, not startForegroundService: a refusal here must not crash the app.
			ctx.startService(new Intent(ctx, DriveLocationService.class));
		} catch (IllegalStateException | SecurityException ex) {
			Log.e(ex, "Unable to start the location service");
		}
	}

	static void stop(Context ctx) {
		ctx.stopService(new Intent(ctx, DriveLocationService.class));
	}

	@Override
	public int onStartCommand(Intent intent, int flags, int startId) {
		try {
			NotificationManager manager = getSystemService(NotificationManager.class);
			manager.createNotificationChannel(new NotificationChannel(CHANNEL,
					getString(R.string.drive_settings), NotificationManager.IMPORTANCE_LOW));
			Notification n = new NotificationCompat.Builder(this, CHANNEL)
					.setSmallIcon(R.drawable.notification)
					.setContentTitle(getString(R.string.drive_location_title)).setOngoing(true).build();
			if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
				startForeground(NOTIFICATION, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION);
			} else {
				startForeground(NOTIFICATION, n);
			}
		} catch (RuntimeException ex) {
			Log.e(ex, "Unable to keep location in the foreground");
			stopSelf();
		}
		return START_NOT_STICKY;
	}

	@Nullable
	@Override
	public IBinder onBind(Intent intent) {
		return null;
	}
}
