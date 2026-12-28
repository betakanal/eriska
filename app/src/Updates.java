package app.lafix.host;

import android.app.*;
import android.content.*;
import android.content.pm.*;
import android.net.Uri;
import android.os.*;
import android.provider.Settings;
import java.net.*;
import java.io.*;
import java.util.*;
import org.json.*;

final class Updates {
 static final String API="https://api.github.com/repos/betakanal/eriska/releases/latest";
 static final String BASE="https://github.com/betakanal/eriska/releases/download/";
 static final int LIMIT=64*1024*1024;
 private final Main activity;
 private final Handler handler=new Handler(Looper.getMainLooper());
 private volatile boolean busy,visible;
 private volatile String url="",version="",status="";
 private volatile long code;
 private File apk;
 private boolean awaiting;
 private long checked;
 Updates(Main a){activity=a;apk=new File(a.getCacheDir(),"eriska-update.apk");}
 final Runnable timer=new Runnable(){public void run(){if(visible){check();handler.postDelayed(this,900000);}}};
 void resume(){
  visible=true;handler.removeCallbacks(timer);timer.run();
  if(awaiting){
   awaiting=false;
   if(activity.getPackageManager().canRequestPackageInstalls())install();
   else status="Нужно разрешение на установку APK";
  }
 }
 void pause(){visible=false;handler.removeCallbacks(timer);}
 void state(JSONObject j)throws JSONException{
  j.put("updateVersion",version);j.put("updateStatus",status);j.put("updating",busy);
 }
 private static void fetch(String address,OutputStream out,int limit)throws IOException{
  URL next=new URL(address);
  for(int hop=0;hop<6;hop++){
   if(!"https".equals(next.getProtocol()))throw new IOException();
   HttpURLConnection c=(HttpURLConnection)next.openConnection();
   c.setInstanceFollowRedirects(false);c.setConnectTimeout(12000);c.setReadTimeout(25000);
   c.setRequestProperty("User-Agent","eriska-Android");
   try{
    int rc=c.getResponseCode();
    if(rc>=300 && rc<400){next=new URL(next,c.getHeaderField("Location"));continue;}
    if(rc!=200 || c.getContentLengthLong()>limit)throw new IOException();
    try(InputStream in=c.getInputStream()){
     byte[] b=new byte[32768];int n,total=0;
     while((n=in.read(b))!=-1){if((total+=n)>limit)throw new IOException();out.write(b,0,n);}
    }
    return;
   }finally{c.disconnect();}
  }
  throw new IOException();
 }
 private PackageInfo current()throws Exception{
  return activity.getPackageManager().getPackageInfo(activity.getPackageName(),PackageManager.GET_SIGNING_CERTIFICATES);
 }
 static String[] select(JSONObject release,long installed)throws JSONException{
  if(release.optBoolean("draft")||release.optBoolean("prerelease"))return null;
  String tag=release.getString("tag_name");
  if(!tag.matches("v[0-9]+[.][0-9]+[.][0-9]+[-a-zA-Z0-9.]*"))return null;
  JSONArray assets=release.getJSONArray("assets");
  for(int i=0;i<assets.length();i++){
   JSONObject a=assets.getJSONObject(i);String name=a.getString("name");
   if(!name.matches("eriska-[0-9]{1,9}[.]apk"))continue;
   String n=name.substring(7,name.length()-4);
   String link=BASE+tag+"/"+name;
   if(Long.parseLong(n)>installed && link.equals(a.getString("browser_download_url")))return new String[]{tag.substring(1),n,link};
  }
  return null;
 }
 synchronized void check(){
  if(busy||checked>0&&SystemClock.elapsedRealtime()-checked<60000)return;
  busy=true;checked=SystemClock.elapsedRealtime();
  new Thread(()->{
   try{
    ByteArrayOutputStream b=new ByteArrayOutputStream();fetch(API,b,1048576);
    String[] result=select(new JSONObject(b.toString("UTF-8")),current().getLongVersionCode());
    if(result!=null){code=Long.parseLong(result[1]);url=result[2];version=result[0];}
    else version="";
   }catch(Exception ignored){}finally{busy=false;}
  },"CheckRelease").start();
 }
 synchronized void install(){
  if(busy||version.isEmpty()||!visible)return;
  if(!activity.getPackageManager().canRequestPackageInstalls()){
   awaiting=true;
   activity.open(new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,Uri.parse("package:"+activity.getPackageName())));
   return;
  }
  busy=true;status="Скачиваем APK…";
  new Thread(()->{
   try{
    try(FileOutputStream out=new FileOutputStream(apk)){fetch(url,out,LIMIT);}
    status="Проверяем подпись…";
    PackageInfo old=current(),pkg=activity.getPackageManager().getPackageArchiveInfo(apk.getPath(),PackageManager.GET_SIGNING_CERTIFICATES);
    if(pkg==null||!old.packageName.equals(pkg.packageName)||pkg.getLongVersionCode()!=code||
       code<=old.getLongVersionCode()||!version.equals(pkg.versionName)||pkg.signingInfo==null||
       !Arrays.equals(old.signingInfo.getApkContentsSigners(),pkg.signingInfo.getApkContentsSigners())){
     apk.delete();status="Сборка не прошла проверку";return;
    }
    handler.post(()->{
     if(!visible||activity.isDestroyed()){status="Нажми ещё раз для установки";return;}
     Uri uri=Uri.parse("content://"+activity.getPackageName()+".updates/eriska.apk");
     status="";activity.open(new Intent(Intent.ACTION_VIEW).setDataAndType(uri,"application/vnd.android.package-archive")
       .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION));
    });
   }catch(Exception e){apk.delete();status="Ошибка загрузки. Повтори попытку";}finally{busy=false;}
  },"FetchRelease").start();
 }
}
