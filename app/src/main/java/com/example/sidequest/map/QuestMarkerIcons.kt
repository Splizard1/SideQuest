package com.example.sidequest.map

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Typeface
import androidx.appcompat.content.res.AppCompatResources
import androidx.core.content.ContextCompat
import com.example.sidequest.R
import com.google.android.gms.maps.model.BitmapDescriptor
import com.google.android.gms.maps.model.BitmapDescriptorFactory
import androidx.core.graphics.createBitmap

/** Google Maps needs bitmaps, so we render XML shield and category vectors onto a small canvas. */
class QuestMarkerIcons(private val context: Context) {
    private data class IconKey(val symbol: Int, val count: String?, val selected: Boolean)
    private val cache = mutableMapOf<IconKey, BitmapDescriptor>()

    fun icon(category: String, count: Int, selected: Boolean): BitmapDescriptor {
        // Shared venues use a number.
        val countLabel = if (count > 1) if (count > 99) "99+" else count.toString() else null
        val key = IconKey(if (countLabel == null) symbol(category) else 0, countLabel, selected)
        return cache.getOrPut(key) { draw(key) }
    }

    private fun symbol(category: String) = when (category) {
        "Music" -> R.drawable.ic_music
        "Sports" -> R.drawable.ic_sports
        "Arts & Theatre" -> R.drawable.ic_theatre
        "Film" -> R.drawable.ic_film
        else -> R.drawable.ic_compass
    }

    private fun draw(key: IconKey): BitmapDescriptor {
        val density = context.resources.displayMetrics.density
        val width = ((if (key.selected) 54 else 46) * density).toInt().coerceAtLeast(1)
        val height = (width * 56f / 48f).toInt()
        val bitmap = createBitmap(width, height)
        val canvas = Canvas(bitmap)
        val background = AppCompatResources.getDrawable(context,
            if (key.selected) R.drawable.bg_quest_marker_selected else R.drawable.bg_quest_marker)!!
        background.setBounds(0, 0, width, height)
        background.draw(canvas)

        if (key.count != null) {
            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = ContextCompat.getColor(context, R.color.light_cream)
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                textAlign = Paint.Align.CENTER
                textSize = width * if (key.count.length > 2) 0.32f else 0.4f
            }
            val centreY = height * 0.43f
            canvas.drawText(key.count, width / 2f,
                centreY - (paint.ascent() + paint.descent()) / 2f, paint)
        } else {
            val symbol = AppCompatResources.getDrawable(context, key.symbol)!!.mutate()
            symbol.setTint(ContextCompat.getColor(context, R.color.light_cream))
            val size = width * 0.48f
            val left = (width - size) / 2f
            val top = height * 0.43f - size / 2f
            symbol.setBounds(left.toInt(), top.toInt(), (left + size).toInt(), (top + size).toInt())
            symbol.draw(canvas)
        }
        return BitmapDescriptorFactory.fromBitmap(bitmap)
    }
}
