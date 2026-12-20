package com.personal.myhealth;

import android.app.AlertDialog;
import android.widget.*;
import org.json.*;
import java.util.*;

final class TextMealScreen {
    final MainActivity a;TextMealScreen(MainActivity a){this.a=a;}
    String t(String en,String hi){return a.ui(en,hi);}
    void show(){LinearLayout l=a.panel();a.headline(l,t("Type your meal","Apna meal likho"));a.label(l,t("Use + or comma between foods. Specify grams for prepared dal, sabji and cooked rice, ml for milk, and counts for roti or boiled eggs. Unknown portions are not guessed.","Food ke beech + ya comma lagao. Dal, sabzi, pake chawal gram mein, doodh ml mein, roti aur ubale ande ki sankhya likho. Portion guess nahi hoga."));
        EditText input=a.input(l,t("Meal description","Kya khaya?"),"",131073);input.setHint("2 roti + 150 g dal + 100 g sabzi");Spinner meal=a.spin(l,t("Meal type","Meal ka type"),new String[]{"Breakfast","Lunch","Snack","Dinner"},0);
        TextView voiceStatus=a.text("Optional on-device voice · English (India); correct transcript before review.",12,a.muted,false);l.addView(voiceStatus);a.quickPair(l,"Speak meal",()->{a.stopVoice();a.voice=new LocalVoice(a,input,voiceStatus);a.voice.request();},"Cancel voice",()->{a.stopVoice();voiceStatus.setText("Voice stopped. Type or edit the meal.");});
        a.button(l,t("Review estimate","Estimate check karo"),()->{
            try{List<TextMeal.Part> parts=TextMeal.parse(input.getText().toString());double[] total=new double[5];StringBuilder preview=new StringBuilder();for(TextMeal.Part p:parts){preview.append(p.food.name).append(" × ").append(a.fmt(p.servings)).append("\n").append(p.food.unit).append(" · ").append(a.fmt(p.totals[0])).append(" kcal\n\n");for(int i=0;i<5;i++)total[i]+=p.totals[i];}for(int i=0;i<5;i++)preview.append(NutritionEngine.LABELS[i]).append(": ").append(a.fmt(total[i])).append("\n");preview.append("\n").append(t("Rough food estimates; actual recipe and portions vary. Cost is not recorded. Save only if these match your meal.","Rough estimate hai; recipe aur portion se badlega. Cost record nahi hoga. Sahi lage tabhi save karo."));String type=meal.getSelectedItem().toString(), date=a.today();new AlertDialog.Builder(a).setTitle(t("Confirm meal","Meal confirm karo")).setMessage(preview.toString()).setNegativeButton(t("Edit text","Text badlo"),null).setPositiveButton(t("Save meal","Meal save karo"),(d,w)->save(parts,type,date)).show();}
            catch(IllegalArgumentException e){new AlertDialog.Builder(a).setTitle(t("Check food text","Food text check karo")).setMessage(e.getMessage()).setPositiveButton("OK",null).show();}
        });a.button(l,t("Manual food entry","Manual food entry"),()->a.show("Food entry"));
    }
    void save(List<TextMeal.Part> parts,String type,String date){try{
        if(!date.equals(a.today())||(a.lockEnabled()&&!a.unlocked))throw new IllegalStateException();
        String key="food_"+date;JSONArray arr=new JSONArray(a.str(key,"[]"));long time=System.currentTimeMillis();
        for(TextMeal.Part p:parts){JSONObject o=new JSONObject();o.put("name",p.food.name);o.put("food",p.food.name);o.put("unit",p.food.unit);o.put("meal",type);o.put("qty",p.servings);o.put("source","offline text estimate");o.put("timestamp",time);for(int i=0;i<5;i++)o.put(NutritionEngine.KEYS[i],p.totals[i]);arr.put(o);}
        if(!a.p.edit().putString(key,arr.toString()).commit())throw new IllegalStateException();ReminderReceiver.refreshMeals(a);a.toast(t("Meal saved","Meal save ho gaya"));a.show("Food");
    }catch(Exception e){a.toast(t("Meal not saved. Review and try again.","Meal save nahi hua. Check karke dobara try karo."));}}
}
