package com.example.queueless

import android.content.Intent
import android.os.Bundle
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.button.MaterialButton

class LibraryActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_library)

        findViewById<TextView>(R.id.tvBack).setOnClickListener { finish() }

        findViewById<MaterialButton>(R.id.btnJoinQueue).setOnClickListener {
            Toast.makeText(this, "Joined Library Queue! (TODO)", Toast.LENGTH_SHORT).show()
        }

        // Bottom nav — full icon+text area is clickable
        findViewById<LinearLayout>(R.id.llNavHome).setOnClickListener {
            startActivity(Intent(this, HomeActivity::class.java))
            finish()
        }
        findViewById<LinearLayout>(R.id.llNavMyQueue).setOnClickListener {
            Toast.makeText(this, "My Queue clicked (TODO)", Toast.LENGTH_SHORT).show()
        }
        findViewById<LinearLayout>(R.id.llNavAlerts).setOnClickListener {
            Toast.makeText(this, "Alerts clicked (TODO)", Toast.LENGTH_SHORT).show()
        }
        findViewById<LinearLayout>(R.id.llNavProfile).setOnClickListener {
            startActivity(Intent(this, ProfileActivity::class.java))
        }
    }
}