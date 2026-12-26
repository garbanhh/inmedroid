package app.cartucho

/** Una lista dicha como se dice: «a, b y c», y «español e inglés». */
internal fun said(l: List<String>) = if (l.size < 2) l.joinToString("") else l.dropLast(1).joinToString(", ") + (if (Regex("^h?[ií](?![aeou])", RegexOption.IGNORE_CASE).containsMatchIn(l.last())) " e " else " y ") + l.last()

/** De dónde es un juego o en qué idioma está, para su ficha; null si su nombre no lo dice. */
internal fun origin(g: Game): String? = Edition.of(g).let { e -> if (e.places.isEmpty() && e.tongues.isEmpty()) null else e.name }

/**
 * Lo que dice el nombre de un archivo de esa versión del juego: de dónde es, en qué idiomas está y qué clase de copia es.
 * [places] y [tongues] van con sus letras («ES», «es»); [many] es cuántos idiomas trae cuando no dice cuáles («M5»).
 * [late] es lo atrasada que va una traducción de aficionados: lo que le falta por traducir y si hay otra más nueva.
 */
class Edition(val places: Set<String>, val tongues: Set<String>, val many: Int, val fan: Boolean, val kind: Int, val notes: List<String>, val odd: List<String>, val disc: Int, val rev: Int, val sure: Boolean, private val late: Int = 0,
    /** Qué trozo del juego es, si no es un disco: «cara», «parte» o «cinta»; y cómo se llama ese en concreto: «Disco 2, cara A». */
    val by: String = "disco", private val part: String = "") {
    /** El nombre de este trozo, si el juego va en varios. */
    val piece get() = part.ifEmpty { "Disco $disc" }
    /** Se sabe que está en español. */
    val spanish get() = "es" in tongues
    /** En qué apartado de la lista sale: ver [SHELF]. */
    val shelf get() = if (kind >= TRIAL) 4 else if (spanish) 0 else if (places.isEmpty() && tongues.isEmpty()) 3 else if (tongues.isEmpty() && "EU" in places || many > 3) 1 else 2
    /** Lo que las distingue, para saber si dos discos son de la misma versión. */
    fun same(o: Edition) = places == o.places && tongues == o.tongues && fan == o.fan && kind == o.kind && notes == o.notes && by == o.by

    /** Cuanto más bajo, antes sale: el español primero, y las pruebas y las copias con fallos al final. */
    val rank: Int get() {
        val l = if (spanish) (if (fan) 2 else if (tongues.size == 1) 0 else 1) else if ("en" in tongues || places.any { it in ENGLISH }) (if (fan) 5 else 3) else if ("EU" in places) 4 else if ("JP" in places) 8 else 6
        return shelf * IN_SPANISH + l * 10_000_000 + kind * 1_000_000 + disc.coerceAtMost(9) * 100_000 + (if (notes.any { it.startsWith("Otra copia") }) 10_000 else 0) + notes.count { !it.startsWith("Revisión") && !it.startsWith("Versión") }.coerceAtMost(9) * 1000 + late + (if (sure) 0 else 500) + (99 - rev.coerceAtMost(99))
    }

    /** Las letras del recuadro: lo primero que se busca con la vista. */
    val badge get() = if (spanish) "ES" else if (fan && tongues.isNotEmpty()) tongues.first().uppercase() else places.firstOrNull { it != "W" } ?: tongues.firstOrNull()?.uppercase() ?: if (places.isEmpty()) "?" else "W"
    val name: String get() = when {
        spanish -> if (tongues.size <= 2) said(listOf("Español") + tongues.filter { it != "es" }.map { TONGUES.getValue(it).lowercase() }) else "Español y ${tongues.size - 1} idiomas más"
        fan && tongues.isNotEmpty() -> said(tongues.map { TONGUES.getValue(it) }).lowercase().replaceFirstChar { it.uppercase() }
        places.isNotEmpty() -> said(places.take(3).map { PLACES.getValue(it) })
        tongues.isNotEmpty() -> talk().replaceFirstChar { it.uppercase() }
        else -> "Idioma desconocido"
    }
    private fun talk() = tongues.map { TONGUES.getValue(it).lowercase() }.let { l -> if (l.size > 3) "${l.size} idiomas, sin español" else said(l) }
    /** Lo demás que se sabe, en una línea. */
    val about: String get() = listOfNotNull(
        places.take(3).joinToString(", ") { PLACES.getValue(it) }.takeIf { it.isNotEmpty() && spanish && !fan },
        when { spanish || fan -> null; many > 0 -> "$many idiomas, no dice cuáles"; tongues.isNotEmpty() && places.isNotEmpty() -> "En " + talk(); places.isEmpty() && tongues.isEmpty() -> "Su nombre no lo dice".takeIf { notes.isEmpty() }; "EU" in places || "W" in places -> "No dice los idiomas"; else -> null },
        // De una traducción importa más quién la hizo y hasta dónde llega que de dónde era el juego.
        *notes.sortedBy { !it.startsWith("Traducida") }.toTypedArray(), places.take(3).joinToString(", ") { PLACES.getValue(it) }.takeIf { it.isNotEmpty() && fan }).joinToString(" • ")

    companion object {
        /** Desde aquí, las clases de copia que van al final: pruebas, modificadas y con fallos. */
        const val TRIAL = 1; const val CHANGED = 2; const val BROKEN = 3
        val SHELF = listOf("En español", "Europa", "En otros idiomas", "No dice el idioma", "Pruebas, modificados y copias con fallos")
        private val ENGLISH = setOf("US", "UK", "AU", "W", "CA")

        // En Arcade, la variante de la que salen las demás es la que mejor va: hace de copia buena.
        fun of(g: Game): Edition = if (g.console in WHOLE) read(Arcade.names(g.file).firstOrNull().orEmpty() + if (Arcade.first(g.file)) " [!]" else "", "arcade") else read(labelOf(g.name, g.console), g.console)

        /** [s] es el nombre con sus señas entre paréntesis, como lo deja [tidy]. */
        fun read(s: String, console: String = ""): Edition = Reader(console).run {
            var i = 0; var first = s.length
            while (i < s.length) {
                val c = s[i]; if (c != '(' && c != '[') { i++; continue }
                val end = s.indexOf(if (c == '(') ')' else ']', i).let { if (it < 0) s.length else it }
                if (first == s.length) first = i
                tag(s.substring(i + 1, end), c == '['); i = end + 1
            }
            ending(s.substring(0, first)); done()
        }
    }
}

/** De dónde es una versión. */
internal val PLACES = linkedMapOf("ES" to "España", "EU" to "Europa", "US" to "Estados Unidos", "W" to "Todo el mundo", "UK" to "Reino Unido", "AU" to "Australia", "CA" to "Canadá", "FR" to "Francia", "DE" to "Alemania", "IT" to "Italia", "PT" to "Portugal", "BR" to "Brasil", "LA" to "Latinoamérica",
    "NL" to "Países Bajos", "BE" to "Bélgica", "SC" to "Escandinavia", "SE" to "Suecia", "DK" to "Dinamarca", "NO" to "Noruega", "FI" to "Finlandia", "PL" to "Polonia", "RU" to "Rusia", "GR" to "Grecia", "CZ" to "Chequia", "TR" to "Turquía", "IN" to "India", "JP" to "Japón", "KR" to "Corea", "CN" to "China", "TW" to "Taiwán", "HK" to "Hong Kong", "AS" to "Asia")
internal val TONGUES = linkedMapOf("es" to "Español", "en" to "Inglés", "fr" to "Francés", "de" to "Alemán", "it" to "Italiano", "pt" to "Portugués", "ca" to "Catalán", "nl" to "Neerlandés", "sv" to "Sueco", "no" to "Noruego", "da" to "Danés", "fi" to "Finés", "pl" to "Polaco", "ru" to "Ruso", "cs" to "Checo", "hu" to "Húngaro", "tr" to "Turco", "el" to "Griego", "ro" to "Rumano", "hr" to "Croata", "ar" to "Árabe", "he" to "Hebreo", "ja" to "Japonés", "ko" to "Coreano", "zh" to "Chino")
/** El idioma que se da por hecho cuando solo se sabe el país. */
private val SPOKEN = mapOf("ES" to "es", "US" to "en", "UK" to "en", "AU" to "en", "CA" to "en", "FR" to "fr", "DE" to "de", "IT" to "it", "PT" to "pt", "BR" to "pt", "RU" to "ru", "PL" to "pl", "JP" to "ja", "KR" to "ko", "CN" to "zh", "TW" to "zh", "HK" to "zh")

private fun table(vararg p: Pair<String, String>) = HashMap<String, List<String>>().apply { for ((to, l) in p) for (x in l.split(' ')) put(x.replace('_', ' '), to.split(' ')) }
/** Los nombres enteros, en minúsculas. */
private val LONG_PLACES = table("EU" to "europe euro eur pal", "US" to "usa", "JP" to "japan jpn", "W" to "world", "ES" to "spain", "FR" to "france", "DE" to "germany", "IT" to "italy", "UK" to "united_kingdom england", "AU" to "australia new_zealand oceania", "CA" to "canada", "PT" to "portugal", "BR" to "brazil brasil",
    "LA" to "latin_america hispanic mexico argentina", "NL" to "netherlands", "BE" to "belgium", "SC" to "scandinavia", "SE" to "sweden", "DK" to "denmark", "NO" to "norway", "FI" to "finland", "PL" to "poland", "RU" to "russia", "GR" to "greece", "CZ" to "czech czech_republic", "TR" to "turkey", "IN" to "india",
    "KR" to "korea south_korea", "CN" to "china", "TW" to "taiwan", "HK" to "hong_kong", "AS" to "asia")
/** Las siglas. Van en mayúsculas: «(ES)» es España y «(Es)», el idioma. */
private val SHORT_PLACES = table("EU" to "EU E", "US" to "US U", "JP" to "JP J", "W" to "W JUE JEU UJE", "ES" to "ES SP S", "FR" to "FR F", "DE" to "DE GE G", "IT" to "IT I", "UK" to "UK GB", "AU" to "AU A", "PT" to "PT", "BR" to "BR B", "NL" to "NL D H", "BE" to "BE", "KR" to "KR K", "CN" to "CN C", "TW" to "TW", "HK" to "HK", "RU" to "RU", "PL" to "PL",
    "SE" to "SE SW", "DK" to "DK", "NO" to "NO", "FI" to "FI FN", "GR" to "GR", "IN" to "IN", "CA" to "CA", "TR" to "TR", "CZ" to "CZ", "AS" to "AS", "US EU" to "UE", "JP US" to "JU UJ", "JP EU" to "JE")
private val SHORT_TONGUES = table("es" to "Es Sp Eng_Spa Spa Esp", "en" to "En Eng", "fr" to "Fr Fre Fra", "de" to "De Ge Ger Deu", "it" to "It Ita", "pt" to "Pt Po Br Por Bra", "ca" to "Ca Cat", "nl" to "Nl Du Dut Hol", "sv" to "Sv Sw Swe", "no" to "No Nor", "da" to "Da Dan", "fi" to "Fi Fin", "pl" to "Pl Pol", "ru" to "Ru Rus", "cs" to "Cs Cz Cze",
    "hu" to "Hu Hun", "tr" to "Tr Tur", "el" to "El Gr Gre", "ro" to "Ro Rom", "hr" to "Hr", "ar" to "Ar Ara", "he" to "He Heb", "ja" to "Ja Jp Jap", "ko" to "Ko Kor", "zh" to "Zh Ch Cn Chi ChS ChT")
private val LONG_TONGUES = table("es" to "spanish español espanol castellano", "en" to "english", "fr" to "french francais", "de" to "german deutsch", "it" to "italian italiano", "pt" to "portuguese portugues", "ja" to "japanese", "ko" to "korean", "zh" to "chinese", "ru" to "russian", "nl" to "dutch", "pl" to "polish", "sv" to "swedish")
private val WORDS = mapOf("beta" to "Beta", "alpha" to "Alfa", "proto" to "Prototipo", "prototype" to "Prototipo", "demo" to "Demo", "sample" to "Muestra", "kiosk" to "Demo de tienda", "preview" to "Avance", "promo" to "Promocional", "pre-release" to "Anterior a la venta", "debug" to "De pruebas", "taikenban" to "Demo", "possible" to "",
    "hack" to "Modificado", "pirate" to "Pirata", "bootleg" to "Pirata", "hacked" to "Modificado")

/** Para qué Spectrum es: los de 128K suenan mejor y a veces traen más. */
private val SPECTRUMS = mapOf("128k" to "Para el de 128K", "48k" to "Para el de 48K", "48-128k" to "Para el de 48K y el de 128K", "16k" to "Para el de 16K", "+2a" to "Para el +2A", "+3" to "Para el +3")
/** Los ordenadores: sus juegos iban en caras de disco o de cinta, y a veces en partes que se abren por separado. */
internal val PIECED = setOf("zx", "zx81", "cpc", "c64", "msx", "amiga", "x68k")
/** «Disk 2 Side A», «Side B», «Part 1 of 3», «Tape 2 Side A». Solo si la seña no dice nada más: «Magic Disk 4» es el nombre de una revista. */
private val PIECE = Regex("""(?:(disk|disc|tape|part) (\d+|[a-h])((?:[-/]\d+)*)(?: of \S+)?)? ?(?:side ([a-h1-9])([-/][a-h1-9])?(?: of \S+)?)?""", RegexOption.IGNORE_CASE)

private const val OF = " of "
/** El «Disk 0» con el que empiezan algunos juegos de Amiga. El 0 ya quiere decir que va en uno solo. */
internal const val ZERO = 100
/** Para qué Amiga es: los AGA solo van en los últimos, que tenían mejores gráficos. */
private val AMIGAS = mapOf("aga" to "Para el Amiga 1200", "ecs" to "Para el Amiga 600", "ocs" to "Para el Amiga 500", "cd32" to "Del Amiga CD32", "cdtv" to "Del CDTV")

private class Reader(val console: String) {
    var by = "disco"; var part = ""
    val places = LinkedHashSet<String>(4); val tongues = LinkedHashSet<String>(4); val notes = ArrayList<String>(2); val odd = ArrayList<String>(2)
    /** Ya se ha dicho qué disco es de cuántos. */
    private var listed = false
    var many = 0; var fan = false; var kind = 0; var disc = 0; var rev = 0; var sure = false; var spoken = false; var late = 0

    fun done(): Edition {
        // Si no dice los idiomas, los del país. En Europa y en todo el mundo no se puede saber.
        if (tongues.isEmpty() && many == 0 && !fan && "EU" !in places) for (p in places) SPOKEN[p]?.let { tongues += it }
        return Edition(places.sortedBy(ORDER::indexOf).toSet(), tongues.sortedBy(SPEECH::indexOf).toSet(), many, fan, kind, notes.distinct(), odd, disc, rev, sure, late, by, part)
    }
    private fun note(s: String, k: Int = 0) { if (s.isNotEmpty()) notes += s; if (k > kind) kind = k }

    private fun place(s: String): List<String>? = SHORT_PLACES[s] ?: if (s.length > 2) LONG_PLACES[s.lowercase()] else if (s.length == 2 && s[0].isLowerCase()) SHORT_PLACES[s.uppercase()].takeIf { s == "jp" || s == "us" || s == "eu" } else null
    private fun tongue(s: String): String? = (SHORT_TONGUES[s] ?: (if (s.length == 3 || s == "EN") SHORT_TONGUES[s[0].uppercase() + s.substring(1).lowercase()] else null) ?: (if (s.length > 5 && s[2] == '-') SHORT_TONGUES[s.substring(0, 2)] else null) ?: if (s.length > 4) LONG_TONGUES[s.lowercase()] else null)?.get(0)
    /** Un trozo de «USA, Europe», «En,Fr,De» o «ES - PT». */
    private fun piece(s: String): Boolean {
        val p = place(s)
        // «(EU) (ES - IT)»: ya se sabe que es de Europa, y lo segundo son los idiomas.
        if (p != null && s.length == 2 && s[0].isUpperCase() && p.size == 1 && ("EU" in places || spoken)) SPOKEN[p[0]].let { t -> if (t != null && p[0] !in REGIONAL) { tongues += t; return true } }
        if (p != null && !(console == "arcade" && s.length == 1)) { places += p; return true }
        tongue(s)?.let { tongues += it; spoken = true; return true }
        return false
    }

    fun tag(t: String, square: Boolean) {
        // «bootleg?»: quien le puso el nombre no estaba seguro.
        val s = t.trim().removeSuffix("?"); if (s.isEmpty() || STAMP.containsMatchIn(s)) return
        // Detrás de «Disk 1 of 2» va cómo se llama ese disco: «(Data)», «(Scenario 1)», «(Disk A)». No distingue una versión de otra.
        if (listed && !square) return
        if (console in PIECED && pieced(s)) return
        if (square) return copies(s)
        if (piece(s)) return
        val l = s.split(',', '+', '/').flatMap { it.split(" - ") }.map { it.trim() }.filter { it.isNotEmpty() }
        if (l.size > 1 && l.all { place(it) != null || tongue(it) != null }) { l.forEach(::piece); return }
        words(s)
    }

    private fun pieced(s: String): Boolean {
        val (what, n, more, side, both) = (PIECE.matchEntire(s) ?: return false).destructured; if (what.isEmpty() && side.isEmpty()) return false
        val a = number(n.uppercase()); val b = number(side.uppercase()); val w = when (what.lowercase()) { "tape" -> "cinta"; "part" -> "parte"; else -> "disco" }
        // Las caras se numeran seguidas: la A del segundo disco es la tercera. Hay quien ya las llama C y D.
        disc = if (b == 0) (if (n == "0") ZERO else a) else if (a == 0 || b > 2) b else a * 2 - 2 + b
        listed = OF in s.lowercase()
        by = if (b == 0) w else if (a == 0) "cara" else "cara de $w"
        part = listOf(if (a == 0 && disc != ZERO) "" else "$w $a$more", if (b == 0) "" else "cara " + (side + both).uppercase()).filter { it.isNotEmpty() }.joinToString(", ").replaceFirstChar { it.uppercase() }
        return true
    }

    /** Una seña con varias palabras: «Rev 1», «Disc 2 of 3», «Beta 1993-06-27», «World 910522». */
    private fun words(s: String) {
        val w = s.split(' ', ',').filter { it.isNotEmpty() }; var i = 0; var known = false; val rest = ArrayList<String>(w.size)
        while (i < w.size) {
            val x = w[i]; val low = x.lowercase(); val next = w.getOrNull(i + 1)
            val pair = if (next == null) null else LONG_PLACES["$low ${next.lowercase()}"]
            when {
                pair != null -> { places += pair; i++; known = true }
                (low == "disc" || low == "disk" || low == "cd") && console !in PIECED && next != null && number(next) > 0 -> { disc = number(next); i++; if (w.getOrNull(i + 1) == "of") i += 2; known = true }
                low == "rev" || low == "revision" -> { if (next != null && next.length <= 4) { rev = maxOf(rev, number(next)); note("Revisión ${next.uppercase()}"); i++ }; known = true }
                (low[0] == 'v' && low.length > 1 && low[1].isDigit() && low.any { it == '.' } || low == "version" && next?.get(0)?.isDigit() == true) -> { val v = if (low == "version") next!!.also { i++ } else low.substring(1); if (v != "1.0" && v != "1.000") { note("Versión $v"); rev = maxOf(rev, v.filter(Char::isDigit).take(2).toInt()) }; known = true }
                x.length in 2..3 && x[0] == 'M' && x.drop(1).all(Char::isDigit) -> { many = x.drop(1).toInt(); known = true }
                low == "alt" || low == "alternate" -> { note("Otra copia"); known = true; if (next != null && number(next) > 0) i++ }
                low == "unk" -> { note("Sin identificar"); known = true }
                low == "unl" || low == "unlicensed" -> { note("Sin licencia"); known = true }
                low == "pd" || low == "hb" || low == "aftermarket" || low == "homebrew" -> { note("De aficionados"); known = true }
                console == "zx" && low in SPECTRUMS -> { note(SPECTRUMS.getValue(low)); known = true }
                console == "amiga" && low in AMIGAS -> { note(AMIGAS.getValue(low)); known = true; if (next == "&") i++ }
                x == "BS" -> { note("De Satellaview"); known = true }
                x == "ST" -> { note("De Sufami Turbo"); known = true }
                x == "VC" || low == "virtual" && next?.lowercase() == "console" -> { note("De la Consola Virtual"); if (x != "VC") i++; known = true }
                x == "GC" || low == "gamecube" -> { note("De GameCube"); known = true; if (next == "Edition") i++ }
                x == "NTSC" -> known = true
                // Taito y Namco lo dicen con la última letra, «Ver 2.1J», y Konami con la primera, «ver JAA».
                console == "arcade" && low.startsWith("ver") && low.trimEnd('.') == "ver" && next != null && maker(next) -> { i++; rest += next; known = true }
                x == "b" && w.size == 1 -> { note("Copia con fallos", Edition.BROKEN); known = true }
                word(low) -> { known = true; if (next != null && number(next) > 0 && next.length <= 3) { notes[notes.lastIndex] += " $next"; i++ } }
                // De lo que va suelto entre otras palabras solo se cree lo que no puede ser otra cosa.
                x.length > 2 && LONG_PLACES[low] != null -> { places += LONG_PLACES.getValue(low); known = true }
                console == "arcade" && (x == "US" || x == "UK") -> { places += x; known = true }
                x.length > 4 && LONG_TONGUES[low] != null -> { tongues += LONG_TONGUES.getValue(low); known = true }
                tongues(x) -> { x.split(',').forEach { piece(it) }; known = true }
                else -> rest += x
            }
            i++
        }
        // «Hack, Spanish v1.0»: lo que han cambiado es el idioma.
        if (w.size > 1 && w[0] == "Hack" && w.any { LONG_TONGUES[it.lowercase()] != null }) { fan = true; kind = 0; notes.remove("Modificado"); notes.add(0, "Traducida por aficionados") }
        // El año y la casa no distinguen una versión de otra.
        if (rest.isNotEmpty()) rest.joinToString(" ").let { r -> if (!(r.length == 4 && r.all { it.isDigit() || it == 'x' }) && r != "Enhanced" && r !in SILENT) odd += if (known && rest.size < w.size) r else s }
    }
    private fun maker(x: String): Boolean {
        val c = if (x.length > 2 && x[0].isDigit()) x.last() else if (x.length == 3 && x.all { it in 'A'..'Z' }) x[0] else return false
        places += when (c) { 'J' -> "JP"; 'U' -> "US"; 'E' -> "EU"; 'O' -> "W"; 'K' -> "KR"; 'A' -> if (x[0].isDigit()) "US" else "AS"; else -> return false }; return true
    }
    private fun tongues(x: String) = x.length > 3 && ',' in x && x.split(',').all { tongue(it) != null }
    private fun word(low: String): Boolean {
        val k = low.trimEnd { it.isDigit() || it == '.' || it == '-' }; val n = WORDS[k] ?: WORDS[low.substringBefore('-')] ?: return false
        note(n, if (n == "Modificado" || n == "Pirata") Edition.CHANGED else Edition.TRIAL); return true
    }
    private fun number(s: String): Int = s.trimEnd('!', ',').let { t -> t.toIntOrNull() ?: if (t.length == 1 && t[0] in 'A'..'Z') t[0] - 'A' + 1 else 0 }

    /** Lo que va entre corchetes: «!», «b1», «h1C», «T+Spa100%_Autor». También junto y sin signos, como lo deja Telegram: «T Eng 98 Autor». */
    private fun copies(s: String) {
        if (s.all { it == '!' }) { sure = true; return }
        val w = s.split(' ', '_').filter { it.isNotEmpty() }; var i = 0
        while (i < w.size) {
            val x = w[i]
            val at = translation(x); val split = at < 0 && (x == "T" || x == "JT") && w.getOrNull(i + 1)?.let { said(it) } != null
            // Detrás va quién la hizo: no hay más señas.
            if (at >= 0 || split) {
                val t = if (split) w[i + 1] else x.substring(at)
                said(t)?.let { tongues.clear(); tongues += it }; fan = true
                return note(translated(t.substring(3).trim('-', '.'), w.drop(if (split) i + 2 else i + 1), at > 0 && x[at - 1] == '-'))
            }
            val low = x.lowercase()
            when {
                x == "VC" -> note("De la Consola Virtual")
                x == "!" -> sure = true
                x[0] in "vV" && x.length > 1 && x[1].isDigit() -> { val v = if ('.' in x || w.getOrNull(i + 1)?.all(Char::isDigit) != true) x.substring(1) else x.substring(1) + "." + w[++i]; if (v != "1.0") { note("Versión $v"); rev = maxOf(rev, v.filter(Char::isDigit).take(2).ifEmpty { "0" }.toInt()) } }
                x.length in 2..3 && x[0] == 'M' && x.drop(1).all(Char::isDigit) -> many = x.drop(1).toInt()
                low == "sound" && w.getOrNull(i + 1)?.lowercase() == "restored" -> { note("Con el sonido arreglado"); i++ }
                low == "bootleg" || low == "hack" -> note(if (low == "hack") "Modificado" else "Pirata", Edition.CHANGED)
                x.length > 1 && x[0] in "bohtfpa" && (x[1].isDigit() || x[1] in "IM" || x[1] in "ohtfpab" && x.length > 3) || x == "b" || x == "o" || x == "h" || x == "a" || x == "p" || x == "f" || x == "t" -> marks(x)
                word(low) -> {}
                else -> if (x.length > 2) odd += x
            }
            i++
        }
    }
    private val SHORT = Regex("""(\d)(\d\d[a-z]?\d?)"""); private val EARLY = listOf("Beta", "RC", "Pre", "Partial", "Debug")
    /** «100%», «99.5%», «1.0»: hasta dónde llega una traducción; y detrás, de quién es. [old]: hay otra más nueva. */
    private fun translated(state: String, rest: List<String>, old: Boolean): String {
        var s = state; val by = ArrayList(rest)
        // «T Eng 98 Autor»: el número va suelto.
        if (s.isEmpty() && by.isNotEmpty() && by[0].trimEnd('%').toDoubleOrNull() != null) s = by.removeAt(0)
        // «0 4»: Telegram ha quitado el punto.
        if (s.length == 1 && s[0].isDigit() && by.isNotEmpty()) by[0].takeWhile(Char::isDigit).let { d -> if (d.length in 1..(if (s == "0") 4 else 2) && by[0].length - d.length < 2) s += "." + by.removeAt(0) }
        // «101» es la versión 1.01, y «050», la 0.50: los que ponen estos nombres se ahorran el punto.
        SHORT.matchEntire(s)?.let { s = it.groupValues[1] + "." + it.groupValues[2] }
        val v = s.takeWhile { it.isDigit() || it == '.' }; val n = (if (s.endsWith('%')) s.dropLast(1) else if (s.length - v.length < 3) v else s).toDoubleOrNull(); val part = if (n != null && (s.endsWith('%') || '.' !in s) && n >= 10) n.coerceAtMost(100.0) else null
        val raw = part == null && (n != null && n < 1 || EARLY.any { s.startsWith(it, true) })
        // Primero las terminadas, de la más nueva a la más vieja; luego las que no dicen cómo van, y al final las que están a medias.
        late = (if (old) 5000 else 0) + if (part != null && part < 100) ((100 - part) * 40).toInt() + 200 else if (raw) 3000 - ((n ?: 0.0) * 1000).toInt() else if (part == null && n == null) 100 else (60 - (if (part != null) 10 else (n!! * 10).toInt())).coerceIn(0, 60)
        by.removeAll { it.length < 2 || it[0].isDigit() }
        val how = if (part != null && part < 100) " al ${if (part % 1 == 0.0) "${part.toInt()}" else "$part".replace('.', ',')} %" else ""
        return "Traducida$how por " + (if (by.isEmpty()) "aficionados" else by.joinToString(" ")) + (if (part == null && n != null && n > 0) ", versión $s" else "") + (if (raw) ", sin terminar" else "") + if (old) " (antigua)" else ""
    }
    /** «b1», «h2C», «o1f1»: cada letra dice qué le pasa a la copia. */
    private fun marks(x: String) {
        var i = 0
        while (i < x.length) {
            when (if (i == 0 || !x[i - 1].isLetter()) x[i] else ' ') {
                'b' -> note("Copia con fallos", Edition.BROKEN); 'o' -> note("Copia con datos de sobra", Edition.BROKEN)
                'h', 'f' -> note("Copia retocada", Edition.CHANGED); 't' -> note("Con trucos", Edition.CHANGED); 'p' -> note("Pirata", Edition.CHANGED); 'a' -> note("Otra copia" + x.drop(i + 1).takeWhile(Char::isDigit).let { if (console in PIECED && it.isNotEmpty() && it != "1") " $it" else "" })
            }
            i++
        }
    }

    /** Lo que se lee en el propio título: «Juego - Spanish Version». */
    fun ending(t: String) {
        val s = t.trimEnd().lowercase()
        val w = s.removeSuffix(" version").substringAfterLast(' '); val before = s.removeSuffix(" version").removeSuffix(w).trimEnd()
        if (s.endsWith(" version") && before.endsWith("-") || w == "español" || w == "castellano") LONG_TONGUES[w]?.let { tongues.clear(); tongues += it }
    }

    private companion object {
        val ORDER = PLACES.keys.toList(); val SPEECH = TONGUES.keys.toList()
        val SILENT = setOf("SGB Enhanced", "SGB", "GB Compatible", "NDSi", "NDSi Enhanced", "CGB", "EDC", "NP")
        /** Cuándo se copió: «Thu 22 06 2017 11 41 18». */
        val STAMP = Regex("""^(NP )?(Mon|Tue|Wed|Thu|Fri|Sat|Sun) \d""")
        /** Con «EU» delante, estos siguen siendo sitios y no idiomas. */
        val REGIONAL = setOf("AU", "UK", "US", "JP", "KR", "CA")
    }
}

/** Dónde empieza el idioma en «T+Spa100%», «JT+Eng» o «T-Fre»; -1 si no es una traducción. */
private fun translation(x: String): Int { val i = if (x.startsWith("JT") || x.startsWith("RT")) 2 else if (x.startsWith("T")) 1 else return -1; return if (i < x.length && (x[i] == '+' || x[i] == '-') && said(x.substring(i + 1)) != null) i + 1 else -1 }
/** El idioma con el que empieza [x]: «Spa100%», «Eng2014». */
private fun said(x: String): String? = if (x.length < 3) null else SHORT_TONGUES[x.substring(0, 3)]?.get(0)?.takeIf { x[0].isUpperCase() }

// ---- Elegir ----

/** Una versión de un juego para elegir. Si va en varios discos, [games] los lleva todos, por orden. */
class Version(val games: List<Game>, val edition: Edition, val about: String) {
    val game get() = games[0]
    /** Lo que falta por descargar; vacío si ya se puede jugar. */
    val missing get() = games.filter { it.remote }
    val here get() = games.none { it.remote }
}

/**
 * Las versiones que hay entre los archivos [l] de un mismo juego, de la que más interesa a la que menos: el español primero.
 * [origin] dice de qué archivo de la nube salió uno ya descargado: al sacarlo de su .zip puede llamarse de otra manera.
 */
internal fun versionsOf(l: List<Game>, origin: (Game) -> Game = { it }): List<Version> {
    class Pile(val e: Edition) { val discs = java.util.TreeMap<Int, Game>(); val whole get() = (if (ZERO in discs) discs.size - 1 else discs.size).let { discs.size > 1 && discs.firstKey() == 1 && discs.headMap(ZERO).lastKey() == it } }
    val piles = ArrayList<Pile>()
    for ((g, e) in l.map { it to Edition.of(origin(it)) }.sortedWith(compareBy({ it.second.rank }, { it.second.odd.joinToString().padStart(40) }, { it.first.uri }))) {
        val p = if (e.disc == 0) null else piles.filter { it.e.disc > 0 && e.disc !in it.discs && it.e.same(e) }.let { m -> m.firstOrNull { it.e.odd == e.odd } ?: m.firstOrNull() }
        (p ?: Pile(e).also { piles += it }).discs[e.disc] = g
    }
    // Un disco puede llevar una señal que los demás no: «(Rev 1) (Disc 1)» y «(Disc 2)». Se juntan si no hay duda de con cuál va.
    for (p in piles.filter { it.e.disc > 0 && !it.whole }) {
        if (p !in piles || p.whole) continue
        val m = piles.filter { o -> o !== p && o.e.disc > 0 && !o.whole && o.e.kind == p.e.kind && o.e.by == p.e.by && o.e.places == p.e.places && o.e.tongues == p.e.tongues && o.discs.keys.none { it in p.discs } }
        if (m.size == 1) { val (a, b) = if (piles.indexOf(p) < piles.indexOf(m[0])) p to m[0] else m[0] to p; a.discs += b.discs; piles -= b }
    }
    // En los ordenadores, de los discos que no cambian solo se guardó una copia: «(Disk 1)[a]» y «(Disk 1)[a2]» van los dos con el mismo «(Disk 2)».
    if (l.isNotEmpty() && l[0].console in PIECED) {
        val had = piles.map { it to it.discs.keys.toSet() }
        for ((p, mine) in had) if (p.e.disc > 0) for ((o, theirs) in had) if (o !== p && o.e.disc > 0 && o.e.by == p.e.by && o.e.kind == p.e.kind && o.e.places == p.e.places && o.e.tongues == p.e.tongues && (o.e.odd == p.e.odd || o.e.odd.isEmpty() || p.e.odd.isEmpty()))
            for (n in theirs) if (n !in mine && n !in p.discs) p.discs[n] = o.discs.getValue(n)
    }
    fun discs(p: Pile) = if (p.e.disc == 0) "" else if (p.whole) "${p.discs.size} ${p.e.by.substringBefore(' ')}s" else if (p.discs.size == 1) p.e.piece else if (p.e.by != "disco") "${p.discs.size} ${p.e.by.substringBefore(' ')}s, no todas" else "Discos " + p.discs.keys.map { if (it == ZERO) 0 else it }.sorted().let { it.dropLast(1).joinToString(", ") + " y " + it.last() }
    val said = piles.map { p -> listOf(p.e.about, discs(p)).filter { it.isNotEmpty() }.joinToString(" • ") }.toMutableList()
    fun twins() = piles.indices.groupBy { piles[it].e.badge + piles[it].e.name + said[it] }.values.filter { it.size > 1 }
    // Si dos se leerían igual, se añade lo que lleven de raro; y si ni así, se numeran.
    for (t in twins()) for (i in t) piles[i].e.odd.joinToString(" • ", transform = ::spoken).let { if (it.isNotEmpty()) said[i] = listOf(said[i], it).filter(String::isNotEmpty).joinToString(" • ") }
    for (t in twins()) t.forEachIndexed { n, i -> if (n > 0) said[i] = if (said[i].substringAfterLast("• ").startsWith("Copia ")) "${said[i]} ${n + 1}" else listOf(said[i], "Copia ${n + 1}").filter(String::isNotEmpty).joinToString(" • ") }
    return piles.mapIndexed { i, p -> Version(listOfNotNull(p.discs[ZERO]) + p.discs.headMap(ZERO).values, p.e, said[i]) }
}
/** Lo raro más corriente, dicho en español. */
private fun spoken(s: String): String {
    val n = s.filter(Char::isDigit); val w = s.lowercase()
    return if (w == "set $n") "Variante $n" else if (w == "$n players") "$n jugadores" else when (w) { "older", "old version", "earlier" -> "Más antigua"; "newer", "new version", "later" -> "Más nueva"; "rumble version" -> "Con vibración"; else -> s }
}

// ---- Juntar ----

/**
 * De qué juego es un archivo: los que dan el mismo número son versiones de lo mismo. Va en un número y no en letras porque hay
 * que tenerlo de decenas de miles; que dos juegos distintos den el mismo es menos probable que un fallo de la memoria.
 */
internal fun bond(console: String, key: String): Long {
    var h = -0x340d631b7bdddcdbL
    fun add(s: String) { for (c in s) { h = h xor c.code.toLong(); h *= 0x100000001b3L } }
    add(console); add("/"); add(bondOf(key)); return if (h == 0L) 1 else h
}

private val ROMANS = mapOf("II" to "2", "III" to "3", "IV" to "4", "VI" to "6", "VII" to "7", "VIII" to "8", "IX" to "9")
private val IDLE = setOf("THE", "AND")

/**
 * Las letras y cifras que cuentan de un título, para saber si dos archivos son el mismo juego. [key] va en mayúsculas y sin acentos.
 * Da igual el artículo, los signos, los espacios y si el número va en romano. Nada más: ante la duda, son juegos distintos.
 */
internal fun bondOf(key: String): String {
    val w = ArrayList<String>(8); var i = 0
    while (i < key.length) {
        while (i < key.length && !key[i].isLetterOrDigit() && key[i] != '+') i++
        val from = i; var cut = false
        while (i < key.length && (key[i].isLetterOrDigit() || key[i] in "'’´`" || key[i] == '+' && i > from)) { if (!key[i].isLetterOrDigit() && key[i] != '+') cut = true; i++ }
        if (i == from) { if (i < key.length) i++; continue }
        w += key.substring(from, i).let { if (cut) it.filter { c -> c.isLetterOrDigit() || c == '+' } else it }
    }
    if (w.size > 1 && w.last() == "VERSION") w.removeAt(w.lastIndex)
    val out = StringBuilder(key.length)
    // «A» solo es un artículo al principio: «Fire Pro Wrestling A» es otro juego.
    for ((n, x) in w.withIndex()) { if (w.size > 1 && (x in IDLE || n == 0 && (x == "A" || x == "AN"))) continue; val y = ROMANS[x] ?: x; if (out.isNotEmpty() && out.last().isDigit() && y[0].isDigit()) out.append(' '); out.append(y) }
    return if (out.isEmpty()) key else out.toString()
}

/** Esa versión ([Edition.rank]) dice que solo está en un idioma que no es ni español ni inglés. */
internal fun foreign(rank: Int) = rank / IN_SPANISH == 2 && rank / 10_000_000 % 10 >= 6

/** Por debajo de este número ([Edition.rank]) están las versiones en español. */
internal const val IN_SPANISH = 100_000_000
