package com.statify.app;

import android.content.Context;
import android.graphics.Bitmap;
import android.os.Handler;
import android.os.Looper;
import android.util.LruCache;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.function.Consumer;

/** A single GL owner. Never run shaders, compile or block for pixels on the main thread. */
final class SpacePictures {
    private final Context app;
    private final Handler main = new Handler(Looper.getMainLooper());
    private final ExecutorService worker = Executors.newSingleThreadExecutor();
    private final LruCache<String,Bitmap> cache = new LruCache<String,Bitmap>(6*1024*1024) {
        @Override protected int sizeOf(String key, Bitmap image) {return image.getAllocationByteCount();}
    };
    private SpaceRenderer renderer;
    private boolean failed;
    private volatile boolean stopped;

    SpacePictures(Context context) { app=context.getApplicationContext(); }

    Future<?> request(SpaceFacts.Fact fact,boolean morning,float progress,float close,float spin,Consumer<Bitmap> sink) {
        int minute=(int)(progress*720);
        String key=fact.id+":"+fact.scene.name+":"+morning+":"+(close==0?minute:0)+":"+close;
        boolean reusable=spin==0 && (close==0 || close==1);
        Bitmap prior=reusable?cache.get(key):null;
        if(prior!=null){sink.accept(prior);return null;}
        if(stopped)return null;
        return worker.submit(()->{
            if(stopped||failed)return;
            try {
                if(renderer==null)renderer=new SpaceRenderer(app,450,975);
                Bitmap image=renderer.draw(fact.id,fact.scene,morning,progress,close,spin);
                if(reusable&&!stopped)cache.put(key,image);
                if(!Thread.interrupted()&&!stopped)main.post(()->{if(!stopped)sink.accept(image);});
            } catch(Exception | OutOfMemoryError unavailable) {
                failed=true;
                cache.evictAll();
                disposeRenderer();
            }
        });
    }

    private void disposeRenderer() {
        if(renderer!=null) renderer.close();
        renderer=null;
    }
    void close() {
        stopped=true;
        cache.evictAll();
        worker.execute(this::disposeRenderer);
        worker.shutdown();
    }
}
