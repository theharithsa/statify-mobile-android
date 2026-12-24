package com.statify.app;

/** Offline Bengaluru samples. All stories and reflections are fictional. */
final class Edition {
    static final String[] period = {"Midnight", "Morning", "Noon", "Evening"};
    static final String[] weather = {"19°  Clear", "21°  Mist", "28°  Sunny", "23°  Light rain"};

    // Topic positions are persisted with votes. Append new interests rather than reordering.
    static final String[] topics = {
        "Nature", "Culture", "Sports", "Politics", "Philanthropy", "Technology", "Music",
        "Food", "Science", "Books", "Travel", "Design", "Business", "Wellness"
    };

    static final class Story {
        final int topic;
        final String headline, thought, body;

        // Live editions provide a licensed headline and a link, without article copy.
        Story(int topic, String headline, String thought) {
            this.topic = topic;
            this.headline = headline;
            this.thought = thought;
            this.body = "";
        }

        private Story(int topic, String headline, String thought, String lead, String detail) {
            this.topic = topic;
            this.headline = headline;
            this.thought = thought;
            this.body = lead + "\n\n" + detail;
        }
    }

    private static final Story[][] samples = {
        {
            new Story(0, "Lake survey records the return of night herons",
                "The world can take a turn while you rest.",
                "Birdwatchers near a Bengaluru lake counted a small group of night herons moving between the reeds at dusk. It was the first time the birds appeared in this season’s survey.",
                "The group had been counting birds just after sunrise. An evening walk revealed a second shift of visitors, and the volunteers now plan to keep both times on the calendar."),
            new Story(0, "A new walking trail winds beneath Cubbon Park’s rain trees",
                "Take the long way if it gives you room to think.",
                "A short walking loop through Cubbon Park follows a line of old rain trees. The path bends around their exposed roots and passes two benches in the shade.",
                "Volunteers tested the route on early walks with neighbours. They moved the last turn to a quieter stretch where walkers could hear the birds above the morning traffic."),
            new Story(0, "Volunteers plant shade trees along a lakeside path",
                "Someone planted the shade you stand in.",
                "A group of neighbours has planted saplings beside a stretch of lake path where walkers usually turn back in the midday heat. The group chose the spots by tracing the reach of existing shade.",
                "Each row has a pair of volunteers to look after it. The group plans to repeat its shade map every summer as the canopies grow."),
            new Story(0, "Rain brings a chorus of frogs back to the lake",
                "Let the rain have the last word today.",
                "After an evening shower, walkers heard a low chorus near the shallow end of a neighbourhood lake. The sound came from several patches of reeds just beyond the path.",
                "A group of students recorded short clips from the bank. They are building an audio diary of the lake through the seasons, with a minute of quiet before every recording."),
            new Story(0, "A rooftop garden opens its gates for a night bloom",
                "Some things unfold while the city sleeps.",
                "A few neighbours gathered on a terrace in Basavanagudi to watch a night-flowering cactus open. The first bud had been closed when the gardeners finished their evening rounds.",
                "They put a phone on a tripod beside the pot and took a picture every few minutes. By morning the group had a short film of the whole bloom."),
            new Story(0, "Morning walkers map tree canopies in Cubbon Park",
                "Give the morning a few minutes of your own.",
                "Early walkers in Cubbon Park have started sketching the outlines of the trees above their favourite paths. Each group draws the same stretch from a different bench.",
                "The sketches show small pockets of sky where young trees grow between older ones. A second round after the rains will capture how the gaps change."),
            new Story(0, "Balcony gardeners swap cuttings on a shaded terrace",
                "A small start can outgrow its first pot.",
                "Rows of mint, jasmine and curry leaf cuttings filled a terrace in Jayanagar during a lunchtime plant exchange. The pots carried handwritten notes about light and watering.",
                "Several gardeners arrived with empty containers and left with their first plants. The group plans to bring the same pots back in a month to compare new growth."),
            new Story(0, "An evening walk follows the flight of fruit bats",
                "Look up once before you call it a day.",
                "As the streetlights came on, a group of walkers in Malleshwaram followed the silhouettes of fruit bats above a line of fig trees.",
                "The walk ended on a quiet side street where the group could see the bats cross a gap in the canopy. Students marked the view on a hand-drawn map for the next outing.")
        },
        {
            new Story(1, "A city library extends its weekend reading hours",
                "Leave a bookmark in today. Come back tomorrow.",
                "A neighbourhood library in Bengaluru has kept one reading room open late for a weekend trial. Students and people finishing evening shifts filled the long table by the windows.",
                "The library moved its returns desk closer to the entrance so readers could settle in without interruptions. Staff will use a visitor log to decide which hours to keep."),
            new Story(1, "A morning concert returns to the park bandstand",
                "Listen before the day asks you to make a sound.",
                "Morning walkers paused at a park bandstand in Bengaluru as a flute and a pair of drums opened a short outdoor concert. Some listeners stayed on the steps while others made another slow lap.",
                "The players left the last piece open to requests. A tune hummed from the back of the group became the closing number, with the audience keeping time."),
            new Story(1, "Local artists turn a metro wall into a garden mural",
                "Give one idea a little more room today.",
                "An artists’ collective has filled a blank wall near a metro entrance with paintings of flowers found along the surrounding streets. A trail of painted leaves connects the panels.",
                "The artists worked from photographs gathered on neighbourhood walks. Near the end of the wall, a small patch remains open for sketches from a nearby school."),
            new Story(1, "Neighbourhood bookshops host an evening of poetry",
                "Keep one line from today worth hearing again.",
                "Independent bookshops in Indiranagar moved their shelves aside for an evening of short readings. Visitors could take a seat at any shop and stay for a single poem.",
                "Readers moved between Kannada, English and several other languages. At the last stop, the audience wrote down favourite lines for a display in the window."),
            new Story(1, "An old cinema brings back its late show for short films",
                "The credits can roll before every question is answered.",
                "A small cinema in central Bengaluru has given its last screening of the day to short films. Each film follows a different part of the city after the shops close.",
                "The closing sequence shows a flower market waking up before dawn. The organisers plan to pair the films with an exhibition of stills in the foyer."),
            new Story(1, "Students take the first set at a garden concert",
                "Let the first note be a little unsteady.",
                "Students opened a morning concert in a garden near Lalbagh with a piece they had rehearsed in pairs. The audience sat in a loose circle under the trees.",
                "Each pair played a few bars before handing the melody to the next. The group plans to leave the opening set to new performers throughout the season."),
            new Story(1, "A courtyard exhibition traces the city through hand lettering",
                "Your way of leaving a mark is worth keeping.",
                "Painted shop names and old bus boards are the subject of a small exhibition in a Bengaluru courtyard. Visitors can compare photographs with lettering drawn by hand on fresh boards.",
                "A sign painter has set out brushes and offcuts of wood for anyone curious about the process. The practice pieces will fill the final panel of the show."),
            new Story(1, "A shadow play lights up a neighbourhood courtyard",
                "Even a small light can fill a wall.",
                "A theatre group stretched a cotton sheet across a courtyard in JP Nagar for an evening of shadow puppetry. The opening scene recreated a busy street with paper buses and bicycles.",
                "After the show, the performers invited the audience behind the screen. A handful of tiny cutouts had made the entire skyline.")
        },
        {
            new Story(2, "A neighbourhood football league reserves a pitch for beginners",
                "You can be new at something at any age.",
                "A weekend football league in HSR Layout has set aside a smaller pitch for adults playing their first match. The teams change every ten minutes so late arrivals can join in.",
                "Regular players take turns explaining the rules from the sidelines. A box of spare boots and shin guards sits beside the registration table."),
            new Story(2, "Runners add a walking group to a popular lake loop",
                "There’s a pace that lets you keep going.",
                "A running club in south Bengaluru has added a walking group to its lake circuit. The new group starts a little earlier, so everyone finishes at the same tea stall.",
                "Two volunteers take turns at the back of the pack. They chose the meeting point after members said the conversation after a run was what brought them back."),
            new Story(2, "A public court makes room for mixed doubles at lunch",
                "Ask someone to play on your side.",
                "Badminton players in Koramangala have opened a lunchtime doubles session to anyone who arrives without a partner. Players write their first names on a board and pair up in order.",
                "Short games keep the queue moving. A nearby sports shop has lent a few rackets for people dropping in from work."),
            new Story(2, "Street cricketers start a tennis-ball league under lights",
                "One missed catch can end with another chance.",
                "A floodlit ground in east Bengaluru is hosting short cricket matches for teams formed on neighbouring streets. The organisers chose a six-over format to fit several games into an evening.",
                "Teams rotate fielding positions after each over. Even the newest players get a turn at the wicket before the lights go out.")
        },
        {
            new Story(3, "Residents sketch a quieter route to a neighbourhood school",
                "A familiar street looks different at a child’s height.",
                "Parents and shopkeepers brought hand-drawn maps to a ward discussion in Bengaluru. Each map marked a crossing where children had to step around parked vehicles on the way to school.",
                "The group agreed to walk the route together at the start of the school day. Its notes will accompany a request for changes to the crossings."),
            new Story(3, "A ward meeting tries shorter speaking turns",
                "Leave enough silence for another voice.",
                "A neighbourhood forum in Rajajinagar tried a two-minute opening round at its latest public meeting. Residents could speak, pass or ask a volunteer to read a written note.",
                "Several first-time speakers raised questions about bus stops and broken pavements. The group put the unanswered questions at the top of its next agenda."),
            new Story(3, "A public budget workshop puts street repairs on the map",
                "One clear question can change a whole conversation.",
                "At a workshop in a community hall, residents marked proposed repairs on a large street map. They matched each project to a line in a sample ward budget.",
                "Small groups compared the cost of repairing individual footpaths with doing a full stretch at once. The next session will focus on how residents can follow a proposal through review."),
            new Story(3, "A local forum translates meeting notes into Kannada and English",
                "Make the conversation easier to enter.",
                "Volunteers in a Bengaluru neighbourhood are preparing short accounts of public meetings in Kannada and English. The first edition covers a proposed change to parking near a market.",
                "The notes separate decisions from suggestions still under review. Printed copies are going to the local library for readers who rarely use the forum’s online group.")
        },
        {
            new Story(4, "A community kitchen starts a shared lunch shelf",
                "A place at the table can say more than a speech.",
                "A community kitchen in Jayanagar has set aside a shelf of packed lunches for visitors to pick up during the afternoon. Each parcel carries a list of ingredients and the time it was packed.",
                "Neighbours have divided the work into short shifts. Some cook, others pack the meals, and a final team collects the reusable containers."),
            new Story(4, "An equipment library lends school sports kits for a season",
                "What you’ve outgrown could be someone’s first pair.",
                "A group of parents in Bengaluru has turned a spare room into a lending library for sports equipment. Students can borrow a kit for a full school season.",
                "Volunteers sort the donations by size and repair straps and handles before each loan. The first rack to empty held small cricket pads."),
            new Story(4, "Volunteers open a weekend desk for help with online forms",
                "Something easy for you might give someone an hour back.",
                "A neighbourhood library has offered a desk to volunteers who explain online forms and appointment systems. Visitors practise on sample pages before using their own devices.",
                "The team has also drawn a set of large-print guides. Each one covers a single task, from finding a form to saving a receipt."),
            new Story(4, "A birthday book drive fills the shelves of a reading room",
                "Pass on a story you still remember.",
                "A group of friends in Whitefield collected children’s books in place of birthday gifts. Their first delivery filled two low shelves in a community reading room.",
                "Each donor tucked in a handwritten note about a favourite character. Children have started adding their own recommendations on the backs of the cards.")
        },
        {
            new Story(5, "A repair club gives old keyboards a second life",
                "Look for the one small thing that needs fixing.",
                "A repair club in Bengaluru has taken apart a box of discarded keyboards. Most had been put aside because a single key stuck or a cable had worn through.",
                "The group is using working parts from damaged boards to complete a set for a community computer room. Volunteers saved one open keyboard to show visitors how the switches work."),
            new Story(5, "Students build a pocket map that works offline",
                "Build for the moment when things go wrong.",
                "A student team has made a small offline map of the lanes around a Bengaluru bus terminal. It marks entrances, pedestrian crossings and places to sit while waiting.",
                "The team tested the map by handing phones in airplane mode to visitors. Their most frequent request was a clearer way to tell which side of the road they were on."),
            new Story(5, "A coding group turns its lunch break into office hours",
                "Show someone the part where you got stuck.",
                "Developers in a shared office in Bellandur have opened a weekly table for questions about personal coding projects. Each visitor brings one problem and a short example.",
                "The first sessions covered a stubborn calendar error and a page that looked different on small phones. A notebook of useful fixes stays on the table between meetings."),
            new Story(5, "An audio guide helps visitors find their way around a gallery",
                "Pick one detail and describe it well.",
                "A small gallery in Bengaluru is testing an audio guide that starts at its front gate. Spoken directions lead visitors from the street to the ticket counter and on to the exhibition rooms.",
                "Testers asked for fewer turns in each instruction and a pause at every doorway. The new recordings include the sound of a courtyard fountain as a landmark.")
        },
        {
            new Story(6, "Field recordings turn a Bengaluru street into a song",
                "There’s a rhythm hiding in your ordinary day.",
                "A group of musicians recorded bicycle bells, tea glasses and the sliding shutters of shops on a single street. The sounds form the percussion track of their latest piece.",
                "The players kept the order in which they heard each sound. The song ends with a metal gate swinging shut after the final bus goes by."),
            new Story(6, "A neighbourhood choir welcomes singers without auditions",
                "It’s easier to find your note beside someone else.",
                "A choir in north Bengaluru has opened its rehearsals to anyone willing to learn a short chorus. New singers sit between two regular members for their first session.",
                "The group starts with a tune chosen by a newcomer. Members record each part separately so people can practise at home before the next rehearsal."),
            new Story(6, "A vinyl listening room sets aside an hour for album sides",
                "Let a favourite song take up its whole three minutes.",
                "A small record shop in Bengaluru has cleared space for a few chairs and a turntable. Visitors can suggest one side of a record to play from beginning to end.",
                "The shop keeps a box of handwritten sleeve notes from listeners. Some describe where they first heard the music, while others point out a change of tempo to listen for."),
            new Story(6, "An open stage pairs poets with percussionists",
                "Try saying it once in your own rhythm.",
                "At a small venue in Indiranagar, poets and percussionists have been drawing names from a bowl to form pairs. Each pair has a few minutes to rehearse before taking the stage.",
                "One performance used the pauses in a poem as its entire drum part. The organisers are keeping a recording of each pairing for the performers.")
        },
        {
            new Story(7, "A market stall brings back recipes from handwritten notebooks",
                "Cook something that reminds you of a person.",
                "A stall at a weekend market in Bengaluru is serving dishes copied from family notebooks. Next to each dish is a photograph of the original recipe, complete with crossed-out instructions.",
                "The cooks have kept the measurements in cups and handfuls. Visitors can add a note about how the same dish is made in their kitchen."),
            new Story(7, "A dosa counter opens a breakfast table for solo diners",
                "A good morning can start with a seat by the window.",
                "A small breakfast counter in Basavanagudi has replaced a row of individual tables with one long bench overlooking the road. Diners collect a token and take the next open seat.",
                "Regulars have begun keeping the end of the table free for newspapers. A stack of steel tumblers sits beside the morning’s first batch of filter coffee."),
            new Story(7, "Home cooks trade lunchbox ideas at a neighbourhood market",
                "Change one ingredient in a familiar routine.",
                "A group of home cooks has started a recipe exchange beside a vegetable stall in Bengaluru. Each week the stallholder picks one seasonal ingredient for the group to work with.",
                "The first round produced a chutney, a rice dish and a quick stir-fry. Visitors can take a handwritten card and bring back their own version the following week."),
            new Story(7, "A bakery makes room for an evening bread exchange",
                "Ask for the recipe while you’re still at the table.",
                "Home bakers gathered at a small bakery in east Bengaluru with loaves wrapped in cotton cloth. Each loaf came with a card listing the flour, resting time and oven temperature.",
                "The bakers cut slices for a shared tasting and traded notes about the city’s changing weather. A table near the door held small jars of starter to take home.")
        },
        {
            new Story(8, "A terrace telescope brings the moon into focus",
                "A closer look can change a familiar shape.",
                "An astronomy club has set up a telescope on a terrace in Bengaluru for a series of small viewing sessions. Visitors sketch the edge of the moon before and after looking through the eyepiece.",
                "The club keeps the sketches in date order. On the newest page, several drawings show the same line of shadows along the edge of a crater."),
            new Story(8, "Students compare rainfall across three neighbourhoods",
                "Curiosity can start with an empty jar.",
                "Students in three parts of Bengaluru are comparing rainfall with a set of matching gauges. Each team measures the water at the same time and marks the level on a shared chart.",
                "The most interesting entries so far are the days when one gauge stays dry. The students are adding notes about wind and nearby buildings to help explain the differences."),
            new Story(8, "A science club tracks the path of a shadow",
                "Stand still long enough to notice what moves.",
                "A science club has drawn a series of chalk marks around a post in a school courtyard. Every half hour a student marks the tip of its shadow and writes down the time.",
                "The group plans to photograph the pattern from an upstairs window. A second set of marks next month will show how the arc changes."),
            new Story(8, "An open lab puts pond water under the microscope",
                "There’s a lot going on in a quiet drop of water.",
                "Visitors to a community science lab in Bengaluru have been examining water samples from garden ponds. A camera above the microscope projects each slide onto a large screen.",
                "The lab has set out sketch pads beside the screen. Visitors compare drawings before the volunteers identify some of the tiny organisms moving across the slide.")
        },
        {
            new Story(9, "A bookshop collects the notes readers leave in the margins",
                "Write down the question the page left you with.",
                "A second-hand bookshop in Bengaluru is inviting readers to copy their own margin notes onto cards. The cards sit beside the books in a small display near the entrance.",
                "Some notes challenge a character’s decision. Others record the place where a reader finished the final chapter. The shop will put a selection into a booklet."),
            new Story(9, "A reading group starts with twenty minutes of quiet",
                "Give a page the same attention you’d give a friend.",
                "A reading group in a Bengaluru park has set aside the first part of each meeting for silent reading. Members bring their own books and settle on a row of benches.",
                "When a small bell rings, anyone can introduce a character or read a short passage. Several members have started swapping books on the walk back to the gate."),
            new Story(9, "A tiny lending library opens beside a bus stop",
                "A few spare minutes can hold a whole story.",
                "A weatherproof cupboard beside a bus stop in Bengaluru now holds short stories, comics and slim collections of essays. Commuters can borrow a book and return it on another journey.",
                "The neighbours who look after the cupboard have put the shortest reads on the top shelf. A notebook inside the door records requests for the next batch."),
            new Story(9, "Readers trade the first pages of unfinished novels",
                "A first draft only needs to give you a second one.",
                "A writing circle in Bengaluru has opened its monthly meeting to anyone with a first page to share. The pages go into a basket and are read aloud without the writers’ names.",
                "Listeners write down one thing they want to know next. The writers take those questions home to use as prompts for the next chapter.")
        },
        {
            new Story(10, "A sketch map connects the city’s quieter railway stops",
                "Your next trip could start a few stops from home.",
                "A group of rail enthusiasts has drawn a pocket map of short journeys from Bengaluru. Each page pairs a station sketch with a nearby walk and a place to stop for tea.",
                "The group tested each walk with someone visiting for the first time. Several routes now begin with a drawing of the station exit seen from the platform."),
            new Story(10, "A heritage walk follows the old names of market lanes",
                "Ask how a street got its name.",
                "A walking group in central Bengaluru has traced a route through lanes named after the trades once practised there. The route begins beside a row of small workshops.",
                "At each stop the group compares a sketch of an older storefront with the building that stands there today. Shopkeepers have contributed family photographs for the next walk."),
            new Story(10, "A cycle group maps a slower ride across south Bengaluru",
                "Plan a little time to get pleasantly sidetracked.",
                "Cyclists in south Bengaluru have joined several quiet lanes into a weekend route. The ride links a plant nursery, a public garden and a row of breakfast stalls.",
                "The group marked water stops and places to lock up along the way. Riders can leave the route at several points and return by metro."),
            new Story(10, "Photographers trace a bus journey from end to end",
                "Look out of a different window on the way home.",
                "A group of photographers has documented the view from both sides of a Bengaluru bus route. Each photographer chose one stop and returned at the same hour over several days.",
                "The finished series follows the route in order. A foldout strip places a busy junction beside a quiet stretch of trees just one stop away.")
        },
        {
            new Story(11, "A studio turns leftover fabric into a colour archive",
                "Keep a scrap of the idea you nearly threw away.",
                "A textile studio in Bengaluru is sorting fabric offcuts into a public collection of swatches. Each piece carries a note about its weave and where it came from.",
                "Students can pull out a drawer and compare the way several fabrics catch the light. The smallest scraps have been stitched together into a cover for the catalogue."),
            new Story(11, "A wayfinding project tests new signs at a market",
                "Read it once through a stranger’s eyes.",
                "Design students have put temporary direction signs at the entrances to a neighbourhood market. The signs use simple drawings to mark the produce stalls, exits and drinking water.",
                "Volunteers watched visitors try to find the same three places. They moved one arrow after noticing that a stack of crates hid it whenever the vegetable delivery arrived."),
            new Story(11, "A furniture workshop builds a bench from an old door",
                "The next use might be hiding on the other side.",
                "A workshop in north Bengaluru has turned a discarded wooden door into a long bench for a courtyard. The makers left a small patch of the original paint visible beneath the seat.",
                "Visitors helped choose the height by trying out a rough model. The handle now sits at one end of the bench as a hook for bags."),
            new Story(11, "Poster artists limit a print show to black and white",
                "Try making one decision fewer.",
                "A print studio in Bengaluru has invited artists to make posters using only black ink and white paper. Each artist received the same size sheet and a single word to work with.",
                "Several posters use folded paper to cast shadows across the letters. Others leave most of the sheet blank, with a small drawing tucked into one corner.")
        },
        {
            new Story(12, "Local makers share a shop window for a week",
                "Make a little room for someone else’s work.",
                "A row of shops in Bengaluru has opened its front windows to independent makers. Each window holds a small selection of products and a card introducing the person behind them.",
                "The displays rotate at the end of the week. The shopkeepers are tracking which questions visitors ask so the next group can improve its labels."),
            new Story(12, "A neighbourhood market sets up stalls for first-time sellers",
                "The first person who stops is worth listening to.",
                "A weekend market in Bengaluru has reserved a row of small tables for people selling something they made for the first time. The organisers supply signs, chairs and a shared packing counter.",
                "At closing time the sellers compare notes on pricing and customer questions. Several have already changed how they explain their products."),
            new Story(12, "Small cafés pool their orders for reusable takeaway cups",
                "A small order can get bigger when you ask around.",
                "A group of independent cafés in east Bengaluru has placed a joint order for reusable cups. Customers in the trial can return an empty cup to any participating counter.",
                "The cafés have chosen the same lid and cup size to simplify sorting. They will review return rates before deciding whether to add more locations."),
            new Story(12, "A workshop pairs new shopkeepers with retired traders",
                "Ask someone what they wish they’d known on day one.",
                "A traders’ group in Bengaluru has invited retired shopkeepers to run small evening workshops. The first session focused on how much stock to keep on a crowded shelf.",
                "Participants brought sample orders and sketched their shop layouts. The next meeting will look at the quieter months between festival seasons.")
        },
        {
            new Story(13, "A reading room introduces an hour without devices",
                "You can leave a message unanswered for a little while.",
                "A community reading room in Bengaluru has set aside a quiet hour for visitors who want a break from screens. People can leave their phones in small lockers or keep them switched off.",
                "The room has a shelf of puzzles and a table facing the garden. A few visitors have been using the hour to write letters."),
            new Story(13, "A walking group saves its first lap for quiet",
                "Let the morning arrive before the messages do.",
                "A group of morning walkers in Bengaluru has agreed to spend the first lap of its usual route in silence. Members choose their own pace and meet again at a familiar bench.",
                "The conversation starts on the second lap. Some walkers have begun bringing a small notebook to jot down the things they notice along the way."),
            new Story(13, "Office neighbours turn a terrace into a lunch space",
                "Take your lunch somewhere you can see the sky.",
                "People working in a shared building in Bengaluru have moved a few tables onto a shaded terrace. A corner that once held spare chairs now doubles as a lunch spot.",
                "The group keeps a small shelf of board games near the door. A rota gives each floor a turn looking after the plants and clearing the tables."),
            new Story(13, "An evening sketch circle welcomes unfinished drawings",
                "You can put the pencil down and come back later.",
                "A small group in a Bengaluru park has started meeting to draw the same view as the light changes. Everyone stops when the first row of path lights comes on.",
                "The drawings go back into their owners’ notebooks at the end of the session. Several regulars return to the same page each week and add a little more.")
        }
    };

    private static final Story[] sensitive = {
        new Story(-1, "Families move to temporary shelters after flooding near a lake",
            "Take this hour slowly. There’s no right way to feel.",
            "Several families from streets near a lake in Bengaluru are staying in temporary accommodation after heavy rain left water inside their homes.",
            "A community hall has made space for families to sit together. The timing of their return home remains uncertain."),
        new Story(-1, "Neighbours hold a quiet gathering after a local loss",
            "It’s okay if words are hard to find today.",
            "Residents of a Bengaluru neighbourhood gathered in a courtyard to remember a longtime member of their community. Some brought flowers and others spent a few minutes in silence.",
            "The organisers set aside a table for written memories. The notes will be shared privately with the family."),
        new Story(-1, "A local market remains closed while traders assess storm damage",
            "You don’t have to work everything out today.",
            "A section of a Bengaluru market remains closed after a storm damaged several stalls. Traders are assessing the extent of the damage to their goods and equipment.",
            "The market association is gathering reports from individual stallholders. A reopening date has yet to be confirmed."),
        new Story(-1, "Families wait for updates after an apartment fire",
            "There’s room for whatever you’re feeling right now.",
            "Residents of an apartment building in Bengaluru are waiting for information about when they may return after a fire. Several families are staying with relatives.",
            "A nearby community centre has made a room available for residents who need a place to gather. The cause of the fire remains under review.")
    };

    static Story story(int slot, int topic, int daySeed) {
        if (topic == -1) return sensitive[slot];
        Story[] options = samples[topic];
        // Nature and Culture have time-specific pairs. Other interests rotate daily.
        int offset = options.length == 8 ? 4 * Math.floorMod(daySeed, 2) : Math.floorMod(daySeed, 4);
        return options[(slot + offset) % options.length];
    }

    // Original fixture API for clients that only need a title or a thought.
    static final String[][] stories = new String[period.length][topics.length];
    static final String[][] thoughts = new String[period.length][topics.length];
    static {
        for (int slot = 0; slot < period.length; slot++) {
            for (int topic = 0; topic < topics.length; topic++) {
                Story sample = story(slot, topic, 0);
                stories[slot][topic] = sample.headline;
                thoughts[slot][topic] = sample.thought;
            }
        }
    }

    static int slot(int hour) { return hour / 6; }
    static double score(int yes, int no) { return (1.0 + yes) / (2 + yes + no); }
    static int select(double nature, double culture, int slot) {
        return nature == culture ? slot % 2 : nature > culture ? 0 : 1;
    }
}
