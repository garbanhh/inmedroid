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
    override fun onCreate(): Boolean { watchStalls(); val d = File(context!!.filesDir, "falso"); if (d.isDirectory) Td.wire = FakeTelegram(d); return true }
    override fun query(u: Uri, p: Array<out String>?, s: String?, a: Array<out String>?, o: String?) = null
    override fun getType(u: Uri) = null
    override fun insert(u: Uri, v: ContentValues?) = null
    override fun delete(u: Uri, s: String?, a: Array<out String>?) = 0
    override fun update(u: Uri, v: ContentValues?, s: String?, a: Array<out String>?) = 0
}

/**
 * Contesta como TDLib, para probar sin cuenta. En la carpeta [dir]: «temas.txt» (un tema por línea), «lista.tsv» (tema, tamaño y nombre)
 * y, si se quiere que un archivo tenga contenido de verdad, «archivos/nombre». «lista-78.tsv» es la del grupo 78, si tiene que ser otra.
 * «borrados.txt» son los que alguien ha quitado del grupo, y con «mudo» no contesta al cerrar la sesión. «cortes.tsv» (nombre y cuántas veces) son los que se cortan a la mitad. «movil» existe cuando ya se ha leído el código QR.
 */
class FakeTelegram(private val dir: File) : Wire {
    private val out = LinkedBlockingQueue<String>()
    private var client = 0
    private var base = File("."); private var files = File(".")
    private var password = false
    private var asked = 0
    private class F(val id: Long, val topic: Int, val size: Long, val name: String)
    private val topics by lazy { File(dir, "temas.txt").readLines().filter { it.isNotBlank() } }
    /** El grupo que se está leyendo. Los mensajes de dos grupos pueden llevar el mismo número. */
    private var chat = 77L
    private val lists = HashMap<Long, List<F>>()
    private val all get() = synchronized(lists) { lists.getOrPut(chat) { (File(dir, "lista-$chat.tsv").takeIf { it.exists() } ?: File(dir, "lista.tsv")).readLines().mapIndexedNotNull { i, l -> l.split('\t').takeIf { it.size == 3 }?.let { F((i + 1) * 1048576L, it[0].toInt(), it[1].toLong(), it[2]) } }.reversed() } }
        .let { l -> val gone = File(dir, "borrados.txt").takeIf { it.exists() }?.readLines().orEmpty().toSet(); if (gone.isEmpty()) l else l.filter { it.name !in gone } }
    private val cuts by lazy { HashMap<String, Int>().apply { File(dir, "cortes.tsv").takeIf { it.exists() }?.forEachLine { l -> l.split('\t').takeIf { it.size == 2 }?.let { put(it[0], it[1].toInt()) } } } }
    private val stop = HashSet<Int>()
    /** Grupos de mentira: número, nombre, cómo está en él, si tiene temas, si es público, si es canal, personas (0 = no se sabe) y las de verdad. */
    private class G(val id: Long, val name: String, val status: String, val forum: Boolean, val public: Boolean = false, val channel: Boolean = false, val count: Int = 0, val real: Int = count)
    private val groups = listOf(
        G(77, "Mi copia de juegos", "chatMemberStatusCreator", true), G(78, "Copias de los amigos", "chatMemberStatusMember", true, real = 14),
        G(79, "Mis notas", "chatMemberStatusAdministrator", false), G(80, "Canal público de juegos", "chatMemberStatusMember", true, public = true, count = 52000),
        G(81, "Grupo grande privado", "chatMemberStatusMember", true, real = 3400), G(82, "Canal de otro", "chatMemberStatusMember", false, channel = true, real = 9),
        G(83, "Grupo que dejé", "chatMemberStatusLeft", true, real = 5), G(84, "Limitado en el grupo", "chatMemberStatusRestricted", false, count = 30),
    )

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
        android.util.Log.i("Falso", text.take(220)); if (q.has("chat_id")) chat = -1000000000000L - q.getLong("chat_id")
        when (q.type) {
            "setLogVerbosityLevel" -> { ok(); auth(c, "WaitTdlibParameters") }
            "setTdlibParameters" -> { base = File(q.getString("database_directory")); files = File(q.getString("files_directory")); ok(); if (File(base, "entrado").exists()) enter(c) else auth(c, "WaitPhoneNumber") }
            "requestQrCodeAuthentication" -> if (File(dir, "mala").exists()) bad(400, "API_ID_INVALID") else { ok(); thread {
                var n = 0; while (!File(dir, "movil").exists()) { if (n % 30 == 0) auth(c, "WaitOtherDeviceConfirmation", "link" to "tg://login?token=" + "AQIDprueba${n}".padEnd(48, 'x')); n++; Thread.sleep(1000); if (c != this.client) return@thread }
                password = true; auth(c, "WaitPassword", "password_hint" to "el perro") } }
            "checkAuthenticationPassword" -> if (q.getString("password") != "Perro.1") bad(400, "PASSWORD_HASH_INVALID") else { base.mkdirs(); File(base, "entrado").createNewFile(); ok(); enter(c) }
            "loadChats" -> if (q.getJSONObject("chat_list").type == "chatListMain" && asked++ == 0) {
                if (!File(dir, "sin_grupos").exists()) for (g in groups) {
                    val names = json("usernames", "active_usernames" to JSONArray(if (g.public) listOf("juegos_gratis") else emptyList()), "disabled_usernames" to JSONArray(), "editable_username" to if (g.public) "juegos_gratis" else "")
                    say(c, json("updateSupergroup", "supergroup" to json("supergroup", "id" to g.id, "usernames" to names, "member_count" to g.count, "is_channel" to g.channel, "is_forum" to g.forum,
                        "status" to json(g.status, "is_member" to (g.status == "chatMemberStatusRestricted")))))
                    say(c, json("updateNewChat", "chat" to json("chat", "id" to -1000000000000L - g.id, "title" to g.name, "type" to json("chatTypeSupergroup", "supergroup_id" to g.id))))
                }
                if (!File(dir, "sin_grupos").exists()) say(c, json("updateBasicGroup", "basic_group" to json("basicGroup", "id" to 90, "member_count" to 6, "status" to json("chatMemberStatusMember"), "is_active" to true)))
                say(c, json("updateNewChat", "chat" to json("chat", "id" to -90L, "title" to "Amigos del pueblo", "type" to json("chatTypeBasicGroup", "basic_group_id" to 90))))
                ok()
            } else bad(404, "Not Found")
            "getChat" -> { val g = groups.find { -1000000000000L - it.id == q.getLong("chat_id") }
                if (File(base, "entrado").exists() && g != null) { say(c, json("updateNewChat", "chat" to json("chat", "id" to q.getLong("chat_id"), "title" to g.name, "type" to json("chatTypeSupergroup", "supergroup_id" to g.id)))); ok(json("chat")) } else bad(400, "Chat not found") }
            "getSupergroupFullInfo" -> groups.find { it.id == q.getLong("supergroup_id") }?.let { ok(json("supergroupFullInfo", "member_count" to it.real)) } ?: bad(400, "Supergroup not found")
            "getForumTopics" -> { val i = q.getInt("offset_forum_topic_id"); val l = topics.drop(i).take(50)
                ok(json("forumTopics", "topics" to JSONArray(l.mapIndexed { n, t -> json("forumTopic", "info" to json("forumTopicInfo", "forum_topic_id" to i + n + 1, "name" to t)) }), "next_offset_date" to if (i + l.size < topics.size) 5 else 0, "next_offset_message_id" to 0, "next_offset_forum_topic_id" to if (i + l.size < topics.size) i + l.size else 0)) }
            "searchChatMessages" -> thread { Thread.sleep(120); if (++asked == 9) return@thread bad(429, "Too Many Requests: retry after 3"); val from = q.getLong("from_message_id"); val l = all.filter { from == 0L || it.id < from }.take(100)
                ok(json("foundChatMessages", "total_count" to all.size, "messages" to JSONArray(l.map(::message)), "next_from_message_id" to if (l.size < 100) 0 else l.last().id)) }
            "getMessage" -> all.find { it.id == q.getLong("message_id") }?.let { ok(message(it)) } ?: bad(404, "Message not found")
            "downloadFile" -> thread { val f = all.first { (it.id / 1048576).toInt() == q.getInt("file_id") }; val n = q.getInt("file_id"); synchronized(stop) { stop -= n }
                val p = part(f).apply { parentFile!!.mkdirs() }; val real = File(dir, "archivos/${f.name}").takeIf { it.exists() }
                RandomAccessFile(p, "rw").use { o -> val src = real?.let { RandomAccessFile(it, "r") }; val b = ByteArray(maxOf(65536, (f.size / 40).toInt())); var at = o.length(); o.seek(at); src?.seek(at)
                    while (at < f.size) { if (synchronized(stop) { n in stop }) return@thread ok(file(f, at)); val left = synchronized(cuts) { cuts[f.name] ?: 0 }; if (left > 0 && at >= f.size / 2) { synchronized(cuts) { cuts[f.name] = left - 1 }; return@thread bad(400, "File download has failed or was canceled") }; val k = minOf(b.size.toLong(), f.size - at).toInt(); src?.readFully(b, 0, k); o.write(b, 0, k); at += k; say(c, json("updateFile", "file" to file(f, at))); Thread.sleep(150) } }
                val d = File(files, "documents/${f.name}"); d.parentFile!!.mkdirs(); p.renameTo(d); ok(file(f, f.size)) }
            "cancelDownloadFile" -> { synchronized(stop) { stop += q.getInt("file_id") }; ok() }
            "deleteFile" -> { val f = all.first { (it.id / 1048576).toInt() == q.getInt("file_id") }; part(f).delete(); File(files, "documents/${f.name}").delete(); ok() }
            "logOut" -> if (File(dir, "mudo").exists()) bad(500, "Request aborted") else { ok(); File(base, "entrado").delete(); auth(c, "LoggingOut"); auth(c, "Closed") }
            "close" -> { ok(); asked = 0; auth(c, "Closing"); auth(c, "Closed") }
            else -> bad(400, "Orden desconocida: ${q.type}")
        }
    }
    private fun enter(c: Int) { asked = 0; auth(c, "Ready") }
}
