package com.example.astro

enum class HouseSystem(
    val displayName: String,
    val badgeLabel: String,
    val description: String
) {
    PLACIDUS(
        displayName = "Placidus",
        badgeLabel = "Placidus (Quadrant)",
        description = "Time- & latitude-weighted houses anchored between your Ascendant (1st) and Midheaven (10th)—great for psychological nuance and exact life-timing."
    ),
    WHOLE_SIGN(
        displayName = "Whole Sign",
        badgeLabel = "Whole Sign",
        description = "Ancient Hellenistic house system where your entire Rising sign equals House 1 and every following zodiac sign fills one complete 30° house."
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
                "Respond first with your gut, visualize the finish line, then inform people before shifting gears.",
                "Enveloping & ultra-fast multi-pass aura—people feel your momentum the second you walk into a room.",
                "Deep Satisfaction + Peace (skipping tedious steps cleanly and loving your variety).",
                "Frustration & Anger when trapped in slow, linear checklists or micro-managed."
            )
            t.contains("generator") -> listOf(
                "Wait to Respond—let life, invitations, menus, and city options come in front of your gut before saying yes.",
                "Open, warm, magnetic aura that pulls people and opportunities directly into your orbit.",
                "Satisfaction—ending the day pleasantly tired from things that genuinely lit you up.",
                "Frustration & staleness from forcing commitments out of obligation instead of gut excitement."
            )
            t.contains("projector") -> listOf(
                "Wait for Recognition & Invitation for big career, city, and relationship leaps—never over-explain unsolicited.",
                "Focused, laser-beam aura that reads one person or room deeply; exhausting in loud, non-stop crowds.",
                "Success & Sweet Recognition—feeling deeply seen for how cleanly your mind sees systems.",
                "Bitterness & physical burnout from trying to match Generator work/travel stamina."
            )
            t.contains("manifestor") -> listOf(
                "Inform before you initiate—a 10-second heads-up clears resistance so no one blocks your lane.",
                "Closed, self-contained catalyst aura designed to spark movements independently.",
                "Peace—moving freely through cities and projects with zero permission drama.",
                "Anger & pushback when people try to fence you in or ask why without being informed."
            )
            else -> listOf(
                "Wait a full 28-day lunar cycle for major life moves, tasting locations and groups before deciding.",
                "Sampling, Teflon-like mirror aura that absorbs and reflects the exact health of any space.",
                "Surprise & cosmic delight when you stumble onto rare, soul-filled environments.",
                "Disappointment when stuck in stale routines or chaotic spaces that feel heavy."
            )
        }

        val (authTitle, authMech, yesSig, noSig) = when {
            a.contains("emotional") || a.contains("solar plexus") -> listOf(
                "Emotional Authority (Solar Plexus Wave)",
                "Your truth unfolds over time, not in the impulse of the moment. Sleep on plane tickets, leases, and promises at least 24 hours across both highs and lows.",
                "Consistent, grounded warmth across two or three mood tides ('still feels good even on a Tuesday afternoon').",
                "Pushy urgency, euphoria spikes that crash the next morning, or tight dread when calmer."
            )
            a.contains("sacral") -> listOf(
                "Sacral Authority (Instant Gut Motor)",
                "Your lower belly knows yes or no faster than your brain can invent pro/con lists. Answer yes/no questions out loud with primal sounds ('uh-huh' vs 'uhn-uh').",
                "Upward belly lean, instant spark, or spontaneous 'uh-huh / yes!' before overthinking starts.",
                "Deflated belly, heavy sigh, shoulder drop, or needing to talk yourself into why it makes sense."
            )
            a.contains("splenic") -> listOf(
                "Splenic Authority (Whisper-Quiet Instinct)",
                "Your survival intuition speaks once in the present moment—soft, clean, and quiet. It never yells twice.",
                "Calm, crisp inner knowing ('this street, this person, right now feels clean and safe').",
                "Sudden body chill, tight throat, or eerie stomach drop on the very first second."
            )
            a.contains("ego") || a.contains("heart") -> listOf(
                "Ego / Heart Authority (Willpower & Pride)",
                "You thrive only when your heart truly wants what's in it for you too. Ask: 'Do I actually have the willpower and desire for this?'",
                "Chest opens wide with proud excitement ('YES, I want this cleanly and unapologetically').",
                "Duty guilt, martyrs' bargains, or feeling used without fair reciprocity."
            )
            a.contains("self") -> listOf(
                "Self-Projected Authority (Voice & Identity)",
                "Talk decisions out loud to a trusted friend who won't interrupt—listen to the tone of your own voice rather than their advice.",
                "Your voice rings bright, clear, and excited when saying an option aloud.",
                "Your voice sounds flat, hesitant, or performative when explaining a choice."
            )
            a.contains("lunar") -> listOf(
                "Lunar Authority (28-Day Moon Clarity)",
                "Track how a destination or choice feels across different days of the month as the Moon transits all 64 gates.",
                "Steady delight returning repeatedly over three weeks of reflection.",
                "Pressure to decide immediately in one high-stress meeting."
            )
            else -> listOf(
                "Environmental / Sounding-Board Authority",
                "Your clarity mirrors the physical room and trusted listeners around you—change cafés or talk it out aloud to test the vibe.",
                "Mental spaciousness and ease inside an uplifting space.",
                "Brain fog or circular rumination inside sterile, noisy rooms."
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
                "Power Combo: Your gut sparks fast ($type), BUT your $authTitle requires riding the wave before paying deposits. Let your gut shortlist options, then sleep on them until calm 80% certainty arrives."
            (t.contains("generator") && a.contains("sacral")) ->
                "Pure Electric Alignment: Your $type aura brings opportunities right to you and your Sacral immediately green-lights or vetoes them in real time. Trust your first physical reaction."
            (t.contains("projector") && a.contains("splenic")) ->
                "Razor-Sharp Advisor: As a Splenic Projector, your first 3-second gut/body ping about a person, job, or neighborhood is almost always right—just wait to be invited before sharing what you see."
            (t.contains("projector") && a.contains("emotional")) ->
                "Wise Empath Strategist: Even after you receive a glowing invitation, don't commit on the spot. Wait 24–48 hours through your emotional wave so you accept invitations aligned with your energy budget."
            (t.contains("manifestor") && (a.contains("ego") || a.contains("splenic"))) ->
                "Lightning Initiator: When inspiration hits with a clean instinct or strong desire, launch quickly and send a quick 'FYI I'm doing X' message so collaborators stay on board."
            (t.contains("manifestor") && a.contains("emotional")) ->
                "Tidal Wave Pioneer: Big ideas surge when you're inspired—wait out the crest of excitement, inform key people calmly once clear, and execute with unstoppable peace."
            t.contains("reflector") ->
                "Rare Lunar Radar: Because all 9 centers are open, treat your surroundings like clothes you're trying on. Prioritize quiet sleep alone and scenic cities that delight your senses."
            else ->
                "Custom Blueprint Synergy: Pair your $type pace with $authTitle timing—honor your natural rhythm first instead of copying anyone else's productivity formula."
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
            "1/3" -> "1/3 Investigator-Martyr (Researcher & Hands-On Alchemist)"
            "1/4" -> "1/4 Investigator-Opportunist (Deep Expert & Warm Connector)"
            "2/4" -> "2/4 Hermit-Opportunist (Natural Prodigy Called Out by Friends)"
            "2/5" -> "2/5 Hermit-Heretic (Private Talent & Practical Problem-Solver)"
            "3/5" -> "3/5 Martyr-Heretic (Bold Experimenter & Street-Smart Fixer)"
            "3/6" -> "3/6 Martyr-Role Model (Trial-by-Fire Explorer Rising into Wisdom)"
            "4/6" -> "4/6 Opportunist-Role Model (Trusted Networker & Big-Picture Mentor)"
            "5/1" -> "5/1 Heretic-Investigator (Respected Guide Backed by Real Homework)"
            "5/2" -> "5/2 Heretic-Hermit (Sought-After Solver Who Needs Solo Sanctuary)"
            "6/2" -> "6/2 Role Model-Hermit (Wise Observer Who Thrives With Spacious Peace)"
            "6/3" -> "6/3 Role Model-Martyr (Dynamic Sage Forever Tasting New Adventures)"
            else -> "$cleanProfile Cosmic Archetype"
        }

        val sunLineMeaning = lineConsciousFlavor(consciousLine)
        val moonLineMeaning = lineUnconsciousFlavor(designLine)

        val sunIntersection =
            "${sunSign.displayName} Sun (${sunSign.element}) × Line $consciousLine ($sunLineMeaning): " +
                "Your ${sunSign.displayName} drive fuels how you show up consciously—${sunElementBridge(sunSign.element, consciousLine)} " +
                "With Sun sitting in House $sunHouse (${chart.houseSystem.displayName}), this shines brightest in ${houseThemeHint(sunHouse)}."

        val moonIntersection =
            "${moonSign.displayName} Moon (${moonSign.element}) × Line $designLine ($moonLineMeaning): " +
                "Underneath the surface, your body runs on your Line $designLine rhythm while your ${moonSign.displayName} Moon craves ${moonElementNeed(moonSign.element)}. " +
                "With Moon in House $moonHouse (${chart.houseSystem.displayName}), emotional recharge comes through ${houseThemeHint(moonHouse)}."

        val risingIntersection =
            "${risingSign.displayName} Rising × $energyType Aura: " +
                "Strangers clock your ${risingSign.displayName} (${risingSign.element}) style before you speak—${risingElementFlavor(risingSign.element)}. " +
                "That front door filters directly into your $energyType aura and $cleanProfile social hook."

        val sameElementCount = listOf(sunSign.element, moonSign.element, risingSign.element)
            .groupingBy { it }
            .eachCount()
        val dominantElement = sameElementCount.maxByOrNull { it.value }?.key ?: sunSign.element
        val elementHarmonyNote = when (dominantElement) {
            "Fire" -> "Heavy Fire across your Big 3 ignites quick passion—pair your $cleanProfile profile with built-in cool-down rituals so enthusiasm doesn't turn into burnout."
            "Earth" -> "Grounded Earth energy anchors your $cleanProfile blueprint—tactile comfort, scenic walks, and great food keep your intuition razor-sharp."
            "Air" -> "Bright Air dominance means your $cleanProfile mind connects ideas fast—journal or voice-note thoughts before trying to solve everyone else's mood."
            else -> "Deep Water sensitivity makes your $cleanProfile antenna extra porous—protect solo water/sleep recovery especially when traveling."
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
            "Switching between ${chart.houseSystem.displayName} (Sun H$sunHouse / Moon H$moonHouse) and ${otherSystem.displayName} (Sun H$otherSunHouse / Moon H$otherMoonHouse) shifts which real-world life areas light up!"
        } else {
            "Your Sun (H$sunHouse) and Moon (H$moonHouse) stay anchored in the exact same houses under both Placidus and Whole Sign—double confirmation of those life themes."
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
        1 -> "The Deep Investigator"
        2 -> "The Natural Hermit Genius"
        3 -> "The Hands-On Pioneer"
        4 -> "The Trusted Networker"
        5 -> "The Practical Visionary"
        else -> "The Big-Picture Role Model"
    }

    private fun lineUnconsciousFlavor(line: Int): String = when (line) {
        1 -> "needs solid facts & preparation to feel safe"
        2 -> "needs unscheduled solo cave time so gifts bloom naturally"
        3 -> "learns best by tasting, testing, and pivoting without shame"
        4 -> "feels nourished when cozy inside your inner circle of allies"
        5 -> "naturally gets projected upon as the dependable problem-solver"
        else -> "steps back onto the roof to observe the long-term pattern"
    }

    private fun sunElementBridge(element: String, line: Int): String = when (element) {
        "Fire" -> "your bold optimism expresses directly through Line $line curiosity and charismatic initiative."
        "Earth" -> "you build tangible, high-craft results whenever people respect your Line $line pacing."
        "Air" -> "your fresh ideas and wit travel fastest through Line $line conversations and design."
        else -> "your emotional depth gives your Line $line insight uncanny accuracy and creative soul."
    }

    private fun moonElementNeed(element: String): String = when (element) {
        "Fire" -> "spontaneous play, sunshine, and bold physical movement"
        "Earth" -> "cozy sheets, unhurried meals, predictable calm, and tactile beauty"
        "Air" -> "open windows, stimulating banter, and spacious mental breathing room"
        else -> "quiet emotional privacy, water, music, and drama-free sanctuary"
    }

    private fun risingElementFlavor(element: String): String = when (element) {
        "Fire" -> "warm, radiant, and ready to dive in"
        "Earth" -> "composed, effortlessly stylish, and grounded"
        "Air" -> "approachable, curious, and mentally nimble"
        else -> "receptive, soulful, and quietly magnetic"
    }

    private fun houseThemeHint(house: Int): String = when (house) {
        1 -> "personal reinvention & solo confidence"
        2 -> "income, sensual pleasures & self-worth"
        3 -> "local cafes, writing & short spontaneous trips"
        4 -> "home sanctuary, roots & restorative retreats"
        5 -> "romance, art, joy & playful self-expression"
        6 -> "daily wellness rituals & craft mastery"
        7 -> "one-on-one partnerships & travel besties"
        8 -> "deep intimacy, shared finances & phoenix resets"
        9 -> "international travel, study & philosophy"
        10 -> "public reputation, leadership & dream career"
        11 -> "creative communities & visionary networks"
        else -> "dreamy solitude, mysticism & behind-the-scenes healing"
    }

    private fun buildPlaybookForOpenCenter(
        centerName: String,
        environment: String
    ): OpenCenterPlaybookItem {
        return when {
            centerName.contains("Head") -> OpenCenterPlaybookItem(
                centerName = "Open Head Center (Mental Pressure)",
                absorptionTrigger = "You absorb everyone else's unanswered questions, to-do urgency, and random thoughts—turning them into anxious mental noise.",
                fatigueWarningSign = "Spinning on 12 tabs about problems that aren't even yours before noon.",
                practicalResetHabit = "Brain-dump onto paper and literally ask: 'Wait—is this question actually mine to solve today?' Step outside and look at the horizon for 2 minutes.",
                travelBoundaryTip = "Skip noisy open-plan co-working rooms when planning itineraries; pick sunlit quiet tables in $environment spots."
            )
            centerName.contains("Ajna") -> OpenCenterPlaybookItem(
                centerName = "Open Ajna (Mental Certainty)",
                absorptionTrigger = "You exhaust yourself pretending to have rigid, fixed opinions just to match intense thinkers around you.",
                fatigueWarningSign = "Feeling mentally rigid, defensive, or wiped out after long debates.",
                practicalResetHabit = "Give yourself permission to say 'I see two great angles right now, I'll let it marinate'—flexible thinking is your superpower.",
                travelBoundaryTip = "Keep itineraries lightly structured rather than over-researched minute-by-minute."
            )
            centerName.contains("Throat") -> OpenCenterPlaybookItem(
                centerName = "Open Throat (Expression & Attention)",
                absorptionTrigger = "Feeling pressured to fill awkward silences, talk faster to be heard, or speak before the room invites your voice.",
                fatigueWarningSign = "Tight jaw/throat after social dinners or regretting over-sharing.",
                practicalResetHabit = "Take one quiet breath before responding; sip warm tea and let others finish speaking—your words carry magnetic weight when invited.",
                travelBoundaryTip = "Build 1 hour of silent morning coffee before group tours or brunch meetups."
            )
            centerName.contains("G-Center") -> OpenCenterPlaybookItem(
                centerName = "Open G-Center (Direction & Place)",
                absorptionTrigger = "You are ultra-sensitive to physical rooms and crowds—a sterile hotel lobby or chaotic street immediately drains your spirit.",
                fatigueWarningSign = "Feeling lost, ungrounded, or oddly 'not yourself' inside ugly or high-friction venues.",
                practicalResetHabit = "Leave any venue within 10 minutes if your shoulders drop—you flourish purely by switching neighborhoods, lighting, or company.",
                travelBoundaryTip = "Book stays strictly inside $environment settings that lift you on sight rather than chasing cheap convenience."
            )
            centerName.contains("Heart") -> OpenCenterPlaybookItem(
                centerName = "Open Heart / Ego (Willpower & Worth)",
                absorptionTrigger = "Over-promising, competing, or pushing to 'prove your worth' around Type-A hustlers.",
                fatigueWarningSign = "Chest fatigue from saying yes to commitments just to avoid disappointing someone.",
                practicalResetHabit = "Drop the proving game: stop making unnecessary promises and celebrate resting without 'earning' it first.",
                travelBoundaryTip = "Never stack non-refundable 7 a.m. excursions back-to-back; build guilt-free slow mornings."
            )
            centerName.contains("Sacral") -> OpenCenterPlaybookItem(
                centerName = "Open Sacral (Vitality & Knowing When to Stop)",
                absorptionTrigger = "You soak up the hustle energy of Generators around you—making you feel supercharged until you crash way past bedtime.",
                fatigueWarningSign = "Wired-but-tired at night, pushing past 70% battery because everyone else is still going.",
                practicalResetHabit = "Hard stop while you STILL have 20% energy left. Lie horizontal in your own quiet aura for 20 minutes before trying to sleep.",
                travelBoundaryTip = "Book a private bedroom whenever traveling with friends so your nervous system fully discharges their motor energy overnight."
            )
            centerName.contains("Solar Plexus") -> OpenCenterPlaybookItem(
                centerName = "Open Solar Plexus (Emotional Sponge)",
                absorptionTrigger = "You absorb every unspoken mood in a room—mistaking other people's stress, grief, or impatience for your own emergency.",
                fatigueWarningSign = "Sudden waves of anxiety or people-pleasing in busy restaurants, airports, or tense conversations.",
                practicalResetHabit = "Ask out loud: 'Wait, whose emotion am I holding right now?' Splash cool water on your wrists and step out of crowded rooms for 5 minutes.",
                travelBoundaryTip = "Use noise-canceling headphones in airports and choose corner seats facing away from crowded aisles."
            )
            centerName.contains("Spleen") -> OpenCenterPlaybookItem(
                centerName = "Open Spleen (Spontaneous Fears & Clinging)",
                absorptionTrigger = "Picking up low-grade survival anxiety from stressful places or holding onto draining plans/places longer than healthy.",
                fatigueWarningSign = "Pushing through gut-level discomfort or clinging to bad routines for fake safety.",
                practicalResetHabit = "Sit with your back against a solid wall, stretch slowly, and leave stagnant places cleanly the moment they feel heavy.",
                travelBoundaryTip = "Pack your personal comfort kit (scent, cozy layers, water) to anchor safety fast in unfamiliar cities."
            )
            else -> OpenCenterPlaybookItem(
                centerName = "Open Root (Adrenaline & Rush Pressure)",
                absorptionTrigger = "Absorbing artificial urgency from rushing travelers, deadlines, and bustling city traffic.",
                fatigueWarningSign = "Racing heart and frantic rushing even when you aren't actually late.",
                practicalResetHabit = "Drop your shoulders 2 inches, slow your walking pace by 15%, and remind yourself that rushing isn't productivity.",
                travelBoundaryTip = "Arrive 20 minutes early with tea so other travelers' gate adrenaline bounces right off you."
            )
        }
    }

    private fun buildEnvironmentDecompression(environment: String, openCenters: List<String>): String {
        val envAction = when (environment) {
            "Shores" -> "Walk along water, sit on a breezy terrace, or take a long salt bath to rinse out absorbed static."
            "Markets" -> "Visit a calm artisan shop or sunlit book café solo—browse beauty on your own terms without buying or conversing."
            "Kitchens" -> "Cook or savor a warm, slow tactile meal in small cozy seating instead of loud mega-halls."
            "Mountains" -> "Step onto a rooftop, balcony, or hilltop overlook where you have wide sky above your head."
            "Valleys" -> "Sit under tall trees in a quiet courtyard or park where acoustic noise drops naturally."
            "Caves" -> "Retreat into a dimly lit corner booth or tucked-away boutique room with your back protected."
            else -> "Find a calm sunlit corner away from foot traffic."
        }
        val countText = if (openCenters.size >= 7) {
            "With ${openCenters.size} open centers, your system acts like a high-definition antenna—protect 45 minutes of daily solo aura reset."
        } else {
            "With ${openCenters.size} open centers, short 15-minute physical resets keep your defined centers running clean."
        }
        return "$countText Best reset in your $environment environment: $envAction"
    }
}
