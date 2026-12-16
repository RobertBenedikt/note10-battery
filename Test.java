package cz.baterie.straz.note10;
class Test{
 public static void main(String[] args){
  int count=0;
  String d2x=Rules.D2X_MA_BUILD;
  assert Rules.currentMa(1650,d2x)==1650;
  assert Rules.currentMa(402,d2x)==402;
  assert Rules.currentMa(-367,d2x)==-367;
  assert Rules.currentMa(0,d2x)==0;
  assert Rules.currentMa(Integer.MIN_VALUE,d2x)==Integer.MIN_VALUE;
  assert Rules.currentMa(Integer.MIN_VALUE,"other")==Integer.MIN_VALUE;
  assert Rules.currentMa(1650000,"other")==1650;
  assert Rules.currentMa(-367500,"other")==-368;
  assert Rules.currentMa(1000,"other")==1;
  assert Rules.currentMa(402,"other")==0;
  count+=10;
  assert Rules.note10("samsung","d2x","SM-N976B",34);
  assert Rules.note10("Samsung","d2x","SM-N976N",34);
  assert !Rules.note10("samsung","d2s","SM-N975F",34);
  assert !Rules.note10("samsung","d2x","SM-N976N",33);
  assert !Rules.note10("samsung","d2x","SM-N975F",34);
  assert !Rules.note10("other","d2x","SM-N976N",34);
  count+=6;
  boolean paused30=false;
  int[] levels30={50,79,80,81,79,50,31,30,29,60,80};
  boolean[] expected30={false,false,true,true,true,true,true,false,false,false,true};
  for(int j=0;j<levels30.length;j++){
   paused30=Rules.pause(Rules.decide(30,80,levels30[j],300,false),paused30);
   assert paused30==expected30[j]; count++;
  }
  for(int m=0;m<4;m++)for(int p=0;p<=100;p++){
   String normal=p<=Rules.low[m]?"on":p>=Rules.high[m]?"off":"hold";
   assert Rules.decide(m,p,399,false).equals(normal);
   assert Rules.decide(m,p,400,false).equals("hot");
   assert Rules.decide(m,p,361,true).equals("hot");
   assert Rules.decide(m,p,360,true).equals(normal);
   assert Rules.decide(m,p,-999,true).equals("hot");
   assert Rules.decide(m,p,-999,false).equals("unknown");
   assert Rules.decide(m,-1,300,false).equals("unknown");
   count+=7;
  }
  for(int lo=1;lo<=98;lo++)for(int hi=lo+2;hi<=100;hi++){
   assert Rules.decide(lo,hi,lo,250,false).equals("on");
   assert Rules.decide(lo,hi,hi,250,false).equals("off");
   assert Rules.decide(lo,hi,lo+1,250,false).equals("hold");
   count+=3;
  }
  assert !Rules.valid(0,40)&&!Rules.valid(45,46)&&!Rules.valid(50,101);
  boolean paused=false;
  int[] levels={44,54,60,61,59,46,45,46};
  boolean[] expected={false,false,true,true,true,true,false,false};
  for(int j=0;j<levels.length;j++){
   paused=Rules.pause(Rules.decide(45,60,levels[j],275,false),paused);
   assert paused==expected[j]; count++;
  }
  assert Rules.pause("hot",false)&&!Rules.pause("unknown",true);
  count+=2;
  for(int mode=0;mode<=4;mode++)for(int cap=-1;cap<=1;cap++)
   for(boolean access:new boolean[]{true,false})for(boolean plug:new boolean[]{true,false}){
    int expectedMethod=mode!=0?mode:access?1:plug?3:cap==1?2:4;
    assert Rules.select(mode,access,plug,Rules.monitor(cap,false))==expectedMethod;count++;
   }
  for(int pct=0;pct<=100;pct++){
   assert Rules.exceeds(pct,true)==(pct>80);
   assert !Rules.exceeds(pct,false);
   assert Rules.manualHigh(Rules.SYSTEM,60,pct,true)==(pct>=60);
   assert !Rules.manualHigh(Rules.SYSTEM,80,pct,true);
   assert Rules.manualHigh(Rules.ALERT,80,pct,true)==(pct>=80);
   assert !Rules.manualHigh(Rules.PLUG,60,pct,true);
   count+=6;
  }
  assert Rules.select(0,false,false,Rules.monitor(-1,true))==Rules.SYSTEM;
  assert Rules.select(0,false,false,Rules.monitor(0,true))==Rules.ALERT;
  assert Rules.select(0,false,true,Rules.monitor(-1,true))==Rules.PLUG;
  count+=3;
  for(int other=3;other<=100;other++)for(int target=1;target<=100;target++){
   int low=Rules.slider(true,target,other);
   int high=Rules.slider(false,target,other-2);
   assert Rules.valid(low,other)&&low==(target<=other-2?target:other-2);
   assert Rules.valid(other-2,high)&&high==(target>=other?target:other);
   count+=2;
  }
  System.out.println(count+" OK");
 }
}
