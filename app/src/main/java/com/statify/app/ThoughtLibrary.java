package com.statify.app;

import android.content.Context;
import android.content.SharedPreferences;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.*;

/** Only reviewed lines. The offline picker follows the service with the history this phone knows. */
final class ThoughtLibrary {
    private static volatile ThoughtLibrary instance;
    private static final Set<String> OPTIONAL = new HashSet<>(Arrays.asList("business","rich-mindset","inventions"));
    private static final List<String> WARM = Arrays.asList("love","life","emotions","gentle");
    private final Map<String,String> archived = new HashMap<>();
    private final Map<String,Line> lines = new LinkedHashMap<>();

    static final class Line {
        final String id, text, category, style;
        final List<Integer> slots = new ArrayList<>();
        Line(JSONObject item) throws JSONException {
            id = item.getString("id");
            text = item.getString("text");
            category = item.getString("category");
            style = item.getString("style");
            JSONArray raw = item.getJSONArray("slots");
            for (int i=0; i<raw.length(); i++) slots.add(raw.getInt(i));
        }
    }

    ThoughtLibrary(JSONObject library) throws JSONException {
        if (!Boolean.FALSE.equals(library.opt("showUnreviewed"))) return;
        JSONArray items = library.getJSONArray("thoughts");
        for (int i=0; i<items.length(); i++) {
            JSONObject item = items.getJSONObject(i);
            if (!Boolean.TRUE.equals(item.opt("reviewed"))) continue;
            Line line = new Line(item);
            if (EditionThought.validId(line.id) && Arrays.asList(Edition.categories).contains(line.category)) {
                archived.put(line.id,line.text);
                if (Boolean.TRUE.equals(item.opt("active"))) lines.put(line.id,line);
            }
        }
    }

    static synchronized void reset(){instance=null;}

    static synchronized ThoughtLibrary load(Context context) {
        if (instance != null) return instance;
        if(OnlineLibrary.data()!=null)try{
            instance=new ThoughtLibrary(OnlineLibrary.data().getJSONObject("thoughts"));
            instance.archived.keySet().removeIf(id->OnlineLibrary.hidden("thought",id));
            instance.lines.keySet().removeIf(id->OnlineLibrary.hidden("thought",id));
            return instance;
        }catch(JSONException invalid){return null;}
        try (InputStream input = context.getAssets().open("thoughts.json");
             ByteArrayOutputStream bytes = new ByteArrayOutputStream()) {
            byte[] chunk = new byte[4096];
            for (int n; (n=input.read(chunk))!=-1;) bytes.write(chunk,0,n);
            instance = new ThoughtLibrary(new JSONObject(new String(bytes.toByteArray(), StandardCharsets.UTF_8)));
        } catch (IOException | JSONException badAsset) { return null; }
        if(instance!=null){
            instance.archived.keySet().removeIf(id->OnlineLibrary.hidden("thought",id));
            instance.lines.keySet().removeIf(id->OnlineLibrary.hidden("thought",id));
        }
        return instance;
    }

    private static Map<String,String> original;
    static synchronized String originalId(Context context,String text){
        if(original==null){
            original=new HashMap<>();
            try(InputStream input=context.getAssets().open("thoughts.json");
                    ByteArrayOutputStream bytes=new ByteArrayOutputStream()){
                byte[] chunk=new byte[4096];
                for(int n;(n=input.read(chunk))!=-1;)bytes.write(chunk,0,n);
                ThoughtLibrary source=new ThoughtLibrary(new JSONObject(new String(bytes.toByteArray(),StandardCharsets.UTF_8)));
                for(Map.Entry<String,String> entry:source.archived.entrySet())original.put(entry.getValue(),entry.getKey());
            }catch(IOException|JSONException invalid){original.clear();}
        }
        return original.getOrDefault(text,OnlineLibrary.idFor(text));
    }

    static String savedText(Context context, String id) {
        if(ReaderCatalog.id(id))return ReaderCatalog.title(context,id);
        ThoughtLibrary copy = load(context);
        return copy == null ? null : copy.archived.get(id);
    }

    static String text(Context context, String id) {
        ThoughtLibrary copy = load(context);
        Line line = copy == null ? null : copy.lines.get(id);
        return line == null ? null : line.text;
    }

    static boolean restricted(String category) { return OPTIONAL.contains(category); }

    static boolean allowed(String id, Set<String> selected) {
        for (String category : OPTIONAL)
            if (id.startsWith(category+"-") && !selected.contains(category)) return false;
        return true;
    }

    private static final String SEEN = "rotation.seen";
    private static final char[] HEX = "0123456789abcdef".toCharArray();

    Set<String> categories() {
        Set<String> active = new HashSet<>();
        for (Line line : lines.values()) if (line.slots.contains(1) || line.slots.contains(3))
            active.add(line.category);
        return active;
    }

    static Set<String> categories(Context context) {
        ThoughtLibrary copy = load(context);
        return copy == null ? Collections.emptySet() : copy.categories();
    }

    static String digest(String value) {
        try {
            byte[] bytes = MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8));
            StringBuilder hex = new StringBuilder(64);
            for (byte b : bytes) hex.append(HEX[(b & 255) >>> 4]).append(HEX[b & 15]);
            return hex.toString();
        } catch (NoSuchAlgorithmException impossible) { throw new AssertionError(impossible); }
    }

    // The seed and per-reader order are only used for this selection. Never persist either.
    static boolean chosenTurn(long window, String uid) {
        return scheduled(window, digest("statify-pause-v1:" + uid));
    }

    private static boolean scheduled(long window, String seed) {
        long turn = Math.floorDiv(window, 4L) * 2 + (Math.floorMod(window, 4) == 3 ? 1 : 0);
        int phase = Integer.parseInt(seed.substring(0, 6), 16) % 3;
        return Math.floorMod(turn + phase, 3) == 0;
    }

    private Set<String> pool(long window, Set<String> selected) {
        int slot = Math.floorMod(window, 4);
        Set<String> result = new LinkedHashSet<>();
        for (Line line : lines.values()) {
            if (line.slots.contains(slot) && (!OPTIONAL.contains(line.category) || selected.contains(line.category)))
                result.add(line.id);
        }
        return result;
    }

    // Combined, newest first. Exhaustion of one slot must not clear the other slot's history.
    private Set<String> retained(Set<String> pool, List<String> recent) {
        Set<String> seen = new LinkedHashSet<>(recent);
        seen.retainAll(lines.keySet());
        if (!pool.isEmpty() && seen.containsAll(pool)) {
            int keep = Math.min(14, pool.size() / 2);
            Iterator<String> it = seen.iterator();
            while (it.hasNext()) if (pool.contains(it.next()) && keep-- <= 0) it.remove();
        }
        return seen;
    }

    List<String> after(long window, Set<String> selected, List<String> recent, String id) {
        LinkedHashSet<String> next = new LinkedHashSet<>();
        if (lines.containsKey(id)) next.add(id);
        next.addAll(retained(pool(window, selected), recent));
        return new ArrayList<>(next);
    }

    // An empty remembered list (first launch) still follows the service's per-reader order.
    // With the archive off, vary that order by edition. Keep the widget and reader in sync.
    static final class Rotation {
        final boolean remember;
        final List<String> seen;

        Rotation(boolean remember, List<String> seen) {
            this.remember = remember;
            this.seen = seen;
        }
    }

    Line pick(long window, String style, Set<String> selected, List<String> recent, String uid) {
        return pick(window,style,selected,new Rotation(true,recent),uid);
    }

    Line pick(long window, String style, Set<String> selected, Rotation rotation, String uid) {
        Set<String> eligible = pool(window, selected);
        if (eligible.isEmpty()) return null;
        eligible.removeAll(retained(eligible, rotation.seen));
        String seed = digest("statify-pause-v1:" + uid);
        String order = rotation.remember ? seed : digest(seed + ":" + window);
        boolean chosen = !selected.isEmpty() && scheduled(window, seed);
        List<String> preferred = new ArrayList<>(), warm = new ArrayList<>();
        for (String id : eligible) {
            Line line = lines.get(id);
            if (chosen && selected.contains(line.category)) preferred.add(id);
            if (WARM.contains(line.category)) warm.add(id);
        }
        List<String> group = !preferred.isEmpty() ? preferred : !warm.isEmpty() ? warm : new ArrayList<>(eligible);
        Map<String,String> rank = new HashMap<>();
        for (String id : group) rank.put(id, digest(order + ":" + id));
        group.sort(Comparator.comparing((String id) -> rank.get(id)).thenComparing(id -> id));
        for (int i = 0; i < Math.min(3, group.size()); i++) {
            Line line = lines.get(group.get(i));
            if (line.style.equals(style)) return line;
        }
        return lines.get(group.get(0));
    }

    static List<String> migrate(String last, String prior, String own) {
        Set<String> result = new LinkedHashSet<>();
        result.add(last);
        String[] a = prior.split(","), b = own.split(",");
        for (int i = 0; i < Math.max(a.length, b.length); i++) {
            if (i < a.length) result.add(a[i]);
            if (i < b.length) result.add(b[i]);
        }
        result.remove("");
        return new ArrayList<>(result);
    }

    static Rotation recent(SharedPreferences prefs, long window) {
        boolean remember = prefs.getBoolean("remember",true);
        List<String> seen = remember ? remembered(prefs,window) : Collections.emptyList();
        // A previous display can exist without any archive, even just after enabling it.
        // Read the single marker before it is replaced. Never copy that marker into history.
        String prior = VisibleThought.id(prefs,window-2);
        if (prior != null && !seen.contains(prior)) {
            seen = new ArrayList<>(seen);
            seen.add(0,prior);
        }
        return new Rotation(remember,seen);
    }

    private static List<String> remembered(SharedPreferences prefs, long window) {
        if (prefs.contains(SEEN)) return Arrays.asList(prefs.getString(SEEN,"").split(","));
        int slot = Math.floorMod(window,4);
        return migrate(prefs.getString("rotation.last",""), prefs.getString("rotation." + (4-slot),""),
                prefs.getString("rotation." + slot,""));
    }

    static void record(Context context, SharedPreferences prefs, long window, String id) {
        ThoughtLibrary copy = load(context);
        if (copy == null || !prefs.getBoolean("remember",true)) return;
        if (prefs.getLong("rotation.window",-1) == window && id.equals(prefs.getString("rotation.last",""))) return;
        List<String> ids = copy.after(window,new EditionBook(prefs).categories(),remembered(prefs,window),id);
        prefs.edit().remove("rotation.1").remove("rotation.3").putString(SEEN,String.join(",",ids))
                .putLong("rotation.window",window).putString("rotation.last",id).apply();
    }

    static boolean accepts(Context context, EditionThought thought) {
        ThoughtLibrary copy = load(context);
        if(OnlineLibrary.hidden("thought",thought.thoughtId))return false;
        // The network snapshot can correct an existing ID. Unlisted new IDs use the service text.
        if (copy == null || !copy.archived.containsKey(thought.thoughtId)) return true;
        Line line = copy.lines.get(thought.thoughtId);
        return line != null && line.slots.contains(thought.slot) && (OnlineLibrary.data()!=null||line.text.equals(thought.thought));
    }

    // An offline choice need not be in the service's seen list. Only intervene before
    // this edition has a visible ID. A reminder or an existing pin always wins.
    static boolean repeatsPrevious(LiveClient client, EditionThought issued) {
        SharedPreferences prefs = client.prefs;
        long window = issued.window;
        if (issued.sensitive || VisibleThought.id(prefs,window) != null) return false;
        String prior = VisibleThought.id(prefs,window-2);
        if (prior == null && prefs.getBoolean("remember",true) && prefs.getLong("rotation.window",Long.MIN_VALUE) < window)
            prior = prefs.getString("rotation.last",null);
        if (!issued.thoughtId.equals(prior)) return false;
        ThoughtLibrary copy = load(client.app);
        if (copy == null) return false;
        Set<String> choices = copy.pool(window,new EditionBook(prefs).categories());
        choices.remove(prior);
        return !choices.isEmpty();
    }

    static boolean matches(Context context, String id, long window) {
        ThoughtLibrary copy = load(context);
        Line line = copy == null ? null : copy.lines.get(id);
        return line != null && line.slots.contains(Math.floorMod(window,4));
    }

    static String forWindow(Context context, long window, LiveClient client) {
        SharedPreferences prefs = client.prefs;
        ThoughtLibrary copy = load(context);
        Set<String> categories = new EditionBook(prefs).categories();
        String pin = VisibleThought.id(prefs,window);
        Line line = copy == null ? null : copy.lines.get(pin);
        if (line != null && !line.slots.contains(Math.floorMod(window,4))) line = null;
        if (line == null && pin != null) {
            // An update retired this ID, or it came from a newer server-only library.
            SharedPreferences.Editor edit = prefs.edit();
            VisibleThought.clear(edit);
            edit.apply();
        }
        if (copy != null && line == null && prefs.getBoolean("remember",true) && prefs.getLong("rotation.window",-1) == window) {
            String last = prefs.getString("rotation.last","");
            if (allowed(last,categories) && matches(context,last,window)) line = copy.lines.get(last);
        }
        if (copy != null && line == null)
            line = copy.pick(window,client.thoughtStyle(),categories,recent(prefs,window),client.uid());
        if (line == null) return "This hour asks nothing of you.";
        if (!VisibleThought.claim(prefs,window,line.id,VisibleThought.Source.LOCAL)) {
            // A notification may have won the first-display race.
            String visible = VisibleThought.id(prefs,window);
            line = copy.lines.get(visible);
            if (line == null || !VisibleThought.claim(prefs,window,line.id,VisibleThought.Source.LOCAL))
                return "This hour asks nothing of you.";
        }
        record(context,prefs,window,line.id);
        return line.text;
    }
}
