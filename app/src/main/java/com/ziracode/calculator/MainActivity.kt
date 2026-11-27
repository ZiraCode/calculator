package com.ziracode.calculator

import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.ziracode.calculator.databinding.ActivityMainBinding

/**
 * Skeleton of the main screen: it compiles and shows the visual language of
 * the template (grouped cards with 20/4 dp corners, 40 dp icon boxes, stroke
 * icons, big title). Replace the cards with the real screen.
 *
 * Patterns for everything else (camera, permissions, lists, settings, tests):
 * E:\Proyectos\android\plantilla\RECETAS.md, with real code in the QR Reader
 * project (E:\Proyectos\android\lector).
 */
class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.exampleCard.setOnClickListener { showToast() }
        binding.anotherCard.setOnClickListener { showToast() }
    }

    private fun showToast() {
        Toast.makeText(this, R.string.example_toast, Toast.LENGTH_SHORT).show()
    }
}
