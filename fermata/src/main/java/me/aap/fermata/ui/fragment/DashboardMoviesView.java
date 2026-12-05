package me.aap.fermata.ui.fragment;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Typeface;
import android.util.AttributeSet;
import android.view.Gravity;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.Keep;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;

import me.aap.fermata.R;
import me.aap.fermata.ui.activity.MainActivityDelegate;
import me.aap.fermata.ui.view.MediaHubStyle;

/** The "Movies and series" group of the home screen: one text tile per official service. */
@Keep
public final class DashboardMoviesView extends LinearLayout {

	public DashboardMoviesView(Context context, @Nullable AttributeSet attrs) {
		super(context, attrs);
		setOrientation(VERTICAL);
	}

	void bind(MainActivityDelegate activity, boolean editMode) {
		removeAllViews();
		Context ctx = getContext();
		int text = MediaHubStyle.color(ctx, android.R.attr.textColorPrimary, 0xFFEDF5EF);
		TextView title = label(ctx.getString(R.string.movies_group), text, 18);
		title.setPadding(0, dp(4), 0, dp(4));
		addView(title);

		int columns = ctx.getResources().getConfiguration().screenWidthDp >= 600 ? 4 : 2;
		LinearLayout row = null;
		for (int i = 0; i < StreamingServices.ALL.size(); i++) {
			StreamingServices.Service service = StreamingServices.ALL.get(i);
			if (i % columns == 0) {
				row = new LinearLayout(ctx);
				addView(row, new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT));
			}
			TextView tile = label(service.name, text, 16);
			tile.setBackground(BorealTiles.tile(ctx));
			tile.setGravity(Gravity.CENTER_VERTICAL);
			tile.setPadding(dp(14), dp(10), dp(10), dp(10));
			tile.setMinHeight(dp(64));
			tile.setCompoundDrawablesRelativeWithIntrinsicBounds(
					ContextCompat.getDrawable(ctx, R.drawable.boreal_ic_tv), null, null, null);
			tile.setCompoundDrawablePadding(dp(10));
			tile.setCompoundDrawableTintList(ColorStateList.valueOf(text));
			tile.setFocusable(true);
			tile.setClickable(true);
			tile.setOnClickListener(v -> {
				if (!editMode) StreamingServices.open(activity, service);
			});
			LayoutParams p = new LayoutParams(0, LayoutParams.MATCH_PARENT, 1F);
			p.setMargins(0, dp(4), (i % columns == columns - 1) ? 0 : dp(8), dp(4));
			row.addView(tile, p);
		}
	}

	private TextView label(CharSequence value, int color, int size) {
		TextView view = new TextView(getContext());
		view.setText(value);
		view.setTextColor(color);
		view.setTextSize(size);
		view.setTypeface(Typeface.DEFAULT_BOLD);
		return view;
	}

	private int dp(int value) {
		return Math.round(value * getResources().getDisplayMetrics().density);
	}
}
