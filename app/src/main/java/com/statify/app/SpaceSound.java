package com.statify.app;

import android.animation.ValueAnimator;
import android.content.*;
import android.media.*;
import android.os.*;
import java.io.IOException;

/** Plays only the three supplied tracks. Focus loss, leaving and muting stop sound immediately. */
final class SpaceSound {
    private final MainActivity host;
    private final AudioManager manager;
    private MediaPlayer player;
    private ValueAnimator fade;
    private int track;
    private long lastBell;
    private boolean focused, visible, paused;
    private float level, pan;
    private final AudioFocusRequest focus;
    private final BroadcastReceiver quiet=new BroadcastReceiver(){
        @Override public void onReceive(Context c,Intent i){
            if(AudioManager.ACTION_AUDIO_BECOMING_NOISY.equals(i.getAction())||!allowed())stop();
        }
    };
    SpaceSound(MainActivity host) {
        this.host=host;
        manager=host.getSystemService(AudioManager.class);
        focus=new AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT)
            .setAudioAttributes(attributes()).setOnAudioFocusChangeListener(this::focusChanged)
            .setWillPauseWhenDucked(true).build();
    }
    private AudioAttributes attributes(){
        return new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA)
                .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build();
    }
    boolean enabled(){return host.prefs.getBoolean("universe.sound",true);}
    boolean allowed(){
        return visible&&enabled()&&manager!=null&&manager.getRingerMode()==AudioManager.RINGER_MODE_NORMAL
                &&manager.getMode()==AudioManager.MODE_NORMAL&&manager.getStreamVolume(AudioManager.STREAM_MUSIC)>0;
    }
    void resume(){
        if(visible)return;
        try {
        IntentFilter f=new IntentFilter(AudioManager.RINGER_MODE_CHANGED_ACTION);
        f.addAction(AudioManager.ACTION_AUDIO_BECOMING_NOISY);
        androidx.core.content.ContextCompat.registerReceiver(host,quiet,f,androidx.core.content.ContextCompat.RECEIVER_NOT_EXPORTED);
        visible=true;
        }catch(RuntimeException unavailable){visible=false;}
    }
    void hide(){
        if(visible)try{host.unregisterReceiver(quiet);}catch(IllegalArgumentException ignored){}
        visible=false;stop();
    }
    private void focusChanged(int change) {
        try{
            if(player==null)return;
            if(change==AudioManager.AUDIOFOCUS_LOSS)stop();
            else if(change<0){if(player.isPlaying()){player.pause();paused=true;}}
            else if(paused&&allowed()&&!manager.isMusicActive()){player.start();paused=false;gain(1);}
        }catch(RuntimeException failed){stop();}
    }
    private void gain(float target){
        if(fade!=null)fade.cancel();
        fade=ValueAnimator.ofFloat(level,target);fade.setDuration(1500);
        fade.addUpdateListener(a->{
            if(player==null)return;
            level=(float)a.getAnimatedValue();
            try{player.setVolume(level*(.73f-pan),level*(.73f+pan));}
            catch(IllegalStateException ignored){stop();}
        });
        fade.start();
    }
    void play(int next,float colour){
        try{
            if(next==0||!allowed()){stop();return;}
            pan=(colour-.5f)*.25f;
            if(player!=null&&track==next){if(!paused)gain(1);return;}
            stop();
            if(manager.isMusicActive()||manager.requestAudioFocus(focus)!=AudioManager.AUDIOFOCUS_REQUEST_GRANTED)return;
            focused=true;
            track=next;
            MediaPlayer m=player=new MediaPlayer();
            m.setAudioAttributes(attributes());
            try(android.content.res.AssetFileDescriptor file=host.getResources().openRawResourceFd(next)){
                m.setDataSource(file.getFileDescriptor(),file.getStartOffset(),file.getLength());
            }
            m.setLooping(next!=R.raw.universe_journey);
            m.setVolume(0,0);
            m.setOnErrorListener((mp,w,e)->{if(mp==player)stop();return true;});
            m.setOnPreparedListener(mp->{
                if(mp!=player)return;
                try{
                    if(!allowed()||manager.isMusicActive()){stop();return;}
                    mp.start();gain(1);
                }catch(RuntimeException failed){stop();}
            });
            m.prepareAsync();
        }catch(RuntimeException | IOException failed){stop();}
    }
    void fadeOut(){if(player!=null)gain(0);}
    void bell(){
        long now=SystemClock.uptimeMillis();
        if(now-lastBell<250||player==null||paused||!allowed())return;
        lastBell=now;
        // A quiet, short touch cue on the same stream. Never change system volume.
        try{
            ToneGenerator tone=new ToneGenerator(AudioManager.STREAM_MUSIC,8);
            tone.startTone(ToneGenerator.TONE_PROP_ACK,65);
            host.clock.postDelayed(tone::release,120);
        }catch(RuntimeException ignored){}
    }
    void stop(){
        if(fade!=null)fade.cancel();
        if(player!=null)player.release();
        if(focused&&manager!=null)try{manager.abandonAudioFocusRequest(focus);}catch(RuntimeException ignored){}
        focused=false;paused=false;track=0;player=null;level=0;
    }
}
