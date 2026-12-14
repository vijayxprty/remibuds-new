package app.dailycare;

import android.app.*;import android.content.*;import android.content.pm.ServiceInfo;import android.os.*;import org.json.*;import java.util.*;

/** One alarm surface, with a queue for simultaneous routines. The service is the
 * sole sound owner; opening an alarm screen never restarts its one-minute timer. */
public class RingService extends Service {
    static final String ACTION_START="app.dailycare.RING_START";
    static final int NOTIF_ID=1001;
    static final long CAP_MS=ReminderActions.RING_MS;
    private static RingService instance;
    private final Handler handler=new Handler(Looper.getMainLooper());
    private final LinkedHashMap<String,JSONObject> queue=new LinkedHashMap<>();
    private String currentKey="";
    private final AlarmKeys.Screen screen=new AlarmKeys.Screen();
    private boolean watchingScreen;
    private final BroadcastReceiver screenChanges=new BroadcastReceiver(){
        @Override public void onReceive(Context context,Intent intent){
            if(currentKey.isEmpty())return;
            String action=intent.getAction();
            if(Intent.ACTION_SCREEN_ON.equals(action))screen.update(true);
            if(Intent.ACTION_SCREEN_OFF.equals(action)&&screen.update(false))snoozeActive(null);
        }
    };
    private PowerManager.WakeLock ringWake;
    private void releaseWake(){try{if(ringWake!=null&&ringWake.isHeld())ringWake.release();}catch(Throwable ignored){}ringWake=null;}
    private final Runnable timeout=()->{
        String key=currentKey;
        try{if(!ReminderActions.apply(this,key,"auto",null))resolved(key);}
        catch(Throwable e){RingSound.stop();resolved(key);Reminders.error(this,"Automatic snooze could not be saved. Open Remibuds to review.");}
    };
    static boolean capElapsed(long start,long now){return now-start>=CAP_MS;}
    static boolean start(Context c,JSONObject e){try{
        Intent i=new Intent(c,RingService.class).setAction(ACTION_START).putExtra("entry",e.toString());
        if(Build.VERSION.SDK_INT>=26)c.startForegroundService(i);else c.startService(i);return true;
    }catch(Throwable e2){Reminders.recordRingServiceFailure(c,e2);return false;}}
    static void resolved(String key){RingService service=instance;if(service!=null)service.handler.post(()->{
        service.queue.remove(key);
        if(key.equals(service.currentKey)){service.handler.removeCallbacks(service.timeout);RingSound.stopIfOwned(RingSound.OWNER_SERVICE);service.currentKey="";service.next();}
    });}
    static void stopIfShowing(Context c,String key){resolved(key);}
    static void stop(Context c,boolean keep){RingService service=instance;if(service!=null)service.handler.post(()->{service.queue.clear();service.currentKey="";RingSound.stopIfOwned(RingSound.OWNER_SERVICE);service.stopSelf();});}
    // Called only on the main looper, by an app window or this service's screen
    // receiver. The key check also keeps an outdated window from skipping a
    // second alarm that has just reached the front of the queue.
    static boolean snoozeActive(String expectedKey){
        RingService service=instance;
        if(service==null||service.currentKey.isEmpty())return false;
        String key=service.currentKey;
        if(expectedKey!=null&&!expectedKey.equals(key))return false;
        // Silence immediately, before the disk write and the rescheduling pass.
        // Keep the timeout armed until a successful commit resolves the alarm.
        RingSound.stopIfOwned(RingSound.OWNER_SERVICE);
        try{
            if(!ReminderActions.apply(service,key,"snooze",null))resolved(key);
        }catch(Exception failure){
            Reminders.error(service,"Snooze could not be saved. Check device storage and try again.");
            android.widget.Toast.makeText(service,"Could not save snooze. Please try again.",android.widget.Toast.LENGTH_LONG).show();
        }
        return true;
    }
    @Override public void onCreate(){
        super.onCreate();instance=this;
        // These are protected system broadcasts, available only to a dynamically
        // registered receiver. Never observe sleep outside the ringing service.
        IntentFilter filter=new IntentFilter(Intent.ACTION_SCREEN_OFF);
        filter.addAction(Intent.ACTION_SCREEN_ON);
        try{
            if(Build.VERSION.SDK_INT>=33)registerReceiver(screenChanges,filter,Context.RECEIVER_NOT_EXPORTED);
            else registerReceiver(screenChanges,filter);
            watchingScreen=true;
        }catch(SecurityException denied){CrashReports.record(this,"alarm screen receiver",denied);}
    }
    @Override public int onStartCommand(Intent intent,int flags,int startId){try{
        JSONObject e=new JSONObject(intent==null?"{}":intent.getStringExtra("entry"));String key=e.optString("key");if(key.isEmpty()){stopSelf();return START_NOT_STICKY;}
        // Rehydrate unresolved entries if Android restarted our process between alarms.
        JSONObject shown=new JSONObject(getSharedPreferences(Reminders.PREF,0).getString("shown","{}"));
        for(Iterator<String> it=shown.keys();it.hasNext();){String k=it.next();JSONObject other=shown.getJSONObject(k);if(other.optBoolean("ring")&&System.currentTimeMillis()-other.optLong("at")<86400000L)queue.put(k,other);}
        // An overlapping start can reach us after this alarm has been snoozed.
        // A fresh foreground service must still meet its notification deadline,
        // but a stale start must never play audio or open the alarm activity.
        if(queue.isEmpty()&&currentKey.isEmpty()){
            Reminders.ringChannel(this);
            Notification transientStatus=new Notification.Builder(this,Reminders.CHANNEL_RING)
                .setSmallIcon(android.R.drawable.ic_popup_reminder)
                .setContentTitle(getString(R.string.app_name)).setOnlyAlertOnce(true).build();
            foreground(transientStatus);
        }
        if(currentKey.isEmpty())next();
    }catch(Throwable e){failed(e);}return START_NOT_STICKY;}
    private void foreground(Notification n){
        if(Build.VERSION.SDK_INT>=29)startForeground(NOTIF_ID,n,ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK);else startForeground(NOTIF_ID,n);
    }
    private void next(){try{
        if(queue.isEmpty()){releaseWake();stopForeground(STOP_FOREGROUND_REMOVE);stopSelf();return;}
        JSONObject e=queue.values().iterator().next();currentKey=e.getString("key");
        PowerManager power=getSystemService(PowerManager.class);
        screen.begin(power.isInteractive());
        foreground(Reminders.buildNotification(this,e,true));
        releaseWake();ringWake=power.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK,"Remibuds:alarmMinute");ringWake.acquire(CAP_MS+10_000L);
        RingSound.play(this,Reminders.state(this),RingSound.OWNER_SERVICE);
        handler.removeCallbacks(timeout);handler.postDelayed(timeout,CAP_MS);
    }catch(Throwable e){failed(e);}}
    private void failed(Throwable error){
        Reminders.recordRingServiceFailure(this,error);handler.removeCallbacks(timeout);releaseWake();RingSound.stopIfOwned(RingSound.OWNER_SERVICE);
        for(JSONObject pending:queue.values())try{Reminders.fallback(this,pending);}catch(Throwable ignored){}
        queue.clear();currentKey="";stopSelf();
    }
    @Override public void onDestroy(){
        if(watchingScreen)unregisterReceiver(screenChanges);
        handler.removeCallbacksAndMessages(null);releaseWake();RingSound.stopIfOwned(RingSound.OWNER_SERVICE);try{stopForeground(STOP_FOREGROUND_REMOVE);}catch(Throwable ignored){}if(instance==this)instance=null;super.onDestroy();
    }
    @Override public IBinder onBind(Intent i){return null;}
}
