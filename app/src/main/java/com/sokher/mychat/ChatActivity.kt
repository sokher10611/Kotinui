package com.sokher.mychat

import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.zegocloud.uikit.prebuilt.call.invite.widget.ZegoSendCallInvitationButton
import com.zegocloud.uikit.service.defines.ZegoUIKitUser

class ChatActivity : AppCompatActivity() {

    private val auth = FirebaseAuth.getInstance()
    private val db = FirebaseFirestore.getInstance()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val myUid = auth.currentUser?.uid ?: return
        val peerUid = intent.getStringExtra("PEER_UID") ?: "OTHER_USER_UID"
        val peerName = intent.getStringExtra("PEER_NAME") ?: "Friend"
        val chatId = listOf(myUid, peerUid).sorted().joinToString("_")

        val root = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val topBar = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }

        val voiceBtn = ZegoSendCallInvitationButton(this).apply {
            setIsVideoCall(false)
            resourceID = "zego_uikit_call"
            setInvitees(listOf(ZegoUIKitUser(peerUid, peerName)))
        }
        val videoBtn = ZegoSendCallInvitationButton(this).apply {
            setIsVideoCall(true)
            resourceID = "zego_uikit_call"
            setInvitees(listOf(ZegoUIKitUser(peerUid, peerName)))
        }
        topBar.addView(voiceBtn)
        topBar.addView(videoBtn)

        val messagesText = TextView(this)
        val scroll = ScrollView(this).apply { addView(messagesText) }
        val input = EditText(this).apply { hint = "Type a message..." }
        val sendBtn = Button(this).apply { text = "Send" }

        root.addView(topBar)
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        root.addView(input)
        root.addView(sendBtn)
        setContentView(root)

        db.collection("chats").document(chatId).collection("messages")
            .orderBy("time")
            .addSnapshotListener { snap, _ ->
                if (snap == null) return@addSnapshotListener
                messagesText.text = snap.documents.joinToString("\n") { d ->
                    "${d.getString("sender")}: ${d.getString("text")}"
                }
            }

        sendBtn.setOnClickListener {
            val msg = input.text.toString().trim()
            if (msg.isNotEmpty()) {
                db.collection("chats").document(chatId).collection("messages").add(
                    mapOf(
                        "sender" to (auth.currentUser?.displayName ?: "Me"),
                        "text" to msg,
                        "time" to FieldValue.serverTimestamp()
                    )
                )
                input.text.clear()
            }
        }
    }
}
