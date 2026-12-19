package com.personal.myhealth;

/** Pure offline calculations; logged values are not necessarily total intake. */
final class CoachRules {
    static double remaining(double logged, double goal) {
        return Double.isFinite(logged) && Double.isFinite(goal) && logged >= 0 && goal > 0 ? Math.max(0,goal-logged) : Double.NaN;
    }
    static double mean(double[] values, int minimum) {
        double sum=0; int count=0;
        for(double v:values) if(Double.isFinite(v)&&v>0){sum+=v;count++;}
        return count>=minimum&&count>0?sum/count:Double.NaN;
    }
    static String next(boolean hasProfile, boolean awake, boolean mealDue, boolean waterLogged, int water, int waterGoal, boolean foodLogged, boolean sleepLogged) {
        if(!hasProfile)return "Set your personal goals before interpreting progress.";
        if(!awake)return "Quiet hours: prepare for rest. No need to catch up on missed targets tonight.";
        if(mealDue)return "Check the scheduled meal: log it if eaten, or plan your next regular meal. Do not double up.";
        if(!foodLogged)return "Log your first meal when eaten. Missing logs are not proof of missed meals.";
        if(!waterLogged || (waterGoal>0 && water<waterGoal))return "Review hydration; drink normally if thirsty and log what you actually drink.";
        if(!sleepLogged)return "Record your previous night's sleep if you remember it.";
        return "Keep your usual routine. Review today's records before making changes.";
    }
}
