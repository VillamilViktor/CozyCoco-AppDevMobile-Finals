package com.example.cozycoco

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.firestore

/** Profile: shows account info, opens Settings, and logs out (activity_profile) */
class ProfileActivity : BaseActivity() {

    private val auth = Firebase.auth
    private val db = Firebase.firestore

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (!requireLogin()) return
        setContentView(R.layout.activity_profile)

        val user = auth.currentUser ?: return
        val tvUsername = findViewById<TextView>(R.id.tvUsername)
        val tvEmail = findViewById<TextView>(R.id.tvEmail)
        val tvBirthday = findViewById<TextView>(R.id.tvBirthday)
        val tvAge = findViewById<TextView>(R.id.tvAge)

        tvEmail.text = "Email: ${user.email}"

        // Load the profile saved during registration
        db.collection("users").document(user.uid).get()
            .addOnSuccessListener { doc ->
                if (doc.exists()) {
                    tvUsername.text = doc.getString("username") ?: ""
                    tvBirthday.text = "Birthday: ${doc.getString("birthday") ?: ""}"
                    tvAge.text = "Age: ${doc.getLong("age") ?: 0L}"
                } else {
                    Toast.makeText(this, "User profile not found", Toast.LENGTH_SHORT).show()
                }
            }
            .addOnFailureListener { e ->
                Toast.makeText(this, "Failed to retrieve profile: ${e.message}", Toast.LENGTH_LONG).show()
            }

        findViewById<Button>(R.id.btnSettings).setOnClickListener {
            startActivity(Intent(this, SettingsActivity::class.java))
        }

        findViewById<Button>(R.id.btnLogout).setOnClickListener {
            auth.signOut()
            Toast.makeText(this, "Logged out successfully!", Toast.LENGTH_SHORT).show()
            goToLogin()
        }

        setupBottomNav(R.id.nav_profile)
    }
}
