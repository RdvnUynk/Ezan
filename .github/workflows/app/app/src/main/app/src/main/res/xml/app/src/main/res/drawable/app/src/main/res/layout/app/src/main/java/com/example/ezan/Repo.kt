package com.example.ezan

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.*

object Repo {
    val keys = listOf("Fajr", "Sunrise", "Dhuhr", "Asr", "Maghrib", "Isha")
    val names = listOf("İmsak", "Güneş", "Öğle", "İkindi", "Akşam", "Yatsı")
    private val df = SimpleDateFormat("yyyy-MM-dd", Locale.US)

    private fun prefs(c: Context) = c.getSharedPreferences("ezan", Context.MODE_PRIVATE)
    fun city(c: Context) = prefs(c).getString("city", "Istanbul")!!
    fun country(c: Context) = prefs(c).getString("country", "Turkey")!!
    fun save(c: Context, city: String, country: String) {
        prefs(c).edit().putString("city", city).putString("country", country).remove("data").apply()
    }

    fun data(c: Context): JSONObject = JSONObject(prefs(c).getString("data", "{}")!!)

    // Bu ay ve gelecek ayın vakitlerini indirir (Diyanet yöntemi: method=13)
    fun fetch(c: Context): Boolean {
        return try {
            val out = JSONObject()
            val cal = Calendar.getInstance()
            for (i in 0..1) {
                val url = "https://api.aladhan.com/v1/calendarByCity/${cal.get(Calendar.YEAR)}/" +
                    "${cal.get(Calendar.MONTH) + 1}?city=${URLEncoder.encode(city(c), "UTF-8")}" +
                    "&country=${URLEncoder.encode(country(c), "UTF-8")}&method=13"
                val con = URL(url).openConnection() as HttpURLConnection
                con.connectTimeout = 15000; con.readTimeout = 15000
                val body = con.inputStream.bufferedReader().readText()
                val arr = JSONObject(body).getJSONArray("data")
                for (j in 0 until arr.length()) {
                    val o = arr.getJSONObject(j)
                    val d = o.getJSONObject("date").getJSONObject("gregorian").getString("date").split("-")
                    val t = o.getJSONObject("timings")
                    val list = JSONArray()
                    keys.forEach { list.put(t.getString(it).substring(0, 5)) }
                    out.put("${d[2]}-${d[1]}-${d[0]}", list)
                }
                cal.add(Calendar.MONTH, 1)
            }
            prefs(c).edit().putString("data", out.toString()).apply()
            true
        } catch (e: Exception) { false }
    }

    fun today(c: Context): List<String>? {
        val a = data(c).optJSONArray(df.format(Date())) ?: return null
        return (0 until a.length()).map { a.getString(it) }
    }

    // Sıradaki vakit: (indeks, zaman)
    fun next(c: Context): Pair<Int, Calendar>? {
        val d = data(c)
        val now = Calendar.getInstance()
        for (off in 0..1) {
            val day = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, off) }
            val a = d.optJSONArray(df.format(day.time)) ?: continue
            for (i in 0 until a.length()) {
                val p = a.getString(i).split(":")
                val t = (day.clone() as Calendar).apply {
                    set(Calendar.HOUR_OF_DAY, p[0].toInt()); set(Calendar.MINUTE, p[1].toInt())
                    set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
                }
                if (t.after(now)) return Pair(i, t)
            }
        }
        return null
    }
}
