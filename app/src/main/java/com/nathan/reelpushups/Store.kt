package com.nathan.reelpushups

import android.content.Context
import java.time.LocalDate

object Store {
    private fun p(c: Context) = c.applicationContext.getSharedPreferences("s", 0)

    data class State(val reels: Int, val done: Int, val carry: Int) {
        val owed get() = reels + carry
        val left get() = maxOf(0, owed - done)
    }

    @Synchronized fun state(c: Context): State {
        roll(c); val p = p(c)
        return State(p.getInt("reels", 0), p.getInt("done", 0), p.getInt("carry", 0))
    }

    private fun roll(c: Context) {
        val p = p(c); val t = LocalDate.now().toString(); val d = p.getString("day", null)
        if (d == t) return
        val e = p.edit()
        if (d != null) {
            val r = p.getInt("reels", 0); val dn = p.getInt("done", 0); val cr = p.getInt("carry", 0)
            e.putInt("carry", maxOf(0, r + cr - dn))
            val h = (listOf("$d,${r + cr},$dn") + p.getString("hist", "")!!.split(";").filter { it.isNotBlank() }).take(7)
            e.putString("hist", h.joinToString(";"))
        }
        e.putString("day", t).putInt("reels", 0).putInt("done", 0).apply()
    }

    @Synchronized fun addReel(c: Context) { roll(c); val p = p(c); p.edit().putInt("reels", p.getInt("reels", 0) + 1).apply() }
    @Synchronized fun addDone(c: Context, n: Int) { roll(c); val p = p(c); p.edit().putInt("done", maxOf(0, p.getInt("done", 0) + n)).apply() }
    fun prefs(c: Context) = p(c)

    fun history(c: Context): List<Triple<String, Int, Int>> =
        p(c).getString("hist", "")!!.split(";").filter { it.isNotBlank() }.map {
            val x = it.split(","); Triple(x[0], x[1].toInt(), x[2].toInt())
        }
}
