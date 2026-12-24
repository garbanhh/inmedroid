package app.cartucho

import java.io.File
import java.io.FileOutputStream
import java.io.FilterOutputStream
import java.io.IOException
import java.io.InputStream

/**
 * Cambia lo que hay en la app por lo de una copia: todo o nada.
 * Primero [prepare] lo saca todo a una carpeta aparte, que es lo que tarda y lo que puede fallar. Luego [finish] lo pone en su sitio con cambios de nombre,
 * que no necesitan espacio. Si se apaga a la mitad, al volver a abrir la app [finish] acaba lo que faltaba; si algo no se puede poner, vuelve todo a como estaba.
 */
internal class Restore(private val files: File) {
    /** Lo que se estaba recuperando. [same]: la copia es de una consola igual. [mine]: las partidas que se dejan como estaban. */
    class Job(val head: Head, val same: Boolean, val mine: Set<String>, val put: List<String>)

    private val dir = File(files, "recuperando"); private val new = File(dir, "nuevo"); private val old = File(dir, "antes")
    /** Mientras no esté, no se ha cambiado nada. */
    private val ready = File(dir, "listo.txt")

    fun prepare(i: InputStream, what: Set<String>, same: Boolean, mine: Set<String> = emptySet(), tell: (Long) -> Unit = {}) {
        if (finish() != null) clear()
        try {
            var last: Pair<File, Long>? = null; fun date() { last?.let { (f, at) -> f.setLastModified(at) }; last = null }
            new.mkdirs()
            val head = walk(i, tell) { x ->
                date(); if (x.path !in what) return@walk null
                val f = File(new, x.path); f.parentFile!!.mkdirs(); last = f to x.at; val o = FileOutputStream(f)
                object : FilterOutputStream(o.buffered(1 shl 16)) {
                    override fun write(b: ByteArray, off: Int, len: Int) = out.write(b, off, len)
                    override fun close() { try { flush(); o.fd.sync() } finally { o.close() } }
                }
            }
            date(); val t = File(dir, "listo.tmp")
            FileOutputStream(t).use { it.write((listOf(if (same) "igual" else "otra") + mine.map { x -> "mia\t$x" } + what.sorted().map { x -> "pon\t$x" } + "" + head.write()).joinToString("\n").toByteArray()); it.fd.sync() }
            move(t, ready)
        } catch (e: Throwable) { clear(); throw e }
    }

    /** Pone en su sitio lo que hay preparado. Null si no hay nada que acabar. Después hay que llamar a [clear]. */
    fun finish(): Job? {
        if (!dir.exists()) return null
        if (!ready.exists()) { clear(); return null }
        val t = ready.readText(); val l = t.substringBefore("\n\n").lines(); fun all(k: String) = l.filter { it.startsWith("$k\t") }.map { it.substringAfter('\t') }
        val job = Job(Head.read(t.substringAfter("\n\n")), l[0] == "igual", all("mia").toSet(), all("pon")); val spare = ArrayList<File>()
        try {
            for (p in job.put) {
                // Si no está preparado es que ya se puso antes de que se apagara.
                val n = File(new, p); if (!n.exists()) continue; val f = File(files, p); f.parentFile!!.mkdirs()
                // Lo que iba bien en otra consola puede no ir en esta: con la copia de antes, si el juego se cierra, vuelve lo que había.
                if (!job.same && p.startsWith("ajustes/")) File(f.path + ".antes").let { b -> if (!b.exists()) { val c = File(dir, "copia.tmp"); c.writeBytes(if (f.exists()) f.readBytes() else ByteArray(0)); move(c, b); spare += b } }
                if (f.exists()) { val o = File(old, p); o.parentFile!!.mkdirs(); move(f, o) }
                move(n, f)
            }
        } catch (e: IOException) { if (undo(job)) { spare.forEach { it.delete() }; clear() }; throw e }
        return job
    }
    private fun undo(job: Job): Boolean {
        var all = true
        for (p in job.put.asReversed()) {
            val n = File(new, p); val f = File(files, p); val o = File(old, p)
            if (!n.exists() && f.exists() && !f.renameTo(n)) { all = false; continue }
            if (o.exists() && !o.renameTo(f)) all = false
        }
        return all
    }
    private fun move(a: File, b: File) { if (!a.renameTo(b)) throw IOException("no se puede poner ${b.name}") }
    fun clear() { dir.deleteRecursively() }
}
