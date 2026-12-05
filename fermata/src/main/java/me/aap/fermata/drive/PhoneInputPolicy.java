package me.aap.fermata.drive;

/**
 * When touches may be passed to the phone: only while a watched car screen shows no cover and the
 * car stands still. Stricter than the picture lock and independent of its setting.
 */
final class PhoneInputPolicy {
	private PhoneInputPolicy() {
	}

	static boolean allows(boolean watched, boolean covered, boolean permission, boolean moving) {
		return watched && !covered && permission && !moving;
	}
}
