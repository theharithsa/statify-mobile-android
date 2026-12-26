package com.statify.app;

import java.text.DateFormat;
import java.util.*;
import android.view.View;
import android.widget.TextView;
import android.widget.LinearLayout;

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
                if("syncDevices".equals(op))DeviceSync.failure(client.prefs,result.getException());
                if(client.prefs.getBoolean(DeviceSync.REMOVED,false)){
                    progress.setText("This phone can’t sync. Sign out and choose Link device on the welcome screen.");
                    return;
                }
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
                if(!Boolean.TRUE.equals(data.get("linked"))||DeviceSync.blocked(client.prefs)){
                    progress.setText("This phone is no longer linked. Sign out and choose Link device on the welcome screen.");
                    return;
                }
                progress.setText(list.size()+" of "+DeviceSync.LIMIT+" devices linked");
                progress.setTextSize(14);
                if(list.size()<DeviceSync.LIMIT){
                    String revision=data.get("revision") instanceof String?(String)data.get("revision"):"";
                    host.button("Link device",true,16,()->PhoneLink.scan(host,revision));
                    host.label("On your new phone, choose Link device before signing in. Scan its code here.",14,host.MUTED,12);
                }else host.label("Remove another device before linking a new one.",14,host.MUTED,12);
                host.label("Linked devices",16,host.INK,26);
                int n=0;
                for(boolean first:new boolean[]{true,false})for(Object raw:list){
                    Map<?,?> row=(Map<?,?>)raw;
                    boolean mine=Boolean.TRUE.equals(row.get("current"));
                    if(mine!=first)continue;
                    String handle=UUID.fromString((String)row.get("id")).toString();
                    boolean primary=Boolean.TRUE.equals(row.get("primary"));
                    Date added=new Date(((Number)row.get("addedAt")).longValue());
                    String title=mine?"This phone":primary?"Primary phone":"Phone "+(++n);
                    boolean removable=!mine;
                    LinearLayout line=host.row(0);
                    line.setMinimumHeight(host.dp(68));
                    Glyph phone=new Glyph(host,"M8 2H16Q18 2 18 4V20Q18 22 16 22H8Q6 22 6 20V4Q6 2 8 2ZM11 19H13",host.INK,22);
                    line.addView(phone,host.dp(24),host.dp(48));
                    LinearLayout names=host.column();
                    names.setPadding(host.dp(14),host.dp(10),host.dp(8),host.dp(10));
                    names.addView(host.type(title+(mine&&primary?" · Primary":""),15,host.INK,true));
                    TextView date=host.type("Linked "+DateFormat.getDateTimeInstance(DateFormat.MEDIUM,DateFormat.SHORT).format(added),13,host.MUTED,false);
                    date.setPadding(0,host.dp(3),0,0);names.addView(date);
                    host.flex(line,names);
                    if(removable){
                        line.addView(new Glyph(host,Surface.RIGHT,host.MUTED,16),host.dp(14),host.dp(24));
                        line.setContentDescription("Remove "+title+", "+date.getText());
                        host.click(line,()->new android.app.AlertDialog.Builder(host,host.dark?
                            android.R.style.Theme_Material_Dialog_Alert:android.R.style.Theme_Material_Light_Dialog_Alert)
                            .setTitle("Remove "+title.toLowerCase(Locale.ROOT)+"?").setMessage(
                            (primary?"This phone will become primary. ":"")+
                            "Sync will stop on that phone. Copies already there stay there. Rotate your writing key if the phone is lost.")
                            .setNegativeButton("Cancel",null)
                            .setPositiveButton("Remove device",(dialog,i)->load("syncRemove",handle)).show());
                    }
                    host.divider(0);
                }
            }catch(RuntimeException invalid){progress.setText("Couldn’t verify the device list. Please try again.");}
        });
    }
}
