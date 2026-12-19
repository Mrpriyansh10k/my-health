package com.personal.myhealth;

import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.util.Arrays;
import javax.crypto.Cipher;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.PBEKeySpec;
import javax.crypto.spec.SecretKeySpec;

/** Portable password-protected backup. Header is authenticated; password is not stored. */
final class BackupCrypto {
    private static final byte[] MAGIC="MHENC001".getBytes(StandardCharsets.US_ASCII);
    static final int LIMIT=4*1024*1024, HEADER=36, OVERHEAD=HEADER+16;
    private static final int ITERATIONS=600000;
    private static final SecureRandom RNG=new SecureRandom();
    private static Cipher cipher(int mode,char[] password,byte[] salt,byte[] iv,byte[] header)throws Exception{
        PBEKeySpec spec=new PBEKeySpec(password,salt,ITERATIONS,256);byte[] key=null;
        try{key=SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded();Cipher c=Cipher.getInstance("AES/GCM/NoPadding");c.init(mode,new SecretKeySpec(key,"AES"),new GCMParameterSpec(128,iv));c.updateAAD(header);return c;}
        finally{spec.clearPassword();if(key!=null)Arrays.fill(key,(byte)0);}
    }
    static byte[] encrypt(byte[] plain,char[] password)throws Exception{
        if(plain.length>LIMIT||password.length<12||password.length>256)throw new IllegalArgumentException("Invalid backup size or password");
        byte[] salt=new byte[16],iv=new byte[12];RNG.nextBytes(salt);RNG.nextBytes(iv);
        byte[] header=ByteBuffer.allocate(HEADER).put(MAGIC).put(salt).put(iv).array();byte[] ct=cipher(Cipher.ENCRYPT_MODE,password,salt,iv,header).doFinal(plain);
        return ByteBuffer.allocate(header.length+ct.length).put(header).put(ct).array();
    }
    static byte[] decrypt(byte[] bytes,char[] password)throws Exception{
        if(bytes.length<OVERHEAD||bytes.length>LIMIT+OVERHEAD||password.length<1||password.length>256)throw new IllegalArgumentException("Invalid backup");
        byte[] header=Arrays.copyOfRange(bytes,0,HEADER);if(!Arrays.equals(MAGIC,Arrays.copyOfRange(header,0,8)))throw new IllegalArgumentException("Unsupported backup");
        return cipher(Cipher.DECRYPT_MODE,password,Arrays.copyOfRange(header,8,24),Arrays.copyOfRange(header,24,36),header).doFinal(bytes,HEADER,bytes.length-HEADER);
    }
}
