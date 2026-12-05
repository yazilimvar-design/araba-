package me.aap.fermata.drive;

/** One warning when picture opens, and another each time the car then passes the limit. */
final class DriveWarningPolicy {
	enum Warning { NONE, OPENED, SPEEDING }

	private boolean visible;
	private boolean fast;

	Warning update(boolean enabled, boolean pictureVisible, boolean nowFast) {
		boolean opened = pictureVisible && !visible;
		boolean sped = pictureVisible && nowFast && (opened || !fast);
		visible = pictureVisible;
		fast = pictureVisible && nowFast;
		if (!enabled) return Warning.NONE;
		if (sped) return Warning.SPEEDING;
		return opened ? Warning.OPENED : Warning.NONE;
	}
}
