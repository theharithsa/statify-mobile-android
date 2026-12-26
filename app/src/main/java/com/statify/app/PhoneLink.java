package com.statify.app;

import android.app.AlertDialog;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.os.Build;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;
import android.widget.*;
import androidx.lifecycle.Lifecycle;
import androidx.lifecycle.LifecycleEventObserver;
import com.google.android.gms.tasks.Tasks;
import java.util.concurrent.Executors;
import java.util.concurrent.ExecutorService;

/** The requesting phone shows a short-lived public request before account selection. */
final class PhoneLink {
    static final ExecutorService IO=Executors.newSingleThreadExecutor();
    private PhoneLink(){}
    private static boolean ready(MainActivity a){
        return !a.isFinishing()&&!a.isDestroyed()&&Agreement.current(a.prefs)&&!a.live.ending
                &&a.getLifecycle().getCurrentState().isAtLeast(Lifecycle.State.RESUMED);
    }
    private static boolean welcome(MainActivity a){
        return ready(a)&&MainActivity.WELCOME.equals(a.page)&&!a.live.busy&&!a.live.client.active();
    }
    private static AlertDialog.Builder builder(MainActivity a){
        return new AlertDialog.Builder(a,a.dark?android.R.style.Theme_Material_Dialog_Alert:
                android.R.style.Theme_Material_Light_Dialog_Alert);
    }
    static void show(MainActivity a){
        if(!welcome(a)||a.linking)return;
        a.linking=true;
        int size=Math.max(320,Math.min(960,a.dp(272)));
        Tasks.call(IO,()->new Request(size)).addOnCompleteListener(task->{
            a.linking=false;
            if(!task.isSuccessful()){if(welcome(a))a.toast("Couldn’t create a code. Try again.");return;}
            Request request=task.getResult();
            if(!welcome(a)){request.link.close();return;}
            request.display(a);
        });
    }
    private static final class Request {
        final LinkEnvelope link;
        final Bitmap bitmap;
        boolean sent;
        Request(int size)throws Exception{
            link=LinkEnvelope.create();
            bitmap=KeyTransfer.render(link.qr(),size);
        }
        void display(MainActivity a){
            LinearLayout form=a.column();
            int side=a.dp(22);
            form.setPadding(side,side,side,a.dp(6));
            form.addView(a.type("Link this phone",22,a.INK,true));
            TextView copy=a.type("On your linked phone, open Settings → Saved & sync → Manage devices. Tap Link device, scan this code and approve.",15,a.MUTED,false);
            copy.setPadding(0,a.dp(10),0,a.dp(16));form.addView(copy);
            ImageView image=new ImageView(a);
            image.setContentDescription("Statify device linking code");
            image.setImageBitmap(bitmap);
            form.addView(image,new LinearLayout.LayoutParams(-1,a.dp(218)));
            TextView hint=a.type("Expires in 3 minutes. Once approved, sign in with the same Google account.",14,a.MUTED,false);
            hint.setGravity(Gravity.CENTER);hint.setPadding(0,a.dp(14),0,a.dp(14));form.addView(hint);
            TextView go=a.type("Continue with Google",15,a.PAPER,true);
            go.setGravity(Gravity.CENTER);go.setPadding(a.dp(18),a.dp(12),a.dp(18),a.dp(12));
            go.setMinimumHeight(a.dp(48));go.setBackground(a.capsule(a.INK,0));form.addView(go);
            TextView cancel=a.type("Cancel",15,a.INK,false);
            cancel.setMinimumHeight(a.dp(48));cancel.setGravity(Gravity.CENTER);form.addView(cancel);
            ScrollView scroll=new ScrollView(a);
            scroll.setImportantForAutofill(View.IMPORTANT_FOR_AUTOFILL_NO_EXCLUDE_DESCENDANTS);
            if(Build.VERSION.SDK_INT>=30)scroll.setImportantForContentCapture(View.IMPORTANT_FOR_CONTENT_CAPTURE_NO_EXCLUDE_DESCENDANTS);
            scroll.setSaveFromParentEnabled(false);scroll.addView(form);
            AlertDialog dialog=builder(a).setView(scroll).create();
            dialog.getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
            LifecycleEventObserver observer=(owner,event)->{
                if(event==Lifecycle.Event.ON_PAUSE||event==Lifecycle.Event.ON_DESTROY)dialog.dismiss();
            };
            Runnable expire=()->{
                dialog.dismiss();
                if(welcome(a))a.toast("Code expired. Tap Link device for a new one.");
            };
            a.click(cancel,dialog::dismiss);
            a.click(go,()->{
                if(!welcome(a)||link.expired()){expire.run();return;}
                sent=true;dialog.dismiss();
                a.live.signIn(a,link);
            });
            dialog.setOnDismissListener(d->{
                scroll.removeCallbacks(expire);
                a.getLifecycle().removeObserver(observer);
                image.setImageDrawable(null);bitmap.eraseColor(Color.WHITE);
                if(!sent)link.close();
            });
            a.getLifecycle().addObserver(observer);
            dialog.show();
            scroll.postDelayed(expire,LinkEnvelope.TTL_MS);
        }
    }

    private static boolean linked(MainActivity a,String user){
        return !a.isFinishing()&&!a.isDestroyed()&&DeviceSync.DEVICES.equals(a.page)
                &&a.live.client.active()&&user.equals(a.live.client.uid())&&!a.live.ending
                &&Agreement.current(a.prefs)&&!DeviceSync.blocked(a.prefs);
    }
    static void scan(MainActivity a,String remoteRevision){
        String user=a.live.client.uid();
        if(!linked(a,user)||a.linking)return;
        KeyTransfer.scan(a,qr->approve(a,user,qr,remoteRevision));
    }
    static void approve(MainActivity a,String user,String qr,String remoteRevision){
        if(!linked(a,user)||a.linking)return;
        boolean writing=DeviceSync.active(a.prefs,DeviceSync.WRITING);
        String copy="Only approve a phone you control. Sign in there with the same Google account within 3 minutes. "+
                (writing?"Your saved readings and encrypted writing can sync there.":"Writing sync is off on this phone. Your writing key won’t be shared.");
        builder(a).setTitle("Link this phone?").setMessage(copy)
                .setNegativeButton("Cancel",null).setPositiveButton("Approve",(d,i)->{
                    if(!linked(a,user)||a.linking||writing!=DeviceSync.active(a.prefs,DeviceSync.WRITING))return;
                    a.linking=true;
                    WritingBackup backup=a.live.client.writingBackup;
                    if(writing&&!WritingBackup.enabled(a.prefs)&&!backup.needsKey()){
                        backup.run("create",WritingKeys.newRecoveryKey(),message->send(a,user,qr,writing,remoteRevision));
                    }else send(a,user,qr,writing,remoteRevision);
                }).show();
    }
    private static void send(MainActivity a,String user,String qr,boolean writing,String remoteRevision){
        if(!linked(a,user)){a.linking=false;return;}
        LiveClient client=a.live.client;
        WritingBackup backup=client.writingBackup;
        if(writing&&(!backup.keyAvailable()||backup.pending())){
            a.linking=false;a.toast("Finish syncing or restore your key in Writing & backup, then try again.");return;
        }
        String revision=writing?a.prefs.getString(WritingBackup.REV,""):remoteRevision;
        Tasks.call(IO,()->LinkEnvelope.seal(qr,user,writing?backup.key():"")).onSuccessTask(box->{
            if(!linked(a,user)||writing!=DeviceSync.active(a.prefs,DeviceSync.WRITING))
                return LiveClient.failure("Session changed.");
            return client.offer(a,user,LinkEnvelope.challengeOf(qr),box,revision,writing);
        }).addOnCompleteListener(task->{
            a.linking=false;
            if(!linked(a,user))return;
            a.toast(task.isSuccessful()?"Approved. Continue with Google on your new phone.":
                    "Couldn’t approve. Check sync and scan a fresh code.");
        });
    }
}
