package com.office.attendance

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.EditText
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.button.MaterialButton
import com.google.android.material.textfield.TextInputEditText
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth

class LoginActivity : AppCompatActivity() {

    private var auth: FirebaseAuth? = null
    private var isSignUpMode = false

    private lateinit var tvAuthModeTitle: TextView
    private lateinit var tvAuthModeSubtitle: TextView
    private lateinit var etEmail: TextInputEditText
    private lateinit var etPassword: TextInputEditText
    private lateinit var btnPrimaryAuth: MaterialButton
    private lateinit var tvToggleAuthMode: TextView
    private lateinit var tvForgotPassword: TextView
    private lateinit var progressAuth: ProgressBar

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_login)

        try {
            if (FirebaseApp.getApps(this).isNotEmpty()) {
                auth = FirebaseAuth.getInstance()
            }
        } catch (_: Exception) {
            auth = null
        }

        // If already signed in via Firebase, jump directly to MainActivity
        if (auth?.currentUser != null) {
            navigateToMain(auth?.currentUser?.email ?: "")
            return
        }

        initViews()
        setupListeners()
    }

    private fun initViews() {
        tvAuthModeTitle = findViewById(R.id.tvAuthModeTitle)
        tvAuthModeSubtitle = findViewById(R.id.tvAuthModeSubtitle)
        etEmail = findViewById(R.id.etEmail)
        etPassword = findViewById(R.id.etPassword)
        btnPrimaryAuth = findViewById(R.id.btnPrimaryAuth)
        tvToggleAuthMode = findViewById(R.id.tvToggleAuthMode)
        tvForgotPassword = findViewById(R.id.tvForgotPassword)
        progressAuth = findViewById(R.id.progressAuth)
    }

    private fun setupListeners() {
        tvToggleAuthMode.setOnClickListener {
            isSignUpMode = !isSignUpMode
            updateModeUI()
        }

        btnPrimaryAuth.setOnClickListener {
            val email = etEmail.text?.toString()?.trim() ?: ""
            val password = etPassword.text?.toString()?.trim() ?: ""

            if (email.isEmpty()) {
                etEmail.error = "ইমেইল ঠিকানা লিখুন"
                return@setOnClickListener
            }
            if (password.length < 6) {
                etPassword.error = "কমপক্ষে ৬ অক্ষরের পাসওয়ার্ড দিন"
                return@setOnClickListener
            }

            val firebaseAuth = auth
            if (firebaseAuth == null) {
                Toast.makeText(
                    this,
                    "Firebase কনফিগার করা নেই! app/ ফোল্ডারে google-services.json যুক্ত করুন।",
                    Toast.LENGTH_LONG
                ).show()
                return@setOnClickListener
            }

            setLoading(true)
            val task = if (isSignUpMode) {
                firebaseAuth.createUserWithEmailAndPassword(email, password)
            } else {
                firebaseAuth.signInWithEmailAndPassword(email, password)
            }

            task.addOnCompleteListener(this) { result ->
                setLoading(false)
                if (result.isSuccessful) {
                    val userEmail = firebaseAuth.currentUser?.email ?: email
                    Toast.makeText(
                        this,
                        if (isSignUpMode) "অ্যাকাউন্ট সফলভাবে তৈরি হয়েছে!" else "সফলভাবে লগইন হয়েছে!",
                        Toast.LENGTH_SHORT
                    ).show()
                    navigateToMain(userEmail)
                } else {
                    val msg = result.exception?.localizedMessage ?: "লগইন/সাইন-আপ ব্যর্থ হয়েছে"
                    Toast.makeText(this, "ত্রুটি: $msg", Toast.LENGTH_LONG).show()
                }
            }
        }

        tvForgotPassword.setOnClickListener {
            val firebaseAuth = auth
            if (firebaseAuth == null) {
                Toast.makeText(this, "আগে Firebase (google-services.json) সেটআপ করুন", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            val resetInput = EditText(this).apply {
                hint = "আপনার ইমেইল ঠিকানা লিখুন"
                setText(etEmail.text?.toString()?.trim() ?: "")
            }
            AlertDialog.Builder(this)
                .setTitle("পাসওয়ার্ড রিসেট")
                .setMessage("পাসওয়ার্ড রিসেট লিংক পাঠাতে আপনার ইমেইল লিখুন:")
                .setView(resetInput)
                .setPositiveButton("লিংক পাঠান") { _, _ ->
                    val targetEmail = resetInput.text.toString().trim()
                    if (targetEmail.isEmpty()) {
                        Toast.makeText(this, "ইমেইল ঠিকানা দিন", Toast.LENGTH_SHORT).show()
                        return@setPositiveButton
                    }
                    firebaseAuth.sendPasswordResetEmail(targetEmail)
                        .addOnCompleteListener { resetTask ->
                            if (resetTask.isSuccessful) {
                                Toast.makeText(this, "রিসেট লিংক $targetEmail ঠিকানায় পাঠানো হয়েছে", Toast.LENGTH_LONG).show()
                            } else {
                                Toast.makeText(this, "ত্রুটি: ${resetTask.exception?.localizedMessage}", Toast.LENGTH_LONG).show()
                            }
                        }
                }
                .setNegativeButton("বাতিল", null)
                .show()
        }
    }

    private fun updateModeUI() {
        if (isSignUpMode) {
            tvAuthModeTitle.text = "নতুন অ্যাকাউন্ট তৈরি করুন"
            tvAuthModeSubtitle.text = "ইমেইল ও পাসওয়ার্ড দিয়ে সাইন আপ করুন"
            btnPrimaryAuth.text = "সাইন আপ করুন"
            tvToggleAuthMode.text = "আগে থেকেই অ্যাকাউন্ট আছে? লগইন করুন"
        } else {
            tvAuthModeTitle.text = "ইমেইল দিয়ে লগইন করুন"
            tvAuthModeSubtitle.text = "আপনার রেজিস্টার্ড ইমেইল ও পাসওয়ার্ড দিন"
            btnPrimaryAuth.text = "লগইন করুন"
            tvToggleAuthMode.text = "নতুন অ্যাকাউন্ট তৈরি করতে চান? সাইন আপ করুন"
        }
    }

    private fun setLoading(loading: Boolean) {
        progressAuth.visibility = if (loading) View.VISIBLE else View.GONE
        btnPrimaryAuth.isEnabled = !loading
        tvToggleAuthMode.isEnabled = !loading
    }

    private fun navigateToMain(userEmail: String) {
        val intent = Intent(this, MainActivity::class.java).apply {
            putExtra(MainActivity.EXTRA_USER_EMAIL, userEmail)
        }
        startActivity(intent)
        finish()
    }
}
