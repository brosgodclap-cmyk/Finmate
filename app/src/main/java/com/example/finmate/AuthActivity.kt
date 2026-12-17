
package com.example.finmate

import android.content.Intent
import android.os.Bundle
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.inputmethod.InputMethodManager
import android.content.Context
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import android.text.InputType
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.button.MaterialButton
import com.google.firebase.auth.FirebaseAuth

class AuthActivity : AppCompatActivity() {

    private lateinit var auth: FirebaseAuth
    private lateinit var emailInput: EditText
    private lateinit var passwordInput: EditText
    private lateinit var submitButton: MaterialButton
    private lateinit var switchButton: MaterialButton
    private lateinit var progressBar: ProgressBar
    private lateinit var titleText: TextView
    private lateinit var descriptionText: TextView

    private var isRegisterMode = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        auth = FirebaseAuth.getInstance()

        if (auth.currentUser != null) {
            openMainActivity()
            return
        }

        createAuthScreen()
    }

    private fun createAuthScreen() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(dp(24), dp(24), dp(24), dp(24))
        }

        val scrollView = ScrollView(this)
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
        }

        titleText = TextView(this).apply {
            text = "Chào mừng đến FinMate"
            textSize = 26f
            setTextColor(getColor(R.color.finmate_text))
            setTypeface(typeface, android.graphics.Typeface.BOLD)
            gravity = Gravity.CENTER
        }

        descriptionText = TextView(this).apply {
            text = "Đăng nhập để quản lý tài chính cá nhân"
            textSize = 14f
            setTextColor(getColor(R.color.finmate_muted))
            gravity = Gravity.CENTER
        }

        emailInput = EditText(this).apply {
            hint = "Địa chỉ email"
            inputType = InputType.TYPE_CLASS_TEXT or
                    InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS
            textSize = 16f
            setSingleLine(true)
        }

        passwordInput = EditText(this).apply {
            hint = "Mật khẩu"
            inputType = android.text.InputType.TYPE_CLASS_TEXT or
                    android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD
            textSize = 16f
            setSingleLine(true)
        }

        submitButton = MaterialButton(this).apply {
            text = "Đăng nhập"
            isAllCaps = false
        }

        switchButton = MaterialButton(
            this,
            null,
            com.google.android.material.R.attr.materialButtonOutlinedStyle
        ).apply {
            text = "Chưa có tài khoản? Đăng ký"
            isAllCaps = false
        }

        progressBar = ProgressBar(this).apply {
            visibility = View.GONE
        }

        content.addView(titleText, matchWidth())
        content.addView(descriptionText, matchWidth())
        addSpace(content, 32)

        content.addView(emailInput, matchWidth())
        addSpace(content, 12)

        content.addView(passwordInput, matchWidth())
        addSpace(content, 20)

        content.addView(submitButton, matchWidth())
        addSpace(content, 8)

        content.addView(switchButton, matchWidth())
        addSpace(content, 16)

        content.addView(progressBar)

        scrollView.addView(content)
        root.addView(
            scrollView,
            LinearLayout.LayoutParams(-1, -2)
        )

        setContentView(root)

        submitButton.setOnClickListener {
            hideKeyboard()
            submitAuthentication()
        }

        switchButton.setOnClickListener {
            isRegisterMode = !isRegisterMode
            updateMode()
        }
    }

    private fun updateMode() {
        if (isRegisterMode) {
            titleText.text = "Tạo tài khoản FinMate"
            descriptionText.text = "Đăng ký để bắt đầu quản lý tài chính"
            submitButton.text = "Đăng ký"
            switchButton.text = "Đã có tài khoản? Đăng nhập"
        } else {
            titleText.text = "Chào mừng đến FinMate"
            descriptionText.text = "Đăng nhập để quản lý tài chính cá nhân"
            submitButton.text = "Đăng nhập"
            switchButton.text = "Chưa có tài khoản? Đăng ký"
        }
    }

    private fun submitAuthentication() {
        val email = emailInput.text.toString().trim()
        val password = passwordInput.text.toString()

        if (email.isBlank() || password.isBlank()) {
            showMessage("Vui lòng nhập email và mật khẩu.")
            return
        }

        if (password.length < 6) {
            showMessage("Mật khẩu phải có ít nhất 6 ký tự.")
            return
        }

        setLoading(true)

        val task = if (isRegisterMode) {
            auth.createUserWithEmailAndPassword(email, password)
        } else {
            auth.signInWithEmailAndPassword(email, password)
        }

        task.addOnCompleteListener { result ->
            setLoading(false)

            if (result.isSuccessful) {
                showMessage(
                    if (isRegisterMode) {
                        "Đăng ký thành công!"
                    } else {
                        "Đăng nhập thành công!"
                    }
                )
                openMainActivity()
            } else {
                val message = when (result.exception) {
                    is com.google.firebase.auth.FirebaseAuthUserCollisionException ->
                        "Email này đã được đăng ký."
                    is com.google.firebase.auth.FirebaseAuthInvalidUserException ->
                        "Tài khoản không tồn tại hoặc đã bị vô hiệu hóa."
                    is com.google.firebase.auth.FirebaseAuthInvalidCredentialsException ->
                        "Email hoặc mật khẩu không chính xác."
                    else ->
                        result.exception?.localizedMessage
                            ?: "Đã xảy ra lỗi. Vui lòng thử lại."
                }
                showMessage(message)
            }
        }
    }

    private fun setLoading(loading: Boolean) {
        progressBar.visibility = if (loading) View.VISIBLE else View.GONE
        submitButton.isEnabled = !loading
        switchButton.isEnabled = !loading
        emailInput.isEnabled = !loading
        passwordInput.isEnabled = !loading
    }

    private fun openMainActivity() {
        startActivity(Intent(this, MainActivity::class.java))
        finish()
    }

    private fun showMessage(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_LONG).show()
    }

    private fun hideKeyboard() {
        val view = currentFocus ?: window.decorView

        val imm = getSystemService(
            INPUT_METHOD_SERVICE
        ) as android.view.inputmethod.InputMethodManager

        imm.hideSoftInputFromWindow(view.windowToken, 0)
    }

    private fun dp(value: Int): Int {
        return TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP,
            value.toFloat(),
            resources.displayMetrics
        ).toInt()
    }

    private fun matchWidth(): LinearLayout.LayoutParams {
        return LinearLayout.LayoutParams(-1, -2)
    }

    private fun addSpace(parent: LinearLayout, height: Int) {
        parent.addView(
            View(this),
            LinearLayout.LayoutParams(1, dp(height))
        )
    }
}
