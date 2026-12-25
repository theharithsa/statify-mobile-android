package com.statify.app;

import android.content.Intent;
import android.os.SystemClock;
import android.view.View;
import androidx.core.view.OneShotPreDrawListener;
import androidx.lifecycle.Lifecycle;
import com.statify.app.StatifyWidgets.Kind;
import static com.statify.app.MainActivity.*;

/** An exported launch can request a destination only. Never take writing, an ID or a
 * thought from an intent. Drop the request if the reader has moved on. */
final class WidgetRoute {
    private static final long MAX_WAIT_MS=6000;
    private final MainActivity a;
    private Kind kind;
    private String reader;
    private long deadline;
    private View queued;

    WidgetRoute(MainActivity host){a=host;}

    private boolean eligible(){
        return !a.isFinishing() && !a.isDestroyed() && !a.live.ending && !a.live.busy
                && a.live.writing==null && a.live.draft==null
                && Agreement.current(a.prefs) && a.usage.answered() && a.live.client.active()
                && City.restore(a.prefs)!=null;
    }

    boolean accept(Intent intent,boolean warm){
        cancel();
        String prefix=a.getPackageName()+".widget.";
        String action=intent.getAction();
        if(action==null||!action.startsWith(prefix))return false;
        if((intent.getFlags()&Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY)!=0 || !eligible())return true;
        // Leave sign-in, forms, editing, reporting and setup exactly as they were.
        switch(a.page){
            case HOME:case PROFILE:case SAVED:case OPTIONS:case LOOK:case PRIVACY:case ALERTS:break;
            default:return true;
        }
        for(Kind candidate:Kind.values()){
            if(!action.equals(prefix+candidate.action))continue;
            if(candidate!=Kind.DAYS){ // Today already contains the total.
                kind=candidate;
                reader=a.live.client.uid();
                deadline=SystemClock.elapsedRealtime()+MAX_WAIT_MS;
            }
            if(warm)a.reset(HOME);
            break;
        }
        return true;
    }

    void cancel(){
        kind=null;
        reader=null;
        queued=null;
    }

    private boolean current(){
        return HOME.equals(a.page) && a.reading==null && SystemClock.elapsedRealtime()<=deadline
                && eligible() && reader.equals(a.live.client.uid());
    }

    // A fresh launch can still be checking words or loading the daily card. Wait
    // for a laid-out target so the original artwork can lift into the reader.
    void ready(){
        if(kind==null)return;
        if(!current()){
            cancel();
            return;
        }
        if(a.homeEdition==null)return;
        View target=a.homeEdition.widgetTarget(kind);
        if(target==null||target==queued)return;
        queued=target;
        OneShotPreDrawListener.add(target,()->a.clock.post(()->{
            if(queued!=target)return;
            queued=null;
            if(!a.getLifecycle().getCurrentState().isAtLeast(Lifecycle.State.RESUMED)
                    ||!target.isAttachedToWindow()||a.homeEdition==null||target!=a.homeEdition.widgetTarget(kind))return;
            if(!current()){cancel();return;}
            // The selected city's clock can turn over while waiting for layout.
            long window=a.currentWindow();
            if(a.shownWindow!=window||a.live.needsRefresh(window)){a.draw(0);return;}
            cancel();
            target.performClick();
        }));
        target.postInvalidateOnAnimation();
    }
}
