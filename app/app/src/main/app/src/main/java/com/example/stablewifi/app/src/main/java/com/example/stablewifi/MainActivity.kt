package com.example.stablewifi

import android.Manifest
import android.content.Intent
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {

    private class Theme(
        val nom: String,
        val haut: String,
        val bas: String,
        val accent: String,
        val texte: String
    )

    private val themes = listOf(
        Theme("Gojo ∞", "#0B1026", "#1B3A6B", "#5CC8FF", "#FFFFFF"),
        Theme("Jujutsu Kaisen", "#0D0014", "#3A0F5C", "#9B30FF", "#F1E6FF"),
        Theme("Naruto 🍥", "#FF9A1F", "#E8590C", "#1B3A8A", "#FFFFFF"),
        Theme("Shadow ⚔", "#000000", "#14052E", "#7B2FFF", "#D9C2FF"),
        Theme("Suzume 🚪", "#1E3A5F", "#F4A6B8", "#E5383B", "#FFFFFF")
    )

    private var index = 0
    private val handler = Handler(Looper.getMainLooper())

    private lateinit var layout: LinearLayout
    private lateinit var titre: TextView
    private lateinit var info: TextView
    private lateinit var start: Button
    private lateinit var stop: Button

    private val refresh = object : Runnable {
        override fun run() {
            info.text = WifiService.status
            handler.postDelayed(this, 1000)
        }
    }

    private fun bouton(texte: String): Button = Button(this).apply {
        text = texte
        textSize = 18f
        isAllCaps = false
        layoutParams = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply { setMargins(0, 24, 0, 0) }
    }

    private fun appliquer() {
        val t = themes[index]
        layout.background = GradientDrawable(
            GradientDrawable.Orientation.TOP_BOTTOM,
            intArrayOf(Color.parseColor(t.haut), Color.parseColor(t.bas))
        )
        titre.text = t.nom
        titre.setTextColor(Color.parseColor(t.texte))
        info.setTextColor(Color.parseColor(t.texte))
        for (b in listOf(start, stop)) {
            b.background = GradientDrawable().apply {
                cornerRadius = 100f
                setColor(Color.parseColor(t.accent))
            }
            b.setTextColor(Color.WHITE)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (Build.VERSION.SDK_INT >= 33) {
            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 1)
        }

        layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(64, 64, 64, 64)
        }

        titre = TextView(this).apply {
            textSize = 30f
            gravity = Gravity.CENTER
            setPadding(0, 0, 0, 48)
            setOnClickListener {
                index = (index + 1) % themes.size
                appliquer()
            }
        }

        info = TextView(this).apply {
            textSize = 24f
            gravity = Gravity.CENTER
            text = WifiService.status
            setPadding(0, 0, 0, 48)
        }

        start = bouton("Démarrer").apply {
            setOnClickListener {
                startForegroundService(Intent(this@MainActivity, WifiService::class.java))
            }
        }

        stop = bouton("Arrêter").apply {
            setOnClickListener {
                stopService(Intent(this@MainActivity, WifiService::class.java))
            }
        }

        layout.addView(titre)
        layout.addView(info)
        layout.addView(start)
        layout.addView(stop)
        setContentView(layout)

        index = themes.indices.random()
        appliquer()
    }

    override fun onResume() {
        super.onResume()
        handler.post(refresh)
    }

    override fun onPause() {
        super.onPause()
        handler.removeCallbacks(refresh)
    }
}
