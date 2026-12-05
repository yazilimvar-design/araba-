package me.aap.fermata.games;

/** XOX for two players taking turns on the same screen. */
final class TicTacToeGame {
	static final int EMPTY = 0;
	static final int X = 1;
	static final int O = 2;
	private static final int[][] LINES = {{0, 1, 2}, {3, 4, 5}, {6, 7, 8}, {0, 3, 6}, {1, 4, 7},
			{2, 5, 8}, {0, 4, 8}, {2, 4, 6}};

	final int[] cells = new int[9];
	private int starter = X;
	private int turn = X;
	private int winner = EMPTY;
	private int[] line;
	private int moves;
	private final int[] wins = new int[3];

	/** Starts the next round; the players take turns to begin. */
	void nextRound() {
		if (moves > 0) starter = other(starter);
		java.util.Arrays.fill(cells, EMPTY);
		turn = starter;
		winner = EMPTY;
		line = null;
		moves = 0;
	}

	boolean play(int i) {
		if ((i < 0) || (i >= cells.length) || isOver() || (cells[i] != EMPTY)) return false;
		cells[i] = turn;
		moves++;
		for (int[] l : LINES) {
			if ((cells[l[0]] == turn) && (cells[l[1]] == turn) && (cells[l[2]] == turn)) {
				winner = turn;
				line = l;
				wins[turn]++;
				return true;
			}
		}
		turn = other(turn);
		return true;
	}

	int turn() {
		return turn;
	}

	int winner() {
		return winner;
	}

	int[] winningLine() {
		return line;
	}

	int wins(int player) {
		return wins[player];
	}

	boolean isOver() {
		return (winner != EMPTY) || (moves == cells.length);
	}

	private static int other(int player) {
		return (player == X) ? O : X;
	}
}
