package app.lafix.host;
import android.app.*;
import android.content.*;
import android.os.*;
import android.net.*;
import android.provider.Settings;
import android.view.*;
import android.webkit.*;
import android.widget.*;
import org.json.*;
import java.io.*;

public class Main extends Activity {
 WebView web;
 private Updates updates;
 SharedPreferences prefs;
 @Override public void onCreate(Bundle b){
  super.onCreate(b);updates=new Updates(this);prefs=getSharedPreferences("host",0);
  getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
  getWindow().setDecorFitsSystemWindows(false);
  getWindow().setStatusBarColor(0);
  getWindow().setNavigationBarColor(0);
  getWindow().setNavigationBarContrastEnforced(false);
  getWindow().getDecorView();
  WindowInsetsController bars=getWindow().getInsetsController();
  if(bars!=null)bars.setSystemBarsAppearance(0,
      WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS|WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS);
  FrameLayout safe=new FrameLayout(this);
  safe.setBackgroundColor(0xff000000);
  web=new WebView(this);
  safe.addView(web,new FrameLayout.LayoutParams(-1,-1));
  web.setBackgroundColor(0xff000000);
  safe.setOnApplyWindowInsetsListener((v,w)->{
   android.graphics.Insets i=w.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout()|WindowInsets.Type.ime());
   v.setPadding(i.left,i.top,i.right,i.bottom);return WindowInsets.CONSUMED;
  });
  WebSettings settings=web.getSettings();settings.setJavaScriptEnabled(true);
  settings.setAllowFileAccess(false);settings.setAllowContentAccess(false);settings.setBlockNetworkLoads(true);
  web.setImportantForAutofill(View.IMPORTANT_FOR_AUTOFILL_NO_EXCLUDE_DESCENDANTS);
  web.setWebViewClient(new WebViewClient(){
   public boolean shouldOverrideUrlLoading(WebView v,WebResourceRequest r){return true;}
  });
  web.addJavascriptInterface(new Bridge(),"Android");setContentView(safe);safe.requestApplyInsets();
  try(InputStream in=getAssets().open("index.html");ByteArrayOutputStream bytes=new ByteArrayOutputStream()){
   byte[] buf=new byte[16384];int n;while((n=in.read(buf))!=-1)bytes.write(buf,0,n);
   web.loadDataWithBaseURL("https://localhost/",bytes.toString("UTF-8"),"text/html","UTF-8",null);
  }catch(Exception e){toast("Не удалось открыть интерфейс");}
 }
 void toast(String s){runOnUiThread(()->Toast.makeText(this,s,Toast.LENGTH_LONG).show());}
 void open(Intent i){runOnUiThread(()->{try{startActivity(i);}catch(Exception e){toast("Не удалось открыть экран");}});}
 private Terminal terminal;
 void openTerminal(){
  Host h=Host.live;
  if(h==null||!h.started||isFinishing()||isDestroyed()){toast("Сначала запусти юзербота");return;}
  if(terminal!=null&&terminal.isShowing())return;
  int color=palette.isEmpty()?0xffccbaff:android.graphics.Color.parseColor(palette.split(",")[0]);
  terminal=new Terminal(this,h,color);terminal.show();
 }
 @Override protected void onDestroy(){if(terminal!=null)terminal.dismiss();web.removeJavascriptInterface("Android");web.destroy();super.onDestroy();}
 private String hex(int value){return String.format(java.util.Locale.ROOT,"#%06x",value&0xffffff);}
 private volatile String palette="";
 private final WallpaperManager.OnColorsChangedListener listener=(colors,flags)->updatePalette();
 private void updatePalette(){
  boolean dark=(getResources().getConfiguration().uiMode&48)==32;
  String colors=dark?"#ccbaff,#ffb6c9,#8ee5c9":"#ddcfff,#ffc4d7,#a6efdd";
  try{
   if(Build.VERSION.SDK_INT>=31){
    int a=dark?android.R.color.system_accent1_200:android.R.color.system_accent1_100;
    int b=dark?android.R.color.system_accent3_200:android.R.color.system_accent3_100;
    int c=dark?android.R.color.system_accent2_100:android.R.color.system_accent2_200;
    colors=hex(getColor(a))+","+hex(getColor(b))+","+hex(getColor(c));
   }else{
    WallpaperColors wc=WallpaperManager.getInstance(this).getWallpaperColors(WallpaperManager.FLAG_SYSTEM);
    if(wc!=null){
     float[] hsv=new float[3];android.graphics.Color.colorToHSV(wc.getPrimaryColor().toArgb(),hsv);
     float hue=hsv[0];colors="";
     for(int delta:new int[]{0,65,260}){
      hsv[0]=(hue+delta)%360;hsv[1]=dark?0.30f:0.20f;hsv[2]=1f;
      colors+=(delta==0?"":",")+hex(android.graphics.Color.HSVToColor(hsv));
     }
    }
   }
  }catch(RuntimeException ignored){}
  palette=colors;
 }
 void resumeHost(){
  if(Host.live!=null||!prefs.contains("active"))return;
  try{startForegroundService(new Intent(this,Host.class));}
  catch(Exception e){prefs.edit().remove("active").apply();}
 }
 @Override protected void onStart(){super.onStart();resumeHost();updatePalette();
  try{WallpaperManager.getInstance(this).addOnColorsChangedListener(listener,null);}catch(RuntimeException ignored){}
 }
 // Leaving the app (back gesture, accidental press) sends it to the background instead of
 // finishing it: the hosting service and the bot keep running, and the next launch returns
 // to the same screen and the same install stage.
 @Override public void onBackPressed(){
  web.evaluateJavascript("(function(){try{return window.androidBack&&window.androidBack()?'1':'0'}catch(e){return '0'}})()",v->{
   if(!"\"1\"".equals(v))runOnUiThread(()->moveTaskToBack(true));
  });
 }
 @Override public void onNewIntent(Intent i){super.onNewIntent(i);resumeHost();}
 @Override protected void onStop(){
  try{WallpaperManager.getInstance(this).removeOnColorsChangedListener(listener);}catch(RuntimeException ignored){}
  super.onStop();
 }
 @Override protected void onResume(){super.onResume();web.onResume();updates.resume();updatePalette();}
 @Override protected void onPause(){updates.pause();web.onPause();super.onPause();}
 public final class Bridge {
  @JavascriptInterface public void appearance(boolean auto,boolean motion){
   prefs.edit().putBoolean("auto",auto).putBoolean("motion",motion).apply();
  }
  @JavascriptInterface public void updateApp(){runOnUiThread(updates::install);}
  @JavascriptInterface public String state(){
   JSONObject j=new JSONObject();Host h=Host.live;
   try{
    updates.state(j);
    j.put("auto",prefs.getBoolean("auto",true));
    j.put("motion",prefs.getBoolean("motion",true));
    j.put("palette",palette);
    j.put("reduce",!android.animation.ValueAnimator.areAnimatorsEnabled());
    j.put("first",!prefs.getBoolean("intro",false)&&!Environment.isExternalStorageManager());
    int active=prefs.getInt("active",-1);
    // The service was killed (app update, system kill) but the saved bot is being resumed.
    boolean pending=h==null&&active>=0&&active<Host.ids.length&&Host.error.isEmpty()&&Host.crash.isEmpty();
    j.put("failedBot",Host.failedBot);j.put("failedMirror",Host.failedMirror);
    j.put("error",Host.error);j.put("logfile",Host.logfile);j.put("crash",Host.crash);j.put("running",h!=null||pending);
    JSONArray a=new JSONArray();
    for(String name:Host.ids)a.put(new File(getFilesDir(),"arch/root/"+name+"/.venv/ready").exists());
    j.put("ready",a);
    if(h!=null){
     j.put("status",h.status);j.put("percent",h.percent);j.put("detail",h.detail);
     j.put("which",h.which);j.put("started",h.started);j.put("login",!h.login.isEmpty());j.put("prompt",h.prompt);
     j.put("minutes",(SystemClock.elapsedRealtime()-h.since)/60000);
     ConnectivityManager cm=getSystemService(ConnectivityManager.class);
     NetworkCapabilities c=cm.getNetworkCapabilities(cm.getActiveNetwork());
     j.put("online",h.online());j.put("network",c==null?"Нет сети":c.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)?"Wi-Fi":c.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR)?"Мобильная":"Сеть");
     j.put("history",h.history.toString());
     j.put("log",h.liveLog());
    }else if(pending){
     j.put("status","Подготовка");j.put("percent",-1);j.put("detail","");
     j.put("which",active);j.put("started",false);j.put("login",false);j.put("prompt","");
     j.put("minutes",0);j.put("online",true);j.put("network","");
     j.put("history",Host.tail(new File(getFilesDir(),"host/history.log"),65536));
     j.put("log",Host.pendingLog(Main.this,active));
    }
   }catch(Exception ignored){}
   return j.toString();
  }
  @JavascriptInterface public void permission(boolean yes){
   prefs.edit().putBoolean("intro",true).apply();
   if(yes)open(new Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION,Uri.parse("package:"+getPackageName())));
  }
  @JavascriptInterface public void retryMirror(int mirror){
   int bot=Host.failedBot;
   if(bot>=0 && mirror>=0 && mirror<Host.mirrors.length)startBot(bot,mirror);
  }
  @JavascriptInterface public void launch(int i){startBot(i,0);}
  private void startBot(int i,int mirror){
   if(i<0||i>=Host.ids.length||Host.live!=null)return;
   runOnUiThread(()->{
    if(Build.VERSION.SDK_INT>=33&&checkSelfPermission("android.permission.POST_NOTIFICATIONS")!=0)
     requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"},7);
    startForegroundService(new Intent(Main.this,Host.class).putExtra("bot",i).putExtra("mirror",mirror));
   });
  }
  @JavascriptInterface public void copyLog(String extra){
   final String text=(extra!=null&&!extra.trim().isEmpty())?extra:Host.crash;
   runOnUiThread(()->{
    try{
     ClipboardManager cm=getSystemService(ClipboardManager.class);
     cm.setPrimaryClip(ClipData.newPlainText("eriska log",text.isEmpty()?"Журнал пуст":text));
     toast(text.isEmpty()?"Журнал пуст":"Лог скопирован в буфер обмена");
    }catch(Exception e){toast("Не удалось скопировать лог");}
   });
  }
  @JavascriptInterface public void end(){runOnUiThread(()->{
   Host h=Host.live;
   if(h!=null){h.halt();return;}
   prefs.edit().remove("active").apply();
   try{stopService(new Intent(Main.this,Host.class));}catch(Exception ignored){}
  });}
  @JavascriptInterface public String botLog(){
   Host h=Host.live;return h==null?"":h.runtime.snapshot();
  }
  @JavascriptInterface public void terminal(){runOnUiThread(Main.this::openTerminal);}
  @JavascriptInterface public void settings(){open(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,Uri.parse("package:"+getPackageName())));}
  @JavascriptInterface public void openLogin(){Host h=Host.live;if(h!=null&&Host.URL.matcher(h.login).matches())open(new Intent(Intent.ACTION_VIEW,Uri.parse(h.login)));}
  @JavascriptInterface public void line(String s){
   Host h=Host.live;
   if(h==null||h.prompt.isEmpty()||s.length()>512||s.contains("\n")||s.contains("\r"))return;
   try{h.send(s);}catch(Exception e){toast("Процесс не принимает ввод");}
  }
 }
}
