package me.aap.fermata.ui.fragment;

import android.widget.Toast;

import androidx.annotation.Nullable;

import me.aap.fermata.R;
import me.aap.fermata.auto.AutomotiveNavigationController;
import me.aap.fermata.drive.SplitScreenPolicy;
import me.aap.fermata.media.lib.MediaLib.PlayableItem;
import me.aap.fermata.ui.activity.MainActivityDelegate;
import me.aap.fermata.ui.activity.MainActivityListener;
import me.aap.fermata.ui.view.BodyLayout;
import me.aap.utils.app.App;

/**
 * "Harita + TV": plays the last live TV channel in the normal TV screen (video on one side) and
 * asks the car host to put the mirrored phone map on the other side. The speed lock is untouched:
 * the video side is covered by the usual cover, see
 * {@link me.aap.fermata.drive.DriveGuard}.
 */
final class SplitMapTv {
	private static final long WAIT_MILLIS = 10_000L;

	private SplitMapTv() {
	}

	static void open(MainActivityDelegate a, int tvScreenId) {
		PlayableItem current = a.getMediaServiceBinder().getCurrentItem();
		if (isLiveVideo(current)) {
			start(a, current);
			return;
		}
		a.getLib().getLastPlayedItem().main().onCompletion((item, error) -> {
			if ((error == null) && isLiveVideo(item)) {
				start(a, item);
				return;
			}
			// Nothing to show on the TV side yet: pick a channel in the normal TV screen first.
			Toast.makeText(a.getContext(), R.string.boreal_split_need_tv, Toast.LENGTH_LONG).show();
			if (tvScreenId != 0) {
				a.setActiveNavItemId(R.id.dashboard_fragment);
				a.showFragmentWhenReady(tvScreenId);
			}
		});
	}

	private static boolean isLiveVideo(@Nullable PlayableItem item) {
		return SplitScreenPolicy.canStartTv(item != null, (item != null) && item.isVideo(),
				(item != null) && item.isStream());
	}

	private static void start(MainActivityDelegate a, PlayableItem item) {
		DashboardPlayableNavigator.playAndGoToPlayable(a, item);
		new Waiter(a).begin();
	}

	/** Waits until the body shows video next to the list, then asks for the map pane. */
	private static final class Waiter implements MainActivityListener {
		private final MainActivityDelegate a;
		private boolean finished;
		private final Runnable timeout = () -> finish(false);

		Waiter(MainActivityDelegate a) {
			this.a = a;
		}

		void begin() {
			a.addBroadcastListener(this, MODE_CHANGED | FRAGMENT_CHANGED | ACTIVITY_DESTROY);
			App.get().getHandler().postDelayed(timeout, WAIT_MILLIS);
			App.get().getHandler().post(this::check);
		}

		@Override
		public void onActivityEvent(MainActivityDelegate activity, long e) {
			if (e == ACTIVITY_DESTROY) finish(false);
			else check();
		}

		private void check() {
			if (finished) return;
			BodyLayout body = a.getBody();
			if (body == null) return;
			if (body.isVideoMode()) body.setMode(BodyLayout.Mode.BOTH);
			if (body.isBothMode()) finish(true);
		}

		private void finish(boolean ready) {
			if (finished) return;
			finished = true;
			App.get().getHandler().removeCallbacks(timeout);
			a.removeBroadcastListener(this);
			if (!ready) {
				Toast.makeText(a.getContext(), R.string.boreal_split_failed, Toast.LENGTH_LONG).show();
				return;
			}
			AutomotiveNavigationController.get().open(R.id.dashboard_split_map_action).main()
					.onCompletion((result, error) -> {
						if (result != AutomotiveNavigationController.OpenResult.OPENED) {
							Toast.makeText(a.getContext(), R.string.boreal_split_failed,
									Toast.LENGTH_LONG).show();
						}
					});
		}
	}
}
