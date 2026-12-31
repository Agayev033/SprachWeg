package com.example.core

import com.example.data.database.LessonEntity
import com.example.data.database.ListeningReadingEntity

/**
 * Zero-migration localization layer for seeded course prompts, quizzes, fill-in-the-blank hints,
 * grammar labels, listening/reading exercises, and DW Learn German metadata/URLs.
 * Keeps existing Room user databases 100% intact across upgrades.
 */
object CourseLocalization {

    data class LocalizedQuiz(
        val question: String,
        val options: List<String>,
        val fillBlankPrompt: String,
    )

    data class LocalizedMediaQuiz(
        val question: String,
        val options: List<String>,
    )

    /** Language files win over the wording built into the code. */
    fun lessonQuiz(lesson: LessonEntity, support: SupportLanguage): LocalizedQuiz {
        val builtIn = builtInQuiz(lesson, support)
        fun pick(english: String, fallback: String) =
            Translations.find(support.code, "$english#${lesson.id}") ?: fallback
        val english = lesson.quizOptionsCsv.split("|").map { it.trim() }
        return LocalizedQuiz(
            question = pick(lesson.quizQuestion, builtIn.question),
            options = builtIn.options.mapIndexed { index, option -> pick(english.getOrElse(index) { option }, option) },
            fillBlankPrompt = pick(lesson.fillBlankPromptDe, builtIn.fillBlankPrompt),
        )
    }

    private fun builtInQuiz(lesson: LessonEntity, support: SupportLanguage): LocalizedQuiz {
        val defaultOptions = lesson.quizOptionsCsv.split("|").map { it.trim() }
        if (support == SupportLanguage.EN) {
            return LocalizedQuiz(
                question = lesson.quizQuestion,
                options = defaultOptions,
                fillBlankPrompt = lesson.fillBlankPromptDe,
            )
        }
        val localized = when (support) {
            SupportLanguage.AZ -> lessonQuizzesAz[lesson.id]
            SupportLanguage.TR -> lessonQuizzesTr[lesson.id]
            SupportLanguage.EN -> null
        } ?: com.example.data.seed.SeedOfflineCoursePacks.localizedQuiz(lesson.id, support)
        return localized ?: LocalizedQuiz(lesson.quizQuestion, defaultOptions, lesson.fillBlankPromptDe)
    }

    fun mediaQuiz(item: ListeningReadingEntity, support: SupportLanguage): LocalizedMediaQuiz {
        val defaultOptions = item.optionsCsv.split("|").map { it.trim() }
        if (support == SupportLanguage.EN) {
            return LocalizedMediaQuiz(item.question, defaultOptions)
        }
        val localized = when (support) {
            SupportLanguage.AZ -> mediaQuizzesAz[item.id]
            SupportLanguage.TR -> mediaQuizzesTr[item.id]
            SupportLanguage.EN -> null
        }
        return localized ?: LocalizedMediaQuiz(item.question, defaultOptions)
    }

    fun mediaKindLabel(kind: String, support: SupportLanguage): String = when (kind.lowercase()) {
        "listening" -> pickLocalized(support, "Listening", "Dinləmə", "Dinleme")
        "reading" -> pickLocalized(support, "Reading", "Oxuma", "Okuma")
        else -> kind.replaceFirstChar(Char::titlecase)
    }

    fun grammarCategory(category: String, support: SupportLanguage): String = when (category) {
        "Articles & Gender" -> pickLocalized(support, category, "Artikllar və cins", "Artikeller ve cinsiyet")
        "Verb Conjugation" -> pickLocalized(support, category, "Feillərin təsrifi", "Fiil çekimi")
        "Cases" -> pickLocalized(support, category, "İsmin halları", "İsmin halleri")
        "Tenses" -> pickLocalized(support, category, "Zamanlar", "Zamanlar")
        "Sentence Structure" -> pickLocalized(support, category, "Cümlə quruluşu", "Cümle yapısı")
        "Prepositions" -> pickLocalized(support, category, "Sözönülər", "Edatlar")
        "Mood" -> pickLocalized(support, category, "Feil şəkli", "Kip")
        "Voice" -> pickLocalized(support, category, "Məchul növ", "Çatı")
        "Academic Register" -> pickLocalized(support, category, "Akademik üslub", "Akademik üslup")
        "Style & Cohesion" -> pickLocalized(support, category, "Üslub və rabitə", "Üslup ve tutarlılık")
        else -> category
    }

    fun grammarTableTitle(title: String, support: SupportLanguage): String = when (title) {
        "Definite vs Indefinite (Nominative)" -> pickLocalized(support, title, "Müəyyən və qeyri-müəyyən (Nominativ)", "Belirli ve belirsiz (Nominativ)")
        "Definite Article Declension" -> pickLocalized(support, title, "Müəyyən artikl hallanması", "Belirli artikel çekimi")
        "Common Past Forms" -> pickLocalized(support, title, "Əsas keçmiş zaman formaları", "Yaygın geçmiş zaman formları")
        "Subordinate Conjunctions" -> pickLocalized(support, title, "Budaq cümlə bağlayıcıları", "Yan cümle bağlaçları")
        "Key Konjunktiv II Forms" -> pickLocalized(support, title, "Əsas Konjunktiv II formaları", "Temel Konjunktiv II formları")
        else -> title
    }

    fun grammarTableCell(cell: String, support: SupportLanguage): String = when (cell) {
        "Masculine" -> pickLocalized(support, cell, "Kişi", "Eril")
        "Feminine" -> pickLocalized(support, cell, "Qadın", "Dişil")
        "Neuter" -> pickLocalized(support, cell, "Orta", "Nötr")
        "Plural" -> pickLocalized(support, cell, "Cəm", "Çoğul")
        "to go" -> pickLocalized(support, cell, "getmək", "gitmek")
        "to speak" -> pickLocalized(support, cell, "danışmaq", "konuşmak")
        "to be" -> pickLocalized(support, cell, "olmaq", "olmak")
        "to have" -> pickLocalized(support, cell, "malik olmaq", "sahip olmak")
        else -> cell
    }

    fun dwLocalizedTitle(id: String, fallback: String, support: SupportLanguage): String = when (id) {
        "dw_nicos_a1" -> pickLocalized(support, fallback, "Nicos Weg — A1 (Başlanğıc)", "Nicos Weg — A1 (Başlangıç)")
        "dw_nicos_a2" -> pickLocalized(support, fallback, "Nicos Weg — A2 (Elementar)", "Nicos Weg — A2 (Temel)")
        "dw_nicos_b1" -> pickLocalized(support, fallback, "Nicos Weg — B1 (Orta)", "Nicos Weg — B1 (Orta)")
        "dw_deutschtrainer" -> pickLocalized(support, fallback, "Deutschtrainer — 100 gündəlik mövzu", "Deutschtrainer — 100 Günlük Konu")
        else -> fallback
    }

    fun dwLocalizedCategory(category: String, support: SupportLanguage): String = when (category) {
        "Video Course" -> pickLocalized(support, category, "Video kurs", "Video kursu")
        "Vocabulary & Audio" -> pickLocalized(support, category, "Lüğət və audio", "Kelime ve ses")
        "Interactive Story" -> pickLocalized(support, category, "İnteraktiv hekayə", "İnteraktif hikâye")
        "News & Reading" -> pickLocalized(support, category, "Xəbər və oxuma", "Haber ve okuma")
        "Authentic Video" -> pickLocalized(support, category, "Real video", "Gerçek video")
        "Slow Audio News" -> pickLocalized(support, category, "Yavaş audio xəbərlər", "Yavaş sesli haberler")
        "Full Course Portal" -> pickLocalized(support, category, "Tam kurs portalı", "Tam kurs portalı")
        "Workplace German" -> pickLocalized(support, category, "İş alman dili", "İş Almancası")
        "Exercises & Practice" -> pickLocalized(support, category, "Məşqlər və tapşırıqlar", "Alıştırmalar")
        "Learning Game & App" -> pickLocalized(support, category, "Oyun və tətbiq", "Oyun ve uygulama")
        "Open Textbook (CC)" -> pickLocalized(support, category, "Açıq dərslik (CC)", "Açık ders kitabı (CC)")
        "Grammar Reference" -> pickLocalized(support, category, "Qrammatika bələdçisi", "Dilbilgisi rehberi")
        "Podcast & Transcripts" -> pickLocalized(support, category, "Podkast və transkript", "Podcast ve transkript")
        "Exam Board Portal" -> pickLocalized(support, category, "Rəsmi imtahan portalı", "Resmi sınav portalı")
        else -> category
    }

    fun dwLocalizedLicense(status: String, support: SupportLanguage): String = when {
        status.contains("CC BY", ignoreCase = true) ->
            pickLocalized(support, status, "Açıq lisenziya (CC BY 4.0) — UT Austin COERLL", "Açık lisans (CC BY 4.0) — UT Austin COERLL")
        status.contains("BAMF", ignoreCase = true) || status.contains("vhs", ignoreCase = true) ->
            pickLocalized(support, status, "Pulsuz dövlət portalı (DVV/BAMF) — xarici keçid", "Ücretsiz kamu portalı (DVV/BAMF) — harici bağlantı")
        status.contains("Goethe", ignoreCase = true) ->
            pickLocalized(support, status, "Rəsmi Goethe-Institut — pulsuz onlayn giriş", "Resmi Goethe-Institut — ücretsiz çevrimiçi erişim")
        status.contains("Schubert", ignoreCase = true) ->
            pickLocalized(support, status, "Pulsuz nəşriyyat məşqləri — xarici keçid", "Ücretsiz yayınevi alıştırmaları — harici bağlantı")
        status.contains("telc", ignoreCase = true) || status.contains("TestDaF", ignoreCase = true) || status.contains("ÖSD", ignoreCase = true) ->
            pickLocalized(support, status, "Rəsmi imtahan təşkilatı — xarici keçid", "Resmi sınav kurumu — harici bağlantı")
        status.contains("Public free", ignoreCase = true) || status.contains("Free web", ignoreCase = true) ->
            pickLocalized(support, status, "Pulsuz veb resursu — xarici keçid", "Ücretsiz web kaynağı — harici bağlantı")
        status.contains("streaming only", ignoreCase = true) ->
            pickLocalized(support, status, "Rəsmi DW — yalnız onlayn izləmə (DRM/müəllif hüquqları qorunur)", "Resmi DW — yalnızca çevrimiçi izleme (DRM/telif korunur)")
        status.contains("podcast", ignoreCase = true) ->
            pickLocalized(support, status, "Rəsmi DW — onlayn yayım və rəsmi podkast", "Resmi DW — çevrimiçi yayın ve resmi podcast")
        status.contains("offline packs", ignoreCase = true) ->
            pickLocalized(support, status, "Rəsmi DW — oflayn paketlər üçün DW portalına baxın", "Resmi DW — çevrimdışı paketler için DW portalını kontrol edin")
        status.contains("Transcript", ignoreCase = true) ->
            pickLocalized(support, status, "Rəsmi DW — transkript və audio DW portalında", "Resmi DW — transkript ve ses DW portalında")
        else ->
            pickLocalized(support, status, "Rəsmi mənbə — onlayn / xarici keçid", "Resmi kaynak — çevrimiçi / harici bağlantı")
    }

    // DW gives every language its own course number, so only the locale cannot be swapped.
    private val nicosWeg = mapOf(
        "36519789" to mapOf("en" to "36519789", "tr" to "54846011", "de" to "36519687"),
        "36519797" to mapOf("en" to "36519797", "tr" to "47993853", "de" to "36519709"),
    )

    fun dwPortalUrl(baseEnUrl: String, uiLanguage: UiLanguage, support: SupportLanguage): String {
        val id = baseEnUrl.substringAfterLast("/c-", "")
        // Nicos Weg B1 exists only in German. 36519800 is the old, broken address.
        if (id == "36519800" || id == "36519718") return "https://learngerman.dw.com/de/nicos-weg/c-36519718"
        val course = nicosWeg[id] ?: return baseEnUrl
        val locale = when {
            uiLanguage == UiLanguage.DE -> "de"
            uiLanguage == UiLanguage.TR || support == SupportLanguage.TR -> "tr"
            else -> "en"
        }
        return "https://learngerman.dw.com/$locale/nicos-weg/c-${course.getValue(locale)}"
    }

    private val lessonQuizzesAz: Map<String, LocalizedQuiz> = mapOf(
        "l_a0_1" to LocalizedQuiz(
            question = "Alman dilində 'Wasser' sözündəki 'W' hərfi necə tələffüz olunur?",
            options = listOf("İngiliscə 'W' kimi", "'V' kimi", "'F' kimi", "Oxunmur"),
            fillBlankPrompt = "Die ___ ist sehr ruhig. (küçə)",
        ),
        "l_a0_2" to LocalizedQuiz(
            question = "Rəsmi idarə görüşü üçün hansı salamlaşma daha uyğundur?",
            options = listOf("Tschüss", "Guten Tag", "Hey du", "Bis bald"),
            fillBlankPrompt = "Einen Kaffee, ___. (zəhmət olmasa)",
        ),
        "l_a0_3" to LocalizedQuiz(
            question = "Həftənin bütün günlərinə (məs., Montag) hansı artikl uyğundur?",
            options = listOf("die", "das", "der", "ein"),
            fillBlankPrompt = "Am ___ habe ich Deutschkurs. (bazar ertəsi)",
        ),
        "l_a1_1" to LocalizedQuiz(
            question = "Təbii alman dilində 'Mən evə gedirəm' necə deyilir?",
            options = listOf("Ich gehe zu Hause", "Ich gehe nach Hause", "Ich gehe in Haus", "Ich gehe im Haus"),
            fillBlankPrompt = "Ich trinke morgens ___ Kaffee. (heç / yox)",
        ),
        "l_a1_2" to LocalizedQuiz(
            question = "Düzgün təsrifi seçin: 'Er ___ sehr gut Deutsch.'",
            options = listOf("sprechen", "spreche", "spricht", "sprecht"),
            fillBlankPrompt = "Hast du eine ___? (bacı)",
        ),
        "l_a1_3" to LocalizedQuiz(
            question = "Hansı cümlədə Akkusativ düzgün işlənib?",
            options = listOf("Ich kaufe ein Kaffee", "Ich kaufe einen Kaffee", "Ich kaufe einer Kaffee", "Ich kaufe dem Kaffee"),
            fillBlankPrompt = "Das ___ schmeckt sehr frisch. (çörək)",
        ),
        "l_a1_4" to LocalizedQuiz(
            question = "'können' kimi modal feillə əsas feil harada dayanır?",
            options = listOf("1-ci yerdə", "Modaldan dərhal sonra", "Cümlənin ən sonunda (məsdər)", "Yazılmır"),
            fillBlankPrompt = "Ich ___ dir helfen. (edə bilərəm)",
        ),
        "l_a2_1" to LocalizedQuiz(
            question = "Düzgün halı seçin: 'Ich gehe in ___ Bahnhof.' (içəri hərəkət)",
            options = listOf("der", "dem", "den", "des"),
            fillBlankPrompt = "Ich brauche eine ___ nach Köln. (bilet)",
        ),
        "l_a2_2" to LocalizedQuiz(
            question = "'beim' qısaldılmış forması nə deməkdir?",
            options = listOf("bei der", "bei den", "bei dem", "bei das"),
            fillBlankPrompt = "Ich habe morgen einen ___ beim Arzt. (qəbul)",
        ),
        "l_a2_3" to LocalizedQuiz(
            question = "'aufstehen' feilinin 'ich' üçün Perfekt forması hansıdır?",
            options = listOf("Ich habe aufgestanden", "Ich bin geaufstanden", "Ich bin aufgestanden", "Ich habe aufgesteht"),
            fillBlankPrompt = "Ich stehe jeden Tag früh ___. (oyanmaq — ön şəkilçi)",
        ),
        "l_b1_1" to LocalizedQuiz(
            question = "'obwohl' bağlayıcısından sonra təsriflənən feil harada olur?",
            options = listOf("1-ci yerdə", "2-ci yerdə", "Budaq cümlənin sonunda", "Mübtədadan sonra"),
            fillBlankPrompt = "Meiner ___ nach ist das richtig. (fikrimcə)",
        ),
        "l_b2_1" to LocalizedQuiz(
            question = "'sich auseinandersetzen' feili hansı sözönü ilə işlənir?",
            options = listOf("für", "mit", "über", "gegen"),
            fillBlankPrompt = "Gute Sprachkenntnisse sind eine wichtige ___. (şərt)",
        ),
        "l_c1_1" to LocalizedQuiz(
            question = "'hinsichtlich' rəsmi sözönüsü hansı halı tələb edir?",
            options = listOf("Nominativ", "Akkusativ", "Dativ", "Genitiv"),
            fillBlankPrompt = "___ der Kosten bleibt eine Frage offen. (baxımından)",
        ),
        "l_c2_1" to LocalizedQuiz(
            question = "'spitzfindig' sözünün ən yaxın mənası nədir?",
            options = listOf("Səxavətli", "Həddən artıq incəlikçi / xırdavatçı", "Təcili", "Ehtiyatsız"),
            fillBlankPrompt = "Die Lage ist komplex; ___ lohnt sich der Versuch. (buna baxmayaraq)",
        ),
    )

    private val lessonQuizzesTr: Map<String, LocalizedQuiz> = mapOf(
        "l_a0_1" to LocalizedQuiz(
            question = "Almancada 'Wasser' kelimesindeki 'W' harfi nasıl okunur?",
            options = listOf("İngilizce 'W' gibi", "'V' gibi", "'F' gibi", "Okunmaz"),
            fillBlankPrompt = "Die ___ ist sehr ruhig. (cadde)",
        ),
        "l_a0_2" to LocalizedQuiz(
            question = "Resmi bir randevu için hangi selamlaşma en uygundur?",
            options = listOf("Tschüss", "Guten Tag", "Hey du", "Bis bald"),
            fillBlankPrompt = "Einen Kaffee, ___. (lütfen)",
        ),
        "l_a0_3" to LocalizedQuiz(
            question = "Haftanın TÜM günleri (ör. Montag) hangi artikeli alır?",
            options = listOf("die", "das", "der", "ein"),
            fillBlankPrompt = "Am ___ habe ich Deutschkurs. (pazartesi)",
        ),
        "l_a1_1" to LocalizedQuiz(
            question = "Doğal Almancada 'Eve gidiyorum' nasıl denir?",
            options = listOf("Ich gehe zu Hause", "Ich gehe nach Hause", "Ich gehe in Haus", "Ich gehe im Haus"),
            fillBlankPrompt = "Ich trinke morgens ___ Kaffee. (hiç / değil)",
        ),
        "l_a1_2" to LocalizedQuiz(
            question = "Doğru çekimi seçin: 'Er ___ sehr gut Deutsch.'",
            options = listOf("sprechen", "spreche", "spricht", "sprecht"),
            fillBlankPrompt = "Hast du eine ___? (kız kardeş)",
        ),
        "l_a1_3" to LocalizedQuiz(
            question = "Hangi cümle Akkusativ'i doğru kullanır?",
            options = listOf("Ich kaufe ein Kaffee", "Ich kaufe einen Kaffee", "Ich kaufe einer Kaffee", "Ich kaufe dem Kaffee"),
            fillBlankPrompt = "Das ___ schmeckt sehr frisch. (ekmek)",
        ),
        "l_a1_4" to LocalizedQuiz(
            question = "'können' gibi modal fiillerle asıl fiil nereye gider?",
            options = listOf("1. sıraya", "Modaldan hemen sonra", "Cümlenin en sonuna (mastar)", "Düşer"),
            fillBlankPrompt = "Ich ___ dir helfen. (-ebilirim)",
        ),
        "l_a2_1" to LocalizedQuiz(
            question = "Doğru hali seçin: 'Ich gehe in ___ Bahnhof.' (içeri hareket)",
            options = listOf("der", "dem", "den", "des"),
            fillBlankPrompt = "Ich brauche eine ___ nach Köln. (bilet)",
        ),
        "l_a2_2" to LocalizedQuiz(
            question = "'beim' kısaltması neyin birleşimidir?",
            options = listOf("bei der", "bei den", "bei dem", "bei das"),
            fillBlankPrompt = "Ich habe morgen einen ___ beim Arzt. (randevu)",
        ),
        "l_a2_3" to LocalizedQuiz(
            question = "'aufstehen' fiilinin 'ich' için Perfekt şekli nedir?",
            options = listOf("Ich habe aufgestanden", "Ich bin geaufstanden", "Ich bin aufgestanden", "Ich habe aufgesteht"),
            fillBlankPrompt = "Ich stehe jeden Tag früh ___. (kalkmak — önek)",
        ),
        "l_b1_1" to LocalizedQuiz(
            question = "'obwohl' bağlacından sonra çekimli fiil nereye konur?",
            options = listOf("1. sıraya", "2. sıraya", "Yan cümlenin sonuna", "Özneden sonra"),
            fillBlankPrompt = "Meiner ___ nach ist das richtig. (bence / görüş)",
        ),
        "l_b2_1" to LocalizedQuiz(
            question = "'sich auseinandersetzen' fiili hangi edatla kullanılır?",
            options = listOf("für", "mit", "über", "gegen"),
            fillBlankPrompt = "Gute Sprachkenntnisse sind eine wichtige ___. (ön koşul)",
        ),
        "l_c1_1" to LocalizedQuiz(
            question = "'hinsichtlich' resmi edatı hangi hali ister?",
            options = listOf("Nominativ", "Akkusativ", "Dativ", "Genitiv"),
            fillBlankPrompt = "___ der Kosten bleibt eine Frage offen. (bakımından)",
        ),
        "l_c2_1" to LocalizedQuiz(
            question = "'spitzfindig' kelimesinin en yakın anlamı nedir?",
            options = listOf("Cömert", "Kılı kırk yaran / aşırı incelikli", "Acil", "Dikkatsiz"),
            fillBlankPrompt = "Die Lage ist komplex; ___ lohnt sich der Versuch. (yine de)",
        ),
    )

    private val mediaQuizzesAz: Map<String, LocalizedMediaQuiz> = mapOf(
        "lr_a1_cafe" to LocalizedMediaQuiz("Qonaq qəhvəsini necə istəyir?", listOf("Şəkərlə", "Südlə", "Qara (südsüz)", "Buzlu")),
        "lr_a1_berlin" to LocalizedMediaQuiz("O, məktəbə getməzdən əvvəl nə alır?", listOf("Alma", "Təzə çörək", "Bilet", "Masa")),
        "lr_a2_bahnhof" to LocalizedMediaQuiz("Frankfurt sərnişinləri harada qatar dəyişməlidir?", listOf("Berlin", "Münhen", "Bonn", "Hamburq")),
        "lr_b1_homeoffice" to LocalizedMediaQuiz("Uzaqdan iş haqqında hansı mənfi cəhət qeyd olunur?", listOf("Yüksək qiymətlər", "Komandada şəxsi ünsiyyətin çatışmaması", "Uzun yol", "İnternetin olmaması")),
        "lr_b2_klima" to LocalizedMediaQuiz("Hansı məqam vacib şərt adlandırılır?", listOf("Bütün dəmir yollarını bağlamaq", "Nəqliyyat və həyat keyfiyyətinin birlikdə təhlili", "Vergiləri dərhal artırmaq", "Velosipedləri qadağan etmək")),
    )

    private val mediaQuizzesTr: Map<String, LocalizedMediaQuiz> = mapOf(
        "lr_a1_cafe" to LocalizedMediaQuiz("Misafir kahvesini nasıl istiyor?", listOf("Şekerli", "Sütlü", "Sade (sütsüz)", "Buzlu")),
        "lr_a1_berlin" to LocalizedMediaQuiz("Okula gitmeden önce ne alıyor?", listOf("Elma", "Taze ekmek", "Bilet", "Masa")),
        "lr_a2_bahnhof" to LocalizedMediaQuiz("Frankfurt yolcuları nerede aktarma yapmalıdır?", listOf("Berlin", "Münih", "Bonn", "Hamburg")),
        "lr_b1_homeoffice" to LocalizedMediaQuiz("Uzaktan çalışma hakkında hangi dezavantaj belirtiliyor?", listOf("Yüksek fiyatlar", "Ekip içi yüz yüze iletişimin eksikliği", "Uzun ulaşım", "İnternet yokluğu")),
        "lr_b2_klima" to LocalizedMediaQuiz("Önemli bir ön koşul olarak ne gösteriliyor?", listOf("Tüm tren hatlarını kapatmak", "Ulaşım ve yaşam kalitesinin birlikte değerlendirilmesi", "Vergileri hemen artırmak", "Bisikletleri yasaklamak")),
    )
}
