package ru.school.schedule10i

import org.json.JSONArray
import org.json.JSONObject

data class Group(val room: String, val teacher: String)

data class Lesson(
    val n: String,
    val subject: String,
    val rooms: List<String>,
    val groups: List<Group>,
    val time: String,
    val start: Int,
    val end: Int,
    val remote: Boolean
) {
    val split: Boolean get() = rooms.size > 1
    val names: List<String> get() = groups.map { it.teacher }.filter { it.isNotBlank() }
}

data class Day(
    val header: String,
    val weekend: Boolean,
    val tomorrow: Boolean,
    val message: String,
    val lessons: List<Lesson>,
    val lines: List<String>
)

object Parser {

    private val SHIFT = Regex("сме", RegexOption.IGNORE_CASE)
    private val OTHER = Regex("8\\s*б", RegexOption.IGNORE_CASE)
    private val CLASS_TOKEN = Regex("^\\s*\\d{1,2}\\s*[а-яё]\\s*$", RegexOption.IGNORE_CASE)
    private val ROOM = Regex("\\d{3}")
    private val TIME = Regex("(\\d{1,2})[.:](\\d{2})")
    private val SPLIT_SUBJ = Regex("^(англ|информ|комп)", RegexOption.IGNORE_CASE)
    private val REMOTE = Regex("\\(\\s*[ДдDd]\\s*\\)|дистан", RegexOption.IGNORE_CASE)
    private val REMOTE_MARK = Regex("\\(\\s*[ДдDd]\\s*\\)", RegexOption.IGNORE_CASE)

    private fun boundary(t: String?): Boolean {
        val s = t ?: return false
        return SHIFT.containsMatchIn(s) || OTHER.containsMatchIn(s) || CLASS_TOKEN.matches(s)
    }

    private fun boundaryLesson(o: JSONObject): Boolean {
        return boundary(o.optString("subject")) || boundary(o.optString("text")) ||
            boundary(o.optString("number")) || boundary(o.optString("time"))
    }

    private fun cutLessons(arr: JSONArray): List<JSONObject> {
        val out = ArrayList<JSONObject>()
        var prev: Int? = null
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            if (boundaryLesson(o)) break
            val n = o.optString("number").trim().toIntOrNull()
            if (n != null) {
                if (n == 0) break
                val p = prev
                if (p != null && n < p) break
                prev = n
            }
            out.add(o)
        }
        return out
    }

    private fun cutLines(list: List<String>): List<String> {
        val out = ArrayList<String>()
        for (t in list) {
            if (boundary(t)) break
            out.add(t)
        }
        return out
    }

    private fun cleanTeacher(s: String?): String {
        var t = (s ?: "").replace(ROOM, " ").trim()
        t = t.replace(Regex("^[^А-Яа-яЁё]+"), "")
        return t.replace(Regex("\\s+"), " ").trim()
    }

    private fun surname(s: String?): String {
        val t = cleanTeacher(s)
        if (t.isEmpty()) return ""
        return t.split(" ")[0].replace(Regex("[^А-Яа-яЁё-]"), "")
    }

    private fun minutes(s: String?): Int {
        val m = TIME.find(s ?: "") ?: return -1
        return m.groupValues[1].toInt() * 60 + m.groupValues[2].toInt()
    }

    private fun range(s: String?): Pair<Int, Int> {
        val p = (s ?: "").split("-")
        if (p.size < 2) return Pair(-1, -1)
        return Pair(minutes(p[0]), minutes(p[1]))
    }

    private class Raw(val subject: String, val rooms: List<String>, val groups: List<Group>)

    private fun parseRaw(rawIn: String?): Raw {
        val raw = (rawIn ?: "").replace(Regex("\\s+"), " ").trim()
        if (raw.isEmpty()) return Raw("", emptyList(), emptyList())

        val first = ROOM.find(raw)
        var head = if (first != null) raw.substring(0, first.range.first).trim() else ""
        if (head.isEmpty()) {
            val words = raw.split(" ").filter { !ROOM.matches(it) }
            head = if (words.isNotEmpty()) words[0] else raw.split(" ")[0]
        }

        if (raw.contains("/")) {
            val rooms = ArrayList<String>()
            val groups = ArrayList<Group>()
            for (segIn in raw.split("/")) {
                val seg = segIn.trim()
                if (seg.isEmpty()) continue
                val m = ROOM.find(seg)
                if (m != null) {
                    val teacher = surname(seg.replace(m.value, " "))
                    if (!rooms.contains(m.value)) rooms.add(m.value)
                    groups.add(Group(m.value, teacher))
                } else if (groups.isNotEmpty()) {
                    val extra = surname(seg)
                    if (extra.isNotEmpty()) {
                        val last = groups.removeAt(groups.size - 1)
                        val joined = if (last.teacher.isEmpty()) extra else last.teacher + " / " + extra
                        groups.add(Group(last.room, joined))
                    }
                }
            }
            if (groups.isNotEmpty()) return Raw(head, rooms, groups)
        }

        val found = ROOM.findAll(raw).map { it.value }.distinct().toList()
        if (found.isNotEmpty()) {
            var t = raw
            for (r in found) t = t.replace(r, " ")
            t = cleanTeacher(t.replace(head, " "))
            return Raw(head, found, listOf(Group(found.joinToString(" / "), t)))
        }
        val parts = raw.split(" ")
        val rest = if (parts.size > 1) parts.subList(1, parts.size).joinToString(" ") else ""
        return Raw(parts[0], emptyList(), listOf(Group("", surname(rest))))
    }

    private fun overrides(text: String): List<Pair<String, List<String>>> {
        val out = ArrayList<Pair<String, List<String>>>()
        for (chunk in text.split(Regex("[,;\\n]+"))) {
            val p = chunk.split("=")
            if (p.size < 2) continue
            val key = p[0].trim().lowercase()
            val rooms = ROOM.findAll(p[1]).map { it.value }.toList()
            if (key.isNotEmpty() && rooms.size >= 2) out.add(Pair(key, rooms))
        }
        return out
    }

    private fun build(o: JSONObject, ovr: String): Lesson {
        val raw = o.optString("raw").ifBlank { o.optString("text") }
        val p = parseRaw(raw)
        var subject = p.subject.ifBlank { o.optString("subject") }
        val remote = REMOTE.containsMatchIn(subject) || REMOTE.containsMatchIn(raw)
        subject = REMOTE_MARK.replace(subject, "").replace(Regex("\\s+"), " ").trim()

        val rooms = p.rooms.toMutableList()
        var groups = p.groups.toMutableList()

        val fieldRoom = o.optString("room")
        if (rooms.size < 2 && fieldRoom.isNotBlank() && !rooms.contains(fieldRoom)) rooms.add(0, fieldRoom)
        if (rooms.isEmpty() && fieldRoom.isNotBlank()) rooms.add(fieldRoom)
        if (groups.isEmpty() && o.optString("teacher").isNotBlank()) {
            groups.add(Group(if (rooms.isNotEmpty()) rooms[0] else "", surname(o.optString("teacher"))))
        }

        if (!remote && rooms.size < 2 && SPLIT_SUBJ.containsMatchIn(subject)) {
            for ((key, r) in overrides(ovr)) {
                if (subject.lowercase().contains(key)) {
                    val src = if (groups.isNotEmpty()) groups[0].teacher else surname(o.optString("teacher"))
                    val names = src.split("/").map { cleanTeacher(it) }
                    rooms.clear()
                    rooms.addAll(r)
                    groups = ArrayList()
                    for (k in r.indices) {
                        groups.add(Group(r[k], if (k < names.size) names[k] else ""))
                    }
                    break
                }
            }
        }
        if (groups.size < 2 && rooms.size > 1) {
            val src = if (groups.isNotEmpty()) groups[0].teacher else ""
            val names = src.split("/").map { cleanTeacher(it) }
            groups = ArrayList()
            for (k in rooms.indices) {
                groups.add(Group(rooms[k], if (k < names.size) names[k] else ""))
            }
        }
        if (remote) {
            rooms.clear()
            if (groups.isEmpty()) groups.add(Group("", surname(o.optString("teacher"))))
        }
        if (subject.isBlank()) subject = "урок"

        val rg = range(o.optString("time"))
        return Lesson(
            n = o.optString("number").trim(),
            subject = subject,
            rooms = rooms.toList(),
            groups = groups.toList(),
            time = o.optString("time"),
            start = rg.first,
            end = rg.second,
            remote = remote
        )
    }

    private fun fromLessons(
        arr: JSONArray, header: String, we: Boolean, tm: Boolean,
        msg: String, myClass: String, ovr: String
    ): Day {
        val list = ArrayList<Lesson>()
        for (o in cutLessons(arr)) {
            val cls = o.optString("class")
            if (cls.isNotBlank() && cls.replace(Regex("\\s+"), " ") != myClass) continue
            list.add(build(o, ovr))
        }
        return Day(header, we, tm, msg, list, emptyList())
    }

    private fun flag(o: JSONObject, k: String): Boolean {
        val v = o.opt(k)
        return v == true || v?.toString() == "true"
    }

    fun parse(text: String, myClass: String, ovr: String): Day? {
        val t = text.trim()
        if (t.isEmpty()) return null
        try {
            if (t.startsWith("[")) {
                val arr = JSONArray(t)
                if (arr.length() > 0) {
                    val f = arr.optJSONObject(0)
                    if (f != null && f.has("name") && f.has("lessons")) {
                        for (i in 0 until arr.length()) {
                            val c = arr.optJSONObject(i) ?: continue
                            if (c.optString("name").replace(Regex("\\s+"), " ") == myClass) {
                                return fromLessons(
                                    c.optJSONArray("lessons") ?: JSONArray(),
                                    c.optString("date"), false, false, "", myClass, ovr
                                )
                            }
                        }
                        return Day("", false, false, "", emptyList(), emptyList())
                    }
                }
                val raw = ArrayList<String>()
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i)
                    raw.add(if (o != null) o.optString("text") else arr.optString(i))
                }
                val head = if (raw.isNotEmpty()) raw[0] else ""
                return Day(head, false, false, "", emptyList(), cutLines(raw.drop(1)))
            }

            val o = JSONObject(t)

            if (o.has("classes")) {
                val arr = o.optJSONArray("classes") ?: JSONArray()
                for (i in 0 until arr.length()) {
                    val c = arr.optJSONObject(i) ?: continue
                    if (c.optString("name").replace(Regex("\\s+"), " ") == myClass) {
                        return fromLessons(
                            c.optJSONArray("lessons") ?: JSONArray(), o.optString("date"),
                            flag(o, "is_weekend"), flag(o, "is_tomorrow"), o.optString("message"), myClass, ovr
                        )
                    }
                }
            }
            if (o.has("rows")) {
                val arr = o.optJSONArray("rows") ?: JSONArray()
                val raw = ArrayList<String>()
                for (i in 0 until arr.length()) {
                    val r = arr.optJSONObject(i)
                    raw.add(if (r != null) r.optString("text") else arr.optString(i))
                }
                val head = if (raw.isNotEmpty()) raw[0] else ""
                return Day(
                    head, flag(o, "is_weekend"), flag(o, "is_tomorrow"),
                    o.optString("message"), emptyList(), cutLines(raw.drop(1))
                )
            }
            if (o.has("lessons")) {
                return fromLessons(
                    o.optJSONArray("lessons") ?: JSONArray(), o.optString("date"),
                    flag(o, "is_weekend"), flag(o, "is_tomorrow"), o.optString("message"), myClass, ovr
                )
            }
            if (o.has("lesson_1_subject")) {
                val arr = JSONArray()
                var i = 1
                while (o.has("lesson_" + i + "_subject")) {
                    val l = JSONObject()
                    l.put("number", o.optString("lesson_" + i + "_number"))
                    l.put("subject", o.optString("lesson_" + i + "_subject"))
                    l.put("room", o.optString("lesson_" + i + "_room"))
                    l.put("teacher", o.optString("lesson_" + i + "_teacher"))
                    l.put("raw", o.optString("lesson_" + i + "_raw"))
                    l.put("time", o.optString("lesson_" + i + "_time"))
                    arr.put(l)
                    i++
                }
                return fromLessons(
                    arr, o.optString("date"), flag(o, "is_weekend"),
                    flag(o, "is_tomorrow"), o.optString("message"), myClass, ovr
                )
            }
        } catch (e: Exception) {
            return null
        }
        return null
    }
}
