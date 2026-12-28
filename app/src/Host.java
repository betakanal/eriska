package app.lafix.host;
import android.app.*;
import android.content.*;
import android.net.*;
import android.os.*;
import android.provider.*;
import android.content.pm.*;
import java.io.*;
import java.util.*;
import java.util.regex.*;
import java.nio.charset.StandardCharsets;

public class Host extends Service {
 static final String[] ids={"lafix","ratko","heroku"}, labels=ids;
 static volatile Host live;
 static volatile String error="",crash="",logfile="";
 volatile boolean stop,started;
 volatile long since,startedAt;
 volatile int percent=-1,which;
 static final String[] mirrors={"","de3.mirror.archlinuxarm.org","mirrors.dotsrc.org/archlinuxarm",
  "mirrors.ustc.edu.cn/archlinuxarm","mirrors.tuna.tsinghua.edu.cn/archlinuxarm",
  "mirrors.sjtug.sjtu.edu.cn/archlinuxarm","mirrors.aliyun.com/archlinuxarm"};
 int mirror;
 static volatile int failedBot=-1,failedMirror;
 volatile String status="Подготовка", prompt="",login="",detail="";
 private volatile java.lang.Process child;
 private Thread worker;
 private PowerManager.WakeLock wake;
 public IBinder onBind(Intent i){return null;}
 public void onCreate(){
  super.onCreate();
  getSystemService(NotificationManager.class).createNotificationChannel(new NotificationChannel("host","Хостинг",NotificationManager.IMPORTANCE_LOW));
 }
 Notification notice(){
  PendingIntent view=PendingIntent.getActivity(this,0,new Intent(this,Main.class),PendingIntent.FLAG_IMMUTABLE);
  PendingIntent end=PendingIntent.getService(this,1,new Intent(this,Host.class).setAction("end"),PendingIntent.FLAG_IMMUTABLE);
  return new Notification.Builder(this,"host").setSmallIcon(getResources().getIdentifier("eriska_mono","drawable",getPackageName()))
   .setContentTitle(labels[which]+"  ·  eriska").setContentText(status).setContentIntent(view)
   .addAction(new Notification.Action.Builder(null,"Остановить",end).build()).setOngoing(true).setOnlyAlertOnce(true).build();
 }
 final BotLog runtime=new BotLog();
 final StringBuffer history=new StringBuffer();
 final StringBuffer tape=new StringBuffer();
 File logDir(){return new File(getFilesDir(),"host");}
 void show(String s){
  history.append(s).append("\n");keep(new File(logDir(),"history.log"),s+"\n");
  status=s;if(!stop)getSystemService(NotificationManager.class).notify(8,notice());
 }
 static void keep(File f,String s){
  try(FileOutputStream o=new FileOutputStream(f,true)){o.write(s.getBytes(StandardCharsets.UTF_8));}catch(Exception ignored){}
 }
 static String tail(File f,int cap){
  if(!f.isFile())return "";
  try(RandomAccessFile r=new RandomAccessFile(f,"r")){
   long len=r.length();int n=(int)Math.min(len,cap);
   byte[] b=new byte[n];r.seek(len-n);r.readFully(b);
   String s=new String(b,StandardCharsets.UTF_8);
   if(len>cap){int nl=s.indexOf('\n');if(nl>=0)s=s.substring(nl+1);}
   return s;
  }catch(Exception e){return "";}
 }
 void keepTape(String line){
  File f=new File(logDir(),"tape.log");
  keep(f,line);
  if(f.length()>196608){
   String t=tail(f,131072);
   try(FileOutputStream o=new FileOutputStream(f,false)){o.write(t.getBytes(StandardCharsets.UTF_8));}catch(Exception ignored){}
  }
 }
 // On resume the journal continues from the saved files instead of starting empty.
 void initLogs(boolean fresh){
  logDir().mkdirs();
  File h=new File(logDir(),"history.log"),t=new File(logDir(),"tape.log");
  history.setLength(0);tape.setLength(0);
  if(fresh){h.delete();t.delete();return;}
  history.append(tail(h,65536));tape.append(tail(t,131072));
 }
 static String compose(Context c,int which,String status,String detail,String history,String tape){
  try{
   StringBuilder b=new StringBuilder();
   PackageInfo pi=c.getPackageManager().getPackageInfo(c.getPackageName(),0);
   b.append("eriska ").append(pi.versionName).append(" · сборка ").append(pi.getLongVersionCode()).append("\n");
   b.append("Юзербот: ").append(ids[which]).append("\n");
   b.append("Стадия: ").append(status).append("\n");
   if(detail!=null&&!detail.isEmpty())b.append("Детали: ").append(detail).append("\n");
   b.append("\n--- события ---\n").append(history==null?"":history);
   if(tape!=null&&!tape.isEmpty())b.append("--- вывод процесса ---\n").append(tape);
   return b.toString();
  }catch(Exception e){return "";}
 }
 String liveLog(){
  String out=tape.toString();
  if(out.length()>32000){
   int from=out.length()-32000,nl=out.indexOf('\n',from);
   out=nl>=0&&nl<out.length()-1?out.substring(nl+1):out.substring(from);
  }
  return compose(this,which,status,detail,history.toString(),out);
 }
 static String pendingLog(Context c,int which){
  File d=new File(c.getFilesDir(),"host");
  return compose(c,which,"Подготовка","",tail(new File(d,"history.log"),65536),tail(new File(d,"tape.log"),32000));
 }
 public int onStartCommand(Intent i,int flags,int id){
  if(i!=null && "end".equals(i.getAction())){halt();return START_NOT_STICKY;}
  if(worker!=null)return START_STICKY;
  SharedPreferences prefs=getSharedPreferences("host",0);
  int extra=i==null?-1:i.getIntExtra("bot",-1);
  which=extra>=0?extra:prefs.getInt("active",-1);
  if(which<0||which>=ids.length){prefs.edit().remove("active").apply();stopSelf();return START_NOT_STICKY;}
  mirror=extra>=0?i.getIntExtra("mirror",0):prefs.getInt("activeMirror",0);
  if(mirror<0||mirror>=mirrors.length)mirror=0;
  prefs.edit().putInt("activeMirror",mirror).apply();
  failedBot=-1;
  // Keep the session clock across restarts and app updates (wall time survives a reboot too).
  long now=System.currentTimeMillis();
  if(extra>=0){startedAt=now;prefs.edit().putInt("active",which).putLong("startedAt",now).apply();}
  else{startedAt=prefs.getLong("startedAt",now);prefs.edit().putInt("active",which).apply();}
  since=SystemClock.elapsedRealtime()-(now-startedAt);
  initLogs(extra>=0);
  startForeground(8,notice());live=this;error="";crash="";logfile="";
  wake=getSystemService(PowerManager.class).newWakeLock(PowerManager.PARTIAL_WAKE_LOCK,"lafix:runtime");
  wake.acquire();
  worker=new Thread(this::runHost,"ArchHost");worker.start();
  return START_STICKY;
 }
 void check()throws InterruptedException{if(stop||Thread.interrupted())throw new InterruptedException();}
 boolean online(){
  ConnectivityManager cm=getSystemService(ConnectivityManager.class);
  NetworkCapabilities nc=cm.getNetworkCapabilities(cm.getActiveNetwork());
  return nc!=null && nc.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET);
 }
 void halt(){
  getSharedPreferences("host",0).edit().remove("active").apply();
  stop=true;
  if(worker!=null)worker.interrupt();
  java.lang.Process p=child;if(p!=null)p.destroy();
  stopSelf();
 }
 public void onDestroy(){
  stop=true;if(worker!=null)worker.interrupt();
  if(child!=null)child.destroy();
  if(wake!=null&&wake.isHeld())wake.release();
  if(live==this)live=null;
  super.onDestroy();
 }
 private void runHost(){
  try{
   Arch arch=new Arch(this);
   java.util.Set<String> attempted=new java.util.HashSet<>();
   int retries=0;boolean keysRestarted=false,packagesRestarted=false;
   while(!stop){
    if(!online())show("Ждём подключения к сети");
    while(!online()){Thread.sleep(2500);check();}
    arch.install();check();
    show("Запускаем Arch Linux");detail="";percent=-1;started=false;login="";prompt="";
    child=arch.launch(ids[which]);check();
    long time=SystemClock.elapsedRealtime();
    int result;
    try{read(child.getInputStream());result=child.waitFor();}
    finally{child.destroy();child=null;}
    check();
    if(!started && result==77){
     File marker=new File(arch.root,"root/.build-tool");
     String tool=tail(marker,32).trim();
     if(!attempted.add(tool)){
      marker.delete();
      throw new IOException("После переустановки "+tool+" проверка не прошла. Повтор остановлен.");
     }
     continue;
    }
    if(!started && result==78 && !new File(arch.root,"root/.build-tool").exists())continue;
    if(!started && result==76 && !packagesRestarted && new File(arch.root,"root/.prepared").isFile()){packagesRestarted=true;continue;}
    if(!started && result==75 && !keysRestarted && new File(arch.root,"root/.keys").isFile()){
     keysRestarted=true;continue;
    }
    if(!started)throw new IOException(status+" · код "+result+"\n"+detail);
    if(result==0)break;
    if(SystemClock.elapsedRealtime()-time>180000)retries=0;
    if(++retries>3)throw new IOException("Процесс остановлен · код "+result+"\n"+detail);
    show("Повторное подключение");Thread.sleep(5000L*retries);
   }
  }catch(Exception e){
   if(!stop){
    String output=tape.toString().toLowerCase(Locale.ROOT);
    if(!started && (output.contains("failed retrieving file") ||
       output.contains("failed to synchronize all databases") ||
       output.contains("failed to retrieve some files") ||
       output.contains("failed to download some files"))){
     failedMirror=mirror;failedBot=which;
    }
    error=e.getMessage()==null?e.getClass().getSimpleName():e.getMessage();saveCrash(e);}
  }finally{
   if(child!=null)child.destroy();
   if(!stop){getSharedPreferences("host",0).edit().remove("active").apply();stopSelf();}
  }
 }
 // Observe metadata only. A pre-existing file must not dismiss a new login.
 private long savedAt(){
  File dir=new File(getFilesDir(),"arch/root/lafix/sessions");
  File[] files=dir.listFiles();
  long stamp=0;
  if(files!=null)for(File f:files){
   if(f.getName().matches("(heroku|ratko)-[0-9]+\\.session") && f.isFile() && f.length()>0)
    stamp=Math.max(stamp,f.lastModified());
  }
  return stamp;
 }
 private long beforeLogin;
 private void watchLogin(String url){
  java.lang.Process current=child;
  new Thread(()->{
   try{
    while(!stop && current==child && url.equals(login)){
     Thread.sleep(1000);
     long stamp=savedAt();
     if(stamp==0 || stamp==beforeLogin)continue;
     Thread.sleep(1000);
     if(stamp!=savedAt())continue;
     synchronized(this){
      if(!stop && current==child && url.equals(login)){
       login="";
       show("Вход сохранён · запуск lafix");
      }
     }
     return;
    }
   }catch(InterruptedException e){Thread.currentThread().interrupt();}
  },"LoginStatus").start();
 }
 static final Pattern URL=Pattern.compile("http://127[.]0[.]0[.]1:[0-9]+/[?]t=[A-Za-z0-9_-]+");
 void read(InputStream stream)throws Exception{
  Reader r=new InputStreamReader(stream,StandardCharsets.UTF_8);
  StringBuilder line=new StringBuilder();
  char[] buf=new char[2048];int n;
  while((n=r.read(buf))!=-1){
   check();
   for(int k=0;k<n;k++){
    char c=buf[k];
    if(c=='\n'||c=='\r'){consume(line.toString(),true);line.setLength(0);}
    else if(line.length()<4096)line.append(c);
   }
   if(line.length()>0){
    consume(line.toString(),false);
    if(started && which!=0 && (!prompt.isEmpty() || line.toString().toLowerCase(Locale.ROOT).contains("use qr code?") || line.toString().contains("text above colored")))line.setLength(0);
   }
  }
  if(line.length()>0)consume(line.toString(),true);
 }
 String gpgError="";
 void consume(String raw,boolean ended)throws IOException{
  String clean=raw.replaceAll("\\x1b7.*?(?:\\x1b8|$)","").replaceAll("\\x1b(?:\\[[0-?]*[ -/]*[@-~]|[78])","");
  String s=clean.trim();
  if(s.isEmpty())return;
  if(!started && ended && s.startsWith("@progress:")){
   String[] fields=s.split(":",3);
   if(fields.length==3 && fields[1].matches("[0-9]{1,3}")){
    int value=Integer.parseInt(fields[1]);percent=value>=100?-1:value;detail=fields[2];return;
   }
  }
  if(!started && ended && s.startsWith("Receiving objects:")){
   Matcher pct=Pattern.compile("([0-9]{1,3})%").matcher(s);
   if(pct.find()){int value=Integer.parseInt(pct.group(1));percent=value>=100?-1:value;detail=value>=100?"Собираем репозиторий":"Получаем файлы репозитория";return;}
  }
  // Never persist interactive prompts, login links or terminal replies.
  if(!started && ended){
   if(tape.length()>131072)tape.delete(0,65536);
   tape.append(s).append('\n');keepTape(s+"\n");
  }
  if(!started){
   if(!ended)return;
   if(s.equals("@bot")){runtime.add("Запуск · "+ids[which]);beforeLogin=which==0?savedAt():0;started=true;detail="";show("Процесс запущен");}
   else if(s.startsWith("@stage:")){gpgError="";detail="";percent=-1;show(s.substring(7));}
   else if(s.startsWith("Resolving deltas:")||s.startsWith("Installing collected packages:")){
    percent=-1;detail=s.startsWith("Resolving")?"Собираем репозиторий":"Устанавливаем пакеты Python";
   }
   else if(s.contains("Trust database could not be updated")&&!gpgError.isEmpty())detail=gpgError;
   else {
    detail=s.length()>170?s.substring(0,170):s;
    if(s.startsWith("gpg:")&&!s.contains("WARNING"))gpgError=detail;
   }
   return;
  }
  if(ended)runtime.add(clean);
  Matcher m=URL.matcher(s);
  if(ended&&which==0&&m.find()){
   String url=m.group();
   if(!url.equals(login)){
    login=url;show("Вход в Telegram");watchLogin(url);
   }
   return;
  }
  String low=s.toLowerCase(Locale.ROOT);
  if(low.contains("запущен")||low.contains("signed in successfully")||low.contains("startup complete")){
   synchronized(this){login="";prompt="";show("Юзербот запущен");}
  }
  if(!ended && which!=0 && prompt.isEmpty()){
   if(low.contains("text above colored")||low.contains("use qr code?")){send("n");return;}
   if(s.endsWith(":")||s.endsWith("?")||s.endsWith(">")||low.endsWith("password")||low.endsWith("[y/n]")){
    prompt=s;show("Вход в Telegram");
   }
  }
  if(ended&&(low.startsWith("modulenotfounderror:")||low.startsWith("importerror:")))detail=s;
 }
 synchronized void send(String s)throws IOException{
  java.lang.Process p=child;if(p==null)throw new IOException();
  OutputStream stdin=p.getOutputStream();
  prompt="";stdin.write((s+"\n").getBytes(StandardCharsets.UTF_8));stdin.flush();
  show("Процесс запущен");
 }
 void saveCrash(Throwable e){
  try{
   StringBuilder b=new StringBuilder();
   PackageInfo pi=getPackageManager().getPackageInfo(getPackageName(),0);
   b.append("eriska ").append(pi.versionName).append(" · сборка ").append(pi.getLongVersionCode()).append("\n");
   b.append("Android ").append(Build.VERSION.RELEASE).append(" · API ").append(Build.VERSION.SDK_INT)
    .append(" · ").append(Build.MANUFACTURER).append(' ').append(Build.MODEL).append("\n");
   b.append("Время: ").append(new java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss",Locale.US).format(new Date())).append("\n");
   b.append("Юзербот: ").append(ids[which]).append("\n");
   b.append("Стадия: ").append(status).append("\n");
   b.append("Ошибка: ").append(e).append("\n");
   StringWriter trace=new StringWriter();e.printStackTrace(new PrintWriter(trace));
   b.append(trace).append("\n--- события ---\n").append(history);
   if(tape.length()>0)b.append("--- вывод процесса ---\n").append(tape);
   String text=b.toString();
   crash=text;
   try{logfile=writeLog(this,text);}catch(Exception ignored){}
  }catch(Exception ignored){}
 }
 static String writeLog(android.content.Context c,String text){
  String where="";
  byte[] data=text.getBytes(java.nio.charset.StandardCharsets.UTF_8);
  try(FileOutputStream out=new FileOutputStream(new File(c.getFilesDir(),"eriska-log.txt"))){out.write(data);}catch(Exception ignored){}
  try{
   File dir=c.getExternalFilesDir(null);
   if(dir!=null){
    dir.mkdirs();
    try(FileOutputStream out=new FileOutputStream(new File(dir,"eriska-log.txt"))){out.write(data);}
    where=new File(dir,"eriska-log.txt").getAbsolutePath();
   }
  }catch(Exception ignored){}
  try{
   ContentResolver cr=c.getContentResolver();
   cr.delete(MediaStore.Downloads.EXTERNAL_CONTENT_URI,
    MediaStore.MediaColumns.DISPLAY_NAME+"=? AND "+MediaStore.MediaColumns.RELATIVE_PATH+" LIKE ?",
    new String[]{"eriska-log.txt","Download%"});
   ContentValues v=new ContentValues();
   v.put(MediaStore.MediaColumns.DISPLAY_NAME,"eriska-log.txt");
   v.put(MediaStore.MediaColumns.MIME_TYPE,"text/plain");
   v.put(MediaStore.MediaColumns.RELATIVE_PATH,"Download/eriska");
   Uri u=cr.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI,v);
   if(u!=null){
    try(OutputStream o=cr.openOutputStream(u)){o.write(data);}
    where="Download/eriska/eriska-log.txt";
   }
  }catch(Exception ignored){}
  return where;
 }
}
