package com.example.bb

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.example.bb.databinding.ActivityAuthorBinding

class AuthorActivity : AppCompatActivity() {

    private var _binding: ActivityAuthorBinding? = null
    private val binding get() = _binding!!

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        _binding = ActivityAuthorBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.tvAuthorText.text = getString(
            R.string.author_text,
            getString(R.string.author_project_topic),
            getString(R.string.author_student_name),
            getString(R.string.author_group),
            getString(R.string.author_supervisor)
        )

        binding.btnAuthorBack.setOnClickListener { finish() }
    }

    override fun onDestroy() {
        super.onDestroy()
        _binding = null
    }
}
