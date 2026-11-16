package dev.taehwan.pixellte.bridge

import android.content.Context
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.text.Editable
import android.text.InputFilter
import android.text.InputType
import android.text.TextWatcher
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import dev.taehwan.pixellte.adb.AdbEndpoint

internal class PairingOverlayController(
    private val context: Context,
    private val onCodeSubmitted: (String) -> Unit,
    private val onCancelled: () -> Unit,
) {
    private val mainHandler = Handler(Looper.getMainLooper())
    private val windowManager = context.getSystemService(WindowManager::class.java)
    private var rootView: View? = null

    fun showOrUpdate(errorDetail: String? = null) {
        if (!Settings.canDrawOverlays(context) || windowManager == null) return
        mainHandler.post {
            dismissInternal()
            val view = buildView(errorDetail)
            val topOffset = dp(36)
            val params = WindowManager.LayoutParams(
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,
                PixelFormat.TRANSLUCENT,
            ).apply {
                gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
                y = topOffset
                softInputMode = WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_VISIBLE
            }
            runCatching {
                windowManager.addView(view, params)
                rootView = view
            }
        }
    }

    fun dismiss() {
        mainHandler.post { dismissInternal() }
    }

    private fun dismissInternal() {
        val current = rootView ?: return
        rootView = null
        runCatching { windowManager?.removeViewImmediate(current) }
    }

    private fun buildView(errorDetail: String?): View {
        val cardBg = GradientDrawable().apply {
            setColor(Color.parseColor("#EE1E2025"))
            cornerRadius = dp(20).toFloat()
            setStroke(dp(1), Color.parseColor("#44FFFFFF"))
        }
        val inputBg = GradientDrawable().apply {
            setColor(Color.parseColor("#FF2B2E36"))
            cornerRadius = dp(12).toFloat()
        }

        val container = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            background = cardBg
            setPadding(dp(16), dp(14), dp(16), dp(14))
        }

        val header = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val title = TextView(context).apply {
            text = errorDetail ?: "무선 디버깅 6자리 숫자 입력"
            setTextColor(if (errorDetail != null) Color.parseColor("#FFFFB4AB") else Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }
        val closeBtn = Button(context).apply {
            text = "닫기"
            setTextColor(Color.parseColor("#FFB8BDC7"))
            setBackgroundColor(Color.TRANSPARENT)
            setOnClickListener {
                dismissInternal()
                onCancelled()
            }
        }
        header.addView(title)
        header.addView(closeBtn)

        val inputRow = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, dp(8), 0, 0)
        }
        val editText = EditText(context).apply {
            hint = "숫자 6자리"
            setHintTextColor(Color.parseColor("#FF8C919C"))
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 20f)
            inputType = InputType.TYPE_CLASS_NUMBER
            imeOptions = EditorInfo.IME_ACTION_DONE
            filters = arrayOf(InputFilter.LengthFilter(6))
            background = inputBg
            setPadding(dp(14), dp(10), dp(14), dp(10))
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }
        val submitBtn = Button(context).apply {
            text = "연결"
            setOnClickListener {
                val code = editText.text?.toString()?.trim().orEmpty()
                if (AdbEndpoint.validPairCode(code)) {
                    dismissInternal()
                    onCodeSubmitted(code)
                }
            }
        }
        val submitMargin = (submitBtn.layoutParams as? LinearLayout.LayoutParams)
            ?: LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT)
        submitMargin.marginStart = dp(8)
        submitBtn.layoutParams = submitMargin

        editText.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) = Unit
            override fun afterTextChanged(s: Editable?) {
                val code = s?.toString()?.trim().orEmpty()
                if (AdbEndpoint.validPairCode(code)) {
                    dismissInternal()
                    onCodeSubmitted(code)
                }
            }
        })
        editText.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_DONE) {
                val code = editText.text?.toString()?.trim().orEmpty()
                if (AdbEndpoint.validPairCode(code)) {
                    dismissInternal()
                    onCodeSubmitted(code)
                    return@setOnEditorActionListener true
                }
            }
            false
        }
        editText.post {
            editText.requestFocus()
            context.getSystemService(InputMethodManager::class.java)
                ?.showSoftInput(editText, InputMethodManager.SHOW_IMPLICIT)
        }

        inputRow.addView(editText)
        inputRow.addView(submitBtn)
        container.addView(header)
        container.addView(inputRow)

        return LinearLayout(context).apply {
            setPadding(dp(16), 0, dp(16), 0)
            addView(
                container,
                LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                ),
            )
        }
    }

    private fun dp(value: Int): Int =
        TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP,
            value.toFloat(),
            context.resources.displayMetrics,
        ).toInt()
}
