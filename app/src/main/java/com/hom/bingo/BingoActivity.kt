package com.hom.bingo

import android.os.Bundle
import android.util.Log
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.google.firebase.database.FirebaseDatabase
import com.hom.bingo.databinding.ActivityBingoBinding

class BingoActivity : AppCompatActivity() {
    private var NUMBER_COUNT: Int = 25
    private val TAG: String? = BingoActivity::class.java.simpleName
    private var isCreator: Boolean = false
    private var roomId: String = ""
    private lateinit var binding: ActivityBingoBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        binding = ActivityBingoBinding.inflate(layoutInflater)
        setContentView(binding.root)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        roomId = intent.getStringExtra("ROOM_ID").toString()
        isCreator = intent.getBooleanExtra("IS_CREATOR", false)
        Log.d(TAG, "onCreate: bingo-intent- ${roomId} , ${isCreator}")

        for (i in 0 until NUMBER_COUNT) {
            val number = (i + 1).toString()
            FirebaseDatabase.getInstance().getReference("rooms")
                .child(roomId).child("numbers").child(number)
                .setValue(false)
        }

    }


}




