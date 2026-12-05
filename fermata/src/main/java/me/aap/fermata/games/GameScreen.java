package me.aap.fermata.games;

import android.content.Context;

import androidx.annotation.StringRes;

/** One game: its rules, board and status line. It keeps its state while the player is away. */
abstract class GameScreen {
	@StringRes
	final int title;
	/** Called when the status line or the board has changed. */
	Runnable changed = () -> {
	};

	GameScreen(@StringRes int title) {
		this.title = title;
	}

	abstract BoardView createBoard(Context ctx);

	abstract String status(Context ctx);

	abstract void restart();

	/** Direction buttons are shown for games that return true. */
	boolean usesArrows() {
		return false;
	}

	void direction(Direction d) {
	}

	/** Milliseconds until the next automatic step, or 0 for turn based games. */
	long tickMillis() {
		return 0;
	}

	void tick() {
	}

	/** Called when the game is hidden or blocked; nothing may keep running. */
	void pause() {
	}
}
