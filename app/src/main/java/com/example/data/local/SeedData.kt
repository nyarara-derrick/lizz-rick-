package com.example.data.local

import java.util.Calendar

object SeedData {

    fun defaultReunionMillis(): Long {
        return Calendar.getInstance().apply {
            set(Calendar.YEAR, 2026)
            set(Calendar.MONTH, Calendar.DECEMBER)
            set(Calendar.DAY_OF_MONTH, 20)
            set(Calendar.HOUR_OF_DAY, 12)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    fun relationshipStartMillis(): Long {
        return Calendar.getInstance().apply {
            set(Calendar.YEAR, 2026)
            set(Calendar.MONTH, Calendar.DECEMBER)
            set(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    fun oneMonthAnniversaryMillis(): Long {
        return Calendar.getInstance().apply {
            set(Calendar.YEAR, 2027)
            set(Calendar.MONTH, Calendar.JANUARY)
            set(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    fun nextDateNightMillis(): Long {
        return Calendar.getInstance().apply {
            set(Calendar.YEAR, 2026)
            set(Calendar.MONTH, Calendar.DECEMBER)
            set(Calendar.DAY_OF_MONTH, 21)
            set(Calendar.HOUR_OF_DAY, 19)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    val initialCountdowns: List<CountdownEntity> = listOf(
        CountdownEntity(
            remoteId = "seed_countdown_1",
            title = "Reunion After Auntie's Place",
            targetMillis = defaultReunionMillis(),
            isSelected = true,
            isDefault = true
        ),
        CountdownEntity(
            remoteId = "seed_countdown_2",
            title = "1 Month Anniversary",
            targetMillis = oneMonthAnniversaryMillis(),
            isSelected = false,
            isDefault = true
        ),
        CountdownEntity(
            remoteId = "seed_countdown_3",
            title = "Next Date Night",
            targetMillis = nextDateNightMillis(),
            isSelected = false,
            isDefault = true
        )
    )

    private val flagshipNotes: List<String> = listOf(
        "I fell for your soul way before I ever held your hand, Lizz. Every second away at my auntie's place just reminds me how deeply you own my heart. 💜",
        "Loving my stunning 19-year-old queen is the easiest, most natural thing I’ve ever done at 18. Counting the hours until you’re back in my arms. 👑💜",
        "Every time the countdown ticks down, I picture the exact moment I pull you into the longest hug and never let go. Almost home to you, baby. 🫂✨",
        "Saying yes to us on December 1st made me the proudest guy alive. Nobody could ever compare to my 19-year-old queen. 🌹🔥",
        "Are you made of December magic? Because since the 1st, every single thought in my head starts and ends with your smile. 😍💫",
        "Being away at my auntie's place only proves one thing: distance can stretch the miles, but it will never touch how close my soul is to yours. 🏡💭",
        "I didn't fall in love with just your pretty face—I fell for the kindness, fire, and warmth in your soul first. Everything else is just a blessing. 💖✨",
        "Quick reminder for my 19-year-old queen: you don't have to carry anything heavy alone today. Let me hold you close when I'm back in your arms. 🤍👑",
        "If I had to choose all over again at the computer hub, I’d still walk straight up to you and fall even harder. Best decision of my life, Lizz. 💻💜",
        "Hold that pretty smile for me just a little longer—every tick on that clock brings me closer to wrapping my arms around you. ⏳💍",
        "Just in case nobody told you today: you are breathtaking, brilliant, and completely adored by an 18-year-old guy who can't stop thinking about you. ✨💘",
        "Even royal purple looks prettier when I imagine you wearing it. Everything sweet in my world reminds me of you, Lizz. 💜👑",
        "Remember those quick hellos at the computer hub? Look at us now—turning small talk into the sweetest love story I’ve ever known. 💻✨",
        "My favorite notification will always be your name lighting up my screen. Never doubt how crazy I am about you, baby. 📱💞",
        "If kisses were seconds on this countdown, I’d owe you a lifetime by the time I walk back through your door. Counting down to your arms! 😘⏳",
        "You make 18 feel fearless and every single tomorrow worth waiting for. I’m locked in with you, Lizz—heart, mind, and soul. 🔒💜",
        "Sometimes I catch myself replaying the sound of your laugh and grinning like a fool at my auntie’s house. You have me completely wrapped around your finger. 😊💫",
        "You don’t need a crown for everyone to see you’re royalty, but you’ll always be my 19-year-old queen. 👑✨",
        "No matter how busy the day gets, you are my calm, my peace, and my favorite place to rest my heart. 🤍💜",
        "I fell for your soul first, and every day since December 1st has only given me a hundred new reasons to fall deeper. 💖🌹",
        "Excuse me, miss—did it hurt when you walked into the computer hub and casually stole my whole heart? Asking for a hopelessly smitten boyfriend. 😉💘",
        "Every mile between my auntie's place and you is temporary. What I feel for you? Permanent. ♾️💜",
        "When I get back in your arms, I'm stealing at least ten minutes of uninterrupted cuddles before I even let you speak. Fair warning! 🫂💞",
        "You glow differently when you're happy, Lizz, and making sure you stay smiling is my favorite full-time job. ☀️✨",
        "Today, tomorrow, and every December after this—I'm yours, completely and unapologetically. I love you more than words can fit in this jar. 💍💜",
        "Just like purple butterflies, you brought color, wonder, and gentle magic straight into my life without even trying. 🦋💜",
        "Wait—is your middle name Wi-Fi? Because ever since the computer hub, I’ve felt a crazy strong connection to you. 😉💻",
        "Every purple butterfly I see reminds me of the quiet flutter in my chest whenever you look at me with those eyes. 🦋✨",
        "I hope you know you're the girl I brag about in my prayers and smile about in my quietest moments, Lizz. 🙏💜",
        "Are you a rare lavender butterfly? Because the second you fluttered into my life, everything turned softer and brighter. 🦋🌸",
        "You are 19, stunning, sharp, and somehow all mine. Still pinching myself since December 1st. 👑💘",
        "At my auntie's place staring at the clock like it owes me money—hurry up December 20th so I can hold my girl! ⏳🏡",
        "If loving you is a full-time commitment, I’m clocking in overtime every single day at 18 and never asking for a break. 💼❤️‍🔥",
        "I don’t need a telescope to find something out of this world—I just look at a picture of you smiling, Lizz. 🌟😍",
        "Your voice on a call can fix a whole rough day in less than ten seconds flat. That’s real magic right there. 📞💜",
        "Forget butterflies in my stomach—when you say my name, a whole royal purple galaxy lights up inside me. 🦋🌌",
        "You didn't just win my attention at the computer hub—you quietly walked off with my entire heart. 💻💞",
        "Whenever you doubt yourself for a split second, borrow my eyes and see the masterpiece I’m hopelessly in love with. 🎨👑",
        "My favorite genre of music is literally just you laughing at my jokes. Replay button broken forever. 🎶😂",
        "You’re the reason December 1, 2026 will always be circled in gold and royal purple in my memory. 🗓️💜",
        "Note to my favorite 19-year-old: you look illegally gorgeous even when you think you're just chilling. 📸🔥",
        "Distance is just space trying to test two people who already know they belong together—and spoiler alert, we’re winning. 🏆💘",
        "Every time I hear a love song now, your face automatically appears like the official music video. 🎵💜",
        "I love how soft your heart is and how strong your spirit is—falling for your soul first was effortless. 🤍✨",
        "Do you have a map? Because I keep getting completely lost in how much I adore you, Lizz. 🗺️😉",
        "One hug from you could reset my whole nervous system better than a full week of sleep. Can't wait to get home! 🫂💜",
        "Purple butterflies, late-night talks, and your sweet laugh—my three favorite things in the entire universe. 🦋🌙",
        "I’m 18 and already certain nobody will ever make me feel the way you do when you’re simply being yourself. 💖🔒",
        "If I could bottle the feeling I got when we made it official on December 1st, I’d wear it like cologne every day. ✨🥂",
        "Being yours isn't just a title—it’s the best chapter of my life so far, and we’re only on page one. 📖💜",
        "You deserve every soft morning, every loud laugh, every purple flower, and every ounce of devotion I have. 🌸👑",
        "Even when I’m miles away at my auntie’s place, nobody on earth sits closer to my heart than you do. 🏡💘",
        "Let’s be honest: the computer hub didn’t stand a chance once you and I started trading smiles. 💻🔥",
        "Your soul feels like home—warm, honest, vibrant, and worth protecting with everything I’ve got. 🕯️💜",
        "Are you royalty? Because the second you entered my life, everything else had to bow down to second place. 👑✨",
        "I love the little way your eyes light up when you’re excited—it’s genuinely my favorite sight on earth. 😍🌟",
        "Every single butterfly in this app is fluttering just to remind you how crazy I am about you, Lizz. 🦋💞",
        "You’re not just my girlfriend—you’re my best friend, my safe harbor, and my prettiest distraction. ⚓💜",
        "Count the stars tonight if you miss me—and remember I’m missing you at least a million times more. ✨🌌",
        "My arms feel weirdly empty away from you, like they forgot what they were built to hold until I’m back home. 🫂💭",
        "I hope you walk into every room today knowing you are loved louder than words could ever explain. 📣💖",
        "If flirting with you were a sport, I’d still be practicing new lines on you when we’re eighty. 😉💍",
        "You have the rarest kind of beauty: the kind that gets even brighter the deeper I get to know your heart. 💎💜",
        "From December 1st onward, every goal I chase has room for you cheering right beside me. 🏁✨",
        "Whenever life feels loud, text me—I’ll always be your quiet, royal-purple peace in the middle of the storm. ⛈️🌈",
        "I fell for your laugh, stayed for your kindness, and got completely hooked on your soul. 🎣💘",
        "You make waiting feel worth it, and coming home feel like the greatest prize in the world. 🏡🏆",
        "If you ever wonder how much space you take up in my head: rent-free, twenty-four hours a day, with a velvet throne. 👑💜",
        "Small talk at the computer hub was cute, but calling you my girl on December 1st? Legendary. 💻🗓️",
        "Your happiness is my soft spot—if something makes you smile, I’m already a fan of it. ☀️😊",
        "I’m counting down days, hours, and seconds—but honestly, I’d wait forever if the destination is always you. ⏳♾️",
        "Every sweet note in this jar is just a tiny receipt proving how thoroughly you’ve captured my heart. 💌💜",
        "You bring out the best version of me without ever asking me to be anyone else. Thank you for loving me, Lizz. 🤍✨",
        "Hold my hand when I’m back and don’t expect me to let go anytime soon—I’ve got catching up to do! 🤝🔥",
        "You’re the plot twist I didn’t know I was praying for—and the best thing to ever happen to my 2026. 🌟💞",
        "Somewhere between a casual hello and December 1st, you quietly became my favorite person alive. 💘📖",
        "Even a thousand notes aren’t enough to list every little reason my heart beats faster for you. 💓🦋",
        "My 19-year-old queen deserves to be spoiled with patience, loyalty, and endless affection—and I plan to deliver all three. 👑💍",
        "When I look at you, I don’t just see today—I see hundreds of adventures waiting for Rick & Lizz. 🌍💜",
        "If love had a favorite color, ours would definitely be royal purple with lavender butterfly sparkles. 🦋✨",
        "I miss the warmth of being near you, the rhythm of your laugh, and the peace of holding your hand. 🫂💭",
        "Never shrink yourself for anyone, baby—you were made to shine brightly and be loved boldly. ✨🔥",
        "You’re proof that the best things don’t rush; they start as a spark and bloom into something unforgettable. 🌹💜",
        "Just checking in from my auntie's place to remind you that you're still the prettiest girl in every timezone. 😘🌍",
        "One look from you still gives me the exact same butterflies I felt before we even made it official. 🦋💘",
        "You're the first thought in my morning and the last sweet prayer before I fall asleep. 🌙💜",
        "I love your mind, I adore your humor, and I cherish your heart—every single piece of you is a gift. 🎁💖",
        "At 18, I may not have everything figured out yet, but I’m 100% sure about loving you right, Lizz. 💯❤️‍🔥",
        "Thank you for trusting me with your soft side and sharing your brightest smiles with me. 🤍👑",
        "If I had a flower for every time I thought of you at my auntie’s place, we’d own a purple botanical garden. 🌸🏡",
        "You're my favorite distraction, my sweetest obsession, and my calmest home all at once. 💫💜",
        "Every countdown on this phone ends the same way: me grinning ear to ear right in front of you. 😍⏳",
        "No matter what kind of day you’re having, remember you’ve got an 18-year-old hypeman totally obsessed with you. 📣💘",
        "From computer hub small talk to building our own little universe—look how beautifully we grew. 💻🌌",
        "Your heart is pure gold wrapped in royal purple magic, and I’m honored to be the guy holding it. 💛💜",
        "Just wait until I’m back in your arms—I’m kissing your forehead until all the distance disappears. 😘🫂",
        "You deserve love that feels safe, thrilling, loyal, and steady—and that’s my promise to you, baby. 🤝💍",
        "Every butterfly wingbeat reminds me how delicate, vibrant, and precious what we have really is. 🦋✨",
        "You’re my favorite chapter, my favorite person, and my favorite forever-in-the-making, Lizz. 📖💜",
        "Whenever you miss me, tap this jar and know my heart is right there beating alongside yours. 💓🫙"
    )

    private val openers = listOf(
        "My gorgeous Lizz,",
        "Hey my 19-year-old queen,",
        "Just a quiet reminder for you, baby:",
        "From your favorite 18-year-old:",
        "Thinking of you right now—",
        "Sweetheart,",
        "Whenever you read this, remember:",
        "Even from my auntie's place,",
        "Since December 1st, I know this for sure:",
        "My lovely lavender butterfly,"
    )

    private val cores = listOf(
        "I fell for your soul long before anything else, and every single day with you proves how right that was",
        "those quick hellos at the computer hub quietly changed my entire world for the better",
        "you carry a warmth and beauty that makes royal purple look like it was invented just for you",
        "counting down the seconds until I'm back in your arms is literally the highlight of my day",
        "loving you feels as effortless as breathing and as exciting as our very first spark",
        "your laugh has this magic way of turning my heaviest thoughts into pure sunshine",
        "making things official on December 1, 2026 was the proudest, happiest moment of my year",
        "being miles away only makes me appreciate your voice, your patience, and your sweet heart even more",
        "nobody on this planet lights up a room—or my heart—the effortless way you do",
        "every little detail about you, from your smile to your kindness, keeps me completely captivated",
        "you make me want to show up stronger, love deeper, and cherish every second we get together",
        "seeing you happy is genuinely the greatest reward I could ever ask for"
    )

    private val closers = listOf(
        "—and I'm counting down every heartbeat until I hold you again. 💜",
        "—stay glowing, my stunning queen. 👑✨",
        "—you'll always be my favorite hello and hardest goodbye. 🦋💘",
        "—I'm hopelessly, endlessly yours, Lizz. 💍💜",
        "—can't wait for the longest hug the second I'm home. 🫂💞",
        "—never forget how deeply your boy adores you. ❤️‍🔥",
        "—here's to every smile, date, and memory still ahead of us. 🥂✨",
        "—sending you a forehead kiss across the miles right now. 😘🏡",
        "—my heart is locked in with yours, today and always. 🔒💜",
        "—you're my real-life miracle wrapped in royal purple magic. 🦋🌌"
    )

    fun generate1000LoveNotes(): List<LoveNoteEntity> {
        val uniqueTexts = LinkedHashSet<String>(1050)
        flagshipNotes.forEach { note ->
            uniqueTexts.add(note.trim())
        }

        // Compose unique natural romantic combinations until we have exactly 1,000 distinct messages
        outer@ for (cIdx in cores.indices) {
            for (oIdx in openers.indices) {
                for (clIdx in closers.indices) {
                    if (uniqueTexts.size >= 1000) break@outer
                    val composed = "${openers[oIdx]} ${cores[cIdx]} ${closers[clIdx]}"
                    uniqueTexts.add(composed)
                }
            }
        }

        // Safety fill if needed (deterministic variations with romantic prefixes)
        val extraPrefixes = listOf(
            "Little love spark:",
            "Midnight thought:",
            "Computer hub flashback:",
            "Butterfly wish:",
            "Countdown promise:",
            "Royal purple note:"
        )
        var pIdx = 0
        while (uniqueTexts.size < 1000) {
            val opener = openers[pIdx % openers.size]
            val core = cores[(pIdx / openers.size) % cores.size]
            val closer = closers[(pIdx / (openers.size * cores.size)) % closers.size]
            val prefix = extraPrefixes[pIdx % extraPrefixes.size]
            uniqueTexts.add("$prefix $opener $core $closer")
            pIdx++
        }

        return uniqueTexts.take(1000).mapIndexed { index, text ->
            val number = index + 1
            LoveNoteEntity(
                remoteId = "seed_note_%04d".format(number),
                noteNumber = number,
                text = text,
                hasBeenOpened = false,
                isFavorite = false,
                isDefault = true
            )
        }
    }

    val initialEnvelopes: List<EnvelopeEntity> = listOf(
        EnvelopeEntity(
            remoteId = "seed_env_1",
            title = "Open when you miss me",
            content = """From quick hellos and light small talk back at the computer hub, 💻✨
To realizing that simple spark had grown into real love,
Who knew those brief moments we saw each other here and there,
Would turn into a bond so deep that nothing can compare? 🔥💜

Right now I’m at my auntie’s place, a little far from you,
And knowing how you want me home makes me miss you too. 🏡💭
The distance tests our patience, baby, I won’t even lie,
I’m counting down the days until I’m right back by your side. ⏳💘

When good days have you glowing with that smile I love to see, ☀️😍
I’ll hype you up and celebrate every single victory.
And when the bad days hit you hard and weigh upon your mind, 🌧️🤍
My arms will be your safe place, leaving all your stress behind. 🫂✨

Making us official was the sweetest thrill I’ve seen, 🌹👑
And loving you is effortless, my stunning nineteen-year-old queen.
Whether near or far apart, through sunshine or the rain, ⛈️🌈
I’m hopelessly in love with you, Lizz—now and always the same. 💍❤️‍🔥""",
            unlockAtMillis = null,
            isDefault = true
        ),
        EnvelopeEntity(
            remoteId = "seed_env_2",
            title = "Open when you want to feel how much I love you",
            content = """Before a single touch, before the late-night calls, 📞✨
Before I ever learned the way your laughter falls,
My heart had already chosen you right from the start,
A quiet spark that turned into a wildfire in my heart. 🔥💜

At eighteen, I took the boldest leap I’ve ever known,
And at nineteen, you opened up your heart for me alone. 🌹💫
From quick hellos at the computer hub to calling you mine,
Since the first of December, you’ve made my whole world shine. 🗓️💖

You had me smiling to myself, lost in thoughts of you,
Every glance, every word, every dream coming true. 😍✨
My queen, my miracle, the one I’m proud to claim,
Nothing in my life will ever feel the same. 👑❤️‍🔥

I fell for your soul before your lips or skin,
And every single day with you feels like a win. 🥂💘
No matter the distance or what stands in our way,
I’m hopelessly in love with you, today and every day. 💍♾️""",
            unlockAtMillis = null,
            isDefault = true
        ),
        EnvelopeEntity(
            remoteId = "seed_env_3",
            title = "Open when you're having a bad day",
            content = "Take a deep breath, baby. Even while I'm away at my auntie's place, you never have to carry heavy days on your own. Remember how strong you are, remember how proud I am to call you mine, and know I'm always in your corner cheering you on. Text or call me whenever you need me—I've always got your back, Lizz. 💜🫂",
            unlockAtMillis = null,
            isDefault = true
        ),
        EnvelopeEntity(
            remoteId = "seed_env_4",
            title = "Open on January 1, 2027 (1 Month)",
            content = """Happy 1 Month Anniversary, my gorgeous Lizz! 🥂✨

Thirty-one days since December 1st—our very first chapter together, and every single day with you has felt like the richest blessing of my life. From those quick hellos at the computer hub to counting down the days until I was back home in your arms, we proved right from the start that distance doesn't stand a chance against us.

Thank you for choosing us, for trusting me with your heart, and for being my 19-year-old queen. Here's to month one—and to every month, every season, and every dream still waiting for us.

Forever yours,
Rick 💍💜""",
            unlockAtMillis = oneMonthAnniversaryMillis(),
            isDefault = true
        ),
        EnvelopeEntity(
            remoteId = "seed_env_5",
            title = "Open when you can't sleep at night",
            content = """Close your eyes for a second and imagine my arm draped softly around you, pulling you close against my chest while the room goes quiet. 🌙💜

Whenever the night feels too loud or your thoughts won't slow down, remember that somewhere under the same sky, I'm thinking about you before I drift off too. Breathe in slow, let the day go, and let my love keep you warm until morning—and until I'm right there beside you for real. Sleep well, my sweet queen. ✨🫂""",
            unlockAtMillis = null,
            isDefault = true
        ),
        EnvelopeEntity(
            remoteId = "seed_env_6",
            title = "Open when you need a smile or a laugh",
            content = """Official Boyfriend Bulletin for Lizz: 🚨💜

1. Remember how casual we tried to act during those quick hellos at the computer hub? Yeah, I wasn't fooling anybody—my heart was doing backflips every time you walked past. 💻😂
2. You are 19 and effortlessly gorgeous, which makes me—at 18—officially the luckiest guy walking around pretending to stay cool whenever you smile at me. 👑😉
3. Whenever I get back from my auntie's place, you owe me at least three dramatic hugs and one kiss for every day you had to wait. That's the law! 😘✨""",
            unlockAtMillis = null,
            isDefault = true
        ),
        EnvelopeEntity(
            remoteId = "seed_env_7",
            title = "Open when you're proud of yourself",
            content = """YES, BABY!! Look at my 19-year-old queen shining again! 🎉👑

I don't even have to know what you just accomplished to tell you how wildly proud I am of you. You put your heart into what matters, you stay resilient even when things get tough, and you deserve every single win coming your way. Celebrate loud today—and save a victory hug for me when I'm back in your arms! 💜🥂""",
            unlockAtMillis = null,
            isDefault = true
        ),
        EnvelopeEntity(
            remoteId = "seed_env_8",
            title = "Open the night before I come home",
            content = """WE MADE IT, BABY!! ⏳🔥

One more sleep and I'm finally leaving my auntie's place and heading straight back to you! No more staring at a countdown screen—tomorrow I get to hear your laugh in person, hold your hands, and pull you into my arms where you belong.

Get some beauty sleep tonight, my gorgeous Lizz. Tomorrow starts with the biggest hug of December. I can't wait to see your face. 💜🫂💍""",
            unlockAtMillis = null,
            isDefault = true
        )
    )

    fun seedMilestoneDateMillis(remoteId: String): Long? = when (remoteId) {
        "seed_milestone_1" -> relationshipStartMillis() - 86_400_000L
        "seed_milestone_2" -> relationshipStartMillis()
        else -> null
    }

    val initialMilestones: List<StoryMilestoneEntity> = listOf(
        StoryMilestoneEntity(
            remoteId = "seed_milestone_1",
            title = "Where the Spark Started",
            dateLabel = "The Computer Hub",
            storyNote = "Light small talk and quick hellos at the computer hub, where you first felt that spark.",
            category = "First Spark",
            addedBy = "Rick",
            imageUri = null,
            isDefault = true,
            milestoneDateMillis = relationshipStartMillis() - 86_400_000L,
            createdAt = relationshipStartMillis() - 86_400_000L,
            updatedAt = relationshipStartMillis() - 86_400_000L
        ),
        StoryMilestoneEntity(
            remoteId = "seed_milestone_2",
            title = "December 1, 2026 — Official",
            dateLabel = "December 1, 2026",
            storyNote = "The boldest decision of the year—making things official with you and starting our chapter together.",
            category = "Major Milestone",
            addedBy = "Rick",
            imageUri = null,
            isDefault = true,
            milestoneDateMillis = relationshipStartMillis(),
            createdAt = relationshipStartMillis(),
            updatedAt = relationshipStartMillis()
        )
    )

    val initialTruthOrDarePrompts: List<TruthOrDarePromptEntity> = listOf(
        TruthOrDarePromptEntity(
            remoteId = "seed_tod_truth_01",
            type = "truth",
            prompt = "When was the exact moment you realized you were catching real feelings for me?",
            addedBy = "Us",
            isDefault = true,
            createdAt = relationshipStartMillis() + 1_000L,
            updatedAt = relationshipStartMillis() + 1_000L
        ),
        TruthOrDarePromptEntity(
            remoteId = "seed_tod_truth_02",
            type = "truth",
            prompt = "What is your absolute favorite thing about our late-night calls or texts?",
            addedBy = "Us",
            isDefault = true,
            createdAt = relationshipStartMillis() + 2_000L,
            updatedAt = relationshipStartMillis() + 2_000L
        ),
        TruthOrDarePromptEntity(
            remoteId = "seed_tod_truth_03",
            type = "truth",
            prompt = "What first impression of me at the computer hub made you secretly smile?",
            addedBy = "Us",
            isDefault = true,
            createdAt = relationshipStartMillis() + 3_000L,
            updatedAt = relationshipStartMillis() + 3_000L
        ),
        TruthOrDarePromptEntity(
            remoteId = "seed_tod_truth_04",
            type = "truth",
            prompt = "What is one dream date you really want us to go on next time we're together?",
            addedBy = "Us",
            isDefault = true,
            createdAt = relationshipStartMillis() + 4_000L,
            updatedAt = relationshipStartMillis() + 4_000L
        ),
        TruthOrDarePromptEntity(
            remoteId = "seed_tod_truth_05",
            type = "truth",
            prompt = "Which compliment from me has stayed in your head the longest?",
            addedBy = "Us",
            isDefault = true,
            createdAt = relationshipStartMillis() + 5_000L,
            updatedAt = relationshipStartMillis() + 5_000L
        ),
        TruthOrDarePromptEntity(
            remoteId = "seed_tod_truth_06",
            type = "truth",
            prompt = "What tiny habit of mine do you find unexpectedly adorable?",
            addedBy = "Us",
            isDefault = true,
            createdAt = relationshipStartMillis() + 6_000L,
            updatedAt = relationshipStartMillis() + 6_000L
        ),
        TruthOrDarePromptEntity(
            remoteId = "seed_tod_truth_07",
            type = "truth",
            prompt = "If we could teleport anywhere together for just two hours tonight, where are we going?",
            addedBy = "Us",
            isDefault = true,
            createdAt = relationshipStartMillis() + 7_000L,
            updatedAt = relationshipStartMillis() + 7_000L
        ),
        TruthOrDarePromptEntity(
            remoteId = "seed_tod_truth_08",
            type = "truth",
            prompt = "What song instantly reminds you of us right now?",
            addedBy = "Us",
            isDefault = true,
            createdAt = relationshipStartMillis() + 8_000L,
            updatedAt = relationshipStartMillis() + 8_000L
        ),
        TruthOrDarePromptEntity(
            remoteId = "seed_tod_truth_09",
            type = "truth",
            prompt = "What is one thing you were shy to tell me back on December 1st?",
            addedBy = "Us",
            isDefault = true,
            createdAt = relationshipStartMillis() + 9_000L,
            updatedAt = relationshipStartMillis() + 9_000L
        ),
        TruthOrDarePromptEntity(
            remoteId = "seed_tod_truth_10",
            type = "truth",
            prompt = "What part of our future together makes you the most excited?",
            addedBy = "Us",
            isDefault = true,
            createdAt = relationshipStartMillis() + 10_000L,
            updatedAt = relationshipStartMillis() + 10_000L
        ),
        TruthOrDarePromptEntity(
            remoteId = "seed_tod_dare_01",
            type = "dare",
            prompt = "Send a 10-second voice note in Private Chat saying three things you adore about your partner.",
            addedBy = "Us",
            isDefault = true,
            createdAt = relationshipStartMillis() + 11_000L,
            updatedAt = relationshipStartMillis() + 11_000L
        ),
        TruthOrDarePromptEntity(
            remoteId = "seed_tod_dare_02",
            type = "dare",
            prompt = "Snap and send a cute selfie right now with your biggest smile in Private Chat.",
            addedBy = "Us",
            isDefault = true,
            createdAt = relationshipStartMillis() + 12_000L,
            updatedAt = relationshipStartMillis() + 12_000L
        ),
        TruthOrDarePromptEntity(
            remoteId = "seed_tod_dare_03",
            type = "dare",
            prompt = "Write a quick 4-line poem about Rick & Lizz and send it in chat!",
            addedBy = "Us",
            isDefault = true,
            createdAt = relationshipStartMillis() + 13_000L,
            updatedAt = relationshipStartMillis() + 13_000L
        ),
        TruthOrDarePromptEntity(
            remoteId = "seed_tod_dare_04",
            type = "dare",
            prompt = "Record yourself singing two lines of our favorite love song right now.",
            addedBy = "Us",
            isDefault = true,
            createdAt = relationshipStartMillis() + 14_000L,
            updatedAt = relationshipStartMillis() + 14_000L
        ),
        TruthOrDarePromptEntity(
            remoteId = "seed_tod_dare_05",
            type = "dare",
            prompt = "Call your partner for 30 seconds just to tell them how crazy you are about them.",
            addedBy = "Us",
            isDefault = true,
            createdAt = relationshipStartMillis() + 15_000L,
            updatedAt = relationshipStartMillis() + 15_000L
        ),
        TruthOrDarePromptEntity(
            remoteId = "seed_tod_dare_06",
            type = "dare",
            prompt = "Write a brand new Love Jar note for your partner to discover later tonight.",
            addedBy = "Us",
            isDefault = true,
            createdAt = relationshipStartMillis() + 16_000L,
            updatedAt = relationshipStartMillis() + 16_000L
        ),
        TruthOrDarePromptEntity(
            remoteId = "seed_tod_dare_07",
            type = "dare",
            prompt = "Give your partner a royal nickname they have to keep for the rest of today!",
            addedBy = "Us",
            isDefault = true,
            createdAt = relationshipStartMillis() + 17_000L,
            updatedAt = relationshipStartMillis() + 17_000L
        ),
        TruthOrDarePromptEntity(
            remoteId = "seed_tod_dare_08",
            type = "dare",
            prompt = "Describe our next reunion hug using only emojis and one dramatic sentence in chat.",
            addedBy = "Us",
            isDefault = true,
            createdAt = relationshipStartMillis() + 18_000L,
            updatedAt = relationshipStartMillis() + 18_000L
        ),
        TruthOrDarePromptEntity(
            remoteId = "seed_tod_dare_09",
            type = "dare",
            prompt = "Create a secret promise inside a new Open When envelope for next week.",
            addedBy = "Us",
            isDefault = true,
            createdAt = relationshipStartMillis() + 19_000L,
            updatedAt = relationshipStartMillis() + 19_000L
        ),
        TruthOrDarePromptEntity(
            remoteId = "seed_tod_dare_10",
            type = "dare",
            prompt = "Start a quick video call and blow a royal purple kiss straight to the camera!",
            addedBy = "Us",
            isDefault = true,
            createdAt = relationshipStartMillis() + 20_000L,
            updatedAt = relationshipStartMillis() + 20_000L
        )
    )
}
