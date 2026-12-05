package me.aap.fermata.assistant;

import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.provider.AlarmClock;

import me.aap.fermata.FermataApplication;
import me.aap.utils.log.Log;

/**
 * Hands a task to the phone's own apps. None of these needs a dangerous permission: the dialer
 * only shows the number and the user places the call.
 */
public final class CarIntents {
	private CarIntents() {
	}

	/** Turn-by-turn to a destination; opens the map alone when it is empty. */
	public static boolean navigate(String destination) {
		if (destination.isEmpty()) return start(view("geo:0,0"));
		return start(view("google.navigation:q=" + Uri.encode(destination))) || search(destination);
	}

	/** A map search around the current position, which the maps app determines itself. */
	public static boolean search(String query) {
		return start(view("geo:0,0?q=" + Uri.encode(query)));
	}

	public static boolean dial(String phone) {
		Intent i = new Intent(Intent.ACTION_DIAL);
		if (!phone.isEmpty()) i.setData(Uri.fromParts("tel", phone, null));
		return start(i);
	}

	public static boolean timer(int seconds, String label) {
		return start(new Intent(AlarmClock.ACTION_SET_TIMER)
				.putExtra(AlarmClock.EXTRA_LENGTH, seconds)
				.putExtra(AlarmClock.EXTRA_MESSAGE, label)
				.putExtra(AlarmClock.EXTRA_SKIP_UI, true));
	}

	public static boolean alarm(int minuteOfDay, String label) {
		return start(new Intent(AlarmClock.ACTION_SET_ALARM)
				.putExtra(AlarmClock.EXTRA_HOUR, minuteOfDay / 60)
				.putExtra(AlarmClock.EXTRA_MINUTES, minuteOfDay % 60)
				.putExtra(AlarmClock.EXTRA_MESSAGE, label)
				.putExtra(AlarmClock.EXTRA_SKIP_UI, true));
	}

	private static Intent view(String uri) {
		return new Intent(Intent.ACTION_VIEW, Uri.parse(uri));
	}

	private static boolean start(Intent intent) {
		Context ctx = FermataApplication.get();
		try {
			ctx.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
			return true;
		} catch (ActivityNotFoundException | SecurityException ex) {
			Log.e(ex, "No application for ", intent.getAction());
			return false;
		}
	}
}
