package com.statify.app;

import android.widget.TextView;
import java.util.Set;

/** Browse published, sourced explanations independently of Today's pinned line. */
final class ReadingUpdates {
    static void show(MainActivity a,boolean checking,String status,Runnable refresh){
        PublishedReflections notes=OnlineLibrary.reflections();
        String version="Library "+OnlineLibrary.version()+(notes==null?"":"   ·   Reflections "+notes.version);
        a.label(version,20,a.INK,24);
        a.label("Today’s thought changes at 6 am and 6 pm in your chosen city. A new explanation can arrive while its first line stays the same.",16,a.MUTED,10);
        TextView button=a.button(checking?"Checking…":"Check for updates",true,20,refresh);
        button.setEnabled(!checking);
        if(!status.isEmpty())a.label(status,15,a.MUTED,12);
        if(notes==null)return;
        Set<String> categories=a.book.categories();
        boolean first=true;
        for(String id:notes.ids()){
            if(!ThoughtLibrary.allowed(id,categories))continue;
            String title=ThoughtLibrary.text(a,id);
            String[] pair=pair(a,id,title);
            if(pair==null)continue;
            if(first){
                a.label("From books",22,a.INK,34);
                a.label("Open a thought to read the story behind it. Your daily edition stays in place.",15,a.MUTED,8);
                a.divider(16);
                first=false;
            }
            a.option(title,"",()->{
                if(a.reading!=null||a.live.busy||!a.live.client.active())return;
                if(OnlineLibrary.apply(a)){a.live.libraryChanged();a.draw(0);return;}
                String[] current=pair(a,id,title);
                if(current==null)return;
                a.reading=new ReadingLayer(a,a.scroll,"Reflection");
                a.reading.libraryReflection(title,current);
            });
        }
    }

    private static String[] pair(MainActivity a,String id,String title){
        if(title==null||OnlineLibrary.hidden("reflection",id)||
                a.live.current!=null&&a.live.current.sensitive&&id.equals(a.live.current.thoughtId))return null;
        String[] note=Reflection.find(a,title);
        return note!=null&&note.length>2&&id.equals(note[0])&&note[2].contains("gutenberg.org/ebooks/")?note:null;
    }
}
