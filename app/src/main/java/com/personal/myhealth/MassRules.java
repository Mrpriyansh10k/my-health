package com.personal.myhealth;

import java.util.*;
import java.time.LocalDate;

/** Pure deterministic helpers. No missing value is interpreted as an observation. */
final class MassRules {
    static final String[] GROUPS={"Not specified","Upper body","Lower body","Core","Full body","Cardio / sport","Other"};
    static final String[] HABITS={"Regular meals","Normal hydration","Planned activity or rest","Bedtime routine","Health check-in"};
    static final String[] MICRO={"calciumMg","ironMg","sodiumMg","potassiumMg"};
    static final String[] MICRO_NAMES={"Calcium (mg)","Iron (mg)","Sodium (mg)","Potassium (mg)"};
    static final String[] DAYS={"Sun","Mon","Tue","Wed","Thu","Fri","Sat"};
    static boolean scheduled(int mask,int calendarDay){return calendarDay>=1&&calendarDay<=7&&(mask&(1<<(calendarDay-1)))!=0;}
    static boolean validMask(int mask){return mask>=1&&mask<=127;}
    static boolean validHabit(String v){return v.equals("done")||v.equals("skip");}
    static String csv(String v){ // protect spreadsheet formula execution as well as CSV quoting
        if(!v.isEmpty()&&(v.trim().matches("(?s)^[=+@-].*")||v.startsWith("\t")||v.startsWith("\r")||v.startsWith("\n")))v="'"+v;
        return "\""+v.replace("\"","\"\"")+"\"";
    }
    static double mean(double[] x,int from,int to,int min){double s=0;int n=0;for(int i=from;i<to;i++)if(Double.isFinite(x[i])&&x[i]>0){s+=x[i];n++;}return n>=min?s/n:Double.NaN;}
    static double weeklyDelta(double[] x){if(x.length!=14)return Double.NaN;return mean(x,7,14,4)-mean(x,0,7,4);}
    static double recordedSleepGap(double[] minutes,int goal){if(goal<=0)return Double.NaN;double s=0;int n=0;for(double m:minutes)if(Double.isFinite(m)&&m>0){s+=Math.max(0,goal-m);n++;}return n==0?Double.NaN:s;}
    static boolean validDateKey(String key,String prefix){return key.startsWith(prefix)&&AnalyticsRules.validDate(key.substring(prefix.length()));}
    static boolean validWaterPreset(int n){return n>=1&&n<=2000;}
}
