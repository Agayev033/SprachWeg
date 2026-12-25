package com.example.data.exams

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

data class ExamQuestionItem(
    val id: String,
    val board: String,
    val cefrLevel: String,
    val skill: String,
    val prompt: String,
    val options: List<String>,
    val correctIndex: Int,
    val explanation: String = "",
    val packTitle: String = "Built-in Bank",
)

data class OfficialGoetheLink(
    val level: String,
    val title: String,
    val subtitle: String,
    val url: String,
)

data class ExamPackBundle(
    val id: String,
    val title: String,
    val cefrLevel: String,
    val description: String,
    val sizeBytes: Long,
    val questions: List<ExamQuestionItem>,
)

object ExamPackCodec {

    fun parseJsonPack(rawJson: String, fallbackPackTitle: String = "Imported Exam Pack"): Result<List<ExamQuestionItem>> =
        runCatching {
            val root = rawJson.trim()
            val items = mutableListOf<ExamQuestionItem>()
            val array: JSONArray
            val defaultTitle: String
            if (root.startsWith("{")) {
                val obj = JSONObject(root)
                defaultTitle = obj.optString("title", fallbackPackTitle).ifBlank { fallbackPackTitle }
                array = obj.optJSONArray("questions")
                    ?: throw IllegalArgumentException("JSON object must contain a 'questions' array.")
            } else {
                defaultTitle = fallbackPackTitle
                array = JSONArray(root)
            }
            for (i in 0 until array.length()) {
                val q = array.getJSONObject(i)
                val prompt = q.optString("prompt").trim()
                val optionsArr = q.optJSONArray("options") ?: continue
                val options = (0 until optionsArr.length()).mapNotNull { idx ->
                    optionsArr.optString(idx).trim().takeIf { it.isNotEmpty() }
                }
                val correct = q.optInt("correctIndex", 0)
                if (prompt.isBlank() || options.size < 2 || correct !in options.indices) continue
                items += ExamQuestionItem(
                    id = q.optString("id", "${defaultTitle.hashCode()}_$i"),
                    board = q.optString("board", "Goethe").ifBlank { "Goethe" },
                    cefrLevel = q.optString("cefrLevel", "A1").uppercase().ifBlank { "A1" },
                    skill = q.optString("skill", "Lesen").ifBlank { "Lesen" },
                    prompt = prompt,
                    options = options,
                    correctIndex = correct,
                    explanation = q.optString("explanation", ""),
                    packTitle = q.optString("packTitle", defaultTitle).ifBlank { defaultTitle },
                )
            }
            if (items.isEmpty()) {
                throw IllegalArgumentException("No valid exam questions found in JSON.")
            }
            items
        }

    fun toJsonPack(id: String, title: String, level: String, questions: List<ExamQuestionItem>): String {
        val root = JSONObject()
        root.put("id", id)
        root.put("title", title)
        root.put("cefrLevel", level)
        root.put("license", "Original SprachWeg practice database — not copied from official Goethe-Institut exams.")
        val arr = JSONArray()
        questions.forEach { q ->
            arr.put(
                JSONObject().apply {
                    put("id", q.id)
                    put("board", q.board)
                    put("cefrLevel", q.cefrLevel)
                    put("skill", q.skill)
                    put("prompt", q.prompt)
                    put("options", JSONArray(q.options))
                    put("correctIndex", q.correctIndex)
                    put("explanation", q.explanation)
                }
            )
        }
        root.put("questions", arr)
        return root.toString(2)
    }
}

object SeedExamBank {

    val officialGoetheLinks: List<OfficialGoetheLink> = listOf(
        OfficialGoetheLink(
            level = "A1–C2",
            title = "Goethe-Institut Official Practice Hub",
            subtitle = "All official Modellsätze, audio MP3s, and digital exam trainers",
            url = "https://www.goethe.de/de/spr/kup/prf/prf.html",
        ),
        OfficialGoetheLink(
            level = "A1",
            title = "Goethe-Zertifikat A1: Start Deutsch 1",
            subtitle = "Official free Modellsatz PDF & Listening audio on goethe.de",
            url = "https://www.goethe.de/de/spr/kup/prf/prf/gzsd1.html",
        ),
        OfficialGoetheLink(
            level = "B1",
            title = "Goethe-Zertifikat B1 Modellsätze",
            subtitle = "Official Lesen, Hören, Schreiben & Sprechen exam sets",
            url = "https://www.goethe.de/de/spr/kup/prf/prf/gzb1.html",
        ),
        OfficialGoetheLink(
            level = "B2",
            title = "Goethe-Zertifikat B2 Modellsätze",
            subtitle = "Official upper-intermediate practice PDFs & speaking videos",
            url = "https://www.goethe.de/de/spr/kup/prf/prf/gzb2.html",
        ),
        OfficialGoetheLink(
            level = "A1–C1",
            title = "telc Official Mock Tests & Portal",
            subtitle = "Widely accepted alternative for work, Beruf, healthcare & citizenship",
            url = "https://www.telc.net/",
        ),
        OfficialGoetheLink(
            level = "A2–B1",
            title = "DTZ Official (g.a.s.t. / BAMF)",
            subtitle = "Free Deutsch-Test für Zuwanderer model tests & audio for integration",
            url = "https://www.gast.de/dtz",
        ),
        OfficialGoetheLink(
            level = "A1–C2",
            title = "ÖSD Official Modellprüfungen",
            subtitle = "Austrian/D-A-CH German exams recognized across Germany, Austria & Switzerland",
            url = "https://www.osd.at/",
        ),
        OfficialGoetheLink(
            level = "B2–C1",
            title = "TestDaF Digital Sample Tasks",
            subtitle = "University admission exam prep (higher academic bar for German unis)",
            url = "https://www.testdaf.de/de/teilnehmende/der-digitale-testdaf/vorbereitung-auf-den-digitalen-testdaf/beispielaufgaben-zum-digitalen-testdaf/",
        ),
        OfficialGoetheLink(
            level = "Anki",
            title = "AnkiWeb Shared German / Goethe Decks",
            subtitle = "Community-made .apkg decks (not official Goethe files) — import in Flashcards",
            url = "https://ankiweb.net/shared/decks",
        ),
    )

    val builtInCoreQuestions: List<ExamQuestionItem> = listOf(
        // A1
        ExamQuestionItem("a1_l1", "Goethe", "A1", "Lesen", "Schild am Bahnhof: 'Rauchen verboten.' Was bedeutet das?", listOf("Rauchen ist erlaubt", "Man darf hier nicht rauchen", "Hier gibt es Zigaretten"), 1, "'verboten' means prohibited/not allowed."),
        ExamQuestionItem("a1_l2", "Goethe", "A1", "Lesen", "Anzeige: 'Bäckerei öffnet Montag bis Samstag ab 7 Uhr.' Wann ist sie geschlossen?", listOf("Am Montag um 8 Uhr", "Am Sonntag", "Am Samstag um 10 Uhr"), 1, "Only Monday to Saturday are listed; Sunday is closed."),
        ExamQuestionItem("a1_h1", "Goethe", "A1", "Hören", "Ansage: 'Der ICE nach München fährt heute von Gleis 7 ab.'", listOf("Gleis 4", "Gleis 7", "Gleis 10"), 1, "Platform 7 is announced."),
        ExamQuestionItem("a1_h2", "Goethe", "A1", "Hören", "Dialog: 'Ich möchte einen Termin am Freitagvormittag.'", listOf("Abends", "Morgens/Vormittags", "Am Wochenende"), 1, "'Vormittag' means late morning."),
        ExamQuestionItem("a1_w1", "Goethe", "A1", "Schreiben", "Formelle Anrede in einer E-Mail an eine unbekannte Person:", listOf("Hey Chef!", "Sehr geehrte Damen und Herren,", "Hallo du,"), 1, "Standard polite formal opening."),
        ExamQuestionItem("a1_s1", "Goethe", "A1", "Sprechen", "Wie bittet man höflich um Wiederholung?", listOf("Was?", "Könnten Sie das bitte wiederholen?", "Sag nochmal."), 1, "Polite request with Konjunktiv II 'Könnten Sie...'."),
        // A2
        ExamQuestionItem("a2_l1", "Goethe", "A2", "Lesen", "E-Mail: 'Können wir unseren Termin auf Dienstag verschieben?'", listOf("Der Termin wird abgesagt", "Ein neuer Tag wird vorgeschlagen", "Der Termin findet heute statt"), 1, "'verschieben auf' means postpone/reschedule to."),
        ExamQuestionItem("a2_h1", "Goethe", "A2", "Hören", "Durchsage: 'Fahrgäste nach Frankfurt müssen in Bonn umsteigen.'", listOf("Direktzug ohne Halt", "In Bonn den Zug wechseln", "Der Zug fährt nicht nach Frankfurt"), 1, "'umsteigen' means transfer trains."),
        ExamQuestionItem("a2_w1", "Goethe", "A2", "Schreiben", "Höflicher Schlussgruß im Geschäftsbrief:", listOf("Tschüss!", "Bis gleich", "Mit freundlichen Grüßen"), 2, "Standard formal closing."),
        ExamQuestionItem("a2_s1", "Goethe", "A2", "Sprechen", "Wie fragt man nach einem gemeinsamen Termin?", listOf("Hast du am Donnerstag um 18 Uhr Zeit?", "Donnerstag 18 Uhr ich gehe.", "Wann du?"), 0, "Natural polite yes/no question."),
        // B1
        ExamQuestionItem("b1_l1", "Goethe", "B1", "Lesen", "Artikel: 'Viele Arbeitnehmer schätzen Homeoffice, vermissen jedoch den direkten Austausch.'", listOf("Alle lehnen Homeoffice ab", "Es gibt Vorteile und Nachteile", "Niemand kommuniziert im Büro"), 1, "'jedoch' introduces a contrast/drawback."),
        ExamQuestionItem("b1_h1", "Goethe", "B1", "Hören", "Radio: 'Wegen Bauarbeiten ist die Straße noch bis Ende Mai gesperrt.'", listOf("Die Straße ist frei", "Sie bleibt bis Ende Mai geschlossen", "Bauarbeiten beginnen im Juni"), 1, "'gesperrt' means closed/blocked."),
        ExamQuestionItem("b1_w1", "Goethe", "B1", "Schreiben", "Welche Struktur passt in einen B1-Meinungstext?", listOf("Meiner Meinung nach ist das sinnvoll, weil ...", "Ich gut finden weil ...", "Ist egal mir."), 0, "Connector 'weil' pushes verb to the end."),
        ExamQuestionItem("b1_s1", "Goethe", "B1", "Sprechen", "Wie stimmt man einem Vorschlag diplomatisch zu?", listOf("Das ist ein guter Vorschlag, dem ich zustimme.", "Nein, falsch.", "Mach allein."), 0, "Formal agreement expression."),
        // B2
        ExamQuestionItem("b2_l1", "Goethe", "B2", "Lesen", "Kommentar: 'Obwohl die Digitalisierung steigt, bleibt der persönliche Dialog zentral.'", listOf("Digitalisierung ersetzt Dialoge", "Trotz Digitalisierung bleibt Austausch wichtig", "Dialoge sind veraltet"), 1, "Concessive clause with 'obwohl'."),
        ExamQuestionItem("b2_h1", "Goethe", "B2", "Hören", "Interview: 'Die Reform wurde verschoben, da noch wichtige Finanzierungsfragen offen sind.'", listOf("Die Finanzierung ist vollständig geklärt", "Offene Kostenfragen verzögern die Reform", "Die Reform ist bereits abgeschlossen"), 1, "Causal 'da' explains the delay."),
        ExamQuestionItem("b2_w1", "Goethe", "B2", "Schreiben", "Passende Überleitung zu einem Gegenargument:", listOf("Andererseits sollte man jedoch bedenken, dass ...", "Und auch noch so ...", "Weil aber egal ..."), 0, "Academic/B2 contrastive transition."),
        ExamQuestionItem("b2_s1", "Goethe", "B2", "Sprechen", "Wie wägt man zwei Optionen in einer Diskussion ab?", listOf("Einerseits spart man Zeit, andererseits entstehen höhere Kosten.", "Alles ist gleich.", "Ich weiß nicht."), 0, "'einerseits ... andererseits' pairs pros and cons."),
        // C1 / C2
        ExamQuestionItem("c1_l1", "Goethe", "C1", "Lesen", "Text: 'Die Studie erhebt keinen Anspruch auf Vollständigkeit, liefert jedoch tragfähige Hinweise.'", listOf("Die Studie gilt als endgültiger Beweis", "Sie ist nicht lückenlos, aber aussagekräftig", "Sie enthält keinerlei Daten"), 1, "'tragfähige Hinweise' means reliable/solid indications."),
        ExamQuestionItem("c2_l1", "Goethe", "C2", "Lesen", "Feuilleton: 'Hinter der scheinbaren Nüchternheit verbirgt sich eine subtile Gesellschaftskritik.'", listOf("Der Text ist völlig kritikfrei", "Der sachliche Ton trägt eine feine Kritik in sich", "Die Autorin schreibt aggressiv"), 1, "'scheinbare Nüchternheit' = apparent sobriety/neutrality."),
    )

    // Downloadable/installable original Goethe-style practice database packs (stored locally as JSON in filesDir/exam_packs/)
    val downloadablePacks: List<ExamPackBundle> = listOf(
        ExamPackBundle(
            id = "exam_pack_goethe_a1_a2",
            title = "Goethe-Style A1–A2 Full Drill DB",
            cefrLevel = "A1–A2",
            description = "16 original Lesen, Hören, Schreiben & Sprechen exam drills with explanations (offline JSON).",
            sizeBytes = 6_400L,
            questions = listOf(
                ExamQuestionItem("pa1_1", "Goethe", "A1", "Lesen", "Notiz an der Tür: 'Bin um 15 Uhr zurück. Bitte klingeln Sie nebenan.'", listOf("Die Person ist sofort da", "Man soll beim Nachbarn klingeln", "Die Tür bleibt die ganze Woche zu"), 1, "'nebenan' means next door."),
                ExamQuestionItem("pa1_2", "Goethe", "A1", "Lesen", "Einladung: 'Wir grillen am Samstag im Garten. Bring bitte Salat mit!'", listOf("Der Gast soll Salat mitbringen", "Man trifft sich im Restaurant", "Die Party ist am Sonntag"), 0, "'mitbringen' = bring along."),
                ExamQuestionItem("pa1_3", "Goethe", "A1", "Hören", "Ansage: 'Ihr Flug nach Wien hat 20 Minuten Verspätung.'", listOf("Der Flug ist pünktlich", "Der Flug startet 20 Minuten später", "Der Flug wurde gestrichen"), 1, "'Verspätung' = delay."),
                ExamQuestionItem("pa1_4", "Goethe", "A1", "Hören", "Gespräch: 'Die Apotheke liegt direkt gegenüber vom Supermarkt.'", listOf("Neben dem Bahnhof", "Auf der anderen Straßenseite vom Supermarkt", "Weit außerhalb der Stadt"), 1, "'gegenüber von' = across from."),
                ExamQuestionItem("pa1_5", "Goethe", "A1", "Schreiben", "Welche Frage gehört in eine Hotel-Anfrage?", listOf("Haben Sie vom 10. bis 12. Mai ein Doppelzimmer frei?", "Wo ist mein Buch?", "Ich fahre Fahrrad."), 0, "Standard booking inquiry."),
                ExamQuestionItem("pa1_6", "Goethe", "A1", "Sprechen", "Wie stellt man seinen Beruf auf A1 vor?", listOf("Ich arbeite als Ingenieurin bei einer Firma.", "Beruf ich machen gut.", "Arbeiten gestern ich."), 0, "'als + Beruf' has no article."),
                ExamQuestionItem("pa1_7", "Goethe", "A1", "Lesen", "Fahrplan: 'Abfahrt 08:15, Ankunft 09:05.' Wie lange dauert die Fahrt?", listOf("35 Minuten", "50 Minuten", "65 Minuten"), 1, "From 08:15 to 09:05 is 50 minutes."),
                ExamQuestionItem("pa1_8", "Goethe", "A1", "Schreiben", "Kurzmitteilung: Sie kommen später. Welcher Satz passt?", listOf("Es tut mir leid, ich komme zehn Minuten später.", "Ich habe schon gegessen.", "Wie heißt du?"), 0, "Polite apology and ETA."),
                ExamQuestionItem("pa2_1", "Goethe", "A2", "Lesen", "Wohnungsanzeige: '2-Zimmer-Wohnung, warm 780 €, ab sofort frei, ohne Haustiere.'", listOf("Hunde sind erlaubt", "Nebenkosten sind im Preis enthalten", "Erst ab nächstem Jahr frei"), 1, "'warm' includes heating/utilities."),
                ExamQuestionItem("pa2_2", "Goethe", "A2", "Lesen", "Kursinfo: 'Anmeldung bis spätestens Mittwoch im Sekretariat.'", listOf("Man kann sich jederzeit anmelden", "Mittwoch ist die letzte Frist", "Das Sekretariat ist nur sonntags offen"), 1, "'bis spätestens' = by the latest."),
                ExamQuestionItem("pa2_3", "Goethe", "A2", "Hören", "Mailbox: 'Rufen Sie mich bitte morgen nach 14 Uhr zurück.'", listOf("Morgens anrufen", "Nach 14 Uhr zurückrufen", "Eine Postkarte senden"), 1, "'zurückrufen' = call back."),
                ExamQuestionItem("pa2_4", "Goethe", "A2", "Hören", "Wetterbericht: 'Im Süden regnet es stark, im Norden bleibt es sonnig.'", listOf("Überall scheint die Sonne", "Im Norden ist es schön, im Süden nass", "Es schneit im Norden"), 1, "South = heavy rain; North = sunny."),
                ExamQuestionItem("pa2_5", "Goethe", "A2", "Schreiben", "Welche Verbstellung ist richtig?", listOf("Ich bleibe zu Hause, weil ich krank bin.", "Ich bleibe zu Hause, weil ich bin krank.", "Ich zu Hause bleibe, weil krank."), 0, "Subordinate clause with 'weil' sends verb to end."),
                ExamQuestionItem("pa2_6", "Goethe", "A2", "Sprechen", "Wie reagiert man auf eine Einladung zum Geburtstag?", listOf("Vielen Dank für die Einladung! Ich komme sehr gern.", "Warum hast du Geburtstag?", "Nein danke immer."), 0, "Warm acceptance phrasing."),
                ExamQuestionItem("pa2_7", "Goethe", "A2", "Lesen", "Hinweis im Museum: 'Fotografieren ohne Blitz ist gestattet.'", listOf("Fotos sind komplett verboten", "Man darf ohne Blitz fotografieren", "Nur Videos sind erlaubt"), 1, "'gestattet' = permitted."),
                ExamQuestionItem("pa2_8", "Goethe", "A2", "Schreiben", "Formelle Bitte um Information:", listOf("Könnten Sie mir bitte weitere Informationen zusenden?", "Gib mir Infos!", "Schreib schnell."), 0, "Polite formal request."),
            ),
        ),
        ExamPackBundle(
            id = "exam_pack_goethe_b1_b2",
            title = "Goethe-Style B1–B2 Full Drill DB",
            cefrLevel = "B1–B2",
            description = "12 original B1/B2 exam drills covering workplace, media, argumentation & listening (offline JSON).",
            sizeBytes = 5_800L,
            questions = listOf(
                ExamQuestionItem("pb1_1", "Goethe", "B1", "Lesen", "Leserbrief: 'Öffentliche Verkehrsmittel müssen günstiger werden, damit mehr Menschen umsteigen.'", listOf("Autos sollen teurer verkauft werden", "Niedrigere Preise könnten mehr Fahrgäste anziehen", "Züge sollen abgeschafft werden"), 1, "'damit' expresses purpose."),
                ExamQuestionItem("pb1_2", "Goethe", "B1", "Lesen", "Ratgeber: 'Machen Sie beim Lernen regelmäßig Pausen, sonst sinkt die Konzentration.'", listOf("Pausen verbessern die Konzentration", "Man soll acht Stunden ohne Pause lernen", "Pausen schaden dem Gedächtnis"), 0, "'sonst' = otherwise."),
                ExamQuestionItem("pb1_3", "Goethe", "B1", "Hören", "Interview: 'Ehrenamtliche Arbeit macht Spaß und man lernt neue Leute kennen.'", listOf("Freiwilligenarbeit lohnt sich sozial", "Niemand möchte helfen", "Ehrenamt ist nur für Rentner"), 0, "Highlights social benefits of volunteering."),
                ExamQuestionItem("pb1_4", "Goethe", "B1", "Schreiben", "Wie entschuldigt man sich professionell für eine Verspätung?", listOf("Ich bitte vielmals um Entschuldigung für die Verzögerung.", "Pech gehabt, Stau!", "Sorry bin spät."), 0, "Professional formal apology."),
                ExamQuestionItem("pb1_5", "Goethe", "B1", "Sprechen", "Wie fasst man eine Präsentation kurz zusammen?", listOf("Zusammenfassend lässt sich sagen, dass ...", "Fertig jetzt.", "Ich lesen Text."), 0, "Clean conclusion marker."),
                ExamQuestionItem("pb1_6", "Goethe", "B1", "Lesen", "Satzergänzung: 'Er fährt mit dem Rad zur Arbeit, ___ es leicht regnet.'", listOf("obwohl", "deshalb", "sondern"), 0, "'obwohl' introduces a concession."),
                ExamQuestionItem("pb2_1", "Goethe", "B2", "Lesen", "Essay: 'KI-Systeme können Routineaufgaben beschleunigen, ersetzen jedoch kein kritisches Urteilsvermögen.'", listOf("KI übernimmt alle Entscheidungen", "KI hilft bei Routine, Urteilskraft bleibt menschlich", "Menschen brauchen keine Werkzeuge"), 1, "Balanced B2 claim."),
                ExamQuestionItem("pb2_2", "Goethe", "B2", "Lesen", "Welche Formulierung drückt eine indirekte Rede / Distanz aus?", listOf("Laut Bericht sollen die Kosten sinken.", "Die Kosten sinken sicher.", "Ich kaufe das."), 0, "'sollen' conveys reported information."),
                ExamQuestionItem("pb2_3", "Goethe", "B2", "Hören", "Debatte: 'Ein Teil der Bürger befürchtet höhere Mieten, während andere auf neue Arbeitsplätze hoffen.'", listOf("Alle sind derselben Meinung", "Es gibt sowohl Sorgen als auch Erwartungen", "Es wurden keine Wohnungen geplant"), 1, "'während' contrasts two viewpoints."),
                ExamQuestionItem("pb2_4", "Goethe", "B2", "Schreiben", "Nomen-Verb-Verbindung in formellem Stil:", listOf("eine Entscheidung treffen", "eine Entscheidung machen", "eine Entscheidung laufen"), 0, "Correct collocation is 'eine Entscheidung treffen'."),
                ExamQuestionItem("pb2_5", "Goethe", "B2", "Sprechen", "Wie hakt man in einer Diskussion höflich nach?", listOf("Darf ich fragen, wie Sie das in der Praxis umsetzen würden?", "Das ergibt keinen Sinn!", "Hör auf zu reden."), 0, "Constructive follow-up question."),
                ExamQuestionItem("pb2_6", "Goethe", "B2", "Lesen", "Bedeutung von 'unabdingbar':", listOf("verzichtbar", "unbedingt notwendig", "unbekannt"), 1, "'unabdingbar' = indispensable/essential."),
            ),
        ),
        ExamPackBundle(
            id = "exam_pack_goethe_c1_c2",
            title = "Goethe-Style C1–C2 Advanced DB",
            cefrLevel = "C1–C2",
            description = "8 original academic reading, nuance & register drills for C1/C2 learners (offline JSON).",
            sizeBytes = 4_200L,
            questions = listOf(
                ExamQuestionItem("pc1_1", "Goethe", "C1", "Lesen", "Akademischer Text: 'Es gilt abzuwägen, inwiefern Effizienzgewinne mit Datenschutzinteressen vereinbar sind.'", listOf("Datenschutz wird ignoriert", "Man muss Effizienz und Datenschutz sorgfältig gegeneinander prüfen", "Es gibt keine Risiken"), 1, "'abwägen' = weigh carefully."),
                ExamQuestionItem("pc1_2", "Goethe", "C1", "Lesen", "Was bedeutet 'etwas in Kauf nehmen'?", listOf("etwas sofort kaufen", "einen Nachteil bewusst akzeptieren", "etwas verbieten"), 1, "Idiom meaning accept a drawback."),
                ExamQuestionItem("pc1_3", "Goethe", "C1", "Hören", "Vortrag: 'Ungeachtet früherer Rückschläge bleibt die Forschung vielversprechend.'", listOf("Trotz früherer Probleme gibt es gute Aussichten", "Wegen der Probleme wurde die Forschung beendet", "Es gab nie Rückschläge"), 0, "'ungeachtet' + Genitiv = regardless of."),
                ExamQuestionItem("pc1_4", "Goethe", "C1", "Schreiben", "Welche Konjunktion passt mit Genitiv?", listOf("angesichts der aktuellen Entwicklung", "angesichts die aktuelle Entwicklung", "weil der Entwicklung"), 0, "'angesichts' requires genitive."),
                ExamQuestionItem("pc2_1", "Goethe", "C2", "Lesen", "Essay: 'Sein Stil zeichnet sich durch lakonische Präzision aus.'", listOf("Er schreibt extrem weitschweifig", "Er formuliert knapp und treffend", "Seine Texte sind unverständlich"), 1, "'lakonisch' = terse, concise."),
                ExamQuestionItem("pc2_2", "Goethe", "C2", "Sprechen", "Gehobene Relativierung einer These:", listOf("Dies trifft indes nur unter der Prämisse zu, dass ...", "Das stimmt vielleicht irgendwie.", "Naja, egal."), 0, "C2 scholarly hedging."),
                ExamQuestionItem("pc2_3", "Goethe", "C2", "Lesen", "Welche Bedeutung hat 'vorbehaltlich einer Prüfung'?", listOf("ohne jede Prüfung", "unter der Bedingung, dass noch geprüft wird", "nach abgelehnter Prüfung"), 1, "'vorbehaltlich' = subject to."),
                ExamQuestionItem("pc2_4", "Goethe", "C2", "Schreiben", "Idiomatische Wendung für 'klare Konsequenzen haben':", listOf("weitreichende Konsequenzen nach sich ziehen", "Konsequenzen wegwerfen", "Konsequenzen gehen"), 0, "Elevated C2 collocation."),
            ),
        ),
        ExamPackBundle(
            id = "exam_pack_telc_dtz_a2_b1",
            title = "telc / DTZ Integration & Beruf DB",
            cefrLevel = "A2–B1",
            description = "12 original Bürgeramt, housing, health, job application & announcement drills (telc/DTZ style).",
            sizeBytes = 5_400L,
            questions = listOf(
                ExamQuestionItem("tdtz_1", "TELC", "B1", "Lesen", "Bescheid: 'Ihr Antrag auf Verlängerung wird bearbeitet. Bitte reichen Sie die Meldebescheinigung nach.'", listOf("Der Antrag wurde sofort abgelehnt", "Es fehlt noch ein Dokument zur Bearbeitung", "Man muss nichts weiter tun"), 1, "'nachreichen' means submit a missing document later."),
                ExamQuestionItem("tdtz_2", "DTZ", "B1", "Lesen", "Wohnungsinfo: 'Der Sperrmüll wird am kommenden Montag ab 6 Uhr abgeholt.'", listOf("Man soll den Sperrmüll erst am Dienstag rausstellen", "Die Abholung startet Montag früh ab 6 Uhr", "Sperrmüll wird gar nicht abgeholt"), 1, "Pickup begins Monday from 6 a.m."),
                ExamQuestionItem("tdtz_3", "TELC", "B1", "Hören", "Ansage Praxis: 'Ohne Überweisung Ihres Hausarztes können wir leider keinen Termin vergeben.'", listOf("Man braucht zuerst eine Überweisung vom Hausarzt", "Man kann spontan ohne Dokumente kommen", "Die Praxis ist dauerhaft geschlossen"), 0, "'Überweisung' = referral note from a GP."),
                ExamQuestionItem("tdtz_4", "DTZ", "A2", "Hören", "Mailbox: 'Das Bürgeramt ist mittwochs nur nach vorheriger Terminvereinbarung geöffnet.'", listOf("Mittwochs braucht man einen Termin", "Mittwochs kann man immer ohne Termin kommen", "Mittwochs ist geschlossen"), 0, "'vorherige Terminvereinbarung' = advance appointment."),
                ExamQuestionItem("tdtz_5", "TELC", "B1", "Schreiben", "Beschwerde/Bitte an den Vermieter:", listOf("Seit gestern funktioniert die Heizung in meiner Wohnung nicht. Ich bitte um schnelle Reparatur.", "Heizung kaputt, mach schnell!", "Hallo, Wetter ist kalt."), 0, "Clear, polite formal tenant request."),
                ExamQuestionItem("tdtz_6", "DTZ", "B1", "Schreiben", "Entschuldigung für den Sprachkurs:", listOf("Leider kann ich heute wegen Krankheit nicht am Kurs teilnehmen.", "Ich habe keine Lust heute.", "Bis irgendwann."), 0, "Standard polite absence message."),
                ExamQuestionItem("tdtz_7", "TELC", "B1", "Sprechen", "Gemeinsam etwas planen (telc Teil 3):", listOf("Wie wäre es, wenn wir uns am Samstag um 15 Uhr am Bahnhof treffen?", "Samstag ich gehe allein.", "Egal."), 0, "Polite collaborative proposal using Konjunktiv II."),
                ExamQuestionItem("tdtz_8", "DTZ", "A2", "Sprechen", "Im Vorstellungsgespräch über Erfahrung sprechen:", listOf("In meinem Heimatland habe ich drei Jahre im Verkauf gearbeitet.", "Arbeiten viel gut.", "Ich kenne nichts."), 0, "Natural Perfekt phrasing for past work."),
                ExamQuestionItem("tdtz_9", "TELC", "B1", "Lesen", "Arbeitsvertrag: 'Während der sechsmonatigen Probezeit gilt eine verkürzte Kündigungsfrist von zwei Wochen.'", listOf("Nach zwei Wochen ist man sofort festangestellt", "In der Probezeit kann man mit zwei Wochen Frist kündigen", "Es gibt keine Kündigungsfrist"), 1, "Shortened notice period applies during probation."),
                ExamQuestionItem("tdtz_10", "DTZ", "B1", "Lesen", "Krankenkasse: 'Senden Sie die Arbeitsunfähigkeitsbescheinigung innerhalb von drei Werktagen ein.'", listOf("Man hat drei Monate Zeit", "Die Krankmeldung muss binnen drei Werktagen vorliegen", "Sie wird nur im Urlaub benötigt"), 1, "'innerhalb von drei Werktagen' = within 3 working days."),
                ExamQuestionItem("tdtz_11", "TELC", "A2", "Hören", "Durchsage Supermarkt: 'Liebe Kundinnen und Kunden, an Kasse drei öffnet eine weitere Mitarbeiterin.'", listOf("Kasse drei wird geschlossen", "Man kann jetzt auch an Kasse drei bezahlen", "Der Markt schließt sofort"), 1, "An extra checkout is opening."),
                ExamQuestionItem("tdtz_12", "DTZ", "B1", "Sprechen", "Rückfrage beim Amt:", listOf("Könnten Sie bitte notieren, welche Unterlagen ich beim nächsten Termin brauche?", "Gib Liste.", "Ich verstehe nie."), 0, "Courteous clarification request."),
            ),
        ),
        ExamPackBundle(
            id = "exam_pack_oesd_b1_b2",
            title = "ÖSD / D-A-CH Exam DB (B1–B2)",
            cefrLevel = "B1–B2",
            description = "10 original drills with Austrian, Swiss & German standard variants (ÖSD Zertifikat B1/B2 style).",
            sizeBytes = 4_800L,
            questions = listOf(
                ExamQuestionItem("oesd_1", "ÖSD", "B1", "Lesen", "Hinweisschild (Wien): 'Bitte benützen Sie den Lift oder die Stiege rechts.' Was ist 'die Stiege'?", listOf("Die Treppe", "Der Ausgang", "Der Parkplatz"), 0, "Austrian standard word 'die Stiege' = German 'die Treppe'."),
                ExamQuestionItem("oesd_2", "ÖSD", "B1", "Lesen", "Info (Zürich): 'Velos bitte nur in den markierten Feldern abstellen.' Was sind 'Velos'?", listOf("Autos", "Fahrräder", "Kinderwagen"), 1, "Swiss standard 'das Velo' = bicycle."),
                ExamQuestionItem("oesd_3", "ÖSD", "B1", "Hören", "Gespräch: 'Nach meiner Matura möchte ich an der Uni Wien Jus studieren.' Was bedeutet 'Matura'?", listOf("Führerschein", "Hochschulreife / Abitur", "Mietvertrag"), 1, "'die Matura' (AT/CH) = 'das Abitur' (DE)."),
                ExamQuestionItem("oesd_4", "ÖSD", "B1", "Lesen", "Nachricht: 'Ich komme im Jänner für eine Woche nach Graz.' Welcher Monat ist gemeint?", listOf("Juni", "Januar", "Juli"), 1, "Austrian 'Jänner' = 'Januar'."),
                ExamQuestionItem("oesd_5", "ÖSD", "B2", "Lesen", "Anzeige: 'Wir ersuchen um telefonische Voranmeldung für allfällige Rückfragen.'", listOf("Man soll vorher anrufen, falls Fragen bestehen", "Anrufe sind verboten", "Es gibt keine Termine"), 0, "'allfällig' = possible / if any (AT/CH formal)."),
                ExamQuestionItem("oesd_6", "ÖSD", "B2", "Schreiben", "Formelle Einleitung in Österreich/Deutschland:", listOf("Sehr geehrte Damen und Herren, bezugnehmend auf Ihr Inserat...", "Servus alle!", "Hallo Chef, ich will Job."), 0, "Standard formal opener accepted across D-A-CH."),
                ExamQuestionItem("oesd_7", "ÖSD", "B2", "Hören", "Nachrichten: 'Ein halbes Jahr nach Beginn der Karenz kehrt sie in Teilzeit zurück.'", listOf("Elternzeit", "Kündigung", "Studium"), 0, "Austrian 'die Karenz' = parental leave ('Elternzeit')."),
                ExamQuestionItem("oesd_8", "ÖSD", "B1", "Sprechen", "Höfliche Zustimmung im Prüfungsgespräch:", listOf("Da gebe ich Ihnen völlig recht, außerdem sollte man...", "Stimmt halt.", "Mir egal."), 0, "Structured B1/B2 discussion turn."),
                ExamQuestionItem("oesd_9", "ÖSD", "B2", "Lesen", "Text (Schweiz): 'Parkieren ist auf dem gesamten Gelände untersagt.'", listOf("Spazieren ist verboten", "Das Abstellen von Autos ist verboten", "Fahrradfahren ist Pflicht"), 1, "Swiss 'parkieren' = 'parken'."),
                ExamQuestionItem("oesd_10", "ÖSD", "B2", "Schreiben", "Überleitung für ein Gegenbeispiel:", listOf("Demgegenüber zeigt sich in der Praxis jedoch, dass...", "Und dann halt...", "Aber nein."), 0, "Polished B2 formal contrast."),
            ),
        ),
        ExamPackBundle(
            id = "exam_pack_testdaf_c1",
            title = "TestDaF & DSH University DB",
            cefrLevel = "B2–C1",
            description = "10 original academic reading, chart description & thesis-evaluation drills (university admission level).",
            sizeBytes = 5_200L,
            questions = listOf(
                ExamQuestionItem("tdf_1", "TestDaF", "C1", "Lesen", "Grafikbeschreibung: 'Der Anteil ausländischer Studierender verzeichnete zwischen 2019 und 2024 einen kontinuierlichen Anstieg.'", listOf("Der Anteil sank stetig", "Der Anteil nahm gleichmäßig zu", "Der Anteil blieb komplett gleich"), 1, "'kontinuierlicher Anstieg' = steady increase."),
                ExamQuestionItem("tdf_2", "TestDaF", "C1", "Lesen", "Studie: 'Die vorliegenden Befunde lassen sich nicht monokausal auf den Preis zurückführen.'", listOf("Der Preis ist allein schuld", "Es gibt mehrere Ursachen, nicht nur den Preis", "Preise spielen keinerlei Rolle"), 1, "'nicht monokausal' = multiple factors involved."),
                ExamQuestionItem("tdf_3", "TestDaF", "C1", "Schreiben", "Wissenschaftliche Einleitung zu einer Grafik:", listOf("Die vorliegende Grafik veranschaulicht die Entwicklung von...", "Hier sieht man so Zahlen.", "Das Bild ist bunt."), 0, "Classic TestDaF Schriftlicher Ausdruck opener."),
                ExamQuestionItem("tdf_4", "TestDaF", "C1", "Schreiben", "Gegenargumentation mit Konjunktion:", listOf("Demgegenüber ist einzuwenden, dass der hohe Zeitaufwand...", "Aber nein weil...", "Und sonst noch was."), 0, "Elevated academic rebuttal formula."),
                ExamQuestionItem("tdf_5", "TestDaF", "C1", "Hören", "Vorlesung: 'Diese Hypothese hält einer empirischen Überprüfung nur bedingt stand.'", listOf("Sie ist hundertprozentig bewiesen", "Sie trifft nur eingeschränkt zu", "Sie wurde nie untersucht"), 1, "'nur bedingt standhalten' = holds up only partially."),
                ExamQuestionItem("tdf_6", "TestDaF", "C1", "Hören", "Institutsinfo: 'Die Abgabefrist bleibt bestehen, es sei denn, es liegt ein ärztliches Attest vor.'", listOf("Nur mit ärztlichem Attest ist eine Ausnahme möglich", "Die Frist wurde für alle gestrichen", "Atteste sind unzulässig"), 0, "'es sei denn' = unless."),
                ExamQuestionItem("tdf_7", "TestDaF", "B2", "Sprechen", "Einen Vorteil im Hochschulstudium gewichten:", listOf("Ausschlaggebend ist für mich vor allem, dass man selbstständig forscht.", "Ist halt gut.", "Weiß nicht."), 0, "High-register speaking marker."),
                ExamQuestionItem("tdf_8", "TestDaF", "C1", "Sprechen", "Eine Grafik kurz deuten:", listOf("Auffallend ist der deutliche Rückgang bei den Präsenzkursen ab 2020.", "Die Linie geht runter oder so.", "Zahlen sind viele."), 0, "Precise TestDaF speaking description."),
                ExamQuestionItem("tdf_9", "TestDaF", "C1", "Lesen", "Kommentar: 'Ungeachtet berechtigter Kritik bleibt die Digitalisierung im Hörsaal unabdingbar.'", listOf("Wegen der Kritik wird alles gestoppt", "Trotz Kritik gilt Digitalisierung als unverzichtbar", "Niemand kritisiert sie"), 1, "'ungeachtet' + Genitiv = regardless of."),
                ExamQuestionItem("tdf_10", "TestDaF", "C1", "Schreiben", "Welche Präposition fordert den Genitiv?", listOf("im Hinblick auf (+ Akk.) / angesichts (+ Gen.)", "mit (+ Gen.)", "nach (+ Gen.)"), 0, "'angesichts' requires the genitive case."),
            ),
        ),
    )

    fun packById(id: String): ExamPackBundle? = downloadablePacks.firstOrNull { it.id == id }
}

class ExamDatabaseManager(private val context: Context) {
    private fun packsDir(): File = File(context.filesDir, "exam_packs").apply { mkdirs() }

    suspend fun installBuiltInPack(bundle: ExamPackBundle): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            val out = File(packsDir(), "${bundle.id}.json")
            out.writeText(
                ExamPackCodec.toJsonPack(bundle.id, bundle.title, bundle.cefrLevel, bundle.questions),
                Charsets.UTF_8,
            )
            out
        }
    }

    suspend fun importJsonPack(rawJson: String, displayName: String, packId: String? = null): Result<Int> = withContext(Dispatchers.IO) {
        val parsed = ExamPackCodec.parseJsonPack(rawJson, displayName.substringBeforeLast("."))
        parsed.map { items ->
            val safeName = if (!packId.isNullOrBlank()) "$packId.json" else "import_${System.currentTimeMillis()}.json"
            File(packsDir(), safeName).writeText(rawJson, Charsets.UTF_8)
            items.size
        }
    }

    suspend fun loadAllQuestions(): List<ExamQuestionItem> = withContext(Dispatchers.IO) {
        val combined = mutableListOf<ExamQuestionItem>()
        combined += SeedExamBank.builtInCoreQuestions
        val files = packsDir().listFiles { f -> f.isFile && f.extension.equals("json", ignoreCase = true) }.orEmpty()
        files.sortedBy { it.name }.forEach { file ->
            val raw = runCatching { file.readText(Charsets.UTF_8) }.getOrNull().orEmpty()
            if (raw.isNotBlank()) {
                ExamPackCodec.parseJsonPack(raw, file.nameWithoutExtension).onSuccess { qs ->
                    combined += qs
                }
            }
        }
        combined.distinctBy { it.id }
    }

    suspend fun deletePackFile(packId: String) = withContext(Dispatchers.IO) {
        val f = File(packsDir(), "$packId.json")
        if (f.exists()) f.delete()
    }
}
