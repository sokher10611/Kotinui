package com.sokher.mychat

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.auth.api.signin.GoogleSignInOptions
import com.google.android.gms.common.api.ApiException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.firestore.FirebaseFirestore
import com.zegocloud.uikit.prebuilt.call.ZegoUIKitPrebuiltCallService
import com.zegocloud.uikit.prebuilt.call.invite.ZegoUIKitPrebuiltCallInvitationConfig

class LoginActivity : AppCompatActivity() {

    private val auth = FirebaseAuth.getInstance()
    private val db = FirebaseFirestore.getInstance()

    // পরে ZEGOCLOUD Console থেকে পাওয়া আসল মান বসিয়ে নিবি
    private val zegoAppId: Long = 123456789L
    private val zegoAppSign: String = "PASTE_YOUR_APP_SIGN"

    private val signInLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val task = GoogleSignIn.getSignedInAccountFromIntent(result.data)
        try {
            val account = task.getResult(ApiException::class.java)
            val cred = GoogleAuthProvider.getCredential(account.idToken, null)
            auth.signInWithCredential(cred).addOnSuccessListener {
                onLoggedIn()
            }
        } catch (e: Exception) {
            Toast.makeText(this, "Login failed: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (auth.currentUser != null) {
            onLoggedIn()
            return
        }
        val loginBtn = Button(this).apply { text = "Continue with Google" }
        setContentView(loginBtn)

        val gso = GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
            .requestIdToken(getString(R.string.default_web_client_id))
            .requestEmail()
            .build()
        val client = GoogleSignIn.getClient(this, gso)

        loginBtn.setOnClickListener {
            signInLauncher.launch(client.signInIntent)
        }
    }

    private fun onLoggedIn() {
        val user = auth.currentUser ?: return
        val name = user.displayName ?: "User"
        db.collection("users").document(user.uid).set(
            mapOf("uid" to user.uid, "name" to name, "email" to (user.email ?: ""))
        )
        val callConfig = ZegoUIKitPrebuiltCallInvitationConfig()
        ZegoUIKitPrebuiltCallService.init(application, zegoAppId, zegoAppSign, user.uid, name, callConfig)

        startActivity(Intent(this, ChatActivity::class.java))
        finish()
    }
}
