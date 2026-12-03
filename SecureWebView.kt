package id.sekolah.cat

import android.content.Context
import android.util.AttributeSet
import android.view.MotionEvent
import android.webkit.WebView

/** WebView that rejects touch events obscured by another window. */
class SecureWebView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = android.R.attr.webViewStyle
) : WebView(context, attrs, defStyleAttr) {

    var onObscuredTouch: (() -> Unit)? = null

    init {
        filterTouchesWhenObscured = true
    }

    override fun onFilterTouchEventForSecurity(event: MotionEvent): Boolean {
        val obscuredFlags = MotionEvent.FLAG_WINDOW_IS_OBSCURED or
            MotionEvent.FLAG_WINDOW_IS_PARTIALLY_OBSCURED
        if ((event.flags and obscuredFlags) != 0) {
            onObscuredTouch?.invoke()
            return false
        }
        return super.onFilterTouchEventForSecurity(event)
    }
}
