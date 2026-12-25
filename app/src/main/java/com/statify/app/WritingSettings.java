package com.statify.app;

import android.app.AlertDialog;
import android.os.Build;
import android.text.InputType;
import android.view.View;
import android.view.WindowManager;
import android.view.inputmethod.EditorInfo;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.util.List;

/** Recovery codes and released words never enter navigation arguments, saved state or telemetry. */
final class WritingSettings {
    private final MainActivity host;
    private final WritingBackup sync;
    private final String reader;

    WritingSettings(MainActivity a){
        host=a;
        reader=a.live.client.uid();
        sync=a.live.client.writingBackup;
    }
    private boolean here(){
        return !host.isDestroyed()&&!host.isFinishing()&&WritingBackup.PAGE.equals(host.page)
                &&host.live.client.active()&&reader.equals(host.live.client.uid());
    }
    private void copy(String text){host.label(text,16,host.MUTED,12);}
    void draw(){
        boolean on=WritingBackup.enabled(host.prefs);
        host.label("Private writing",24,host.INK,24);
        copy("Kept notes are encrypted on this phone. Anyone who can open your signed-in app can read them in Saved.");
        host.divider(20);
        if(on||sync.pending()||OnlineLibrary.backupAvailable()){
            backupControls(on);
            host.divider(22);
        }
        host.label("Let it go",21,host.INK,22);
        copy("Released words stay out of Saved and backup. For 24 hours you can recover them on this phone. Delete now ends recovery early.");
        List<String> releases=ReleasedWriting.clean(host,host.prefs);
        if(releases.isEmpty())copy("Nothing to recover.");
        for(String name:releases){
            long left=ReleasedWriting.deadline(name)-System.currentTimeMillis();
            long mins=Math.max(1,(left+59999)/60000);
            String remaining=mins>=60?(mins/60)+" h "+(mins%60)+" min":mins+" min";
            host.label(remaining+" left",17,host.INK,22);
            host.option("Restore to Saved","",()->{
                if(!here())return;
                if(host.pauses.restoreReleased(name,System.currentTimeMillis())){
                    sync.retry();
                    status("Restored to Saved.");
                }else status("Couldn’t restore. Check the time or look for a newer note in Saved.");
            });
            host.option("Delete now","",()->host.confirmRemoval("End recovery now?",
                    "These words will be removed from this phone.",()->{
                        ReleasedWriting.erase(host.prefs,name);
                        status("Recovery ended.");
                    }));
        }
        if(!releases.isEmpty()){
            View view=host.body;
            view.postDelayed(()->{if(here()&&view==host.body)host.draw(0);},
                    Math.max(100,Math.min(60000,ReleasedWriting.deadline(releases.get(0))-System.currentTimeMillis())));
        }
        if(!on&&!sync.pending()&&!OnlineLibrary.backupAvailable()){
            host.divider(22);
            host.option("Already have a recovery key?","",()->{
                if(!here())return;
                new AlertDialog.Builder(host)
                        .setTitle("Existing encrypted backup")
                        .setMessage("Restoring needs your saved key and turns on backup for kept writing on this phone. Deleting the cloud copy leaves notes on this device.")
                        .setPositiveButton("Restore",(dialog,index)->{if(here())enter("restore");})
                        .setNeutralButton("Delete copy",(dialog,index)->{if(here())deleteBackup();})
                        .setNegativeButton("Cancel",null).show();
            });
        }
        host.space();
    }
    private void backupControls(boolean on){
        host.label(on?"Encrypted backup on":"Encrypted backup off",20,host.INK,20);
        copy("Backup sends kept notes, their dates and the related thoughts to your account, encrypted here first. Statify can see the account, size and timing, but never receives the key.");
        copy("Keep your key somewhere safe outside Statify. You’ll need it after signing out or changing phones. We can’t recover it.");
        if(sync.pending()){
            copy("A change is pending. A previous cloud copy may still exist. Reconnect before signing out. If you changed keys, keep both until you see confirmation.");
            host.button("Retry backup",true,18,()->run("sync",""));
        }else if(on){
            host.option("Rotate recovery key","",()->enter("rotate"));
        }else host.button("Generate recovery key",true,18,()->enter("create"));
        host.option("Restore with a key","",()->enter("restore"));
        host.option("Delete cloud backup","",this::deleteBackup);
    }
    private void deleteBackup(){
        host.confirmRemoval("Delete your encrypted backup?",
                "This turns off backup and removes the latest cloud copy, including changes from other phones. Notes on this phone stay in Saved.",
                ()->run("delete",""));
    }
    private void status(String text){
        if(!here())return;
        host.live.message=text;
        host.draw(0);
    }
    private void run(String action,String code){
        if(!here())return;
        status("Checking your backup…");
        sync.run(action,code,this::status);
    }
    private void enter(String action){
        if(!here())return;
        boolean restore="restore".equals(action);
        String code=restore?"":WritingKeys.newRecoveryKey();
        LinearLayout box=host.column();
        int padding=host.dp(24);
        box.setPadding(padding,padding,padding,0);
        TextView copy=host.type(restore?"Enter your saved key. This enables backup for kept notes on this phone. A different note for the same thought won’t be overwritten.":
                "Write down this key. You’ll see it only once. Enter it below to confirm you saved it. Only you can restore a backup with it.",16,host.INK,false);
        box.addView(copy);
        if(!restore){
            TextView key=host.type(code,19,host.INK,true);
            key.setTypeface(android.graphics.Typeface.MONOSPACE);
            key.setPadding(0,padding,0,padding);
            key.setSaveEnabled(false);
            key.setImportantForAutofill(View.IMPORTANT_FOR_AUTOFILL_NO_EXCLUDE_DESCENDANTS);
            box.addView(key);
        }
        EditText input=new EditText(host);
        input.setTextColor(host.INK);
        input.setHintTextColor(host.MUTED);
        input.setHint("Recovery key");
        input.setSingleLine(true);
        input.setInputType(InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_VARIATION_PASSWORD|InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        input.setImeOptions(EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING|EditorInfo.IME_FLAG_NO_EXTRACT_UI);
        input.setSaveEnabled(false);
        input.setSaveFromParentEnabled(false);
        input.setImportantForAutofill(View.IMPORTANT_FOR_AUTOFILL_NO_EXCLUDE_DESCENDANTS);
        if(Build.VERSION.SDK_INT>=30)box.setImportantForContentCapture(View.IMPORTANT_FOR_CONTENT_CAPTURE_NO_EXCLUDE_DESCENDANTS);
        box.addView(input);
        android.widget.ScrollView scroll=new android.widget.ScrollView(host);
        scroll.addView(box);
        AlertDialog dialog=new AlertDialog.Builder(host,host.dark?android.R.style.Theme_Material_Dialog_Alert:
                android.R.style.Theme_Material_Light_Dialog_Alert)
                .setTitle(restore?"Restore writing":"Your new recovery key").setView(scroll)
                .setNegativeButton("Cancel",null)
                .setPositiveButton(restore?"Restore & back up":"rotate".equals(action)?"Rotate key":"Turn on backup",null).create();
        dialog.getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
        dialog.setOnDismissListener(d->input.getText().clear());
        dialog.show();
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v->{
            String typed=input.getText().toString().trim();
            if(!restore&&!code.equals(typed)){input.setError("Enter the key shown above.");return;}
            try{WritingKeys.recovery(typed);}catch(Exception bad){input.setError("Check all 43 characters.");return;}
            dialog.dismiss();
            run(action,typed);
        });
    }
}
