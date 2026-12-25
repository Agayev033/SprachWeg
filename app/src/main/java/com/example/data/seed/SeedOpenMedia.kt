package com.example.data.seed

import com.example.data.database.DownloadItemEntity

data class OpenMediaEntry(
    val id: String,
    val title: String,
    val cefrLevel: String,
    val mediaKind: String, // "audio_direct", "video_direct", "archive_video", "community_channel", "open_library"
    val creator: String,
    val descriptionEn: String,
    val descriptionAz: String,
    val descriptionTr: String,
    val url: String,
    val licenseNote: String,
    val approxSizeBytes: Long = 0L,
    val mimeType: String = "audio/mpeg",
    val isDirectlyPlayable: Boolean = false,
    val subtitleUrl: String = "",
    val subtitleLang: String = "de",
)

object SeedOpenMedia {
    fun entryById(id: String): OpenMediaEntry? = allEntries.firstOrNull { it.id == id }

    /**
     * Public-Domain German audio tracks hosted on Internet Archive (LibriVox) that stream
     * and download directly into the built-in Media3 ExoPlayer.
     */
    val directPlayableMedia: List<OpenMediaEntry> = listOf(
        OpenMediaEntry(
            id = "media_grimm_rotkaeppchen",
            title = "Rotkäppchen (Grimm Fairy Tale)",
            cefrLevel = "A2–B1",
            mediaKind = "audio_direct",
            creator = "LibriVox / Brothers Grimm",
            descriptionEn = "Classic German fairy tale narrated clearly in German — ideal for calm listening practice at 0.75x–1.0x speed.",
            descriptionAz = "Alman dilində aydın səsləndirilmiş klassik Qrimm nağılı — 0.75x–1.0x sürətdə rahat dinləmə üçün.",
            descriptionTr = "Almanca net seslendirilen klasik Grimm masalı — 0.75x–1.0x hızda sakin dinleme pratiği için ideal.",
            url = "https://archive.org/download/grimm_maerchen_1_librivox/grimm_208_rotkaeppchen.mp3",
            licenseNote = "Public Domain (LibriVox / Internet Archive)",
            approxSizeBytes = 3_500_000L,
            mimeType = "audio/mpeg",
            isDirectlyPlayable = true,
        ),
        OpenMediaEntry(
            id = "media_grimm_haensel",
            title = "Hänsel und Gretel (Grimm Fairy Tale)",
            cefrLevel = "B1",
            mediaKind = "audio_direct",
            creator = "LibriVox / Brothers Grimm",
            descriptionEn = "Full German narration of Hänsel und Gretel from the public-domain LibriVox anthology.",
            descriptionAz = "İctimai mülkiyyətdə olan LibriVox toplusundan Hänsel und Gretel nağılının tam alman səsləndirməsi.",
            descriptionTr = "Kamu malı LibriVox antolojisinden Hänsel und Gretel masalının tam Almanca seslendirmesi.",
            url = "https://archive.org/download/grimm_maerchen_1_librivox/grimm_185_haensel_und_gretel_64kb.mp3",
            licenseNote = "Public Domain (LibriVox / Internet Archive)",
            approxSizeBytes = 9_500_000L,
            mimeType = "audio/mpeg",
            isDirectlyPlayable = true,
        ),
        OpenMediaEntry(
            id = "media_grimm_hans",
            title = "Hans im Glück (Grimm Fairy Tale)",
            cefrLevel = "B1–B2",
            mediaKind = "audio_direct",
            creator = "LibriVox / Brothers Grimm",
            descriptionEn = "Warm, humorous folk tale about a cheerful traveler trading his gold — great for narrative past tense (Präteritum).",
            descriptionAz = "Präteritum zamanını eşitmək üçün əla olan şən və mənalı alman xalq nağılı.",
            descriptionTr = "Anlatım geçmiş zamanını (Präteritum) duymak için harika, sıcak ve eğlenceli bir halk masalı.",
            url = "https://archive.org/download/grimm_maerchen_1_librivox/grimm_188_hansimblueck.mp3",
            licenseNote = "Public Domain (LibriVox / Internet Archive)",
            approxSizeBytes = 7_500_000L,
            mimeType = "audio/mpeg",
            isDirectlyPlayable = true,
        ),
    )

    /**
     * Verified open-access / Public-Domain / Creative Commons video and audio archives.
     */
    val openArchives: List<OpenMediaEntry> = listOf(
        OpenMediaEntry(
            id = "arch_grimm_vol1",
            title = "Grimms Märchen — Vol. 1 (Full MP3 Library)",
            cefrLevel = "A2–B2",
            mediaKind = "open_library",
            creator = "LibriVox / Internet Archive",
            descriptionEn = "Full public-domain collection of dozens of German fairy tales available as individual MP3s or one ZIP archive.",
            descriptionAz = "Onlarla alman nağılından ibarət ictimai mülkiyyət MP3 arxivi və ZIP yükləmə bölməsi.",
            descriptionTr = "Tekil MP3 veya ZIP olarak indirilebilen düzinelerce Almanca masallık kamu malı arşiv.",
            url = "https://archive.org/details/grimm_maerchen_1_librivox",
            licenseNote = "Public Domain — LibriVox",
        ),
        OpenMediaEntry(
            id = "arch_kinder_1812",
            title = "Kinder- und Hausmärchen (1812/15, Part 1)",
            cefrLevel = "B1–C1",
            mediaKind = "open_library",
            creator = "LibriVox / Internet Archive",
            descriptionEn = "200th-anniversary recording of the original 1812/15 Grimm edition including Der Froschkönig & Frau Holle.",
            descriptionAz = "Der Froschkönig və Frau Holle daxil olmaqla orijinal 1812/15 nəşrinin səsləndirməsi.",
            descriptionTr = "Der Froschkönig ve Frau Holle dahil 1812/15 baskısının tam kamu malı ses kaydı.",
            url = "https://archive.org/details/kinder_hausmaerchen_1206_librivox",
            licenseNote = "Public Domain — LibriVox",
        ),
        OpenMediaEntry(
            id = "arch_grimm_vol2",
            title = "Grimms Märchen — Vol. 2 (Audiobook)",
            cefrLevel = "B1–B2",
            mediaKind = "open_library",
            creator = "LibriVox / Internet Archive",
            descriptionEn = "Second public-domain anthology of classic German stories for extensive listening and shadowing.",
            descriptionAz = "Geniş dinləmə və kölgə oxuma üçün klassik alman hekayələrinin ikinci toplusu.",
            descriptionTr = "Kapsamlı dinleme ve gölgeleme pratiği için ikinci klasik Almanca öykü antolojisi.",
            url = "https://archive.org/details/grimm_maerchen2_librivox",
            licenseNote = "Public Domain — LibriVox",
        ),
        OpenMediaEntry(
            id = "arch_video_course_1",
            title = "German Course 1 — Easy Way Video Lessons",
            cefrLevel = "A1–A2",
            mediaKind = "archive_video",
            creator = "Internet Archive",
            descriptionEn = "Open-access video lessons featuring conversational stories, dialogues, and Q&A practice (MP4 downloads available on Archive).",
            descriptionAz = "Söhbət hekayələri, dialoqlar və sual-cavab məşqləri ilə açıq MP4 video dərslər.",
            descriptionTr = "Konuşma hikayeleri, diyaloglar ve soru-cevap alıştırmalarıyla açık MP4 video dersler.",
            url = "https://archive.org/details/german-course-1-the-easy-way-to-learn-german",
            licenseNote = "Open Access — Internet Archive",
        ),
        OpenMediaEntry(
            id = "arch_video_a1_plus",
            title = "Learn German A1+ — Immersive Video Journey",
            cefrLevel = "A1+",
            mediaKind = "archive_video",
            creator = "Internet Archive",
            descriptionEn = "Video course covering regular verbs, articles, numbers, negation, cases, and ordering breakfast in German.",
            descriptionAz = "Feillər, artikllar, rəqəmlər, inkar, hallar və gündəlik dialoqlara aid video kurs.",
            descriptionTr = "Fiiller, artikeller, sayılar, olumsuzluk, haller ve günlük diyalogları kapsayan video kurs.",
            url = "https://archive.org/details/LearnGermanForBeginnersAnImmersiveLanguageJourneyA1",
            licenseNote = "Open Access — Internet Archive",
        ),
        OpenMediaEntry(
            id = "arch_video_beginners",
            title = "German For Complete Beginners — Video Archive",
            cefrLevel = "A0–A1",
            mediaKind = "archive_video",
            creator = "Internet Archive",
            descriptionEn = "Alphabet, pronunciation rules, nominative/accusative/dative basics, and cultural tips as downloadable MP4 lessons.",
            descriptionAz = "Əlifba, tələffüz, hal qaydaları və mədəniyyət ipucları üzrə yüklənə bilən MP4 dərslər.",
            descriptionTr = "Alfabe, telaffuz, hal kuralları ve kültür ipuçları içeren indirilebilir MP4 dersler.",
            url = "https://archive.org/details/german-for-complete-beginners",
            licenseNote = "Open Access — Internet Archive",
        ),
        OpenMediaEntry(
            id = "arch_fsi_german",
            title = "FSI German Basic Course (Public Domain)",
            cefrLevel = "A1–B2",
            mediaKind = "open_library",
            creator = "U.S. Foreign Service Institute / Live Lingua",
            descriptionEn = "Classic public-domain audio-lingual drills and PDF textbooks famous for automatic sentence pattern fluency.",
            descriptionAz = "Cümlə qəliblərini avtomatlaşdıran klassik ictimai mülkiyyət audio məşqlər və PDF dərsliklər.",
            descriptionTr = "Cümle kalıplarını otomatikleştiren klasik kamu malı sesli alıştırmalar ve PDF ders kitapları.",
            url = "https://www.livelingua.com/fsi-german-course",
            licenseNote = "Public Domain (U.S. Government Work)",
        ),
        OpenMediaEntry(
            id = "arch_wikimedia_pron",
            title = "Wikimedia Commons — German Pronunciation",
            cefrLevel = "A0–C2",
            mediaKind = "open_library",
            creator = "Wikimedia Commons",
            descriptionEn = "Thousands of native-speaker CC-licensed OGG pronunciation samples covering words, idioms, and dialects.",
            descriptionAz = "Sözlər, ifadələr və dialektlər üzrə minlərlə CC lisenziyalı ana dili OGG tələffüz faylı.",
            descriptionTr = "Kelime, deyim ve ağızları kapsayan binlerce CC lisanslı anadil OGG telaffuz kaydı.",
            url = "https://commons.wikimedia.org/wiki/Category:German_pronunciation",
            licenseNote = "CC BY-SA / CC0 — Wikimedia Commons",
        ),
    )

    /**
     * Community-loved German YouTube & public video channels.
     * Opens cleanly in the official YouTube app / browser (no ripping/scraping).
     */
    val communityChannels: List<OpenMediaEntry> = listOf(
        OpenMediaEntry(
            id = "ch_easy_german",
            title = "Easy German",
            cefrLevel = "A1–C1",
            mediaKind = "community_channel",
            creator = "YouTube · @EasyGerman",
            descriptionEn = "Community favorite featuring real street interviews across Germany with dual German/English subtitles and Super Easy German episodes.",
            descriptionAz = "İki dilli altyazılı küçə müsahibələri və Super Easy German seriyası ilə icmanın ən sevimli kanalı.",
            descriptionTr = "Çift dilli altyazılı sokak röportajları ve Super Easy German serisiyle topluluğun en sevilen kanalı.",
            url = "https://www.youtube.com/@EasyGerman",
            licenseNote = "Official YouTube Channel (opens externally)",
        ),
        OpenMediaEntry(
            id = "ch_natuerlich_german",
            title = "Natürlich German",
            cefrLevel = "A1–B2",
            mediaKind = "community_channel",
            creator = "YouTube · @naturlichgerman2021",
            descriptionEn = "Calm, visual Comprehensible Input storytelling and fairy tales spoken clearly so you absorb German naturally.",
            descriptionAz = "Təbii anlama metodu ilə sakit, aydın və əyani hekayə dərsləri.",
            descriptionTr = "Anlaşılır girdi yöntemiyle sakin, net ve görsel hikâye anlatımları.",
            url = "https://www.youtube.com/@naturlichgerman2021",
            licenseNote = "Official YouTube Channel (opens externally)",
        ),
        OpenMediaEntry(
            id = "ch_your_german_teacher",
            title = "YourGermanTeacher",
            cefrLevel = "A1–B2",
            mediaKind = "community_channel",
            creator = "YouTube · @yourgermanteacher",
            descriptionEn = "Clear, structured lessons by Luzi & Johannes breaking down tricky German grammar, cases, and sentence order.",
            descriptionAz = "Luzi və Johannes tərəfindən çətin qrammatika, hallar və cümlə quruluşunun aydın izahı.",
            descriptionTr = "Luzi ve Johannes'ten zor dilbilgisi, haller ve cümle yapılarının net ve düzenli anlatımı.",
            url = "https://www.youtube.com/@yourgermanteacher",
            licenseNote = "Official YouTube Channel (opens externally)",
        ),
        OpenMediaEntry(
            id = "ch_anja",
            title = "Learn German with Anja",
            cefrLevel = "A0–B1",
            mediaKind = "community_channel",
            creator = "YouTube · @LearnGermanwithAnja",
            descriptionEn = "Friendly, energetic beginner courses covering pronunciation, everyday vocabulary, and life in Germany.",
            descriptionAz = "Tələffüz, gündəlik lüğət və Almaniyada həyat haqqında səmimi başlanğıc dərsləri.",
            descriptionTr = "Telaffuz, günlük kelimeler ve Almanya yaşamı üzerine samimi başlangıç dersleri.",
            url = "https://www.youtube.com/@LearnGermanwithAnja",
            licenseNote = "Official YouTube Channel (opens externally)",
        ),
        OpenMediaEntry(
            id = "ch_marija",
            title = "Deutsch mit Marija",
            cefrLevel = "B1–C2",
            mediaKind = "community_channel",
            creator = "YouTube · @DeutschmitMarija",
            descriptionEn = "Beloved intermediate-to-advanced channel focused on nuanced German phrasing, B2/C1/C2 exams, and fluency confidence.",
            descriptionAz = "B1–C2 səviyyəsi, imtahan strategiyaları və təbii ifadələrə fokuslanan məşhur kanal.",
            descriptionTr = "B1–C2 düzeyi, sınav stratejileri ve doğal ifadelere odaklanan sevilen kanal.",
            url = "https://www.youtube.com/@DeutschmitMarija",
            licenseNote = "Official YouTube Channel (opens externally)",
        ),
        OpenMediaEntry(
            id = "ch_tagesschau_einfach",
            title = "Tagesschau in einfacher Sprache",
            cefrLevel = "A2–B1",
            mediaKind = "community_channel",
            creator = "ARD / VHS Lernportal",
            descriptionEn = "Real German daily news spoken in simplified, calm German sentences with learner support on VHS Lernportal.",
            descriptionAz = "VHS Lernportal üzərində sadə və aydın alman dilində gündəlik real xəbərlər.",
            descriptionTr = "VHS Lernportal üzerinde sade ve sakin Almanca cümlelerle günlük gerçek haberler.",
            url = "https://www.vhs-lernportal.de/wws/9.php#/wws/tagesschau.php",
            licenseNote = "Official Public Portal (opens externally)",
        ),
    )

    val allEntries: List<OpenMediaEntry> = directPlayableMedia + openArchives + communityChannels

    /**
     * Downloadable items seeded into Room's download_items table so users can download
     * Public-Domain audio directly into their chosen folder (default internal or custom SAF tree).
     */
    val downloadableMediaItems: List<DownloadItemEntity> = directPlayableMedia.map { entry ->
        DownloadItemEntity(
            id = entry.id,
            title = entry.title,
            subtitle = "${entry.creator} — ${entry.descriptionEn}",
            category = "media_pack",
            cefrLevel = entry.cefrLevel,
            remoteUrl = entry.url,
            totalBytes = entry.approxSizeBytes,
            downloadedBytes = 0L,
            status = "available",
            mimeType = entry.mimeType,
            ramHint = "Public Domain • Plays inside Media3 ExoPlayer offline",
            integrityNote = entry.licenseNote,
        )
    }
}
