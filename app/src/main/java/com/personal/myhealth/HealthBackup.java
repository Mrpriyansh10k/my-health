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
        if(k.matches("on[0-4]")||k.equals("dark")||k.matches("dash_(coach|weight|recovery|reminders)"))return "boolean";
        if(k.matches("time[0-3]")||Arrays.asList("age","waterGoal","calGoal","proGoal","wake","bed","interval","sleepGoal").contains(k))return "int";
        if(Arrays.asList("weight","target","height").contains(k))return "float";
        if(Arrays.asList("mode","notes").contains(k))return "string";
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
                    if(k.matches("time[0-3]")||k.equals("wake")||k.equals("bed"))hi=1439;
                    else if(k.equals("interval")){lo=15;hi=720;}
                    else if(k.equals("waterGoal")){lo=1;hi=10000;}
                    else if(k.equals("age")){lo=18;hi=120;}
                    else if(k.equals("calGoal"))hi=10000;else if(k.equals("proGoal"))hi=1000;
                    else if(k.equals("sleepGoal")){lo=60;hi=960;}
                    if(!Double.isFinite(x)||x!=Math.rint(x)||x<lo||x>hi)throw new JSONException("Invalid integer range");v=(int)x;break;}
                case "float":{if(!(v instanceof Number))throw new JSONException("Invalid number");double x=((Number)v).doubleValue();if(!Double.isFinite(x)||x<(k.equals("height")?80:10)||x>(k.equals("height")?250:500))throw new JSONException("Invalid measurement");v=(float)x;break;}
                case "string":{if(!(v instanceof String))throw new JSONException("Invalid text");String s=(String)v;
                    if(k.startsWith("food_")||k.startsWith("workout_")||k.startsWith("journal_")){JSONArray a=new JSONArray(s);for(int i=0;i<a.length();i++){JSONObject item=a.getJSONObject(i);if(k.startsWith("food_")){double cal=item.getDouble("kcal"),pro=item.getDouble("protein");if(!Double.isFinite(cal)||!Double.isFinite(pro)||cal<0||pro<0||cal>100000||pro>7500)throw new JSONException("Invalid food values");}if(k.startsWith("workout_")){int m=item.getInt("minutes");if(m<0||m>1440)throw new JSONException("Invalid workout duration");}}}
                    if(k.startsWith("sleep_")){JSONObject o=new JSONObject(s);int m=o.getInt("minutes"),a=o.getInt("start"),b=o.getInt("end");if(m<1||m>1439||a<0||a>1439||b<0||b>1439||m!=(b-a+1440)%1440)throw new JSONException("Invalid sleep values");}
                    if(k.equals("mode")&&!Arrays.asList("Weight Gain","Weight Loss","Maintenance").contains(s))throw new JSONException("Invalid mode");break;}
                default:throw new JSONException("Unsupported type");
            }out.put(k,v);
        }return out;
    }
    static int restoreMissing(SharedPreferences p, Map<String,Object> entries) {
        SharedPreferences.Editor e=p.edit();int n=0;
        for(Map.Entry<String,Object> item:entries.entrySet()){
            String k=item.getKey();if(p.contains(k))continue;Object v=item.getValue();
            if(v instanceof Integer)e.putInt(k,(Integer)v);else if(v instanceof Float)e.putFloat(k,(Float)v);else if(v instanceof Boolean)e.putBoolean(k,(Boolean)v);else if(v instanceof String)e.putString(k,(String)v);else continue;n++;
        }return e.commit()?n:-1;
    }
}
