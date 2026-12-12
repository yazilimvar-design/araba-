package me.app.fermatax.auto;

import android.view.ViewGroup;

import androidx.constraintlayout.widget.ConstraintLayout;

import me.aap.fermata.R;
import me.aap.fermata.assistant.CarIntents;
import me.aap.fermata.ui.activity.MainActivityDelegate;
import me.aap.fermata.ui.activity.MainActivityListener;
import me.aap.fermata.ui.view.BodyLayout;
import me.aap.utils.log.Log;

/**
 * Map side of "Harita + TV": the phone's own screen (mirrored with the ordinary capture consent)
 * on the list side of the TV screen, the TV video staying on the video side. The maps app is
 * opened on the phone, not inside the picture: a capture display cannot host another app.
 * One pane at most; it closes when the side by side TV screen is left.
 */
final class SplitMapPane {
	private static SplitMapPane current;

	private final MainActivityDelegate delegate;
	private final BodyLayout body;
	private final InlineMirrorView view;
	private final MainActivityListener listener;

	private SplitMapPane(MainActivityDelegate delegate, BodyLayout body) {
		this.delegate = delegate;
		this.body = body;
		listener = (a, e) -> {
			if (e == MainActivityListener.ACTIVITY_DESTROY || !body.isBothMode()) close();
		};
		view = new InlineMirrorView(body.getContext(), SplitMapPane::close, true, () -> {
			// The picture flows; now the maps app comes to the front of the phone.
			if (!CarIntents.navigate("")) Log.e("No maps application for the split screen");
		});
	}

	/** Puts the map pane next to the TV video; false if the side by side TV screen is not up. */
	static boolean show(MainActivityDelegate delegate) {
		close();
		BodyLayout body = delegate.getBody();
		if ((body == null) || !body.isBothMode()) return false;
		SplitMapPane pane = new SplitMapPane(delegate, body);
		ConstraintLayout.LayoutParams p = new ConstraintLayout.LayoutParams(0, 0);
		p.leftToLeft = ConstraintLayout.LayoutParams.PARENT_ID;
		p.rightToLeft = R.id.guideline;
		p.topToTop = ConstraintLayout.LayoutParams.PARENT_ID;
		p.bottomToBottom = ConstraintLayout.LayoutParams.PARENT_ID;
		body.addView(pane.view, p);
		// Above the list, below the speed cover (which is raised by 200dp).
		pane.view.setTranslationZ(50 * body.getResources().getDisplayMetrics().density);
		delegate.addBroadcastListener(pane.listener, MainActivityListener.MODE_CHANGED |
				MainActivityListener.FRAGMENT_CHANGED | MainActivityListener.ACTIVITY_DESTROY);
		current = pane;
		pane.view.requestFocus();
		return true;
	}

	static void close() {
		SplitMapPane pane = current;
		current = null;
		if (pane == null) return;
		pane.delegate.removeBroadcastListener(pane.listener);
		pane.view.close();
		if (pane.view.getParent() instanceof ViewGroup parent) parent.removeView(pane.view);
	}
}
