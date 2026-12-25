package com.example.data.seed

import com.example.data.database.AchievementEntity
import com.example.data.database.DownloadItemEntity
import com.example.data.database.DwResourceEntity
import com.example.data.database.ListeningReadingEntity
import com.example.data.database.ResearchItemEntity

object SeedDwAndMedia {

    val dwResources: List<DwResourceEntity> = listOf(
        DwResourceEntity(
            id = "dw_nicos_a1", courseKey = "nicos_weg", courseTitle = "Nicos Weg",
            title = "Nicos Weg — A1 (Beginner)", cefrLevel = "A1", category = "Video Course",
            descriptionEn = "DW's flagship telenovela course following Nico's arrival in Germany with interactive exercises, vocabulary, and grammar notes.",
            descriptionAz = "Nikonun Almaniyaya gəlişini izləyən interaktiv video kurs, lüğət və qrammatika bölmələri ilə.",
            descriptionTr = "Nico'nun Almanya'ya gelişini konu alan interaktif video kursu, kelime ve dilbilgisi alıştırmalarıyla.",
            officialUrl = "https://learngerman.dw.com/en/nicos-weg/c-36519789",
            mediaType = "video_course", hasSubtitles = true,
            licenseStatus = "DW Official — Online streaming / external access",
            isOfflinePermitted = false, verifiedDate = "2026-12-24"
        ),
        DwResourceEntity(
            id = "dw_nicos_a2", courseKey = "nicos_weg", courseTitle = "Nicos Weg",
            title = "Nicos Weg — A2 (Elementary)", cefrLevel = "A2", category = "Video Course",
            descriptionEn = "Continue Nico's journey through housing, work, health, and everyday social communication in Germany.",
            descriptionAz = "Mənzil, iş, sağlamlıq və gündəlik ünsiyyət mövzularında A2 səviyyəli davam kursu.",
            descriptionTr = "Konut, iş, sağlık ve günlük sosyal iletişim konularıyla A2 devam kursu.",
            officialUrl = "https://learngerman.dw.com/en/nicos-weg/c-36519797",
            mediaType = "video_course", hasSubtitles = true,
            licenseStatus = "DW Official — Online streaming / external access",
            isOfflinePermitted = false, verifiedDate = "2026-12-24"
        ),
        DwResourceEntity(
            id = "dw_nicos_b1", courseKey = "nicos_weg", courseTitle = "Nicos Weg",
            title = "Nicos Weg — B1 (Intermediate)", cefrLevel = "B1", category = "Video Course",
            descriptionEn = "Build independent fluency with workplace challenges, discussions, culture, and exam-ready grammar.",
            descriptionAz = "İş həyatı, müzakirələr, mədəniyyət və imtahan qrammatikası ilə müstəqil alman dili.",
            descriptionTr = "İş hayatı, tartışmalar, kültür ve sınav dilbilgisi ile bağımsız Almanca.",
            officialUrl = "https://learngerman.dw.com/en/nicos-weg/c-36519800",
            mediaType = "video_course", hasSubtitles = true,
            licenseStatus = "DW Official — Online streaming / external access",
            isOfflinePermitted = false, verifiedDate = "2026-12-24"
        ),
        DwResourceEntity(
            id = "dw_deutschtrainer", courseKey = "deutschtrainer", courseTitle = "Deutschtrainer",
            title = "Deutschtrainer — 100 Everyday Topics", cefrLevel = "A1", category = "Vocabulary & Audio",
            descriptionEn = "Bite-sized vocabulary and listening drills covering 100 everyday situations from greetings to shopping.",
            descriptionAz = "Salamlaşmadan alış-verişə qədər 100 gündəlik mövzunu əhatə edən qısa audio və lüğət dərsləri.",
            descriptionTr = "Selamlaşmadan alışverişe 100 günlük konuyu kapsayan kısa ses ve kelime dersleri.",
            officialUrl = "https://learngerman.dw.com/en/deutschtrainer/c-56705009",
            mediaType = "vocabulary", hasSubtitles = true,
            licenseStatus = "DW Official — Check DW portal for app offline packs",
            isOfflinePermitted = false, verifiedDate = "2026-12-24"
        ),
        DwResourceEntity(
            id = "dw_harry", courseKey = "harry", courseTitle = "Harry – gefangen in der Zeit",
            title = "Harry – gefangen in der Zeit (A1–A2)", cefrLevel = "A2", category = "Interactive Story",
            descriptionEn = "100 story-driven episodes set in the Black Forest where Harry is trapped in a time loop, packed with grammar and culture.",
            descriptionAz = "Qara meşədə zaman dövrəsində qalan Harri haqqında 100 bölümlük interaktiv kurs.",
            descriptionTr = "Kara Orman'da zaman döngüsüne hapsolan Harry'yi konu alan 100 bölümlük interaktif kurs.",
            officialUrl = "https://learngerman.dw.com/en/harry-gefangen-in-der-zeit/c-56404237",
            mediaType = "video_course", hasSubtitles = true,
            licenseStatus = "DW Official — Online streaming / external access",
            isOfflinePermitted = false, verifiedDate = "2026-12-24"
        ),
        DwResourceEntity(
            id = "dw_top_thema", courseKey = "top_thema", courseTitle = "Top-Thema mit Vokabeln",
            title = "Top-Thema mit Vokabeln (B1)", cefrLevel = "B1", category = "News & Reading",
            descriptionEn = "Weekly current-affairs reading and audio reports with built-in vocabulary glossaries and comprehension tasks.",
            descriptionAz = "Lüğət izahları və anlama sualları ilə aktual xəbər mətnləri və audioları.",
            descriptionTr = "Kelime açıklamaları ve anlama sorularıyla güncel haber metinleri ve ses kayıtları.",
            officialUrl = "https://learngerman.dw.com/en/top-thema/s-8031",
            mediaType = "reading", hasSubtitles = true,
            licenseStatus = "DW Official — Transcript & audio via DW portal",
            isOfflinePermitted = false, verifiedDate = "2026-12-24"
        ),
        DwResourceEntity(
            id = "dw_video_thema", courseKey = "video_thema", courseTitle = "Video-Thema",
            title = "Video-Thema (B2–C1)", cefrLevel = "B2", category = "Authentic Video",
            descriptionEn = "Real DW-TV reports covering science, society, and innovation with transcripts and upper-intermediate exercises.",
            descriptionAz = "Elm, cəmiyyət və innovasiyaya aid real DW-TV reportajları və transkriptlər.",
            descriptionTr = "Bilim, toplum ve yenilik konularında gerçek DW-TV haberleri ve transkriptler.",
            officialUrl = "https://learngerman.dw.com/en/video-thema/s-12165",
            mediaType = "video_course", hasSubtitles = true,
            licenseStatus = "DW Official — Online streaming only (DRM/terms respected)",
            isOfflinePermitted = false, verifiedDate = "2026-12-24"
        ),
        DwResourceEntity(
            id = "dw_langsam", courseKey = "langsam", courseTitle = "Langsam gesprochene Nachrichten",
            title = "Langsam gesprochene Nachrichten (B2–C2)", cefrLevel = "B2", category = "Slow Audio News",
            descriptionEn = "Daily world news read clearly at a measured pace by professional German speakers, ideal for advanced listening.",
            descriptionAz = "Peşəkar diktorlar tərəfindən aydın və yavaş oxunan gündəlik dünya xəbərləri.",
            descriptionTr = "Profesyonel spikerler tarafından anlaşılır ve yavaş okunan günlük dünya haberleri.",
            officialUrl = "https://learngerman.dw.com/en/langsam-gesprochene-nachrichten/s-60040332",
            mediaType = "audio_news", hasSubtitles = true,
            licenseStatus = "DW Official — Streaming & official podcast feeds",
            isOfflinePermitted = false, verifiedDate = "2026-12-24"
        ),
    )

    val listeningReadingItems: List<ListeningReadingEntity> = listOf(
        ListeningReadingEntity(
            id = "lr_a1_cafe", kind = "listening", cefrLevel = "A1",
            titleDe = "Im Café", titleEn = "At the Café", titleAz = "Kafedə", titleTr = "Kafede",
            transcriptDe = "Guten Tag! Ich möchte bitte einen Kaffee und ein Stück Apfelkuchen. Gern! Möchten Sie den Kaffee mit Milch? Nein, danke, nur schwarz.",
            translationEn = "Good day! I would like a coffee and a piece of apple cake, please. Gladly! Would you like milk with the coffee? No thanks, just black.",
            translationAz = "Hər vaxtınız xeyir! Bir qəhvə və bir dilim alma piroqu istəyirəm. Məmnuniyyətlə! Qəhvəni südlə istəyirsiniz? Xeyr, təşəkkür, sadəcə qara.",
            translationTr = "İyi günler! Bir kahve ve bir dilim elmalı kek rica ediyorum. Memnuniyetle! Kahvenizi sütlü mü istersiniz? Hayır teşekkürler, sade.",
            question = "How does the guest want their coffee?",
            optionsCsv = "With sugar|With milk|Black (no milk)|Iced",
            correctIndex = 2,
            dictationSentence = "Ich möchte bitte einen Kaffee."
        ),
        ListeningReadingEntity(
            id = "lr_a1_berlin", kind = "reading", cefrLevel = "A1",
            titleDe = "Ein Morgen in Berlin", titleEn = "A Morning in Berlin", titleAz = "Berlində bir səhər", titleTr = "Berlin'de Bir Sabah",
            transcriptDe = "Am Montag geht meine Schwester früh aus dem Haus. Die Straße ist ruhig. Sie kauft frisches Brot und trinkt einen warmen Kaffee. Danach liest sie ein Buch und fährt mit der Bahn zur Schule.",
            translationEn = "On Monday my sister leaves the house early. The street is quiet. She buys fresh bread and drinks a warm coffee. Afterward she reads a book and takes the train to school.",
            translationAz = "Bazar ertəsi bacım evdən tez çıxır. Küçə sakitdir. O təzə çörək alır və isti qəhvə içir. Sonra kitab oxuyur və qatarla məktəbə gedir.",
            translationTr = "Pazartesi günü kız kardeşim evden erken çıkar. Cadde sakin. Taze ekmek alır ve sıcak bir kahve içer. Sonra kitap okur ve trenle okula gider.",
            question = "What does she buy before going to school?",
            optionsCsv = "An apple|Fresh bread|A ticket|A table",
            correctIndex = 1,
            dictationSentence = "Die Straße ist ruhig."
        ),
        ListeningReadingEntity(
            id = "lr_a2_bahnhof", kind = "listening", cefrLevel = "A2",
            titleDe = "Durchsage am Bahnhof", titleEn = "Station Announcement", titleAz = "Vağzal elanı", titleTr = "İstasyon Anonsu",
            transcriptDe = "Achtung am Gleis vier: Der Regionalexpress nach Köln hat heute zehn Minuten Verspätung. Fahrgäste nach Frankfurt müssen in Bonn umsteigen. Wir bitten um Verständnis.",
            translationEn = "Attention on platform four: The regional express to Cologne is ten minutes delayed today. Passengers to Frankfurt must transfer in Bonn. Thank you for your understanding.",
            translationAz = "Dördüncü yolda diqqət: Kölnə gedən qatar bu gün on dəqiqə gecikir. Frankfurta gedənlər Bonnda nəqliyyat dəyişməlidir.",
            translationTr = "Dördüncü peronda dikkat: Köln bölgesel treni bugün on dakika gecikmeli. Frankfurt yolcuları Bonn'da aktarma yapmalıdır.",
            question = "Where must Frankfurt passengers transfer?",
            optionsCsv = "Berlin|Munich|Bonn|Hamburg",
            correctIndex = 2,
            dictationSentence = "In Frankfurt müssen wir umsteigen."
        ),
        ListeningReadingEntity(
            id = "lr_b1_homeoffice", kind = "reading", cefrLevel = "B1",
            titleDe = "Arbeiten von zu Hause", titleEn = "Working from Home", titleAz = "Evdən işləmək", titleTr = "Evden Çalışmak",
            transcriptDe = "Viele Menschen entscheiden sich in der Zukunft für flexibles Arbeiten. Meiner Meinung nach spart man Zeit auf dem Weg zur Arbeit, obwohl der persönliche Kontakt im Team manchmal fehlt.",
            translationEn = "Many people are choosing flexible work for the future. In my opinion, one saves commuting time, although personal team contact is sometimes missing.",
            translationAz = "Bir çox insan gələcəkdə çevik iş rejimini seçir. Mənim fikrimcə, yolda vaxta qənaət olunur, baxmayaraq ki, komandada şəxsi ünsiyyət bəzən çatışmır.",
            translationTr = "Birçok insan gelecekte esnek çalışmayı seçiyor. Bence yolda zaman kazanılıyor ama ekip içi yüz yüze iletişim bazen eksik kalıyor.",
            question = "What drawback is mentioned about remote work?",
            optionsCsv = "Higher prices|Missing personal team contact|Longer commutes|No internet",
            correctIndex = 1,
            dictationSentence = "Meiner Meinung nach spart man Zeit."
        ),
        ListeningReadingEntity(
            id = "lr_b2_klima", kind = "reading", cefrLevel = "B2",
            titleDe = "Nachhaltige Städte", titleEn = "Sustainable Cities", titleAz = "Dayanıqlı şəhərlər", titleTr = "Sürdürülebilir Şehirler",
            transcriptDe = "Nachhaltige Energie gewinnt in europäischen Städten weltweit an Bedeutung. Eine wichtige Voraussetzung ist, dass Politik und Bürger sich gemeinsam und kritisch mit dem Zusammenhang zwischen Verkehr und Lebensqualität auseinandersetzen.",
            translationEn = "Sustainable energy is gaining global importance in European cities. An important prerequisite is that policymakers and citizens critically examine the link between transport and quality of life together.",
            translationAz = "Dayanıqlı enerji Avropa şəhərlərində mühüm əhəmiyyət qazanır. Vacib şərt odur ki, siyasətçilər və vətəndaşlar nəqliyyatla həyat keyfiyyəti arasındakı əlaqəni birlikdə araşdırsınlar.",
            translationTr = "Sürdürülebilir enerji Avrupa şehirlerinde önem kazanıyor. Önemli bir ön koşul, politika yapıcıların ve vatandaşların ulaşım ile yaşam kalitesi arasındaki ilişkiyi birlikte değerlendirmesidir.",
            question = "What is called an important prerequisite?",
            optionsCsv = "Closing all railways|Joint critical engagement with transport and quality of life|Raising taxes immediately|Banning bicycles",
            correctIndex = 1,
            dictationSentence = "Gute Sprachkenntnisse sind eine wichtige Voraussetzung."
        ),
    )

    val downloadCatalog: List<DownloadItemEntity> = listOf(
        DownloadItemEntity(
            id = "pack_a0_a2_core",
            title = "SprachWeg Core A0–A2 Curriculum",
            subtitle = "Bundled offline lessons, grammar, flashcards & EN/AZ/TR translations",
            category = "course_pack",
            cefrLevel = "A0–A2",
            remoteUrl = "",
            totalBytes = 4_200_000L,
            downloadedBytes = 4_200_000L,
            status = "completed",
            integrityNote = "Pre-bundled • Verified local Room database",
        ),
        DownloadItemEntity(
            id = "pack_b1_c2_core",
            title = "SprachWeg B1–C2 Starter Units",
            subtitle = "Bundled intermediate to proficiency grammar, vocab & reading texts",
            category = "course_pack",
            cefrLevel = "B1–C2",
            remoteUrl = "",
            totalBytes = 1_850_000L,
            downloadedBytes = 1_850_000L,
            status = "completed",
            integrityNote = "Pre-bundled • Verified local Room database",
        ),
        DownloadItemEntity(
            id = "gguf_qwen25_15b",
            title = "Qwen2.5-1.5B-Instruct (Q4_K_M GGUF)",
            subtitle = "Compact multilingual model (EN/DE/TR) — requires ~2.5 GB RAM",
            category = "gguf_model",
            cefrLevel = "Local AI",
            remoteUrl = "https://huggingface.co/Qwen/Qwen2.5-1.5B-Instruct-GGUF/resolve/main/qwen2.5-1.5b-instruct-q4_k_m.gguf",
            totalBytes = 1_117_320_736L,
            downloadedBytes = 0L,
            status = "available",
            mimeType = "application/octet-stream",
            ramHint = "Min 4 GB RAM • ~1.1 GB disk",
            integrityNote = "Downloads from public Hugging Face repo. Requires native llama.cpp JNI bridge to execute on-device.",
        ),
        DownloadItemEntity(
            id = "gguf_qwen25_05b",
            title = "Qwen2.5-0.5B-Instruct (Q4_K_M GGUF)",
            subtitle = "Ultra-lightweight model for older phones — quick download",
            category = "gguf_model",
            cefrLevel = "Local AI",
            remoteUrl = "https://huggingface.co/Qwen/Qwen2.5-0.5B-Instruct-GGUF/resolve/main/qwen2.5-0.5b-instruct-q4_k_m.gguf",
            totalBytes = 491_400_032L,
            downloadedBytes = 0L,
            status = "available",
            mimeType = "application/octet-stream",
            ramHint = "Min 2 GB RAM • ~491 MB disk",
            integrityNote = "Downloads from public Hugging Face repo. Requires native llama.cpp JNI bridge to execute on-device.",
        ),
    )

    val achievements: List<AchievementEntity> = listOf(
        AchievementEntity(
            id = "ach_first_lesson", titleEn = "First Step", titleAz = "İlk addım", titleTr = "İlk Adım",
            descriptionEn = "Complete your first German lesson.", descriptionAz = "İlk alman dili dərsini tamamla.", descriptionTr = "İlk Almanca dersini tamamla.",
            iconKey = "school", targetValue = 1
        ),
        AchievementEntity(
            id = "ach_cards_10", titleEn = "Memory Builder", titleAz = "Yaddaş qurucusu", titleTr = "Hafıza Mimarı",
            descriptionEn = "Review 10 spaced-repetition flashcards.", descriptionAz = "10 kart təkrar et.", descriptionTr = "10 kart tekrar et.",
            iconKey = "style", targetValue = 10
        ),
        AchievementEntity(
            id = "ach_a0_master", titleEn = "Alphabet Ready", titleAz = "Əlifba ustası", titleTr = "Alfabe Hazır",
            descriptionEn = "Finish all 3 A0 Foundation lessons.", descriptionAz = "3 A0 dərsinin hamısını bitir.", descriptionTr = "3 A0 dersinin tümünü bitir.",
            iconKey = "abc", targetValue = 3
        ),
        AchievementEntity(
            id = "ach_writer", titleEn = "Thoughtful Writer", titleAz = "Düşünən yazar", titleTr = "Özenli Yazar",
            descriptionEn = "Submit 3 German writing exercises.", descriptionAz = "3 alman yazı məşqi göndər.", descriptionTr = "3 Almanca yazma çalışması gönder.",
            iconKey = "edit", targetValue = 3
        ),
        AchievementEntity(
            id = "ach_streak_7", titleEn = "Steady Rhythm", titleAz = "Davamlı ritm", titleTr = "Düzenli Ritim",
            descriptionEn = "Keep a 7-day study streak.", descriptionAz = "7 günlük seriyanı qoru.", descriptionTr = "7 günlük seriyi koru.",
            iconKey = "streak", targetValue = 7
        ),
    )

    val researchItems: List<ResearchItemEntity> = listOf(
        ResearchItemEntity(
            id = "res_dw_portal",
            sourceName = "Deutsche Welle — Learn German",
            sourceUrl = "https://learngerman.dw.com/en/overview",
            cefrLevel = "A1–C1",
            topic = "Structured video & news courses",
            contentType = "Official portal",
            summaryEn = "Primary free German learning ecosystem featuring Nicos Weg, Deutschtrainer, Harry, Top-Thema, Video-Thema, and Langsam gesprochene Nachrichten.",
            summaryAz = "Nicos Weg, Deutschtrainer, Harry, Top-Thema və xəbərləri əhatə edən əsas rəsmi pulsuz portal.",
            summaryTr = "Nicos Weg, Deutschtrainer, Harry, Top-Thema ve haberleri içeren resmi ücretsiz portal.",
            verificationStatus = "Verified official source",
            licenseNote = "DW copyright applies; external links provided without unauthorized redistribution.",
            retrievedDate = "2026-12-24"
        ),
        ResearchItemEntity(
            id = "res_goethe_exams",
            sourceName = "Goethe-Institut Examinations",
            sourceUrl = "https://www.goethe.de/en/spr/kup/prf.html",
            cefrLevel = "A1–C2",
            topic = "CEFR examination overview",
            contentType = "Official reference",
            summaryEn = "Reference structure for Lesen, Hören, Schreiben, and Sprechen across CEFR levels. SprachWeg exam drills are original practice simulations.",
            summaryAz = "Lesen, Hören, Schreiben və Sprechen üzrə rəsmi imtahan strukturu mənbəyi.",
            summaryTr = "Lesen, Hören, Schreiben ve Sprechen için resmi sınav yapısı referansı.",
            verificationStatus = "Verified reference",
            licenseNote = "Practice items in SprachWeg are original simulations, not copied Goethe exams.",
            retrievedDate = "2026-12-24"
        ),
    )
}
