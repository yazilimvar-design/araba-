package me.aap.fermata.games;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.RectF;

import java.util.Random;

import me.aap.fermata.R;

final class MemoryScreen extends GameScreen {
	/** Plain geometric symbols; the variation selector keeps them from turning into emoji. */
	private static final String[] SYMBOLS = {"●", "▲︎", "■", "★",
			"◆", "♥︎", "✚", "♣︎"};
	private static final int[] COLORS = {0xFFE5484D, 0xFFF0B45A, 0xFF6FB7FF, 0xFFF6E58D,
			0xFFC59BFF, 0xFFFF8FB1, 0xFF76DFC5, 0xFFFFFFFF};
	private static final long SHOW_MILLIS = 1_200L;
	private final MemoryGame game = new MemoryGame(new Random());
	private BoardView board;
	private final Runnable close = () -> {
		game.closeMismatch();
		if (board != null) board.invalidate();
	};

	MemoryScreen() {
		super(R.string.games_memory);
	}

	@Override
	BoardView createBoard(Context ctx) {
		return board = new BoardView(ctx, 4, 4) {
			@Override
			void drawCell(Canvas canvas, int i, RectF area) {
				if (!game.isFaceUp(i)) {
					fill(canvas, area, TILE);
					label(canvas, area, "?", TEXT, 0.4f);
					return;
				}
				fill(canvas, area, game.isFound(i) ? 0xFF10231B : TILE_DARK);
				label(canvas, area, SYMBOLS[game.cards[i]], COLORS[game.cards[i]], 0.6f);
			}

			@Override
			void onTap(int i) {
				removeCallbacks(close);
				MemoryGame.Result result = game.open(i);
				if (result == MemoryGame.Result.MISMATCH) postDelayed(close, SHOW_MILLIS);
				changed.run();
			}
		};
	}

	@Override
	String status(Context ctx) {
		return ctx.getString(game.isDone() ? R.string.games_memory_done : R.string.games_turns,
				game.turns());
	}

	@Override
	void restart() {
		pause();
		game.reset();
		changed.run();
	}

	@Override
	void pause() {
		if (board != null) board.removeCallbacks(close);
		game.closeMismatch();
	}
}
