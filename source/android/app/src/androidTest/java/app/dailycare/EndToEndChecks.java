package app.dailycare;

import android.app.*;import android.content.*;import android.os.*;import android.service.notification.StatusBarNotification;import android.view.accessibility.AccessibilityNodeInfo;import android.webkit.WebView;import org.json.*;import java.util.*;import java.io.*;import java.lang.reflect.*;

/** Runs only in the separate test APK against disposable emulator records. */
final class EndToEndChecks {
 final ReminderInstrumentation test;final Context c;final JSONArray checks=new JSONArray();
 interface Work{void run()throws Exception;} interface Condition{boolean ok()throws Exception;}
 EndToEndChecks(ReminderInstrumentation t){test=t;c=t.getTargetContext();android.accessibilityservice.AccessibilityServiceInfo info=t.getUiAutomation().getServiceInfo();info.flags|=android.accessibilityservice.AccessibilityServiceInfo.FLAG_RETRIEVE_INTERACTIVE_WINDOWS|android.accessibilityservice.AccessibilityServiceInfo.FLAG_REPORT_VIEW_IDS;t.getUiAutomation().setServiceInfo(info);}
 void require(boolean b,String message){if(!b)throw new AssertionError(message);}
 void main(Work w)throws Exception{Throwable[] failure={null};test.runOnMainSync(()->{try{w.run();}catch(Throwable e){failure[0]=e;}});if(failure[0]!=null)throw new Exception(failure[0]);}
 void until(String description,long timeout,Condition condition)throws Exception{long end=SystemClock.elapsedRealtime()+timeout;while(SystemClock.elapsedRealtime()<end){if(condition.ok())return;Thread.sleep(150);}throw new AssertionError("Timed out: "+description);}
 String shell(String command)throws Exception{try(ParcelFileDescriptor fd=test.getUiAutomation().executeShellCommand(command);InputStream in=new FileInputStream(fd.getFileDescriptor());ByteArrayOutputStream out=new ByteArrayOutputStream()){byte[] b=new byte[4096];int n;while((n=in.read(b))!=-1)out.write(b,0,n);return out.toString("UTF-8");}}
 void pass(String message)throws Exception{checks.put(message);Bundle progress=new Bundle();progress.putString("check",message);test.sendStatus(0,progress);}
 void capture(String name)throws Exception{Thread.sleep(650);android.graphics.Bitmap b=test.getUiAutomation().takeScreenshot();try(OutputStream out=new FileOutputStream(new File(c.getExternalFilesDir(null),"qa-"+name+".png"))){require(b!=null,"screenshot unavailable");b.compress(android.graphics.Bitmap.CompressFormat.PNG,100,out);}}
 boolean resumed(String className)throws Exception{
  String component=c.getPackageName()+"/"+className;
  for(String line:shell("dumpsys activity activities").split("\n")){
   if((line.contains("topResumedActivity=")||line.contains("mResumedActivity:"))&&line.contains(component))return true;
  }
  return false;
 }
 String date(){return Plan.day(Calendar.getInstance());}
 JSONObject base()throws Exception{return new JSONObject().put("version",2).put("routines",new JSONArray()).put("groups",new JSONArray()).put("logs",new JSONArray()).put("snoozes",new JSONObject()).put("settings",new JSONObject().put("enabled",true).put("soundMode","ring").put("snooze",5).put("earlyAlerts",false).put("nudges",new JSONObject().put("enabled",false).put("texts",new JSONArray())));}
 JSONObject routine(String id,String name)throws Exception{return new JSONObject().put("id",id).put("name",name).put("type","tablet").put("times",new JSONArray().put("08:00")).put("days",new JSONArray("[0,1,2,3,4,5,6]")).put("remind",true);}
 String key(String id){return id+"|"+date()+"|08:00";}
 void seed(JSONObject s)throws Exception{main(()->{RingService.stop(c,false);Reminders.cancelKnown(c);c.getSystemService(NotificationManager.class).cancelAll();c.getSharedPreferences(Reminders.PREF,0).edit().clear().commit();Reminders.channel(c);ReminderActions.persist(c,s);Reminders.refresh(c,true);});Thread.sleep(300);}
 MainActivity open()throws Exception{MainActivity a=test.open(null);WebView w=test.web(a);test.awaitPage(w);test.evaluate(w,"localStorage.removeItem('daily-care-personal-v1-place');window.__acceptanceOld=true;true");main(()->w.reload());test.awaitPage(w);Thread.sleep(650);return a;}
 void schedule(JSONObject s,String id,long delay)throws Exception{s.getJSONObject("snoozes").put(key(id),System.currentTimeMillis()+delay);main(()->{ReminderActions.persist(c,s);Reminders.refresh(c,true);});}
 StatusBarNotification notification(String name){for(StatusBarNotification n:c.getSystemService(NotificationManager.class).getActiveNotifications())if(name.equals(String.valueOf(n.getNotification().extras.getCharSequence(Notification.EXTRA_TITLE))))return n;return null;}
 boolean sounding()throws Exception{Field p=RingSound.class.getDeclaredField("player");p.setAccessible(true);android.media.MediaPlayer mp=(android.media.MediaPlayer)p.get(null);if(mp==null)return false;try{return mp.isPlaying();}catch(Exception e){return false;}}
 void click(String label)throws Exception{until("visible control "+label,12000,()->{AccessibilityNodeInfo root=test.getUiAutomation().getRootInActiveWindow();if(root==null)return false;List<AccessibilityNodeInfo> nodes=root.findAccessibilityNodeInfosByText(label);for(AccessibilityNodeInfo n:nodes){n.performAction(AccessibilityNodeInfo.AccessibilityAction.ACTION_SHOW_ON_SCREEN.getId());AccessibilityNodeInfo target=n;for(int i=0;i<4&&target!=null;i++,target=target.getParent())if(target.isClickable()&&target.isEnabled()){target.performAction(AccessibilityNodeInfo.AccessibilityAction.ACTION_SHOW_ON_SCREEN.getId());if(target.performAction(AccessibilityNodeInfo.ACTION_CLICK))return true;}}scroll(root);return false;});Thread.sleep(350);}
 boolean scroll(AccessibilityNodeInfo node){if(node.isScrollable()&&node.performAction(AccessibilityNodeInfo.ACTION_SCROLL_FORWARD))return true;for(int i=0;i<node.getChildCount();i++){AccessibilityNodeInfo child=node.getChild(i);if(child!=null&&scroll(child))return true;}return false;}
 void webTap(WebView web,String selector)throws Exception{
  String quoted=JSONObject.quote(selector);until("UI control "+selector,4000,()->test.evaluate(web,"!!document.querySelector("+quoted+")").equals("true"));test.evaluate(web,"document.querySelector("+quoted+").scrollIntoView({block:'center',behavior:'instant'});true");Thread.sleep(250);
  String raw=test.evaluate(web,"JSON.stringify((()=>{const b=document.querySelector("+quoted+").getBoundingClientRect();return {x:b.x+b.width/2,y:b.y+b.height/2,width:innerWidth}})())");JSONObject point=new JSONObject(new JSONArray("["+raw+"]").getString(0));int[] location=new int[2];main(()->web.getLocationOnScreen(location));float scale=(float)web.getWidth()/(float)point.getDouble("width"),x=location[0]+(float)point.getDouble("x")*scale,y=location[1]+(float)point.getDouble("y")*scale;long now=SystemClock.uptimeMillis();android.view.MotionEvent down=android.view.MotionEvent.obtain(now,now,0,x,y,0),up=android.view.MotionEvent.obtain(now,now+80,1,x,y,0);down.setSource(android.view.InputDevice.SOURCE_TOUCHSCREEN);up.setSource(android.view.InputDevice.SOURCE_TOUCHSCREEN);require(test.getUiAutomation().injectInputEvent(down,true)&&test.getUiAutomation().injectInputEvent(up,true),"touch injection failed");down.recycle();up.recycle();Thread.sleep(350);
 }
 void notifyAction(String title,String label)throws Exception{StatusBarNotification n=notification(title);require(n!=null,"notification missing: "+title);Notification.Action found=null;for(Notification.Action a:n.getNotification().actions)if(a.title.toString().equals(label))found=a;require(found!=null,"action missing: "+label);found.actionIntent.send();}
 JSONObject run(String scenario)throws Exception{
  if("layout".equals(scenario))layout();else if("hardware".equals(scenario))hardware();else if("calendar".equals(scenario))calendar();else if("starlight".equals(scenario))starlight();else if("back".equals(scenario))back();else if("appearance".equals(scenario))appearance();else if("tones".equals(scenario))tones();else if("web".equals(scenario))web();else if("notification".equals(scenario))notification();else if("alarm".equals(scenario))alarm();else if("timeout".equals(scenario))timeout();else if("conflict".equals(scenario))conflict();else if("early".equals(scenario))early();else if("auto-limit".equals(scenario))autoLimit();else if("water".equals(scenario))water();else if("lock".equals(scenario))lock();else if("group".equals(scenario))group();else if("reboot-seed".equals(scenario))rebootSeed();else if("fallback".equals(scenario))fallback();else if("permission".equals(scenario))permission();else if("upgrade".equals(scenario))upgrade();else if("external-seed".equals(scenario))externalSeed();else throw new IllegalArgumentException(scenario);
  return new JSONObject().put("checks",checks);
 }
 void back()throws Exception{
  JSONObject s=base();s.getJSONObject("settings").put("enabled",false);s.getJSONArray("routines").put(routine("a","QA back"));seed(s);MainActivity a=open();WebView w=test.web(a);webTap(w,"[data-page='Routines']");webTap(w,"#add");require(test.evaluate(w,"document.querySelector('dialog').open").equals("true"),"form did not open");shell("input keyevent KEYCODE_BACK");until("back closes modal",4000,()->test.evaluate(w,"document.querySelector('dialog').open").equals("false"));Thread.sleep(400);shell("input keyevent KEYCODE_BACK");until("back returns to Today",4000,()->test.evaluate(w,"document.querySelector('[data-page=Today]').getAttribute('aria-current')==='page'").equals("true"));pass("Modern Android Back closes the form before returning from Routines to Today");
  s=Reminders.state(c);s.getJSONObject("settings").put("enabled",true).put("appearance","night");schedule(s,"a",1500);shell("input keyevent KEYCODE_HOME");until("alarm rings",12000,()->sounding()&&notification("QA back")!=null);notification("QA back").getNotification().contentIntent.send();until("alarm visible",6000,()->resumed(AlarmActivity.class.getName()));capture("alarm-night");shell("input keyevent KEYCODE_BACK");assertKeySnooze("a","QA back","Back",5);pass("Native alarm uses night colours and Back snoozes without recording a medicine");
 }
 void appearance()throws Exception{
  JSONObject s=base();s.getJSONObject("settings").put("enabled",false).put("appearance","day");s.getJSONArray("routines").put(routine("a","Vitamin D")).put(routine("b","Evening walk").put("type","walk").put("times",new JSONArray().put("18:00"))).put(routine("c","Buy milk").put("type","todo").put("dueDate",date()).put("times",new JSONArray().put("19:00")));seed(s);MainActivity a=open();WebView w=test.web(a);
  webTap(w,"[data-log]");require(Reminders.state(c).getJSONArray("logs").length()==1,"manual record did not save");until("record feedback finishes",11000,()->test.evaluate(w,"!document.querySelector('#toast').textContent.trim()").equals("true"));test.evaluate(w,"scrollTo(0,0);true");Thread.sleep(300);capture("today-day");webTap(w,"[data-page='Settings']");webTap(w,"[data-appearance='night']");require(Reminders.state(c).getJSONObject("settings").optString("appearance").equals("night"),"night preference not saved");require(test.evaluate(w,"document.documentElement.dataset.theme").equals("\"night\""),"night theme not applied");capture("settings-night");webTap(w,"[data-page='Today']");capture("today-night");test.evaluate(w,"window.__acceptanceOld=true;true");main(()->w.reload());test.awaitPage(w);require(test.evaluate(w,"document.documentElement.dataset.theme").equals("\"night\""),"night preference lost on reload");require(Reminders.state(c).getJSONArray("routines").length()==3&&Reminders.state(c).getJSONArray("logs").length()==1,"theme changed routine records");pass("Day/night switches persist through native storage and reload without altering routines or history");
  for(String page:new String[]{"Today","History","Routines","Settings"}){
   webTap(w,"[data-page='"+page+"']");
   require(js(w,"document.documentElement.scrollWidth<=innerWidth"),page+" overflows the phone");
   require(js(w,"[...document.images].every(i=>i.complete&&i.naturalWidth>0)"),page+" has a broken image");
   boolean settings="Settings".equals(page);
   require(js(w,"document.body.innerText.includes('Made with love')")==settings,page+" credit footer");
   require(js(w,"document.body.innerText.includes('Private, on this device.')")==settings,page+" privacy footer");
  }
  pass("Only More shows the privacy and creator footers");
  webTap(w,"[data-appearance='day']");webTap(w,"[data-page='Routines']");capture("routines-day");test.evaluate(w,"document.querySelector('#routine-search').value='walk';document.querySelector('#routine-search').dispatchEvent(new Event('input'));true");require(test.evaluate(w,"document.querySelectorAll('[data-routine-search]:not([hidden])').length").equals("1"),"routine search does not filter");require(Reminders.state(c).getJSONArray("routines").length()==3,"search changed stored routines");test.evaluate(w,"document.querySelector('#routine-search').value='';document.querySelector('#routine-search').dispatchEvent(new Event('input'));true");require(test.evaluate(w,"document.querySelectorAll('[data-routine-search]:not([hidden])').length").equals("3"),"clearing search did not restore list");pass("Routine search filters and clears without changing stored reminders");pass("All four installed screens render without horizontal overflow or broken images in night mode");
 }
 void tones()throws Exception{
  JSONObject s=base();s.getJSONObject("settings").put("appearance","night");seed(s);MainActivity a=open();WebView w=test.web(a);webTap(w,"[data-page='Settings']");JSONArray tones=new JSONArray(a.new Bridge().alarmTones());require(tones.length()>0,"system alarm list empty");require(test.evaluate(w,"document.querySelectorAll('[data-preview]').length>0").equals("true"),"tone previews not rendered");webTap(w,"[data-preview='']");until("tone starts",4000,()->"".equals(TonePreview.playingUri()));Field current=TonePreview.class.getDeclaredField("current");current.setAccessible(true);android.media.Ringtone tone=(android.media.Ringtone)current.get(null);require(tone!=null&&tone.isPlaying(),"default ringtone did not play");webTap(w,"[data-preview='']");until("preview stops",3000,()->TonePreview.playingUri()==null);pass("Default alarm tone plays and tapping its preview again stops it");
  require(test.evaluate(w,"!!document.querySelector('#tones-more')").equals("true"),"expand tone list missing");webTap(w,"#tones-more");String uri=tones.getJSONObject(0).getString("uri");test.evaluate(w,"document.querySelector('input[name=tone][value='+CSS.escape("+JSONObject.quote(uri)+")+']').click();true");until("selected ringtone saved",3000,()->uri.equals(Reminders.state(c).getJSONObject("settings").optString("toneUri")));webTap(w,"[data-preview='"+uri+"']");until("selected tone starts",4000,()->uri.equals(TonePreview.playingUri()));webTap(w,"[data-page='Today']");until("leaving settings stops preview",3000,()->TonePreview.playingUri()==null);pass("Full system ringtone list expands, selected tone persists and navigation stops playback");
 }

 // Sample visible scene pixels. A nonzero canvas size alone cannot rule out a black GL surface.
 int[] gardenFrame(WebView web)throws Exception{
  String shape=test.evaluate(web,"(()=>{const r=document.querySelector('#garden-scene').getBoundingClientRect();return [r.left,Math.max(0,r.top),r.right,Math.min(innerHeight,r.bottom),innerWidth]})()");
  JSONArray size=new JSONArray(shape);
  int[] offsets=new int[2];
  main(()->web.getLocationOnScreen(offsets));
  double density=web.getWidth()/size.getDouble(4);
  int x=offsets[0]+(int)Math.ceil(size.getDouble(0)*density);
  int y=offsets[1]+(int)Math.ceil(size.getDouble(1)*density);
  int width=(int)((size.getDouble(2)-size.getDouble(0))*density);
  int height=(int)((size.getDouble(3)-size.getDouble(1))*density);
  require(width>160*density&&height>80*density,"Garden scene is hidden or too small");
  android.graphics.Bitmap frame=test.getUiAutomation().takeScreenshot();
  require(frame!=null,"No screenshot for garden frame check");
  int[] samples=new int[48*48];
  try{
   for(int r=0;r<48;r++)for(int col=0;col<48;col++){
    samples[r*48+col]=frame.getPixel(x+width*(col+1)/49,y+height*(r+1)/49);
   }
  }finally{frame.recycle();}
  return samples;
 }
 void web()throws Exception{
  JSONObject s=base();
  s.getJSONObject("settings").put("enabled",false).put("appearance","night").put("onboarded",true);
  s.getJSONArray("routines").put(routine("a","Vitamin D"));
  seed(s);
  WebView web=test.web(open());
  require(js(web,"!!document.querySelector('.day-fab')&&!!document.querySelector('.water-garden #visit-garden')"),"Missing Today garden button or floating Add");
  webTap(web,"#water-add");
  until("durable water entry",4000,()->WaterCare.total(Reminders.state(c),date())==250);
  until("water feedback clears",12000,()->js(web,"!document.querySelector('#toast').textContent.trim()"));
  test.evaluate(web,"document.querySelector('.water-garden').scrollIntoView({block:'center',behavior:'instant'});true");
  Thread.sleep(400);
  String fullWidth="(()=>{const card=document.querySelector('.water-garden'),r=card.getBoundingClientRect(),css=getComputedStyle(card),"+
    "edge=r.right-parseFloat(css.paddingRight)-parseFloat(css.borderRightWidth);"+
    "return ['#visit-garden','#water-settings','#water-undo'].every(id=>{const b=card.querySelector(id).getBoundingClientRect();return Math.abs(edge-b.right)<12})})()";
  require(js(web,fullWidth),"Visit garden, Settings or Undo still has a blank right column beside Add");
  capture("water-start");
  webTap(web,"#visit-garden");
  String open="!!document.querySelector('#modal[open] .garden-visit #garden-scene')";
  until("garden opens inside the existing app",6000,()->js(web,open));
  until("three available suns",8000,()->js(web,"document.querySelectorAll('#modal [data-sun]:enabled').length===3"));
  Thread.sleep(2700);
  capture("garden-open");
  int[] first=gardenFrame(web);
  Thread.sleep(850);
  int[] second=gardenFrame(web);
  Set<Integer> colors=new HashSet<>();
  int changed=0;
  for(int i=0;i<first.length;i++){colors.add(second[i]);if(first[i]!=second[i])changed++;}
  require(colors.size()>20,"Garden scene is blank");
  pass("Visit garden opens a rendered scene. "+changed+" of "+first.length+" sampled pixels changed between frames");
  for(int i=0;i<3;i++)webTap(web,"[data-sun='"+i+"']");
  until("garden saved",5000,()->{
   JSONObject g=Reminders.state(c).optJSONObject("garden");
   return g!=null&&date().equals(g.optString("sunDate"))&&g.optInt("visits")==1;
  });
  Thread.sleep(1000);
  capture("garden");
  require(Reminders.state(c).getJSONArray("logs").length()==0&&WaterCare.total(Reminders.state(c),date())==250,"Garden fabricated a record");
  webTap(web,"#close");
  until("garden closes",4000,()->js(web,"!document.querySelector('#modal').open"));
  webTap(web,"#visit-garden");
  until("return visit",6000,()->js(web,open));
  shell("input keyevent KEYCODE_BACK");
  until("Back closes garden",4000,()->js(web,"!document.querySelector('#modal').open"));
  require(js(web,"!!document.querySelector('[data-page=Today][aria-current=page]')"),"Back left Today");
  require(Reminders.state(c).getJSONObject("garden").getInt("visits")==1,"Reopening counted a second visit");
  pass("Three touches collect daily sunshine. Close, reopen and Android Back preserve water and medicine records");
  webTap(web,"#water-undo");
  until("durable undo",4000,()->WaterCare.total(Reminders.state(c),date())==0);
  test.evaluate(web,"window.__acceptanceOld=true;true");
  main(()->web.reload());test.awaitPage(web);
  require(js(web,"document.querySelector('.water-garden progress').value===0"),"Water progress changed on reload");
  JSONObject saved=Reminders.state(c);
  require(saved.getJSONArray("logs").length()==0&&saved.getJSONObject("garden").getInt("visits")==1,"Reload lost garden visit or added routine records");
  pass("Installed WebView water log, undo and garden reward persist through reload");
 }

 // Deliver real alarms through AlarmManager. Verify the visible image, not just a category lookup.
 void alarmPicture(AlarmActivity activity,String expected,Map<String,android.graphics.Bitmap> pictures)throws Exception{
  main(()->{
   android.widget.ImageView image=activity.getWindow().getDecorView().findViewWithTag("alarm-art:"+expected);
   android.graphics.Rect visible=new android.graphics.Rect();
   require(image!=null&&image.getDrawable()!=null&&image.getGlobalVisibleRect(visible)&&
     visible.width()>0&&visible.height()>0,"Alarm is missing its visible "+expected+" illustration");
   android.graphics.Bitmap preview=android.graphics.Bitmap.createBitmap(128,128,android.graphics.Bitmap.Config.ARGB_8888);
   android.graphics.Canvas canvas=new android.graphics.Canvas(preview);
   canvas.scale(128f/image.getWidth(),128f/image.getHeight());
   image.draw(canvas);
   boolean painted=false;
   for(int y=0;y<128&&!painted;y+=4)for(int x=0;x<128;x+=4)if((preview.getPixel(x,y)>>>24)>64){painted=true;break;}
   require(painted,"Empty "+expected+" image");
   for(Map.Entry<String,android.graphics.Bitmap> prior:pictures.entrySet())
    require(!preview.sameAs(prior.getValue()),expected+" is identical to "+prior.getKey());
   pictures.put(expected,preview);
  });
  // Activity-only snapshot. SystemUI can still be showing its transient
  // heads-up surface after invoking contentIntent from instrumentation.
  Thread.sleep(540);
  android.view.View decor=activity.getWindow().getDecorView();
  android.graphics.Bitmap frame=android.graphics.Bitmap.createBitmap(decor.getWidth(),decor.getHeight(),android.graphics.Bitmap.Config.ARGB_8888);
  java.util.concurrent.CountDownLatch copied=new java.util.concurrent.CountDownLatch(1);
  int[] status={-1};
  main(()->android.view.PixelCopy.request(activity.getWindow(),frame,result->{status[0]=result;copied.countDown();},new Handler(Looper.getMainLooper())));
  require(copied.await(3,java.util.concurrent.TimeUnit.SECONDS)&&status[0]==android.view.PixelCopy.SUCCESS,"Missing rendered alarm frame");
  try(OutputStream out=new FileOutputStream(new File(c.getExternalFilesDir(null),"qa-alarm-"+expected+".png"))){
   frame.compress(android.graphics.Bitmap.CompressFormat.PNG,100,out);
  }finally{frame.recycle();}
 }
 void assertKeySnooze(String id,String name,String note,int minutes)throws Exception{
  final String occurrence=key(id);
  until(note+" silences the alarm and schedules a snooze",6000,()->!sounding()&&notification(name)==null&&
    Reminders.state(c).getJSONObject("snoozes").optLong(occurrence)>System.currentTimeMillis());
  until(note+" closes the alarm UI",5000,()->!resumed(AlarmActivity.class.getName()));
  JSONObject stored=Reminders.state(c);
  require(stored.getJSONArray("logs").length()==0&&WaterCare.total(stored,date())==0,note+" fabricated a record");
  require(ReminderActions.shown(c,occurrence)==null,note+" left a pending alarm");
  long fire=stored.getJSONObject("snoozes").getLong(occurrence), delay=fire-System.currentTimeMillis();
  require(delay>minutes*60000L-15000&&delay<=minutes*60000L,note+" used an incorrect snooze duration: "+delay);
  JSONArray plan=new JSONArray(c.getSharedPreferences(Reminders.PREF,0).getString("plan","[]"));
  int matching=0;
  for(int i=0;i<plan.length();i++){
   JSONObject entry=plan.getJSONObject(i);
   if(occurrence.equals(entry.optString("key"))&&entry.optLong("at")==fire)matching++;
  }
  require(matching==1,note+" did not rearm exactly once");
  require(!resumed(MainActivity.class.getName()),note+" launched the app");
 }
 void hardware()throws Exception{
  // Use real routine types. The separate hourly hydration notification remains quiet.
  String[][] examples={
   {"tablet","","medicine","KEYCODE_VOLUME_DOWN"},
   {"water","","water","KEYCODE_VOLUME_UP"},
   {"meal","","meal","KEYCODE_A"},
   {"walk","","walk","KEYCODE_POWER"},
   {"custom","","hello","KEYCODE_BACK"},
   {"custom","gym","exercise","KEYCODE_VOLUME_DOWN"},
   {"custom","sleep","rest","KEYCODE_A"}
  };
  String[] names={"Vitamin D","Drink water","Lunch time","Evening walk","Reading time","Workout","Bedtime","Background snooze"};
  Map<String,android.graphics.Bitmap> pictures=new HashMap<>();
  PowerManager power=c.getSystemService(PowerManager.class);
  try{
   for(int i=0;i<=examples.length;i++){
    boolean background=i==examples.length;
    String[] sample=background?new String[]{"tablet","","service","KEYCODE_SLEEP"}:examples[i];
    String id="hardware-"+sample[2],title=names[i],button=sample[3];
    JSONObject s=base();
    s.getJSONObject("settings").put("snooze",10).put("appearance","night");
    JSONObject item=routine(id,title).put("type",sample[0]);
    if(!sample[1].isEmpty())item.put("art",sample[1]);
    s.getJSONArray("routines").put(item);
    seed(s);
    if(i==0){open();shell("input keyevent KEYCODE_HOME");}
    // The lock scenario separately tests starting an alarm while the screen is off.
    // Here Power must be the first sleep transition, after this alarm has focus.
    boolean sleeps=background||"KEYCODE_POWER".equals(button);
    until("screen awake before "+title,5000,()->power.isInteractive());
    Instrumentation.ActivityMonitor monitor=test.addMonitor(AlarmActivity.class.getName(),null,false);
    try{
     schedule(s,id,1800);
     until(title+" starts",12000,()->sounding()&&notification(title)!=null);
     if(!background){
      if(!resumed(AlarmActivity.class.getName()))notification(title).getNotification().contentIntent.send();
      until(title+" has focus",9000,()->{
       Activity alarm=monitor.getLastActivity();
       if(alarm==null||!power.isInteractive())return false;
       boolean[] ready={false};
       main(()->ready[0]=alarm.hasWindowFocus()&&key(id).equals(alarm.getIntent().getStringExtra("careKey")));
       return ready[0];
      });
      alarmPicture((AlarmActivity)monitor.getLastActivity(),sample[2],pictures);
     }else{
      require(power.isInteractive()&&!resumed(AlarmActivity.class.getName()),"Expected a heads-up alarm, no full-screen activity");
     }
     shell("input keyevent "+button);
     assertKeySnooze(id,title,button,10);
     if(sleeps){
      shell("input keyevent KEYCODE_WAKEUP");shell("wm dismiss-keyguard");
      until("awake after "+button,5000,()->power.isInteractive());
      until("no stale app after unlocking",4000,()->!resumed(AlarmActivity.class.getName())&&!resumed(MainActivity.class.getName()));
     }
     pass((background?"Service-only screen off":sample[2]+" illustration and "+button)+
       " saved a single 10-minute snooze with no record or app launch");
    }finally{test.removeMonitor(monitor);}
   }
  }finally{
   for(android.graphics.Bitmap picture:pictures.values())picture.recycle();
   shell("input keyevent KEYCODE_WAKEUP");shell("wm dismiss-keyguard");
  }
 }
 void notification()throws Exception{
  JSONObject s=base();s.getJSONObject("settings").put("soundMode","notification");s.getJSONArray("routines").put(routine("a","QA notification"));seed(s);open();shell("input keyevent KEYCODE_HOME");schedule(s,"a",1500);
  until("scheduled notification",12000,()->notification("QA notification")!=null);StatusBarNotification n=notification("QA notification");require(n.getNotification().fullScreenIntent==null,"notification-only mode launches full screen");require(!sounding(),"notification-only mode starts alarm audio");
  notifyAction("QA notification","Mark taken");until("native notification record",6000,()->Reminders.state(c).getJSONArray("logs").length()==1&&notification("QA notification")==null);require(!resumed(MainActivity.class.getName()),"notification action opened the app");pass("AlarmManager → receiver → notification → Record saves and removes notification without launching app");
 }
 void alarm()throws Exception{
  JSONObject s=base();s.getJSONArray("routines").put(routine("a","QA alarm A")).put(routine("b","QA alarm B"));seed(s);open();shell("input keyevent KEYCODE_HOME");long at=System.currentTimeMillis()+1800;s.getJSONObject("snoozes").put(key("a"),at).put(key("b"),at);main(()->{ReminderActions.persist(c,s);Reminders.refresh(c,true);});
  until("foreground alarm",12000,()->sounding());require(c.getSystemService(NotificationManager.class).getNotificationChannel(Reminders.CHANNEL_RING).getSound()==null,"ring notification also has sound");
  StatusBarNotification current=null;for(StatusBarNotification n:c.getSystemService(NotificationManager.class).getActiveNotifications())if(n.getId()==RingService.NOTIF_ID)current=n;require(current!=null,"alarm notification absent");String title=String.valueOf(current.getNotification().extras.getCharSequence(Notification.EXTRA_TITLE));final String first=title;current.getNotification().contentIntent.send();until("native alarm controls",6000,()->{AccessibilityNodeInfo root=test.getUiAutomation().getRootInActiveWindow();return root!=null&&!root.findAccessibilityNodeInfosByText("Mark taken").isEmpty();});Thread.sleep(300);capture("alarm");click("Mark taken");
  until("next simultaneous alarm",8000,()->sounding()&&Reminders.state(c).getJSONArray("logs").length()==1&&notification(first)==null);StatusBarNotification second=notification(first.equals("QA alarm A")?"QA alarm B":"QA alarm A");require(second!=null,"second simultaneous alarm lost");second.getNotification().contentIntent.send();click("Snooze");until("snooze stops alarm",6000,()->!sounding());require(Reminders.state(c).getJSONArray("logs").length()==1,"snooze fabricated a record");require(!resumed(MainActivity.class.getName()),"alarm action exposed main app");pass("Two simultaneous alarms: native Record advances queue, Snooze stops sound and returns to prior screen");
 }
 void timeout()throws Exception{
  JSONObject s=base();s.getJSONArray("routines").put(routine("a","QA unattended"));seed(s);open();shell("input keyevent KEYCODE_HOME");schedule(s,"a",1500);until("ring begins",12000,()->sounding());long start=SystemClock.elapsedRealtime();
  until("60-second automatic snooze",70000,()->!sounding()&&Reminders.state(c).optJSONObject("autoSnoozes")!=null);long elapsed=SystemClock.elapsedRealtime()-start;JSONObject saved=Reminders.state(c);require(elapsed>=57000&&elapsed<=66000,"ring timeout outside tolerance: "+elapsed);require(saved.getJSONObject("autoSnoozes").getInt(key("a"))==1,"automatic retry count not saved");long delay=saved.getJSONObject("snoozes").getLong(key("a"))-System.currentTimeMillis();require(delay>285000&&delay<=300000,"snooze is not five minutes: "+delay);require(saved.getJSONArray("logs").length()==0,"timeout recorded a medicine");pass("Real 60-second unattended alarm stops, persists five-minute snooze, does not record medicine (elapsed "+elapsed+"ms)");
 }
 void conflict()throws Exception{
  JSONObject s=base();s.getJSONArray("routines").put(routine("a","QA stale editor"));seed(s);MainActivity a=open();JSONObject before=ReminderActions.snapshot(c);long revision=before.getLong("revision");JSONObject entry=new JSONObject().put("key",key("a")).put("occurrences",new JSONArray().put(key("a")));main(()->{c.getSharedPreferences(Reminders.PREF,0).edit().putString("shown",new JSONObject().put(key("a"),entry).toString()).commit();require(ReminderActions.apply(c,key("a"),"record",null),"native action failed");});JSONObject[] reply={null};main(()->reply[0]=ReminderActions.commitWeb(c,before.getJSONObject("state").toString(),revision));require(reply[0].optBoolean("conflict"),"stale WebView write was accepted");require(Reminders.state(c).getJSONArray("logs").length()==1,"stale save removed native record");pass("Background record rejects stale native revision; saved medicine entry survives");
 }
 void early()throws Exception{
  JSONObject s=base();s.getJSONObject("settings").put("earlyAlerts",true);s.getJSONArray("routines").put(routine("a","QA early A")).put(routine("b","QA early B"));seed(s);main(()->{EarlyAlerts.reschedule(c);});JSONObject armed=EarlyAlerts.optObj(c.getSharedPreferences(EarlyAlerts.PREF,0).getString("armed",null));require(armed!=null,"early alert not armed");main(()->{new RestoreReceiver().onReceive(c,new Intent(Intent.ACTION_BOOT_COMPLETED));});require(EarlyAlerts.optObj(c.getSharedPreferences(EarlyAlerts.PREF,0).getString("armed",null))!=null,"rearm lost early alert");String alarms=shell("dumpsys alarm");require(alarms.contains("app.dailycare.EARLY"),"no early OS alarm after restore");pass("Boot-restore receiver rearms an actual Android early-alert alarm");
 }

 void autoLimit()throws Exception{
  JSONObject s=base();s.getJSONArray("routines").put(routine("a","QA retry limit"));seed(s);open();shell("input keyevent KEYCODE_HOME");schedule(s,"a",1500);
  for(int cycle=1;cycle<=4;cycle++){until("ring cycle begins",12000,()->sounding());long start=SystemClock.elapsedRealtime();until("ring cycle ends",70000,()->!sounding()&&Reminders.state(c).optJSONObject("autoSnoozes")!=null);long elapsed=SystemClock.elapsedRealtime()-start;JSONObject saved=Reminders.state(c);require(elapsed>=57000&&elapsed<66000,"timeout incorrect: "+elapsed);require(saved.getJSONObject("autoSnoozes").getInt(key("a"))==Math.min(cycle,3),"retry count incorrect");require(saved.getJSONArray("logs").length()==0,"automatic cycle fabricated medicine record");
   if(cycle<4){long wait=saved.getJSONObject("snoozes").getLong(key("a"))-System.currentTimeMillis();require(wait>285000&&wait<=300000,"not selected five-minute snooze");pass("Automatic cycle "+cycle+": real 60-second ring, five-minute snooze saved; accelerating wait only");saved.getJSONObject("snoozes").put(key("a"),System.currentTimeMillis()+2000);main(()->{ReminderActions.persist(c,saved);Reminders.refresh(c,true);});}else{require(saved.getJSONObject("snoozes").getLong(key("a"))<=System.currentTimeMillis(),"fourth cycle scheduled a fourth retry");pass("Fourth real one-minute ring silenced permanently, no fourth automatic snooze or medicine record");}}
 }
 void water()throws Exception{
  JSONObject s=base();s.put("hydration",new JSONObject().put("enabled",true).put("startHour",0).put("endHour",24).put("goalMl",250).put("cupMl",250));Calendar now=Calendar.getInstance();String time=String.format(Locale.US,"%02d:%02d",now.get(Calendar.HOUR_OF_DAY),0);String key="__water__|"+date()+"|"+time;s.getJSONObject("snoozes").put(key,System.currentTimeMillis()+2500);seed(s);open();shell("input keyevent KEYCODE_HOME");until("quiet water notification",12000,()->notification("Water break")!=null);require(!sounding(),"water starts loud alarm");notifyAction("Water break","Record drink");until("water log saves",5000,()->WaterCare.total(Reminders.state(c),date())==250);require(notification("Water break")==null,"water notification did not close");JSONArray plan=Plan.build(Reminders.state(c),System.currentTimeMillis());for(int i=0;i<plan.length();i++)require(!plan.getJSONObject(i).getString("key").contains(date()),"water goal did not pause reminders");pass("Scheduled water notification records a drink quietly and pauses at the personal goal");
 }
 void lock()throws Exception{
  JSONObject s=base();s.getJSONArray("routines").put(routine("a","QA lock screen"));seed(s);open();shell("input keyevent KEYCODE_HOME");shell("input keyevent KEYCODE_SLEEP");schedule(s,"a",2500);until("lock-screen alarm sounds",12000,()->sounding());until("lock-screen activity shown",8000,()->resumed(AlarmActivity.class.getName()));click("Dismiss alarm");until("lock-screen dismiss stops audio",6000,()->!sounding());require(Reminders.state(c).getJSONArray("logs").length()==0,"dismiss fabricated record");shell("input keyevent KEYCODE_WAKEUP");shell("wm dismiss-keyguard");pass("Screen-off alarm opens native full-screen surface; Dismiss silences without recording");
 }

 void group()throws Exception{
  JSONObject s=base();s.getJSONArray("routines").put(routine("a","QA shared A")).put(routine("b","QA shared B"));s.getJSONArray("groups").put(new JSONObject().put("id","g").put("name","QA shared group").put("members",new JSONArray().put(new JSONObject().put("routineId","a").put("time","08:00")).put(new JSONObject().put("routineId","b").put("time","08:00"))));long at=System.currentTimeMillis()+3500;s.getJSONObject("snoozes").put(key("a"),at).put(key("b"),at);seed(s);open();shell("input keyevent KEYCODE_HOME");until("shared alarm",12000,()->sounding()&&notification("QA shared group")!=null);Notification n=notification("QA shared group").getNotification();require(n.actions.length==2,"shared alarm offers an unsafe mass record action");n.contentIntent.send();click("Record: QA shared A");require(Reminders.state(c).getJSONArray("logs").length()==1&&sounding(),"recording one member resolved entire group");click("Record: QA shared B");until("shared alarm resolves",5000,()->!sounding()&&Reminders.state(c).getJSONArray("logs").length()==2);pass("Shared medicine alarm requires explicit member actions and records each once");
 }
 void rebootSeed()throws Exception{
  JSONObject s=base();s.getJSONObject("settings").put("earlyAlerts",true).put("enabled",false);Calendar due=Calendar.getInstance();due.add(Calendar.MINUTE,32);due.set(Calendar.SECOND,0);due.set(Calendar.MILLISECOND,0);String date=Plan.day(due),time=String.format(Locale.US,"%02d:%02d",due.get(Calendar.HOUR_OF_DAY),due.get(Calendar.MINUTE)),id="reboot";for(int n=0;EarlyAlerts.randomExtraLead(id+"|"+date+"|"+time)<65;n++)id="reboot"+n;s.getJSONArray("routines").put(routine(id,"QA reboot early").put("type","todo").put("dueDate",date).put("times",new JSONArray().put(time)));seed(s);open();JSONObject armed=EarlyAlerts.optObj(c.getSharedPreferences(EarlyAlerts.PREF,0).getString("armed",null));require(armed!=null,"reboot early not armed");c.getSharedPreferences("e2e",0).edit().putLong("beforeBoot",SystemClock.elapsedRealtime()).putLong("earlyAt",armed.getLong("at")).commit();pass("Seeded future early alert before actual emulator reboot");
 }
 void fallback()throws Exception{
  JSONObject s=base();s.getJSONArray("routines").put(routine("a","QA fallback"));seed(s);JSONObject e=new JSONObject().put("key",key("a")).put("title","QA fallback").put("type","tablet").put("at",System.currentTimeMillis()).put("occurrences",new JSONArray().put(key("a")));Context blocked=new ContextWrapper(c){@Override public ComponentName startForegroundService(Intent i){throw new SecurityException("Injected OS service rejection");}};main(()->Reminders.show(blocked,e));StatusBarNotification n=notification("QA fallback");require(n!=null,"service rejection lost reminder");require(Reminders.CHANNEL.equals(n.getNotification().getChannelId()),"fallback is still on silent ring channel");require(n.getNotification().fullScreenIntent==null&&!sounding(),"fallback opens a silent alarm screen");require(!ReminderActions.shown(c,key("a")).optBoolean("ring"),"fallback remains queued for ringing");notifyAction("QA fallback","Mark taken");until("fallback action saves",5000,()->Reminders.state(c).getJSONArray("logs").length()==1);pass("Injected OS ring-service rejection still posts a normal notification with working Record action");
 }
 void permission()throws Exception{
  JSONObject s=base();s.getJSONArray("routines").put(routine("a","QA denied"));seed(s);open();shell("input keyevent KEYCODE_HOME");require(!c.getSystemService(NotificationManager.class).areNotificationsEnabled(),"runner must revoke notifications before starting this scenario");schedule(s,"a",1200);Thread.sleep(6500);require(notification("QA denied")==null&&!sounding(),"notification denial was ignored");require(Reminders.state(c).getJSONArray("logs").length()==0,"denied delivery fabricated record");pass("Denied notification permission produces no ring, notification, crash or completion record");
 }

 void upgrade()throws Exception{
  JSONObject before=Reminders.state(c);require(before.getJSONArray("routines").length()==6&&before.getJSONArray("logs").length()==4,"old-version fixture not present");MainActivity a=open();JSONObject after=Reminders.state(c);require(after.getJSONArray("routines").length()==6&&after.getJSONArray("logs").length()==4,"upgrade lost routines or history");require(before.getJSONObject("settings").optString("toneUri").equals(after.getJSONObject("settings").optString("toneUri")),"upgrade changed ringtone");for(int i=0;i<6;i++)require(after.getJSONArray("routines").getJSONObject(i).optString("notes").equals(before.getJSONArray("routines").getJSONObject(i).optString("notes")),"upgrade lost notes");require(test.evaluate(test.web(a),"!!document.querySelector('.water-garden #visit-garden')").equals("true"),"upgrade did not load new UI assets");pass("Same-package fixture preserves all six routines and four history records and loads new UI");
 }

 void externalSeed()throws Exception{JSONObject s=base();s.getJSONArray("routines").put(routine("external","QA background alarm"));s.getJSONObject("snoozes").put(key("external"),System.currentTimeMillis()+25000L);seed(s);open();pass("Seeded disposable background alarm; external runner must reopen app to rearm after instrumentation finishes");}
 boolean js(WebView web,String script)throws Exception{return "true".equals(test.evaluate(web,script));}
 // Exercise actual WebView taps on a populated month, including browsing without selection.
 JSONObject calendarEntry(String id,String day,String instant)throws Exception{
  return new JSONObject().put("id",id).put("key","a|"+day+"|08:00")
    .put("routineId","a").put("name","Vitamin D").put("type","tablet").put("amount","")
    .put("date",day).put("scheduled","08:00").put("status","recorded")
    .put("reported",instant).put("created",instant).put("targetCount",1);
 }
 void verifyCalendar(WebView w,boolean expanded)throws Exception{
  String condition="(()=>{const t=document.querySelector('#date-toggle'),p=document.querySelector('#date-calendar');"+
    "return t?.getAttribute('aria-expanded')==='"+expanded+"' && "+
    (expanded?"!!p && p.getBoundingClientRect().height>0 && p.querySelectorAll('[data-pick]').length>=28":
              "(!p || p.getBoundingClientRect().height===0)")+"})()";
  until("calendar expanded="+expanded,4000,()->js(w,condition));
  require(js(w,"document.documentElement.scrollWidth<=innerWidth"),"Date navigation overflows viewport");
 }
 void calendar()throws Exception{
  java.time.LocalDate now=java.time.LocalDate.now(),earlier=now.minusMonths(1).withDayOfMonth(10);
  String today=now.toString(),prior=earlier.toString();
  String priorTime=earlier.atTime(8,5).atZone(java.time.ZoneId.systemDefault()).toInstant().toString();
  JSONObject s=base();
  s.getJSONObject("settings").put("enabled",false).put("appearance","day").put("onboarded",true);
  s.getJSONArray("routines").put(routine("a","Vitamin D"))
    .put(routine("b","Evening walk").put("type","walk").put("times",new JSONArray().put("18:00")))
    .put(routine("c","Buy milk").put("type","todo").put("dueDate",today).put("times",new JSONArray().put("19:00")));
  s.getJSONArray("logs").put(calendarEntry("previous-month",prior,priorTime))
    .put(calendarEntry("today-log",today,java.time.Instant.now().toString()));
  seed(s);
  WebView w=test.web(open());
  String logs=Reminders.state(c).getJSONArray("logs").toString();
  String todayCard="[data-occurrence='a|"+today+"|08:00']";
  String priorCard="[data-occurrence='a|"+prior+"|08:00']";
  String priorPick="#date-calendar [data-pick='"+prior+"']";
  verifyCalendar(w,false);
  webTap(w,"#date-toggle");
  verifyCalendar(w,true);
  test.evaluate(w,"window.scrollTo(0,0);true");
  capture("calendar-today-day");
  webTap(w,"#date-calendar [data-month='-1']");
  require(js(w,"!!document.querySelector("+JSONObject.quote(priorPick)+") && !!document.querySelector("+JSONObject.quote(todayCard)+")"),"Browsing changed Today selection or failed to reach previous month");
  webTap(w,"#date-calendar [data-month='1']");
  require(js(w,"!document.querySelector("+JSONObject.quote(priorPick)+") && !!document.querySelector("+JSONObject.quote(todayCard)+")"),"Next month did not return to selected month");
  webTap(w,"#date-calendar [data-month='-1']");
  webTap(w,priorPick);
  verifyCalendar(w,false);
  require(js(w,"!!document.querySelector("+JSONObject.quote(priorCard)+") && !document.querySelector("+JSONObject.quote(todayCard)+")"),"Selected day did not update Today");
  webTap(w,"[data-day='1']");
  require(js(w,"!!document.querySelector("+JSONObject.quote(priorCard.replace(prior,earlier.plusDays(1).toString()))+")"),"Day step after month selection failed");
  webTap(w,"#date-today");
  require(js(w,"!!document.querySelector("+JSONObject.quote(todayCard)+")"),"Jump to today failed after month selection");
  pass("Today month arrows browse without changing routines. Picking a day collapses the panel, updates the schedule and preserves day stepping and Today.");
  webTap(w,"[data-page='Settings']");
  webTap(w,"[data-appearance='night']");
  webTap(w,"[data-page='History']");
  verifyCalendar(w,false);
  require(js(w,"document.documentElement.dataset.theme==='night' && !!document.querySelector('[data-undo=today-log]')"),"History did not show today's saved entry in night mode");
  webTap(w,"#date-toggle");
  verifyCalendar(w,true);
  test.evaluate(w,"window.scrollTo(0,0);true");
  capture("calendar-history-night");
  shell("input keyevent KEYCODE_BACK");
  verifyCalendar(w,false);
  require(js(w,"!!document.querySelector('[data-page=History][aria-current=page]')"),"Back left History while calendar was open");
  test.evaluate(w,"(()=>{const f=document.querySelector('#history-filter');f.value='a';f.dispatchEvent(new Event('change'));return true})()");
  webTap(w,"#date-toggle");
  webTap(w,"#date-calendar [data-month='-1']");
  require(js(w,"!!document.querySelector('[data-undo=today-log]')"),"Browsing months changed history without a date selection");
  webTap(w,priorPick);
  verifyCalendar(w,false);
  require(js(w,"document.querySelector('#history-filter').value==='a' && !!document.querySelector('[data-undo=previous-month]') && !document.querySelector('[data-undo=today-log]')"),"History selection failed or lost routine filter");
  webTap(w,"#date-today");
  require(js(w,"!!document.querySelector('[data-undo=today-log]')"),"History did not return to today's entries");
  JSONObject saved=Reminders.state(c);
  require(saved.getJSONArray("routines").length()==3 && saved.getJSONArray("logs").toString().equals(logs),"Date browsing altered saved records");
  pass("History month selection respects the routine filter and returns to today. Android Back closes only the calendar. Existing records remain intact.");
 }
 @android.annotation.TargetApi(30)
 // Exercise the installed, offline WebView rather than a separate mock of the form.
 void layout()throws Exception{
  JSONObject s=base();
  s.getJSONObject("settings").put("enabled",false).put("appearance","night").put("onboarded",true);
  s.getJSONArray("routines").put(routine("a","Vitamin D").put("amount","1 tablet").put("times",new JSONArray().put("20:37")));
  s.getJSONArray("logs").put(calendarEntry("today-log",date(),java.time.Instant.now().toString()).put("key","a|"+date()+"|20:37").put("scheduled","20:37"));
  seed(s);
  WebView w=test.web(open());
  String dock="(()=>{const fab=document.querySelector('.day-fab').getBoundingClientRect(),nav=document.querySelector('.star-nav').getBoundingClientRect();return [fab.top,fab.right,nav.top,nav.bottom]})()";
  String initial=test.evaluate(w,dock);
  String imgReady="[...document.images].filter(i=>i.closest('#modal,.routine-tile')).every(i=>i.complete&&i.naturalWidth>0)";
  until("night medicine tile",4500,()->js(w,imgReady+"&&document.querySelector('.routine-tile img').src.endsWith('/tiles/medicine-night.jpg')"));
  require(js(w,"(()=>{const a=document.querySelector('.day-fab').getBoundingClientRect(),n=document.querySelector('.star-nav').getBoundingClientRect();return Math.abs(n.top-a.bottom-15)<1&&n.bottom<=innerHeight})()"),"Inconsistent Add gap");
  require(js(w,"(()=>{const a=document.querySelector('.day-fab').getBoundingClientRect(),g=document.querySelector('#visit-garden small').getBoundingClientRect();return g.right<a.left||g.bottom<a.top||g.top>a.bottom})()"),"Visit garden caption is behind Add at startup");
  capture("layout-today-night");
  for(int i=1;i<=6;i++){
   test.evaluate(w,"scrollTo({top:(document.documentElement.scrollHeight-innerHeight)*"+i+"/6,behavior:'instant'});true");
   Thread.sleep(120);
   require(initial.equals(test.evaluate(w,dock)),"Add or nav moved at scroll step "+i);
  }
  capture("dock-night");
  pass("Add stays fixed 15 CSS pixels above Starlight at seven scroll positions, including the water card");
  webTap(w,"[data-open=a]");
  until("full night scene",4000,()->js(w,imgReady+"&&document.querySelector('.detail-art').src.endsWith('/scenes/medicine-night.jpg')"));
  require(js(w,"['#detail-history','#detail-edit'].every(s=>{const r=document.createRange(),b=document.querySelector(s);r.selectNodeContents(b.querySelector('.btn-label'));return r.getClientRects().length===1&&b.clientHeight>=44&&b.scrollWidth<=b.clientWidth+1})"),"Detail action text wrapped, clipped or too small a hit area");
  capture("detail-night");
  webTap(w,"#detail-history");
  require(js(w,"document.querySelector('#history-filter').value==='a' && document.querySelector('.history-card img').src.endsWith('/tiles/medicine-night.jpg')"),"Wrong filtered routine after View history");
  webTap(w,"[data-page=Routines]");
  webTap(w,"[data-detail=a]");
  webTap(w,"#detail-edit");
  until("three medicine scenes",4000,()->js(w,imgReady+"&&document.querySelectorAll('.art-picker img').length===3&&document.querySelector('[name=art]:checked').value==='medicine-night'"));
  capture("edit-night");
  pass("Night medicine uses the same scene in Today, History, details and edit. Single-line View history and Edit both accept touches");
  webTap(w,"#close");webTap(w,"[data-page=Today]");webTap(w,".day-fab");
  String changeFamily="v=>{const f=document.querySelector('select[name=family]');f.value=v;f.dispatchEvent(new Event('change'));return true}";
  test.evaluate(w,"("+changeFamily+")('activity')");
  until("seven activity scenes",4000,()->js(w,imgReady+"&&document.querySelectorAll('.art-picker img').length===7"));
  test.evaluate(w,"(()=>{const d=document.querySelector('#modal'),f=d.querySelector('[name=family]');f.focus({preventScroll:true});d.scrollTop+=f.getBoundingClientRect().bottom-d.querySelector('.dialoghead').getBoundingClientRect().bottom;return true})()");
  Thread.sleep(400);
  // Android WebView reserves a narrow strip on the right for its overlay scrollbar.
  // Check the entire measured width, then hit-test both gutters inside that strip.
  String header="(()=>{const d=document.querySelector('#modal'),b=d.getBoundingClientRect(),h=d.querySelector('.dialoghead'),r=h.getBoundingClientRect();return d.scrollTop>10&&Math.abs(b.top-r.top)<2&&Math.abs(r.width-d.clientWidth)<2&&Math.abs(r.x-b.x)<2&&Math.abs(r.right-b.right)<2&&getComputedStyle(h).backgroundColor.startsWith('rgb(')&&[r.left+10,r.right-10].every(x=>h.contains(document.elementFromPoint(x,r.bottom-6)))})()";
  String headerData="(()=>{const d=document.querySelector('#modal'),b=d.getBoundingClientRect(),h=d.querySelector('.dialoghead'),r=h.getBoundingClientRect();return [d.scrollTop,b.top,r.top,r.width,d.clientWidth,getComputedStyle(h).backgroundColor,[r.left+10,r.right-10,r.right-4].map(x=>document.elementFromPoint(x,r.bottom-6)?.outerHTML.slice(0,80))]})()";
  require(js(w,header),"Header does not cover the form edges on scroll "+test.evaluate(w,headerData));
  test.evaluate(w,"document.querySelector('.art-picker').scrollIntoView({block:'start',behavior:'instant'});true");
  Thread.sleep(250);
  capture("activities-night");
  webTap(w,"[name=art][value=cycling]");
  require(js(w,"document.querySelector('[name=art]:checked').value==='cycling'"),"Could not select cycling");
  test.evaluate(w,"("+changeFamily+")('todo')");
  until("to-do scene",4000,()->js(w,imgReady+"&&document.querySelector('.art-picker img').src.endsWith('/tiles/generic.jpg')"));
  test.evaluate(w,"document.querySelector('#timed-fields').scrollIntoView({block:'start',behavior:'instant'});true");
  require(js(w,header),"Time or reminder controls above title "+test.evaluate(w,headerData));
  require(js(w,"(()=>{const row=document.querySelector('.time-row'),c=e=>getComputedStyle(e);return c(row).backgroundColor==='rgba(0, 0, 0, 0)' && Array.from(row.querySelectorAll('select,button')).every(el=>el.clientHeight>=42&&el.getBoundingClientRect().right<=row.getBoundingClientRect().right+1) && !!row.querySelector('.time-period')})()"),"AM / PM fields overflowed or mismatched background");
  capture("time-night");
  webTap(w,"#close");
  require(Reminders.state(c).getJSONArray("routines").length()==1&&Reminders.state(c).getJSONArray("logs").length()==1,"Viewing form changed records");
  pass("All 11 picker images decoded. Scrolled header covers focused field edges and night time controls fit. Closing leaves the routine and history intact");
 }


 void starlight()throws Exception {
  require(Build.VERSION.SDK_INT>=30, "Starlight insets check requires an API 30+ emulator");
  JSONObject s=base();s.getJSONObject("settings").put("enabled",false).put("appearance","day").put("onboarded",true);
  s.getJSONArray("routines").put(routine("a","Vitamin D")).put(routine("b","Evening walk").put("type","walk").put("times",new JSONArray().put("18:00"))).put(routine("c","Buy milk").put("type","todo").put("dueDate",date()).put("times",new JSONArray().put("19:00")));
  seed(s); MainActivity a=open();WebView w=test.web(a);
  until("rendered WebView",5000,()->js(w,"document.fonts.status==='loaded' && document.readyState==='complete' && [...document.images].every(i=>i.complete&&i.naturalWidth>0)"));
  Thread.sleep(700);
  final int[] bounds=new int[4];main(()->{int[] xy=new int[2];w.getLocationOnScreen(xy);android.view.WindowInsets insets=w.getRootWindowInsets();
   android.graphics.Insets bars=insets.getInsets(android.view.WindowInsets.Type.systemBars()|android.view.WindowInsets.Type.displayCutout());
   bounds[0]=xy[1];bounds[1]=bars.top;bounds[2]=a.getWindow().getDecorView().getHeight()-(xy[1]+w.getHeight());bounds[3]=bars.bottom;});
  capture("top-day");
  require(bounds[0]>=bounds[1]&&bounds[2]>=bounds[3],"Status/gesture bar overlap "+java.util.Arrays.toString(bounds));
  pass("WebView excludes status and home gesture insets "+java.util.Arrays.toString(bounds));
  String layout="(()=>{const fab=document.querySelector('.day-fab'),nav=document.querySelector('nav.star-nav'),b=fab.getBoundingClientRect(),n=nav.getBoundingClientRect();const hit=(x,y)=>document.elementFromPoint(x,y);const clear=(x,y)=>!hit(x,y).closest('nav.star-nav,.day-fab');return b.bottom<n.top-6 && n.bottom<=innerHeight && fab.contains(hit(b.left+b.width/2,b.top+b.height/2))&&clear(b.left-15,b.top+b.height/2)&&clear(n.left-5,n.top+n.height/2)&&clear(innerWidth/2,n.top-5)&&[...nav.querySelectorAll('button')].every(btn=>{const r=btn.getBoundingClientRect();return btn.contains(hit(r.left+r.width/2,r.top+r.height/2))})})()";
  require(js(w,layout),"Bottom bar and Add have incorrect hit zones");
  require(js(w,"document.querySelectorAll('h1.sr-only').length===1 && document.querySelectorAll('#add').length===1 && document.querySelectorAll('[data-day]').length===2 && document.querySelectorAll('#date-toggle').length===1 && document.querySelectorAll('#date-today').length===1 && document.querySelector('nav [aria-current=page]').dataset.page==='Today'"),"Today heading, navigation or Add duplicated");
  String today=test.evaluate(w,"document.querySelector('#date-toggle').textContent");
  webTap(w,"[data-day='-1']");require(!today.equals(test.evaluate(w,"document.querySelector('#date-toggle').textContent")),"Previous failed");
  webTap(w,"[data-day='1']");require(today.equals(test.evaluate(w,"document.querySelector('#date-toggle').textContent")),"Next failed");
  webTap(w,"[data-day='1']");webTap(w,"#date-today");require(today.equals(test.evaluate(w,"document.querySelector('#date-toggle').textContent")),"Today date reset failed");
  pass("Previous, next, and jump-to-today date controls reached by actual touches");
  test.evaluate(w,"window.scrollTo(0,document.body.scrollHeight);true");Thread.sleep(650);
  capture("footer-day");
  require(js(w,layout),"Scroll obscured the floating controls");
  require(js(w,"!document.querySelector('.footer-credit,.footer') && document.querySelector('.shell .donate-row').getBoundingClientRect().bottom < document.querySelector('.day-fab').getBoundingClientRect().top+1"),"Floating Add or nav hides the last content");
  pass("Starlight nav and Add have separate working hit zones, unobstructed gaps, and the last card clears both");
  webTap(w,".day-fab");
  require(js(w,"document.querySelector('dialog').open&&!!document.querySelector('#routine-form')"),"FAB did not open the add form");
  Thread.sleep(500);capture("routine-form");
  webTap(w,"#routine-form input[name=name]");
  Thread.sleep(850);
  require(js(w,"document.activeElement.name==='name'"),"Reminder name not focused");
  shell("input text Starlight");Thread.sleep(500);
  capture("keyboard");
  require(js(w,"document.activeElement.value==='Starlight' && document.activeElement.getBoundingClientRect().bottom<=visualViewport.height+visualViewport.offsetTop+2"),"Keyboard obscured routine name or typing failed");
  final boolean[] keyboard=new boolean[1];
  main(()->keyboard[0]=w.getRootWindowInsets().isVisible(android.view.WindowInsets.Type.ime()));
  if(keyboard[0]){shell("input keyevent KEYCODE_BACK");Thread.sleep(800);}
  require(js(w,"document.querySelector('dialog').open"),"Hiding keyboard closed the form");
  webTap(w,"#routine-form .form-submit");
  until("saved routine",4000,()->Reminders.state(c).getJSONArray("routines").length()==4);
  require(js(w,"!document.querySelector('dialog').open"),"Form remained after save");
  pass("Floating Add → keyboard entry and visible field → form save wrote a fourth routine. IME visible "+keyboard[0]);
  webTap(w,"[data-page='Routines']");require(js(w,"document.body.innerText.includes('Starlight')"),"Created routine missing on Routines");
  webTap(w,"[data-page='History']");require(js(w,"document.querySelectorAll('[data-day]').length===2 && document.querySelectorAll('#date-toggle').length===1 && document.querySelectorAll('#date-today').length===1"),"History date navigation missing");capture("history-day");
  webTap(w,"[data-page='Settings']");Thread.sleep(420);capture("settings-day");
  webTap(w,"[data-page='Today']");require(js(w,layout),"Returning to Today lost navigation");
  require(Reminders.state(c).getJSONArray("logs").length()==0,"Add or navigation fabricated a record");
  pass("Saved routine visible on Routines, date controls on History, More and Today switch cleanly with no fabricated records");
 }
}
