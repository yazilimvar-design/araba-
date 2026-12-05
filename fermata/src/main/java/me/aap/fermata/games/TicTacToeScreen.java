package me.aap.fermata.games;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.RectF;

import me.aap.fermata.R;

final class TicTacToeScreen extends GameScreen {
	private final TicTacToeGame game = new TicTacToeGame();

	TicTacToeScreen() {
		super(R.string.games_xox);
	}

	@Override
	BoardView createBoard(Context ctx) {
		return new BoardView(ctx, 3, 3) {
			@Override
			void drawCell(Canvas canvas, int i, RectF area) {
				boolean winning = false;
				int[] line = game.winningLine();
				if (line != null) {
					for (int c : line) winning |= c == i;
				}
				fill(canvas, area, winning ? TILE : TILE_DARK);
				if (game.cells[i] != TicTacToeGame.EMPTY) {
					boolean x = game.cells[i] == TicTacToeGame.X;
					label(canvas, area, x ? "X" : "O", x ? ACCENT : TEXT, 0.65f);
				}
			}

			@Override
			void onTap(int i) {
				if (game.isOver()) restart();
				else if (game.play(i)) changed.run();
			}
		};
	}

	@Override
	String status(Context ctx) {
		String state;
		if (game.winner() != TicTacToeGame.EMPTY) {
			state = ctx.getString(R.string.games_xox_winner, name(game.winner()));
		} else if (game.isOver()) {
			state = ctx.getString(R.string.games_xox_draw);
		} else {
			state = ctx.getString(R.string.games_xox_turn, name(game.turn()));
		}
		return state + "\nX: " + game.wins(TicTacToeGame.X) + "   O: " + game.wins(TicTacToeGame.O);
	}

	@Override
	void restart() {
		game.nextRound();
		changed.run();
	}

	private static String name(int player) {
		return (player == TicTacToeGame.X) ? "X" : "O";
	}
}
