package me.aap.fermata.ui.fragment;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Typeface;
import android.util.AttributeSet;
import android.view.Gravity;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.DrawableRes;
import androidx.annotation.Keep;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;

import java.util.List;

import me.aap.fermata.R;
import me.aap.fermata.ui.view.MediaHubStyle;

/** A titled group of small text tiles on the home screen. */
@Keep
public final class DashboardTilesView extends LinearLayout {

	public DashboardTilesView(Context context, @Nullable AttributeSet attrs) {
		super(context, attrs);
		setOrientation(VERTICAL);
	}

	void bind(CharSequence heading, List<Tile> tiles, boolean editMode) {
		removeAllViews();
		Context ctx = getContext();
		int text = MediaHubStyle.color(ctx, android.R.attr.textColorPrimary, 0xFFEDF5EF);
		TextView title = label(heading, text, 18);
		title.setPadding(0, dp(4), 0, dp(4));
		addView(title);

		int columns = ctx.getResources().getConfiguration().screenWidthDp >= 600 ? 4 : 2;
		LinearLayout row = null;
		// Colours are looked up from the theme once per group, not once per tile.
		android.graphics.drawable.Drawable.ConstantState background =
				BorealTiles.tile(ctx).getConstantState();
		for (int i = 0; i < tiles.size(); i++) {
			Tile t = tiles.get(i);
			if (i % columns == 0) {
				row = new LinearLayout(ctx);
				row.setWeightSum(columns);
				addView(row, new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT));
			}
			TextView tile = label(t.label, text, 16);
			tile.setBackground((background != null) ? background.newDrawable(getResources()) :
					BorealTiles.tile(ctx));
			tile.setGravity(Gravity.CENTER_VERTICAL);
			tile.setPadding(dp(14), dp(10), dp(10), dp(10));
			tile.setMinHeight(dp(64));
			tile.setCompoundDrawablesRelativeWithIntrinsicBounds(
					ContextCompat.getDrawable(ctx, t.icon), null, null, null);
			tile.setCompoundDrawablePadding(dp(10));
			tile.setCompoundDrawableTintList(ColorStateList.valueOf(text));
			tile.setFocusable(true);
			tile.setClickable(true);
			tile.setOnClickListener(v -> {
				if (!editMode) t.click.run();
			});
			if (t.longClick != null) tile.setOnLongClickListener(v -> {
				if (!editMode) t.longClick.run();
				return true;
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

	static final class Tile {
		final CharSequence label;
		@DrawableRes final int icon;
		final Runnable click;
		@Nullable final Runnable longClick;

		Tile(CharSequence label, @DrawableRes int icon, Runnable click, @Nullable Runnable longClick) {
			this.label = label;
			this.icon = icon;
			this.click = click;
			this.longClick = longClick;
		}
	}
}
