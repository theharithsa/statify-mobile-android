package com.statify.app;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.graphics.drawable.Drawable;
import android.widget.Button;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.core.view.ViewCompat;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.NavigableMap;
import java.util.TreeMap;

/** A single view of the existing bookmark stores. No copy of private writing enters a row. */
final class SavedReadings {
    private static final String CALENDAR="M5 4H19Q21 4 21 6V19Q21 21 19 21H5Q3 21 3 19V6Q3 4 5 4M7 2V6M17 2V6M3 10H21M8 15H8.4M12 15H12.4M16 15H16.4";
    private static final String LIST="M8 6H21M8 12H21M8 18H21M3 6H3.4M3 12H3.4M3 18H3.4";
    private static final DateTimeFormatter NUMBER=DateTimeFormatter.ofPattern("d",Locale.ENGLISH);
    private static final DateTimeFormatter MONTH=DateTimeFormatter.ofPattern("MMMM uuuu",Locale.ENGLISH);
    private static final DateTimeFormatter DAY=DateTimeFormatter.ofPattern("EEEE, d MMMM",Locale.ENGLISH);
    private static final DateTimeFormatter FULL=DateTimeFormatter.ofPattern("d MMMM uuuu",Locale.ENGLISH);
    private static final DateTimeFormatter TIME=DateTimeFormatter.ofPattern("h:mm a",Locale.ENGLISH);
    private static final int ALL=0, WRITING=1, THOUGHTS=2, GOOD=3, WISDOM=4;
    private static final String[] TABS={"All","Writing","Thoughts","Good things","Wisdom"};
    private static final int PAGE_SIZE=20, CHANGE_MS=260;
    private final MainActivity a;
    private boolean calendar,transition;
    private int filter,limit=PAGE_SIZE;
    private LocalDate focus;
    int offset;
    boolean changed;

    SavedReadings(MainActivity host){a=host;}

    void reset(){
        calendar=changed=transition=false;
        focus=null;
        filter=offset=0;
        limit=PAGE_SIZE;
    }

    void writingKept(PauseBook.Item item){
        // A new note may have been kept from a much older thought in Calendar.
        if(filter==THOUGHTS)filter=ALL;
        focus=item.writingDate();
        offset=0;
    }
    void save(Bundle out){
        out.putBoolean("saved.calendar",calendar);
        out.putInt("saved.filter",filter);
        out.putInt("saved.limit",limit);
        out.putInt("saved.scroll",MainActivity.SAVED.equals(a.page)?a.scroll.getScrollY():offset);
        if(focus!=null)out.putLong("saved.day",focus.toEpochDay());
    }
    void restore(Bundle state){
        calendar=state.getBoolean("saved.calendar");
        filter=state.getInt("saved.filter");
        limit=state.getInt("saved.limit",PAGE_SIZE);
        offset=state.getInt("saved.scroll");
        if(state.containsKey("saved.day"))focus=LocalDate.ofEpochDay(state.getLong("saved.day"));
    }

    private int dp(int v){return a.dp(v);}
    private int accent(){return a.dark?0xffffcf6b:0xff7c540c;}
    private int gold(){return a.dark?0xffffcf6b:0xffd2930f;}
    private void update(boolean keepOffset){
        offset=keepOffset?a.scroll.getScrollY():0;
        transition=true;
        limit=PAGE_SIZE;
        a.draw(0);
    }
    private void button(View v,Runnable click){
        a.click(v,click);
        v.setAccessibilityDelegate(new View.AccessibilityDelegate(){
            @Override public void onInitializeAccessibilityNodeInfo(View target,
                    android.view.accessibility.AccessibilityNodeInfo info){
                super.onInitializeAccessibilityNodeInfo(target,info);
                info.setClassName(Button.class.getName());
            }
        });
    }
    void header(LinearLayout bar){
        LinearLayout toggle=new LinearLayout(a);
        toggle.setGravity(Gravity.CENTER);
        String name=calendar?"Timeline":"Calendar";
        toggle.setContentDescription(name);
        toggle.setMinimumHeight(dp(48));
        toggle.setMinimumWidth(dp(48));
        toggle.addView(new Glyph(a,calendar?LIST:CALENDAR,a.INK,21),dp(28),dp(48));
        if(a.getResources().getConfiguration().fontScale<=1.35f){
            TextView text=a.type(name,14,a.INK,true);
            text.setPadding(dp(4),0,dp(4),0);
            toggle.addView(text);
        }
        button(toggle,()->{calendar=!calendar;update(false);});
        bar.addView(toggle,-2,dp(48));
    }

    // A thought belongs to its edition. Kept writing belongs to its first local save.
    // Legacy stories predate the date field. Never put those on a made-up calendar day.
    private static final class Entry {
        final GoodThing story;
        final DailyCard.Wisdom wisdom;
        final PauseBook.Item thought;
        Entry(GoodThing story,DailyCard.Wisdom wisdom,PauseBook.Item thought){
            this.story=story;this.wisdom=wisdom;this.thought=thought;
        }
    }
    private static void add(Map<LocalDate,List<Entry>> map,LocalDate date,Entry item){
        map.computeIfAbsent(date,k->new ArrayList<>()).add(item);
    }
    void show(Collection<PauseBook.Item> thoughts){
        changed=false;
        NavigableMap<LocalDate,List<Entry>> days=new TreeMap<>(Comparator.reverseOrder());
        List<Entry> earlier=new ArrayList<>();
        if(filter==ALL||filter==WISDOM){
            for(DailyCard.Wisdom book:a.live.goods.savedWisdom()){
                LocalDate date=a.live.goods.savedDay(book);
                Entry entry=new Entry(null,book,null);
                if(date==null)earlier.add(entry);else add(days,date,entry);
            }
        }
        if(filter==ALL||filter==GOOD){
            for(GoodThing story:a.live.goods.savedItems()){
                LocalDate date=a.live.goods.savedDay(story);
                Entry entry=new Entry(story,null,null);
                if(date==null)earlier.add(entry);else add(days,date,entry);
            }
        }
        if(filter==ALL||filter==WRITING||filter==THOUGHTS){
            for(PauseBook.Item item:thoughts){
                if(!PauseBook.validEdition(item.edition))continue;
                boolean note=!item.line.isEmpty();
                if(filter==WRITING&&!note)continue;
                Entry entry=new Entry(null,null,item);
                LocalDate edition=item.editionDate();
                if(note&&filter!=THOUGHTS){
                    add(days,item.writingDate(),entry);
                    // At 2 am a person can keep a note about yesterday evening’s
                    // thought. A separate bookmark still belongs to yesterday.
                    if(filter==ALL&&item.saved&&!edition.equals(item.writingDate())&&item.title(a)!=null)
                        add(days,edition,entry);
                }else add(days,edition,entry);
            }
            for(List<Entry> entries:days.values())entries.sort(Comparator.comparing(
                    (Entry e)->e.thought==null?null:e.thought.keptAt,Comparator.nullsLast(Comparator.reverseOrder())));
        }
        LocalDate today=LocalDate.now(a.zone());
        if(focus==null)focus=days.isEmpty()?today:days.firstKey();
        if(DeviceSync.blocked(a.prefs)){
            a.label(DeviceSync.explanation(a.prefs),15,a.MUTED,16);
            a.option(DeviceSync.DEVICES,"",()->a.open(DeviceSync.DEVICES));
        }else if(a.live.client.writingBackup.needsKey()&&DeviceSync.active(a.prefs,DeviceSync.WRITING)){
            a.option("Unlock your writing","",()->a.open(WritingBackup.PAGE));
        }
        tabs();
        int total=earlier.size();
        for(List<Entry> entries:days.values())total+=entries.size();
        SavedSync sync=a.live.client.saved;
        WritingBackup backup=a.live.client.writingBackup;
        boolean loading=sync.loading()||backup.loading();
        boolean retry=sync.failed||sync.missingCloudItems()||backup.needsUpload()
                ||(a.live.client.active()&&backup.needsKey()&&DeviceSync.active(a.prefs,DeviceSync.WRITING)
                &&new WritingReturn(a,a.live.client.uid()).available());
        if(!DeviceSync.blocked(a.prefs)){
            if(loading&&total==0)a.label("Checking your saved items…",15,a.MUTED,16);
            else if(retry&&!loading){
                a.label("Some items haven’t synced yet.",15,a.MUTED,16);
                a.button("Retry sync",false,12,()->{a.syncSaves();a.liveChanged();});
            }
            if(total==0&&(loading||retry||(a.live.client.active()&&backup.needsKey()&&DeviceSync.active(a.prefs,DeviceSync.WRITING))))return;
        }
        if(calendar){
            calendar(days,today);
            List<Entry> onDay=days.get(focus);
            if(onDay!=null)group(focus,onDay,today,true);
            else a.center("Nothing saved on "+FULL.format(focus)+".",15,a.MUTED,26);
            if(!earlier.isEmpty()){
                a.divider(24);
                group(null,earlier,today,true);
            }
        }else if(total==0){
            empty();
        }else{
            LocalDate latest=days.isEmpty()?null:days.firstKey();
            intro(latest,total);
            int seen=0;
            YearMonth month=null;
            for(Map.Entry<LocalDate,List<Entry>> day:days.entrySet()){
                if(seen>=limit)break;
                YearMonth next=YearMonth.from(day.getKey());
                if(month!=null&&!month.equals(next)){
                    TextView label=a.label(MONTH.format(next),26,a.INK,24);
                    ViewCompat.setAccessibilityHeading(label,true);
                }
                month=next;
                seen+=day.getValue().size();
                group(day.getKey(),day.getValue(),today,seen>=total||seen>=limit);
            }
            if(seen<total&&seen<limit){
                group(null,earlier,today,true);
                seen+=earlier.size();
            }
            if(seen<total)a.button("Show earlier saves",false,12,()->{
                offset=a.scroll.getScrollY();limit+=PAGE_SIZE;a.draw(0);
            });
        }
        if(total>0){
            a.divider(20);
            a.label("Your writing is visible only when you open it.",14,a.MUTED,16);
        }
        SavedSettings.status(a);
        if((filter==ALL||filter==THOUGHTS)&&a.live.client.history.enabled())
            a.label("Cloud history includes up to 31 days of saved thoughts.",14,a.MUTED,10);
        if(a.live.listFailed)a.label("Your cloud saves couldn’t load. Reopen Saved when connected.",14,a.MUTED,14);
        if(a.live.client.history.next()!=null)
            a.label("Your changes are on this phone. Open the app when connected to retry syncing.",14,a.MUTED,14);
        transition=false;
    }

    private void tabs(){
        HorizontalScrollView strip=new HorizontalScrollView(a);
        strip.setHorizontalScrollBarEnabled(false);
        strip.setFillViewport(true);
        LinearLayout tabs=new LinearLayout(a);
        tabs.setPadding(dp(8),0,dp(8),0);
        strip.addView(tabs);
        a.body.addView(strip,-1,-2);
        for(int i=0;i<TABS.length;i++){
            int index=i;
            boolean active=i==filter;
            LinearLayout cell=a.column();
            cell.setGravity(Gravity.CENTER);
            cell.setSelected(active);
            TextView title=a.type(TABS[i],14,active?a.INK:a.MUTED,active);
            title.setGravity(Gravity.CENTER);
            title.setMinHeight(dp(48));
            title.setMinWidth(dp(48));
            title.setPadding(dp(7),dp(6),dp(7),dp(6));
            title.setSingleLine();
            cell.addView(title,-2,-2);
            View underline=new View(a);
            if(active)underline.setBackground(a.capsule(gold(),0));
            LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,dp(3));
            lp.setMargins(dp(10),0,dp(10),0);
            cell.addView(underline,lp);
            button(cell,()->{
                if(filter!=index){filter=index;focus=null;update(false);}
            });
            tabs.addView(cell,new LinearLayout.LayoutParams(-2,-2,1));
            if(active)androidx.core.view.OneShotPreDrawListener.add(strip,()->
                strip.scrollTo(Math.max(0,cell.getLeft()+cell.getWidth()/2-strip.getWidth()/2),0));
        }
        a.divider(0);
    }

    private void intro(LocalDate latest,int count){
        LinearLayout row=a.row(14);
        LinearLayout heading=a.column();
        TextView title=a.type(latest==null?"Saved readings":MONTH.format(latest),27,a.INK,true);
        ViewCompat.setAccessibilityHeading(title,true);
        heading.addView(title);
        TextView sub=a.type(count+(count==1?" saved item":" saved items"),14,a.MUTED,false);
        sub.setPadding(0,dp(5),0,0);
        heading.addView(sub);
        a.flex(row,heading);
        if(a.getResources().getConfiguration().fontScale<1.45f){
            int width=a.getResources().getConfiguration().screenWidthDp<365?74:102;
            row.addView(new Emblem(),dp(width),dp(74));
        }
    }
    private final class Emblem extends View {
        final Drawable fly=Mark.artwork(a,a.INK);
        Emblem(){super(a);setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);}
        @Override protected void onDraw(Canvas canvas){Mark.draw(fly,canvas,getWidth()/2f,getHeight()/2f,getWidth()*.94f);}
    }
    private void empty(){
        a.space();
        LinearLayout holder=a.row(10);
        holder.setGravity(Gravity.CENTER);
        holder.addView(new Emblem(),dp(180),dp(122));
        String[] titles={"A place to return to","Your writing","Your thoughts","Good things","One wise line"};
        String[] hints={"Tap Save in a story or an evening reading. Your bookmarks and writing will be here.",
            "Choose Write and then Keep it. Only the words you keep will appear here on this phone.",
            "Save a thought or keep your writing to find it here.","Good things you save will stay on this phone.",
            "Tap Save on an evening reading to keep it on this phone."};
        if(a.live.client.saved.enabled()){
            hints[GOOD]="Save a story to find it here on your synced devices.";
            hints[WISDOM]="Tap Save on an evening reading to find it on your synced devices.";
        }
        a.center(titles[filter],25,a.INK,14);
        a.center(hints[filter],16,a.MUTED,12);
        a.space();
    }

    private void group(LocalDate date,List<Entry> entries,LocalDate today,boolean last){
        LinearLayout block=new LinearLayout(a);
        block.setBaselineAligned(false);
        block.setPadding(dp(14),0,dp(22),0);
        LinearLayout content=a.column();
        String name=date==null?"Earlier saves":DAY.format(date);
        if(today.equals(date))name="Today, "+DateTimeFormatter.ofPattern("d MMMM",Locale.ENGLISH).format(date);
        else if(today.minusDays(1).equals(date))name="Yesterday, "+DateTimeFormatter.ofPattern("d MMMM",Locale.ENGLISH).format(date);
        TextView heading=a.type(name,16,a.INK,true);
        heading.setPadding(0,dp(21),0,dp(1));
        ViewCompat.setAccessibilityHeading(heading,true);
        content.addView(heading,-1,-2);
        block.addView(new Rail(heading,last),dp(34),-1);
        a.flex(block,content);
        a.body.addView(block,-1,-2);
        for(Entry entry:entries){
            if(entry.thought==null)reading(content,entry);
            else thought(content,entry.thought,date);
            if(entry!=entries.get(entries.size()-1)){
                View rule=new View(a);rule.setBackgroundColor(a.SOFT);content.addView(rule,-1,1);
            }
        }
        if(transition&&a.motion()){
            block.setAlpha(.15f);
            block.setTranslationY(dp(10));
            block.animate().translationY(0).alpha(1).setDuration(CHANGE_MS).setInterpolator(Surface.EASE);
        }
    }

    // The timeline uses the same point of light and fine line as the horizon on Today.
    private final class Rail extends View {
        final TextView label;
        final Paint pen=new Paint(Paint.ANTI_ALIAS_FLAG);
        final boolean last;
        Rail(TextView heading,boolean end){
            super(a);label=heading;last=end;setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
        }
        @Override protected void onDraw(Canvas c){
            float x=dp(13),y=(label.getHeight()+label.getPaddingTop()-label.getPaddingBottom())*.5f;
            pen.setStrokeWidth(Math.max(1,dp(1)));
            pen.setColor(a.SOFT);
            c.drawLine(x,0,x,y-dp(10),pen);
            if(!last)c.drawLine(x,y+dp(10),x,getHeight(),pen);
            pen.setColor(gold());
            pen.setStyle(Paint.Style.STROKE);pen.setAlpha(140);
            c.drawCircle(x,y,dp(9),pen);
            pen.setStyle(Paint.Style.FILL);pen.setAlpha(255);
            c.drawCircle(x,y,dp(5),pen);
        }
    }
    private LinearLayout details(LinearLayout parent,String label,String title){
        LinearLayout words=a.column();
        TextView kind=a.type(label,13,accent(),true);
        kind.setPadding(0,0,0,dp(5));
        words.addView(kind,-1,-2);
        TextView text=a.type(title,19,a.INK,true);
        text.setLineSpacing(0,1.12f);
        words.addView(text,-1,-2);
        a.flex(parent,words);
        return words;
    }
    private void reading(LinearLayout parent,Entry entry){
        boolean story=entry.story!=null;
        String key=story?WisdomArt.storyKey(entry.story):entry.wisdom.art;
        String label=story?"One good thing":"One wise line";
        String source=story?entry.story.source:entry.wisdom.origin();
        String title=story?entry.story.title:entry.wisdom.line;
        LinearLayout row=new LinearLayout(a);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setMinimumHeight(dp(64));
        row.setPadding(0,dp(15),0,dp(15));
        LinearLayout words=details(row,label,title);
        TextView credit=a.type(source,14,a.MUTED,false);
        credit.setPadding(0,dp(7),0,0);
        words.addView(credit,-1,-2);
        if(a.getResources().getConfiguration().fontScale<1.45f){
            int w=a.getResources().getConfiguration().screenWidthDp<360?58:86;
            LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(dp(w),dp(w));
            lp.leftMargin=dp(8);
            row.addView(new WisdomArt(a,key,true),lp);
        }
        row.addView(new Glyph(a,Surface.RIGHT,a.MUTED,16),dp(18),dp(36));
        parent.addView(row,-1,-2);
        button(row,()->{
            if(a.reading!=null||!MainActivity.SAVED.equals(a.page)||!a.live.client.active())return;
            if(story){
                if(!a.live.goods.saved(entry.story)||OnlineLibrary.hidden("news",entry.story.id)){a.draw(0);return;}
                a.reading=new ReadingLayer(a,row,"Good thing");
                a.reading.story(entry.story);
            }else{
                if(!a.live.goods.saved(entry.wisdom)||OnlineLibrary.hidden("wisdom",entry.wisdom.id)){a.draw(0);return;}
                a.reading=new ReadingLayer(a,row,"Wisdom");
                a.reading.wisdom(entry.wisdom);
            }
        });
    }

    private void thought(LinearLayout parent,PauseBook.Item item,LocalDate date){
        String title=item.title(a),id=item.publicId(a);
        boolean hasWriting=!item.line.isEmpty();
        boolean showWriting=hasWriting&&(filter==THOUGHTS||item.writingDate().equals(date));
        LinearLayout row=new LinearLayout(a);
        row.setPadding(0,dp(15),0,0);
        String kind=Edition.period[Integer.parseInt(item.edition.substring(11))]+" thought";
        if(showWriting&&item.keptAt!=null){
            String stamp=TIME.format(item.keptAt);
            if(!date.equals(item.writingDate()))stamp=FULL.format(item.writingDate())+" · "+stamp;
            kind="Your writing · "+stamp;
        }
        ReaderCatalog.Entry subject=ReaderCatalog.find(a,id);
        if(subject!=null&&!showWriting)kind=subject.pack.name+"  ·  "+kind;
        if(subject!=null||SavedThought.reflection(a,item,title)!=null)kind+="  ·  Read reflection";
        if(subject!=null&&!showWriting){
            int[] palette=subject.pack.palette[a.dark?1:0];
            row.setBackgroundColor(palette[0]);
            row.setPadding(a.dp(12),a.dp(12),a.dp(12),a.dp(12));
            LinearLayout info=a.column();
            a.subjects.shelf(info,subject,palette);
            info.addView(a.type(kind,14,palette[2],true));
            info.addView(a.type(title,19,palette[1],true));
            if(subject.pack.scene.equals("ink"))info.addView(a.type(subject.data.optString("close"),15,palette[2],false));
            info.addView(a.type(subject.credit(),13,palette[2],false));
            a.flex(row,info);
        }else details(row,kind,title==null?"Private writing":title);
        if(title!=null){
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.addView(new Glyph(a,Surface.RIGHT,a.MUTED,16),dp(18),dp(36));
            button(row,()->{
                if(a.reading!=null||!MainActivity.SAVED.equals(a.page)||!a.live.client.active())return;
                // A correction or withdrawal can arrive while the timeline is visible.
                if(OnlineLibrary.apply(a)){
                    a.live.libraryChanged();
                    a.bookmarkChanged();
                }
                if(!title.equals(item.title(a))){a.draw(0);return;}
                if(subject!=null){
                    a.subjects.open(subject,EditionBook.window(item.editionDate(),Integer.parseInt(item.edition.substring(11))));
                    return;
                }
                a.reading=new ReadingLayer(a,row,"Thought");
                a.reading.savedThought(item,title);
            });
        }
        parent.addView(row,-1,-2);
        if(showWriting){
            TextView read=a.type("Read writing",15,accent(),true);
            read.setMinHeight(dp(48));read.setGravity(Gravity.CENTER);
            read.setPadding(dp(12),dp(6),dp(12),dp(6));
            read.setBackground(a.capsule(a.dark?0x2affcf6b:0x20d2930f,0));
            read.setClipToOutline(true);
            button(read,()->a.readWriting(item));
            LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);
            lp.topMargin=dp(12);
            parent.addView(read,lp);
        }
        LinearLayout actions=new LinearLayout(a);
        actions.setGravity(Gravity.CENTER_VERTICAL);
        actions.setPadding(0,0,0,dp(5));
        TextView write=a.type(hasWriting?"Edit writing":"Write privately",14,a.MUTED,false);
        write.setMinHeight(dp(48));write.setGravity(Gravity.CENTER_VERTICAL);
        button(write,()->a.startWriting(item));a.flex(actions,write);
        if(title!=null&&!id.isEmpty())
            a.icon(actions,"Report a mistake",Glyph.FLAG,()->{
                if(subject!=null)a.subjects.report(subject);
                else a.reportReading("thought",id,title);
            });
        if(title!=null)a.saveControl(actions,item);
        parent.addView(actions,-1,-2);
    }

    private void calendar(NavigableMap<LocalDate,List<Entry>> days,LocalDate today){
        YearMonth month=YearMonth.from(focus);
        LinearLayout nav=a.row(12);
        boolean small=a.getResources().getConfiguration().fontScale>1.3f;
        DateTimeFormatter format=small?DateTimeFormatter.ofPattern("MMM uuuu",Locale.ENGLISH):MONTH;
        TextView title=a.type(format.format(month),small?20:23,a.INK,true);
        title.setContentDescription(MONTH.format(month));
        ViewCompat.setAccessibilityHeading(title,true);
        a.flex(nav,title);
        LocalDate first=days.isEmpty()?today:days.lastKey();
        LocalDate newest=days.isEmpty()?today:days.firstKey();
        LocalDate min=first.isBefore(today)?first:today,max=newest.isAfter(today)?newest:today;
        arrow(nav,days,month,-1,month.isAfter(YearMonth.from(min)));
        arrow(nav,days,month,1,month.isBefore(YearMonth.from(max)));
        LinearLayout names=week();
        for(String s:new String[]{"M","T","W","T","F","S","S"}){
            TextView day=a.type(s,12,a.MUTED,true);
            day.setGravity(Gravity.CENTER);day.setMinHeight(dp(32));
            a.flex(names,day);
        }
        int padding=month.atDay(1).getDayOfWeek().getValue()-1;
        int cells=((month.lengthOfMonth()+padding+6)/7)*7;
        LinearLayout week=null;
        for(int k=0;k<cells;k++){
            if(k%7==0)week=week();
            int day=k-padding+1;
            if(day<1||day>month.lengthOfMonth()){
                week.addView(new View(a),new LinearLayout.LayoutParams(0,dp(48),1));continue;
            }
            LocalDate date=month.atDay(day);
            List<Entry> entries=days.get(date);
            int count=entries==null?0:entries.size();
            TextView tile=new Day(a,date,count);
            tile.setContentDescription(FULL.format(date)+", "+count+" saved");
            tile.setSelected(date.equals(focus));
            button(tile,()->{if(!focus.equals(date)){focus=date;update(true);}});
            a.flex(week,tile);
        }
        a.divider(6);
    }
    private LinearLayout week(){
        LinearLayout row=new LinearLayout(a);
        row.setBaselineAligned(false);
        int margin=Math.max(0,Math.min(dp(18),(a.getResources().getDisplayMetrics().widthPixels-dp(336))/2));
        row.setPadding(margin,0,margin,0);
        a.body.addView(row,-1,-2);
        return row;
    }
    private void arrow(LinearLayout nav,NavigableMap<LocalDate,List<Entry>> days,YearMonth month,
                       int delta,boolean enabled){
        Glyph icon=a.icon(nav,delta<0?"Previous month":"Next month",delta<0?Glyph.BACK:Surface.RIGHT,()->{
            YearMonth next=month.plusMonths(delta);
            focus=next.atDay(1);
            for(LocalDate date:days.keySet())if(next.equals(YearMonth.from(date))){focus=date;break;}
            update(true);
        });
        icon.setEnabled(enabled);icon.setAlpha(enabled?1f:.28f);
    }
    private final class Day extends TextView {
        private final Paint pen=new Paint(Paint.ANTI_ALIAS_FLAG);
        private final boolean marked;
        Day(MainActivity context,LocalDate date,int count){
            super(context);
            marked=count>0;
            setText(NUMBER.format(date));
            setTextColor(date.equals(focus)?a.PAPER:marked?a.INK:a.MUTED);
            setTypeface(marked?a.display:a.regular);
            setTextSize(15);setGravity(Gravity.CENTER);setIncludeFontPadding(false);
            setMaxLines(1);
            setAutoSizeTextTypeUniformWithConfiguration(13,15,1,android.util.TypedValue.COMPLEX_UNIT_SP);
            setMinHeight(dp(48));setPadding(0,dp(6),0,dp(8));
        }
        @Override protected void onDraw(Canvas c){
            float x=getWidth()/2f,y=getHeight()/2f;
            if(isSelected()){
                pen.setColor(a.INK);
                c.drawCircle(x,y,Math.min(x-dp(1),y-dp(1)),pen);
            }
            super.onDraw(c);
            if(marked){
                pen.setColor(gold());
                c.drawCircle(x,getHeight()-dp(6),dp(2),pen);
            }
        }
    }
}
