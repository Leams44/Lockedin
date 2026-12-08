package sk.kristian.lockedin

import java.time.LocalDate

/** Motivačné texty + slovenské skloňovanie "deň / dni / dní". */
object Messages {

    private val daily = listOf(
        "Dnes stačí jedna vec: nepiť dnes. Zajtrajšok rieš zajtra.",
        "Prvé pivo je ten problém, nie desiate. Dnes ho jednoducho vynecháš.",
        "Myšlienka „teraz to už zvládnem kontrolovať“ je signál, nie plán. Kontrola = nepiť vôbec.",
        "Stres prejde aj bez alkoholu. Väčšinou rýchlejšie.",
        "Každý deň bez alkoholu je deň, ktorý si celý pamätáš.",
        "Chuť príde a odíde ako vlna. Nemusíš na nej doplávať do baru.",
        "Ráno bez kocoviny je tvoja tichá výhoda pred celým svetom.",
        "Ľudia okolo teba si zaslúžia tú verziu teba, ktorá je dnes locked in.",
        "Nemusíš byť dokonalý. Stačí byť dnes triezvy.",
        "Rozhodni sa raz – ráno. Potom už nevyjednávaj.",
        "Na akcii sa dá smiať, tancovať aj kecať bez pohára v ruke.",
        "Emócie sú informácia, nie príkaz napiť sa.",
        "Domysli to do konca: nie prvý dúšok, ale noc, ktorú si nepamätáš, a ráno potom.",
        "Tvoje telo sa práve teraz opravuje. Daj mu ďalší deň.",
        "Silní ľudia nie sú tí, čo nemajú chute. Sú to tí, čo ich prečkajú.",
        "Výhovorka bude dnes znieť presvedčivo. Nekupuj ju.",
        "Spánok, forma, hlava, vzťahy – všetko ide hore, keď alkohol ide preč.",
        "Ak bude dnes ťažko, zapíš si to. Pomenovaný ťažký moment je napoly zvládnutý.",
        "Nevyjednávaj so závislosťou. O 23:00 má vždy lepšie argumenty než ty.",
        "Triezvosť nie je trest. Je to tvoja výhoda.",
        "Malé víťazstvá každý deň > jedno veľké predsavzatie.",
        "Sloboda je nemusieť ráno zisťovať, čo si včera povedal.",
        "„Nepijem.“ je celá veta. Nemusíš nič vysvetľovať.",
        "Ty si šéf. Nie chuť, nie stres, nie partia.",
        "Každý triezvy večer je hlas za človeka, ktorým chceš byť.",
        "Dlhá séria je super. Ale vyhrať musíš len dnešok.",
        "Peniaze, čas, energia – dnes ich investuješ do seba, nie do pohára.",
        "Chceš „len jedno“? Spomeň si, kedy to naposledy ostalo pri jednom.",
        "Pokoj, ktorý hľadáš v pohári, je na druhej strane chute.",
        "Locked in. Bez diskusie."
    )

    private val milestones = mapOf(
        0L to "Dnes začínaš. Jeden deň naraz – a dnešok je ten jediný, na ktorom záleží.",
        1L to "Prvý deň za tebou. Najťažší krok je spravený.",
        3L to "3 dni. Telo sa čistí a hlava sa začína vyjasňovať.",
        7L to "Celý týždeň bez alkoholu! To je reálny dôkaz, že to ide.",
        14L to "2 týždne. Všimni si, ako spíš a ako sa ráno cítiš.",
        21L to "21 dní. Nový zvyk sa práve formuje.",
        30L to "MESIAC bez alkoholu. Toto si ty – a si silnejší, než si myslel.",
        50L to "50 dní. Polovica stovky. Pokračuj.",
        60L to "2 mesiace. Teraz príde myšlienka „už to mám pod kontrolou“. Spoznáš ju.",
        90L to "90 dní. Štvrť roka. Toto je úplne iný život.",
        100L to "100 DNÍ. Trojciferné číslo. Respekt.",
        180L to "Pol roka bez alkoholu. Pozri sa, kam si sa dostal.",
        365L to "ROK. Jeden deň naraz, 365-krát. Neuveriteľné."
    )

    fun isMilestone(days: Long) = milestones.containsKey(days)

    /** Text na ráno – na míľnikoch špeciálny, inak sa strieda podľa dňa. */
    fun morning(days: Long): String {
        milestones[days]?.let { return it }
        val index = (LocalDate.now().toEpochDay() % daily.size).toInt()
        return daily[index]
    }

    fun morningTitle(days: Long): String = when {
        days == 0L -> "Deň 0 · Začíname"
        isMilestone(days) -> "🏆 Deň $days"
        else -> "Deň $days · Dobré ráno"
    }

    /** 1 deň, 2–4 dni, 0 / 5+ dní */
    fun dayWord(n: Long): String = when {
        n == 1L -> "deň"
        n in 2L..4L -> "dni"
        else -> "dní"
    }

    fun daysLabel(n: Long): String = "${dayWord(n)} bez alkoholu"
}
