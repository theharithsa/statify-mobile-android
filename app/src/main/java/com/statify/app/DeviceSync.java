package com.statify.app;

import android.content.Context;
import android.content.SharedPreferences;
import com.google.firebase.functions.FirebaseFunctionsException;
import java.util.*;

/** Local policy for this installation. The server enforces the account limit and revocation. */
final class DeviceSync {
    static final String SAVES="sync.readings", WRITING="sync.writing", REMOTE="sync.writingRemote",
            BLOCKED="sync.deviceBlocked", REMOVED="sync.deviceRemoved";
    static final String PAGE="Saved & sync", DEVICES="Manage devices";
    static final int LIMIT=4;
    static final String TRUSTED="sync.approved.v1";

    private DeviceSync(){}

    // Sign-out clears reader data, but reinstalling creates a new sync installation.
    static synchronized String device(Context app,String uid){
        if(uid==null||uid.isEmpty())throw new IllegalStateException("Sign in again.");
        String name;
        try {
            byte[] digest=java.security.MessageDigest.getInstance("SHA-256").digest(uid.getBytes(java.nio.charset.StandardCharsets.UTF_8));
            name="sync.id."+java.util.Base64.getUrlEncoder().withoutPadding().encodeToString(digest);
        }catch(java.security.NoSuchAlgorithmException unavailable){throw new IllegalStateException(unavailable);}
        SharedPreferences install=app.getSharedPreferences("statify-installation",Context.MODE_PRIVATE);
        String id=install.getString(name,null);
        if(id==null){
            id=UUID.randomUUID().toString();
            if(!install.edit().putString(name,id).commit())throw new IllegalStateException();
        }
        return id;
    }

    static Map<String,Object> request(Context app,String uid, Map<String,Object> data){
        Map<String,Object> wire=new HashMap<>(data);
        wire.put("device",device(app,uid));
        return wire;
    }

    static boolean blocked(SharedPreferences prefs){
        return prefs.getBoolean(BLOCKED,false)||prefs.getBoolean(REMOVED,false);
    }

    static boolean active(SharedPreferences prefs,String flag){
        return !blocked(prefs)&&prefs.getBoolean(flag,false);
    }

    static void status(SharedPreferences prefs,Map<String,Object> response){
        if(!Integer.valueOf(LIMIT).equals(response.get("limit"))&&
                !Long.valueOf(LIMIT).equals(response.get("limit")))throw new IllegalArgumentException();
        if(!(response.get("deviceAllowed") instanceof Boolean)||!(response.get("removed") instanceof Boolean))
            throw new IllegalArgumentException();
        SharedPreferences.Editor edit=prefs.edit().putBoolean(BLOCKED,Boolean.FALSE.equals(response.get("deviceAllowed")))
                .putBoolean(REMOVED,Boolean.TRUE.equals(response.get("removed")));
        if(response.get("writing") instanceof String){
            String remote=(String)response.get("writing");
            edit.putString(REMOTE,remote);
            if("disabled".equals(remote)&&!WritingBackup.enabled(prefs))edit.putBoolean(WRITING,false);
        }
        edit.apply();
    }

    static void failure(SharedPreferences prefs,Exception error){
        if(!(error instanceof FirebaseFunctionsException))return;
        switch(((FirebaseFunctionsException)error).getCode()){
            case RESOURCE_EXHAUSTED:prefs.edit().putBoolean(BLOCKED,true).apply();break;
            case PERMISSION_DENIED:prefs.edit().putBoolean(REMOVED,true).apply();break;
            default:break;
        }
    }
    static String explanation(SharedPreferences prefs){
        return prefs.getBoolean(REMOVED,false)
                ?"This phone was removed. Link it again to resume sync."
                :"Four devices are linked. Remove an old device to sync this phone.";
    }
}
