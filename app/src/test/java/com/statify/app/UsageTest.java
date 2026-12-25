package com.statify.app;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import org.junit.Test;
import static org.junit.Assert.*;

public final class UsageTest {
    private static final LocalDate JAN1 = LocalDate.of(2027,1,1);

    private static final class Local implements Usage.State {
        Boolean choice;
        int masks;
        public Boolean choice() { return choice; }
        public void choose(boolean yes) { choice = yes; }
        public int masks() { return masks; }
        public void masks(int value) { masks = value; }
    }

    private static final class Fake implements Usage.Sink {
        boolean online = true;
        int starts;
        int stops;
        final List<Integer> counts = new ArrayList<>();
        final List<String> actions = new ArrayList<>();
        public boolean start() { starts++; return online; }
        public void stop() { stops++; }
        public void count(int days) { counts.add(days); }
        public void record(Usage.Action action) { actions.add(action.name); }
    }

    private final Local state = new Local();
    private final Fake sink = new Fake();
    private final Usage usage = new Usage(state,sink);

    @Test public void noStartNoMeasurementOnMissingOrNegativeConsent() {
        assertFalse(usage.answered());
        assertFalse(usage.enabled());
        usage.opened(JAN1);
        usage.record(Usage.Action.REFLECTION);
        usage.choose(false);
        assertTrue(usage.answered());
        assertFalse(usage.enabled());
        Usage restarted = new Usage(state,sink);
        restarted.opened(JAN1);
        for (Usage.Action action : Usage.Action.values()) restarted.record(action);
        assertEquals(0,sink.starts);
        assertEquals(0,state.masks);
        assertTrue(sink.actions.isEmpty());
        assertTrue(sink.counts.isEmpty());
    }

    @Test public void existingChoiceStillRequiresAgreedSignedInForeground() {
        usage.choose(true);
        Usage restarted = new Usage(state,sink);
        restarted.record(Usage.Action.WISDOM);
        assertEquals(0,sink.starts);
        restarted.opened(JAN1);
        restarted.record(Usage.Action.REFLECTION);
        restarted.stop();
        restarted.record(Usage.Action.WISDOM);
        assertEquals(1,sink.stops);
        assertEquals(List.of("statify.reflection_opened"),sink.actions);
        assertTrue(restarted.enabled());
    }

    @Test public void dayCounterIsOncePerDistinctDateInSevenDayWindow() {
        usage.choose(true);
        usage.opened(JAN1.minusDays(1));
        usage.opened(JAN1.minusYears(1));
        usage.opened(JAN1.plusYears(1));
        usage.opened(JAN1.plusDays(7));
        assertEquals(0,state.masks);
        assertTrue(sink.counts.isEmpty());
        for (int index : new int[]{0,2,0,1,2,4,3,5,6,6}) new Usage(state,sink).opened(JAN1.plusDays(index));
        assertEquals(List.of(1,2,3,4,5,6,7),sink.counts);
    }

    @Test public void onlyFixedPublicActionNamesAndWithdrawalTakesImmediateEffect() {
        usage.choose(true);
        usage.opened(JAN1);
        for (Usage.Action action : Usage.Action.values()) usage.record(action);
        int size=Usage.Action.values().length;
        assertEquals(size,new java.util.HashSet<>(sink.actions).size());
        assertTrue(sink.actions.containsAll(Arrays.asList("statify.reflection_opened","statify.good_news_opened",
                "statify.wisdom_opened","statify.readings_refresh","statify.share_opened")));
        for(String name:sink.actions){
            assertTrue(name.matches("statify[.][a-z_]+"));
            assertFalse(name.matches(".*(writing|note|key|location|city|account|support|belief|tradition|saved|profile|contact|report|sync|release).*")
                    && !name.equals("statify.reminders_saved"));
        }
        usage.choose(false);
        int starts = sink.starts;
        usage.record(Usage.Action.REFLECTION);
        usage.opened(JAN1.plusDays(1));
        assertEquals(starts,sink.starts);
        assertEquals(size,sink.actions.size());
        assertEquals(List.of(1),sink.counts);
        usage.choose(true);
        usage.opened(JAN1);
        usage.opened(JAN1.plusDays(2));
        assertEquals(List.of(1,2),sink.counts);
    }

    @Test public void countOfflineOpensButNeverReplayActionsOrUnsentDaysAfterWithdrawal() {
        usage.choose(true);
        sink.online = false;
        usage.opened(JAN1);
        usage.record(Usage.Action.REFLECTION);
        assertTrue(sink.actions.isEmpty());
        assertTrue(sink.counts.isEmpty());
        sink.online = true;
        usage.opened(JAN1.plusDays(1));
        assertEquals(List.of(2),sink.counts);
        assertTrue(sink.actions.isEmpty());
        sink.online = false;
        usage.opened(JAN1.plusDays(2));
        usage.choose(false);
        usage.choose(true);
        sink.online = true;
        usage.opened(JAN1.plusDays(3));
        assertEquals(List.of(2,3),sink.counts);
    }
}
