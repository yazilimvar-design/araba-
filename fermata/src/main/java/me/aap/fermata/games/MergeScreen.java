package me.aap.fermata.games;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.RectF;

import java.util.Random;

import me.aap.fermata.R;

final class MergeScreen extends GameScreen {
	private final MergeGame game = new MergeGame(new Random());

	MergeScreen() {
		super(R.string.games_merge);
	}

	@Override
	BoardView createBoard(Context ctx) {
		return new BoardView(ctx, MergeGame.SIZE, MergeGame.SIZE) {
			@Override
			void drawCell(Canvas canvas, int i, RectF area) {
				int v = game.cells[i];
				if (v == 0) {
					fill(canvas, area, TILE_DARK);
					return;
				}
				// From cedar green towards warm gold as the number grows.
				float t = Math.min(1f, (Integer.numberOfTrailingZeros(v) - 1) / 10f);
				int color = androidx.core.graphics.ColorUtils.blendARGB(TILE, ACCENT, t);
				fill(canvas, area, color);
				label(canvas, area, String.valueOf(v), t > 0.45f ? TILE_DARK : TEXT,
						v < 1000 ? 0.42f : 0.3f);
			}

			@Override
			void onSwipe(Direction d) {
				direction(d);
			}
		};
	}

	@Override
	boolean usesArrows() {
		return true;
	}

	@Override
	void direction(Direction d) {
		if (game.move(d)) changed.run();
	}

	@Override
	String status(Context ctx) {
		int text = game.isOver() ? R.string.games_over_score :
				game.isWon() ? R.string.games_won_score : R.string.games_score;
		return ctx.getString(text, game.score());
	}

	@Override
	void restart() {
		game.reset();
		changed.run();
	}
}
