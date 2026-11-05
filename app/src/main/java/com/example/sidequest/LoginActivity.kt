package com.example.sidequest

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity

/** Hosts the XML login design. Authentication will be added in a later stage. */
class LoginActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_login)
    }
}
