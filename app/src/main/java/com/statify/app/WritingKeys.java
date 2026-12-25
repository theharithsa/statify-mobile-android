package com.statify.app;

import android.content.SharedPreferences;
import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;
import java.security.*;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.*;
import javax.crypto.*;
import javax.crypto.spec.*;

/** Local keys never leave Android Keystore. A separate recovery key belongs to the reader. */
final class WritingKeys {
    private static final String DEVICE="writing.device", ROOT="statify.writing.";
    private static final String PROVIDER="AndroidKeyStore";
    private static KeyStore store() throws Exception {
        KeyStore keys=KeyStore.getInstance(PROVIDER);
        keys.load(null);
        return keys;
    }
    static SecretKey generate(String alias,long until) throws Exception {
        KeyGenParameterSpec.Builder spec=new KeyGenParameterSpec.Builder(ROOT+alias,
                KeyProperties.PURPOSE_ENCRYPT|KeyProperties.PURPOSE_DECRYPT)
                .setKeySize(256).setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE);
        if(until>0)spec.setKeyValidityEnd(new Date(until));
        KeyGenerator gen=KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES,PROVIDER);
        gen.init(spec.build());
        return gen.generateKey();
    }
    static SecretKey read(String alias) throws Exception {
        SecretKey key=(SecretKey)store().getKey(ROOT+alias,null);
        if(key==null)throw new GeneralSecurityException();
        return key;
    }
    static synchronized SecretKey device(SharedPreferences data) throws Exception {
        String alias=data.getString(DEVICE,null);
        if(alias!=null)return read(alias);
        alias=UUID.randomUUID().toString();
        SecretKey key=generate(alias,0);
        if(!data.edit().putString(DEVICE,alias).commit()){
            data.edit().remove(DEVICE).apply();
            forget(alias);
            throw new GeneralSecurityException();
        }
        return key;
    }
    static void forget(String alias){
        try { store().deleteEntry(ROOT+alias); }catch(Exception unavailable){ /* deadline remains enforced */ }
    }
    static void forgetLocal(SharedPreferences prefs){
        String local=prefs.getString(DEVICE,null);
        if(local!=null)forget(local);
        for(String name:prefs.getAll().keySet())if(name.startsWith(ReleasedWriting.PREFIX))forget(name);
    }
    static String bind(SharedPreferences data,String name){
        return "statify.local.1/"+data.getString("uid","")+"/"+name;
    }
    static String newRecoveryKey(){
        byte[] bytes=new byte[32];
        new SecureRandom().nextBytes(bytes);
        try{return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);}
        finally{Arrays.fill(bytes,(byte)0);}
    }
    static SecretKey recovery(String code) throws GeneralSecurityException {
        if(!code.matches("[A-Za-z0-9_-]{43}"))throw new GeneralSecurityException();
        byte[] raw=Base64.getUrlDecoder().decode(code);
        try{
            if(!Base64.getUrlEncoder().withoutPadding().encodeToString(raw).equals(code))throw new GeneralSecurityException();
            return new SecretKeySpec(raw,"AES");
        }finally{Arrays.fill(raw,(byte)0);}
    }
    static String seal(SecretKey key,String aad,String value) throws Exception {
        Cipher cipher=Cipher.getInstance("AES/GCM/NoPadding");
        cipher.init(Cipher.ENCRYPT_MODE,key);
        cipher.updateAAD(aad.getBytes(StandardCharsets.UTF_8));
        byte[] nonce=cipher.getIV();
        if(nonce.length!=12)throw new GeneralSecurityException();
        byte[] encrypted=cipher.doFinal(value.getBytes(StandardCharsets.UTF_8));
        return Base64.getEncoder().encodeToString(ByteBuffer.allocate(encrypted.length+13)
                .put((byte)1).put(nonce).put(encrypted).array());
    }
    static String open(SecretKey key,String aad,String value) throws Exception {
        byte[] bytes=Base64.getDecoder().decode(value);
        if(bytes.length<29||bytes[0]!=1)throw new GeneralSecurityException();
        Cipher cipher=Cipher.getInstance("AES/GCM/NoPadding");
        cipher.init(Cipher.DECRYPT_MODE,key,new GCMParameterSpec(128,bytes,1,12));
        cipher.updateAAD(aad.getBytes(StandardCharsets.UTF_8));
        return new String(cipher.doFinal(bytes,13,bytes.length-13),StandardCharsets.UTF_8);
    }
}
