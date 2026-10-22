
package com.example.sidequest

import android.os.Bundle
import android.widget.Button
import com.google.android.material.snackbar.Snackbar
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Display XML layout
        setContentView(R.layout.activity_main)

        // Get the button in the XML
        val exploreButton =
            findViewById<Button>(R.id.exploreButton)

        // Respond when the user presses the button

        exploreButton.setOnClickListener {
            Snackbar.make(
                it,
                "Your adventure begins!",
                Snackbar.LENGTH_SHORT
            ).show()
        }
    }
}
