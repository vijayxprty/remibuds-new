package app.dailycare;

import android.view.KeyEvent;

/** Key routing is local to Remibuds windows, for the lifetime of an active alarm. */
final class AlarmKeys {
    private AlarmKeys() {}

    static boolean handles(int code, boolean alarmScreen, boolean buttonFocused) {
        switch (code) {
            case KeyEvent.KEYCODE_VOLUME_UP:
            case KeyEvent.KEYCODE_VOLUME_DOWN:
            case KeyEvent.KEYCODE_VOLUME_MUTE:
            case KeyEvent.KEYCODE_HEADSETHOOK:
            case KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE:
            case KeyEvent.KEYCODE_MEDIA_PLAY:
            case KeyEvent.KEYCODE_MEDIA_PAUSE:
            case KeyEvent.KEYCODE_MEDIA_STOP:
            case KeyEvent.KEYCODE_MEDIA_NEXT:
            case KeyEvent.KEYCODE_MEDIA_PREVIOUS:
                return true;
            // Back goes through Android's Back dispatcher. Power is observed by
            // the ringing service when Android makes the device non-interactive.
            case KeyEvent.KEYCODE_BACK:
            case KeyEvent.KEYCODE_POWER:
            case KeyEvent.KEYCODE_SLEEP:
            case KeyEvent.KEYCODE_WAKEUP:
            case KeyEvent.KEYCODE_HOME:
            case KeyEvent.KEYCODE_APP_SWITCH:
            case KeyEvent.KEYCODE_UNKNOWN:
            // Keep keyboard navigation and explicit button activation usable.
            case KeyEvent.KEYCODE_TAB:
            case KeyEvent.KEYCODE_DPAD_UP:
            case KeyEvent.KEYCODE_DPAD_DOWN:
            case KeyEvent.KEYCODE_DPAD_LEFT:
            case KeyEvent.KEYCODE_DPAD_RIGHT:
            case KeyEvent.KEYCODE_SHIFT_LEFT:
            case KeyEvent.KEYCODE_SHIFT_RIGHT:
            case KeyEvent.KEYCODE_CTRL_LEFT:
            case KeyEvent.KEYCODE_CTRL_RIGHT:
            case KeyEvent.KEYCODE_META_LEFT:
            case KeyEvent.KEYCODE_META_RIGHT:
            case KeyEvent.KEYCODE_ALT_LEFT:
            case KeyEvent.KEYCODE_ALT_RIGHT:
                return false;
            case KeyEvent.KEYCODE_ENTER:
            case KeyEvent.KEYCODE_NUMPAD_ENTER:
            case KeyEvent.KEYCODE_DPAD_CENTER:
            case KeyEvent.KEYCODE_SPACE:
                return alarmScreen && !buttonFocused;
            default:
                return alarmScreen;
        }
    }

    static boolean firstDown(int action, int repeats, boolean canceled) {
        return action == KeyEvent.ACTION_DOWN && repeats == 0 && !canceled;
    }

    // The device may already be asleep when a locked-screen alarm starts.
    // Only a transition to sleep during the ring constitutes a snooze.
    static final class Screen {
        private boolean awake;
        void begin(boolean interactive) { awake = interactive; }
        boolean update(boolean interactive) {
            boolean fellAsleep = awake && !interactive;
            awake = interactive;
            return fellAsleep;
        }
    }
}
