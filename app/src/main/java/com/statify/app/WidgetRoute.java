package com.statify.app;

import android.content.Intent;
import android.os.SystemClock;
import android.view.View;
import androidx.core.view.OneShotPreDrawListener;
import androidx.lifecycle.Lifecycle;
import com.statify.app.StatifyWidgets.Kind;
import static com.statify.app.MainActivity.*;

/** A pin carries the public ID and edition, never words or an instruction to save them. */
final class WidgetRoute {
    private static final long MAX_WAIT_MS=6000;
    private final MainActivity a;
    private WidgetTap tap;
    private String session;
    private long deadline;
    private View queued;
    private boolean focus,lookingUp;

    WidgetRoute(MainActivity host){a=host;}

    boolean focusWriting(){return focus;}

    private boolean eligible(){
        return !a.isFinishing() && !a.isDestroyed() && !a.live.ending && !a.live.busy
                && a.live.writing==null && a.live.draft==null
                && Agreement.current(a.prefs) && a.usage.answered() && a.live.client.active()
                && City.restore(a.prefs)!=null;
    }

    boolean accept(Intent intent,boolean warm){
        cancel();
        String action=intent.getAction();
        if(action==null||!action.startsWith(a.getPackageName()+".widget."))return false;
        if(!eligible())return true;
        // Leave sign-in, forms, editing, reporting and setup exactly as they were.
        switch(a.page){
            case HOME:case PROFILE:case SAVED:case OPTIONS:case LOOK:case PRIVACY:case ALERTS:break;
            default:return true;
        }
        WidgetTap request=WidgetTap.read(a,intent);
        if(request==null)return true;
        if(request.destination!=Kind.DAYS){
            tap=request;
            session=WidgetTap.session(a.live.client);
            deadline=SystemClock.elapsedRealtime()+MAX_WAIT_MS;
        }
        if(warm)a.reset(HOME);
        return true;
    }

    void cancel(){
        lookingUp=false;
        tap=null;
        session=null;
        queued=null;
    }

    private boolean current(){
        return HOME.equals(a.page) && a.reading==null && SystemClock.elapsedRealtime()<=deadline
                && eligible() && session.equals(WidgetTap.session(a.live.client));
    }

    private void deliverSpace(WidgetTap request,SpaceFacts.Fact fact){
        if(tap!=request)return;
        if(!current()||!a.getLifecycle().getCurrentState().isAtLeast(Lifecycle.State.RESUMED)){
            cancel();return;
        }
        cancel();
        focus=request.destination==Kind.WRITE;
        try {a.universe.usePin(request,fact);}
        finally {focus=false;}
    }

    private void spacePin(WidgetTap request){
        if(tap!=request||!current()||lookingUp||
                !a.getLifecycle().getCurrentState().isAtLeast(Lifecycle.State.RESUMED))return;
        SpaceFacts.Fact exact=a.universe.pinned(request,null);
        String day=Visits.date(request.window).toString();
        if(exact!=null||!WidgetTap.isSpace(request.id)||!a.live.client.networkLibrary()
                ||!Visits.date(request.window).isBefore(Visits.date(a.currentWindow()))){
            deliverSpace(request,exact);return;
        }
        // The seven-day response rolls forward. Recheck a pin from yesterday against
        // its own date without replacing today's cache or trusting text in the intent.
        lookingUp=true;
        a.live.client.spaceCalendar(day).addOnCompleteListener(result->{
            if(tap!=request)return;
            SpaceFacts.Fact approved=null;
            if(result.isSuccessful()&&Boolean.TRUE.equals(result.getResult().get("open"))){
                String json=new org.json.JSONObject(result.getResult()).toString();
                if(json.length()<=110000)approved=a.universe.pinned(request,new SpaceFacts(json));
            }
            deliverSpace(request,approved);
        });
        a.clock.postDelayed(()->deliverSpace(request,null),Math.max(0,deadline-SystemClock.elapsedRealtime()-150));
    }

    // A fresh launch can still be checking words. Wait for a laid-out target so
    // the original artwork can lift into the reader.
    void ready(){
        if(tap==null)return;
        if(!current()){
            cancel();
            return;
        }
        if(ReaderCatalog.find(a,tap.id)!=null||a.subjects.current()!=null&&!WidgetTap.isSpace(tap.id)){
            WidgetTap request=tap;
            a.clock.post(()->{
                if(tap!=request||!current()||!a.getLifecycle().getCurrentState().isAtLeast(Lifecycle.State.RESUMED))return;
                cancel();focus=request.destination==Kind.WRITE;
                try{a.subjects.pin(request);}finally{focus=false;}
            });
            return;
        }
        if(a.universe.canOpenPin()&&(a.universe.isSkyEdition()||WidgetTap.isSpace(tap.id))){
            WidgetTap request=tap;
            a.clock.post(()->spacePin(request));
            return;
        }
        if(a.homeEdition==null)return;
        View target=a.homeEdition.widgetTarget(tap.destination);
        if(target==null||target==queued)return;
        queued=target;
        OneShotPreDrawListener.add(target,()->a.clock.post(()->{
            if(queued!=target)return;
            queued=null;
            if(!a.getLifecycle().getCurrentState().isAtLeast(Lifecycle.State.RESUMED)
                    ||!target.isAttachedToWindow()||a.homeEdition==null||target!=a.homeEdition.widgetTarget(tap.destination))return;
            if(!current()){cancel();return;}
            // Recheck local withdrawals and the clock, including while Android was laying out the view.
            if(OnlineLibrary.apply(a)){
                a.live.libraryChanged();
                a.draw(0);
                return;
            }
            long window=a.currentWindow();
            if(a.shownWindow!=window||a.live.needsRefresh(window)){a.draw(0);return;}
            WidgetTap request=tap;
            cancel();
            focus=request.destination==Kind.WRITE;
            try {open(request,target);}
            finally {focus=false;}
        }));
        target.postInvalidateOnAnimation();
    }

    private boolean concealed(WidgetTap request) {
        if(request.window==a.shownWindow && a.live.current!=null && a.live.current.sensitive)return true;
        String raw=a.prefs.getString(EditionThought.CACHE+request.window,null);
        if(raw!=null){
            try{
                // A formerly eligible edition may have been reclassified. Cache expiry
                // alone does not invalidate the exact public historical tap.
                if(new org.json.JSONObject(raw).optBoolean("sensitive",true))return true;
            }catch(org.json.JSONException bad){return true;}
        }
        return request.id.equals(VisibleThought.id(a.prefs,request.window))
                && VisibleThought.widgetUntil(a.prefs,request.window,request.id,raw!=null)<=0;
    }

    private void open(WidgetTap request,View target){
        String id=request.id;
        if(id.isEmpty() || (request.window==a.shownWindow && id.equals(VisibleThought.id(a.prefs,a.shownWindow)))
                || concealed(request) || OnlineLibrary.widgetHidden(a,id)
                || !ThoughtLibrary.allowed(id,a.book.categories()) || !ThoughtLibrary.matches(a,id,request.window)){
            target.performClick();
            return;
        }
        // The public offline preview may differ from the newly arrived edition.
        // Do not replace today's pin or count another visit to read the original.
        String title=ThoughtLibrary.text(a,id);
        if(title==null){target.performClick();return;}
        String edition=Edition.id(request.window);
        PauseBook.Item item=a.pauses.item(edition,id,title);
        if(item.empty())item=a.pauses.offline(edition,id,title,a);
        if(request.destination==Kind.WRITE){
            a.startWriting(item);
            return;
        }
        String[] entry=Reflection.find(a,title);
        if(entry!=null&&!id.equals(entry[0]))entry=null;
        a.reading=new ReadingLayer(a,target,entry==null?"Thought":"Reflection");
        a.reading.widgetThought(item,title,entry);
        if(entry!=null)a.usage.record(Usage.Action.REFLECTION);
    }
}
