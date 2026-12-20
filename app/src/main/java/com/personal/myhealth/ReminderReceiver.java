package com.personal.myhealth;

import android.app.*;
import android.content.*;
import android.os.Build;
import org.json.*;
import java.util.*;
import java.text.SimpleDateFormat;

public class ReminderReceiver extends BroadcastReceiver {
    static final String CHANNEL="routine", ALARM="com.personal.myhealth.ALARM", SNOOZE="com.personal.myhealth.SNOOZE", ACTION="com.personal.myhealth.REMINDER_ACTION";
    static final String[] TITLES={"Breakfast","Lunch","Evening snack","Dinner","Water","Workout","Bedtime","Medicine / supplement","Custom reminder 1","Custom reminder 2"};
    static final String[] MEALS={"Breakfast","Lunch","Snack","Dinner"};
    static final int[] DEFAULTS={480,780,960,1260};
    static final int COUNT=TITLES.length;
    static SharedPreferences prefs(Context c){return c.getSharedPreferences("health",Context.MODE_PRIVATE);}
    static String day(long t){return new SimpleDateFormat("yyyy-MM-dd",Locale.US).format(new Date(t));}
    static String today(){return day(System.currentTimeMillis());}
    static int minute(Calendar c){return c.get(Calendar.HOUR_OF_DAY)*60+c.get(Calendar.MINUTE);}
    static int due(SharedPreferences p,int id){return id<4?p.getInt("time"+id,DEFAULTS[id]):id==5?p.getInt("time5",1140):id==7?p.getInt("time7",540):id>=8?p.getInt("time"+id,720):p.getInt("bed",0);}
    static String statusKey(int id,String d){return "plan_"+id+"_"+d;}
    static String status(SharedPreferences p,int id,String d){return p.getString(statusKey(id,d),"");}
    static String title(SharedPreferences p,int id){return id>=8&&id<COUNT?p.getString("mass_title_"+id,TITLES[id]):TITLES[id];}
    static boolean enabled(SharedPreferences p,int id){return p.getBoolean("on"+id,false);}
    static boolean scheduled(SharedPreferences p,int id,Calendar c){return MassRules.scheduled(p.getInt("mass_days_"+id,127),c.get(Calendar.DAY_OF_WEEK));}
    static boolean scheduledToday(SharedPreferences p,int id){return enabled(p,id)&&scheduled(p,id,Calendar.getInstance());}
    static void countEvent(SharedPreferences p,int id,String event){String key="mass_notice_"+id+"_"+event+"_"+today();int n=p.getInt(key,0);if(n<10000)p.edit().putInt(key,n+1).apply();}
    static boolean logged(SharedPreferences p,int id,String d){
        try{if(id<4){JSONArray a=new JSONArray(p.getString("food_"+d,"[]"));for(int i=0;i<a.length();i++){JSONObject o=a.optJSONObject(i);if(o!=null&&MEALS[id].equals(o.optString("meal")))return true;}}
        else if(id==4)return PlanRules.waterReached(p.getInt("water_"+d,0),p.getInt("waterGoal",2000));
        else if(id==5)return p.getBoolean("rest_"+d,false)||new JSONArray(p.getString("workout_"+d,"[]")).length()>0;
        }catch(JSONException ignored){}return false;
    }
    static boolean suppressed(SharedPreferences p,int id,String d){return PlanRules.suppress(p.getBoolean("adaptive",false),logged(p,id,d),id==4?"":status(p,id,d));}
    static void channel(Context c){NotificationManager m=c.getSystemService(NotificationManager.class);m.createNotificationChannel(new NotificationChannel(CHANNEL,"Health reminders",NotificationManager.IMPORTANCE_DEFAULT));m.createNotificationChannel(new NotificationChannel("routine_low","Quiet health reminders",NotificationManager.IMPORTANCE_LOW));m.createNotificationChannel(new NotificationChannel("routine_high","Important health reminders",NotificationManager.IMPORTANCE_HIGH));}
    static String notificationChannel(SharedPreferences p,int id){int priority=id==99?1:p.getInt("mass_priority_"+id,1);return priority==0?"routine_low":priority==2?"routine_high":CHANNEL;}
    static PendingIntent pending(Context c,int id){return PendingIntent.getBroadcast(c,id,new Intent(c,ReminderReceiver.class).setAction(ALARM).putExtra("id",id),PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);}
    static PendingIntent snoozeIntent(Context c,int id){return PendingIntent.getBroadcast(c,200+id,new Intent(c,ReminderReceiver.class).setAction(SNOOZE).putExtra("id",id),PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);}
    static Calendar at(int m){Calendar t=Calendar.getInstance();t.set(Calendar.HOUR_OF_DAY,m/60);t.set(Calendar.MINUTE,m%60);t.set(Calendar.SECOND,0);t.set(Calendar.MILLISECOND,0);return t;}
    static boolean awake(int m,int start,int end){return PlanRules.awake(m,start,end);}
    static long next(Context c,int id){SharedPreferences p=prefs(c);long now=System.currentTimeMillis();
        if(id!=4){Calendar t=at(due(p,id));for(int i=0;i<8;i++,t.add(Calendar.DAY_OF_YEAR,1))if(t.getTimeInMillis()>now&&scheduled(p,id,t)&&!suppressed(p,id,day(t.getTimeInMillis())))return t.getTimeInMillis();return now+86400000L;}
        int start=p.getInt("wake",480),end=p.getInt("bed",0),interval=Math.max(15,p.getInt("interval",120));Calendar t=Calendar.getInstance();t.set(Calendar.SECOND,0);t.set(Calendar.MILLISECOND,0);t.add(Calendar.MINUTE,1);
        for(int i=0;i<11521;i++,t.add(Calendar.MINUTE,1)){int m=minute(t);if(scheduled(p,id,t)&&awake(m,start,end)&&((m-start+1440)%1440)%interval==0&&!suppressed(p,id,day(t.getTimeInMillis())))return t.getTimeInMillis();}return now+3600000;
    }
    static void alarm(Context c,long when,PendingIntent pi){AlarmManager a=c.getSystemService(AlarmManager.class);try{if(Build.VERSION.SDK_INT<31||a.canScheduleExactAlarms())a.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,when,pi);else a.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,when,pi);}catch(SecurityException e){a.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,when,pi);}}
    static void clearSnooze(Context c,int id){c.getSystemService(AlarmManager.class).cancel(snoozeIntent(c,id));prefs(c).edit().remove("snooze_"+id).apply();}
    static void schedule(Context c,int id){SharedPreferences p=prefs(c);PendingIntent pi=pending(c,id);c.getSystemService(AlarmManager.class).cancel(pi);
        if(id!=99&&!enabled(p,id)){p.edit().remove("notice_"+id).apply();clearSnooze(c,id);c.getSystemService(NotificationManager.class).cancel(id);return;}
        alarm(c,id==99?System.currentTimeMillis()+60000:next(c,id),pi);
        if(id!=99){if(!scheduledToday(p,id)||suppressed(p,id,today())){p.edit().remove("notice_"+id).apply();c.getSystemService(NotificationManager.class).cancel(id);}long now=System.currentTimeMillis(),s=p.getLong("snooze_"+id,0);if(s>0){if(PlanRules.validSnooze(now,s)&&day(s).equals(today())&&scheduledToday(p,id)&&!suppressed(p,id,today()))alarm(c,s,snoozeIntent(c,id));else if(s<now-60000||s>now+15*60000L||!day(s).equals(today())||!scheduledToday(p,id)||suppressed(p,id,today()))clearSnooze(c,id);}}
    }
    static void all(Context c){for(int i=0;i<COUNT;i++)schedule(c,i);}
    static void refreshMeals(Context c){for(int i=0;i<4;i++)schedule(c,i);}
    static void mark(Context c,int id,String state){if(id<0||id>=COUNT)return;SharedPreferences p=prefs(c);p.edit().remove("notice_"+id).apply();if(id!=4){if(state.isEmpty())p.edit().remove(statusKey(id,today())).apply();else p.edit().putString(statusKey(id,today()),state).apply();}clearSnooze(c,id);c.getSystemService(NotificationManager.class).cancel(id);schedule(c,id);}
    static PendingIntent action(Context c,int id,String op,long token){Intent i=new Intent(c,ReminderReceiver.class).setAction(ACTION).setData(android.net.Uri.parse("myhealth://reminder/"+id+"/"+token+"/"+op)).putExtra("id",id).putExtra("op",op).putExtra("token",token);return PendingIntent.getBroadcast(c,300+id,i,PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT);}
    @Override public void onReceive(Context c,Intent intent){String kind=intent.getAction();SharedPreferences p=prefs(c);int id=intent.getIntExtra("id",-1);
        if(ACTION.equals(kind)){if(id<0||id>=COUNT||!scheduledToday(p,id))return;long token=intent.getLongExtra("token",0);if(token!=p.getLong("notice_"+id,-1)||!day(token).equals(today()))return;String op=intent.getStringExtra("op");p.edit().remove("notice_"+id).apply();if("snooze".equals(op)){countEvent(p,id,"snooze");long s=System.currentTimeMillis()+10*60000L;if(day(s).equals(today())&&(id!=4||awake(minuteCalendar(s),p.getInt("wake",480),p.getInt("bed",0)))){p.edit().putLong("snooze_"+id,s).apply();alarm(c,s,snoozeIntent(c,id));}c.getSystemService(NotificationManager.class).cancel(id);}else if("done".equals(op)||"skip".equals(op)){countEvent(p,id,op);mark(c,id,op);}return;}
        if(!ALARM.equals(kind)&&!SNOOZE.equals(kind)){all(c);return;}
        if(id!=99&&(id<0||id>=COUNT))return;
        if(id!=99){if(!enabled(p,id))return;if(SNOOZE.equals(kind)){long s=p.getLong("snooze_"+id,0);if(s==0||s>System.currentTimeMillis()+1000)return;clearSnooze(c,id);if(System.currentTimeMillis()-s>30*60000L||!day(s).equals(today()))return;}else{clearSnooze(c,id);schedule(c,id);}if(!scheduledToday(p,id)||suppressed(p,id,today()))return;if(id==4&&!awake(minute(Calendar.getInstance()),p.getInt("wake",480),p.getInt("bed",0)))return;}
        channel(c);if(Build.VERSION.SDK_INT>=33&&c.checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS)!=android.content.pm.PackageManager.PERMISSION_GRANTED)return;
        PendingIntent open=PendingIntent.getActivity(c,0,new Intent(c,MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP),PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT);
        Notification.Builder b=new Notification.Builder(c,notificationChannel(p,id)).setSmallIcon(android.R.drawable.ic_dialog_info).setContentTitle(id==99?"My Health test":title(p,id)).setContentText(id==99?"Reminder system test":id==4?"Drink according to thirst and your usual plan.":id==5?"Review your activity plan.":id==6?"Time to wind down.":id==7?"Check your prescribed or planned routine. No dose advice.":id>=8?"Review your scheduled task.":"Time to check your meal plan.").setContentIntent(open).setAutoCancel(true);
        b.setVisibility(Notification.VISIBILITY_PRIVATE);
        if(id!=99){long token=System.currentTimeMillis();p.edit().putLong("notice_"+id,token).apply();b.addAction(new Notification.Action.Builder(null,"Snooze 10m",action(c,id,"snooze",token)).build()).addAction(new Notification.Action.Builder(null,id==7?"Dismiss":"Done",action(c,id,"done",token)).build()).addAction(new Notification.Action.Builder(null,id==7?"Mute today":"Skip",action(c,id,"skip",token)).build());}
        c.getSystemService(NotificationManager.class).notify(id,b.build());if(id!=99&&c.getSystemService(NotificationManager.class).areNotificationsEnabled())countEvent(p,id,"posted");
    }
    static int minuteCalendar(long t){Calendar c=Calendar.getInstance();c.setTimeInMillis(t);return minute(c);}
}
