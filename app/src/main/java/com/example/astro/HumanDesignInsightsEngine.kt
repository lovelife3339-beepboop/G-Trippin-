package com.example.astro

enum class HouseSystem(
    val displayName: String,
    val badgeLabel: String,
    val description: String
) {
    PLACIDUS(
        displayName = "Placidus",
        badgeLabel = "Placidus (Time-Based)",
        description = "Sizes the 12 'Houses' (areas of your life like home, love, and work) based on your exact birth time and city—great for day-to-day nuance."
    ),
    WHOLE_SIGN(
        displayName = "Whole Sign",
        badgeLabel = "Whole Sign",
        description = "Clean, classic layout where each zodiac sign gets one full, equal life chapter starting with your Rising sign as House 1—super easy to read at a glance."
    );

    companion object {
        fun fromStoredName(raw: String?): HouseSystem {
            return entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: PLACIDUS
        }
    }
}

data class EnergyTypeAuthorityBreakdown(
    val energyType: String,
    val authority: String,
    val strategySummary: String,
    val auraMechanics: String,
    val signatureState: String,
    val notSelfWarning: String,
    val authorityMechanics: String,
    val yesSignal: String,
    val noSignal: String,
    val typeAuthoritySynergy: String
)

data class BigThreeProfileIntersection(
    val profileCode: String,
    val profileTitle: String,
    val sunIntersection: String,
    val moonIntersection: String,
    val risingIntersection: String,
    val elementHarmonyNote: String,
    val houseSystemNote: String
)

data class OpenCenterPlaybookItem(
    val centerName: String,
    val absorptionTrigger: String,
    val fatigueWarningSign: String,
    val practicalResetHabit: String,
    val travelBoundaryTip: String
)

data class FullHumanDesignGuidance(
    val definedCenters: List<String>,
    val openCenters: List<String>,
    val typeAuthority: EnergyTypeAuthorityBreakdown,
    val bigThreeIntersection: BigThreeProfileIntersection,
    val openCenterPlaybook: List<OpenCenterPlaybookItem>,
    val environmentDecompressionProtocol: String
)

object HumanDesignInsightsEngine {

    val allNineCenters = listOf(
        "Head",
        "Ajna",
        "Throat",
        "G-Center (Identity)",
        "Heart / Ego",
        "Sacral",
        "Solar Plexus (Emotional)",
        "Spleen",
        "Root"
    )

    fun resolveCentersForTypeAndAuthority(
        energyType: String,
        authority: String
    ): Pair<List<String>, List<String>> {
        val t = energyType.lowercase()
        val a = authority.lowercase()

        if (t.contains("reflector")) {
            return emptyList<String>() to allNineCenters
        }

        val defined = linkedSetOf<String>()
        when {
            t.contains("manifesting generator") -> {
                defined.add("Sacral")
                defined.add("Throat")
                defined.add("G-Center (Identity)")
            }
            t.contains("generator") -> {
                defined.add("Sacral")
                defined.add("Root")
                defined.add("Spleen")
            }
            t.contains("projector") -> {
                defined.add("Ajna")
                defined.add("Throat")
                defined.add("G-Center (Identity)")
            }
            t.contains("manifestor") -> {
                defined.add("Throat")
                defined.add("Heart / Ego")
                defined.add("Root")
            }
            else -> {
                defined.add("Sacral")
                defined.add("Root")
            }
        }

        when {
            a.contains("emotional") || a.contains("solar plexus") -> {
                defined.add("Solar Plexus (Emotional)")
            }
            a.contains("sacral") -> {
                if (!t.contains("projector") && !t.contains("manifestor")) {
                    defined.add("Sacral")
                } else {
                    defined.add("Spleen")
                }
            }
            a.contains("splenic") -> {
                defined.add("Spleen")
                defined.remove("Solar Plexus (Emotional)")
            }
            a.contains("ego") || a.contains("heart") -> {
                defined.add("Heart / Ego")
                defined.remove("Solar Plexus (Emotional)")
            }
            a.contains("self") -> {
                defined.add("G-Center (Identity)")
                defined.add("Throat")
                defined.remove("Solar Plexus (Emotional)")
            }
            a.contains("mental") || a.contains("sounding") -> {
                defined.add("Head")
                defined.add("Ajna")
                defined.remove("Solar Plexus (Emotional)")
            }
        }

        val definedList = allNineCenters.filter { it in defined }
        val openList = allNineCenters.filter { it !in defined }
        return definedList to openList
    }

    fun buildFullGuidance(
        energyType: String,
        authority: String,
        profile: String,
        environment: String,
        chart: CalculatedBirthChart
    ): FullHumanDesignGuidance {
        val (defined, open) = resolveCentersForTypeAndAuthority(energyType, authority)
        val typeBreakdown = buildTypeAndAuthorityBreakdown(energyType, authority)
        val intersection = buildBigThreeIntersection(
            chart = chart,
            energyType = energyType,
            profile = profile
        )
        val playbook = open.map { buildPlaybookForOpenCenter(it, environment) }
        val resetProtocol = buildEnvironmentDecompression(environment, open)

        return FullHumanDesignGuidance(
            definedCenters = defined,
            openCenters = open,
            typeAuthority = typeBreakdown,
            bigThreeIntersection = intersection,
            openCenterPlaybook = playbook,
            environmentDecompressionProtocol = resetProtocol
        )
    }

    fun buildTypeAndAuthorityBreakdown(
        energyType: String,
        authority: String
    ): EnergyTypeAuthorityBreakdown {
        val t = energyType.lowercase()
        val a = authority.lowercase()

        val (strategy, aura, sig, notSelf) = when {
            t.contains("manifesting generator") -> listOf(
                "Wait for something to genuinely catch your eye, check if your gut lights up, and give people a quick heads-up before you switch gears or change plans.",
                "Fast, warm, multi-tasking energy—people feel your momentum and enthusiasm the second you walk into a room.",
                "Satisfied & Free — loving variety, moving quickly, and skipping steps that don't actually matter.",
                "Frustrated & Snappy — feeling boxed into slow step-by-step routines or micromanaged."
            )
            t.contains("generator") -> listOf(
                "Let options come to you first—say yes to plans, jobs, and trips that genuinely excite your gut instead of forcing things out of habit.",
                "Warm, welcoming, and magnetic—opportunities and friendly people naturally gravitate toward you.",
                "Satisfied — ending the day pleasantly tired from things you actually cared about doing.",
                "Frustrated & Stuck — dragging yourself through obligations you only said yes to out of guilt."
            )
            t.contains("projector") -> listOf(
                "Wait for Recognition & an Invitation before big career, city, or relationship leaps—save your best advice for people who actually ask for it.",
                "Focused and observant—you read one person or room really deeply, which is why loud, non-stop crowds wipe out your battery fast.",
                "Successful & Seen — being valued for your smart insights and clear perspective without having to grind 24/7.",
                "Bitter & Burned Out — trying to match everyone else's nonstop hustle or giving tips to people who weren't ready to listen."
            )
            t.contains("manifestor") -> listOf(
                "Give people a quick heads-up before making big moves—a 10-second 'Hey, I'm doing X!' prevents pushback and keeps your lane clear.",
                "Independent starter energy—you're built to spark new ideas on your own terms without waiting around for permission.",
                "Peaceful — moving through projects and travel freely at your own pace with zero permission drama.",
                "Angry & Boxed In — feeling frustrated when people try to fence you in or demand constant check-ins."
            )
            else -> listOf(
                "Take about a month (one full 28-day Moon cycle) for major life moves so you can feel out a city, job, or choice from every angle.",
                "A gentle mirror—you naturally pick up and reflect the mood, warmth, or tension of whatever space you walk into.",
                "Surprised & Delighted — stumbling onto genuinely warm places and people that light you right up.",
                "Disappointed — lingering in dull routines or stressful rooms that drain your spark."
            )
        }

        val (authTitle, authMech, yesSig, noSig) = when {
            a.contains("emotional") || a.contains("solar plexus") -> listOf(
                "Emotional Wave (Sleep On Big Choices)",
                "Your clearest answers unfold over time, not in the heat of the moment. Sleep on plane tickets, leases, and big promises at least 24 hours until both your highs and lows settle.",
                "A calm, grounded 'yeah, this still feels good even on a normal Tuesday afternoon.'",
                "Pushy urgency, excitement that crashes the next morning, or tight dread once the hype cools down."
            )
            a.contains("sacral") -> listOf(
                "Instant Gut Reaction",
                "Your stomach knows yes or no faster than your overthinking brain can make a pros-and-cons list. Notice your instant belly reaction ('uh-huh!' vs 'nope') to yes-or-no questions.",
                "Leaning forward with an instant spark or a spontaneous 'uh-huh / yes!' before your brain chimes in.",
                "A heavy sigh, flat feeling, or having to talk yourself into why something 'makes sense on paper.'"
            )
            a.contains("splenic") -> listOf(
                "First-Second Body Instinct",
                "Your survival instinct whispers once right in the present moment—soft, clean, and quiet. It gives you an instant safety/timing nudge and doesn't repeat itself loudly.",
                "A calm, crisp inner click ('this street, this person, right now feels clean and safe').",
                "A sudden chill, tight throat, or weird stomach drop in the very first second."
            )
            a.contains("ego") || a.contains("heart") -> listOf(
                "Heart & Willpower Check",
                "You thrive only when your heart genuinely wants what's on the table. Ask yourself plainly: 'Do I actually want this, and do I have the energy to back it up?'",
                "Your chest opens up with proud excitement—'Yes, I truly want this for myself.'",
                "Guilt-driven favors, unfair bargains, or agreeing just to avoid disappointing someone."
            )
            a.contains("self") -> listOf(
                "Talk-It-Out Check",
                "Talk big choices out loud with a trusted friend who won't interrupt—listen to the excitement or hesitation in your own voice instead of relying on their advice.",
                "Your voice sounds bright, clear, and energized when you say the option out loud.",
                "Your voice sounds flat, hesitant, or rehearsed when explaining why you'd pick it."
            )
            a.contains("lunar") -> listOf(
                "28-Day Moon Cycle Check",
                "Give major choices a full ~4 weeks so you can notice how a city or plan feels across different moods and days of the month before locking it in.",
                "Steady excitement and comfort that keeps returning over a few weeks of reflection.",
                "Pressure to decide on the spot during one stressful afternoon."
            )
            else -> listOf(
                "Room & Sounding-Board Check",
                "Your clarity mirrors the physical room you're in and the people you bounce ideas off of—switch cafes or talk it out aloud to feel what clicks.",
                "Clear-headed ease and open breathing inside an uplifting, comfortable space.",
                "Brain fog or looping thoughts inside sterile, loud, or tense rooms."
            )
        }

        val synergy = buildTypeAuthoritySynergy(energyType, authority, authTitle)

        return EnergyTypeAuthorityBreakdown(
            energyType = energyType,
            authority = authority,
            strategySummary = strategy,
            auraMechanics = aura,
            signatureState = sig,
            notSelfWarning = notSelf,
            authorityMechanics = authMech,
            yesSignal = yesSig,
            noSignal = noSig,
            typeAuthoritySynergy = synergy
        )
    }

    private fun buildTypeAuthoritySynergy(type: String, authority: String, authTitle: String): String {
        val t = type.lowercase()
        val a = authority.lowercase()
        return when {
            (t.contains("generator") && a.contains("emotional")) ->
                "How They Team Up: Your $type gut sparks fast, BUT your $authTitle needs a night or two before paying deposits. Use your gut excitement to shortlist options, then sleep on them until calm clarity shows up."
            (t.contains("generator") && a.contains("sacral")) ->
                "How They Team Up: Super straightforward setup! Your $type energy naturally draws opportunities to you, and your gut immediately green-lights or vetoes them in real time. Trust your first physical reaction."
            (t.contains("projector") && a.contains("splenic")) ->
                "How They Team Up: You have a razor-sharp radar. Your first 3-second gut/body read on a person, job, or neighborhood is almost always right—just wait to be asked before sharing what you notice."
            (t.contains("projector") && a.contains("emotional")) ->
                "How They Team Up: Even when a glowing invitation lands in your lap, don't commit on the spot. Wait 24–48 hours through your mood wave so you only accept things that fit your actual energy budget."
            (t.contains("manifestor") && (a.contains("ego") || a.contains("splenic"))) ->
                "How They Team Up: Quick starter energy! When inspiration hits with a clean instinct or strong desire, launch quickly and send a casual 'FYI I'm doing X' text so people stay on your side."
            (t.contains("manifestor") && a.contains("emotional")) ->
                "How They Team Up: Big ideas surge in waves—wait out the initial rush of excitement, give key people a calm heads-up once you're sure, and go make it happen."
            t.contains("reflector") ->
                "How They Team Up: Because all 9 centers are in sponge mode, treat places and social circles like outfits you're trying on. Protect quiet sleep alone and pick scenic spots that genuinely delight you."
            else ->
                "How They Team Up: Pair your $type daily pace with $authTitle decision timing—honor your own natural rhythm instead of forcing someone else's routine."
        }
    }

    fun buildBigThreeIntersection(
        chart: CalculatedBirthChart,
        energyType: String,
        profile: String
    ): BigThreeProfileIntersection {
        val sun = chart.placements.firstOrNull { it.planet == PlanetType.SUN }
        val moon = chart.placements.firstOrNull { it.planet == PlanetType.MOON }
        val sunSign = sun?.sign ?: ZodiacSign.GEMINI
        val moonSign = moon?.sign ?: ZodiacSign.LIBRA
        val risingSign = chart.risingSign
        val sunHouse = sun?.house ?: 1
        val moonHouse = moon?.house ?: 4

        val cleanProfile = profile.trim().ifBlank { "2/4" }
        val parts = cleanProfile.split("/")
        val consciousLine = parts.getOrNull(0)?.toIntOrNull() ?: 2
        val designLine = parts.getOrNull(1)?.toIntOrNull() ?: 4

        val profileTitle = when (cleanProfile) {
            "1/3" -> "1/3 Curious Researcher & Hands-On Tester"
            "1/4" -> "1/4 Deep Learner & Warm People Connector"
            "2/4" -> "2/4 Natural Talent & Friendly Networker"
            "2/5" -> "2/5 Quietly Gifted & Practical Problem-Solver"
            "3/5" -> "3/5 Learn-by-Doing Explorer & Street-Smart Fixer"
            "3/6" -> "3/6 Bold Experimenter Growing Into Wise Mentor"
            "4/6" -> "4/6 Trusted Connector & Big-Picture Role Model"
            "5/1" -> "5/1 Dependable Problem-Solver Backed by Homework"
            "5/2" -> "5/2 Sought-After Solver Who Needs Solo Recharge"
            "6/2" -> "6/2 Chill Role Model Who Thrives With Quiet Space"
            "6/3" -> "6/3 Forever-Curious Sage & Life Adventurer"
            else -> "$cleanProfile Personality Style"
        }

        val sunLineMeaning = lineConsciousFlavor(consciousLine)
        val moonLineMeaning = lineUnconsciousFlavor(designLine)

        val sunIntersection =
            "${sunSign.displayName} Sun (${sunSign.element}) + Line $consciousLine ($sunLineMeaning): " +
                "This is how you consciously operate—${sunElementBridge(sunSign.element, consciousLine)} " +
                "Because your Sun sits in House $sunHouse (${chart.houseSystem.displayName}), this shines brightest in ${houseThemeHint(sunHouse)}."

        val moonIntersection =
            "${moonSign.displayName} Moon (${moonSign.element}) + Line $designLine (What People Notice): " +
                "Behind the scenes, your autopilot runs on a rhythm that $moonLineMeaning, while your ${moonSign.displayName} Moon needs ${moonElementNeed(moonSign.element)}. " +
                "With your Moon in House $moonHouse (${chart.houseSystem.displayName}), emotional comfort comes through ${houseThemeHint(moonHouse)}."

        val risingIntersection =
            "${risingSign.displayName} Rising + $energyType Vibe: " +
                "Before you even say hello, people read your ${risingSign.displayName} (${risingSign.element}) style as ${risingElementFlavor(risingSign.element)}. " +
                "That first impression acts as the front door into your $energyType energy and $cleanProfile personality."

        val sameElementCount = listOf(sunSign.element, moonSign.element, risingSign.element)
            .groupingBy { it }
            .eachCount()
        val dominantElement = sameElementCount.maxByOrNull { it.value }?.key ?: sunSign.element
        val elementHarmonyNote = when (dominantElement) {
            "Fire" -> "Lots of Fire in your Big 3 means fast passion and big enthusiasm—balance your $cleanProfile style with built-in chill time so you don't burn out."
            "Earth" -> "Strong Earth energy keeps your $cleanProfile style grounded—good food, scenic walks, and cozy physical comfort keep your instincts sharp."
            "Air" -> "Bright Air energy means your $cleanProfile mind connects ideas super fast—jot thoughts in Notes or voice memos before trying to fix everyone else's mood."
            else -> "Deep Water sensitivity makes your $cleanProfile radar extra tuned in—guard solo time near water or quiet sleep, especially while traveling."
        }

        val otherSystem = if (chart.houseSystem == HouseSystem.PLACIDUS) HouseSystem.WHOLE_SIGN else HouseSystem.PLACIDUS
        val otherChart = BirthChartCalculator.calculateChart(
            birthDate = chart.birthDate,
            birthTime = chart.birthTime,
            birthCity = chart.birthCity,
            houseSystem = otherSystem
        )
        val otherSunHouse = otherChart.placements.first { it.planet == PlanetType.SUN }.house
        val otherMoonHouse = otherChart.placements.first { it.planet == PlanetType.MOON }.house
        val houseShiftText = if (otherSunHouse != sunHouse || otherMoonHouse != moonHouse) {
            "Placidus puts your Sun in House $sunHouse and Moon in House $moonHouse, while Whole Sign shifts them to Sun House ${if (chart.houseSystem == HouseSystem.PLACIDUS) otherSunHouse else sunHouse} and Moon House ${if (chart.houseSystem == HouseSystem.PLACIDUS) otherMoonHouse else moonHouse}—switching above changes which life chapters light up!"
        } else {
            "Your Sun (House $sunHouse) and Moon (House $moonHouse) stay in the exact same life chapters under both Placidus and Whole Sign—double confirmation of those themes!"
        }

        return BigThreeProfileIntersection(
            profileCode = cleanProfile,
            profileTitle = profileTitle,
            sunIntersection = sunIntersection,
            moonIntersection = moonIntersection,
            risingIntersection = risingIntersection,
            elementHarmonyNote = elementHarmonyNote,
            houseSystemNote = houseShiftText
        )
    }

    private fun lineConsciousFlavor(line: Int): String = when (line) {
        1 -> "Loves Knowing the Facts"
        2 -> "Natural Solo Talent"
        3 -> "Learns by Trying Things"
        4 -> "Thrives Through Real Friends"
        5 -> "Natural Problem-Solver"
        else -> "Big-Picture Role Model"
    }

    private fun lineUnconsciousFlavor(line: Int): String = when (line) {
        1 -> "feels safest with solid research and preparation"
        2 -> "needs unscheduled solo downtime so natural gifts bloom effortlessly"
        3 -> "learns best through hands-on trial, error, and zero shame in pivoting"
        4 -> "feels most energized inside a warm, trusted circle of friends"
        5 -> "naturally gets leaned on by people as the dependable fixer"
        else -> "likes stepping back to watch the long-term pattern before jumping in"
    }

    private fun sunElementBridge(element: String, line: Int): String = when (element) {
        "Fire" -> "your warm optimism shines out through Line $line curiosity and bold action."
        "Earth" -> "you build practical, lasting results whenever people respect your Line $line pacing."
        "Air" -> "your quick ideas and humor travel fastest through Line $line conversations and creative sharing."
        else -> "your emotional depth makes your Line $line intuition remarkably spot-on."
    }

    private fun moonElementNeed(element: String): String = when (element) {
        "Fire" -> "spontaneous fun, sunshine, and moving your body"
        "Earth" -> "cozy sheets, unhurried meals, calm routines, and real comfort"
        "Air" -> "fresh air, great conversation, and mental breathing room"
        else -> "quiet privacy, water, music, and a drama-free space to unwind"
    }

    private fun risingElementFlavor(element: String): String = when (element) {
        "Fire" -> "warm, upbeat, and ready to dive right in"
        "Earth" -> "composed, put-together, and grounded"
        "Air" -> "friendly, curious, and easy to talk to"
        else -> "gentle, perceptive, and quietly magnetic"
    }

    private fun houseThemeHint(house: Int): String = when (house) {
        1 -> "personal style, confidence & fresh starts"
        2 -> "money, everyday comforts & self-worth"
        3 -> "local cafes, writing & short weekend trips"
        4 -> "home sanctuary, family roots & cozy downtime"
        5 -> "romance, hobbies, joy & playful creativity"
        6 -> "daily health habits, work routines & craft"
        7 -> "close relationships, dating & travel partners"
        8 -> "deep trust, shared money & major life resets"
        9 -> "big travel, learning & big-picture beliefs"
        10 -> "career goals, public reputation & leadership"
        11 -> "friend groups, community & future dreams"
        else -> "quiet rest, intuition & behind-the-scenes recharging"
    }

    private fun buildPlaybookForOpenCenter(
        centerName: String,
        environment: String
    ): OpenCenterPlaybookItem {
        return when {
            centerName.contains("Head") -> OpenCenterPlaybookItem(
                centerName = "Open Head (Soaking Up Other People's Stress)",
                absorptionTrigger = "You easily pick up everyone else's worries, unfinished to-dos, and random questions—turning them into noisy mental clutter.",
                fatigueWarningSign = "Spinning on a dozen stressful thoughts before noon about problems that aren't even yours.",
                practicalResetHabit = "Write thoughts down on paper and ask: 'Wait—is this actually mine to solve today?' Step outside and look at something far away for 2 minutes.",
                travelBoundaryTip = "Skip noisy open coworking tables when planning trips; grab a quiet sunlit table in $environment spots."
            )
            centerName.contains("Ajna") -> OpenCenterPlaybookItem(
                centerName = "Open Ajna (Feeling Pressured to Have All the Answers)",
                absorptionTrigger = "You wear yourself out pretending to have locked-in, fixed opinions just to match strong thinkers around you.",
                fatigueWarningSign = "Feeling stubborn, mentally tight, or wiped out after long debates.",
                practicalResetHabit = "Give yourself permission to say 'I see a few good sides here—I'll think on it.' Staying open-minded is actually your strength.",
                travelBoundaryTip = "Keep trip schedules loose and flexible instead of over-planning every single hour."
            )
            centerName.contains("Throat") -> OpenCenterPlaybookItem(
                centerName = "Open Throat (Pressure to Fill Awkward Silences)",
                absorptionTrigger = "Feeling pressured to talk fast, keep every lull going, or speak up before anyone actually asks.",
                fatigueWarningSign = "Tight jaw or tired voice after group dinners, or wishing you hadn't overshared.",
                practicalResetHabit = "Take one calm breath before answering; sip water or tea and let others finish first—your words land way better when people actually ask.",
                travelBoundaryTip = "Protect an hour of quiet morning coffee before jumping into group tours or brunches."
            )
            centerName.contains("G-Center") -> OpenCenterPlaybookItem(
                centerName = "Open G-Center (Super Sensitive to Room Vibes & People)",
                absorptionTrigger = "You're very affected by the space you're in—an ugly hotel lobby or chaotic street can instantly dip your mood.",
                fatigueWarningSign = "Feeling weirdly 'off,' lost, or not yourself in high-friction or uninspiring spots.",
                practicalResetHabit = "Trust your mood shift and change rooms within 10 minutes if a place feels flat—new scenery or better company fixes it fast.",
                travelBoundaryTip = "Book places specifically in $environment settings you genuinely like looking at rather than picking purely on price."
            )
            centerName.contains("Heart") -> OpenCenterPlaybookItem(
                centerName = "Open Heart / Ego (Proving Yourself & Overpromising)",
                absorptionTrigger = "Over-promising, competing, or pushing to 'earn' your rest around super driven hustlers.",
                fatigueWarningSign = "Saying yes to commitments out of guilt, then dreading them later.",
                practicalResetHabit = "Stop making promises you don't need to make, and remember you don't have to prove your value before taking a break.",
                travelBoundaryTip = "Don't book non-refundable 7 a.m. tours back-to-back; leave room for guilt-free slow mornings."
            )
            centerName.contains("Sacral") -> OpenCenterPlaybookItem(
                centerName = "Open Sacral (Catching Everyone Else's Hustle Energy)",
                absorptionTrigger = "You absorb the nonstop go-go-go energy of busy people around you—feeling wired until you crash way past bedtime.",
                fatigueWarningSign = "Wired-but-exhausted at night because everyone else kept going and you didn't stop first.",
                practicalResetHabit = "Wrap up your day while you STILL have ~20% battery left. Lie down solo for 20 minutes to let other people's buzz fade out before sleeping.",
                travelBoundaryTip = "Book your own private bedroom on friend trips when possible so your body completely unwinds overnight."
            )
            centerName.contains("Solar Plexus") -> OpenCenterPlaybookItem(
                centerName = "Open Solar Plexus (Absorbing Everyone's Moods)",
                absorptionTrigger = "You soak up unspoken moods in a room—mistaking someone else's stress, frustration, or sadness for your own emergency.",
                fatigueWarningSign = "Sudden waves of anxiety or people-pleasing in busy restaurants, airports, or tense talks.",
                practicalResetHabit = "Pause and ask: 'Whose mood am I carrying right now?' Splash cool water on your wrists and step into fresh air for 5 minutes.",
                travelBoundaryTip = "Bring noise-canceling headphones for airports and pick corner seats away from crowded aisles."
            )
            centerName.contains("Spleen") -> OpenCenterPlaybookItem(
                centerName = "Open Spleen (Holding Onto Old Stress or Bad Plans)",
                absorptionTrigger = "Picking up low-grade anxiety from tense spaces or sticking with draining plans/people just because they feel familiar.",
                fatigueWarningSign = "Ignoring your gut discomfort or staying in stale routines out of habit.",
                practicalResetHabit = "Take a few slow deep breaths, stretch out your shoulders, and give yourself permission to leave places cleanly once they feel heavy.",
                travelBoundaryTip = "Pack a small comfort kit (favorite scent, cozy layer, water bottle) so new hotels feel cozy fast."
            )
            else -> OpenCenterPlaybookItem(
                centerName = "Open Root (Catching Everyone Else's Rush)",
                absorptionTrigger = "Soaking up artificial hurry from rushing travelers, tight deadlines, and hectic street traffic.",
                fatigueWarningSign = "Racing heart and frantic hurrying even when you actually have plenty of time.",
                practicalResetHabit = "Drop your shoulders, slow your walking speed down slightly, and remind yourself that rushing isn't helping.",
                travelBoundaryTip = "Get to airports or trains 20 minutes early with a snack so everyone else's rush bounces right off you."
            )
        }
    }

    private fun buildEnvironmentDecompression(environment: String, openCenters: List<String>): String {
        val envAction = when (environment) {
            "Shores" -> "Walk near water, sit on a breezy patio, or take a warm bath to wash off a busy day."
            "Markets" -> "Stroll through a calm bookshop or sunlit cafe solo—browse at your own pace without feeling forced to chat or buy."
            "Kitchens" -> "Cook something comforting or enjoy a slow meal at a cozy small spot instead of a loud giant food hall."
            "Mountains" -> "Step onto a rooftop, balcony, or scenic overlook where you have wide open sky above you."
            "Valleys" -> "Sit under tall trees in a quiet park or courtyard where street noise naturally softens."
            "Caves" -> "Tuck into a cozy corner booth or quiet boutique room where you don't have people walking behind you."
            else -> "Find a calm sunlit corner away from busy crowds."
        }
        val countText = if (openCenters.size >= 7) {
            "With ${openCenters.size} centers in sponge mode, you pick up a lot from rooms around you—guard 45 minutes of daily solo unwind time."
        } else {
            "With ${openCenters.size} centers in sponge mode, quick 15-minute solo breaks keep you feeling like yourself."
        }
        return "$countText Best way to recharge in $environment spots: $envAction"
    }
}

