package me.aap.fermata.ui.fragment;

import android.content.Context;
import android.content.Intent;

import java.util.List;

import me.aap.fermata.ui.activity.MainActivityDelegate;
import me.aap.utils.log.Log;

/**
 * Official subscription services, by name only (no logos). The phone prefers the installed official
 * app; otherwise, and always on a car screen, the official site opens in the Boreal browser, where
 * the speed lock applies. Sign in, DRM and device limits are entirely the service's own.
 */
final class StreamingServices {
	static final List<Service> ALL = List.of(
			new Service("Netflix", "com.netflix.mediaclient", "https://www.netflix.com/"),
			new Service("Prime Video", "com.amazon.avod.thirdpartyclient",
					"https://www.primevideo.com/"),
			new Service("beIN CONNECT", "com.digiturk.iq.mobil", "https://www.beinconnect.com.tr/"),
			new Service("TV+", "com.turkcell.ott", "https://tvplus.com.tr/"));

	private StreamingServices() {
	}

	static void open(MainActivityDelegate activity, Service service) {
		if (!activity.isCarActivity() &&
				!activity.getRuntimeHostMode().usesAutomotivePresentation()) {
			Context ctx = activity.getContext();
			Intent app = ctx.getPackageManager().getLaunchIntentForPackage(service.packageName);
			if (app != null) {
				try {
					ctx.startActivity(app.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
					return;
				} catch (RuntimeException ex) {
					Log.e(ex, "Unable to open ", service.packageName);
				}
			}
		}
		DemTvActions.openWeb(activity, service.url);
	}

	static final class Service {
		final String name;
		final String packageName;
		final String url;

		private Service(String name, String packageName, String url) {
			this.name = name;
			this.packageName = packageName;
			this.url = url;
		}
	}
}
