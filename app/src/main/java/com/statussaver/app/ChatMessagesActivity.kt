package com.statussaver.app

import android.os.Bundle
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.statussaver.app.databinding.ActivityChatMessagesBinding
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class ChatMessagesActivity : AppCompatActivity() {

    private lateinit var binding: ActivityChatMessagesBinding
    private lateinit var dbHelper: MessageLogDbHelper
    private lateinit var adapter: CapturedMessageAdapter
    private lateinit var sourcePackage: String
    private lateinit var chatName: String

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityChatMessagesBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val extraPackage = intent.getStringExtra(EXTRA_PACKAGE_NAME)
        val extraChatName = intent.getStringExtra(EXTRA_CHAT_NAME)
        if (extraPackage == null || extraChatName == null) {
            finish()
            return
        }
        sourcePackage = extraPackage
        chatName = extraChatName

        dbHelper = MessageLogDbHelper(this)
        binding.chatTitleText.text = chatName

        adapter = CapturedMessageAdapter()
        binding.chatMessageRecyclerView.layoutManager = LinearLayoutManager(this)
        binding.chatMessageRecyclerView.adapter = adapter

        binding.clearChatButton.setOnClickListener { confirmClearChat() }
    }

    override fun onResume() {
        super.onResume()
        loadMessages()
    }

    private fun loadMessages() {
        lifecycleScope.launch {
            val messages = withContext(Dispatchers.IO) { dbHelper.getMessagesForChat(sourcePackage, chatName) }
            if (messages.isEmpty()) {
                finish()
                return@launch
            }
            adapter.submitList(messages)
        }
    }

    private fun confirmClearChat() {
        AlertDialog.Builder(this)
            .setTitle(R.string.clear_chat)
            .setMessage(R.string.clear_chat_confirm)
            .setPositiveButton(R.string.clear_chat) { _, _ ->
                lifecycleScope.launch {
                    withContext(Dispatchers.IO) { dbHelper.clearChat(sourcePackage, chatName) }
                    finish()
                }
            }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }

    companion object {
        const val EXTRA_PACKAGE_NAME = "extra_package_name"
        const val EXTRA_CHAT_NAME = "extra_chat_name"
    }
}
