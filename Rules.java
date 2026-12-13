package cz.baterie.straz.note10;
class Rules {
 static boolean note10(String manufacturer,String device,String model,int sdk){
  return "samsung".equalsIgnoreCase(manufacturer) && "d2x".equals(device) && sdk==34 &&
    ("SM-N976B".equals(model)||"SM-N976N".equals(model));
 }
 static final int AUTO=0,DIRECT=1,SYSTEM=2,PLUG=3,ALERT=4;
 // Select an actuator only on save. Re-evaluate the passive monitor at each check.
 static boolean monitor(int cap,boolean graphPixel){return cap==1||(cap<0&&graphPixel);}
 static int select(int choice,boolean direct,boolean plug,boolean monitor){
  if(choice!=AUTO)return choice;
  if(direct)return DIRECT;
  if(plug)return PLUG;
  return monitor?SYSTEM:ALERT;
 }
 static boolean exceeds(int p,boolean plugged){return plugged&&p>80;}
 static boolean manualHigh(int method,int hi,int p,boolean plugged){
  return plugged&&p>=hi&&(method==ALERT||(method==SYSTEM&&hi<80));
 }
 static int[] low={45,55,70,45}, high={65,80,90,60};
 static int slider(boolean lower,int value,int other){
  return lower?Math.max(1,Math.min(value,other-2)):Math.min(100,Math.max(value,other+2));
 }
 static boolean valid(int lo,int hi){return lo>=1 && hi<=100 && hi-lo>=2;}
 static boolean pause(String a,boolean wasPaused){
  if(a.equals("hot")||a.equals("off"))return true;
  if(a.equals("on")||a.equals("unknown"))return false;
  return wasPaused;
 }
 static String decide(int m,int p,int t,boolean hot){
  return decide(low[m],high[m],p,t,hot);
 }
 static String decide(int lo,int hi,int p,int t,boolean hot){
  if(t>=400 || (hot && (t>360 || t==-999)))return "hot";
  if(!valid(lo,hi)||t==-999)return "unknown";
  if(p<0||p>100)return "unknown";
  return p>=hi?"off":p<=lo?"on":"hold";
 }
}
