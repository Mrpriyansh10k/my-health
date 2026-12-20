package com.personal.myhealth;

final class PlanRules {
    /** Display only; persisted times remain 0–1439 minutes since midnight. */
    static String clock(int minute){
        if(minute<0||minute>=1440)return "Not set";
        int h=minute/60;
        return String.format(java.util.Locale.US,"%d:%02d %s",h%12==0?12:h%12,minute%60,h<12?"AM":"PM");
    }
    static int elapsedMinutes(int start,int end){
        if(start<0||start>=1440||end<0||end>=1440)return 0;
        return (end-start+1440)%1440;
    }
    static String goalHours(int minutes){return String.format(java.util.Locale.US,"%.2f",minutes/60.0);}
    static int goalMinutes(double hours){return (int)Math.round(hours*60);}

    static boolean awake(int minute,int start,int end){return start==end || (start<end?minute>=start&&minute<end:minute>=start||minute<end);}
    static boolean suppress(boolean adaptive,boolean logged,String status){return "done".equals(status)||"skip".equals(status)||(adaptive&&logged);}
    static boolean waterReached(int amount,int goal){return goal>0&&amount>=goal;}
    static String status(boolean enabled,boolean logged,String manual,int now,int due){if(!enabled)return "Off";if("skip".equals(manual))return "Skipped";if(logged)return "Logged";if("done".equals(manual))return "Marked done";return now>=due?"Due / not logged":"Upcoming";}
    static boolean validSnooze(long now,long until){return until>now&&until-now<=15*60000L;}
}
