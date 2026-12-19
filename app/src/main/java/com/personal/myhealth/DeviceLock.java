package com.personal.myhealth;

import android.app.Activity;
import android.app.KeyguardManager;
import android.content.Intent;
import android.hardware.biometrics.BiometricManager;
import android.hardware.biometrics.BiometricPrompt;
import android.os.Build;
import android.os.CancellationSignal;

/** Uses the OS authenticator. No custom PIN or biometric data is stored. */
final class DeviceLock {
    static final int REQUEST=290;
    static boolean available(Activity a){
        KeyguardManager k=a.getSystemService(KeyguardManager.class);
        return k!=null&&k.isDeviceSecure();
    }
    static void request(MainActivity a){
        if(!available(a)){a.authFinished(false,"Set up a secure screen lock in Android Settings first.");return;}
        try{
            if(Build.VERSION.SDK_INT>=30){
                BiometricManager manager=a.getSystemService(BiometricManager.class);
                int flags=BiometricManager.Authenticators.BIOMETRIC_STRONG|BiometricManager.Authenticators.DEVICE_CREDENTIAL;
                if(manager!=null&&manager.canAuthenticate(flags)==BiometricManager.BIOMETRIC_SUCCESS){
                    CancellationSignal signal=new CancellationSignal();
                    a.lockCancellation=signal;
                    new BiometricPrompt.Builder(a).setTitle("My Health")
                        .setSubtitle("Confirm your identity")
                        .setAllowedAuthenticators(flags).build()
                        .authenticate(signal,a.getMainExecutor(),new BiometricPrompt.AuthenticationCallback(){
                            @Override public void onAuthenticationSucceeded(BiometricPrompt.AuthenticationResult result){a.authFinished(true,"");}
                            @Override public void onAuthenticationError(int code,CharSequence message){a.authFinished(false,message.toString());}
                        });
                    return;
                }
            }
            // Device credential fallback for Android 8–10 and unavailable biometric hardware.
            KeyguardManager k=a.getSystemService(KeyguardManager.class);
            Intent i=k.createConfirmDeviceCredentialIntent("My Health","Confirm your screen lock");
            if(i==null){a.authFinished(false,"Device authentication unavailable");return;}
            a.startActivityForResult(i,REQUEST);
        }catch(RuntimeException e){a.authFinished(false,"Device authentication unavailable. Check Android screen lock settings.");}
    }
}
