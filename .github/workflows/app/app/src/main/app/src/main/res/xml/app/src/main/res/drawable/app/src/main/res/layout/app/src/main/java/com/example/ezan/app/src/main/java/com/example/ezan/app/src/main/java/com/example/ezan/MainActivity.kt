package com.example.ezan

import android.app.Activity
import android.os.Bundle
import android.widget.*

class MainActivity : Activity() {
    private lateinit var out: TextView

    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        val ll = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(48, 64, 48, 48) }
        val city = EditText(this).apply { hint = "Şehir (örn. Istanbul)"; setText(Repo.city(this@MainActivity)) }
        val country = EditText(this).apply { hint = "Ülke (örn. Turkey)"; setText(Repo.country(this@MainActivity)) }
        val btn = Button(this).apply { text = "Kaydet ve vakitleri güncelle" }
        out = TextView(this).apply { textSize = 20f; setPadding(0, 48, 0, 0) }
        ll.addView(city); ll.addView(country); ll.addView(btn); ll.addView(out)
        setContentView(ScrollView(this).apply { addView(ll) })

        btn.setOnClickListener {
            Repo.save(this, city.text.toString().trim(), country.text.toString().trim())
            out.text = "Yükleniyor..."
            Thread {
                val ok = Repo.fetch(this)
                runOnUiThread {
                    if (!ok) out.text = "İndirilemedi. İnternet ve şehir adını kontrol edin."
                    else { show(); PrayerWidget.refreshAll(this) }
                }
            }.start()
        }
        if (Repo.today(this) == null) btn.performClick() else show()
    }

    private fun show() {
        val t = Repo.today(this) ?: run { out.text = "Veri yok"; return }
        val n = Repo.next(this)
        out.text = Repo.names.indices.joinToString("\n") { i ->
            (if (n?.first == i) "▶ " else "    ") + "${Repo.names[i]}: ${t[i]}"
        }
    }
}
