package app.lafix.host;

import java.util.regex.Pattern;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

// Memory only. Reserve space for the beginning even for long-running bots.
final class BotLog {
 private final StringBuilder first=new StringBuilder(),recent=new StringBuilder();
 private boolean trimmed;
 private final SimpleDateFormat clock=new SimpleDateFormat("HH:mm:ss",Locale.ROOT);
 private static final Pattern PRIVATE=Pattern.compile(
  "(?i)api[ _-]?(id|hash)|password|passcode|phone number|enter phone|парол|код подтверждения|authorization:|session[ _-]?(string|key)|auth_key|[?&](t|token|code)=|127\\.0\\.0\\.1:|bot[ _-]?token|login code");
 private static final Pattern SECRET=Pattern.compile("[0-9]{5,}:[A-Za-z0-9_-]{18,}|[A-Za-z0-9_=-]{32,}|\\+?[0-9]{7,}|^[0-9]{4,6}$");
 synchronized void add(String line){
  if(line.isEmpty()||PRIVATE.matcher(line).find())return;
  boolean art=line.matches("[ \\t]*[\\u2500-\\u259f].*");
  String text=(art?"":clock.format(new Date())+"  ")+SECRET.matcher(art?line:line.trim()).replaceAll("•••")+"\n";
  if(first.length()<24576){first.append(text);return;}
  recent.append(text);
  if(recent.length()>65536){recent.delete(0,recent.indexOf("\n",8192)+1);trimmed=true;}
 }
 synchronized String snapshot(){
  return first.toString()+(trimmed?"\n… Часть старых строк скрыта …\n\n":"")+recent;
 }
}
