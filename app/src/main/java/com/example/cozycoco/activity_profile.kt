package com.example.cozycoco

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.firestore
import com.google.android.material.bottomnavigation.BottomNavigationView
class ActivityProfile : AppCompatActivity() {

    private val auth = Firebase.auth
    private val db = Firebase.firestore

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_home)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.home)) { v, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom)
            insets
        }

        val tvWelcome = findViewById<TextView>(R.id.tvWelcome)
//        val tvEmail = findViewById<TextView>(R.id.tvEmail)
//        val tvBirthday = findViewById<TextView>(R.id.tvBirthday)
//        val tvAge = findViewById<TextView>(R.id.tvAge)
        val btnLogout = findViewById<Button>(R.id.btnLogout)

        val user = auth.currentUser
        if (user == null) {
            goToLogin()
            return
        }

//        tvEmail.text = "Email: ${user.email}"

        // Load the profile saved during registration
        db.collection("users")
            .document(user.uid)
            .get()
            .addOnSuccessListener { doc ->
                if (doc.exists()) {
                    val username = doc.getString("username") ?: ""
                    val birthday = doc.getString("birthday") ?: ""
                    val age = doc.getLong("age") ?: 0L

                    tvWelcome.text = "Welcome to Cozy Coco, $username!"
//                    tvBirthday.text = "Birthday: $birthday"
//                    tvAge.text = "Age: $age"
                } else {
                    Toast.makeText(this, "User profile not found", Toast.LENGTH_SHORT).show()
                }
            }
            .addOnFailureListener { e ->
                Toast.makeText(
                    this,
                    "Failed to retrieve profile: ${e.message}",
                    Toast.LENGTH_LONG
                ).show()
            }

        btnLogout.setOnClickListener {
            auth.signOut()
            Toast.makeText(this, "Logged out successfully!", Toast.LENGTH_SHORT).show()
            goToLogin()
        }

        val bottomNavigation = findViewById<BottomNavigationView>(R.id.bottomNavigation)
        bottomNavigation.selectedItemId = R.id.nav_timer   // set BEFORE the listener

        bottomNavigation.setOnItemSelectedListener { item ->
            when (item.itemId) {
                R.id.nav_timer -> true  // already here
                R.id.nav_todo -> {
                    Toast.makeText(this, "To-do coming soon", Toast.LENGTH_SHORT).show()
                    // startActivity(Intent(this, TodoActivity::class.java))
                    false
                }
                R.id.nav_stats -> {
                    Toast.makeText(this, "Stats coming soon", Toast.LENGTH_SHORT).show()
                    false
                }
                R.id.nav_profile -> {
                    Toast.makeText(this, "Profile coming soon", Toast.LENGTH_SHORT).show()
                    false
                }
                else -> false
            }
        }

    }

    private fun goToLogin() {
        val intent = Intent(this, ActivityLogin::class.java)
        intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        startActivity(intent)
        finish()
    }
}