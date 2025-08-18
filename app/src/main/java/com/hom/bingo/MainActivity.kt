package com.hom.bingo

import android.content.Intent
import android.os.Bundle
import android.view.Menu
import android.view.MenuItem
import android.view.View
import android.widget.EditText
import android.widget.ImageView
import android.widget.TextView
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.constraintlayout.widget.Group
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.recyclerview.widget.RecyclerView
import com.firebase.ui.auth.AuthUI
import com.firebase.ui.auth.AuthUI.IdpConfig.EmailBuilder
import com.firebase.ui.auth.AuthUI.IdpConfig.GoogleBuilder
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ValueEventListener
import com.hom.bingo.databinding.ActivityMainBinding
import java.util.Arrays

class MainActivity : AppCompatActivity(), FirebaseAuth.AuthStateListener, View.OnClickListener {
    private var member: Member? = null
    private val requestLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) {
        if (it.resultCode == RESULT_OK) {
        }
    }
    private var user: FirebaseUser? = null
    private lateinit var groupAvatars: Group
    private lateinit var recy: RecyclerView
    private lateinit var ivAvatar: ImageView
    private lateinit var tvNickname: TextView
    private lateinit var auth: FirebaseAuth
    private lateinit var binding: ActivityMainBinding

    val avatarIds = intArrayOf(
        R.drawable.avatar_0,
        R.drawable.avatar_1,
        R.drawable.avatar_2,
        R.drawable.avatar_3,
        R.drawable.avatar_4,
        R.drawable.avatar_5,
        R.drawable.avatar_6,
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }
        auth = FirebaseAuth.getInstance()
        findViews()
        binding.avatar0.setOnClickListener(this)
        binding.avatar1.setOnClickListener(this)
        binding.avatar2.setOnClickListener(this)
        binding.avatar3.setOnClickListener(this)
        binding.avatar4.setOnClickListener(this)
        binding.avatar5.setOnClickListener(this)
        binding.avatar6.setOnClickListener(this)
    }

    private fun findViews() {
        tvNickname = binding.tvNickname
        ivAvatar = binding.ivAvatar
        recy = binding.recyclerRoom
        groupAvatars = binding.groupAvatars
        groupAvatars.visibility = View.GONE
    }

    fun setNickname(view: View) {
        user?.also {
            showNickDialog(it.uid, tvNickname.text.toString())
        }
    }

    fun setAvatar(view: View) {
        groupAvatars.visibility =
            if (groupAvatars.visibility == View.GONE) View.VISIBLE else View.GONE
    }

    fun setFab(view: View) {}

    override fun onStart() {
        super.onStart()
        auth.addAuthStateListener(this)
    }

    override fun onStop() {
        super.onStop()
        auth.removeAuthStateListener(this)
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        val menuId = item.itemId
        when (menuId) {
            R.id.action_signout -> {
                auth.signOut()
                true
            }

            R.id.action_exit -> {
                finish()
                true
            }
        }
        return super.onOptionsItemSelected(item)
    }

    override fun onCreateOptionsMenu(menu: Menu?): Boolean {
        menuInflater.inflate(R.menu.menu_main, menu)
        return super.onCreateOptionsMenu(menu)
    }

    val nickListener = object : ValueEventListener {
        override fun onDataChange(snapshot: DataSnapshot) {
            member = snapshot.getValue(Member::class.java)
            user?.also {
                member?.nickname?.also {
                    tvNickname.setText(it)
                } ?: showNickDialog(it.uid, it.displayName)
                member?.avatarId?.also {
                    ivAvatar.setImageResource(avatarIds.get(it))
                }
            }
        }

        override fun onCancelled(error: DatabaseError) {
        }
    }

    private fun showNickDialog(uid: String, name: String?) {
        val nickText = EditText(this)
        nickText.setText(name)
        AlertDialog.Builder(this)
            .setTitle(" Nick Name ")
            .setMessage(" Enter Nick Name ")
            .setView(nickText)
            .setPositiveButton("OK") { _, _ ->
                FirebaseDatabase.getInstance().getReference("users")
                    .child(uid).child("nickname")
                    .setValue(nickText.text.toString())
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    override fun onAuthStateChanged(p0: FirebaseAuth) {
        user = p0.currentUser
        user?.also {
            FirebaseDatabase.getInstance().getReference("users")
                .child(it.uid).child("uid")
                .setValue(it.uid)
            FirebaseDatabase.getInstance().getReference("users")
                .child(it.uid).child("displayName")
                .setValue(it.displayName)
            FirebaseDatabase.getInstance().getReference("users")
                .child(it.uid).addValueEventListener(nickListener)
        } ?: signUp()
    }

    private fun signUp() {
        val signIn = AuthUI.getInstance()
            .createSignInIntentBuilder()
            .setAvailableProviders(
                Arrays.asList(
                    EmailBuilder().build(),
                    GoogleBuilder().build(),
                )
            )
            .setIsSmartLockEnabled(false)
            .build()
        requestLauncher.launch(signIn)
    }

    override fun onClick(v: View?) {
        val clkId = v?.id
        val selectId = when (clkId) {
            R.id.avatar_0 -> 0
            R.id.avatar_1 -> 1
            R.id.avatar_2 -> 2
            R.id.avatar_3 -> 3
            R.id.avatar_4 -> 4
            R.id.avatar_5 -> 5
            R.id.avatar_6 -> 6
            else -> 0
        }
        groupAvatars.visibility = View.GONE
        user?.also {
            FirebaseDatabase.getInstance().getReference("users")
                .child(it.uid).child("avatarId")
                .setValue(selectId)
        }
    }

}





