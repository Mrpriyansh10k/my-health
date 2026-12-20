package com.personal.myhealth;

import android.content.Intent;
import android.content.pm.PackageManager;
import android.health.connect.AggregateRecordsRequest;
import android.health.connect.AggregateRecordsResponse;
import android.health.connect.HealthConnectException;
import android.health.connect.HealthConnectManager;
import android.health.connect.ReadRecordsRequestUsingFilters;
import android.health.connect.ReadRecordsResponse;
import android.health.connect.TimeInstantRangeFilter;
import android.health.connect.datatypes.SleepSessionRecord;
import android.health.connect.datatypes.DataOrigin;
import android.health.connect.datatypes.StepsRecord;
import android.health.connect.datatypes.WeightRecord;
import android.os.Build;
import android.os.OutcomeReceiver;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;

/** Foreground, read-only connection. No imported records are persisted or merged. */
final class ConnectedHealth {
    static final int REQUEST = 412;
    static final String STEPS="android.permission.health.READ_STEPS", SLEEP="android.permission.health.READ_SLEEP", WEIGHT="android.permission.health.READ_WEIGHT";
    final MainActivity a;
    final LinearLayout screen;
    final String page;
    ConnectedHealth(MainActivity a){this.a=a;screen=a.body;page=a.page;}
    String t(String en,String hi){return a.ui(en,hi);}
    boolean granted(String permission){return a.checkSelfPermission(permission)==PackageManager.PERMISSION_GRANTED;}
    String status(){if(Build.VERSION.SDK_INT<34)return t("Android 14+ required","Android 14+ chahiye");int n=(granted(STEPS)?1:0)+(granted(SLEEP)?1:0)+(granted(WEIGHT)?1:0);return n==0?t("Not connected","Connected nahi"):n==3?t("Connected · read-only","Connected · sirf read"):t("Partial access · ","Kuch permissions · ")+n+"/3";}
    void permissionRow(LinearLayout l,String label,String permission){LinearLayout r=a.rowOf(l);r.setGravity(android.view.Gravity.CENTER_VERTICAL);r.setMinimumHeight(a.dp(48));r.addView(a.text(label,14,a.ink,false),new LinearLayout.LayoutParams(0,-2,1));r.addView(a.text(granted(permission)?t("Allowed","Allowed"):t("Not allowed","Permission nahi"),12,granted(permission)?a.accent:a.muted,true));}
    void show(){
        LinearLayout p=a.panel();p.setBackground(a.shape(a.dark?0xff31503d:0xffc5e8cf,16));a.headline(p,status());
        a.label(p,t("Read-only · manual logs unchanged","Sirf read · manual records safe"));
        if(Build.VERSION.SDK_INT<34){a.line(p,t("Requires Android 14 or newer for this integration.","Is feature ke liye Android 14 ya naya version chahiye."));return;}
        a.quickPair(p,t("Back to Today","Aaj par jao"),()->a.show("Home"),t("Refresh","Refresh karo"),()->a.show("Health Connect"));
        Api34.show(this,p,false);
    }
    void home(){
        if(!a.p.getBoolean("connected_home",false))return;
        LinearLayout p=a.panel();a.headline(p,t("Connected health","Phone se health data"));
        a.label(p,t("Read-only snapshot. Manual goals and records are unchanged.","Sirf phone ka snapshot. Manual goals aur records nahi badlenge."));
        if(Build.VERSION.SDK_INT<34){a.line(p,t("Android 14 or newer required.","Android 14 ya naya version chahiye."));return;}
        if(!granted(STEPS)&&!granted(SLEEP)&&!granted(WEIGHT)){a.button(p,t("Connect health data","Health data jodo"),()->a.show("Health Connect"));return;}
        Api34.show(this,p,true);
    }
    void request(){
        ArrayList<String> missing=new ArrayList<>();for(String p:new String[]{STEPS,SLEEP,WEIGHT})if(!granted(p))missing.add(p);
        if(missing.isEmpty()){a.show("Health Connect");return;}
        try{a.requestPermissions(missing.toArray(new String[0]),REQUEST);}catch(RuntimeException e){a.toast(t("Use Health Connect settings to grant access.","Health Connect settings se permission do."));}
    }
    void manage(){try{Intent i=new Intent("android.health.connect.action.MANAGE_HEALTH_PERMISSIONS");i.putExtra(Intent.EXTRA_PACKAGE_NAME,a.getPackageName());a.startActivity(i);}catch(RuntimeException e){a.toast(t("Open Health Connect in Android Settings.","Android Settings mein Health Connect kholo."));}}
    TextView result(LinearLayout p,String label,String permission){a.headline(p,label);TextView v=a.text(granted(permission)?t("Reading…","Data aa raha hai…"):t("Permission not granted","Permission nahi di"),18,a.ink,true);p.addView(v);return v;}
    void update(TextView v,String permission,String text){if(!a.isFinishing()&&!a.isDestroyed()&&a.body==screen&&page.equals(a.page)&&(!a.lockEnabled()||a.unlocked)&&v.isAttachedToWindow())v.setText(granted(permission)?text:t("Permission not granted","Permission nahi di"));}
    String missing(){return t("No record in this range","Is range mein record nahi");}
    String failed(){return t("Could not read. Check permission and data source, then refresh.","Data nahi mila. Permission aur source check karke refresh karo.");}
    // Keep Android 14 framework class references isolated from old Android devices.
    static final class Api34 {
        static TimeInstantRangeFilter range(Instant start,Instant end){return new TimeInstantRangeFilter.Builder().setStartTime(start).setEndTime(end).build();}
        static String stamp(Instant time){return DateTimeFormatter.ofPattern("d MMM, HH:mm",Locale.getDefault()).withZone(ZoneId.systemDefault()).format(time);}
        static void divider(MainActivity a,LinearLayout p){android.view.View v=new android.view.View(a);v.setBackgroundColor(a.dark?0xff404942:0xffbfc9c0);p.addView(v,new LinearLayout.LayoutParams(-1,a.dp(1)));}
        static String origin(DataOrigin origin){String name=origin==null?null:origin.getPackageName();return name==null||name.trim().isEmpty()?"Health Connect (source unspecified)":name;}
        static String origins(Set<DataOrigin> data){if(data==null||data.isEmpty())return "Health Connect (source unspecified)";List<String> names=new ArrayList<>();for(DataOrigin d:data)names.add(origin(d));Collections.sort(names);return android.text.TextUtils.join(", ",names);}
        static String source(String name,Instant now){return "\nSource: "+name+"\nRead at: "+stamp(now);}
        static void show(ConnectedHealth c,LinearLayout p,boolean compact){
            MainActivity a=c.a;HealthConnectManager m;
            try{m=a.getSystemService(HealthConnectManager.class);}catch(RuntimeException e){m=null;}
            if(m==null){a.line(p,c.t("Health Connect service unavailable on this device.","Phone par Health Connect service nahi mili."));return;}
            if(compact){a.quickPair(p,c.t("Refresh","Refresh karo"),()->a.show("Home"),c.t("Details","Details dekho"),()->a.show("Health Connect"));}
            Instant now=Instant.now();Instant midnight=LocalDate.now().atStartOfDay(ZoneId.systemDefault()).toInstant();
            if(!compact)a.label(p,c.t("Read requested: ","Read request: ")+stamp(now));
            LinearLayout metrics=compact?p:a.panel();
            TextView step=c.result(metrics,c.t("Steps today","Aaj ke steps"),STEPS);a.label(metrics,c.t("Aggregated Health Connect total.","Health Connect ka total."));
            if(!compact)divider(a,metrics);
            TextView sl=c.result(metrics,c.t("Latest sleep session","Aakhri sleep session"),SLEEP);sl.setTextColor(a.dark?0xffd3bdf5:0xff443362);a.label(metrics,c.t("Session duration, not verified time asleep. Last 7 days.","Session duration hai, asli neend ka verified samay nahi. Pichhle 7 din."));
            if(!compact)divider(a,metrics);
            TextView wt=c.result(metrics,c.t("Latest weight","Aakhri wazan"),WEIGHT);a.label(metrics,c.t("Last 29 days. Manual weight unchanged.","Pichhle 29 din. Manual weight nahi badlega."));
            if(!compact){LinearLayout perms=a.panel();a.headline(perms,c.t("Read permissions","Read permissions"));c.permissionRow(perms,"Steps",STEPS);divider(a,perms);c.permissionRow(perms,"Sleep sessions",SLEEP);divider(a,perms);c.permissionRow(perms,"Weight",WEIGHT);
                if(!c.granted(STEPS)||!c.granted(SLEEP)||!c.granted(WEIGHT))a.button(perms,c.t("Choose read permissions","Read permission do"),c::request);
                a.button(perms,c.t("Manage Android permissions","Android permission settings"),c::manage);
                a.button(perms,c.t("Disconnect / revoke access","Access hatao"),()->new android.app.AlertDialog.Builder(a).setTitle(c.t("Disconnect Health Connect","Health Connect access hatao")).setMessage(c.t("In Android Health Connect permissions, turn off My Health read permissions. This does not delete your health records.","Android Health Connect mein My Health ki read permissions off karo. Health records delete nahi honge.")).setNegativeButton("Cancel",null).setPositiveButton("Open settings",(d,w)->c.manage()).show());
                android.widget.Button disconnect=(android.widget.Button)perms.getChildAt(perms.getChildCount()-1);disconnect.setBackground(a.ripple(a.dark?0xff930009:0xffffdad5,24));disconnect.setTextColor(a.dark?0xffffdad5:0xff930009);
                a.label(perms,c.t("If app lock is enabled, reopen and unlock My Health after leaving for permissions.","App lock on hai to permission ke baad My Health dobara kholkar unlock karo."));
            }
            if(c.granted(STEPS)&&midnight.isBefore(now))try{
                AggregateRecordsRequest<Long> req=new AggregateRecordsRequest.Builder<Long>(range(midnight,now)).addAggregationType(StepsRecord.STEPS_COUNT_TOTAL).build();
                m.aggregate(req,a.getMainExecutor(),new OutcomeReceiver<AggregateRecordsResponse<Long>,HealthConnectException>(){
                    public void onResult(AggregateRecordsResponse<Long> r){Long n=r.get(StepsRecord.STEPS_COUNT_TOTAL);c.update(step,STEPS,!LocalDate.now().equals(now.atZone(ZoneId.systemDefault()).toLocalDate())?c.t("Refresh for the new day","Naye din ka data refresh karo"):n==null||n<0?c.missing():String.format(Locale.getDefault(),"%,d",n)+" steps"+(compact?"":source(origins(r.getDataOrigins(StepsRecord.STEPS_COUNT_TOTAL)),Instant.now())));}
                    public void onError(HealthConnectException e){c.update(step,STEPS,c.failed());}
                });
            }catch(RuntimeException e){c.update(step,STEPS,c.failed());}
            if(c.granted(STEPS)&&!midnight.isBefore(now))c.update(step,STEPS,c.missing());
            if(c.granted(SLEEP))try{
                ReadRecordsRequestUsingFilters<SleepSessionRecord> req=new ReadRecordsRequestUsingFilters.Builder<>(SleepSessionRecord.class).setTimeRangeFilter(range(now.minus(Duration.ofDays(7)),now)).setAscending(false).setPageSize(1).build();
                m.readRecords(req,a.getMainExecutor(),new OutcomeReceiver<ReadRecordsResponse<SleepSessionRecord>,HealthConnectException>(){
                    public void onResult(ReadRecordsResponse<SleepSessionRecord> r){List<SleepSessionRecord> list=r.getRecords();if(list.isEmpty()){c.update(sl,SLEEP,c.missing());return;}SleepSessionRecord s=list.get(0);long min=Duration.between(s.getStartTime(),s.getEndTime()).toMinutes();c.update(sl,SLEEP,min<=0||s.getEndTime().isAfter(now)?c.missing():min/60+" h "+min%60+" min\n"+stamp(s.getStartTime())+" – "+stamp(s.getEndTime())+(compact?"":source(origin(s.getMetadata().getDataOrigin()),Instant.now())));}
                    public void onError(HealthConnectException e){c.update(sl,SLEEP,c.failed());}
                });
            }catch(RuntimeException e){c.update(sl,SLEEP,c.failed());}
            if(c.granted(WEIGHT))try{
                ReadRecordsRequestUsingFilters<WeightRecord> req=new ReadRecordsRequestUsingFilters.Builder<>(WeightRecord.class).setTimeRangeFilter(range(now.minus(Duration.ofDays(29)),now)).setAscending(false).setPageSize(1).build();
                m.readRecords(req,a.getMainExecutor(),new OutcomeReceiver<ReadRecordsResponse<WeightRecord>,HealthConnectException>(){
                    public void onResult(ReadRecordsResponse<WeightRecord> r){List<WeightRecord> list=r.getRecords();if(list.isEmpty()){c.update(wt,WEIGHT,c.missing());return;}WeightRecord w=list.get(0);double kg=w.getWeight().getInGrams()/1000.0;c.update(wt,WEIGHT,!Double.isFinite(kg)||kg<=0?c.missing():a.fmt(kg)+" kg\n"+stamp(w.getTime())+(compact?"":source(origin(w.getMetadata().getDataOrigin()),Instant.now())));}
                    public void onError(HealthConnectException e){c.update(wt,WEIGHT,c.failed());}
                });
            }catch(RuntimeException e){c.update(wt,WEIGHT,c.failed());}
        }
    }
}
