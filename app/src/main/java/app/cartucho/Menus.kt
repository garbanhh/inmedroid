package app.cartucho

enum class Screen(val tab: String?) {
    HOME("Inicio"), CONSOLES("Consolas"), FAVS("Favoritos"), APPS("Apps"), SETTINGS("Ajustes"),
    SEARCH(null), EMUS(null), QUICK(null), APP(null), ASKHOME(null), LIBRARY(null), GAME(null), VERSIONS(null), COVER(null), CLOUD(null), PASS(null), TOPICS(null), TOPIC(null), KITS(null), EMU(null), OPTIONS(null), CREDITS(null), EMPTY(null), WELCOME(null), UPDATE(null), COPY(null), LOADS(null), ROOM(null), CHECK(null), LISTS(null);
    companion object { val tabs = entries.filter { it.tab != null } }
}

enum class Key { UP, DOWN, LEFT, RIGHT, A, B, X, Y, L, R, L2, R2, START, SELECT }

class Setting(val id: String, val title: String, val hint: String, val options: List<String>)

val SETTINGS = listOf(
    Setting("cloud", "Mostrar juegos", "Los de la nube aún no se han descargado. También con Y", listOf("Todos", "Instalados", "En la nube")),
    Setting("theme", "Tema", "Cómo se dibujan los menús", listOf("Clásico", "Con detalle")),
    Setting("lang", "Idioma de los juegos", "Los que dicen en su nombre que están en español. También con START", listOf("Todos", "Solo en español")),
    Setting("look", "Apariencia", "Colores de los menús", listOf("Oscuro", "Claro", "Color de la consola", "Mucho contraste")),
    Setting("text", "Tamaño de la letra", "Crece sobre todo la más pequeña", listOf("Normal", "Grande")),
    Setting("motion", "Animaciones", "Sin ellas, todo aparece de golpe en su sitio", listOf("Sí", "No")),
    Setting("games", "Ver los juegos en", "También puedes cambiarlo con X", listOf("Carátulas", "Lista")),
    Setting("covers", "Descargar carátulas", "De internet y solas. La colección entera, solo con wifi", listOf("Sí", "No")),
    Setting("empty", "Consolas sin juegos", "Las que aún están vacías", listOf("Mostrar", "Ocultar")),
    Setting("accent", "Color de los detalles", "Lo elegido y los botones activos", listOf("Según la consola", "Morado", "Azul", "Verde", "Naranja", "Rojo")),
    Setting("sound", "Sonido al moverte", "Un clic suave en los menús", listOf("Sí", "No")),
    Setting("apps", "Ordenar apps", "También puedes cambiarlo con X", listOf("Por nombre", "Por uso reciente")),
    Setting("hidden", "Apps ocultas", "Las ocultas con Y en la pantalla de apps", listOf("No mostrar", "Mostrar")),
)

/** Pantalla de Ajustes: secciones y las líneas de cada una. */
val SECTIONS = listOf(
    "Consola" to listOf("sethome", "quick", "sys", "s:sound"),
    "Juegos" to listOf("folder", "rescan", "emus", "s:lang", "s:empty"),
    "Nube" to listOf("cloud", "s:cloud", "loads"),
    "Carátulas" to listOf("s:covers", "covers", "s:games"),
    "Aspecto" to listOf("s:theme", "s:look", "s:accent", "s:text", "s:motion"),
    "Apps" to listOf("s:apps", "s:hidden"),
    "Mantenimiento" to listOf("check", "copy", "room"),
    "Información" to listOf("update", "credits"),
)
