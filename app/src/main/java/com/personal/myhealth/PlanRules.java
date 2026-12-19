package com.personal.myhealth;

final class PlanRules {
    static boolean awake(int minute,int start,int end){return start==end || (start<end?minute>=start&&minute<end:minute>=start||minute<end);}
    static boolean suppress(boolean adaptive,boolean logged,String status){return "done".equals(status)||"skip".equals(status)||(adaptive&&logged);}
    static boolean waterReached(int amount,int goal){return goal>0&&amount>=goal;}
    static String status(boolean enabled,boolean logged,String manual,int now,int due){if(!enabled)return "Off";if("skip".equals(manual))return "Skipped";if(logged)return "Logged";if("done".equals(manual))return "Marked done";return now>=due?"Due / not logged":"Upcoming";}
    static boolean validSnooze(long now,long until){return until>now&&until-now<=15*60000L;}
}
