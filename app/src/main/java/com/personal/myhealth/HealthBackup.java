package com.personal.myhealth;

import android.content.SharedPreferences;
import org.json.*;
import java.util.*;

/** Versioned, typed local snapshot. Restore adds missing keys only; never clears or overwrites. */
final class HealthBackup {
    static final String FORMAT="myhealth-backup-v1";
    static final int LIMIT=4*1024*1024;
    static String kind(String k) {
        if(k.matches("(water|weight|food|workout|sleep|rest|journal)_\\d{4}-\\d{2}-\\d{2}")) {
            if(k.startsWith("water_"))return "int";
            if(k.startsWith("weight_"))return "float";
            if(k.startsWith("rest_"))return "boolean";
            return "string";
        }
        if(k.matches("on[0-7]")||k.equals("adaptive")||k.equals("simple_home")||k.equals("connected_home")||k.equals("simple_hinglish")||k.equals("dark")||k.equals("private_screen")||k.matches("dash_(coach|weight|recovery|reminders)"))return "boolean";
        if(k.matches("time[0-7]")||Arrays.asList("age","waterGoal","calGoal","proGoal","wake","bed","interval","sleepGoal","nut_sex","nut_activity","nut_budget","font_level").contains(k))return "int";
        if(Arrays.asList("weight","target","height").contains(k))return "float";
        if(k.matches("plan_[0-7]_\\d{4}-\\d{2}-\\d{2}"))return "string";
        if(k.matches("measure_\\d{4}-\\d{2}-\\d{2}")&&AnalyticsRules.validDate(k.substring(8)))return "string";
        if(k.matches("(checkin|exp)_\\d{4}-\\d{2}-\\d{2}")&&AnalyticsRules.validDate(k.substring(k.indexOf('_')+1)))return "string";
        if(k.matches("expday_\\d{4}-\\d{2}-\\d{2}_\\d{4}-\\d{2}-\\d{2}")&&AnalyticsRules.validDate(k.substring(7,17))&&AnalyticsRules.validDate(k.substring(18))&&AnalyticsRules.within(java.time.LocalDate.parse(k.substring(7,17)),14,java.time.LocalDate.parse(k.substring(18))))return "string";
        if(Arrays.asList("mode","notes","nut_favorites","nut_inventory").contains(k))return "string";
        return "";
    }
    static String exportData(SharedPreferences p) throws JSONException {
        JSONObject root=new JSONObject(), entries=new JSONObject();
        for(Map.Entry<String,?> e:p.getAll().entrySet()){
            String k=e.getKey(), type=kind(k); if(type.isEmpty())continue;
            JSONObject field=new JSONObject(); field.put("type",type); field.put("value",e.getValue()); entries.put(k,field);
        }
        root.put("format",FORMAT);root.put("entries",entries);return root.toString(2);
    }
    static Map<String,Object> parse(String text) throws JSONException {
        JSONObject root=new JSONObject(text);if(!FORMAT.equals(root.optString("format")))throw new JSONException("Unsupported backup format");
        JSONObject entries=root.getJSONObject("entries"); if(entries.length()>40000)throw new JSONException("Too many entries");
        Map<String,Object> out=new LinkedHashMap<>();Iterator<String> it=entries.keys();
        while(it.hasNext()){
            String k=it.next(), type=kind(k);if(type.isEmpty())throw new JSONException("Unknown backup field");
            JSONObject e=entries.getJSONObject(k);if(!type.equals(e.getString("type")))throw new JSONException("Invalid field type");Object v=e.get("value");
            switch(type){
                case "boolean":if(!(v instanceof Boolean))throw new JSONException("Invalid boolean");break;
                case "int":{if(!(v instanceof Number))throw new JSONException("Invalid integer");double x=((Number)v).doubleValue();int lo=0,hi=30000;
                    if(k.matches("time[0-7]")||k.equals("wake")||k.equals("bed"))hi=1439;
                    else if(k.equals("interval")){lo=15;hi=720;}
                    else if(k.equals("waterGoal")){lo=1;hi=10000;}
                    else if(k.equals("age")){lo=18;hi=120;}
                    else if(k.equals("calGoal"))hi=10000;else if(k.equals("proGoal"))hi=1000;
                    else if(k.equals("sleepGoal")){lo=60;hi=960;}else if(k.equals("nut_sex"))hi=2;else if(k.equals("nut_activity"))hi=3;else if(k.equals("nut_budget"))hi=100000;else if(k.equals("font_level"))hi=2;
                    if(!Double.isFinite(x)||x!=Math.rint(x)||x<lo||x>hi)throw new JSONException("Invalid integer range");v=(int)x;break;}
                case "float":{if(!(v instanceof Number))throw new JSONException("Invalid number");double x=((Number)v).doubleValue();if(!Double.isFinite(x)||x<(k.equals("height")?80:10)||x>(k.equals("height")?250:500))throw new JSONException("Invalid measurement");v=(float)x;break;}
                case "string":{if(!(v instanceof String))throw new JSONException("Invalid text");String s=(String)v;
                    if(k.startsWith("food_")||k.startsWith("workout_")||k.startsWith("journal_")){JSONArray a=new JSONArray(s);for(int i=0;i<a.length();i++){JSONObject item=a.getJSONObject(i);if(k.startsWith("food_")){double cal=item.getDouble("kcal"),pro=item.getDouble("protein");if(!Double.isFinite(cal)||!Double.isFinite(pro)||cal<0||pro<0||cal>100000||pro>7500)throw new JSONException("Invalid food values");for(String key:new String[]{"carbs","fat","fiber","extraCost"})if(item.has(key)&&!NutritionEngine.valid(item.getDouble(key),key.equals("extraCost")?100000:25000))throw new JSONException("Invalid optional nutrient or cost");}if(k.startsWith("workout_")){int m=item.getInt("minutes");if(m<0||m>1440)throw new JSONException("Invalid workout duration");}}}
                    if(k.startsWith("sleep_")){JSONObject o=new JSONObject(s);int m=o.getInt("minutes"),a=o.getInt("start"),b=o.getInt("end");if(m<1||m>1439||a<0||a>1439||b<0||b>1439||m!=(b-a+1440)%1440)throw new JSONException("Invalid sleep values");}
                    if(k.equals("nut_inventory")){JSONArray a=new JSONArray(s);if(a.length()>NutritionEngine.FOODS.length)throw new JSONException("Invalid inventory");Set<String> allowed=new HashSet<>();for(NutritionEngine.Food f:NutritionEngine.FOODS)allowed.add(f.name);for(int i=0;i<a.length();i++)if(!allowed.contains(a.getString(i)))throw new JSONException("Unknown food");}
                    if(k.equals("nut_favorites")){JSONArray a=new JSONArray(s);if(a.length()>100)throw new JSONException("Too many favorites");for(int i=0;i<a.length();i++){JSONObject f=a.getJSONObject(i);String name=f.getString("name"),unit=f.getString("unit");if(name.isEmpty()||name.length()>100||unit.isEmpty()||unit.length()>100)throw new JSONException("Invalid favorite");for(int j=0;j<5;j++){String key=NutritionEngine.KEYS[j];if(j<2||f.has(key))if(!NutritionEngine.valid(f.getDouble(key),j==0?2000:j==1?150:500))throw new JSONException("Invalid favorite nutrients");}}}
                    if(k.startsWith("measure_")){JSONObject m=new JSONObject(s);if(m.length()<1||m.length()>4)throw new JSONException("Invalid measurements");Iterator<String> keys=m.keys();while(keys.hasNext()){String key=keys.next();double x=m.getDouble(key);if(!Arrays.asList("waist","chest","hip","arm").contains(key)||!Double.isFinite(x)||x<5||x>300)throw new JSONException("Invalid measurement");}}
                    if(k.startsWith("checkin_")&&!AnalyticsRules.validCheckin(s))throw new JSONException("Invalid check-in");
                    if(k.startsWith("exp_")&&!AnalyticsRules.validExperiment(s))throw new JSONException("Invalid experiment");
                    if(k.startsWith("expday_")&&!AnalyticsRules.validMark(s))throw new JSONException("Invalid experiment mark");
                    if(k.startsWith("plan_")&&!Arrays.asList("done","skip").contains(s))throw new JSONException("Invalid reminder status");
                    if(k.equals("mode")&&!Arrays.asList("Weight Gain","Weight Loss","Maintenance").contains(s))throw new JSONException("Invalid mode");break;}
                default:throw new JSONException("Unsupported type");
            }out.put(k,v);
        }
        for(String k:out.keySet())if(k.startsWith("expday_")){
            String start=k.substring(7,17), date=k.substring(18);Object parent=out.get("exp_"+start);
            if(!(parent instanceof String)||!AnalyticsRules.validExperiment((String)parent)||!AnalyticsRules.within(java.time.LocalDate.parse(start),Integer.parseInt(((String)parent).split(",")[1]),java.time.LocalDate.parse(date)))throw new JSONException("Experiment mark outside saved experiment");
        }
        return out;
    }
    static int restoreMissing(SharedPreferences p, Map<String,Object> entries) {
        SharedPreferences.Editor e=p.edit();int n=0;
        for(Map.Entry<String,Object> item:entries.entrySet()){
            String k=item.getKey();if(p.contains(k))continue;Object v=item.getValue();
            if(k.startsWith("expday_")){String parent="exp_"+k.substring(7,17);if(p.contains(parent)&&!Objects.equals(p.getString(parent,""),entries.get(parent)))continue;}
            if(v instanceof Integer)e.putInt(k,(Integer)v);else if(v instanceof Float)e.putFloat(k,(Float)v);else if(v instanceof Boolean)e.putBoolean(k,(Boolean)v);else if(v instanceof String)e.putString(k,(String)v);else continue;n++;
        }return e.commit()?n:-1;
    }
}
