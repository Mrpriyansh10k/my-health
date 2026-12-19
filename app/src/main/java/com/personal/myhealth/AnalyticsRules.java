package com.personal.myhealth;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.*;

/** Missing observations remain NaN; all results describe logged data only. */
final class AnalyticsRules {
    static final String[] HABITS={"Regular breakfast","Consistent bedtime","Regular planned activity","Daily health logging"};
    static final class Day {
        double kcal=Double.NaN, protein=Double.NaN, water=Double.NaN, sleep=Double.NaN, weight=Double.NaN, energy=Double.NaN, appetite=Double.NaN;
        int meals, workouts, symptoms; boolean breakfast, rest;
    }
    static final class Stats {
        int n; double sum;
        void add(double v){if(Double.isFinite(v)&&v>=0){n++;sum+=v;}}
        double mean(int min){return n>=Math.max(1,min)?sum/n:Double.NaN;}
    }
    static final class Review {
        final Stats kcal=new Stats(),protein=new Stats(),water=new Stats(),sleep=new Stats(),weight=new Stats(),energy=new Stats(),appetite=new Stats();
        int breakfast,activity,rest,foodDays,symptomDays,calMet,proteinMet,waterMet,sleepMet;
    }
    static Review review(List<Day> days,int cal,int pro,int water,int sleep){
        Review r=new Review();for(Day d:days){r.kcal.add(d.kcal);r.protein.add(d.protein);r.water.add(d.water);r.sleep.add(d.sleep);r.weight.add(d.weight);r.energy.add(d.energy);r.appetite.add(d.appetite);
            if(d.meals>0)r.foodDays++;if(d.breakfast)r.breakfast++;if(d.workouts>0)r.activity++;if(d.rest)r.rest++;if(d.symptoms>0)r.symptomDays++;
            if(cal>0&&d.kcal>=cal)r.calMet++;if(pro>0&&d.protein>=pro)r.proteinMet++;if(water>0&&d.water>=water)r.waterMet++;if(sleep>0&&d.sleep>=sleep)r.sleepMet++;
        }return r;
    }
    static final class Pattern {final Stats below=new Stats(),atOrAbove=new Stats();boolean enough(){return below.n>=3&&atOrAbove.n>=3;}}
    static Pattern sleepEnergy(List<Day> days,int goal){Pattern p=new Pattern();if(goal<=0)return p;for(Day d:days)if(Double.isFinite(d.sleep)&&d.sleep>0&&Double.isFinite(d.energy)&&d.energy>=1&&d.energy<=5)(d.sleep<goal?p.below:p.atOrAbove).add(d.energy);return p;}
    static Pattern activityAppetite(List<Day> days){Pattern p=new Pattern();for(Day d:days)if(Double.isFinite(d.appetite)&&d.appetite>=1&&d.appetite<=5){if(d.workouts>0)p.atOrAbove.add(d.appetite);else if(d.rest)p.below.add(d.appetite);}return p;}
    static boolean validDate(String s){try{return s.matches("\\d{4}-\\d{2}-\\d{2}")&&LocalDate.parse(s).toString().equals(s);}catch(Exception e){return false;}}
    static boolean validCheckin(String s){return s.matches("[0-5],[0-5]")&&!s.equals("0,0");}
    static boolean validExperiment(String s){return s.matches("[0-3],(7|14)");}
    static boolean validMark(String s){return s.equals("yes")||s.equals("no");}
    static boolean within(LocalDate start,int duration,LocalDate day){long n=ChronoUnit.DAYS.between(start,day);return n>=0&&n<duration;}
    static boolean overlap(LocalDate s,int len,LocalDate other,int otherLen){return s.isBefore(other.plusDays(otherLen))&&other.isBefore(s.plusDays(len));}
    static String next(Review r,int days){if(r.foodDays<days/2+1)return "Focus on logging your usual meals consistently. Missing entries are not missed meals.";if(r.sleep.n<days/2+1)return "Try recording bedtime and wake time on more days before reviewing sleep patterns.";if(r.water.n<days/2+1)return "Log normal drinks more consistently; do not force extra water to fill a chart.";return "Review your usual routine and keep changes small. Compare logged trends again next week.";}
}
