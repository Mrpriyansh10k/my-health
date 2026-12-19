package com.personal.myhealth;

import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.graphics.pdf.PdfDocument;
import android.net.Uri;
import java.io.*;
import java.time.LocalDate;
import java.util.*;

/** Offline, plain PDF snapshot of recorded daily values; no inferred values. */
final class HealthPdf {
    static final int EXPORT=206;
    final MainActivity a;
    HealthPdf(MainActivity a){this.a=a;}
    String f(double x){return Double.isFinite(x)?String.format(Locale.US,"%.1f",x):"--";}
    void write(Uri uri,String from,int days){
        final LocalDate start;try{start=LocalDate.parse(from);if(days<1||days>366||start.plusDays(days-1).isAfter(LocalDate.now()))throw new IllegalArgumentException();}catch(Exception e){a.toast("Invalid report dates; choose the range again");return;}
        a.toast("Creating report…");new Thread(()->{PdfDocument pdf=null;try{pdf=new PdfDocument();
            AnalyticsScreen analytics=new AnalyticsScreen(a);List<AnalyticsRules.Day> data=analytics.range(start,days);Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);int pages=(days+23)/24;
            for(int page=0;page<pages;page++){PdfDocument.Page doc=pdf.startPage(new PdfDocument.PageInfo.Builder(595,842,page+1).create());Canvas c=doc.getCanvas();p.setColor(0xff245840);p.setTypeface(Typeface.create("sans-serif",Typeface.BOLD));p.setTextSize(22);c.drawText("My Health | Recorded daily report",32,47,p);p.setColor(Color.DKGRAY);p.setTypeface(Typeface.create("sans-serif",Typeface.NORMAL));p.setTextSize(12);c.drawText(start+" to "+start.plusDays(days-1),32,68,p);p.setTextSize(10);c.drawText("Manual logs and food estimates. Missing values: --. Today may be incomplete.",32,88,p);c.drawText("Not a medical assessment. For private use; exported PDF is unencrypted.",32,103,p);
                int[] x={32,134,206,278,356,436,510};String[] titles={"Date","kcal","Protein g","Water ml","Bed hours","Weight kg","Energy /5"};p.setColor(0xff245840);p.setTypeface(Typeface.DEFAULT_BOLD);for(int j=0;j<x.length;j++)c.drawText(titles[j],x[j],130,p);p.setTypeface(Typeface.DEFAULT);
                for(int row=0;row<24;row++){int i=page*24+row;if(i>=days)break;int y=151+25*row;AnalyticsRules.Day d=data.get(i);if(row%2==0){p.setColor(0xffeff4ef);c.drawRect(28,y-15,567,y+6,p);}p.setColor(Color.BLACK);String[] vals={start.plusDays(i).toString(),f(d.kcal),f(d.protein),f(d.water),f(d.sleep/60),f(d.weight),f(d.energy)};for(int j=0;j<x.length;j++)c.drawText(vals[j],x[j],y,p);}
                p.setColor(Color.DKGRAY);c.drawText("Page "+(page+1)+" / "+pages,32,805,p);pdf.finishPage(doc);}
            try(OutputStream out=a.getContentResolver().openOutputStream(uri,"wt")){if(out==null)throw new IOException();pdf.writeTo(out);}post("PDF report saved");
        }catch(Exception e){post("PDF export failed; health records unchanged");}finally{if(pdf!=null)try{pdf.close();}catch(Exception ignored){}}},"myhealth-pdf").start();
    }
    void post(String message){a.runOnUiThread(()->{if(!a.isDestroyed()&&!a.isFinishing())a.toast(message);});}
}
