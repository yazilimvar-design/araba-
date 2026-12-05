package me.aap.fermata.ui.fragment;

import me.aap.fermata.R;
import me.aap.fermata.action.VoiceTriggerKeys;
import me.aap.fermata.ui.activity.MainActivityPrefs;
import me.aap.utils.pref.PreferenceSet;

/** Settings rows for the selectable steering-wheel voice keys and the double press. */
final class VoiceTriggerKeyPrefs {
	private VoiceTriggerKeyPrefs() {
	}

	static void add(PreferenceSet voice) {
		voice.addBooleanPref(o -> {
			o.title = R.string.voice_trigger_double;
			o.subtitle = R.string.voice_trigger_double_sub;
			o.pref = VoiceTriggerKeys.DOUBLE_PRESS;
			o.store = MainActivityPrefs.get();
		});
		PreferenceSet keys = voice.subSet(o -> o.title = R.string.voice_trigger_keys);
		for (int i = 0; i < VoiceTriggerKeys.count(); i++) {
			int index = i;
			keys.addBooleanPref(o -> {
				o.title = VoiceTriggerKeys.title(index);
				o.pref = VoiceTriggerKeys.pref(VoiceTriggerKeys.code(index));
				o.store = MainActivityPrefs.get();
			});
		}
	}
}
