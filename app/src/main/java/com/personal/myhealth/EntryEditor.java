package com.personal.myhealth;

import android.app.AlertDialog;
import android.widget.*;
import org.json.*;
import java.util.Arrays;

/** Correct individual entries without replacing unrelated records or inventing timestamps. */
final class EntryEditor {
    final MainActivity a;
    EntryEditor(MainActivity a){this.a=a;}
    void list(String prefix,String date,String title){
        LinearLayout l=a.panel();a.headline(l,title);JSONArray entries=a.records(prefix,date);
        if(entries.length()==0){a.label(l,"No individual entries recorded for this date.");return;}
        for(int i=0;i<entries.length();i++){
            JSONObject item=entries.optJSONObject(i);if(item==null)continue;final int index=i;
            String name=item.optString(prefix.equals("food_")?"food":"name","Entry");
            a.line(l,name);
            if(prefix.equals("food_"))a.label(l,item.optString("meal")+" · "+a.fmt(item.optDouble("kcal",0))+" kcal · "+a.fmt(item.optDouble("protein",0))+" g protein");
            else if(prefix.equals("workout_"))a.label(l,item.optInt("sets")+" sets · "+item.optInt("reps")+" reps/set · "+item.optDouble("km",0)+" km · "+item.optInt("minutes")+" min");
            else a.label(l,item.optString("intensity")+(item.optString("notes").isEmpty()?"":" · "+item.optString("notes")));
            a.quickPair(l,"Edit #"+(i+1),()->edit(prefix,date,index),"Delete #"+(i+1),()->delete(prefix,date,index));
        }
    }
    String raw(String key){return a.str(key,"[]");}
    void delete(String prefix,String date,int index){String key=prefix+date,snapshot=raw(key);try{JSONArray entries=new JSONArray(snapshot);entries.getJSONObject(index);new AlertDialog.Builder(a).setTitle("Delete this entry?").setMessage("Only the selected entry for "+date+" will be removed.").setNegativeButton("Cancel",null).setPositiveButton("Delete",(d,w)->{entries.remove(index);save(key,snapshot,entries);}).show();}catch(Exception e){a.toast("Entry not available");}}
    void edit(String prefix,String date,int index){String key=prefix+date,snapshot=raw(key);try{
        JSONArray entries=new JSONArray(snapshot);JSONObject original=entries.getJSONObject(index),item=new JSONObject(original.toString());
        LinearLayout form=a.column();form.setPadding(a.dp(20),a.dp(4),a.dp(20),a.dp(12));ScrollView scroll=new ScrollView(a);scroll.addView(form);
        a.label(form,date+" · Existing entry time is preserved. Changes are saved only on confirmation.");
        String nameKey=prefix.equals("food_")?"food":"name";EditText name=a.input(form,"Name",item.optString(nameKey),1);
        final SaveAction action;
        if(prefix.equals("food_")){
            String[] meals={"Breakfast","Lunch","Snack","Dinner"};int m=Arrays.asList(meals).indexOf(item.optString("meal"));Spinner meal=a.spin(form,"Meal",meals,Math.max(0,m));
            EditText unit=a.input(form,"Serving description",item.optString("unit","Legacy serving"),1),qty=a.input(form,"Number of servings",field(item,"qty"),8194);
            a.label(form,"Enter TOTAL nutrition for all servings. Changing quantity does not automatically rescale these totals. Blank optional values remain unknown.");
            String[] fields={"kcal","protein","carbs","fat","fiber","extraCost","calciumMg","ironMg","sodiumMg","potassiumMg"},labels={"Total calories (kcal)","Total protein (g)","Total carbs (g, optional)","Total fat (g, optional)","Total fiber (g, optional)","Extra cost (₹, optional)","Calcium mg (known label/recipe total)","Iron mg (known label/recipe total)","Sodium mg (known label/recipe total)","Potassium mg (known label/recipe total)"};double[] max={100000,7500,25000,25000,25000,100000,100000,100000,100000,100000};EditText[] inputs=new EditText[fields.length];for(int i=0;i<fields.length;i++)inputs[i]=a.input(form,labels[i],field(item,fields[i]),8194);
            action=()->{String n=text(name,100),u=text(unit,100);item.put("food",n);item.put("name",n);item.put("unit",u);item.put("meal",meal.getSelectedItem().toString());item.put("qty",a.value(qty,.01,50));for(int i=0;i<fields.length;i++){if(i>=2&&inputs[i].getText().toString().trim().isEmpty())item.remove(fields[i]);else item.put(fields[i],a.value(inputs[i],0,max[i]));}item.put("source","manually corrected estimate");};
        }else if(prefix.equals("workout_")){
            EditText sets=a.input(form,"Sets",field(item,"sets"),2),reps=a.input(form,"Reps per set",field(item,"reps"),2),km=a.input(form,"Distance km",field(item,"km"),8194),minutes=a.input(form,"Minutes",field(item,"minutes"),2);Spinner group=a.spin(form,"Main muscle group / activity type",MassRules.GROUPS,Math.max(0,Arrays.asList(MassRules.GROUPS).indexOf(item.optString("group"))));
            action=()->{int st=whole(sets,100),rp=whole(reps,10000),mn=whole(minutes,1440);double distance=km.length()==0?0:a.value(km,0,1000);if(st==0&&rp==0&&mn==0&&distance==0)throw new IllegalArgumentException();item.put("name",text(name,100));item.put("sets",st);item.put("reps",rp);item.put("km",distance);item.put("minutes",mn);if(group.getSelectedItemPosition()==0)item.remove("group");else item.put("group",group.getSelectedItem().toString());};
        }else{
            String[] levels={"Mild","Moderate","Severe"};Spinner intensity=a.spin(form,"Intensity",levels,Math.max(0,Arrays.asList(levels).indexOf(item.optString("intensity"))));EditText duration=a.input(form,"Duration minutes (optional)",field(item,"durationMinutes"),2),notes=a.input(form,"Notes",item.optString("notes"),131073);
            action=()->{String n=notes.getText().toString().trim();if(n.length()>1000)throw new IllegalArgumentException();item.put("name",text(name,100));item.put("intensity",intensity.getSelectedItem().toString());if(duration.length()==0)item.remove("durationMinutes");else{double v=a.value(duration,1,525600);if(v!=Math.rint(v))throw new IllegalArgumentException();item.put("durationMinutes",(int)v);}item.put("notes",n);};
        }
        AlertDialog dialog=new AlertDialog.Builder(a).setTitle("Correct entry").setView(scroll).setNegativeButton("Cancel",null).setPositiveButton("Save",null).create();
        dialog.setOnShowListener(d->dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v->{try{action.run();entries.put(index,item);if(save(key,snapshot,entries))dialog.dismiss();}catch(Exception e){a.toast("Check entry values. Nothing saved.");}}));dialog.show();
    }catch(Exception e){a.toast("Entry not available");}}
    interface SaveAction{void run()throws Exception;}
    String field(JSONObject o,String key){return o.has(key)&&!o.isNull(key)?o.optString(key,""):"";}
    String text(EditText e,int max){String s=e.getText().toString().trim();if(s.isEmpty()||s.length()>max)throw new IllegalArgumentException();return s;}
    int whole(EditText e,int max){if(e.length()==0)return 0;double v=a.value(e,0,max);if(v!=Math.rint(v))throw new IllegalArgumentException();return (int)v;}
    boolean save(String key,String snapshot,JSONArray entries){if(!raw(key).equals(snapshot)){a.toast("Records changed. Reopen and try again.");return false;}if(!a.p.edit().putString(key,entries.toString()).commit()){a.toast("Save failed");return false;}ReminderReceiver.all(a);a.toast("Record updated");a.show(a.page);return true;}
}
