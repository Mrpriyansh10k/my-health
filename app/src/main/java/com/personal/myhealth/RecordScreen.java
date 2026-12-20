package com.personal.myhealth;

import android.app.AlertDialog;
import android.app.DatePickerDialog;
import android.content.SharedPreferences;
import android.widget.*;
import org.json.JSONObject;
import java.time.LocalDate;
import java.util.Calendar;

/** Date-specific correction: missing values are never silently converted into zero. */
final class RecordScreen {
    final MainActivity a;
    RecordScreen(MainActivity a){this.a=a;}
    String date(){return a.correctionDate.isEmpty()?a.today():a.correctionDate;}
    void show(){String d=date();LinearLayout l=a.panel();a.headline(l,"Review or correct records");a.button(l,"Date: "+d,()->{LocalDate old=LocalDate.parse(d);DatePickerDialog picker=new DatePickerDialog(a,(v,y,m,day)->{a.correctionDate=LocalDate.of(y,m+1,day).toString();a.show("Records");},old.getYear(),old.getMonthValue()-1,old.getDayOfMonth());picker.getDatePicker().setMaxDate(System.currentTimeMillis());picker.show();});
        String wk="water_"+d,kg="weight_"+d;EditText water=a.input(l,"Recorded daily water (ml)",a.p.contains(wk)?""+a.number(wk,0):"",2);a.quickPair(l,"Save water total",()->{try{double x=a.value(water,0,30000);if(x!=Math.rint(x))throw new IllegalArgumentException();save(a.p.edit().putInt(wk,(int)x));}catch(Exception e){a.toast("Enter whole ml, 0–30000");}},"Remove water log",()->remove(wk,"water total"));
        EditText weight=a.input(l,"Recorded weight (kg)",a.p.contains(kg)?a.fmt(a.decimal(kg,0)):"",8194);a.quickPair(l,"Save weight record",()->{try{save(a.p.edit().putFloat(kg,(float)a.value(weight,10,500)));}catch(Exception e){a.toast("Enter valid weight");}},"Remove weight log",()->remove(kg,"weight record"));a.label(l,"Historical weight corrections do not change your current profile weight. Update it separately in You if appropriate.");
        a.button(l,"Open sleep records",()->{long offset=java.time.temporal.ChronoUnit.DAYS.between(LocalDate.parse(a.today()),LocalDate.parse(d));if(offset < -365){a.toast("Sleep screen supports the last 365 days");return;}a.sleepDay=(int)offset;a.show("Sleep entry");});
        a.button(l,"Open workout records",()->{long offset=java.time.temporal.ChronoUnit.DAYS.between(LocalDate.parse(a.today()),LocalDate.parse(d));if(offset < -365){a.toast("Workout screen supports the last 365 days");return;}a.activityDay=(int)offset;a.show("Workout entry");});
        EntryEditor editor=new EntryEditor(a);editor.list("food_",d,"Food entries");editor.list("workout_",d,"Workout entries");editor.list("journal_",d,"Symptom entries");measurements(d);
    }
    void measurements(String d){LinearLayout l=a.panel();a.headline(l,"Body measurements · cm");a.label(l,"Optional manual measurements. Use consistent technique; not an estimate of body fat.");String key="measure_"+d;JSONObject old;try{old=new JSONObject(a.str(key,"{}"));}catch(Exception e){old=new JSONObject();}String[] keys={"waist","chest","hip","arm"},labels={"Waist","Chest","Hip","Upper arm"};EditText[] fields=new EditText[4];for(int i=0;i<4;i++)fields[i]=a.input(l,labels[i],old.has(keys[i])?a.fmt(old.optDouble(keys[i])):"",8194);a.button(l,"Save measurements",()->{try{JSONObject m=new JSONObject();for(int i=0;i<4;i++)if(fields[i].length()>0)m.put(keys[i],a.value(fields[i],5,300));if(m.length()==0){a.toast("Enter at least one measurement");return;}save(a.p.edit().putString(key,m.toString()));}catch(Exception e){a.toast("Check measurements in cm");}});if(a.p.contains(key))a.button(l,"Remove measurements for date",()->remove(key,"measurements"));
        int count=0;for(int i=0;i<90&&count<7;i++){String day=a.day(-i);if(!a.p.contains("measure_"+day))continue;try{JSONObject m=new JSONObject(a.str("measure_"+day,"{}"));StringBuilder b=new StringBuilder(day);for(int j=0;j<4;j++)if(m.has(keys[j]))b.append(" · ").append(labels[j]).append(' ').append(a.fmt(m.getDouble(keys[j])));a.line(l,b.toString());count++;}catch(Exception ignored){}}}
    void save(SharedPreferences.Editor e){if(e.commit()){ReminderReceiver.all(a);a.toast("Record updated");a.show("Records");}else a.toast("Save failed");}
    void remove(String key,String label){if(!a.p.contains(key)){a.toast("No saved record");return;}new AlertDialog.Builder(a).setMessage("Delete "+label+" for "+date()+"? This removes the recorded value, not the entire day.").setNegativeButton("Cancel",null).setPositiveButton("Delete",(d,w)->save(a.p.edit().remove(key))).show();}
}
