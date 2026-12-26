package com.example.data.seed

/** Extra teaching notes, kept in code so existing installs get them without a database change. */
object LessonNotes {
    val byLessonId: Map<String, List<Pair<String, String>>> = mapOf(
        "l_a0_1" to listOf(
            "How to sound it out" to "ei sounds like 'eye' (nein). ie sounds like a long 'ee' (vier). eu and äu sound like 'oy' (heute, Häuser). sch sounds like 'sh' (Schule). At the start of a word, sp and st sound like 'shp' and 'sht' (Sport, Straße).",
            "Long or short?" to "A vowel before one consonant or h is usually long: Name, fahren. Before a double consonant it is short: kommen, Mitte.",
            "Try it" to "Read aloud, then check with the audio: Wein, Wien, schön, schon, spät, zwölf.",
        ),
        "l_a0_2" to listOf(
            "A short conversation" to "A: Guten Tag! Wie heißen Sie?\nB: Ich heiße Sara. Und Sie?\nA: Mein Name ist Weber. Woher kommen Sie?\nB: Ich komme aus Baku.\nA: Freut mich!\n\n(Hello! What is your name? / I'm Sara. And you? / My name is Weber. Where are you from? / I'm from Baku. / Nice to meet you!)",
            "du or Sie" to "With friends: Wie heißt du? Woher kommst du? With strangers: Wie heißen Sie? Woher kommen Sie?",
            "Try it" to "Introduce yourself in three sentences: your name, your city and a goodbye.",
        ),
        "l_a0_3" to listOf(
            "Numbers" to "0 null, 1 eins, 2 zwei, 3 drei, 4 vier, 5 fünf, 6 sechs, 7 sieben, 8 acht, 9 neun, 10 zehn, 11 elf, 12 zwölf. 20 zwanzig, 30 dreißig. 25 = fünfundzwanzig (five and twenty).",
            "The week" to "Montag, Dienstag, Mittwoch, Donnerstag, Freitag, Samstag, Sonntag. 'On Monday' is am Montag.",
            "Try it" to "Say today's day, your age (Ich bin ... Jahre alt) and count to 20.",
        ),
        "l_a1_1" to listOf(
            "Three genders" to "der Tisch (table), die Lampe (lamp), das Bett (bed). Learn each noun together with its article. All plurals take die.",
            "nicht or kein" to "kein negates a noun with ein or no article: Das ist kein Bett. Ich habe keine Zeit. nicht negates the rest: Das Zimmer ist nicht groß.",
            "Try it" to "Name three things in your room with their articles. Then say one thing you do not have.",
        ),
        "l_a1_2" to listOf(
            "Verb endings: wohnen" to "ich wohne, du wohnst, er/sie/es wohnt, wir wohnen, ihr wohnt, sie/Sie wohnen.",
            "Two key verbs" to "sein: ich bin, du bist, er ist, wir sind, ihr seid, sie sind. haben: ich habe, du hast, er hat, wir haben, ihr habt, sie haben.",
            "Try it" to "Write four sentences about your family: Ich habe ... Mein Bruder heißt ... Er wohnt in ...",
        ),
        "l_a1_3" to listOf(
            "Accusative" to "Only the masculine article changes: der becomes den, ein becomes einen. Ich kaufe den Apfel. Ich möchte einen Kaffee. die and das stay the same.",
            "At the bakery" to "A: Was möchten Sie?\nB: Ich möchte ein Brötchen und einen Tee, bitte.\nA: Sonst noch etwas?\nB: Nein, danke. Was kostet das?\nA: Drei Euro.",
            "Try it" to "Order two things, using einen, eine or ein correctly.",
        ),
        "l_a1_4" to listOf(
            "Modal verbs" to "können (can), müssen (must), wollen (want), dürfen (may). The modal is second and the other verb goes to the end: Ich muss heute arbeiten.",
            "Forms" to "ich kann, du kannst, er kann. ich muss, du musst, er muss. ich will, du willst, er will. ich darf, du darfst, er darf.",
            "Try it" to "Describe your morning with three sentences: Ich muss um sieben Uhr aufstehen.",
        ),
        "l_a2_1" to listOf(
            "In or into?" to "After in, an, auf and similar words: wohin (movement to a place) takes accusative, wo (location) takes dative.\nIch gehe in den Bahnhof. Ich bin im Bahnhof.",
            "Try it" to "Ask for a ticket: Eine Fahrkarte nach Berlin, bitte. Von welchem Gleis fährt der Zug?",
        ),
        "l_a2_2" to listOf(
            "Dative" to "der and das become dem, die becomes der, plural die becomes den (+n). Ich helfe dem Kind. Mir tut der Kopf weh.",
            "Try it" to "Make a doctor's appointment: Ich hätte gern einen Termin. Seit gestern habe ich Halsschmerzen.",
        ),
        "l_a2_3" to listOf(
            "Separable verbs and Perfekt" to "Ich stehe um sieben auf. Ich bin um sieben aufgestanden. Movement and change of state use sein; most other verbs use haben. Ich habe mich gefreut.",
            "Try it" to "Tell what you did yesterday in four sentences.",
        ),
        "l_b1_1" to listOf(
            "weil and obwohl" to "The verb goes to the end: Ich lerne Deutsch, weil ich hier arbeiten möchte. Obwohl es schwer ist, mache ich weiter.",
            "Try it" to "Give one opinion with a reason and one concession: Meiner Meinung nach ...",
        ),
        "l_b2_1" to listOf(
            "Building an argument" to "Einerseits ..., andererseits ... Zwar ist das teuer, aber es lohnt sich. Daraus folgt, dass ...",
            "Try it" to "Argue for and against remote work in five sentences, then state your view.",
        ),
        "l_c1_1" to listOf(
            "Formal register" to "Nominal style is common: weil die Preise steigen becomes aufgrund steigender Preise. Reported speech uses Konjunktiv I: Er sagt, er sei krank.",
            "Try it" to "Rewrite two everyday sentences in nominal style.",
        ),
        "l_c2_1" to listOf(
            "Nuance" to "Particles and near-synonyms change tone: behaupten suggests doubt, darlegen is neutral, einräumen admits a point.",
            "Try it" to "Report one claim three ways and explain how the tone differs.",
        ),
    )
}

/** Question, right answer, wrong answer. */
val lessonQuiz: Map<String, Triple<String, String, String>> = mapOf(
    "l_a0_1" to Triple("How does 'ei' sound?", "like 'eye'", "like 'ee'"),
    "l_a0_2" to Triple("Formal 'What is your name?'", "Wie heißen Sie?", "Wie heißt du?"),
    "l_a0_3" to Triple("25 is", "fünfundzwanzig", "zwanzigfünf"),
    "l_a1_1" to Triple("Ich habe ___ Zeit.", "keine", "nicht"),
    "l_a1_2" to Triple("du ___ (wohnen)", "wohnst", "wohnt"),
    "l_a1_3" to Triple("Ich möchte ___ Kaffee.", "einen", "ein"),
    "l_a1_4" to Triple("Ich muss heute ___.", "arbeiten", "arbeite"),
    "l_a2_1" to Triple("Ich bin ___ Bahnhof.", "im", "in den"),
    "l_a2_2" to Triple("Ich helfe ___ Kind.", "dem", "das"),
    "l_a2_3" to Triple("Ich ___ um sieben aufgestanden.", "bin", "habe"),
    "l_b1_1" to Triple("..., weil ich hier ___.", "arbeiten möchte", "möchte arbeiten"),
    "l_b2_1" to Triple("Einerseits ..., ___ ...", "andererseits", "trotzdem nicht"),
    "l_c1_1" to Triple("Er sagt, er ___ krank.", "sei", "ist gewesen"),
    "l_c2_1" to Triple("Which verb suggests doubt?", "behaupten", "darlegen"),
)
