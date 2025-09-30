package ru.relabs.kurjer.presentation.base.compose.common

import android.graphics.Typeface
import android.view.GestureDetector
import android.view.Gravity
import android.view.MotionEvent
import android.widget.TextView
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.text.HtmlCompat

@Composable
fun HtmlText(
    html: String,
    textSize: Float,
    modifier: Modifier = Modifier,
    gravity: Int = Gravity.START,
    typeface: Typeface? = null,
    textColor: Int? = null,
    supportTextSelectable: Boolean,
    onExpand: (() -> Unit)?,
) {
    var textIsSelectable by remember { mutableStateOf(false) }

    AndroidView(
        factory = { context -> TextView(context) },
        update = { textView ->
            textView.text = HtmlCompat.fromHtml(html, HtmlCompat.FROM_HTML_MODE_COMPACT)
            textView.textSize = textSize
            textView.setTextIsSelectable(supportTextSelectable)
            textColor?.let { color -> textView.setTextColor(color) }
            textView.gravity = gravity
            typeface?.let { tf -> textView.typeface = tf }

            val gestureDetector = GestureDetector(textView.context, object : GestureDetector.SimpleOnGestureListener() {
                override fun onSingleTapConfirmed(e: MotionEvent): Boolean {
                    onExpand?.invoke()
                    return true
                }

                override fun onDoubleTap(e: MotionEvent): Boolean {
                    if (supportTextSelectable) {
                        textIsSelectable = !textIsSelectable
                    }
                    return true
                }
            })

            textView.setOnTouchListener { v, event ->
                gestureDetector.onTouchEvent(event)
                supportTextSelectable && textIsSelectable
            }
        },
        modifier = modifier
    )
}