package app.lafix.host;
import java.io.*;
import java.util.*;
import java.nio.file.*;
import java.nio.file.attribute.FileTime;
import java.net.*;
import java.security.*;
import org.apache.commons.compress.archivers.tar.*;
import org.tukaani.xz.XZInputStream;
import android.system.Os;

final class Arch {
 static final String URL_ARCH="https://github.com/termux/proot-distro/releases/download/v4.22.1/archlinux-aarch64-pd-v4.22.1.tar.xz";
 static final String SHA="b7e4cfb1414a281f90bfd39a503f72f38e03c31b356927972f797988fb48b5b1";
 final Host owner;
 final File base,root;
 Arch(Host owner) {
  this.owner=owner;base=new File(owner.getFilesDir(),"host");base.mkdirs();
  root=new File(owner.getFilesDir(),"arch");
 }
 static String digest(File file){
  if(!file.isFile())return "";
  try(InputStream in=new FileInputStream(file)){
   MessageDigest md=MessageDigest.getInstance("SHA-256");
   byte[] buf=new byte[131072];int k;
   while((k=in.read(buf))!=-1)md.update(buf,0,k);
   StringBuilder hash=new StringBuilder();
   for(byte b:md.digest())hash.append(String.format(Locale.US,"%02x",b&255));
   return hash.toString();
  }catch(Exception e){return "";}
 }
 void adopt(){
  if(root.isDirectory())return;
  for(String id:Host.ids){
   File legacy=new File(new File(owner.getFilesDir(),id),"arch");
   if(legacy.isDirectory()&&legacy.renameTo(root))return;
  }
 }
 boolean cached(File archive){
  if(SHA.equals(digest(archive)))return true;
  for(String id:Host.ids){
   File legacy=new File(new File(owner.getFilesDir(),id),"arch.xz");
   if(SHA.equals(digest(legacy))&&legacy.renameTo(archive))return true;
  }
  return false;
 }
 static final long ARCH_SIZE=149200240L; // Size of the pinned archive
 static HttpURLConnection open(String url,String range)throws IOException{
  URL u=new URL(url);
  for(int hop=0;hop<6;hop++){
   HttpURLConnection c=(HttpURLConnection)u.openConnection();
   c.setInstanceFollowRedirects(false);
   c.setConnectTimeout(20000);c.setReadTimeout(35000);
   c.setRequestProperty("Accept-Encoding","identity");
   c.setRequestProperty("User-Agent","eriska");
   if(range!=null)c.setRequestProperty("Range",range);
   int code=c.getResponseCode();
   if(code==301||code==302||code==303||code==307||code==308){
    String to=c.getHeaderField("Location");
    c.disconnect();
    if(to==null)throw new IOException("HTTP "+code);
    u=new URL(u,to);
    continue;
   }
   return c;
  }
  throw new IOException("Слишком много перенаправлений");
 }
 static void hashInto(MessageDigest md,File file)throws IOException{
  try(InputStream in=new FileInputStream(file)){
   byte[] buf=new byte[131072];int k;
   while((k=in.read(buf))!=-1)md.update(buf,0,k);
  }
 }
 static String mb(long bytes){return String.format(Locale.US,"%.0f МБ",bytes/1048576.0);}
 void download(File archive)throws Exception{
  // The partial file survives kills and app updates: the next run continues it with a Range request.
  File part=new File(archive.getPath()+".part");
  if(part.length()>ARCH_SIZE)part.delete();
  boolean usedResume=false;
  for(int pass=0;;pass++){
   owner.show("Скачиваем Arch Linux");
   owner.percent=part.length()>0?(int)(part.length()*100/ARCH_SIZE):-1;
   owner.detail=part.length()>0?"Продолжаем с "+mb(part.length()):"Оцениваем время загрузки…";
   int failures=0;
   while(part.length()<ARCH_SIZE){
    owner.check();
    long have=part.length();
    boolean resumed=have>0;
    if(resumed)usedResume=true;
    MessageDigest md=MessageDigest.getInstance("SHA-256");
    if(resumed)hashInto(md,part);
    owner.percent=(int)(have*100/ARCH_SIZE);
    owner.detail=resumed?"Продолжаем с "+mb(have):"Оцениваем время загрузки…";
    boolean failed=false;
    try{
     HttpURLConnection net=open(URL_ARCH,resumed?"bytes="+have+"-":null);
     try{
      int code=net.getResponseCode();
      if(code==416){
       if(!resumed)throw new IOException("HTTP 416");
       part.delete();continue;
      }
      if(code!=200&&code!=206)throw new IOException("HTTP "+code+" при загрузке Arch");
      if(code==206&&!resumed)throw new IOException("Неожиданный ответ 206");
      boolean append=resumed;
      if(code==206){
       String cr=net.getHeaderField("Content-Range");
       if(cr==null||!cr.startsWith("bytes "+have+"-")){part.delete();continue;}
      }else if(resumed){
       // The server ignored Range: start the file over.
       md=MessageDigest.getInstance("SHA-256");have=0;append=false;
      }
      long total=append?ARCH_SIZE:net.getContentLengthLong();
      if(total<=0)total=ARCH_SIZE;
      long n=have,prev=n,last=android.os.SystemClock.elapsedRealtime();
      double speed=0;
      try(InputStream in=net.getInputStream();FileOutputStream out=new FileOutputStream(part,append)){
       byte[] buf=new byte[131072];int k;
       while((k=in.read(buf))!=-1){
        owner.check();md.update(buf,0,k);out.write(buf,0,k);n+=k;
        owner.percent=(int)Math.min(100,n*100/ARCH_SIZE);
        long now=android.os.SystemClock.elapsedRealtime();
        if(now-last>=1000){
         double sample=(n-prev)*1000.0/(now-last);
         speed=speed==0?sample:0.7*speed+0.3*sample;
         long seconds=Math.max(1,(long)Math.ceil((total-n)/speed));
         owner.detail="До конца загрузки примерно "+(seconds<60?seconds+" с":((seconds+59)/60)+" мин");
         last=now;prev=n;
        }
       }
      }
     }finally{net.disconnect();}
    }catch(IOException e){
     failed=true;
     if(++failures>=4)throw e;
    }
    if(part.length()>=ARCH_SIZE)break;
    if(!failed&&++failures>=4)throw new IOException("Не удалось скачать Arch: "+mb(part.length())+" из "+mb(ARCH_SIZE));
    owner.detail="Соединение прервалось, продолжаем…";
   }
   owner.percent=-1;owner.detail="Проверяем контрольную сумму…";
   if(SHA.equals(digest(part))){
    try{Files.move(part.toPath(),archive.toPath(),StandardCopyOption.REPLACE_EXISTING);}
    catch(Exception e){if(!part.renameTo(archive))throw new IOException("Не удалось сохранить архив Arch");}
    owner.percent=-1;owner.detail="";
    return;
   }
   part.delete();
   if(pass>=1||!usedResume)throw new IOException("Не совпала контрольная сумма Arch");
  }
 }
 static boolean ready(File root){
  return root.isDirectory()&&new File(root,"usr/bin/bash").isFile()&&new File(root,"etc/pacman.conf").isFile();
 }
 void install() throws Exception {
  adopt();
  boolean repair=false;
  if(ready(root)){
   if(new File(root,"root/.prepared").exists())return;
   File[] packages=new File(root,"var/lib/pacman/local").listFiles();
   repair=packages==null || packages.length==0;
   if(packages!=null)for(File pkg:packages){
    if(pkg.isDirectory() && (!new File(pkg,"desc").isFile() || !new File(pkg,"files").isFile())){
     repair=true;break;
    }
   }
   if(!repair)return;
   owner.show("Восстанавливаем Arch Linux");
  }
  if(root.exists() && new File(root,"root/.prepared").exists())
   throw new IOException("Система Arch повреждена. Данные сохранены.");
  if(owner.getFilesDir().getUsableSpace()<4_000_000_000L)throw new IOException("Освободи хотя бы 4 ГБ");
  File archive=new File(base,"arch.xz");
  if(!cached(archive)){archive.delete();download(archive);}
  owner.show("Распаковываем систему");
  File tmp=new File(base,"extract");
  clear(tmp);tmp.mkdirs();
  try(InputStream stream=new BufferedInputStream(new FileInputStream(archive))) {
   unpack(stream,tmp.toPath(),owner);
  }
  if(!ready(tmp))throw new IOException("Не удалось подготовить Arch");
  owner.check();
  File backup=new File(base,"arch-backup-"+System.currentTimeMillis());
  if(root.exists() && !root.renameTo(backup))throw new IOException("Не удалось сохранить старую систему");
  if(!tmp.renameTo(root)){
   if(backup.exists() && !backup.renameTo(root))throw new IOException("Копия системы в "+backup.getName());
   throw new IOException("Не удалось активировать Arch");
  }
  archive.delete();
 }
 static void clear(File file)throws IOException{
  if(!Files.isSymbolicLink(file.toPath()) && file.isDirectory()){
   file.setWritable(true,true);
   File[] files=file.listFiles();if(files!=null)for(File c:files)clear(c);
  }
  Files.deleteIfExists(file.toPath());
 }
 static Path child(Path root,String name)throws IOException{
  String prefix="archlinux-aarch64/";
  if(!name.startsWith(prefix))throw new IOException("Неверный архив");
  Path out=root.resolve(name.substring(prefix.length())).normalize();
  if(!out.startsWith(root))throw new IOException("Неверный путь");
  return out;
 }
 static void unpack(InputStream in,Path root,Host h)throws Exception{
  Map<Path,Integer> modes=new HashMap<>();
  Map<Path,String> links=new HashMap<>(),hard=new HashMap<>();
  Map<Path,Long> times=new LinkedHashMap<>();
  try(TarArchiveInputStream tar=new TarArchiveInputStream(new XZInputStream(in,131072))){
   TarArchiveEntry e;
   while((e=tar.getNextTarEntry())!=null){
    if(h!=null)h.check();
    Path p=child(root,e.getName());
    if(e.isDirectory()){Files.createDirectories(p);modes.put(p,e.getMode()&01777);times.put(p,e.getLastModifiedDate().getTime());continue;}
    Files.createDirectories(p.getParent());
    if(e.isSymbolicLink()){links.put(p,e.getLinkName());continue;}
    if(e.isLink()){hard.put(p,e.getLinkName());continue;}
    if(e.isFile()){
     Files.copy(tar,p,StandardCopyOption.REPLACE_EXISTING);
     Os.chmod(p.toString(),e.getMode()&0777);
     times.put(p,e.getLastModifiedDate().getTime());
    }
   }
  }
  for(Path p:hard.keySet()) Files.createLink(p,child(root,hard.get(p)));
  for(Path p:links.keySet())Files.createSymbolicLink(p,Paths.get(links.get(p)));
  // Bundled pacman databases are a half-year-old snapshot; drop them so pacman fetches fresh ones.
  File[] old=root.resolve("var/lib/pacman/sync").toFile().listFiles();
  if(old!=null)for(File f:old)clear(f);
  // Keep archive timestamps: pacman compares DB mtime with the mirror (If-Modified-Since).
  List<Path> order=new ArrayList<>(times.keySet());
  order.sort((a,b)->Integer.compare(b.getNameCount(),a.getNameCount()));
  for(Path p:order){try{Files.setLastModifiedTime(p,FileTime.fromMillis(times.get(p)));}catch(Exception ignored){}}
  // Apply read-only directory modes after creating all files and hard links.
  for(Path p:order)if(modes.containsKey(p))Os.chmod(p.toString(),modes.get(p));
 }
 Process launch(String bot)throws Exception {
  String dir=owner.getApplicationInfo().nativeLibraryDir;
  File alias=new File(base,"libtalloc.so.2");
  // Android changes nativeLibraryDir when replacing an APK.
  Path target=Paths.get(dir,"libtalloc.so");
  if(!Files.isSymbolicLink(alias.toPath()) || !target.equals(Files.readSymbolicLink(alias.toPath()))){
   Files.deleteIfExists(alias.toPath());
   Os.symlink(target.toString(),alias.getPath());
  }
  android.net.ConnectivityManager cm=owner.getSystemService(android.net.ConnectivityManager.class);
  android.net.Network active=cm.getActiveNetwork();
  android.net.LinkProperties link=active==null?null:cm.getLinkProperties(active);
  StringBuilder config=new StringBuilder("options timeout:3 attempts:2\n");
  int count=0;
  if(link!=null)for(InetAddress address:link.getDnsServers()){
   if(address.isAnyLocalAddress() || address.isMulticastAddress())continue;
   config.append("nameserver ").append(address.getHostAddress()).append('\n');
   if(++count==3)break;
  }
  if(count==0)config.append("nameserver 1.1.1.1\nnameserver 8.8.8.8\n");
  Path dns=root.toPath().resolve("etc/resolv.conf");
  Files.deleteIfExists(dns);
  Files.write(dns,config.toString().getBytes("UTF-8"));
  File script=new File(base,"start.sh");
  try(InputStream in=owner.getAssets().open("start.sh")){Files.copy(in,script.toPath(),StandardCopyOption.REPLACE_EXISTING);}
  return start(bot,false);
 }
 Process terminal(String bot)throws Exception{
  return start(bot,true);
 }
 private Process start(String bot,boolean console)throws Exception{
  String dir=owner.getApplicationInfo().nativeLibraryDir;
  File script=new File(base,"start.sh");
  ProcessBuilder pb=new ProcessBuilder(dir+"/libproot.so","--kill-on-exit","-0","-r",root.getPath(),
   "-b","/dev","-b","/proc","-b","/sys","-b",script+":/start.sh","-w","/root",
   "/usr/bin/env","-i","PATH=/usr/local/bin:/usr/bin:/bin","HOME=/root","USER=root","LANG=C.UTF-8","TERM=dumb",
   "PYTHONUNBUFFERED=1","CARGO_BUILD_JOBS=2","MAKEFLAGS=-j2","/bin/bash","/start.sh",bot);
  if(!console && owner.mirror>0){
   // A private bind overrides just this installation, never the saved mirrorlist.
   String server="Server = https://"+Host.mirrors[owner.mirror]+"/$arch/$repo\n";
   Path list=base.toPath().resolve("selected-mirror");
   Files.write(list,server.getBytes("UTF-8"));
   List<String> args=pb.command();
   args.addAll(args.indexOf("-w"),Arrays.asList("-b",list+":/etc/pacman.d/mirrorlist"));
   args.add(Host.mirrors[owner.mirror].split("/")[0]);
  }
  if(console){
   List<String> cmd=pb.command();
   cmd.subList(cmd.indexOf("/bin/bash"),cmd.size()).clear();
   File relay=new File(base,"console.py");
   try(InputStream in=owner.getAssets().open("console.py")){Files.copy(in,relay.toPath(),StandardCopyOption.REPLACE_EXISTING);}
   cmd.addAll(cmd.indexOf("-w"),Arrays.asList("-b",relay+":/eriska-console.py"));
   Collections.addAll(cmd,"HISTFILE=/dev/null","/bin/bash","--noprofile","--norc","-c",
    "cd /root/"+bot+" || exit 1; source .venv/bin/activate || exit 1; exec python -u /eriska-console.py");
  }
  pb.directory(base);pb.redirectErrorStream(true);
  Map<String,String> env=pb.environment();
  // Package hard links are absolute symlinks to the private backing directory.
  // Keep those targets visible even when Git runs without link emulation.
  File links=new File(base,"links");links.mkdirs();
  pb.command().add(1,links.getAbsolutePath()+":"+links.getAbsolutePath());
  pb.command().add(1,"-b");
  // Keep native dotlocks during key initialization. Emulate package hard links afterwards.
  if((new File(root,"root/.keys").isFile() && !new File(root,"root/.prepared").isFile()) || new File(root,"root/.build-tool").isFile()){
   env.put("PROOT_L2S_DIR",links.toString());
   pb.command().add(1,"--link2symlink");
  }
  env.put("LD_LIBRARY_PATH",base+":"+dir);env.put("PROOT_LOADER",dir+"/libloader.so");
  env.put("PROOT_TMP_DIR",owner.getCacheDir().getPath());env.put("PROOT_NO_SECCOMP","1");
  return pb.start();
 }
}
