package com.example.data.seed

import com.example.data.database.VocabEntry

object SeedVocabulary {

    data class AlphabetItem(
        val upper: String,
        val lower: String,
        val name: String,
        val ipa: String,
        val soundHintEn: String,
        val soundHintAz: String,
        val soundHintTr: String,
        val exampleWord: String,
        val exampleMeaningEn: String,
        val exampleMeaningAz: String,
        val exampleMeaningTr: String,
        val isSpecial: Boolean = false,
    )

    val germanAlphabet: List<AlphabetItem> = listOf(
        AlphabetItem("A", "a", "ah", "/aː/", "Open 'a' as in 'father'", "'Ata'dakı açıq 'a' səsi", "'Baba'daki açık 'a' sesi", "der Apfel", "apple", "alma", "elma"),
        AlphabetItem("B", "b", "beh", "/beː/", "'b' at start; 'p' at end of word", "Başda 'b', sonunda 'p' kimi səslənir", "Başta 'b', sonunda 'p' gibi", "das Buch", "book", "kitab", "kitap"),
        AlphabetItem("C", "c", "tseh", "/tseː/", "'ts' before e/i/ä; 'k' before a/o/u", "e/i əvvəl 'ts', a/o/u əvvəl 'k'", "e/i önünde 'ts', a/o/u önünde 'k'", "das Café", "café", "kafe", "kafe"),
        AlphabetItem("D", "d", "deh", "/deː/", "'d' at start; 't' at end of word", "Başda 'd', sonunda 't' kimi", "Başta 'd', sonunda 't' gibi", "der Dank", "thanks", "təşəkkür", "teşekkür"),
        AlphabetItem("E", "e", "eh", "/eː/", "Long 'eh' or unstressed schwa", "Uzun 'e' və ya qısa vurğusuz 'ə'", "Uzun 'e' veya vurgusuz 'e'", "das Essen", "food", "yemək", "yemek"),
        AlphabetItem("F", "f", "eff", "/ɛf/", "Clean 'f' sound", "Təmiz 'f' səsi", "Temiz 'f' sesi", "der Freund", "friend", "dost", "arkadaş"),
        AlphabetItem("G", "g", "geh", "/ɡeː/", "Hard 'g'; 'k' at end of word", "Qalın 'g'; söz sonunda 'k'", "Sert 'g'; kelime sonunda 'k'", "der Garten", "garden", "bağça", "bahçe"),
        AlphabetItem("H", "h", "hah", "/haː/", "Breathy at start; silent lengthener after vowel", "Başda 'h'; saitdən sonra uzadır", "Başta 'h'; ünlüden sonra uzatır", "das Haus", "house", "ev", "ev"),
        AlphabetItem("I", "i", "ih", "/iː/", "Clean 'ee' as in 'see'", "Aydın 'i' səsi", "Aydın 'i' sesi", "die Insel", "island", "ada", "ada"),
        AlphabetItem("J", "j", "yot", "/jɔt/", "Like English 'y' in 'yes'", "Azərbaycan 'y' səsi kimi", "Türkçe 'y' sesi gibi", "das Jahr", "year", "il", "yıl"),
        AlphabetItem("K", "k", "kah", "/kaː/", "Aspirated crisp 'k'", "Nəfəsli kəskin 'k'", "Nefesli belirgin 'k'", "der Kaffee", "coffee", "qəhvə", "kahve"),
        AlphabetItem("L", "l", "ell", "/ɛl/", "Light clear 'l'", "İncə aydın 'l'", "İnce aydın 'l'", "das Licht", "light", "işıq", "ışık"),
        AlphabetItem("M", "m", "emm", "/ɛm/", "Standard 'm'", "Adi 'm' səsi", "Normal 'm' sesi", "der Morgen", "morning", "səhər", "sabah"),
        AlphabetItem("N", "n", "enn", "/ɛn/", "Standard 'n'", "Adi 'n' səsi", "Normal 'n' sesi", "die Nacht", "night", "gecə", "gece"),
        AlphabetItem("O", "o", "oh", "/oː/", "Rounded 'o'", "Dodaqlanan 'o' səsi", "Yuvarlak 'o' sesi", "der Ort", "place", "yer", "yer"),
        AlphabetItem("P", "p", "peh", "/peː/", "Crisp aspirated 'p'", "Nəfəsli 'p' səsi", "Nefesli 'p' sesi", "der Park", "park", "park", "park"),
        AlphabetItem("Q", "q", "kuh", "/kuː/", "Almost always 'qu' = /kv/", "Həmişə 'qu' = 'kv' kimi oxunur", "Neredeyse hep 'qu' = 'kv' okunur", "die Quelle", "source", "mənbə", "kaynak"),
        AlphabetItem("R", "r", "err", "/ɛʁ/", "Uvular back 'r' (soft French-like)", "Boğazdan gələn yumşaq 'r'", "Boğazdan gelen yumuşak 'r'", "der Regen", "rain", "yağış", "yağmur"),
        AlphabetItem("S", "s", "ess", "/ɛs/", "'z' before vowels; 's' at end; 'sh' before p/t", "Sait əvvəl 'z'; sonda 's'; sp/st='ş'", "Ünlü önünde 'z'; sonda 's'; sp/st='ş'", "die Sonne", "sun", "günəş", "güneş"),
        AlphabetItem("T", "t", "teh", "/teː/", "Crisp 't'", "Kəskin 't' səsi", "Belirgin 't' sesi", "der Tisch", "table", "masa", "masa"),
        AlphabetItem("U", "u", "uh", "/uː/", "Rounded deep 'oo'", "Uzun dodaqlanan 'u'", "Yuvarlak 'u' sesi", "die Uhr", "clock / hour", "saat", "saat"),
        AlphabetItem("V", "v", "fau", "/faʊ/", "Usually 'f' in German words", "Alman sözlərində adətən 'f'", "Almanca kelimelerde genelde 'f'", "der Vater", "father", "ata", "baba"),
        AlphabetItem("W", "w", "veh", "/veː/", "Always English 'v' sound", "Həmişə 'v' kimi oxunur", "Her zaman 'v' gibi okunur", "das Wasser", "water", "su", "su"),
        AlphabetItem("X", "x", "iks", "/ɪks/", "Always 'ks'", "'ks' səsi kimi", "'ks' sesi gibi", "das Xylofon", "xylophone", "ksilofon", "ksilofon"),
        AlphabetItem("Y", "y", "ypsilon", "/ˈʏpsilɔn/", "Rounded 'ü' sound in loanwords", "Alınma sözlərdə 'ü' kimi", "Alıntı kelimelerde 'ü' gibi", "das Yoga", "yoga", "yoqa", "yoga"),
        AlphabetItem("Z", "z", "tsett", "/tsɛt/", "Sharp 'ts' like 'cats'", "Kəskin 'ts' səsi kimi", "Keskin 'ts' sesi gibi", "die Zeit", "time", "vaxt", "zaman"),
        AlphabetItem("Ä", "ä", "ae (Umlaut)", "/ɛː/", "Like 'e' in 'bed' or open 'ä'", "'Ə' və ya açıq 'e' arası səs", "Açık 'e' sesi gibi", "die Äpfel", "apples", "almalar", "elmalar", isSpecial = true),
        AlphabetItem("Ö", "ö", "oe (Umlaut)", "/øː/", "Rounded 'e' — exact AZ/TR 'ö'", "Azərbaycan 'ö' səsi ilə eynidir", "Türkçe 'ö' sesiyle aynıdır", "öffnen", "to open", "açmaq", "açmak", isSpecial = true),
        AlphabetItem("Ü", "ü", "ue (Umlaut)", "/yː/", "Rounded 'i' — exact AZ/TR 'ü'", "Azərbaycan 'ü' səsi ilə eynidir", "Türkçe 'ü' sesiyle aynıdır", "üben", "to practice", "məşq etmək", "pratik yapmak", isSpecial = true),
        AlphabetItem("ẞ", "ß", "Eszett / scharfes S", "/s/", "Sharp double 'ss' after long vowels/diphthongs", "Uzun saitdən sonra kəskin 'ss'", "Uzun ünlüden sonra keskin 'ss'", "die Straße", "street", "küçə", "cadde", isSpecial = true),
    )

    val entries: List<VocabEntry> = listOf(
        // --- A0 FOUNDATIONS ---
        VocabEntry(
            id = "v_a0_hallo", german = "Hallo", wordClass = "phrase", ipa = "/haˈloː/",
            cefrLevel = "A0", category = "Greetings",
            meaningEn = "Hello (informal)", meaningAz = "Salam (qeyri-rəsmi)", meaningTr = "Merhaba (samimi)",
            exampleDe = "Hallo, ich bin Sara.",
            exampleEn = "Hello, I am Sara.", exampleAz = "Salam, mən Sarayam.", exampleTr = "Merhaba, ben Sara.",
            commonMistake = "Use 'Guten Tag' in formal offices or with strangers."
        ),
        VocabEntry(
            id = "v_a0_guten_tag", german = "Guten Tag", wordClass = "phrase", ipa = "/ˈɡuːtn̩ taːk/",
            cefrLevel = "A0", category = "Greetings",
            meaningEn = "Good day / Hello (formal)", meaningAz = "Hər vaxtınız xeyir / Salam (rəsmi)", meaningTr = "İyi günler (resmi)",
            exampleDe = "Guten Tag, Frau Weber!",
            exampleEn = "Good day, Ms. Weber!", exampleAz = "Hər vaxtınız xeyir, xanım Veber!", exampleTr = "İyi günler, Bayan Weber!",
        ),
        VocabEntry(
            id = "v_a0_danke", german = "Danke schön", wordClass = "phrase", ipa = "/ˈdaŋkə ʃøːn/",
            cefrLevel = "A0", category = "Greetings",
            meaningEn = "Thank you very much", meaningAz = "Çox sağ olun", meaningTr = "Çok teşekkür ederim",
            exampleDe = "Danke schön für die Hilfe.",
            exampleEn = "Thank you very much for the help.", exampleAz = "Köməyə görə çox sağ olun.", exampleTr = "Yardım için çok teşekkürler.",
        ),
        VocabEntry(
            id = "v_a0_bitte", german = "Bitte", wordClass = "phrase", ipa = "/ˈbɪtə/",
            cefrLevel = "A0", category = "Greetings",
            meaningEn = "Please / You're welcome", meaningAz = "Zəhmət olmasa / Buyurun / Dəyməz", meaningTr = "Lütfen / Rica ederim / Buyurun",
            exampleDe = "Einen Kaffee, bitte.",
            exampleEn = "One coffee, please.", exampleAz = "Bir qəhvə, zəhmət olmasa.", exampleTr = "Bir kahve, lütfen.",
        ),
        VocabEntry(
            id = "v_a0_tschuss", german = "Tschüss", wordClass = "phrase", ipa = "/tʃʏs/",
            cefrLevel = "A0", category = "Greetings",
            meaningEn = "Bye (informal)", meaningAz = "Sağ ol / Hələlik", meaningTr = "Hoşça kal / Görüşürüz",
            exampleDe = "Tschüss, bis morgen!",
            exampleEn = "Bye, see you tomorrow!", exampleAz = "Hələlik, sabaha qədər!", exampleTr = "Görüşürüz, yarına kadar!",
        ),
        VocabEntry(
            id = "v_a0_buch", german = "Buch", article = "das", gender = "n", plural = "die Bücher",
            wordClass = "noun", ipa = "/buːx/", cefrLevel = "A0", category = "Classroom",
            meaningEn = "book", meaningAz = "kitab", meaningTr = "kitap",
            exampleDe = "Das Buch liegt auf dem Tisch.",
            exampleEn = "The book is on the table.", exampleAz = "Kitab masanın üstündədir.", exampleTr = "Kitap masanın üzerinde.",
            compoundNote = "das Wörterbuch = dictionary (Wörter + Buch)"
        ),
        VocabEntry(
            id = "v_a0_tisch", german = "Tisch", article = "der", gender = "m", plural = "die Tische",
            wordClass = "noun", ipa = "/tɪʃ/", cefrLevel = "A0", category = "Classroom",
            meaningEn = "table", meaningAz = "masa", meaningTr = "masa",
            exampleDe = "Der Tisch ist groß.",
            exampleEn = "The table is big.", exampleAz = "Masa böyükdür.", exampleTr = "Masa büyük.",
        ),
        VocabEntry(
            id = "v_a0_schule", german = "Schule", article = "die", gender = "f", plural = "die Schulen",
            wordClass = "noun", ipa = "/ˈʃuːlə/", cefrLevel = "A0", category = "Classroom",
            meaningEn = "school", meaningAz = "məktəb", meaningTr = "okul",
            exampleDe = "Die Schule beginnt um acht Uhr.",
            exampleEn = "School starts at eight o'clock.", exampleAz = "Məktəb saat səkkizdə başlayır.", exampleTr = "Okul saat sekizde başlıyor.",
            compoundNote = "die Hochschule = university college"
        ),
        VocabEntry(
            id = "v_a0_strasse", german = "Straße", article = "die", gender = "f", plural = "die Straßen",
            wordClass = "noun", ipa = "/ˈʃtʁaːsə/", cefrLevel = "A0", category = "City",
            meaningEn = "street", meaningAz = "küçə", meaningTr = "cadde / sokak",
            exampleDe = "Die Straße ist sehr ruhig.",
            exampleEn = "The street is very quiet.", exampleAz = "Küçə çox sakitdir.", exampleTr = "Cadde çok sakin.",
            commonMistake = "Uses ß because the 'a' before it is long. In Switzerland, 'Strasse' is used."
        ),
        VocabEntry(
            id = "v_a0_apfel", german = "Apfel", article = "der", gender = "m", plural = "die Äpfel",
            wordClass = "noun", ipa = "/ˈapfl̩/", cefrLevel = "A0", category = "Food",
            meaningEn = "apple", meaningAz = "alma", meaningTr = "elma",
            exampleDe = "Ich esse einen Apfel.",
            exampleEn = "I am eating an apple.", exampleAz = "Mən alma yeyirəm.", exampleTr = "Bir elma yiyorum.",
        ),
        VocabEntry(
            id = "v_a0_montag", german = "Montag", article = "der", gender = "m", plural = "die Montage",
            wordClass = "noun", ipa = "/ˈmoːntaːk/", cefrLevel = "A0", category = "Time",
            meaningEn = "Monday", meaningAz = "bazar ertəsi", meaningTr = "pazartesi",
            exampleDe = "Am Montag habe ich Deutschkurs.",
            exampleEn = "On Monday I have German class.", exampleAz = "Bazar ertəsi alman dili dərsim var.", exampleTr = "Pazartesi günü Almanca kursum var.",
        ),
        VocabEntry(
            id = "v_a0_nummer", german = "Nummer", article = "die", gender = "f", plural = "die Nummern",
            wordClass = "noun", ipa = "/ˈnʊmɐ/", cefrLevel = "A0", category = "Numbers",
            meaningEn = "number", meaningAz = "nömrə", meaningTr = "numara",
            exampleDe = "Wie ist Ihre Nummer?",
            exampleEn = "What is your number?", exampleAz = "Nömrəniz necədir?", exampleTr = "Numaranız nedir?",
        ),

        // --- A1 BEGINNER ---
        VocabEntry(
            id = "v_a1_haus", german = "Haus", article = "das", gender = "n", plural = "die Häuser",
            wordClass = "noun", ipa = "/haʊs/", cefrLevel = "A1", category = "Home",
            meaningEn = "house", meaningAz = "ev / bina", meaningTr = "ev",
            exampleDe = "Ich gehe nach Hause.",
            exampleEn = "I am going home.", exampleAz = "Mən evə gedirəm.", exampleTr = "Eve gidiyorum.",
            compoundNote = "die Hausaufgabe = homework; zu Hause = at home",
            commonMistake = "Say 'nach Hause' for motion toward home, 'zu Hause' when already at home."
        ),
        VocabEntry(
            id = "v_a1_wohnung", german = "Wohnung", article = "die", gender = "f", plural = "die Wohnungen",
            wordClass = "noun", ipa = "/ˈvoːnʊŋ/", cefrLevel = "A1", category = "Home",
            meaningEn = "apartment / flat", meaningAz = "mənzil", meaningTr = "daire",
            exampleDe = "Die Wohnung hat drei Zimmer.",
            exampleEn = "The apartment has three rooms.", exampleAz = "Mənzilin üç otağı var.", exampleTr = "Dairenin üç odası var.",
        ),
        VocabEntry(
            id = "v_a1_wasser", german = "Wasser", article = "das", gender = "n", plural = "—",
            wordClass = "noun", ipa = "/ˈvasɐ/", cefrLevel = "A1", category = "Food",
            meaningEn = "water", meaningAz = "su", meaningTr = "su",
            exampleDe = "Möchten Sie Wasser mit oder ohne Gas?",
            exampleEn = "Would you like sparkling or still water?", exampleAz = "Qazlı yoxsa qazsız su istəyirsiniz?", exampleTr = "Gazlı mı yoksa sade su mu istersiniz?",
        ),
        VocabEntry(
            id = "v_a1_brot", german = "Brot", article = "das", gender = "n", plural = "die Brote",
            wordClass = "noun", ipa = "/bʁoːt/", cefrLevel = "A1", category = "Food",
            meaningEn = "bread", meaningAz = "çörək", meaningTr = "ekmek",
            exampleDe = "Das Brot schmeckt sehr frisch.",
            exampleEn = "The bread tastes very fresh.", exampleAz = "Çörək çox təzədir.", exampleTr = "Ekmek çok taze.",
            compoundNote = "das Brötchen = bread roll; das Abendbrot = dinner"
        ),
        VocabEntry(
            id = "v_a1_kaffee", german = "Kaffee", article = "der", gender = "m", plural = "die Kaffees",
            wordClass = "noun", ipa = "/ˈkafe/", cefrLevel = "A1", category = "Food",
            meaningEn = "coffee", meaningAz = "qəhvə", meaningTr = "kahve",
            exampleDe = "Ich trinke morgens keinen Kaffee.",
            exampleEn = "I don't drink coffee in the morning.", exampleAz = "Səhərlər qəhvə içmirəm.", exampleTr = "Sabahları kahve içmiyorum.",
        ),
        VocabEntry(
            id = "v_a1_familie", german = "Familie", article = "die", gender = "f", plural = "die Familien",
            wordClass = "noun", ipa = "/faˈmiːliə/", cefrLevel = "A1", category = "Family",
            meaningEn = "family", meaningAz = "ailə", meaningTr = "aile",
            exampleDe = "Meine Familie wohnt in Baku.",
            exampleEn = "My family lives in Baku.", exampleAz = "Ailəm Bakıda yaşayır.", exampleTr = "Ailem Bakü'de yaşıyor.",
        ),
        VocabEntry(
            id = "v_a1_mutter", german = "Mutter", article = "die", gender = "f", plural = "die Mütter",
            wordClass = "noun", ipa = "/ˈmʊtɐ/", cefrLevel = "A1", category = "Family",
            meaningEn = "mother", meaningAz = "ana", meaningTr = "anne",
            exampleDe = "Meine Mutter kocht wunderbar.",
            exampleEn = "My mother cooks wonderfully.", exampleAz = "Anam gözəl yemək bişirir.", exampleTr = "Annem harika yemek yapar.",
        ),
        VocabEntry(
            id = "v_a1_vater", german = "Vater", article = "der", gender = "m", plural = "die Väter",
            wordClass = "noun", ipa = "/ˈfaːtɐ/", cefrLevel = "A1", category = "Family",
            meaningEn = "father", meaningAz = "ata", meaningTr = "baba",
            exampleDe = "Mein Vater arbeitet als Ingenieur.",
            exampleEn = "My father works as an engineer.", exampleAz = "Atam mühəndis işləyir.", exampleTr = "Babam mühendis olarak çalışıyor.",
        ),
        VocabEntry(
            id = "v_a1_bruder", german = "Bruder", article = "der", gender = "m", plural = "die Brüder",
            wordClass = "noun", ipa = "/ˈbʁuːdɐ/", cefrLevel = "A1", category = "Family",
            meaningEn = "brother", meaningAz = "qardaş", meaningTr = "erkek kardeş",
            exampleDe = "Mein Bruder studiert in Berlin.",
            exampleEn = "My brother studies in Berlin.", exampleAz = "Qardaşım Berlində oxuyur.", exampleTr = "Kardeşim Berlin'de okuyor.",
        ),
        VocabEntry(
            id = "v_a1_schwester", german = "Schwester", article = "die", gender = "f", plural = "die Schwestern",
            wordClass = "noun", ipa = "/ˈʃvɛstɐ/", cefrLevel = "A1", category = "Family",
            meaningEn = "sister", meaningAz = "bacı", meaningTr = "kız kardeş",
            exampleDe = "Hast du eine Schwester?",
            exampleEn = "Do you have a sister?", exampleAz = "Bacın var?", exampleTr = "Kız kardeşin var mı?",
        ),
        VocabEntry(
            id = "v_a1_gehen", german = "gehen", wordClass = "verb",
            verbForms = "gehen • geht • ging • ist gegangen",
            ipa = "/ˈɡeːən/", cefrLevel = "A1", category = "Verbs",
            meaningEn = "to go / walk", meaningAz = "getmək / piyada getmək", meaningTr = "gitmek / yürümek",
            exampleDe = "Ich gehe nach Hause.",
            exampleEn = "I am going home.", exampleAz = "Mən evə gedirəm.", exampleTr = "Eve gidiyorum.",
            commonMistake = "Forms Perfekt with 'sein', not 'haben': Ich bin gegangen."
        ),
        VocabEntry(
            id = "v_a1_sprechen", german = "sprechen", wordClass = "verb",
            verbForms = "sprechen • spricht • sprach • hat gesprochen",
            ipa = "/ˈʃpʁɛçn̩/", cefrLevel = "A1", category = "Verbs",
            meaningEn = "to speak", meaningAz = "danışmaq", meaningTr = "konuşmak",
            exampleDe = "Sie spricht sehr gut Deutsch.",
            exampleEn = "She speaks German very well.", exampleAz = "O, alman dilində çox yaxşı danışır.", exampleTr = "O çok iyi Almanca konuşuyor.",
            commonMistake = "Stem-vowel changes e → i for du/er/sie/es: du sprichst."
        ),
        VocabEntry(
            id = "v_a1_kaufen", german = "kaufen", wordClass = "verb",
            verbForms = "kaufen • kauft • kaufte • hat gekauft",
            ipa = "/ˈkaʊfn̩/", cefrLevel = "A1", category = "Shopping",
            meaningEn = "to buy", meaningAz = "almaq (satın almaq)", meaningTr = "satın almak",
            exampleDe = "Wir kaufen heute frisches Obst.",
            exampleEn = "We are buying fresh fruit today.", exampleAz = "Biz bu gün təzə meyvə alırıq.", exampleTr = "Bugün taze meyve alıyoruz.",
            relatedWords = "einkaufen (to shop), verkaufen (to sell)"
        ),
        VocabEntry(
            id = "v_a1_preis", german = "Preis", article = "der", gender = "m", plural = "die Preise",
            wordClass = "noun", ipa = "/pʁaɪs/", cefrLevel = "A1", category = "Shopping",
            meaningEn = "price / prize", meaningAz = "qiymət / mükafat", meaningTr = "fiyat / ödül",
            exampleDe = "Der Preis ist wirklich fair.",
            exampleEn = "The price is really fair.", exampleAz = "Qiymət həqiqətən münasibdir.", exampleTr = "Fiyat gerçekten uygun.",
        ),
        VocabEntry(
            id = "v_a1_zeit", german = "Zeit", article = "die", gender = "f", plural = "die Zeiten",
            wordClass = "noun", ipa = "/tsaɪt/", cefrLevel = "A1", category = "Time",
            meaningEn = "time", meaningAz = "vaxt / zaman", meaningTr = "zaman / vakit",
            exampleDe = "Hast du morgen Zeit?",
            exampleEn = "Do you have time tomorrow?", exampleAz = "Sabah vaxtın var?", exampleTr = "Yarın vaktin var mı?",
        ),
        VocabEntry(
            id = "v_a1_land", german = "Land", article = "das", gender = "n", plural = "die Länder",
            wordClass = "noun", ipa = "/lant/", cefrLevel = "A1", category = "Countries",
            meaningEn = "country / countryside", meaningAz = "ölkə / kənd yeri", meaningTr = "ülke / kırsal",
            exampleDe = "Deutschland ist ein schönes Land.",
            exampleEn = "Germany is a beautiful country.", exampleAz = "Almaniya gözəl ölkədir.", exampleTr = "Almanya güzel bir ülke.",
        ),
        VocabEntry(
            id = "v_a1_deutsch", german = "Deutsch", wordClass = "adj", ipa = "/dɔɪtʃ/",
            cefrLevel = "A1", category = "Countries",
            meaningEn = "German (language / adj.)", meaningAz = "alman dili / alman", meaningTr = "Almanca / Alman",
            exampleDe = "Ich lerne jeden Tag Deutsch.",
            exampleEn = "I learn German every day.", exampleAz = "Mən hər gün alman dili öyrənirəm.", exampleTr = "Her gün Almanca öğreniyorum.",
        ),
        VocabEntry(
            id = "v_a1_koennen", german = "können", wordClass = "verb",
            verbForms = "können • kann • konnte • hat gekonnt",
            ipa = "/ˈkœnən/", cefrLevel = "A1", category = "Verbs",
            meaningEn = "can / to be able to", meaningAz = "bacarmaq / -ə bilmək", meaningTr = "-ebilmek",
            exampleDe = "Ich kann dir helfen.",
            exampleEn = "I can help you.", exampleAz = "Sənə kömək edə bilərəm.", exampleTr = "Sana yardım edebilirim.",
            commonMistake = "The main verb moves to the very end in infinitive form."
        ),
        VocabEntry(
            id = "v_a1_muessen", german = "müssen", wordClass = "verb",
            verbForms = "müssen • muss • musste • hat gemusst",
            ipa = "/ˈmʏsn̩/", cefrLevel = "A1", category = "Verbs",
            meaningEn = "must / have to", meaningAz = "məcbur olmaq / -malı", meaningTr = "zorunda olmak / -malı",
            exampleDe = "Ich muss früh aufstehen.",
            exampleEn = "I have to get up early.", exampleAz = "Mən tez durmalıyam.", exampleTr = "Erken kalkmam gerekiyor.",
            commonMistake = "'nicht müssen' means 'don't have to', NOT 'must not' (use 'nicht dürfen')."
        ),
        VocabEntry(
            id = "v_a1_lesen", german = "lesen", wordClass = "verb",
            verbForms = "lesen • liest • las • hat gelesen",
            ipa = "/ˈleːzn̩/", cefrLevel = "A1", category = "Routine",
            meaningEn = "to read", meaningAz = "oxumaq", meaningTr = "okumak",
            exampleDe = "Abends lese ich ein Buch.",
            exampleEn = "In the evening I read a book.", exampleAz = "Axşamlar kitab oxuyuram.", exampleTr = "Akşamları kitap okurum.",
        ),

        // --- A2 ELEMENTARY ---
        VocabEntry(
            id = "v_a2_bahnhof", german = "Bahnhof", article = "der", gender = "m", plural = "die Bahnhöfe",
            wordClass = "noun", ipa = "/ˈbaːnhoːf/", cefrLevel = "A2", category = "Travel",
            meaningEn = "train station", meaningAz = "dəmiryolu vağzalı", meaningTr = "tren istasyonu",
            exampleDe = "Wo ist der Hauptbahnhof, bitte?",
            exampleEn = "Where is the main train station, please?", exampleAz = "Zəhmət olmasa, əsas vağzal haradadır?", exampleTr = "Afedersiniz, ana tren garı nerede?",
            compoundNote = "die Bahn (train) + der Hof (yard)"
        ),
        VocabEntry(
            id = "v_a2_fahrkarte", german = "Fahrkarte", article = "die", gender = "f", plural = "die Fahrkarten",
            wordClass = "noun", ipa = "/ˈfaːɐ̯kaʁtə/", cefrLevel = "A2", category = "Travel",
            meaningEn = "travel ticket", meaningAz = "gediş bileti", meaningTr = "yolculuk bileti",
            exampleDe = "Ich brauche eine Fahrkarte nach Köln.",
            exampleEn = "I need a ticket to Cologne.", exampleAz = "Mənə Kölnə bilet lazımdır.", exampleTr = "Köln'e bir bilete ihtiyacım var.",
        ),
        VocabEntry(
            id = "v_a2_termin", german = "Termin", article = "der", gender = "m", plural = "die Termine",
            wordClass = "noun", ipa = "/tɛʁˈmiːn/", cefrLevel = "A2", category = "Health",
            meaningEn = "appointment", meaningAz = "görüş / qəbul vaxtı", meaningTr = "randevu",
            exampleDe = "Ich habe um zehn Uhr einen Termin beim Arzt.",
            exampleEn = "I have a doctor's appointment at ten o'clock.", exampleAz = "Saat onda həkim qəbulum var.", exampleTr = "Saat onda doktor randevum var.",
        ),
        VocabEntry(
            id = "v_a2_arzt", german = "Arzt", article = "der", gender = "m", plural = "die Ärzte",
            wordClass = "noun", ipa = "/aːɐ̯tst/", cefrLevel = "A2", category = "Health",
            meaningEn = "doctor (die Ärztin = female)", meaningAz = "həkim", meaningTr = "doktor",
            exampleDe = "Der Arzt untersucht das Kind.",
            exampleEn = "The doctor examines the child.", exampleAz = "Həkim uşağı müayinə edir.", exampleTr = "Doktor çocuğu muayene ediyor.",
        ),
        VocabEntry(
            id = "v_a2_gesundheit", german = "Gesundheit", article = "die", gender = "f", plural = "—",
            wordClass = "noun", ipa = "/ɡəˈzʊnthaɪt/", cefrLevel = "A2", category = "Health",
            meaningEn = "health / bless you", meaningAz = "sağlamlıq", meaningTr = "sağlık / çok yaşa",
            exampleDe = "Gesundheit ist wichtiger als Geld.",
            exampleEn = "Health is more important than money.", exampleAz = "Sağlamlıq puldan önəmlidir.", exampleTr = "Sağlık paradan daha önemlidir.",
        ),
        VocabEntry(
            id = "v_a2_aufstehen", german = "aufstehen", wordClass = "verb",
            verbForms = "aufstehen • steht auf • stand auf • ist aufgestanden",
            ipa = "/ˈaʊfʃteːən/", cefrLevel = "A2", category = "Routine",
            meaningEn = "to get up (separable)", meaningAz = "oyanmaq / ayağa qalxmaq", meaningTr = "kalkmak (ayrılabilen)",
            exampleDe = "Ich stehe jeden Tag um sieben Uhr auf.",
            exampleEn = "I get up at seven o'clock every day.", exampleAz = "Hər gün saat yeddidə oyanıram.", exampleTr = "Her gün saat yedide kalkıyorum.",
            commonMistake = "Prefix 'auf-' moves to the end in main clauses: Ich stehe früh auf."
        ),
        VocabEntry(
            id = "v_a2_erinnern", german = "sich erinnern", wordClass = "verb",
            verbForms = "erinnern • erinnert • erinnerte • hat erinnert",
            ipa = "/zɪç ɛɐ̯ˈʔɪnɐn/", cefrLevel = "A2", category = "Verbs",
            meaningEn = "to remember (reflexive + an)", meaningAz = "xatırlamaq", meaningTr = "hatırlamak",
            exampleDe = "Ich erinnere mich gern an den Urlaub.",
            exampleEn = "I fondly remember the vacation.", exampleAz = "Tətili məmnuniyyətlə xatırlayıram.", exampleTr = "Tatili keyifle hatırlıyorum.",
        ),
        VocabEntry(
            id = "v_a2_arbeit", german = "Arbeit", article = "die", gender = "f", plural = "die Arbeiten",
            wordClass = "noun", ipa = "/ˈaʁbaɪt/", cefrLevel = "A2", category = "Work",
            meaningEn = "work / job", meaningAz = "iş", meaningTr = "iş / çalışma",
            exampleDe = "Meine Arbeit macht mir Spaß.",
            exampleEn = "I enjoy my job.", exampleAz = "İşimdən zövq alıram.", exampleTr = "İşimden keyif alıyorum.",
        ),
        VocabEntry(
            id = "v_a2_besonders", german = "besonders", wordClass = "adj", ipa = "/bəˈzɔndɐs/",
            cefrLevel = "A2", category = "Expression",
            meaningEn = "especially / particularly", meaningAz = "xüsusilə", meaningTr = "özellikle",
            exampleDe = "Dieses Lied gefällt mir besonders gut.",
            exampleEn = "I especially like this song.", exampleAz = "Bu mahnı mənim xüsusilə xoşuma gəlir.", exampleTr = "Bu şarkı özellikle hoşuma gidiyor.",
        ),
        VocabEntry(
            id = "v_a2_wichtig", german = "wichtig", wordClass = "adj", ipa = "/ˈvɪçtɪç/",
            cefrLevel = "A2", category = "Expression",
            meaningEn = "important", meaningAz = "vacib / əhəmiyyətli", meaningTr = "önemli",
            exampleDe = "Übung ist beim Sprachenlernen wichtig.",
            exampleEn = "Practice is important when learning languages.", exampleAz = "Dil öyrənərkən məşq vacibdir.", exampleTr = "Dil öğrenirken pratik önemlidir.",
            relatedWords = "wichtiger (more important), am wichtigsten (most important)"
        ),
        VocabEntry(
            id = "v_a2_umsteigen", german = "umsteigen", wordClass = "verb",
            verbForms = "umsteigen • steigt um • stieg um • ist umgestiegen",
            ipa = "/ˈʊmʃtaɪɡn̩/", cefrLevel = "A2", category = "Travel",
            meaningEn = "to transfer (trains/buses)", meaningAz = "nəqliyyat dəyişmək", meaningTr = "aktarma yapmak",
            exampleDe = "In Frankfurt müssen wir umsteigen.",
            exampleEn = "In Frankfurt we have to transfer.", exampleAz = "Frankfurtda nəqliyyat dəyişməliyik.", exampleTr = "Frankfurt'ta aktarma yapmamız gerekiyor.",
        ),

        // --- B1 INTERMEDIATE ---
        VocabEntry(
            id = "v_b1_erfahrung", german = "Erfahrung", article = "die", gender = "f", plural = "die Erfahrungen",
            wordClass = "noun", ipa = "/ɛɐ̯ˈfaːʁʊŋ/", cefrLevel = "B1", category = "Work",
            meaningEn = "experience", meaningAz = "təcrübə", meaningTr = "deneyim",
            exampleDe = "Er hat viel Erfahrung im Projektmanagement.",
            exampleEn = "He has a lot of experience in project management.", exampleAz = "Onun layihə idarəetməsində böyük təcrübəsi var.", exampleTr = "Proje yönetiminde çok deneyimi var.",
        ),
        VocabEntry(
            id = "v_b1_meinung", german = "Meinung", article = "die", gender = "f", plural = "die Meinungen",
            wordClass = "noun", ipa = "/ˈmaɪnʊŋ/", cefrLevel = "B1", category = "Discussion",
            meaningEn = "opinion", meaningAz = "fikir / rəy", meaningTr = "görüş / fikir",
            exampleDe = "Meiner Meinung nach ist diese Lösung sinnvoll.",
            exampleEn = "In my opinion, this solution makes sense.", exampleAz = "Mənim fikrimcə, bu həll məntiqlidir.", exampleTr = "Bence bu çözüm mantıklı.",
        ),
        VocabEntry(
            id = "v_b1_bewerbung", german = "Bewerbung", article = "die", gender = "f", plural = "die Bewerbungen",
            wordClass = "noun", ipa = "/bəˈvɛʁbʊŋ/", cefrLevel = "B1", category = "Work",
            meaningEn = "job application", meaningAz = "iş müraciəti", meaningTr = "iş başvurusu",
            exampleDe = "Ich schicke meine Bewerbung per E-Mail.",
            exampleEn = "I am sending my application by email.", exampleAz = "Müraciətimi e-poçtla göndərirəm.", exampleTr = "Başvurumu e-posta ile gönderiyorum.",
        ),
        VocabEntry(
            id = "v_b1_obwohl", german = "obwohl", wordClass = "prep", ipa = "/ɔpˈvoːl/",
            cefrLevel = "B1", category = "Connectors",
            meaningEn = "although (verb goes to end)", meaningAz = "baxmayaraq ki", meaningTr = "-e rağmen / gerçi",
            exampleDe = "Obwohl es regnet, gehen wir spazieren.",
            exampleEn = "Although it is raining, we are going for a walk.", exampleAz = "Yağış yağmasına baxmayaraq gəzməyə gedirik.", exampleTr = "Yağmur yağmasına rağmen yürüyüşe çıkıyoruz.",
            commonMistake = "Always sends the conjugated verb to the end of its clause."
        ),
        VocabEntry(
            id = "v_b1_entscheiden", german = "entscheiden", wordClass = "verb",
            verbForms = "entscheiden • entscheidet • entschied • hat entschieden",
            ipa = "/ɛntˈʃaɪdn̩/", cefrLevel = "B1", category = "Verbs",
            meaningEn = "to decide", meaningAz = "qərar vermək", meaningTr = "karar vermek",
            exampleDe = "Wir müssen uns heute entscheiden.",
            exampleEn = "We have to decide today.", exampleAz = "Biz bu gün qərar verməliyik.", exampleTr = "Bugün karar vermeliyiz.",
        ),
        VocabEntry(
            id = "v_b1_zukunft", german = "Zukunft", article = "die", gender = "f", plural = "—",
            wordClass = "noun", ipa = "/ˈtsuːkʊnft/", cefrLevel = "B1", category = "Discussion",
            meaningEn = "future", meaningAz = "gələcək", meaningTr = "gelecek",
            exampleDe = "In der Zukunft möchte ich in München arbeiten.",
            exampleEn = "In the future I would like to work in Munich.", exampleAz = "Gələcəkdə Münhendə işləmək istəyirəm.", exampleTr = "Gelecekte Münih'te çalışmak istiyorum.",
        ),

        // --- B2 UPPER INTERMEDIATE ---
        VocabEntry(
            id = "v_b2_nachhaltig", german = "nachhaltig", wordClass = "adj", ipa = "/ˈnaːxhaltɪç/",
            cefrLevel = "B2", category = "Academic",
            meaningEn = "sustainable / lasting", meaningAz = "davamlı / dayanıqlı", meaningTr = "sürdürülebilir / kalıcı",
            exampleDe = "Nachhaltige Energie gewinnt weltweit an Bedeutung.",
            exampleEn = "Sustainable energy is gaining importance worldwide.", exampleAz = "Dayanıqlı enerji dünyada getdikcə daha çox əhəmiyyət qazanır.", exampleTr = "Sürdürülebilir enerji dünya çapında önem kazanıyor.",
        ),
        VocabEntry(
            id = "v_b2_voraussetzung", german = "Voraussetzung", article = "die", gender = "f", plural = "die Voraussetzungen",
            wordClass = "noun", ipa = "/foˈʁaʊsˌzɛtsʊŋ/", cefrLevel = "B2", category = "Academic",
            meaningEn = "prerequisite / condition", meaningAz = "ilkin şərt", meaningTr = "ön koşul",
            exampleDe = "Gute Sprachkenntnisse sind eine wichtige Voraussetzung.",
            exampleEn = "Good language skills are an important prerequisite.", exampleAz = "Yaxşı dil bilikləri vacib ilkin şərtdir.", exampleTr = "İyi dil bilgisi önemli bir ön koşuldur.",
        ),
        VocabEntry(
            id = "v_b2_auseinandersetzen", german = "sich auseinandersetzen", wordClass = "verb",
            verbForms = "setzt auseinander • setzte auseinander • hat auseinandergesetzt",
            ipa = "/zɪç aʊsʔaɪˈnandɐˌzɛtsn̩/", cefrLevel = "B2", category = "Academic",
            meaningEn = "to engage deeply with (+ mit)", meaningAz = "dərindən araşdırmaq / məşğul olmaq", meaningTr = "derinlemesine ele almak",
            exampleDe = "Wir setzen uns kritisch mit dem Thema auseinander.",
            exampleEn = "We are engaging critically with the topic.", exampleAz = "Mövzunu tənqidi şəkildə araşdırırıq.", exampleTr = "Konuyu eleştirel olarak ele alıyoruz.",
        ),
        VocabEntry(
            id = "v_b2_zusammenhang", german = "Zusammenhang", article = "der", gender = "m", plural = "die Zusammenhänge",
            wordClass = "noun", ipa = "/tsuˈzamənhaŋ/", cefrLevel = "B2", category = "Academic",
            meaningEn = "context / connection", meaningAz = "kontekst / əlaqə", meaningTr = "bağlam / ilişki",
            exampleDe = "In diesem Zusammenhang ist ein Punkt entscheidend.",
            exampleEn = "In this context, one point is decisive.", exampleAz = "Bu kontekstdə bir məqam həlledicidir.", exampleTr = "Bu bağlamda bir nokta belirleyicidir.",
        ),

        // --- C1 ADVANCED ---
        VocabEntry(
            id = "v_c1_bewaeltigen", german = "bewältigen", wordClass = "verb",
            verbForms = "bewältigen • bewältigt • bewältigte • hat bewältigt",
            ipa = "/bəˈvɛltɪɡn̩/", cefrLevel = "C1", category = "Professional",
            meaningEn = "to master / overcome (a challenge)", meaningAz = "öhdəsindən gəlmək", meaningTr = "üstesinden gelmek / başa çıkmak",
            exampleDe = "Das Team konnte die Krise erfolgreich bewältigen.",
            exampleEn = "The team successfully overcame the crisis.", exampleAz = "Komanda böhranın öhdəsindən uğurla gəldi.", exampleTr = "Ekip krizi başarıyla aştı.",
        ),
        VocabEntry(
            id = "v_c1_hinsichtlich", german = "hinsichtlich", wordClass = "prep", ipa = "/ˈhɪnzɪçtlɪç/",
            cefrLevel = "C1", category = "Academic",
            meaningEn = "with regard to (+ Genitiv)", meaningAz = "baxımından / dair", meaningTr = "bakımından / ilişkin",
            exampleDe = "Hinsichtlich der Kosten bleibt eine Frage offen.",
            exampleEn = "Regarding the costs, one question remains open.", exampleAz = "Xərclər baxımından bir sual açıq qalır.", exampleTr = "Maliyetler açısından bir soru açık kalıyor.",
        ),
        VocabEntry(
            id = "v_c1_erkenntnis", german = "Erkenntnis", article = "die", gender = "f", plural = "die Erkenntnisse",
            wordClass = "noun", ipa = "/ɛɐ̯ˈkɛntnɪs/", cefrLevel = "C1", category = "Academic",
            meaningEn = "insight / finding", meaningAz = "nəticə / elmi qənaət", meaningTr = "bulgu / içgörü",
            exampleDe = "Die Studie liefert überraschende Erkenntnisse.",
            exampleEn = "The study delivers surprising findings.", exampleAz = "Tədqiqat gözlənilməz nəticələr təqdim edir.", exampleTr = "Araştırma şaşırtıcı bulgular sunuyor.",
        ),

        // --- C2 PROFICIENCY ---
        VocabEntry(
            id = "v_c2_ausdrucksweise", german = "Ausdrucksweise", article = "die", gender = "f", plural = "die Ausdrucksweisen",
            wordClass = "noun", ipa = "/ˈaʊsdʁʊksˌvaɪzə/", cefrLevel = "C2", category = "Style",
            meaningEn = "mode of expression / diction", meaningAz = "ifadə tərzi / üslub", meaningTr = "ifade biçimi / üslup",
            exampleDe = "Ihre präzise Ausdrucksweise überzeugt auch im Fachdiskurs.",
            exampleEn = "Her precise diction convinces even in specialist discourse.", exampleAz = "Onun dəqiq ifadə tərzi ixtisaslaşmış müzakirədə də inandırıcıdır.", exampleTr = "Kesin ifade biçimi uzman tartışmalarda da ikna edicidir.",
        ),
        VocabEntry(
            id = "v_c2_nichtsdestotrotz", german = "nichtsdestotrotz", wordClass = "prep", ipa = "/ˌnɪçtsdɛstoˈtʁɔts/",
            cefrLevel = "C2", category = "Style",
            meaningEn = "nevertheless / nonetheless", meaningAz = "buna baxmayaraq", meaningTr = "buna rağmen / yine de",
            exampleDe = "Die Ausgangslage ist komplex; nichtsdestotrotz lohnt sich der Versuch.",
            exampleEn = "The starting situation is complex; nevertheless, the attempt is worthwhile.", exampleAz = "İlkin vəziyyət mürəkkəbdir; buna baxmayaraq cəhd etməyə dəyər.", exampleTr = "Başlangıç durumu karmaşık; yine de denemeye değer.",
        ),
        VocabEntry(
            id = "v_c2_spitzfindig", german = "spitzfindig", wordClass = "adj", ipa = "/ˈʃpɪtsˌfɪndɪç/",
            cefrLevel = "C2", category = "Idioms",
            meaningEn = "hair-splitting / overly subtle", meaningAz = "xırdaçı / həddən artıq incə", meaningTr = "kılı kırk yaran / aşırı inceci",
            exampleDe = "Der Einwand wirkt etwas spitzfindig, trifft aber den Kern.",
            exampleEn = "The objection seems a bit hair-splitting, yet hits the core.", exampleAz = "Etiraz bir az xırdaçı görünür, amma mahiyyətə toxunur.", exampleTr = "İtiraz biraz aşırı inceci görünüyor ama özüne değiniyor.",
        ),
    )
}
