package app.cartucho

import android.content.ContentProvider
import android.content.ContentValues
import android.content.Context
import android.net.Uri
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.RandomAccessFile
import java.util.concurrent.LinkedBlockingQueue
import java.util.concurrent.TimeUnit
import kotlin.concurrent.thread

class FakeStart : ContentProvider() {
    override fun onCreate(): Boolean { val d = File(context!!.filesDir, "falso"); if (d.isDirectory) Td.wire = FakeTelegram(d); return true }
    override fun query(u: Uri, p: Array<out String>?, s: String?, a: Array<out String>?, o: String?) = null
    override fun getType(u: Uri) = null
    override fun insert(u: Uri, v: ContentValues?) = null
    override fun delete(u: Uri, s: String?, a: Array<out String>?) = 0
    override fun update(u: Uri, v: ContentValues?, s: String?, a: Array<out String>?) = 0
}

/**
 * Contesta como TDLib, para probar sin cuenta. En la carpeta [dir]: «temas.txt» (un tema por línea), «lista.tsv» (tema, tamaño y nombre)
 * y, si se quiere que un archivo tenga contenido de verdad, «archivos/nombre». «movil» existe cuando ya se ha leído el código QR.
 */
class FakeTelegram(private val dir: File) : Wire {
    private val out = LinkedBlockingQueue<String>()
    private var client = 0
    private var base = File("."); private var files = File(".")
    private var password = false
    private var asked = 0
    private class F(val id: Long, val topic: Int, val size: Long, val name: String)
    private val topics by lazy { File(dir, "temas.txt").readLines().filter { it.isNotBlank() } }
    private val all by lazy { File(dir, "lista.tsv").readLines().mapIndexedNotNull { i, l -> l.split('\t').takeIf { it.size == 3 }?.let { F((i + 1) * 1048576L, it[0].toInt(), it[1].toLong(), it[2]) } }.reversed() }
    private val stop = HashSet<Int>()

    override fun create() = ++client
    override fun receive(seconds: Double): String? = out.poll((seconds * 1000).toLong(), TimeUnit.MILLISECONDS)
    private fun say(c: Int, j: JSONObject) { out += j.put("@client_id", c).toString() }
    private fun auth(c: Int, type: String, vararg p: Pair<String, Any?>) = say(c, json("updateAuthorizationState", "authorization_state" to json("authorizationState$type", *p)))
    private fun file(f: F, done: Long): JSONObject {
        val p = File(files, "documents/${f.name}")
        return json("file", "id" to (f.id / 1048576).toInt(), "size" to f.size, "expected_size" to f.size, "local" to json("localFile", "path" to if (done == f.size) p.path else "", "downloaded_size" to done, "is_downloading_completed" to (done == f.size)))
    }
    private fun part(f: F) = File(files, "temp/${f.id}")
    private fun message(f: F) = json("message", "id" to f.id, "can_be_saved" to true, "topic_id" to json("messageTopicForum", "forum_topic_id" to f.topic),
        "content" to json("messageDocument", "document" to json("document", "file_name" to f.name, "document" to file(f, 0))))

    override fun send(client: Int, text: String) {
        val q = JSONObject(text); val x = q.opt("@extra"); val c = client
        fun ok(j: JSONObject = json("ok")) = say(c, j.put("@extra", x))
        fun bad(code: Int, t: String) = ok(json("error", "code" to code, "message" to t))
        android.util.Log.i("Falso", text.take(220))
        when (q.type) {
            "setLogVerbosityLevel" -> { ok(); auth(c, "WaitTdlibParameters") }
            "setTdlibParameters" -> { base = File(q.getString("database_directory")); files = File(q.getString("files_directory")); ok(); if (File(base, "entrado").exists()) enter(c) else auth(c, "WaitPhoneNumber") }
            "requestQrCodeAuthentication" -> if (File(dir, "mala").exists()) bad(400, "API_ID_INVALID") else { ok(); thread {
                var n = 0; while (!File(dir, "movil").exists()) { if (n % 30 == 0) auth(c, "WaitOtherDeviceConfirmation", "link" to "tg://login?token=" + "AQIDprueba${n}".padEnd(48, 'x')); n++; Thread.sleep(1000); if (c != this.client) return@thread }
                password = true; auth(c, "WaitPassword", "password_hint" to "el perro") } }
            "checkAuthenticationPassword" -> if (q.getString("password") != "Perro.1") bad(400, "PASSWORD_HASH_INVALID") else { base.mkdirs(); File(base, "entrado").createNewFile(); ok(); enter(c) }
            "loadChats" -> if (q.getJSONObject("chat_list").type == "chatListMain" && asked++ == 0) {
                fun chat(id: Long, name: String, mine: String, forum: Boolean) {
                    say(c, json("updateSupergroup", "supergroup" to json("supergroup", "id" to id, "is_forum" to forum, "status" to json(mine))))
                    say(c, json("updateNewChat", "chat" to json("chat", "id" to -1000000000000L - id, "title" to name, "type" to json("chatTypeSupergroup", "supergroup_id" to id))))
                }
                chat(77, "Mi copia de juegos", "chatMemberStatusCreator", true); chat(78, "Grupo de otra persona", "chatMemberStatusMember", true); chat(79, "Mis notas", "chatMemberStatusAdministrator", false); ok()
            } else bad(404, "Not Found")
            "getChat" -> if (File(base, "entrado").exists()) { say(c, json("updateNewChat", "chat" to json("chat", "id" to q.getLong("chat_id"), "title" to "Mi copia de juegos", "type" to json("chatTypeSupergroup", "supergroup_id" to 77)))); ok(json("chat")) } else bad(400, "Chat not found")
            "getForumTopics" -> { val i = q.getInt("offset_forum_topic_id"); val l = topics.drop(i).take(50)
                ok(json("forumTopics", "topics" to JSONArray(l.mapIndexed { n, t -> json("forumTopic", "info" to json("forumTopicInfo", "forum_topic_id" to i + n + 1, "name" to t)) }), "next_offset_date" to if (i + l.size < topics.size) 5 else 0, "next_offset_message_id" to 0, "next_offset_forum_topic_id" to if (i + l.size < topics.size) i + l.size else 0)) }
            "searchChatMessages" -> thread { Thread.sleep(120); if (++asked == 9) return@thread bad(429, "Too Many Requests: retry after 3"); val from = q.getLong("from_message_id"); val l = all.filter { from == 0L || it.id < from }.take(100)
                ok(json("foundChatMessages", "total_count" to all.size, "messages" to JSONArray(l.map(::message)), "next_from_message_id" to if (l.size < 100) 0 else l.last().id)) }
            "getMessage" -> all.find { it.id == q.getLong("message_id") }?.let { ok(message(it)) } ?: bad(404, "Message not found")
            "downloadFile" -> thread { val f = all.first { (it.id / 1048576).toInt() == q.getInt("file_id") }; val n = q.getInt("file_id"); synchronized(stop) { stop -= n }
                val p = part(f).apply { parentFile!!.mkdirs() }; val real = File(dir, "archivos/${f.name}").takeIf { it.exists() }
                RandomAccessFile(p, "rw").use { o -> val src = real?.let { RandomAccessFile(it, "r") }; val b = ByteArray(maxOf(65536, (f.size / 40).toInt())); var at = o.length(); o.seek(at); src?.seek(at)
                    while (at < f.size) { if (synchronized(stop) { n in stop }) return@thread ok(file(f, at)); val k = minOf(b.size.toLong(), f.size - at).toInt(); src?.readFully(b, 0, k); o.write(b, 0, k); at += k; say(c, json("updateFile", "file" to file(f, at))); Thread.sleep(150) } }
                val d = File(files, "documents/${f.name}"); d.parentFile!!.mkdirs(); p.renameTo(d); ok(file(f, f.size)) }
            "cancelDownloadFile" -> { synchronized(stop) { stop += q.getInt("file_id") }; ok() }
            "deleteFile" -> { val f = all.first { (it.id / 1048576).toInt() == q.getInt("file_id") }; part(f).delete(); File(files, "documents/${f.name}").delete(); ok() }
            "logOut" -> { ok(); File(base, "entrado").delete(); auth(c, "LoggingOut"); auth(c, "Closed") }
            "close" -> { ok(); asked = 0; auth(c, "Closing"); auth(c, "Closed") }
            else -> bad(400, "Orden desconocida: ${q.type}")
        }
    }
    private fun enter(c: Int) { asked = 0; auth(c, "Ready") }
}
