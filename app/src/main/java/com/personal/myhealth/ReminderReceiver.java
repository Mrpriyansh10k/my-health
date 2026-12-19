package com.personal.myhealth;

import android.app.*;
import android.content.*;
import android.os.Build;
import java.util.Calendar;

public class ReminderReceiver extends BroadcastReceiver {
    static final String CHANNEL = "routine";
    static final String[] TITLES = {"Breakfast", "Lunch", "Evening snack", "Dinner", "Water"};
    static final int[] DEFAULTS = {480, 780, 960, 1260};
    static android.content.SharedPreferences prefs(Context c) { return c.getSharedPreferences("health", Context.MODE_PRIVATE); }
    static void channel(Context c) {
        c.getSystemService(NotificationManager.class).createNotificationChannel(new NotificationChannel(CHANNEL, "Health reminders", NotificationManager.IMPORTANCE_DEFAULT));
    }
    static PendingIntent pending(Context c, int id) {
        return PendingIntent.getBroadcast(c,id,new Intent(c,ReminderReceiver.class).setAction("com.personal.myhealth.ALARM").putExtra("id",id),PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
    }
    static Calendar at(int minute) {
        Calendar t=Calendar.getInstance(); t.set(Calendar.HOUR_OF_DAY,minute/60); t.set(Calendar.MINUTE,minute%60); t.set(Calendar.SECOND,0); t.set(Calendar.MILLISECOND,0); return t;
    }
    static boolean awake(int minute,int start,int end) { return start<end ? minute>=start && minute<end : minute>=start || minute<end; }
    static long next(Context c,int id) {
        android.content.SharedPreferences p=prefs(c); long now=System.currentTimeMillis();
        if(id<4) { Calendar t=at(p.getInt("time"+id,DEFAULTS[id])); if(t.getTimeInMillis()<=now)t.add(Calendar.DAY_OF_YEAR,1); return t.getTimeInMillis(); }
        int start=p.getInt("wake",480), end=p.getInt("bed",0), interval=p.getInt("interval",120);
        Calendar t=Calendar.getInstance(); t.set(Calendar.SECOND,0); t.set(Calendar.MILLISECOND,0); t.add(Calendar.MINUTE,1);
        for(int i=0;i<2881;i++,t.add(Calendar.MINUTE,1)) { int m=t.get(Calendar.HOUR_OF_DAY)*60+t.get(Calendar.MINUTE); if(awake(m,start,end) && ((m-start+1440)%1440)%interval==0) return t.getTimeInMillis(); }
        return now+3600000;
    }
    static void schedule(Context c,int id) {
        AlarmManager a=c.getSystemService(AlarmManager.class); PendingIntent pi=pending(c,id); a.cancel(pi);
        if(id!=99 && !prefs(c).getBoolean("on"+id,false)) return;
        long when=id==99?System.currentTimeMillis()+60000:next(c,id);
        try { if(Build.VERSION.SDK_INT<31 || a.canScheduleExactAlarms()) a.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,when,pi); else a.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,when,pi); }
        catch(SecurityException e){a.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,when,pi);}
    }
    static void all(Context c){for(int i=0;i<5;i++)schedule(c,i);}
    @Override public void onReceive(Context c,Intent intent){
        if(!"com.personal.myhealth.ALARM".equals(intent.getAction())){all(c);return;}
        int id=intent.getIntExtra("id",-1); if(id!=99 && (id<0||id>4))return;
        if(id!=99){if(!prefs(c).getBoolean("on"+id,false))return;schedule(c,id);}
        if(id==4){Calendar n=Calendar.getInstance(); if(!awake(n.get(Calendar.HOUR_OF_DAY)*60+n.get(Calendar.MINUTE),prefs(c).getInt("wake",480),prefs(c).getInt("bed",0)))return;}
        channel(c); if(Build.VERSION.SDK_INT>=33 && c.checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS)!=android.content.pm.PackageManager.PERMISSION_GRANTED)return;
        String title=id==99?"My Health test":TITLES[id];
        PendingIntent open=PendingIntent.getActivity(c,0,new Intent(c,MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP),PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT);
        Notification n=new Notification.Builder(c,CHANNEL).setSmallIcon(android.R.drawable.ic_dialog_info).setContentTitle(title).setContentText(id==99?"Reminder system test":id==4?"Water break, according to your goal.":"Time to check your meal plan.").setContentIntent(open).setAutoCancel(true).build();
        c.getSystemService(NotificationManager.class).notify(id,n);
    }
}
