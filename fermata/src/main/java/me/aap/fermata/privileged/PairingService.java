package me.aap.fermata.privileged;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;

import androidx.annotation.Nullable;
import androidx.annotation.RequiresApi;
import androidx.core.app.NotificationCompat;
import androidx.core.app.RemoteInput;
import androidx.core.content.ContextCompat;

import io.github.muntashirakon.adb.android.AdbMdns;
import me.aap.fermata.R;
import me.aap.fermata.setup.RepairActivity;
import me.aap.utils.log.Log;

/**
 * Keeps looking for the system's pairing dialog while the user is in Settings, and takes the six
 * digit code from a notification, because leaving that dialog would close it. Not exported; a
 * short foreground service that ends by itself.
 */
@RequiresApi(Build.VERSION_CODES.R)
public class PairingService extends Service {
	private static final String START = "me.aap.fermata.privileged.PAIRING_START";
	private static final String CODE = "me.aap.fermata.privileged.PAIRING_CODE";
	private static final String STOP = "me.aap.fermata.privileged.PAIRING_STOP";
	private static final String REPLY = "code";
	private static final String CHANNEL = "BorealPairing";
	private static final int ONGOING = 41;
	private static final int RESULT = 42;
	private static final long LIFETIME_MILLIS = 170_000L;

	private final Handler handler = new Handler(Looper.getMainLooper());
	private final Runnable expire = () -> finishWith(R.string.pairing_expired);
	@Nullable private AdbMdns mdns;
	private int port = -1;
	private boolean busy;
	private boolean destroyed;

	public static void start(Context context) {
		ContextCompat.startForegroundService(context,
				new Intent(context, PairingService.class).setAction(START));
	}

	/** @return the code without blanks, or null when it is not six digits. */
	@Nullable
	static String cleanCode(@Nullable CharSequence text) {
		if (text == null) return null;
		String code = text.toString().replaceAll("\\s", "");
		return code.matches("[0-9]{6}") ? code : null;
	}

	@Override
	public int onStartCommand(Intent intent, int flags, int startId) {
		String action = (intent == null) ? null : intent.getAction();
		if (START.equals(action)) {
			begin();
		} else if (CODE.equals(action) && (mdns != null)) {
			Bundle results = RemoteInput.getResultsFromIntent(intent);
			String code = cleanCode((results == null) ? null : results.getCharSequence(REPLY));
			if ((code == null) || (port <= 0)) show(R.string.pairing_bad_code);
			else pair(code);
		} else {
			// Cancelled, or an old notification after the service had already ended.
			stopSelf();
		}
		return START_NOT_STICKY;
	}

	private void begin() {
		NotificationManager manager = getSystemService(NotificationManager.class);
		manager.createNotificationChannel(new NotificationChannel(CHANNEL,
				getString(R.string.repair_title), NotificationManager.IMPORTANCE_HIGH));
		manager.cancel(RESULT);
		Notification notification = notification(R.string.pairing_searching);
		if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
			startForeground(ONGOING, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_SHORT_SERVICE);
		} else {
			startForeground(ONGOING, notification);
		}
		handler.removeCallbacks(expire);
		handler.postDelayed(expire, LIFETIME_MILLIS);
		if (mdns != null) return;
		mdns = new AdbMdns(this, AdbMdns.SERVICE_TYPE_TLS_PAIRING, (host, found) ->
				handler.post(() -> {
					if (destroyed || busy || (found == port)) return;
					port = found;
					show(found > 0 ? R.string.pairing_enter_code : R.string.pairing_searching);
				}));
		mdns.start();
	}

	private void pair(String code) {
		if (busy) return;
		busy = true;
		int target = port;
		Context app = getApplicationContext();
		show(R.string.pairing_working);
		new Thread(() -> {
			boolean ok;
			try {
				AdbChannel.pair(app, target, code);
				ok = true;
			} catch (Throwable e) {
				// The message may echo the code, so only the type is logged.
				Log.i("Pairing failed: ", e.getClass().getSimpleName());
				ok = false;
			}
			boolean paired = ok;
			handler.post(() -> {
				busy = false;
				if (destroyed) return;
				if (paired) finishWith(R.string.pairing_done);
				else show(R.string.pairing_failed);
			});
		}, "boreal-pairing").start();
	}

	private void show(int message) {
		getSystemService(NotificationManager.class).notify(ONGOING, notification(message));
	}

	private Notification notification(int message) {
		NotificationCompat.Builder builder = builder(message).setOngoing(true).addAction(0,
				getString(android.R.string.cancel), PendingIntent.getService(this, 2,
						new Intent(this, PairingService.class).setAction(STOP),
						PendingIntent.FLAG_IMMUTABLE));
		if ((port > 0) && !busy) {
			// Mutable so the system can add the typed code; the intent names this service only.
			int flags = PendingIntent.FLAG_UPDATE_CURRENT |
					((Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) ? PendingIntent.FLAG_MUTABLE : 0);
			PendingIntent reply = PendingIntent.getService(this, 1,
					new Intent(this, PairingService.class).setAction(CODE), flags);
			builder.addAction(new NotificationCompat.Action.Builder(0,
					getString(R.string.pairing_code_action), reply).addRemoteInput(
					new RemoteInput.Builder(REPLY).setLabel(getString(R.string.pairing_code_hint))
							.build()).build());
		}
		return builder.build();
	}

	private NotificationCompat.Builder builder(int message) {
		return new NotificationCompat.Builder(this, CHANNEL).setSmallIcon(R.drawable.notification)
				.setContentTitle(getString(R.string.repair_title)).setContentText(getString(message))
				.setStyle(new NotificationCompat.BigTextStyle().bigText(getString(message)))
				.setPriority(NotificationCompat.PRIORITY_HIGH).setOnlyAlertOnce(true)
				.setContentIntent(PendingIntent.getActivity(this, 0,
						new Intent(this, RepairActivity.class), PendingIntent.FLAG_IMMUTABLE));
	}

	private void finishWith(int message) {
		stopForeground(STOP_FOREGROUND_REMOVE);
		getSystemService(NotificationManager.class)
				.notify(RESULT, builder(message).setAutoCancel(true).build());
		stopSelf();
	}

	@Override
	public void onTimeout(int startId) {
		finishWith(R.string.pairing_expired);
	}

	@Override
	public void onDestroy() {
		destroyed = true;
		handler.removeCallbacks(expire);
		if (mdns != null) mdns.stop();
		mdns = null;
		super.onDestroy();
	}

	@Nullable
	@Override
	public IBinder onBind(Intent intent) {
		return null;
	}
}
