package app.lafix.host;
class CheckLog {
 public static void main(String[] args){
  BotLog l=new BotLog();
  l.add("BOOT");l.add("http://127.0.0.1:3333/?t=PRIVATE");l.add("API Hash: PRIVATE");l.add("+12345678900");l.add("12345");
  String a=l.snapshot();if(a.contains("PRIVATE")||a.contains("12345"))throw new AssertionError();
  for(int i=0;i<10000;i++)l.add("module "+i);
  a=l.snapshot();if(!a.contains("BOOT")||!a.contains("module 9999")||a.length()>95000)throw new AssertionError();
  System.out.println("OK");
 }
}
