package com.personal.myhealth;

import android.app.Activity;
import android.os.Bundle;
import android.widget.*;

/** System permission rationale; intentionally never opens personal records. */
public final class HealthPermissionsInfo extends Activity {
    @Override public void onCreate(Bundle state){super.onCreate(state);ScrollView sc=new ScrollView(this);LinearLayout col=new LinearLayout(this);col.setOrientation(LinearLayout.VERTICAL);int pad=(int)(24*getResources().getDisplayMetrics().density);col.setPadding(pad,pad,pad,pad);sc.addView(col);TextView title=new TextView(this);title.setTextSize(24);title.setText("My Health · Data permissions");col.addView(title);TextView text=new TextView(this);text.setTextSize(16);text.setText("Optional Health Connect access\n\nSteps: display the aggregate daily step count.\n\nSleep: display the latest sleep session duration.\n\nWeight: display the latest recorded measurement.\n\nThese records are read only when you open or refresh the Health Connect screen. They are not merged into manual records, saved in backups or uploaded by My Health. No background read or write access is requested.\n\nYou can revoke access in Android Health Connect settings. Your manual records stay on the device; exports are created only at your request.\n\nHindi: Yeh permissions optional hain. Data sirf phone par read hoga. Manual records nahi badlenge.");col.addView(text);Button close=new Button(this);close.setText("Close / Band karo");close.setOnClickListener(v->finish());col.addView(close);setContentView(sc);}
}
