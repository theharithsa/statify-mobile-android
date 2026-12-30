package com.statify.app;

import android.content.Context;
import android.content.SharedPreferences;
import java.util.UUID;

/**
 * A signed-out phone retains only a Keystore-wrapped backup key. The reader database,
 * local note key, grants and released writing are never part of this handoff.
 */
final class WritingReturn {
    private final SharedPreferences store;
    private final String slot, aad;

    WritingReturn(Context app,String user){
        store=app.getSharedPreferences("statify-installation",Context.MODE_PRIVATE);
        slot="return.v1."+DeviceSync.device(app,user);
        aad="statify.return.1/"+user+"/"+slot;
    }

    private String alias(){return store.getString(slot+".alias","");}

    void save(String recovery) throws Exception {
        String previous=alias();
        String next="return."+UUID.randomUUID();
        boolean stored=false;
        try{
            String wrapped=WritingKeys.seal(WritingKeys.generate(next,0),aad,recovery);
            stored=store.edit().putString(slot+".alias",next).putString(slot,wrapped).commit();
            if(!stored)throw new IllegalStateException();
        }finally{
            if(!stored)WritingKeys.forget(next);
        }
        if(!previous.isEmpty())WritingKeys.forget(previous);
    }

    boolean available(){return store.contains(slot);}

    String read(){
        String name=alias();
        if(name.isEmpty())return "";
        try{return WritingKeys.open(WritingKeys.read(name),aad,store.getString(slot,""));}
        catch(Exception unavailable){return "";} // Manual recovery remains available.
    }

    void forget(){
        String name=alias();
        if(!name.isEmpty())WritingKeys.forget(name);
        store.edit().remove(slot+".alias").remove(slot).apply();
    }
}
