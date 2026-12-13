package cz.baterie.straz.note10;

import android.app.*;
import android.content.*;
import android.database.*;
import android.database.sqlite.*;
import android.graphics.*;
import android.view.*;
import android.widget.*;
import java.util.*;

final class History {
 static final long DAY=86400000L;
 static SQLiteDatabase open(Context c){
  SQLiteDatabase db=c.createDeviceProtectedStorageContext().openOrCreateDatabase("readings.db",0,null);
  db.execSQL("CREATE TABLE IF NOT EXISTS samples(ts INTEGER PRIMARY KEY,p INTEGER,t INTEGER,ma INTEGER,mv INTEGER,state TEXT)");
  return db;
 }
 static void record(Context c,Check.Reading r,String action,boolean error){
  long now=System.currentTimeMillis();
  String state=(error?"Chyba":action.equals("hot")?"Teplota":r.charging?"Nabíjí":r.power?"Připojeno":"Baterie");
  try(SQLiteDatabase db=open(c)){
   db.execSQL("DELETE FROM samples WHERE ts<? OR ts>?",new Object[]{now-30*DAY,now});
   try(Cursor last=db.rawQuery("SELECT ts,state,p FROM samples ORDER BY ts DESC LIMIT 1",null)){
    if(last.moveToFirst()&&now-last.getLong(0)<300000&&state.equals(last.getString(1))&&r.p==last.getInt(2))return;
   }
   db.execSQL("INSERT OR REPLACE INTO samples VALUES(?,?,?,?,?,?)",new Object[]{now,r.p,r.t,r.ma,r.mv,state});
  }catch(SQLiteException ignored){/* Keep charging control independent of storage availability. */}
 }
 static String current(int ma,int mv){
  return ma==Integer.MIN_VALUE?"—":ma+" mA"+(mv>0?String.format(Locale.getDefault()," · %+.2f W",ma*mv/1e6):"");
 }
 static void show(Main m){
  LinearLayout body=new LinearLayout(m);body.setOrientation(1);
  RadioGroup range=new RadioGroup(m);range.setOrientation(0);
  for(int j=0;j<3;j++){
   RadioButton v=new RadioButton(m);v.setId(500+j);v.setText(new String[]{"24 h","7 dní","30 dní"}[j]);range.addView(v);
  }
  body.addView(range);
  LinearLayout rows=new LinearLayout(m);rows.setOrientation(1);
  ScrollView scroll=new ScrollView(m);scroll.addView(rows);body.addView(scroll);
  range.setOnCheckedChangeListener((g,id)->{
   long end=System.currentTimeMillis(),start=end-DAY*new int[]{1,7,30}[id-500];
   rows.removeAllViews();
   ArrayList<float[]> points=new ArrayList<>();
   StringBuilder b=new StringBuilder();
   try(SQLiteDatabase db=open(m);Cursor q=db.rawQuery("SELECT * FROM samples WHERE ts>=? ORDER BY ts DESC",new String[]{""+start})){
    while(q.moveToNext()){
     int p=q.getInt(1),t=q.getInt(2),ma=q.getInt(3),mv=q.getInt(4);
     long time=q.getLong(0);
     if(p>=0)points.add(new float[]{(time-start)/(float)(end-start),p});
     if(q.getPosition()<150)b.append(android.text.format.DateFormat.format("dd.MM. HH:mm",time)).append("   ").append(q.getString(5))
       .append("\n").append(p<0?"—":p+" %").append(" · ").append(t==-999?"—":String.format("%.1f °C",t/10f))
       .append("\n").append(current(ma,mv)).append("\n\n");
    }
   }catch(SQLiteException e){b.append("Historii nelze načíst.");}
   View graph=new View(m){
    protected void onDraw(Canvas c){
     Paint pen=new Paint(Paint.ANTI_ALIAS_FLAG);pen.setStrokeWidth(m.dp(2));float w=getWidth()-20,h=getHeight()-24;
     pen.setColor(0x40779898);for(int i=0;i<5;i++)c.drawLine(10,12+h*i/4,10+w,12+h*i/4,pen);
     pen.setColor(m.dark?0xff72e8be:m.green);float x=-1,y=0;
     for(float[] v:points){
      float a=10+w*v[0],z=12+h*(1-v[1]/100);
      if(x>=0)c.drawLine(x,y,a,z,pen);c.drawCircle(a,z,m.dp(2),pen);x=a;y=z;
     }
    }
   };
   rows.addView(graph,-1,m.dp(145));
   TextView t=new TextView(m);t.setPadding(24,8,24,16);t.setTextSize(15);
   t.setText("Nabití 0–100 % • čas zleva doprava\nProud a výkon baterie • + příjem, − odběr\nPosledních 150 měření v období\n\n"+(b.length()==0?"Čekám na první kontrolu.":b.toString()));
   rows.addView(t);
  });
  range.check(500);
  new AlertDialog.Builder(m).setTitle("Historie baterie").setView(body).setPositiveButton("Zavřít",null).show();
 }
}
