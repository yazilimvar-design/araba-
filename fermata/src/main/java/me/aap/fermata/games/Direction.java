package me.aap.fermata.games;

enum Direction {
	LEFT(-1, 0), UP(0, -1), RIGHT(1, 0), DOWN(0, 1);

	final int dx;
	final int dy;

	Direction(int dx, int dy) {
		this.dx = dx;
		this.dy = dy;
	}

	boolean isOpposite(Direction d) {
		return (dx + d.dx == 0) && (dy + d.dy == 0);
	}
}
