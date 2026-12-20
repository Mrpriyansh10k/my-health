package com.personal.myhealth;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.Context;
import android.content.Intent;
import android.widget.RemoteViews;

/** Privacy-safe widget. No health data displayed, no background refresh or automatic logging. */
public final class HealthShortcutsWidget extends AppWidgetProvider {
    static PendingIntent open(Context c,int id,String page){return PendingIntent.getActivity(c,id,new Intent(c,MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_CLEAR_TOP|Intent.FLAG_ACTIVITY_SINGLE_TOP).putExtra("widget_page",page),PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT);}
    @Override public void onUpdate(Context c,AppWidgetManager m,int[] ids){for(int id:ids){RemoteViews views=new RemoteViews(c.getPackageName(),R.layout.health_shortcuts_widget);views.setOnClickPendingIntent(R.id.widget_water,open(c,801,"Water"));views.setOnClickPendingIntent(R.id.widget_meal,open(c,802,"Food"));views.setOnClickPendingIntent(R.id.widget_workout,open(c,803,"Workout"));m.updateAppWidget(id,views);}}
}
