package com.statify.app;

import java.text.DateFormat;
import java.util.*;
import android.view.View;
import android.widget.TextView;

/** Device handles are server aliases. Never display a token or send a hardware identifier. */
final class DeviceSettings {
    private final MainActivity host;
    private final LiveClient client;
    private final String reader;
    private final View page;
    private boolean pending;

    DeviceSettings(MainActivity a){
        host=a;client=a.live.client;reader=client.uid();page=a.body;
    }
    private boolean here(){
        return !host.isDestroyed()&&!host.isFinishing()&&host.body==page&&DeviceSync.DEVICES.equals(host.page)
                &&client.active()&&reader.equals(client.uid())&&Agreement.current(client.prefs);
    }
    void show(){
        load("syncDevices",null);
    }
    private void load(String op,String target){
        if(!here()||pending)return;
        pending=true;
        TextView progress=host.label("Checking devices…",16,host.MUTED,22);
        client.devices(host,op,target).addOnCompleteListener(result->{
            pending=false;
            if(!here())return;
            if(!result.isSuccessful()){
                progress.setText("Couldn’t check devices. Reconnect or verify your Google account to try again.");
                host.button("Retry",false,12,()->host.draw(0));
                return;
            }
            try{
                Map<String,Object> data=result.getResult();
                DeviceSync.status(client.prefs,data);
                if(!"syncDevices".equals(op)){
                    if(!DeviceSync.blocked(client.prefs))host.syncSaves();
                    host.draw(0);
                    return;
                }
                List<?> list=(List<?>)data.get("devices");
                if(list==null||list.size()>DeviceSync.LIMIT)throw new IllegalArgumentException();
                progress.setText(list.size()+" of "+DeviceSync.LIMIT+" devices linked");
                if(!Boolean.TRUE.equals(data.get("linked"))&&list.size()<DeviceSync.LIMIT){
                    host.button("Link this phone",true,14,()->load("syncLink",null));
                }
                host.label("Removing a device stops sync there. Copies on that phone stay there. Verify your Google account to make a change.",15,host.MUTED,14);
                int n=0;
                for(Object raw:list){
                    Map<?,?> row=(Map<?,?>)raw;
                    String handle=UUID.fromString((String)row.get("id")).toString();
                    Date added=new Date(((Number)row.get("addedAt")).longValue());
                    DateFormat format=DateFormat.getDateTimeInstance(DateFormat.MEDIUM,DateFormat.SHORT);
                    String title=Boolean.TRUE.equals(row.get("current"))?"This phone":"Device "+(++n);
                    host.label(title,18,host.INK,22);
                    host.label("Linked "+format.format(added),14,host.MUTED,4);
                    host.option("Remove device","",()->host.confirmRemoval("Remove "+title.toLowerCase(Locale.ROOT)+"?",
                            "This device will stop syncing. Other devices can still access your saves. Rotate the writing key if you lost this phone.",
                            ()->load("syncRemove",handle)));
                }
            }catch(RuntimeException invalid){progress.setText("Couldn’t verify the device list. Please try again.");}
        });
    }
}
