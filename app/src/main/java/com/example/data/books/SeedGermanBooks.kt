package com.example.data.books

data class GermanBook(
    val id: String,
    val title: String,
    val author: String,
    val cefrLevel: String,
    val tierOrder: Int,
    val summaryEn: String,
    val summaryAz: String,
    val summaryTr: String,
    val sourceLabel: String,
    val downloadUrl: String = "",
    val fallbackUrl: String = "",
    val gutenbergId: Int? = null,
    val coverUrl: String = "",
    val wordCountHint: String = "",
    val isBundled: Boolean = false,
    val levelSource: String = if (isBundled) "graded" else "curated",
    val bundledChapters: List<String> = emptyList(),
)

data class CefrBookTier(
    val code: String,
    val order: Int,
    val labelEn: String,
    val labelAz: String,
    val labelTr: String,
    val descriptionEn: String,
)

object SeedGermanBooks {

    val tiers: List<CefrBookTier> = listOf(
        CefrBookTier("A0", 0, "A0 — First Words", "A0 — İlk sözlər", "A0 — İlk Kelimeler", "Short sentences, greetings, everyday objects & sounds"),
        CefrBookTier("A1", 1, "A1 — Beginner", "A1 — Başlanğıc", "A1 — Başlangıç", "Simple daily stories, present tense & short dialogues"),
        CefrBookTier("A2", 2, "A2 — Elementary", "A2 — Əsas", "A2 — Temel", "Illustrated verse tales, fables & familiar narratives"),
        CefrBookTier("B1", 3, "B1 — Intermediate", "B1 — Orta", "B1 — Orta", "Classic novellas, clear storytelling & real-life themes"),
        CefrBookTier("B2", 4, "B2 — Upper Intermediate", "B2 — Orta-yuxarı", "B2 — Orta Üstü", "Literary novels, poetic prose & expressive dialogue"),
        CefrBookTier("C1", 5, "C1 — Advanced", "C1 — İrəli", "C1 — İleri", "Complex classic literature, realism & dramatic verse"),
        CefrBookTier("C2", 6, "C2 — Mastery", "C2 — Ustalık", "C2 — Ustalık", "Philosophy, dense academic prose & high literary German"),
    )

    fun tierOrderOf(level: String): Int = when (level.uppercase()) {
        "A0" -> 0
        "A1" -> 1
        "A2" -> 2
        "B1" -> 3
        "B2" -> 4
        "C1" -> 5
        "C2" -> 6
        else -> 3
    }

    fun gutenbergCoverUrl(id: Int): String =
        "https://www.gutenberg.org/cache/epub/$id/pg$id.cover.medium.jpg"

    val allBooks: List<GermanBook> = listOf(
        // ==================== A0 ====================
        GermanBook(
            id = "book_a0_hallo_welt",
            title = "Hallo, mein Tag!",
            author = "SprachWeg Graded",
            cefrLevel = "A0",
            tierOrder = 0,
            summaryEn = "Your very first German mini-book: waking up, saying hello, food, numbers, and going home.",
            summaryAz = "İlk alman dili mini-kitabınız: oyanmaq, salamlaşmaq, yemək, rəqəmlər və evə qayıdış.",
            summaryTr = "İlk Almanca mini kitabınız: uyanma, selamlaşma, yemek, sayılar ve eve dönüş.",
            sourceLabel = "SprachWeg Graded • Built-in Offline",
            wordCountHint = "~180 words",
            isBundled = true,
            bundledChapters = listOf(
                "Kapitel 1: Guten Morgen!\n\nHallo! Ich heiße Sara. Heute ist Montag. Es ist sieben Uhr. Ich bin wach. Die Sonne ist da.\n\nIch sage: Guten Morgen, Mama! Guten Morgen, Papa! Das Wasser ist kalt. Der Kaffee ist warm. Das Brot ist gut.",
                "Kapitel 2: Im Café\n\nIch gehe in ein Café. Der Tisch ist klein. Ein Mann sagt: Guten Tag! Was möchten Sie?\n\nIch sage: Einen Tee, bitte. Und ein Brötchen, bitte. Danke schön! Der Tee kostet zwei Euro. Das Brötchen kostet einen Euro. Tschüss! Bis bald!",
                "Kapitel 3: Zu Hause\n\nEs ist sechs Uhr am Abend. Ich bin zu Hause. Die Katze schläft auf dem Sofa. Der Hund spielt im Garten.\n\nIch koche Suppe. Sie ist heiß und lecker. Um zehn Uhr sage ich: Gute Nacht!",
            ),
        ),
        GermanBook(
            id = "book_a0_meine_familie",
            title = "Meine kleine Stadt",
            author = "SprachWeg Graded",
            cefrLevel = "A0",
            tierOrder = 0,
            summaryEn = "Learn simple places, colors, family words, and short present-tense sentences.",
            summaryAz = "Sadə məkanlar, rənglər, ailə sözləri və indiki zamanda qısa cümlələr öyrənin.",
            summaryTr = "Basit yerler, renkler, aile kelimeleri ve şimdiki zamanda kısa cümleler öğrenin.",
            sourceLabel = "SprachWeg Graded • Built-in Offline",
            wordCountHint = "~190 words",
            isBundled = true,
            bundledChapters = listOf(
                "Kapitel 1: Mein Haus\n\nMein Haus ist weiß und klein. Die Tür ist blau. Es hat zwei Zimmer und eine Küche. Im Garten stehen drei Bäume.\n\nMein Bruder wohnt hier. Meine Schwester wohnt auch hier. Wir haben eine rote Lampe und ein großes Bett.",
                "Kapitel 2: Auf der Straße\n\nIch gehe auf die Straße. Links ist die Schule. Rechts ist der Park. Im Park spielen Kinder. Sie lachen laut.\n\nEin rotes Auto fährt vorbei. Ein grüner Bus hält an der Haltestelle. Ich kaufe einen Apfel. Der Apfel ist rot und süß.",
                "Kapitel 3: Wochenende\n\nHeute ist Samstag. Keine Schule! Meine Familie geht zusammen spazieren. Der Himmel ist blau. Es ist warm.\n\nWir essen Eis: Vanille und Schokolade. Das Leben ist schön.",
            ),
        ),

        // ==================== A1 ====================
        GermanBook(
            id = "book_a1_berlin_morgen",
            title = "Ein ruhiger Morgen in Berlin",
            author = "SprachWeg Graded",
            cefrLevel = "A1",
            tierOrder = 1,
            summaryEn = "Follow Lena on her commute through Berlin: breakfast, the train station, a friendly colleague, and evening plans.",
            summaryAz = "Lenanın Berlindəki sakit səhərini izləyin: səhər yeməyi, vağzal, dostcasına iş yoldaşı və axşam planları.",
            summaryTr = "Lena'nın Berlin'deki sakin sabahını takip edin: kahvaltı, tren istasyonu, samimi iş arkadaşı ve akşam planları.",
            sourceLabel = "SprachWeg Graded • Built-in Offline",
            wordCountHint = "~320 words",
            isBundled = true,
            bundledChapters = listOf(
                "Kapitel 1: Am Morgen\n\nEs ist sieben Uhr morgens. Die Sonne scheint durch das Fenster in die kleine Küche. Lena trinkt einen heißen Kaffee und liest die Zeitung. Auf dem Tisch liegen frisches Brot, Käse und zwei Tomaten.\n\nUm halb acht nimmt sie ihre Tasche und ihren Schlüssel. Heute hat sie einen wichtigen Termin im Büro.",
                "Kapitel 2: Am Bahnhof\n\nLena geht zu Fuß zum Bahnhof. Die Straße ist noch ruhig. Nur die Bäckerei ist schon geöffnet und es riecht nach Kaffee und Brötchen.\n\nDer Zug kommt pünktlich um acht Uhr an. Lena steigt ein und findet einen Platz am Fenster. Sie hört leise Musik und schaut nach draußen.",
                "Kapitel 3: Im Büro und danach\n\nIm Büro wartet ihr Kollege Tom. Guten Morgen, Lena! Trinken wir zusammen einen Kaffee?, fragt er. Ja, gerne!, antwortet sie.\n\nAm Abend kauft Lena im Supermarkt Nudeln und Gemüse. Sie ruft ihre Freundin an. Wollen wir morgen ins Kino gehen? Eine tolle Idee! Mit einem Lächeln schläft Lena spät ein.",
            ),
        ),
        GermanBook(
            id = "book_a1_struwwelpeter",
            title = "Der Struwwelpeter",
            author = "Heinrich Hoffmann",
            cefrLevel = "A1",
            tierOrder = 1,
            summaryEn = "Classic short rhyming German stories for children — playful, rhythmic, and great for building core vocabulary.",
            summaryAz = "Uşaqlar üçün klassik qısa qafiyəli alman hekayələri — ritmik və əsas söz ehtiyatı üçün idealdır.",
            summaryTr = "Çocuklar için klasik kısa kafiyeli Alman hikâyeleri — ritmik ve temel kelime dağarcığı için harika.",
            sourceLabel = "Project Gutenberg (Public Domain)",
            downloadUrl = "https://www.gutenberg.org/cache/epub/24571/pg24571.txt",
            fallbackUrl = "https://www.gutenberg.org/files/24571/24571-0.txt",
            gutenbergId = 24571,
            coverUrl = gutenbergCoverUrl(24571),
            wordCountHint = "~3,200 words",
            bundledChapters = listOf(
                "Vorschau (Originalauszug)\n\nWenn die Kinder artig sind,\nKommt zu ihnen das Christkind;\nWenn sie ihre Suppe essen\nUnd das Brot auch nicht vergessen,\nWenn sie, ohne Lärm zu machen,\nStill sind bei den Siebensachen.\n\nTap 'Download' to save the complete public-domain German edition for offline reading.",
            ),
        ),

        // ==================== A2 ====================
        GermanBook(
            id = "book_a2_baeckerei",
            title = "Das Geheimnis der alten Bäckerei",
            author = "SprachWeg Graded",
            cefrLevel = "A2",
            tierOrder = 2,
            summaryEn = "Amir visits a rainy corner bakery in Hamburg and discovers a handwritten recipe notebook from 1954.",
            summaryAz = "Amir Hamburqda yağışlı bir küncdəki çörəkxananı ziyarət edir və 1954-cü ildən qalma əlyazma resept dəftəri tapır.",
            summaryTr = "Amir, Hamburg'da yağmurlu bir köşedeki fırını ziyaret eder ve 1954'ten kalma el yazısı bir tarif defteri bulur.",
            sourceLabel = "SprachWeg Graded • Built-in Offline",
            wordCountHint = "~400 words",
            isBundled = true,
            bundledChapters = listOf(
                "Kapitel 1: Der Regen in Hamburg\n\nAm Samstagmorgen besucht Amir eine alte Bäckerei an der Ecke. Draußen fällt kalter Regen, aber drinnen ist es warm und es riecht wunderbar nach frischen Brötchen und Zimt.\n\nGuten Tag, ich hätte gerne drei Brötchen und ein Stück Apfelkuchen, sagt Amir freundlich. Die ältere Bäckerin lächelt. Möchten Sie auch eine Tasse Tee? Bei diesem Wetter tut das gut.",
                "Kapitel 2: Das alte Heft\n\nWährend Amir seinen Tee trinkt, sieht er auf dem Regal ein kleines blaues Heft. Auf dem Einband steht in alter Schrift: Rezepte von 1954.\n\nDas gehörte meinem Großvater, erklärt die Bäckerin. Er hat hier fast fünfzig Jahre lang Brot gebacken. Heute probiere ich seinen alten Apfelkuchen noch einmal aus.",
                "Kapitel 3: Ein neues Hobby\n\nAmir findet die Geschichte sehr interessant. Weil er gerne kocht, fragt er nach einem einfachen Rezept. Die Bäckerin schreibt ihm die Zutaten für Zimtschnecken auf eine kleine Karte.\n\nAm nächsten Wochenende lädt Amir seine Freunde ein. Alle sind begeistert. Seit diesem Tag lernt Amir jeden Samstag bei Frau Weber nicht nur Backen, sondern auch besseres Deutsch.",
            ),
        ),
        GermanBook(
            id = "book_a2_max_und_moritz",
            title = "Max und Moritz",
            author = "Wilhelm Busch",
            cefrLevel = "A2",
            tierOrder = 2,
            summaryEn = "Germany's most famous comic verse tale in seven pranks. Vivid rhymes and memorable everyday verbs.",
            summaryAz = "Almaniyanın ən məşhur yumoristik mənzum hekayəsi (7 şıltaqlıq). Yadda qalan gündəlik fellərlə zəngindir.",
            summaryTr = "Almanya'nın en ünlü mizahi manzum hikâyesi (7 yaramazlık). Akılda kalıcı günlük fiiller içerir.",
            sourceLabel = "Project Gutenberg (Public Domain)",
            downloadUrl = "https://www.gutenberg.org/cache/epub/17161/pg17161.txt",
            fallbackUrl = "https://www.gutenberg.org/files/17161/17161-0.txt",
            gutenbergId = 17161,
            coverUrl = gutenbergCoverUrl(17161),
            wordCountHint = "~6,000 words",
            bundledChapters = listOf(
                "Vorwort (Auszug)\n\nAch, was muß man oft von bösen\nKindern hören oder lesen!\nWie zum Beispiel hier von diesen,\nWelche Max und Moritz hießen.\n\nTap 'Download' to fetch the complete public-domain book for offline paginated reading.",
            ),
        ),

        // ==================== B1 ====================
        GermanBook(
            id = "book_b1_stille_bibliothek",
            title = "Die stille Bibliothek",
            author = "SprachWeg Graded",
            cefrLevel = "B1",
            tierOrder = 3,
            summaryEn = "A weekly study group in a city library discovers how stories connect different cultures and languages.",
            summaryAz = "Şəhər kitabxanasındakı həftəlik təhsil qrupu hekayələrin fərqli mədəniyyətləri və dilləri necə birləşdirdiyini kəşf edir.",
            summaryTr = "Şehir kütüphanesindeki haftalık çalışma grubu, hikâyelerin farklı kültür ve dilleri nasıl birleştirdiğini keşfeder.",
            sourceLabel = "SprachWeg Graded • Built-in Offline",
            wordCountHint = "~460 words",
            isBundled = true,
            bundledChapters = listOf(
                "Kapitel 1: Der Donnerstagabend\n\nJeden Donnerstagabend trifft sich eine kleine Lerngruppe im zweiten Stock der Stadtbibliothek. Die Atmosphäre zwischen den hohen Holzregalen ist ruhig, konzentriert und gleichzeitig sehr motivierend.\n\nZuerst lesen alle gemeinsam einen kurzen Artikel auf Deutsch und unterstreichen unbekannte Begriffe. Danach erklären sie sich gegenseitig die neuen Ausdrücke, ohne sofort das Handy zu benutzen.",
                "Kapitel 2: Ein unerwarteter Gast\n\nAn einem verregneten Novemberabend klopft ein älterer Herr an die Tür des Gruppenraums. Er ist ein pensionierter Deutschlehrer und freut sich, dass so viele Menschen freiwillig zusammen lernen.\n\nWenn Sie möchten, können wir heute über Kurzgeschichten sprechen, schlägt er vor. Denn durch regelmäßiges Lesen verbessert sich nicht nur der Wortschatz, sondern auch das Gefühl für den richtigen Satzbau.",
                "Kapitel 3: Eigene Geschichten\n\nSechs Monate später stellt die Gruppe ein kleines Heft mit eigenen Texten vor. Jeder hat eine Erinnerung aus seiner Heimat auf Deutsch aufgeschrieben. Obwohl noch kleine Fehler darin stecken, sind alle stolz auf ihren Fortschritt.",
            ),
        ),
        GermanBook(
            id = "book_b1_lessing_fabeln",
            title = "Fabeln und Erzählungen",
            author = "Gotthold Ephraim Lessing",
            cefrLevel = "B1",
            tierOrder = 3,
            summaryEn = "Crisp, witty Enlightenment fables — short self-contained readings ideal for intermediate learners.",
            summaryAz = "Aydınlanma dövrünün qısa, ağıllı təmsilləri — orta səviyyəli öyrənənlər üçün mükəmməl qısa mətnlər.",
            summaryTr = "Aydınlanma döneminin kısa, zekice fablları — orta seviye öğrenciler için ideal kısa okumalar.",
            sourceLabel = "Project Gutenberg (Public Domain)",
            downloadUrl = "https://www.gutenberg.org/cache/epub/9158/pg9158.txt",
            fallbackUrl = "https://www.gutenberg.org/files/9158/9158-0.txt",
            gutenbergId = 9158,
            coverUrl = gutenbergCoverUrl(9158),
            wordCountHint = "~18,000 words",
            bundledChapters = listOf(
                "Vorschau\n\nLessings Fabeln sind besonders kurz, klar aufgebaut und laden zum Nachdenken über menschliches Verhalten ein.\n\nTap 'Download' to save the full public-domain collection offline.",
            ),
        ),

        // ==================== B2 ====================
        GermanBook(
            id = "book_b2_verwandlung",
            title = "Die Verwandlung",
            author = "Franz Kafka",
            cefrLevel = "B2",
            tierOrder = 4,
            summaryEn = "Kafka's iconic novella of Gregor Samsa — crystalline modern German prose and unforgettable storytelling.",
            summaryAz = "Kafkanın Qreqor Zamza haqqında məşhur novellası — aydın müasir alman nəsri və unudulmaz süjet.",
            summaryTr = "Kafka'nın Gregor Samsa hakkındaki ikonik uzun öyküsü — berrak modern Almanca nesir ve unutulmaz anlatı.",
            sourceLabel = "Project Gutenberg (Public Domain)",
            downloadUrl = "https://www.gutenberg.org/cache/epub/22367/pg22367.txt",
            fallbackUrl = "https://www.gutenberg.org/files/22367/22367-0.txt",
            gutenbergId = 22367,
            coverUrl = gutenbergCoverUrl(22367),
            wordCountHint = "~22,000 words",
            bundledChapters = listOf(
                "Erster Satz (Vorschau)\n\nAls Gregor Samsa eines Morgens aus unruhigen Träumen erwachte, fand er sich in seinem Bett zu einem ungeheueren Ungeziefer verwandelt.\n\nTap 'Download' to save the full German novella for offline reading with tap-a-word lookup.",
            ),
        ),
        GermanBook(
            id = "book_b2_siddhartha",
            title = "Siddhartha: Eine indische Dichtung",
            author = "Hermann Hesse",
            cefrLevel = "B2",
            tierOrder = 4,
            summaryEn = "A lyrical, meditative classic about self-discovery. Flowing sentences and rich abstract vocabulary.",
            summaryAz = "Özünü kəşf haqqında lirik klassika. Axıcı cümlələr və zəngin mücərrəd söz ehtiyatı.",
            summaryTr = "Kendini keşfetme üzerine lirik bir klasik. Akıcı cümleler ve zengin soyut kelime dağarcığı.",
            sourceLabel = "Project Gutenberg (Public Domain)",
            downloadUrl = "https://www.gutenberg.org/cache/epub/2499/pg2499.txt",
            fallbackUrl = "https://www.gutenberg.org/files/2499/2499-0.txt",
            gutenbergId = 2499,
            coverUrl = gutenbergCoverUrl(2499),
            wordCountHint = "~39,000 words",
            bundledChapters = listOf(
                "Kapitel 1 (Vorschau)\n\nIm Schatten des Hauses, in der Sonne des Flußufers bei den Booten, im Schatten des Salwaldes, im Schatten des Feigenbaumes wuchs Siddhartha auf, der schöne Sohn des Brahmanen.\n\nTap 'Download' to save the full classic German book offline.",
            ),
        ),

        // ==================== C1 ====================
        GermanBook(
            id = "book_c1_schimmelreiter",
            title = "Der Schimmelreiter",
            author = "Theodor Storm",
            cefrLevel = "C1",
            tierOrder = 5,
            summaryEn = "A haunting North Sea realist novella full of nuanced mood, coastal vocabulary, and layered narration.",
            summaryAz = "Şimal dənizi haqqında realist novella — zəngin atmosfer, sahil leksikası və qatlı nəql.",
            summaryTr = "Kuzey Denizi'nde geçen gerçekçi uzun öykü — güçlü atmosfer, zengin söz varlığı ve katmanlı anlatım.",
            sourceLabel = "Project Gutenberg (Public Domain)",
            downloadUrl = "https://www.gutenberg.org/cache/epub/19790/pg19790.txt",
            fallbackUrl = "https://www.gutenberg.org/files/19790/19790-0.txt",
            gutenbergId = 19790,
            coverUrl = gutenbergCoverUrl(19790),
            wordCountHint = "~40,000 words",
            bundledChapters = listOf(
                "Vorschau\n\nEine Rahmenerzählung von der rauen Nordseeküste über den Deichgrafen Hauke Haien, Vernunft, Fortschritt und Aberglauben.\n\nTap 'Download' to save the complete text offline.",
            ),
        ),
        GermanBook(
            id = "book_c1_tonio_kroeger",
            title = "Tonio Kröger",
            author = "Thomas Mann",
            cefrLevel = "C1",
            tierOrder = 5,
            summaryEn = "Thomas Mann's celebrated novella on art, identity, and belonging — masterclass in elevated German syntax.",
            summaryAz = "Tomas Mannın sənət və kimlik haqqında məşhur novellası — yüksək alman sintaksisinin ustad nümunəsi.",
            summaryTr = "Thomas Mann'ın sanat ve kimlik üzerine ünlü novellası — üst düzey Almanca sözdizimi örneği.",
            sourceLabel = "Project Gutenberg (Public Domain)",
            downloadUrl = "https://www.gutenberg.org/cache/epub/23313/pg23313.txt",
            fallbackUrl = "https://www.gutenberg.org/files/23313/23313-0.txt",
            gutenbergId = 23313,
            coverUrl = gutenbergCoverUrl(23313),
            wordCountHint = "~24,000 words",
            bundledChapters = listOf(
                "Vorschau\n\nDie Wintersonne stand nur als armer Schein, milchig und matt hinter Wolkenschichten über der engen Stadt.\n\nTap 'Download' to fetch the complete novella.",
            ),
        ),
        GermanBook(
            id = "book_c1_effi_briest",
            title = "Effi Briest",
            author = "Theodor Fontane",
            cefrLevel = "C1",
            tierOrder = 5,
            summaryEn = "One of the pillars of German literary realism, rich in polite society dialogue and subtle irony.",
            summaryAz = "Alman ədəbi realizminin şah əsərlərindən biri — incə dialoqlar və gizli ironiya ilə zəngindir.",
            summaryTr = "Alman edebi gerçekçiliğinin başyapıtlarından biri — zarif diyaloglar ve ince ironi ile dolu.",
            sourceLabel = "Project Gutenberg (Public Domain)",
            downloadUrl = "https://www.gutenberg.org/cache/epub/5323/pg5323.txt",
            fallbackUrl = "https://www.gutenberg.org/files/5323/5323-0.txt",
            gutenbergId = 5323,
            coverUrl = gutenbergCoverUrl(5323),
            wordCountHint = "~98,000 words",
            bundledChapters = listOf(
                "Vorschau\n\nIn Front des schon seit Kurfürst Georg Wilhelm von der Familie von Briest bewohnten Herrenhauses zu Hohen-Cremmen fiel heller Sonnenschein auf die mittagsstille Dorfstraße.\n\nTap 'Download' to read the full novel offline.",
            ),
        ),

        // ==================== C2 ====================
        GermanBook(
            id = "book_c2_faust_1",
            title = "Faust: Der Tragödie erster Teil",
            author = "Johann Wolfgang von Goethe",
            cefrLevel = "C2",
            tierOrder = 6,
            summaryEn = "Goethe's towering poetic drama — idiomatic mastery, classical allusions, and sublime German verse.",
            summaryAz = "Hötenin ölməz mənzum dramı — ali alman poeziyası, idiomlar və klassik ifadələr.",
            summaryTr = "Goethe'nin ölümsüz manzum dramı — klasik göndermeler ve üst düzey Almanca şiir dili.",
            sourceLabel = "Project Gutenberg (Public Domain)",
            downloadUrl = "https://www.gutenberg.org/cache/epub/2229/pg2229.txt",
            fallbackUrl = "https://www.gutenberg.org/files/2229/2229-0.txt",
            gutenbergId = 2229,
            coverUrl = gutenbergCoverUrl(2229),
            wordCountHint = "~32,000 words",
            bundledChapters = listOf(
                "Nacht (Auszug)\n\nHabe nun, ach! Philosophie,\nJuristerei und Medizin,\nUnd leider auch Theologie\nDurchaus studiert, mit heißem Bemühn.\n\nTap 'Download' to save the complete text of Faust I offline.",
            ),
        ),
        GermanBook(
            id = "book_c2_zarathustra",
            title = "Also sprach Zarathustra",
            author = "Friedrich Nietzsche",
            cefrLevel = "C2",
            tierOrder = 6,
            summaryEn = "Dense aphoristic philosophy crafted in soaring, musical German prose for advanced C2 readers.",
            summaryAz = "Dərin fəlsəfi əsər — C2 səviyyəsi üçün poetik, yüksək və mürəkkəb alman nəsri.",
            summaryTr = "İleri düzey C2 okurları için güçlü ve şiirsel bir Almanca ile yazılmış felsefi başyapıt.",
            sourceLabel = "Project Gutenberg (Public Domain)",
            downloadUrl = "https://www.gutenberg.org/cache/epub/7205/pg7205.txt",
            fallbackUrl = "https://www.gutenberg.org/files/7205/7205-0.txt",
            gutenbergId = 7205,
            coverUrl = gutenbergCoverUrl(7205),
            wordCountHint = "~85,000 words",
            bundledChapters = listOf(
                "Zarathustra's Vorrede (Auszug)\n\nAls Zarathustra dreissig Jahr alt war, verliess er seine Heimat und den See seiner Heimat und ging in das Gebirge.\n\nTap 'Download' to read the complete edition offline.",
            ),
        ),
        GermanBook(
            id = "book_c2_kant_krv",
            title = "Kritik der reinen Vernunft",
            author = "Immanuel Kant",
            cefrLevel = "C2",
            tierOrder = 6,
            summaryEn = "Ultimate C2 academic German challenge: foundational European epistemology in rigorous philosophical prose.",
            summaryAz = "C2 akademik alman dilinin zirvəsi: ciddi fəlsəfi üslubda təməl epistemoloji əsər.",
            summaryTr = "En üst düzey C2 akademik Almanca eseri: titiz felsefi üslupla yazılmış temel bilgi kuramı.",
            sourceLabel = "Project Gutenberg (Public Domain)",
            downloadUrl = "https://www.gutenberg.org/cache/epub/6343/pg6343.txt",
            fallbackUrl = "https://www.gutenberg.org/files/6343/6343-0.txt",
            gutenbergId = 6343,
            coverUrl = gutenbergCoverUrl(6343),
            wordCountHint = "~200,000 words",
            bundledChapters = listOf(
                "Einleitung (Auszug)\n\nDass alle unsere Erkenntnis mit der Erfahrung anfange, daran ist gar kein Zweifel.\n\nTap 'Download' to save the full edition offline.",
            ),
        ),
    )

    fun booksByTier(): List<Pair<CefrBookTier, List<GermanBook>>> =
        tiers.map { tier ->
            tier to allBooks.filter { it.cefrLevel.equals(tier.code, ignoreCase = true) }
        }
}
