package dev.nonit0.orilla.widget

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.os.Build
import android.widget.RemoteViews
import androidx.annotation.ChecksSdkIntAtLeast
import androidx.annotation.RequiresApi
import androidx.compose.remote.core.RcPlatformServices
import androidx.compose.remote.core.RcProfiles
import androidx.compose.remote.core.RemoteContext
import androidx.compose.remote.core.operations.BitmapFontData
import androidx.compose.remote.core.operations.TextFromFloat
import androidx.compose.remote.core.operations.utilities.AnimatedFloatExpression as Op
import androidx.compose.remote.creation.RemoteComposeWriter
import dev.nonit0.orilla.ui.Painter
import java.io.ByteArrayOutputStream
import java.lang.Math.round

/**
 * The widget's clock in the pixel font. Widgets cannot load fonts, but they can send drawing instructions: these carry a
 * picture of each digit and Android itself puts in the time, so it changes every minute without waking the app.
 */
@SuppressLint("RestrictedApi")     // the library is still in alpha
object PixelClock {
    /** Android 15 already has the instructions, but they are only tested from 17 on; before that the widget uses a TextClock. */
    @ChecksSdkIntAtLeast(api = 37)
    val works = Build.VERSION.SDK_INT >= 37

    /** Rows of pixels above the baseline: the height of a digit. */
    const val ASCENT = 10

    /** Below the digits there is only room for their shadow. */
    private const val HEIGHT = 11

    /** Enough for the widest time. */
    private const val WIDTH = 40

    /** Side of a pixel of the font, as a fraction of the text size. */
    private const val PIXEL = 75 / 1400f

    /** [pixel] is the side of each pixel of the digits, on the screen. */
    @RequiresApi(37)
    fun views(c: Context, pixel: Int, color: Int, shadow: Int, in24: Boolean): RemoteViews {
        val height = pixel * HEIGHT
        val w = RemoteComposeWriter(pixel * WIDTH, height, "", 6, RcProfiles.PROFILE_BASELINE, Bitmaps)
        val p = Paint()
        p.isAntiAlias = false
        p.typeface = Painter.font(c)
        p.textSize = pixel / PIXEL
        val font = w.addBitmapFont(Array(11) {
            val char = "0123456789:"[it].toString()
            val b = Bitmap.createBitmap(round(p.measureText(char)), height, Bitmap.Config.ARGB_8888)
            val cv = Canvas(b)
            val y = (pixel * ASCENT).toFloat()
            p.color = shadow
            cv.drawText(char, pixel * .6f, y + pixel * .6f, p)
            p.color = color
            cv.drawText(char, 0f, y, p)
            BitmapFontData.Glyph(char, w.addBitmap(b), 0, 0, 0, 0, b.width.toShort(), b.height.toShort())
        })
        val hour =
            if (in24) RemoteContext.FLOAT_TIME_IN_HR
            else w.floatExpression(RemoteContext.FLOAT_TIME_IN_HR, 11f, Op.ADD, 12f, Op.MOD, 1f, Op.ADD)
        // Android counts the minutes from midnight
        val minute = w.floatExpression(RemoteContext.FLOAT_TIME_IN_MIN, 60f, Op.MOD)
        val hours = w.textMerge(w.createTextFromFloat(hour, 2, 0, TextFromFloat.PAD_PRE_NONE), w.addText(":"))
        val text = w.textMerge(hours, w.createTextFromFloat(minute, 2, 0, TextFromFloat.PAD_PRE_ZERO))
        w.drawBitmapFontTextRun(text, font, 0, -1, 0f, 0f, 0f)
        return RemoteViews(RemoteViews.DrawInstructions.Builder(listOf(w.encodeToByteArray())).build())
    }

    /** How the library reads Android's bitmaps. */
    private object Bitmaps : RcPlatformServices {
        override fun imageToByteArray(image: Any): ByteArray =
            ByteArrayOutputStream().also { (image as Bitmap).compress(Bitmap.CompressFormat.PNG, 100, it) }.toByteArray()

        override fun getImageWidth(image: Any) = (image as Bitmap).width
        override fun getImageHeight(image: Any) = (image as Bitmap).height
        override fun isAlpha8Image(image: Any) = false
        override fun pathToFloatArray(path: Any): FloatArray? = null
        override fun parsePath(path: String): Any = throw UnsupportedOperationException()
        override fun log(category: RcPlatformServices.LogCategory, message: String) {}
    }
}
