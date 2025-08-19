package com.hom.bingo

import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.ViewGroup
import android.widget.TextView
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.firebase.ui.common.ChangeEventType
import com.firebase.ui.database.FirebaseRecyclerAdapter
import com.firebase.ui.database.FirebaseRecyclerOptions
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ValueEventListener
import com.hom.bingo.databinding.ActivityBingoBinding
import com.hom.bingo.databinding.SignleButtonBinding

class BingoActivity : AppCompatActivity() {
    var numberMap = mutableMapOf<Int, NumberButton>()
    var buttons = mutableListOf<NumberButton>()
    private lateinit var adapter: FirebaseRecyclerAdapter<Boolean, NumberHolder>
    private lateinit var tvInfo: TextView
    private lateinit var recy: RecyclerView
    private var NUMBER_COUNT: Int = 25
    private val TAG: String? = BingoActivity::class.java.simpleName
    private var isCreator: Boolean = false
    private var myTurn: Boolean = false
        set(value) {
            field = value
            tvInfo.setText(if (value) "請選號" else "等對手選號")
        }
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

        if (isCreator) {
            for (i in 0 until NUMBER_COUNT) {
                val number = (i + 1).toString()
                FirebaseDatabase.getInstance().getReference("rooms")
                    .child(roomId).child("numbers").child(number)
                    .setValue(false)
            }
            FirebaseDatabase.getInstance().getReference("rooms")
                .child(roomId).child("status")
                .setValue(Room.STATUS_CREATOR)
        } else {
            FirebaseDatabase.getInstance().getReference("rooms")
                .child(roomId).child("status")
                .setValue(Room.STATUS_JOINIER)
        }

        generRandomNumbers()
        findViews()
    }

    private fun generRandomNumbers() {
        var randomNumbers = mutableListOf<Int>()
        for (i in 0 until NUMBER_COUNT) {
            randomNumbers.add(i + 1)
        }
        randomNumbers.shuffle()

        for (i in 0 until NUMBER_COUNT) {
            val button = NumberButton(this)
            button.apply {
                number = randomNumbers.get(i)
                text = randomNumbers.get(i).toString()
                pos = i
            }.also {
                buttons.add(it)
                numberMap.put(it.number, it)
            }
        }
    }

    private fun findViews() {
        tvInfo = binding.tvInfo
        recy = binding.recyclerBingo
        recy.setHasFixedSize(true)
        recy.layoutManager = GridLayoutManager(this, 5)
        val query = FirebaseDatabase.getInstance().getReference("rooms")
            .child(roomId).child("numbers").orderByKey()
        val option = FirebaseRecyclerOptions.Builder<Boolean>()
            .setQuery(query, Boolean::class.java).build()
        adapter = object : FirebaseRecyclerAdapter<Boolean, NumberHolder>(option) {
            override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): NumberHolder {
                val v = SignleButtonBinding.inflate(
                    LayoutInflater.from(parent.context), parent, false
                )
                return NumberHolder(v)
            }

            override fun onBindViewHolder(holder: NumberHolder, position: Int, model: Boolean) {
                holder.ballView.setText(buttons.get(position).number.toString())
                holder.ballView.isEnabled = !buttons.get(position).picked
                holder.itemView.setOnClickListener {
                    if (myTurn) {
                        val number = buttons.get(position).number.toString()
                        FirebaseDatabase.getInstance().getReference("rooms")
                            .child(roomId).child("numbers").child(number)
                            .setValue(true)
                    }
                }
            }

            override fun onChildChanged(
                type: ChangeEventType, snapshot: DataSnapshot, newIndex: Int, oldIndex: Int
            ) {
                super.onChildChanged(type, snapshot, newIndex, oldIndex)
                if (type == ChangeEventType.CHANGED) {
                    val myKey: Int = snapshot.key?.toInt()!!
                    val myPos: Int = numberMap.get(myKey)?.pos!!.toInt()
                    val holder = recy.findViewHolderForAdapterPosition(myPos!!) as NumberHolder
                    holder.ballView.isEnabled = false
                    numberMap.get(myKey)?.picked = true
                    // 換人選號
                    if (myTurn) {
                        FirebaseDatabase.getInstance().getReference("rooms")
                            .child(roomId).child("status")
                            .setValue(if (isCreator) Room.STATUS_JOINTED_TURN else Room.STATUS_CREATED_TURN)
                    }
                    // 賓果計算
                    var nums = mutableListOf<Int>()
                    var sum = 0
                    var bingo = 0
                    for (i in 0 until NUMBER_COUNT) {
                        nums.add(if (buttons.get(i).picked) 1 else 0)
                    }
                    for (i in 0 until 5) {
                        sum = 0
                        for (j in 0 until 5) {
                            sum += nums[i * 5 + j]
                        }
                        bingo += if (sum == 5) 1 else 0
                        sum = 0
                        for (j in 0 until 5) {
                            sum += nums[j * 5 + i]
                        }
                        bingo += if (sum == 5) 1 else 0
                    }
                    //反斜線
                    sum = 0
                    for (i in 0..4) {
                        sum += nums[i * 6]
                    }
                    bingo += if (sum == 5) 1 else 0
                    //斜線
                    sum = 0
                    for (i in 0..4) {
                        sum += nums[20 - i * 4]
                    }
                    bingo += if (sum == 5) 1 else 0
                    if (bingo > 0) {
                        Log.d(TAG, "onChildChanged: bingo-calude- ${bingo}")
                        FirebaseDatabase.getInstance().getReference("rooms")
                            .child(roomId).child("status")
                            .setValue(if (isCreator) Room.STATUS_CREATED_BINGO else Room.STATUS_JOINTED_BINGO)
                        AlertDialog.Builder(this@BingoActivity)
                            .setTitle(" End Game ")
                            .setMessage(" You Win ")
                            .setIcon(R.drawable.yahoo)
                            .setPositiveButton("OK") { _, _ ->
                                endGame()
                            }
                            .show()
                    }
                }
            }

        }
        recy.adapter = adapter
    }

    private fun endGame() {
        FirebaseDatabase.getInstance().getReference("rooms")
            .child(roomId).child("status")
            .removeEventListener(statusListener)
        if (isCreator) {
            FirebaseDatabase.getInstance().getReference("rooms")
                .child(roomId).removeValue()
        }
        finish()
    }

    class NumberHolder(var view: SignleButtonBinding) : RecyclerView.ViewHolder(view.root) {
        val ballView = view.buttonView
    }

    override fun onStart() {
        super.onStart()
        adapter.startListening()
        FirebaseDatabase.getInstance().getReference("rooms")
            .child(roomId).child("status")
            .addValueEventListener(statusListener)
    }

    override fun onStop() {
        super.onStop()
        adapter.stopListening()
        adapter.notifyDataSetChanged()
    }

    val statusListener = object : ValueEventListener {
        override fun onDataChange(snapshot: DataSnapshot) {
            if (snapshot.getValue() != null) {
                val status = snapshot.getValue() as Long
                when (status.toInt()) {
                    Room.STATUS_INIT -> true
                    Room.STATUS_CREATOR -> {
                        tvInfo.setText("等對手")
                        true
                    }

                    Room.STATUS_JOINIER -> {
                        tvInfo.setText("對手已經加入")
                        FirebaseDatabase.getInstance().getReference("rooms")
                            .child(roomId).child("status")
                            .setValue(Room.STATUS_CREATED_TURN)
                        true
                    }

                    Room.STATUS_CREATED_TURN -> {
                        myTurn = isCreator
                        true
                    }

                    Room.STATUS_JOINTED_TURN -> {
                        myTurn = !isCreator
                        true
                    }

                    Room.STATUS_CREATED_BINGO -> {
                        if (!isCreator) {
                            AlertDialog.Builder(this@BingoActivity)
                                .setTitle(" End Game ")
                                .setMessage(" CREATED_BINGO : You Loss ")
                                .setIcon(R.drawable.crying)
                                .setPositiveButton("OK") { _, _ ->
                                    endGame()
                                }
                                .show()
                        }
                        true
                    }

                    Room.STATUS_JOINTED_BINGO -> {
                        if (isCreator) {
                            AlertDialog.Builder(this@BingoActivity)
                                .setTitle(" End Game ")
                                .setMessage(" JOINTED_BINGO : You Loss ")
                                .setIcon(R.drawable.crying)
                                .setPositiveButton("OK") { _, _ ->
                                    endGame()
                                }
                                .show()
                        }
                        true
                    }
                }
            }
        }

        override fun onCancelled(error: DatabaseError) {
        }
    }


}




