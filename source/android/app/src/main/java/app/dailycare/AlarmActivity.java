package app.dailycare;

import android.app.*;import android.os.*;import android.content.*;import android.graphics.Color;import android.view.*;import android.widget.*;import org.json.*;

/** A native alarm surface, not the app's WebView. Actions persist and finish it. */
public class AlarmActivity extends Activity {
    private boolean night=false;private String key="";private boolean listening=false;
    private final BroadcastReceiver changes=new BroadcastReceiver(){public void onReceive(Context c,Intent i){render();}};
    @Override public void onCreate(Bundle b){super.onCreate(b);if(Build.VERSION.SDK_INT>=33)getOnBackInvokedDispatcher().registerOnBackInvokedCallback(android.window.OnBackInvokedDispatcher.PRIORITY_DEFAULT,this::snoozeAndFinish);if(Build.VERSION.SDK_INT>=27){setShowWhenLocked(true);setTurnScreenOn(true);}else getWindow().addFlags(WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED|WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON);getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR|View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR);key=getIntent().getStringExtra("careKey");render();}
    @Override public void onNewIntent(Intent i){super.onNewIntent(i);setIntent(i);key=i.getStringExtra("careKey");render();}
    @android.annotation.SuppressLint("UnspecifiedRegisterReceiverFlag") // Legacy branch below API 33; modern receivers are NOT_EXPORTED.
    @Override public void onStart(){super.onStart();IntentFilter f=new IntentFilter(ReminderActions.CHANGED);if(Build.VERSION.SDK_INT>=33)registerReceiver(changes,f,Context.RECEIVER_NOT_EXPORTED);else registerReceiver(changes,f);listening=true;render();}
    @Override public void onStop(){if(listening){unregisterReceiver(changes);listening=false;}super.onStop();}
    private android.graphics.Typeface bodyFace,titleFace;
    private android.graphics.Typeface face(boolean bold){try{if(bodyFace==null){bodyFace=new android.graphics.Typeface.Builder(getAssets(),"web/fonts/notosans.ttf").setFontVariationSettings("'wght' 600").build();titleFace=new android.graphics.Typeface.Builder(getAssets(),"web/fonts/notosans.ttf").setFontVariationSettings("'wght' 850").build();}return bold?titleFace:bodyFace;}catch(Throwable ignored){return android.graphics.Typeface.create("sans-serif-rounded",bold?android.graphics.Typeface.BOLD:android.graphics.Typeface.NORMAL);}}
    private android.graphics.drawable.Drawable surface(int color,int stroke){android.graphics.drawable.GradientDrawable d=new android.graphics.drawable.GradientDrawable();d.setColor(color);d.setCornerRadius(dp(20));if(stroke!=0)d.setStroke(dp(1),stroke);return new android.graphics.drawable.RippleDrawable(android.content.res.ColorStateList.valueOf(0x22007f83),d,null);}
    int dp(int n){return (int)(getResources().getDisplayMetrics().density*n);}
    TextView text(String value,int sp){TextView t=new TextView(this);t.setText(value);t.setTextSize(sp);t.setTypeface(face(sp>=24));t.setTextColor(night?0xffe8f1fa:0xff18364b);t.setGravity(android.view.Gravity.CENTER);t.setPadding(0,dp(10),0,dp(10));t.setLineSpacing(dp(3),1);return t;}
    void button(LinearLayout l,String title,String action,String member){Button b=new Button(this);boolean primary="record".equals(action),dismiss="dismiss".equals(action);b.setText(title);b.setAllCaps(false);b.setTypeface(face(true));b.setTextSize(dismiss?15:18);b.setTextColor(primary?(night?0xff042635:Color.WHITE):(night?0xffc5e9f1:0xff006878));b.setMinHeight(dp(dismiss?48:60));b.setPadding(dp(18),dp(14),dp(18),dp(14));b.setBackground(surface(primary?(night?0xff70deda:0xff006b79):dismiss?Color.TRANSPARENT:(night?0xff203747:0xffd9f2f1),dismiss?0:primary?Color.rgb(0,106,109):Color.rgb(206,225,214)));LinearLayout.LayoutParams size=new LinearLayout.LayoutParams(-1,-2);size.setMargins(0,dp(8),0,dp(6));l.addView(b,size);b.setOnClickListener(v->{try{if(ReminderActions.apply(this,key,action,member)){render();}else Toast.makeText(this,"This reminder is no longer pending.",Toast.LENGTH_SHORT).show();}catch(Throwable e){Toast.makeText(this,"Could not save. Please try again.",Toast.LENGTH_LONG).show();}});}
    // Keep a single pose through onCreate/onStart and state callbacks, never an Activity-wide atlas.
    private AlarmArt currentArt;
    private android.graphics.Bitmap currentPose;
    private void addBuddy(LinearLayout content, AlarmArt art) {
        if (currentArt != art || currentPose == null) {
            currentPose = art.load(getAssets());
            if (currentPose == null && art != AlarmArt.HELLO) {
                art = AlarmArt.HELLO;
                currentPose = art.load(getAssets());
            }
            if (currentPose == null) return;
            currentArt = art;
        }
        ImageView buddy = new ImageView(this);
        buddy.setImageBitmap(currentPose);
        buddy.setTag("alarm-art:" + currentArt.id);
        buddy.setScaleType(ImageView.ScaleType.FIT_CENTER);
        buddy.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        LinearLayout.LayoutParams size = new LinearLayout.LayoutParams(dp(136), dp(136));
        size.gravity = Gravity.CENTER;
        size.setMargins(0, dp(12), 0, dp(12));
        content.addView(buddy, size);
    }
    void render(){try{
        JSONObject e=ReminderActions.shown(this,key);if(e==null){finishAndRemoveTask();return;}
        JSONObject s=Reminders.state(this);night=AppAppearance.night(this);getWindow().setStatusBarColor(AppAppearance.background(night));getWindow().setNavigationBarColor(AppAppearance.background(night));getWindow().getDecorView().setSystemUiVisibility(night?0:View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR|View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR);ScrollView scroll=new ScrollView(this);scroll.setFillViewport(true);scroll.setBackgroundColor(AppAppearance.background(night));LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.VERTICAL);l.setPadding(dp(28),dp(40),dp(28),dp(28));l.setBackgroundColor(AppAppearance.background(night));scroll.addView(l);ScreenFrame.attach(this,scroll,AppAppearance.background(night));
        l.addView(text(getString(R.string.app_name),18));
        JSONArray members=e.optJSONArray("occurrences");java.util.Set<String> done=Plan.complete(s);
        addBuddy(l,AlarmArt.forAlarm(s,e,done,System.currentTimeMillis()));
        l.addView(text(e.optString("title","Reminder"),28));l.addView(text(e.optString("body"),16));
        if(members!=null&&members.length()>1){for(int i=0;i<members.length();i++){String m=members.getString(i);if(done.contains(m)||s.optJSONObject("snoozes")!=null&&s.getJSONObject("snoozes").optLong(m,0)>System.currentTimeMillis())continue;JSONObject r=ReminderActions.routine(s,m.split("\\|")[0]);if(r!=null)button(l,"Record: "+r.optString("name"),"record",m);}}
        else button(l,ReminderActions.label(e),"record",null);
        button(l,"Snooze "+ReminderActions.snoozeMinutes(s)+" minutes","snooze",null);button(l,"Dismiss alarm","dismiss",null);
        l.addView(text("Press a volume button to snooze. Unanswered alarms snooze after 1 minute, up to 3 times.",14));
    }catch(Throwable e){finishAndRemoveTask();}}
    @Override public boolean dispatchKeyEvent(KeyEvent event){
        if(!AlarmKeys.handles(event.getKeyCode(),true,getCurrentFocus() instanceof Button))
            return super.dispatchKeyEvent(event);
        if(AlarmKeys.firstDown(event.getAction(),event.getRepeatCount(),event.isCanceled()))
            snoozeAndFinish();
        // Ignore repeat and key-up events for the same press.
        return true;
    }
    @android.annotation.SuppressLint("GestureBackNavigation") // API 26–32 fallback.
    @Override public void onBackPressed(){snoozeAndFinish();}
    private void snoozeAndFinish(){
        if(isFinishing())return;
        try{
            // If the service exited while this surface was open, apply only
            // this surface's still-pending occurrence. Never touch the next one.
            if(!RingService.snoozeActive(key))ReminderActions.apply(this,key,"snooze",null);
            if(ReminderActions.shown(this,key)==null)finishAndRemoveTask();
        }catch(Exception error){Toast.makeText(this,"Could not save snooze. Please try again.",Toast.LENGTH_LONG).show();}
    }
}
