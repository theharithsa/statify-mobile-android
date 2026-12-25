package com.statify.app;

import org.junit.Test;
import java.time.ZonedDateTime;
import java.util.HashSet;
import java.util.Set;

import static org.junit.Assert.*;

public class GrowthTest {
    @Test public void orderSpreadsLinesAcrossBothWingsBeforeFillingThem() {
        assertEquals(34, Butterfly.LINES);
        assertEquals(11, Butterfly.contour(0));
        assertEquals(-7, Butterfly.contour(1));
        Set<Integer> lines = new HashSet<>();
        for (int i = 0; i < Butterfly.LINES; i++) assertTrue(lines.add(Butterfly.contour(i)));
        for (int i = -13; i <= 21; i++) assertEquals(i != 0, lines.contains(i));
    }

    @Test public void visitsAddThenRecolourAndNeverErase() {
        assertEquals(0, Butterfly.lineCount(0));
        assertEquals(-1, Butterfly.currentIndex(0));
        for (int day = 1; day <= 140; day++) {
            assertEquals(Math.min(day, 34), Butterfly.lineCount(day));
            assertEquals(day <= 34 ? 0 : Math.min(day - 34, 34), Butterfly.permanentGold(day));
            assertEquals((day - 1) % 34, Butterfly.currentIndex(day));
        }
    }

    @Test public void newLineTracesFor1800MillisecondsAfterEntranceDelay() {
        assertEquals(0, Butterfly.trace(700), 0);
        assertEquals(.875f, Butterfly.trace(1600), .0001f);
        assertEquals(1, Butterfly.trace(2500), 0);
        assertEquals(1, Butterfly.trace(6000), 0);
    }

    @Test public void sunTracksTheSelectedCityAndMovesOnMinuteBoundaries() {
        ZonedDateTime start = ZonedDateTime.parse("2027-01-01T06:00:00+05:45[Asia/Kathmandu]");
        assertEquals(0, Horizon.positionAt(start), 0);
        assertEquals(.5f, Horizon.positionAt(start.plusHours(6).plusSeconds(59)), 0);
        assertEquals(719f / 720, Horizon.positionAt(start.plusHours(12).minusSeconds(1)), 0);
        assertEquals(0, Horizon.positionAt(start.plusHours(12)), 0);
        assertEquals(.5f, Horizon.positionAt(start.plusHours(18)), 0);
    }

    @Test public void shortAndLongNightsUseElapsedMinutesAcrossDst() {
        ZonedDateTime spring = ZonedDateTime.parse("2026-03-07T18:00:00-05:00[America/New_York]");
        ZonedDateTime autumn = ZonedDateTime.parse("2026-10-31T18:00:00-04:00[America/New_York]");
        assertEquals(.5f, Horizon.positionAt(spring.plusMinutes(330)), 0);
        assertEquals(.5f, Horizon.positionAt(autumn.plusMinutes(390)), 0);
        assertEquals(0, Horizon.positionAt(spring.plusHours(11)), 0);
        assertEquals(0, Horizon.positionAt(autumn.plusHours(13)), 0);
        assertTrue(Horizon.positionAt(autumn.plusMinutes(510)) > Horizon.positionAt(autumn.plusMinutes(450)));
    }
}
