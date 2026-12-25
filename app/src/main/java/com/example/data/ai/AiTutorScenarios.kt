package com.example.data.ai

import com.example.core.CefrLevel
import com.example.core.SupportLanguage
import com.example.core.UiLanguage

data class TutorScenarioSpec(
    val id: String,
    val labelEn: String,
    val labelAz: String,
    val labelTr: String,
    val labelDe: String,
    val roleInstruction: String,
    val openingDe: String,
    val openingTipEn: String,
    val openingTipAz: String,
    val openingTipTr: String,
    val starterReplies: List<String>,
    val offlineReplies: List<String>,
) {
    val sessionId: String
        get() = "scenario_" + id.lowercase().replace(Regex("[^a-z0-9]+"), "_").trim('_')

    fun labelFor(ui: UiLanguage): String = when (ui) {
        UiLanguage.EN -> labelEn
        UiLanguage.AZ -> labelAz
        UiLanguage.TR -> labelTr
        UiLanguage.DE -> labelDe
    }

    fun openingTipFor(support: SupportLanguage): String = when (support) {
        SupportLanguage.EN -> openingTipEn
        SupportLanguage.AZ -> openingTipAz
        SupportLanguage.TR -> openingTipTr
    }
}

object AiTutorScenarios {
    val all: List<TutorScenarioSpec> = listOf(
        TutorScenarioSpec(
            id = "Everyday Conversation",
            labelEn = "Everyday Chat",
            labelAz = "Gündəlik söhbət",
            labelTr = "Günlük Sohbet",
            labelDe = "Alltagsgespräch",
            roleInstruction = "You are a friendly German friend having a casual everyday chat about hobbies, weather, and daily routine.",
            openingDe = "Hallo! Schön, dass wir kurz plaudern können. Wie war dein Tag heute?",
            openingTipEn = "Casual scenario: use 'du' and talk about your day, hobbies, or weekend.",
            openingTipAz = "Gündəlik ssenari: 'du' formasından istifadə et və günün, hobbilərin haqqında yaz.",
            openingTipTr = "Günlük senaryo: 'du' kullan ve günün, hobilerin veya hafta sonun hakkında yaz.",
            starterReplies = listOf(
                "Hallo! Mein Tag war gut, ich habe Deutsch gelernt.",
                "Es geht mir super, und wie geht es dir?",
                "Am Wochenende treffe ich meine Freunde.",
            ),
            offlineReplies = listOf(
                "Das klingt schön! Was machst du am liebsten in deiner Freizeit?",
                "Verstehe! Wie ist das Wetter heute bei dir?",
                "Super! Und was hast du für morgen geplant?",
            ),
        ),
        TutorScenarioSpec(
            id = "Introducing Yourself",
            labelEn = "Introductions",
            labelAz = "Özünü təqdim",
            labelTr = "Tanışma",
            labelDe = "Sich vorstellen",
            roleInstruction = "You are a polite new acquaintance meeting the learner for the first time at a German language meetup.",
            openingDe = "Guten Tag! Ich heiße Lukas. Wie heißen Sie und woher kommen Sie?",
            openingTipEn = "Practice name, origin, city, languages spoken, and occupation.",
            openingTipAz = "Ad, ölkə, şəhər, bildiyin dillər və peşə haqqında danış.",
            openingTipTr = "İsim, ülke, şehir, bildiğin diller ve meslek hakkında konuş.",
            starterReplies = listOf(
                "Hallo! Ich heiße Leyla und komme aus Baku.",
                "Freut mich! Ich wohne jetzt in Berlin.",
                "Ich spreche Türkisch, Englisch und ein bisschen Deutsch.",
            ),
            offlineReplies = listOf(
                "Sehr erfreut! Wie lange lernen Sie schon Deutsch?",
                "Interessant! Was machen Sie beruflich oder studieren Sie?",
                "Schön, Sie kennenzulernen! Gefällt Ihnen Ihre Stadt?",
            ),
        ),
        TutorScenarioSpec(
            id = "Ordering Food",
            labelEn = "Ordering Food",
            labelAz = "Yemək sifarişi",
            labelTr = "Yemek Siparişi",
            labelDe = "Essen bestellen",
            roleInstruction = "You are a polite waiter in a cozy German café/restaurant. Take the learner's order, ask about drinks, and handle the bill.",
            openingDe = "Guten Tag und willkommen im Café Linde! Haben Sie schon gewählt oder möchten Sie noch die Speisekarte?",
            openingTipEn = "Use polite phrases like 'Ich möchte bitte...' or 'Haben Sie...?' and 'Die Rechnung, bitte.'",
            openingTipAz = "'Ich möchte bitte...' və 'Die Rechnung, bitte.' kimi nəzakətli ifadələrdən istifadə et.",
            openingTipTr = "'Ich möchte bitte...' ve 'Die Rechnung, bitte.' gibi kibar kalıplar kullan.",
            starterReplies = listOf(
                "Ich möchte bitte einen Kaffee und ein Stück Kuchen.",
                "Haben Sie auch vegetarische Gerichte?",
                "Die Rechnung, bitte. Kann ich mit Karte zahlen?",
            ),
            offlineReplies = listOf(
                "Sehr gern! Möchten Sie dazu noch ein Glas Wasser oder etwas anderes trinken?",
                "Alles klar, ich bringe das sofort! Haben Sie noch einen Wunsch?",
                "Selbstverständlich! Das macht zusammen acht Euro fünfzig. Bar oder mit Karte?",
            ),
        ),
        TutorScenarioSpec(
            id = "Shopping",
            labelEn = "Shopping",
            labelAz = "Alış-veriş",
            labelTr = "Alışveriş",
            labelDe = "Einkaufen",
            roleInstruction = "You are a helpful shop assistant in a German clothing store. Answer questions about size, color, price, and fitting rooms.",
            openingDe = "Hallo! Kann ich Ihnen helfen? Suchen Sie eine bestimmte Größe oder Farbe?",
            openingTipEn = "Practice sizes ('Größe M'), colors, trying things on ('anprobieren'), and asking prices ('Wie viel kostet...?').",
            openingTipAz = "Ölçü ('Größe M'), rəng, geyinib baxmaq ('anprobieren') və qiymət ('Wie viel kostet...?') soruş.",
            openingTipTr = "Beden ('Größe M'), renk, deneme ('anprobieren') ve fiyat ('Wie viel kostet...?') sor.",
            starterReplies = listOf(
                "Ich suche eine blaue Jacke in Größe M.",
                "Wie viel kostet dieses Hemd?",
                "Wo kann ich die Hose anprobieren?",
            ),
            offlineReplies = listOf(
                "Ja, wir haben das auch in Größe M und L. Die Umkleidekabinen sind dort hinten rechts.",
                "Dieser Artikel kostet neununddreißig Euro. Möchten Sie ihn anprobieren?",
                "Steht Ihnen sehr gut! Möchten Sie an der Kasse bar oder mit Karte bezahlen?",
            ),
        ),
        TutorScenarioSpec(
            id = "Asking Directions",
            labelEn = "Directions",
            labelAz = "Yol soruşmaq",
            labelTr = "Yol Tarifi",
            labelDe = "Wegbeschreibung",
            roleInstruction = "You are a helpful local on a German city street giving clear directions to the train station, museum, pharmacy, or café.",
            openingDe = "Hallo! Suchen Sie einen bestimmten Ort in der Stadt?",
            openingTipEn = "Use 'Entschuldigung, wie komme ich zum/zur...?' and direction words (links, rechts, geradeaus).",
            openingTipAz = "'Entschuldigung, wie komme ich zum/zur...?' və istiqamət sözləri (links, rechts, geradeaus) işlət.",
            openingTipTr = "'Entschuldigung, wie komme ich zum/zur...?' ve yön kelimeleri (links, rechts, geradeaus) kullan.",
            starterReplies = listOf(
                "Entschuldigung, wie komme ich zum Bahnhof?",
                "Ist das Museum weit von hier?",
                "Gibt es hier in der Nähe eine Apotheke?",
            ),
            offlineReplies = listOf(
                "Gehen Sie hier geradeaus und dann an der nächsten Ampel links. Es dauert etwa fünf Minuten.",
                "Nein, es ist ganz in der Nähe! Nach der Kreuzung sehen Sie es auf der rechten Seite.",
                "Sie können auch mit der U-Bahn zwei Stationen fahren und beim Hauptplatz aussteigen.",
            ),
        ),
        TutorScenarioSpec(
            id = "Hotel Reservation",
            labelEn = "Hotel Booking",
            labelAz = "Otel rezervasiyası",
            labelTr = "Otel Rezervasyonu",
            labelDe = "Hotelbuchung",
            roleInstruction = "You are a hotel receptionist in Munich. Help the learner book a room, confirm nights, breakfast, and check-in time.",
            openingDe = "Guten Tag, Hotel Alpenblick! Wie kann ich Ihnen bei Ihrer Reservierung helfen?",
            openingTipEn = "Ask about single/double rooms ('Einzelzimmer / Doppelzimmer'), breakfast ('Frühstück'), and price per night.",
            openingTipAz = "Tək/cüt otaq ('Einzelzimmer / Doppelzimmer'), səhər yeməyi ('Frühstück') və qiymət haqqında soruş.",
            openingTipTr = "Tek/çift oda ('Einzelzimmer / Doppelzimmer'), kahvaltı ('Frühstück') ve gecelik fiyat sor.",
            starterReplies = listOf(
                "Ich möchte ein Einzelzimmer für drei Nächte reservieren.",
                "Ist das Frühstück im Preis inbegriffen?",
                "Um wie viel Uhr ist der Check-in?",
            ),
            offlineReplies = listOf(
                "Vielen Dank! Für welches Datum möchten Sie anreisen und wie viele Personen sind Sie?",
                "Ja, das Frühstücksbuffet ist von sieben bis zehn Uhr inklusive.",
                "Check-in ist ab vierzehn Uhr möglich. Darf ich noch Ihren Namen notieren?",
            ),
        ),
        TutorScenarioSpec(
            id = "Job Interview",
            labelEn = "Job Interview",
            labelAz = "İş müsahibəsi",
            labelTr = "İş Görüşmesi",
            labelDe = "Vorstellungsgespräch",
            roleInstruction = "You are a calm, respectful HR interviewer at a German company. Ask formal 'Sie' questions about experience, strengths, and motivation.",
            openingDe = "Guten Tag und vielen Dank für Ihr Kommen! Erzählen Sie bitte kurz etwas über sich und Ihre Erfahrung.",
            openingTipEn = "Use formal 'Sie', connectors ('weil', 'deshalb', 'obwohl'), and mention strengths and experience.",
            openingTipAz = "Rəsmi 'Sie' forması, bağlayıcılar ('weil', 'deshalb', 'obwohl') və təcrübəndən istifadə et.",
            openingTipTr = "Resmi 'Sie', bağlaçlar ('weil', 'deshalb', 'obwohl') kullanarak deneyim ve güçlü yönlerini anlat.",
            starterReplies = listOf(
                "Vielen Dank für die Einladung! Ich habe drei Jahre Erfahrung als Entwickler.",
                "Meine Stärken sind Teamarbeit und Zuverlässigkeit.",
                "Ich möchte in Ihrem Team arbeiten, weil mich die Projekte sehr interessieren.",
            ),
            offlineReplies = listOf(
                "Sehr interessant! Welche Erfahrungen bringen Sie genau für diese Position mit?",
                "Danke für die Antwort. Warum möchten Sie besonders in unserem Unternehmen arbeiten?",
                "Haben Sie noch Fragen zu den Aufgaben oder zu unserem Team?",
            ),
        ),
        TutorScenarioSpec(
            id = "University Conversation",
            labelEn = "University",
            labelAz = "Universitet",
            labelTr = "Üniversite",
            labelDe = "Universität",
            roleInstruction = "You are a friendly German university student or advisor discussing lectures, exams, library, and deadlines.",
            openingDe = "Hey! Bist du auch für das Seminar eingeschrieben? Wie kommst du mit dem Studium klar?",
            openingTipEn = "Talk about courses ('Vorlesung / Seminar'), exams ('Prüfung / Klausur'), and deadlines ('Abgabefrist').",
            openingTipAz = "Dərslər ('Vorlesung / Seminar'), imtahanlar ('Prüfung / Klausur') və son tarixlər ('Abgabefrist') haqqında yaz.",
            openingTipTr = "Dersler ('Vorlesung / Seminar'), sınavlar ('Prüfung / Klausur') ve son tarihler ('Abgabefrist') hakkında yaz.",
            starterReplies = listOf(
                "Ja, ich besuche die Vorlesung am Dienstag.",
                "Wann ist die Abgabefrist für die Hausarbeit?",
                "Können wir zusammen in der Bibliothek lernen?",
            ),
            offlineReplies = listOf(
                "Gute Idee! Die Prüfung findet nächsten Monat statt, also sollten wir bald anfangen zu lernen.",
                "Soweit ich weiß, ist die Abgabefrist am Freitag. Sollen wir dem Professor eine kurze E-Mail schreiben?",
                "Klar, treffen wir uns morgen um zehn Uhr in der Bibliothek!",
            ),
        ),
    )

    fun byId(id: String): TutorScenarioSpec =
        all.firstOrNull { it.id == id } ?: all.first()

    fun buildOfflineReply(
        scenarioId: String,
        userMessage: String,
        level: CefrLevel,
        supportLanguage: SupportLanguage,
        turnSeed: Int = 0,
    ): TutorReply {
        val spec = byId(scenarioId)
        val check = DeterministicGermanChecker.evaluate(userMessage, level, supportLanguage)
        val lower = userMessage.lowercase()
        val chosenReply = when {
            lower.contains("rechnung") || lower.contains("zahlen") || lower.contains("kosten") ->
                if (spec.id == "Ordering Food") "Natürlich! Ich bringe die Rechnung sofort. Bar oder mit Karte?"
                else spec.offlineReplies.last()
            lower.contains("danke") || lower.contains("tschüss") || lower.contains("auf wiedersehen") ->
                when (spec.id) {
                    "Job Interview", "Hotel Reservation", "Ordering Food", "Shopping" ->
                        "Vielen Dank! Ich wünsche Ihnen noch einen sehr schönen Tag."
                    else -> "Sehr gern! Bis bald und viel Erfolg weiter beim Deutschlernen."
                }
            lower.contains("hallo") || lower.contains("guten") ->
                spec.offlineReplies.first()
            else -> {
                val idx = ((turnSeed.coerceAtLeast(0)) + lower.length) % spec.offlineReplies.size
                spec.offlineReplies[idx]
            }
        }
        val modeNote = when (supportLanguage) {
            SupportLanguage.EN -> "[${spec.labelEn}] Offline Rule Tutor: ${check.feedback}"
            SupportLanguage.AZ -> "[${spec.labelAz}] Oflayn Qayda Müəllimi: ${check.feedback}"
            SupportLanguage.TR -> "[${spec.labelTr}] Çevrimdışı Kural Öğretmeni: ${check.feedback}"
        }
        return TutorReply(
            text = chosenReply,
            correctionNote = modeNote,
            providerUsed = "Offline Rule Tutor · ${spec.labelEn}",
        )
    }
}
