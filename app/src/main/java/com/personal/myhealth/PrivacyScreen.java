package com.personal.myhealth;

import android.app.AlertDialog;
import android.content.Intent;
import android.net.Uri;
import android.text.InputType;
import android.widget.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;

final class PrivacyScreen {
    static final int EXPORT=204, IMPORT=205;
    final MainActivity a;
    PrivacyScreen(MainActivity a){this.a=a;}
    void panel(){LinearLayout l=a.panel();a.headline(l,"Privacy & protected backup");
        a.button(l,a.lockEnabled()?"Disable app lock":"Enable app lock",()->a.authenticate(a.lockEnabled()?2:1));
        if(a.lockEnabled())a.button(l,"Lock now",()->{a.unlocked=false;a.recreate();});
        a.label(l,"Uses your existing Android device credential or supported fingerprint. When you leave the app, open it again and unlock. Unsaved forms may close. File picker results require unlocking on return. Keep your Android screen lock configured. This is access control, not encryption of live records or notification previews.");
        Switch secure=new Switch(a);secure.setText("Block screenshots and screen sharing");secure.setTextColor(a.ink);secure.setChecked(a.p.getBoolean("private_screen",false));l.addView(secure);secure.setOnCheckedChangeListener((v,b)->{a.p.edit().putBoolean("private_screen",b).apply();a.applyPrivacy();});
        a.label(l,"Screen protection is optional; it does not encrypt the live app database or hide system notifications.");
        a.button(l,"Create encrypted backup",()->pick(EXPORT));a.button(l,"Restore encrypted backup",()->pick(IMPORT));
        a.label(l,"Password-protected AES-256-GCM backup. Use a unique passphrase of at least 12 characters and store it safely. Without it the backup cannot be recovered. Choose a local folder. Restore adds missing fields only.");
        a.button(l,"Text size",()->new AlertDialog.Builder(a).setTitle("App text size").setSingleChoiceItems(new String[]{"Standard","Larger","Extra large"},Math.max(0,Math.min(2,a.number("font_level",0))),(dialog,which)->{a.p.edit().putInt("font_level",which).apply();dialog.dismiss();a.show("Profile");}).setNegativeButton("Cancel",null).show());
        a.label(l,"Android system font scaling remains active. Some system controls follow their own settings.");
    }
    void pick(int request){try{Intent i=new Intent(request==EXPORT?Intent.ACTION_CREATE_DOCUMENT:Intent.ACTION_OPEN_DOCUMENT).setType(request==EXPORT?"application/octet-stream":"*/*").addCategory(Intent.CATEGORY_OPENABLE);if(request==EXPORT)i.putExtra(Intent.EXTRA_TITLE,"MyHealth-"+a.today()+".mhenc");a.startActivityForResult(i,request);}catch(Exception e){a.toast("File picker unavailable");}}
    void result(int request,Uri uri){boolean save=request==EXPORT;LinearLayout form=a.column();form.setPadding(a.dp(20),a.dp(4),a.dp(20),a.dp(8));EditText first=a.input(form,save?"New backup passphrase (12+ characters)":"Backup passphrase","",InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_VARIATION_PASSWORD);EditText again=save?a.input(form,"Confirm passphrase","",InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_VARIATION_PASSWORD):null;
        AlertDialog dialog=new AlertDialog.Builder(a).setTitle(save?"Encrypt backup":"Unlock backup").setView(form).setNegativeButton("Cancel",null).setPositiveButton(save?"Encrypt":"Read",null).create();
        dialog.setOnShowListener(x->dialog.getButton(android.content.DialogInterface.BUTTON_POSITIVE).setOnClickListener(v->{char[] pass=new char[first.length()];first.getText().getChars(0,first.length(),pass,0);boolean match=true;if(save){char[] other=new char[again.length()];again.getText().getChars(0,again.length(),other,0);match=Arrays.equals(pass,other);Arrays.fill(other,'\0');}if(pass.length<(save?12:1)||pass.length>256||!match){Arrays.fill(pass,'\0');first.setError("Check passphrase length and confirmation");return;}first.setText("");if(again!=null)again.setText("");dialog.dismiss();work(save,uri,pass);}));dialog.show();}
    void work(boolean save,Uri uri,char[] pass){a.toast(save?"Encrypting backup…":"Reading backup…");new Thread(()->{byte[] plain=null;try{if(save){plain=HealthBackup.exportData(a.p).getBytes(StandardCharsets.UTF_8);byte[] encrypted=BackupCrypto.encrypt(plain,pass);try(OutputStream out=a.getContentResolver().openOutputStream(uri,"wt")){if(out==null)throw new IOException();out.write(encrypted);}post(()->a.toast("Encrypted backup saved"));}else{byte[] data=read(uri);plain=BackupCrypto.decrypt(data,pass);Map<String,Object> records=HealthBackup.parse(new String(plain,StandardCharsets.UTF_8));post(()->confirm(records));}}catch(Exception e){post(()->a.toast(save?"Backup failed; existing data unchanged":"Wrong passphrase, damaged file or unsupported backup; no data changed"));}finally{Arrays.fill(pass,'\0');if(plain!=null)Arrays.fill(plain,(byte)0);}},"myhealth-backup").start();}
    byte[] read(Uri uri)throws IOException{try(InputStream in=a.getContentResolver().openInputStream(uri);ByteArrayOutputStream out=new ByteArrayOutputStream()){if(in==null)throw new IOException();byte[] buf=new byte[8192];int n;while((n=in.read(buf))!=-1){if(out.size()+n>BackupCrypto.LIMIT+BackupCrypto.OVERHEAD)throw new IOException();out.write(buf,0,n);}return out.toByteArray();}}
    void post(Runnable r){a.runOnUiThread(()->{if(!a.isFinishing()&&!a.isDestroyed())r.run();});}
    void confirm(Map<String,Object> records){int missing=0;for(String k:records.keySet())if(!a.p.contains(k))missing++;new AlertDialog.Builder(a).setTitle("Restore missing fields?").setMessage(missing+" candidate fields. Existing fields and days will not be overwritten. Reminder settings may be restored.").setNegativeButton("Cancel",null).setPositiveButton("Restore",(d,w)->{int count=HealthBackup.restoreMissing(a.p,records);if(count<0){a.toast("Restore failed");return;}ReminderReceiver.all(a);a.applyPrivacy();a.toast(count+" fields restored");a.show("Profile");}).show();}
}
