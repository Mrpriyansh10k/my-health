package com.personal.myhealth;

import android.app.AlertDialog;
import android.content.SharedPreferences;
import android.graphics.*;
import android.view.*;
import android.widget.*;
import java.util.*;

/** Compact entry points; existing records and detailed screens are reused. */
final class SimpleHealth {
    final MainActivity a;
    SimpleHealth(MainActivity a){this.a=a;}
    String t(String en,String hi){return a.ui(en,hi);}
    int soft(){return a.dark?0xff19221b:0xffecf6ec;}
    void space(LinearLayout l,int height){l.addView(new View(a),new LinearLayout.LayoutParams(1,a.dp(height)));}
    void home(){
        String d=a.today();
        if(!a.p.contains("mode")){
            LinearLayout setup=a.panel();a.headline(setup,t("Set up your goals","Apne goals set karo"));
            a.button(setup,t("Start setup · 3 steps","Setup shuru · 3 steps"),()->new Wizard().first());
        }
        float w=a.decimal("weight",0),target=a.decimal("target",0);
        int enabled=0,done=0;
        for(int i=0;i<ReminderReceiver.COUNT;i++)if(ReminderReceiver.scheduledToday(a.p,i)){enabled++;if(ReminderReceiver.logged(a.p,i,d)||"done".equals(ReminderReceiver.status(a.p,i,d)))done++;}
        LinearLayout goal=a.rowOf(a.body);goal.setGravity(Gravity.CENTER_VERTICAL);
        TextView pill=a.text(a.str("mode",t("Goal not set","Goal set nahi"))+(w>0&&target>0?" · "+a.fmt(w)+" → "+a.fmt(target)+" kg":""),12,a.ink,true);
        pill.setBackground(a.shape(a.dark?0xff31503d:0xffc5e8cf,24));pill.setPadding(a.dp(12),a.dp(8),a.dp(12),a.dp(8));goal.addView(pill,new LinearLayout.LayoutParams(0,-2,1));
        TextView tasks=a.text(done+"/"+enabled+" "+t("routine","kaam"),12,a.accent,true);tasks.setPadding(a.dp(8),0,0,0);goal.addView(tasks);space(a.body,12);
        LinearLayout l=a.panel();LinearLayout r=a.rowOf(l);r.setGravity(Gravity.TOP);
        int cal=a.number("calGoal",0),water=a.number("waterGoal",2000),sleep=a.number("sleepGoal",480),pro=a.number("proGoal",0);
        int drank=a.number("water_"+d,0),slept=a.sleepRecord(d).optInt("minutes",0);
        boolean hasFood=a.meals(d).length()>0,hasWater=a.p.contains("water_"+d),hasSleep=a.sleepRecord(d).has("minutes");
        ring(r,t("Calories","Calories"),hasFood?Math.round(a.total(d,"kcal"))+" kcal":"—",cal>0?"/ "+cal+" kcal":t("No goal","Goal nahi"),a.total(d,"kcal"),cal,hasFood,a.accent,()->a.show("Food"));
        ring(r,t("Water","Paani"),hasWater?a.fmt(drank/1000.0)+" L":"—",water>0?"/ "+a.fmt(water/1000.0)+" L":t("No goal","Goal nahi"),drank,water,hasWater,a.dark?0xff83cfff:0xff00658d,()->a.show("Water"));
        ring(r,t("Sleep","Neend"),hasSleep?a.fmt(slept/60.0)+" h":"—",sleep>0?"/ "+a.fmt(sleep/60.0)+" h":t("No goal","Goal nahi"),slept,sleep,hasSleep,a.dark?0xffd3bdf5:0xff443362,()->{a.sleepDay=0;a.show("Sleep");});
        space(l,10);View rule=new View(a);rule.setBackgroundColor(a.dark?0xff404942:0xffdbe5dc);l.addView(rule,new LinearLayout.LayoutParams(-1,a.dp(1)));space(l,6);
        double protein=a.total(d,"protein");
        a.metric(l,t("Protein intake","Protein"),hasFood?a.fmt(protein)+" g"+(pro>0?" / "+pro+" g":""):t("Not logged","Record nahi"),protein,pro,a.accent);
        a.label(l,t("Logged values · Sleep is manual time in bed.","Saved records · Neend = manually logged time in bed."));
        l=a.panel();l.setBackground(a.surface(soft(),16));l.addView(a.text(t("Your next action","Aaj ka agla kaam"),12,a.accent,true));space(l,6);l.addView(a.text(next(),16,a.ink,true));
        a.button(l,t("Open today's plan","Aaj ka plan dekho"),()->a.show("Daily plan"));
        a.button(a.body,t("+ Quick add","+ Jaldi record jodo"),this::quickAdd);space(a.body,12);
        long soon=Long.MAX_VALUE;int idx=-1;long now=System.currentTimeMillis();
        for(int i=0;i<ReminderReceiver.COUNT;i++)if(ReminderReceiver.enabled(a.p,i)){long n=ReminderReceiver.next(a,i);long snooze=a.p.getLong("snooze_"+i,0);if(snooze>now&&PlanRules.validSnooze(now,snooze)&&ReminderReceiver.scheduledToday(a.p,i)&&!ReminderReceiver.suppressed(a.p,i,d))n=Math.min(n,snooze);if(n<soon){soon=n;idx=i;}}
        l=a.panel();a.label(l,t("Upcoming scheduled reminder","Agla scheduled reminder"));l.addView(a.text(idx<0?t("No active reminders","Reminder on nahi"):ReminderReceiver.title(a.p,idx)+" · "+new java.text.SimpleDateFormat("EEE, HH:mm",Locale.getDefault()).format(new Date(soon)),16,a.ink,true));a.button(l,t("Routine","Routine"),()->a.show("Daily plan"));
        LinearLayout tiles=a.rowOf(a.body);tile(tiles,t("Weight","Wazan"),w>0?a.fmt(w)+" kg":t("Not set","Set nahi"),target>0?t("Target ","Goal ")+a.fmt(target)+" kg":t("Add weight","Wazan jodo"),()->a.show("Weight"));tile(tiles,t("Routine","Routine"),done+" / "+enabled,t("Logged or marked done","Log ya done"),()->a.show("Daily plan"));space(a.body,12);
        new ConnectedHealth(a).home();
    }
    void tile(LinearLayout row,String title,String amount,String sub,Runnable action){LinearLayout l=a.column();l.setPadding(a.dp(12),a.dp(12),a.dp(12),a.dp(12));l.setBackground(a.surface(a.card,16));LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,-2,1);lp.setMargins(a.dp(3),0,a.dp(3),0);row.addView(l,lp);l.addView(a.text(title,12,a.muted,false));space(l,6);l.addView(a.text(amount,20,a.ink,true));space(l,4);l.addView(a.text(sub,12,a.muted,false));l.setMinimumHeight(a.dp(96));l.setFocusable(true);l.setOnClickListener(v->action.run());}
    String next(){String n=a.nextAction();if(!a.p.getBoolean("simple_hinglish",false))return n;
        if(n.startsWith("Set your"))return "Pehle apne goals set karo.";
        if(n.startsWith("Quiet"))return "Ab aaram ka samay hai. Missed goals ko aaj raat zabardasti poora mat karo.";
        if(n.startsWith("Check the"))return "Meal kha liya hai to log karo, warna agla normal meal plan karo.";
        if(n.startsWith("Log your"))return "Khana khane ke baad record karo. Missing log ka matlab missed meal nahi.";
        if(n.startsWith("Review hydration"))return "Pyaas lage to normal paani piyo aur actual quantity record karo.";
        if(n.startsWith("Record your"))return "Kal raat ki neend yaad ho to record karo.";
        return "Apna normal routine follow karo aur records check karo.";
    }
    void ring(LinearLayout row,String label,String amount,String target,double value,double goal,boolean logged,int color,Runnable open){
        LinearLayout col=a.column();col.setGravity(Gravity.CENTER);LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,-2,1);lp.setMargins(a.dp(2),0,a.dp(2),0);row.addView(col,lp);
        final double f=a.fraction(value,goal);
        View ring=new View(a){final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);@Override protected void onDraw(Canvas c){float x=getWidth()/2f,y=getHeight()/2f,r=Math.min(x,y)-a.dp(6);if(r<=0)return;p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(a.dp(6));p.setStrokeCap(Paint.Cap.ROUND);p.setColor(a.dark?0xff404942:0xffdbe5dc);c.drawCircle(x,y,r,p);p.setColor(color);if(logged&&goal>0)c.drawArc(new RectF(x-r,y-r,x+r,y+r),-90,(float)(360*f),false,p);p.setStyle(Paint.Style.FILL);p.setTextAlign(Paint.Align.CENTER);p.setTextSize(a.dp(15));c.drawText(logged&&goal>0?Math.round(value/goal*100)+"%":"—",x,y-(p.ascent()+p.descent())/2,p);}};
        col.setContentDescription(label+", "+amount+" "+target+(logged&&goal>0?", "+Math.round(value/goal*100)+"% of target":""));
        ring.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);col.addView(ring,new LinearLayout.LayoutParams(-1,a.dp(68)));
        for(TextView v:new TextView[]{a.text(label,12,a.muted,false),a.text(amount,14,a.ink,true),a.text(target,12,a.muted,false)}){v.setGravity(Gravity.CENTER);col.addView(v);}
        col.setMinimumHeight(a.dp(48));col.setFocusable(true);col.setOnClickListener(x->open.run());
    }
    void quickAdd(){new StitchScreens(a).quickAdd();}
    void progress(){LinearLayout l=a.panel();a.headline(l,t("Last 7 completed days","Pichhle 7 poore din"));int food=0,water=0,sleep=0;double kcal=0,ml=0,mins=0;for(int i=1;i<=7;i++){String d=a.day(-i);if(a.meals(d).length()>0){food++;kcal+=a.total(d,"kcal");}if(a.p.contains("water_"+d)){water++;ml+=a.number("water_"+d,0);}if(a.sleepRecord(d).has("minutes")){sleep++;mins+=a.sleepRecord(d).optInt("minutes");}}
        a.line(l,t("Food: ","Khana: ")+(food==0?t("No logs","Record nahi"):Math.round(kcal/food)+" kcal/day · "+food+"/7 days"));a.line(l,t("Water: ","Paani: ")+(water==0?t("No logs","Record nahi"):a.fmt(ml/water/1000)+" L/day · "+water+"/7 days"));a.line(l,t("Time in bed: ","Neend ka samay: ")+(sleep==0?t("No logs","Record nahi"):a.fmt(mins/sleep/60)+" h/day · "+sleep+"/7 days"));a.label(l,t("Averages use recorded days only. Incomplete food logs may undercount intake.","Average sirf recorded din ka hai. Adhure food logs intake kam dikha sakte hain."));
        a.line(l,Math.min(food,Math.min(water,sleep))<3?t("Next week: aim for consistent logging, not catch-up targets.","Agla hafta: regular log karo, missed goal zabardasti cover nahi."):t("Review your weekly records before changing goals.","Goal badalne se pehle weekly records dekho."));
        a.button(l,t("Progress graphs","Progress graph"),()->a.show("Trends"));a.button(l,t("Health Connect · steps, sleep, weight","Health Connect · steps, neend, wazan"),()->a.show("Health Connect"));
        if(a.decimal("weight",0)<=0)a.button(l,t("+ Log first weight","+ Pehla wazan daalo"),()->a.show("Weight"));
        l=a.panel();a.headline(l,t("Explore","Aur dekho"));a.quickPair(l,t("Weekly review","Haftay ka review"),()->a.show("Health review"),t("Your habits","Aapki aadatein"),()->a.show("Patterns"));a.quickPair(l,t("Try a habit","Try karke dekho"),()->a.show("Experiments"),t("Timeline","Din ka record"),()->{a.timelineDay=0;a.show("Timeline");});a.quickPair(l,t("Daily check-in","Daily check-in"),()->a.show("Check-in"),t("Health coach","Health coach"),()->a.show("Coach"));a.button(l,t("Detailed reports","Detailed reports"),()->a.show("Detailed progress"));
    }
    void settings(){LinearLayout l=a.panel();a.headline(l,t("Quick settings","Jaldi settings"));a.button(l,t("Text size","Text size"),()->new AlertDialog.Builder(a).setTitle(t("Text size","Text size")).setSingleChoiceItems(new String[]{"Standard","Larger","Extra large"},Math.max(0,Math.min(2,a.number("font_level",0))),(d,i)->{a.p.edit().putInt("font_level",i).apply();d.dismiss();a.show("Profile");}).setNegativeButton("Cancel",null).show());a.button(l,t("Goal setup · 3 steps","Goal setup · 3 steps"),()->new Wizard().first());a.button(l,"Health Connect",()->a.show("Health Connect"));Switch connected=new Switch(a);connected.setText(t("Connected data on compact home","Simple home par phone ka health data"));connected.setTextColor(a.ink);connected.setMinHeight(a.dp(48));connected.setChecked(a.p.getBoolean("connected_home",false));l.addView(connected);connected.setOnCheckedChangeListener((v,on)->a.p.edit().putBoolean("connected_home",on).apply());Switch lang=new Switch(a);lang.setText("Hinglish · main screens and basic forms");lang.setTextColor(a.ink);lang.setMinHeight(a.dp(48));lang.setChecked(a.p.getBoolean("simple_hinglish",false));l.addView(lang);lang.setOnCheckedChangeListener((v,on)->{a.p.edit().putBoolean("simple_hinglish",on).apply();a.show("Profile");});Switch simple=new Switch(a);simple.setText(t("Compact home","Simple home"));simple.setTextColor(a.ink);simple.setMinHeight(a.dp(48));simple.setChecked(a.p.getBoolean("simple_home",true));l.addView(simple);simple.setOnCheckedChangeListener((v,on)->a.p.edit().putBoolean("simple_home",on).apply());a.label(l,t("Some advanced forms remain in English. Classic home keeps all existing customization.","Kuch advanced forms English mein hain. Classic home mein purani customization milti hai."));}
    final class Wizard{
        int age=a.number("age",0),sex=a.number("nut_sex",0),activity=a.number("nut_activity",2);float height=a.decimal("height",0),weight=a.decimal("weight",0),target=a.decimal("target",0);String mode=a.str("mode","Weight Gain");
        LinearLayout form(){LinearLayout f=a.column();f.setPadding(a.dp(20),a.dp(4),a.dp(20),a.dp(12));return f;}
        void dialog(String title,LinearLayout f,Runnable back,String positive,Runnable next){ScrollView sc=new ScrollView(a);sc.addView(f);AlertDialog.Builder b=new AlertDialog.Builder(a).setTitle(title).setView(sc).setNegativeButton("Cancel",null).setPositiveButton(positive,null);if(back!=null)b.setNeutralButton("Back",(x,y)->back.run());AlertDialog d=b.create();d.setOnShowListener(x->d.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v->{try{next.run();d.dismiss();}catch(IllegalArgumentException ex){a.toast("Check the entered values");}}));d.show();}
        String val(float n){return n>0?a.fmt(n):"";}
        void first(){LinearLayout f=form();EditText ag=a.input(f,"Age (years)",age>0?""+age:"",2),h=a.input(f,"Height (cm)",val(height),8194),w=a.input(f,"Current weight (kg)",val(weight),8194);dialog("1/3 · "+t("Your profile","Aapki profile"),f,null,"Next",()->{double av=a.value(ag,18,120);if(av!=Math.rint(av))throw new IllegalArgumentException();age=(int)av;height=(float)a.value(h,80,250);weight=(float)a.value(w,10,500);second();});}
        void second(){LinearLayout f=form();String[] modes={"Weight Gain","Weight Loss","Maintenance"};Spinner m=a.spin(f,"Goal",modes,Math.max(0,Arrays.asList(modes).indexOf(mode)));EditText tw=a.input(f,"Target weight (kg)",val(target>0?target:weight),8194);Spinner sx=a.spin(f,"Energy equation coefficient",new String[]{"Not selected","Male (+5)","Female (-161)"},Math.max(0,Math.min(2,sex)));Spinner ac=a.spin(f,"Activity",new String[]{"Low","Light","Moderate","High"},Math.max(0,Math.min(3,activity)));dialog("2/3 · "+t("Your goal","Aapka goal"),f,this::first,"Next",()->{mode=m.getSelectedItem().toString();target=(float)a.value(tw,10,500);sex=sx.getSelectedItemPosition();activity=ac.getSelectedItemPosition();double bmi=target/Math.pow(height/100.0,2);if((mode.equals("Weight Gain")&&target<weight)||(mode.equals("Weight Loss")&&target>weight)||bmi<18.5||bmi>=30){a.toast("Review target and mode; automatic setup supports usual adult target BMI only");throw new IllegalArgumentException();}third();});}
        void third(){LinearLayout f=form();NutritionEngine.Estimate e=NutritionEngine.estimate(age,height,weight,target,sex,activity,mode);int c=a.number("calGoal",0),p=a.number("proGoal",0);if(e!=null&&e.canApply){c=(int)Math.round((e.low+e.high)/20)*10;p=(int)Math.round(e.protein);a.label(f,"Estimated calorie range: "+Math.round(e.low)+"–"+Math.round(e.high)+" kcal/day. Review before saving.");}else a.label(f,"Automatic calorie target unavailable for this profile/goal. Existing or manual values only; review with a qualified clinician if needed.");EditText cal=a.input(f,"Calories (0 = unset)",""+c,2),pro=a.input(f,"Protein grams (0 = unset)",""+p,2),water=a.input(f,"Water ml (editable)",""+a.number("waterGoal",2000),2);a.label(f,"Water is an editable existing/default goal, not a personalized medical calculation. Adjust to thirst, activity and any clinical advice. No forced catch-up.");dialog("3/3 · "+t("Review targets","Goals check karo"),f,this::second,"Save goals",()->{int cv=(int)a.value(cal,0,10000),pv=(int)a.value(pro,0,1000),wv=(int)a.value(water,1,10000);SharedPreferences.Editor ed=a.p.edit().putInt("age",age).putFloat("height",height).putFloat("weight",weight).putFloat("target",target).putString("mode",mode).putInt("nut_sex",sex).putInt("nut_activity",activity).putInt("calGoal",cv).putInt("proGoal",pv).putInt("waterGoal",wv);if(!ed.commit())throw new IllegalArgumentException();ReminderReceiver.all(a);a.show("Home");});}
    }
}
