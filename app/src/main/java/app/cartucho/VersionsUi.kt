package app.cartucho

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Los colores de cada apartado ([Edition.SHELF]): el verde es español; el rojo, lo que puede fallar. */
private val SHELF_COLORS = listOf(Color(0xFF2E8B57), Color(0xFF2F6FD6), Color(0xFF6B6F78), Color(0xFF9A6B1F), Color(0xFF9C3B46))

/**
 * Las versiones de un juego, para elegir cuál se descarga o a cuál se juega. Es la misma en los dos temas.
 * Van por apartados y lo primero que se lee es el idioma. Abajo, el archivo de la que está marcada.
 */
@Composable internal fun Versions(app: App) = BoxWithConstraints(Modifier.fillMaxSize()) {
    val l = app.versions; val look = LocalLook.current; val slim = maxWidth < 560.dp
    // Cada apartado empieza con su nombre: -1 - apartado. Lo demás son puestos de la lista. Si solo hay uno, no hace falta decirlo.
    val rows = remember(l) { val many = l.distinctBy { it.edition.shelf }.size > 1; buildList { l.forEachIndexed { i, v -> if (many && (i == 0 || l[i - 1].edition.shelf != v.edition.shelf)) add(-1 - v.edition.shelf); add(i) } } }
    val at = remember(l) { derivedStateOf { app.sel.removePrefix("v:").toIntOrNull()?.coerceIn(l.indices.first, l.lastIndex.coerceAtLeast(0)) ?: 0 } }
    // Lo marcado se ve siempre con algo por encima: el nombre de su apartado, si es la primera.
    fun top() = (rows.indexOf(at.value) - 2).coerceAtLeast(0)
    val st = rememberLazyListState(Snapshot.withoutReadObservation { top() })
    LaunchedEffect(l) { snapshotFlow { top() }.collect { st.scrollToItem(it) } }
    Column(Modifier.fillMaxSize(), Arrangement.spacedBy(6.dp)) {
        LazyColumn(Modifier.weight(1f).fillMaxWidth(), st) {
            items(rows.size, key = { rows[it] }) { n ->
                val i = rows[n]
                if (i < 0) T(Edition.SHELF[-1 - i], Modifier.padding(start = 8.dp, top = if (n == 0) 0.dp else 5.dp), 13.sp, FontWeight.Bold, look.mut) else l.getOrNull(i)?.let { Row1(app, i, it, slim) }
            }
        }
        val v = l.getOrNull(at.value)
        T(if (v == null) "" else "${at.value + 1} de ${l.size} • ${fileOf(v)}", Modifier.padding(horizontal = 8.dp), 12.sp, c = look.mut)
    }
}

@Composable private fun Row1(app: App, i: Int, v: Version, slim: Boolean) {
    val l = LocalLook.current; val q = v.games.map { app.cloud.queue.indexOf(it.uri) }.filter { it >= 0 }.minOrNull() ?: -1
    Row(Modifier.item(app, "v:$i", scroll = false).fillMaxWidth().plate(l).padding(if (slim) 9.dp else 12.dp, if (slim) 3.dp else 6.dp), Arrangement.spacedBy(if (slim) 10.dp else 14.dp), Alignment.CenterVertically) {
        Box(Modifier.width(34.dp).clip(RoundedCornerShape(7.dp)).background(SHELF_COLORS[v.edition.shelf]).padding(vertical = 4.dp), Alignment.Center) { T(v.edition.badge, size = 14.sp, w = FontWeight.Black, c = Color.White) }
        Column(Modifier.weight(1f)) {
            T(v.edition.name, size = 15.sp, w = FontWeight.Bold)
            if (v.about.isNotEmpty()) T(v.about, size = 12.sp, c = l.mut)
        }
        when {
            q == 0 -> T("${(app.cloud.progress * 100).toInt()} %", size = 14.sp, w = FontWeight.Bold)
            q > 0 -> Icon("clock", l.mut, 18.dp)
            v.here -> { T(if (app.game?.let { it in v.games } == true) "La que usas" else "La tienes", size = 13.sp, c = l.mut); Icon("play", l.fg, 18.dp, full = true) }
            else -> { T((if (v.missing.size < v.games.size) "Faltan " else "") + size(v.missing.sumOf { app.cloud.remotes[it.uri]?.size ?: 0 }), size = 13.sp, c = l.mut); Icon("down", l.fg, 18.dp) }
        }
    }
}

/** El nombre del archivo, sin la marca de la página de la que salió. */
private fun fileOf(v: Version): String {
    val f = v.game.file; val e = f.substringAfterLast('.', "")
    return Marks.strip(f.substringBeforeLast('.')) + (if (e.isEmpty()) "" else ".$e") + if (v.games.size > 1) " y ${v.games.size - 1} más" else ""
}
