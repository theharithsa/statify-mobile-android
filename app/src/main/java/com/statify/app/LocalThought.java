package com.statify.app;

/**
 * Short, original reflections for the selected city's clock. No news, weather,
 * location claims or inferred mood. These are display text, never story records.
 */
final class LocalThought {
    private LocalThought() {}

    private static final String[][] REFLECTIVE = {
        {
            "The quietest hour can hold a question without needing an answer.",
            "You can put a bookmark in a day that didn’t quite make sense.",
            "There’s room in the dark for things that are still taking shape.",
            "A thought can visit tonight without moving in.",
            "Even a long night arrives one minute at a time.",
            "Some things become clearer after we’ve stopped looking for a while."
        }, {
            "What would you like to notice before the day gets busy?",
            "A familiar morning can still surprise you in a small way.",
            "The first thing on your mind needn’t set the pace for the day.",
            "Who taught you something you still use every morning?",
            "There’s a little space between waking up and deciding what matters.",
            "What part of yesterday would you like to bring into today?"
        }, {
            "What has quietly gone well since you woke up?",
            "Halfway through a day, you can still change its direction.",
            "A pause can make room for an idea that couldn’t get a word in.",
            "Which part of the morning would you like to remember?",
            "The middle of the day is a good place for a second beginning.",
            "What would the rest of today look like at your own pace?"
        }, {
            "What did someone do today that made things a little easier?",
            "A day can be worth keeping for a single conversation.",
            "Which small moment from today deserves a second look?",
            "The work you leave unfinished has a place in tomorrow, too.",
            "Some of the best parts of a day never make it onto a list.",
            "What felt a little more familiar today than it did yesterday?"
        }
    };

    private static final String[][] PRACTICAL = {
        {
            "One line on paper can hold tomorrow’s first task for you tonight.",
            "A glass of water within reach is one small kindness for later.",
            "If an idea is keeping you company, a few words can save it for morning.",
            "A spot for your keys tonight can spare you a search tomorrow.",
            "One less light or sound might make this hour a little gentler.",
            "Tomorrow’s list can be as short as the first thing you’d like to try."
        }, {
            "What could you set out now to make your next hour easier?",
            "One message this morning could settle a question you’ve been carrying.",
            "There might be room for ten minutes of something that’s just yours.",
            "A first draft can start with the sentence you already know.",
            "Which part of your plan could you make simpler this morning?",
            "A little space between the first two tasks can change the pace of a day."
        }, {
            "What’s one thing you could take off your list this afternoon?",
            "A short break between tasks can give the next one a cleaner start.",
            "A few minutes away from the screen might give your eyes a welcome rest.",
            "Which question could you ask instead of working around it all afternoon?",
            "A note about where you left off can make it easier to take a break.",
            "One small favour might save someone a long afternoon."
        }, {
            "A few words of thanks can tell someone exactly what helped today.",
            "What could you leave ready for yourself in the morning?",
            "A short note can keep a good idea from getting lost overnight.",
            "There might be time tonight for one page of a book you miss.",
            "Which unfinished task could you give a smaller first step tomorrow?",
            "A clear corner of a table can be enough space to start again."
        }
    };

    private static final String[][] MOTIVATIONAL = {
        {
            "You’ve done enough to let this day come to a close.",
            "You can give yourself another chance in the morning.",
            "Your effort still counts on nights when the result feels far away.",
            "A slow night doesn’t decide what tomorrow can hold.",
            "You’re allowed to leave the next decision for daylight.",
            "Even in a difficult hour, you deserve the same kindness you offer others."
        }, {
            "You can begin today with what you already have.",
            "A small start is a real start, even if nobody else sees it.",
            "You’re allowed to learn as you go this morning.",
            "Today has room for another attempt at something you care about.",
            "Your first step can be smaller than the one you pictured.",
            "There’s courage in showing up while you’re still finding your way."
        }, {
            "You’re allowed to start again in the middle of a day.",
            "The effort you made this morning still matters if your plans change.",
            "You have time to choose one thing that matters to you this afternoon.",
            "A change of pace can help you keep going in your own way.",
            "You can ask for a hand with the part that feels too big.",
            "One difficult morning leaves room for a different afternoon."
        }, {
            "The small things you kept doing today deserve some credit.",
            "You made choices today with what you knew at the time.",
            "You can be proud of what you tried, even while you’re learning.",
            "There’s strength in knowing when to call it a day.",
            "You’re allowed to feel good about a step that only you can see.",
            "Whatever remains on your list, you can make room for yourself tonight."
        }
    };

    static String forWindow(long window, String style) {
        int slot = Math.floorMod(window, 4);
        long day = Math.floorDiv(window, 4);
        String[] lines;
        switch (style) {
            case "reflective": lines = REFLECTIVE[slot]; break;
            case "practical": lines = PRACTICAL[slot]; break;
            case "motivational": lines = MOTIVATIONAL[slot]; break;
            default:
                int rotation = Math.floorMod(day + slot, 3);
                lines = rotation == 0 ? REFLECTIVE[slot] : rotation == 1 ? PRACTICAL[slot] : MOTIVATIONAL[slot];
                day = Math.floorDiv(day, 3);
        }
        return lines[Math.floorMod(day, lines.length)];
    }
}
