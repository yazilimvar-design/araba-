package me.aap.fermata.games;

import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.Nullable;
import androidx.annotation.StringRes;

import java.util.List;

import me.aap.fermata.R;
import me.aap.fermata.drive.DrivePermissionActivity;
import me.aap.fermata.drive.ParkedGate;

/**
 * The games menu and the open game. In a car everything is covered while the car is moving or
 * location permission is missing. All timing is tied to this view being visible, so nothing runs in the background.
 */
@SuppressLint("ViewConstructor")
final class GamesView extends FrameLayout {
	private static final long GATE_MILLIS = 500L;
	private static final int BACKGROUND = 0xFF0F1F19;
	private final boolean carScreen;
	private final List<GameScreen> games;
	private final FrameLayout content;
	private final TextView blockedText;
	private final View permissionButton;
	private final LinearLayout cover;
	@Nullable private GameScreen current;
	@Nullable private TextView status;
	@Nullable private View board;
	/** Null while hidden. */
	@Nullable private ParkedGate.Status gate;
	private boolean ticking;
	private final Runnable gateCheck = new Runnable() {
		@Override
		public void run() {
			checkGate();
			postDelayed(this, GATE_MILLIS);
		}
	};
	private final Runnable step = () -> {
		ticking = false;
		if ((current == null) || !isActive()) return;
		current.tick();
		schedule();
	};

	GamesView(Context ctx, boolean carScreen, List<GameScreen> games) {
		super(ctx);
		this.carScreen = carScreen;
		this.games = games;
		setBackgroundColor(BACKGROUND);
		content = new FrameLayout(ctx);
		addView(content);
		cover = new LinearLayout(ctx);
		cover.setOrientation(LinearLayout.VERTICAL);
		cover.setGravity(Gravity.CENTER);
		cover.setBackgroundColor(BACKGROUND);
		cover.setClickable(true);
		blockedText = text("", 22);
		cover.addView(blockedText);
		permissionButton = button(R.string.drive_location_allow,
				() -> DrivePermissionActivity.open(getContext()));
		cover.addView(permissionButton, new LinearLayout.LayoutParams(
				ViewGroup.LayoutParams.WRAP_CONTENT, dp(72)));
		cover.setVisibility(GONE);
		addView(cover);
		showMenu();
	}

	/** True if a game was open and the menu is shown instead. */
	boolean back() {
		if (current == null) return false;
		showMenu();
		return true;
	}

	@Override
	protected void onAttachedToWindow() {
		super.onAttachedToWindow();
		removeCallbacks(gateCheck);
		gateCheck.run();
	}

	@Override
	protected void onDetachedFromWindow() {
		removeCallbacks(gateCheck);
		stop();
		ParkedGate.release(this);
		super.onDetachedFromWindow();
	}

	@Override
	protected void onWindowVisibilityChanged(int visibility) {
		super.onWindowVisibilityChanged(visibility);
		if (!isAttachedToWindow()) return;
		removeCallbacks(gateCheck);
		gateCheck.run();
	}

	private void checkGate() {
		if ((getWindowVisibility() != VISIBLE) || !isShown()) {
			stop();
			ParkedGate.release(this);
			gate = null;
			return;
		}
		ParkedGate.Status previous = gate;
		gate = ParkedGate.check(this, carScreen);
		// Ticks twice a second; the blocked cover needs no new text or layout while unchanged.
		if ((gate == previous) && (gate != ParkedGate.Status.PARKED)) return;
		if (gate == ParkedGate.Status.PARKED) {
			cover.setVisibility(GONE);
			content.setVisibility(VISIBLE);
			schedule();
			return;
		}
		stop();
		blockedText.setText(gate == ParkedGate.Status.NO_PERMISSION ?
				R.string.games_blocked_permission : R.string.games_blocked_moving);
		permissionButton.setVisibility(gate == ParkedGate.Status.NO_PERMISSION ? VISIBLE : GONE);
		content.setVisibility(INVISIBLE);
		cover.setVisibility(VISIBLE);
	}

	private boolean isActive() {
		return (gate == ParkedGate.Status.PARKED) && (getWindowVisibility() == VISIBLE) && isShown();
	}

	private void schedule() {
		if (ticking || (current == null) || !isActive()) return;
		long delay = current.tickMillis();
		if (delay <= 0) return;
		ticking = true;
		postDelayed(step, delay);
	}

	private void stop() {
		removeCallbacks(step);
		ticking = false;
		if (current == null) return;
		current.pause();
		refresh();
	}

	private void refresh() {
		if (current == null) return;
		if (status != null) status.setText(current.status(getContext()));
		if (board != null) board.invalidate();
	}

	private void showMenu() {
		stop();
		current = null;
		status = null;
		board = null;
		content.removeAllViews();
		Context ctx = getContext();
		LinearLayout menu = new LinearLayout(ctx);
		menu.setOrientation(LinearLayout.VERTICAL);
		LinearLayout row = null;
		for (int i = 0; i < games.size(); i++) {
			if (i % 2 == 0) {
				row = new LinearLayout(ctx);
				menu.addView(row, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1));
			}
			GameScreen game = games.get(i);
			row.addView(button(game.title, () -> show(game)), weighted(true));
		}
		content.addView(menu);
	}

	private void show(GameScreen game) {
		stop();
		current = game;
		content.removeAllViews();
		Context ctx = getContext();
		BoardView view = game.createBoard(ctx);
		board = view;
		status = text("", 20);
		game.changed = () -> {
			refresh();
			schedule();
		};

		LinearLayout side = new LinearLayout(ctx);
		side.setOrientation(LinearLayout.VERTICAL);
		side.setGravity(Gravity.CENTER);
		side.addView(status);
		if (game.usesArrows()) {
			side.addView(arrows(game, Direction.UP), row(1));
			side.addView(arrows(game, Direction.LEFT, Direction.DOWN, Direction.RIGHT), row(1));
		}
		LinearLayout actions = new LinearLayout(ctx);
		actions.addView(button(R.string.games_restart, game::restart), weighted(true));
		actions.addView(button(R.string.games_menu, this::showMenu), weighted(true));
		side.addView(actions, row(1));

		// Side by side on wide car screens, stacked on an upright phone.
		LinearLayout layout = new LinearLayout(ctx) {
			@Override
			protected void onMeasure(int widthSpec, int heightSpec) {
				boolean wide = MeasureSpec.getSize(widthSpec) > MeasureSpec.getSize(heightSpec);
				int orientation = wide ? HORIZONTAL : VERTICAL;
				if (getOrientation() != orientation) {
					setOrientation(orientation);
					for (int i = 0; i < getChildCount(); i++) {
						getChildAt(i).setLayoutParams(weighted(wide, (i == 0) ? 3 : 2));
					}
				}
				super.onMeasure(widthSpec, heightSpec);
			}
		};
		layout.addView(view, weighted(true, 3));
		layout.addView(side, weighted(true, 2));
		content.addView(layout);
		refresh();
		schedule();
	}

	private LinearLayout arrows(GameScreen game, Direction... directions) {
		LinearLayout line = new LinearLayout(getContext());
		line.setGravity(Gravity.CENTER);
		for (Direction d : directions) {
			String arrow = switch (d) {
				case LEFT -> "←";
				case UP -> "↑";
				case RIGHT -> "→";
				case DOWN -> "↓";
			};
			TextView key = button(0, () -> game.direction(d));
			key.setText(arrow);
			key.setTextSize(30);
			LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(dp(88),
					ViewGroup.LayoutParams.MATCH_PARENT);
			p.setMargins(dp(4), dp(4), dp(4), dp(4));
			line.addView(key, p);
		}
		return line;
	}

	private TextView button(@StringRes int label, Runnable action) {
		TextView view = text("", 20);
		if (label != 0) view.setText(label);
		GradientDrawable shape = new GradientDrawable();
		shape.setColor(BoardView.TILE);
		shape.setCornerRadius(dp(14));
		GradientDrawable focused = new GradientDrawable();
		focused.setColor(BoardView.TILE);
		focused.setCornerRadius(dp(14));
		focused.setStroke(dp(3), BoardView.ACCENT);
		android.graphics.drawable.StateListDrawable states = new android.graphics.drawable.StateListDrawable();
		states.addState(new int[]{android.R.attr.state_focused}, focused);
		states.addState(new int[]{android.R.attr.state_pressed}, focused);
		states.addState(new int[0], shape);
		view.setBackground(states);
		view.setMinHeight(dp(64));
		view.setMinWidth(dp(160));
		view.setFocusable(true);
		view.setOnClickListener(v -> action.run());
		return view;
	}

	private TextView text(String value, int sp) {
		TextView view = new TextView(getContext());
		view.setText(value);
		view.setTextSize(sp);
		view.setTextColor(Color.WHITE);
		view.setGravity(Gravity.CENTER);
		int pad = dp(8);
		view.setPadding(pad, pad, pad, pad);
		return view;
	}

	private LinearLayout.LayoutParams row(float weight) {
		return new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, weight);
	}

	private LinearLayout.LayoutParams weighted(boolean horizontal) {
		return weighted(horizontal, 1);
	}

	private LinearLayout.LayoutParams weighted(boolean horizontal, float weight) {
		LinearLayout.LayoutParams p = horizontal ?
				new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, weight) :
				new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, weight);
		p.setMargins(dp(6), dp(6), dp(6), dp(6));
		return p;
	}

	private int dp(int value) {
		return Math.round(value * getResources().getDisplayMetrics().density);
	}
}
