package com.personal.myhealth;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.speech.*;
import android.widget.EditText;
import android.widget.TextView;
import java.util.ArrayList;

/** One-shot on-device recognition only; no cloud recognizer or silent fallback. */
final class LocalVoice implements RecognitionListener {
    static final int REQUEST=732;
    final MainActivity a; final EditText input; final TextView status;
    SpeechRecognizer recognizer; boolean closed;
    LocalVoice(MainActivity a,EditText input,TextView status){this.a=a;this.input=input;this.status=status;}
    boolean active(){return !closed&&!a.isFinishing()&&!a.isDestroyed()&&a.voice==this&&"Text food".equals(a.page)&&input.isAttachedToWindow()&&(!a.lockEnabled()||a.unlocked);}
    void request(){if(!active())return;if(Build.VERSION.SDK_INT<31||!SpeechRecognizer.isOnDeviceRecognitionAvailable(a)){status.setText("On-device speech unavailable. Type the meal instead.");return;}if(a.checkSelfPermission(Manifest.permission.RECORD_AUDIO)!=PackageManager.PERMISSION_GRANTED){a.requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO},REQUEST);return;}start();}
    void start(){if(!active()||a.checkSelfPermission(Manifest.permission.RECORD_AUDIO)!=PackageManager.PERMISSION_GRANTED)return;if(recognizer!=null){status.setText("Already listening; tap cancel to stop.");return;}try{recognizer=SpeechRecognizer.createOnDeviceSpeechRecognizer(a);recognizer.setRecognitionListener(this);Intent i=new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,RecognizerIntent.LANGUAGE_MODEL_FREE_FORM).putExtra(RecognizerIntent.EXTRA_LANGUAGE,"en-IN").putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE,true).putExtra(RecognizerIntent.EXTRA_MAX_RESULTS,1);status.setText("Listening… speak one meal.");recognizer.startListening(i);}catch(RuntimeException e){finish("Offline speech not available. Type instead.");}}
    void dispose(){closed=true;release();}
    void release(){SpeechRecognizer r=recognizer;recognizer=null;if(r!=null){try{r.cancel();}catch(RuntimeException ignored){}try{r.destroy();}catch(RuntimeException ignored){}}}
    void finish(String message){if(active())status.setText(message);closed=true;release();}
    @Override public void onReadyForSpeech(Bundle b){}
    @Override public void onBeginningOfSpeech(){}
    @Override public void onRmsChanged(float x){}
    @Override public void onBufferReceived(byte[] b){}
    @Override public void onEndOfSpeech(){if(active())status.setText("Recognizing locally…");}
    @Override public void onError(int error){finish("Voice unavailable or no speech recognized. Type instead (code "+error+").");}
    @Override public void onResults(Bundle b){if(active()){ArrayList<String> values=b.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);if(values!=null&&!values.isEmpty()){input.setText(values.get(0));input.setSelection(input.length());finish("Transcript ready. Correct quantities and separators, then review before saving.");return;}}finish("No transcript. Type instead.");}
    @Override public void onPartialResults(Bundle b){}
    @Override public void onEvent(int type,Bundle b){}
}
