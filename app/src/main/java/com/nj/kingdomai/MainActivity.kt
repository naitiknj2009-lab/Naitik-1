package com.nj.kingdomai

import android.app.Activity
import android.os.Bundle
import android.graphics.Color
import android.view.Gravity
import android.widget.LinearLayout
import android.widget.TextView

class MainActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(28, 48, 28, 28)
            setBackgroundColor(Color.rgb(12, 18, 32))
        }

        fun text(value: String, size: Float, color: Int, bold: Boolean = false) =
            TextView(this).apply {
                text = value
                textSize = size
                setTextColor(color)
                if (bold) setTypeface(typeface, android.graphics.Typeface.BOLD)
                gravity = Gravity.CENTER
                setPadding(8, 12, 8, 12)
            }

        root.addView(text("NJ KINGDOM AI", 28f, Color.WHITE, true))
        root.addView(text("Local game-learning research project", 14f, Color.LTGRAY))
        root.addView(text("VERSION 0.1.0", 12f, Color.rgb(80, 210, 160), true))
        root.addView(text(
            "Project foundation is installed.\n\n" +
            "Next modules:\n" +
            "• Screenshot observation\n" +
            "• Map and tower recognition\n" +
            "• Local training simulator\n" +
            "• Reinforcement-learning agent\n" +
            "• User-authorized game controls",
            16f, Color.WHITE
        ))
        root.addView(text(
            "Live-game automation and a trained model are not included in this first build.",
            12f, Color.LTGRAY
        ))
        setContentView(root)
    }
}
