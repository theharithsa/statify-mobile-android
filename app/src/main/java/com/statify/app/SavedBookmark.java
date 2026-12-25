package com.statify.app;

import java.time.DateTimeException;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.Map;

/** The entire outgoing bookmark format. No reading text, notes, profile or server-issued proof. */
final class SavedBookmark {
    final String kind, id, date;
    final int slot;
    final boolean saved, quoteOnly;

    private SavedBookmark(String kind, String id, String date, int slot, boolean saved, boolean quoteOnly) {
        this.kind = kind;
        this.id = id;
        this.date = date;
        this.slot = slot;
        this.saved = saved;
        this.quoteOnly = quoteOnly;
    }

    static SavedBookmark thought(String id, String edition, boolean saved, boolean quoteOnly) {
        if (id == null || !EditionThought.validId(id) || !PauseBook.validEdition(edition)
                || edition.startsWith("0000")) return null;
        return new SavedBookmark("thought",id,edition.substring(0,10),
                Integer.parseInt(edition.substring(11)),saved,saved && quoteOnly);
    }

    static SavedBookmark card(String kind, String id, String date, boolean saved) {
        if (!("news".equals(kind) || "wisdom".equals(kind)) || id == null
                || !id.matches("[a-z0-9][a-z0-9-]{0,79}") || date == null) return null;
        if (!date.isEmpty()) {
            if (!date.matches("[0-9]{4}-[0-9]{2}-[0-9]{2}") || date.startsWith("0000")) return null;
            try { LocalDate.parse(date); }
            catch (DateTimeException invalid) { return null; }
        }
        return new SavedBookmark(kind,id,date,0,saved,false);
    }

    boolean thought() { return slot != 0; }
    String edition() { return date + "-" + slot; }
    String key() { return kind + ":" + id + (thought() ? ":" + edition() : ""); }

    Map<String,Object> wire() {
        Map<String,Object> row = new HashMap<>();
        row.put("kind",kind);
        row.put("id",id);
        row.put("date",date);
        row.put("slot",slot);
        row.put("saved",saved);
        if (quoteOnly) row.put("quoteOnly",true);
        return row;
    }

    private static SavedBookmark read(String kind, String id, String date, String slot, boolean saved, boolean restricted) {
        if ("thought".equals(kind)) return thought(id,date+"-"+slot,saved,restricted);
        return "0".equals(slot) && !restricted ? card(kind,id,date,saved) : null;
    }

    static SavedBookmark from(Map<?,?> row) {
        if (!(row.get("kind") instanceof String) || !(row.get("id") instanceof String)
                || !(row.get("date") instanceof String) || !(row.get("slot") instanceof Number)
                || (row.containsKey("quoteOnly") && !(row.get("quoteOnly") instanceof Boolean))
                || row.containsKey("saved")) return null;
        return read((String)row.get("kind"),(String)row.get("id"),(String)row.get("date"),
                row.get("slot").toString(),true,Boolean.TRUE.equals(row.get("quoteOnly")));
    }

    // Only validated fields ever leave the device, even after process death or a damaged queue.
    String encode() {
        return kind+":"+id+":"+date+":"+slot+":"+(saved ? quoteOnly ? "q" : "y" : "n");
    }

    static SavedBookmark decode(Object raw) {
        if (!(raw instanceof String)) return null;
        String[] fields = ((String) raw).split(":",-1);
        if (fields.length != 5 || !fields[4].matches("[qyn]")) return null;
        return read(fields[0],fields[1],fields[2],fields[3],!"n".equals(fields[4]),"q".equals(fields[4]));
    }
}
