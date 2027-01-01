package com.ff.easydrag

import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.widget.*

object UiKit {
    val bg = 0xff100c19.toInt()
    val surface = 0xff211a30.toInt()
    val accent = 0xffbd96ff.toInt()
    val muted = 0xffc0b8d0.toInt()
    fun dp(c: Context, n: Int) = (n * c.resources.displayMetrics.density + .5f).toInt()
    fun shape(c: Context, color: Int, radius: Int = 18) = GradientDrawable().apply {
        setColor(color); cornerRadius = dp(c, radius).toFloat(); setStroke(dp(c, 1), 0xff413451.toInt())
    }
    fun label(c: Context, s: String, size: Float, color: Int = Color.WHITE, bold: Boolean = false) = TextView(c).apply {
        text = s; textSize = size; setTextColor(color)
        if (bold) typeface = Typeface.DEFAULT_BOLD
    }
    fun column(c: Context, color: Int = bg) = LinearLayout(c).apply {
        orientation = LinearLayout.VERTICAL; setBackgroundColor(color)
    }
    fun pad(c: Context, v: android.view.View, n: Int) { val p = dp(c,n); v.setPadding(p,p,p,p) }
    fun space(c: Context, parent: LinearLayout, n: Int) { parent.addView(android.view.View(c), -1, dp(c,n)) }
    fun card(c: Context) = column(c, surface).apply { background = shape(c, surface); pad(c,this,16) }
    fun action(c: Context, title: String, primary: Boolean = true, click: () -> Unit) = Button(c).apply {
        text = title; isAllCaps = false; textSize = 15f; setTextColor(if (primary) bg else Color.WHITE)
        backgroundTintList = null; background = shape(c, if (primary) accent else 0xff353347.toInt(), 14)
        minHeight = dp(c,48); elevation = dp(c, 2).toFloat(); setOnClickListener { click() }
    }
}
