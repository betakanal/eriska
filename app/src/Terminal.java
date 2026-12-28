package app.lafix.host;

import android.app.Dialog;
import android.view.*;
import android.view.inputmethod.InputMethodManager;
import android.webkit.*;
import android.widget.FrameLayout;
import android.util.Base64;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.*;

final class Terminal extends Dialog {
 private final Main activity;
 private final Host host;
 private final WebView web;
 private final int accent;
 private final ExecutorService writes=Executors.newSingleThreadExecutor();
 private final Semaphore frames=new Semaphore(8);
 private volatile java.lang.Process child;
 private volatile boolean closed;
 private boolean started,imeVisible;
 Terminal(Main a,Host h,int color){
  super(a,android.R.style.Theme_Material_NoActionBar);
  activity=a;host=h;accent=color;
  Window w=getWindow();w.addFlags(WindowManager.LayoutParams.FLAG_SECURE);
  w.setDecorFitsSystemWindows(false);w.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
  FrameLayout safe=new FrameLayout(a);
  safe.setBackgroundColor(0xff000000);
  web=new WebView(a);
  safe.setOnApplyWindowInsetsListener((v,insets)->{
   android.graphics.Insets b=insets.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout()|WindowInsets.Type.ime());
   v.setPadding(b.left,b.top,b.right,b.bottom);
   boolean visible=insets.isVisible(WindowInsets.Type.ime());
   if(imeVisible&&!visible&&!closed)web.evaluateJavascript("window.hideKeys && window.hideKeys()",null);
   imeVisible=visible;
   return WindowInsets.CONSUMED;
  });
  web.setBackgroundColor(0xff000000);
  WebSettings cfg=web.getSettings();cfg.setJavaScriptEnabled(true);
  cfg.setAllowFileAccess(false);cfg.setAllowContentAccess(false);cfg.setBlockNetworkLoads(true);
  web.setImportantForAutofill(View.IMPORTANT_FOR_AUTOFILL_NO_EXCLUDE_DESCENDANTS);
  web.setWebViewClient(new WebViewClient(){
   @Override public boolean shouldOverrideUrlLoading(WebView v,WebResourceRequest r){return true;}
  });
  safe.addView(web,new FrameLayout.LayoutParams(-1,-1));setContentView(safe);
  web.addJavascriptInterface(new Shell(),"Shell");
  setOnShowListener(d->{
   safe.requestApplyInsets();
   try(InputStream in=a.getAssets().open("terminal.html");ByteArrayOutputStream out=new ByteArrayOutputStream()){
    byte[] b=new byte[16384];int n;while((n=in.read(b))!=-1)out.write(b,0,n);
    web.loadDataWithBaseURL("https://localhost/",out.toString("UTF-8"),"text/html","UTF-8",null);
   }catch(IOException e){a.toast("Ошибка открытия терминала");dismiss();}
  });
  setOnDismissListener(d->{
   closed=true;frames.release(8);writes.shutdownNow();
   if(child!=null)child.destroy();
   web.removeJavascriptInterface("Shell");web.destroy();
  });
 }
 private void send(String line){
  if(closed)return;
  try{writes.execute(()->{
   try{
    if(child==null||!child.isAlive())return;
    OutputStream stdin=child.getOutputStream();
    stdin.write((line+"\n").getBytes(StandardCharsets.US_ASCII));stdin.flush();
   }catch(IOException ignored){}
  });}catch(RejectedExecutionException ignored){}
 }
 public final class Shell {
  @JavascriptInterface public String color(){return String.format(java.util.Locale.ROOT,"#%06x",accent&0xffffff);}
  @JavascriptInterface public void close(){activity.runOnUiThread(Terminal.this::dismiss);}
  @JavascriptInterface public boolean motion(){
   return android.animation.ValueAnimator.areAnimatorsEnabled()
       && activity.getSharedPreferences("host",0).getBoolean("motion",true);
  }
  @JavascriptInterface public void reset(){activity.runOnUiThread(()->{dismiss();activity.openTerminal();});}
  @JavascriptInterface public void keyboard(){web.post(()->{
   web.requestFocus();activity.getSystemService(InputMethodManager.class).showSoftInput(web,InputMethodManager.SHOW_IMPLICIT);
  });}
  @JavascriptInterface public synchronized void start(){
   if(started||closed)return;
   started=true;
   writes.execute(()->{
    try{
     child=new Arch(host).terminal();
     if(closed){child.destroy();return;}
     new Thread(Terminal.this::read,"TerminalReader").start();
    }catch(Exception e){activity.toast("Не удалось запустить Bash");}
   });
  }
  @JavascriptInterface public void input(String data){
   if(data!=null&&!data.isEmpty())send("D"+Base64.encodeToString(data.getBytes(StandardCharsets.UTF_8),Base64.NO_WRAP));
  }
  @JavascriptInterface public void resize(int cols,int rows){
   if(cols>0&&rows>0&&cols<2000&&rows<2000)send("R"+cols+" "+rows);
  }
 }
 private void read(){
  try(InputStream in=child.getInputStream()){
   byte[] b=new byte[8192];int n;
   while(!closed&&(n=in.read(b))!=-1){
    String chunk=Base64.encodeToString(b,0,n,Base64.NO_WRAP);
    frames.acquire();
    web.post(()->{if(!closed)web.evaluateJavascript("window.output('"+chunk+"')",v->frames.release());});
   }
  }catch(Exception ignored){}finally{
   child.destroy();web.post(()->{if(!closed)web.evaluateJavascript("window.done()",null);});
  }
 }
}
