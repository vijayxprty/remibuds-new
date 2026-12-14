package app.dailycare;

import android.view.KeyEvent;
import org.junit.Test;
import static org.junit.Assert.*;

public class AlarmKeysTest {
    @Test public void volumeAndHeadsetKeysWorkOnBothAppSurfaces(){
        for(int code:new int[]{KeyEvent.KEYCODE_VOLUME_DOWN,KeyEvent.KEYCODE_VOLUME_UP,
                KeyEvent.KEYCODE_VOLUME_MUTE,KeyEvent.KEYCODE_HEADSETHOOK,KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE}){
            assertTrue(AlarmKeys.handles(code,true,true));
            assertTrue(AlarmKeys.handles(code,false,false));
        }
    }

    @Test public void ordinaryKeysOnlySnoozeOnAlarmScreen(){
        assertTrue(AlarmKeys.handles(KeyEvent.KEYCODE_A,true,false));
        assertTrue(AlarmKeys.handles(KeyEvent.KEYCODE_CAMERA,true,false));
        assertFalse(AlarmKeys.handles(KeyEvent.KEYCODE_A,false,false));
        assertFalse(AlarmKeys.handles(KeyEvent.KEYCODE_ENTER,false,false));
    }

    @Test public void explicitActivationNavigationAndSystemKeysAreNotHijacked(){
        assertTrue(AlarmKeys.handles(KeyEvent.KEYCODE_ENTER,true,false));
        for(int code:new int[]{KeyEvent.KEYCODE_ENTER,KeyEvent.KEYCODE_SPACE,KeyEvent.KEYCODE_DPAD_CENTER,
                KeyEvent.KEYCODE_TAB,KeyEvent.KEYCODE_DPAD_UP,KeyEvent.KEYCODE_SHIFT_LEFT,KeyEvent.KEYCODE_HOME,
                KeyEvent.KEYCODE_BACK,KeyEvent.KEYCODE_POWER,KeyEvent.KEYCODE_SLEEP,KeyEvent.KEYCODE_WAKEUP}){
            assertFalse(AlarmKeys.handles(code,true,true));
        }
    }

    @Test public void pressCanOnlyFireOnFirstUncancelledDown(){
        assertTrue(AlarmKeys.firstDown(KeyEvent.ACTION_DOWN,0,false));
        assertFalse(AlarmKeys.firstDown(KeyEvent.ACTION_DOWN,1,false));
        assertFalse(AlarmKeys.firstDown(KeyEvent.ACTION_UP,0,false));
        assertFalse(AlarmKeys.firstDown(KeyEvent.ACTION_DOWN,0,true));
    }

    @Test public void lockedStartWakeAndScreenOffOnlySnoozeOnce(){
        AlarmKeys.Screen screen=new AlarmKeys.Screen();
        screen.begin(false);
        assertFalse(screen.update(false));
        assertFalse(screen.update(true));
        assertTrue(screen.update(false));
        assertFalse(screen.update(false));
        screen.begin(true);
        assertTrue(screen.update(false));
        screen.begin(false);
        assertFalse(screen.update(false));
    }
}
