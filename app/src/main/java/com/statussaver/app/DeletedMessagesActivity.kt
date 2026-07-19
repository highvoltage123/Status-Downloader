package com.statussaver.app

import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.view.View
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.NotificationManagerCompat
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.statussaver.app.databinding.ActivityDeletedMessagesBinding
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class DeletedMessagesActivity : AppCompatActivity() {

    private lateinit var binding: ActivityDeletedMessagesBinding
    private lateinit var dbHelper: MessageLogDbHelper
    private lateinit var adapter: ChatSummaryAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityDeletedMessagesBinding.inflate(layoutInflater)
        setContentView(binding.root)

        dbHelper = MessageLogDbHelper(this)
        adapter = ChatSummaryAdapter { chat -> openChat(chat) }
        binding.messageRecyclerView.layoutManager = LinearLayoutManager(this)
        binding.messageRecyclerView.adapter = adapter

        binding.enableAccessButton.setOnClickListener {
            startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
        }

        binding.clearLogButton.setOnClickListener { confirmClearLog() }
    }

    override fun onResume() {
        super.onResume()
        val hasAccess = NotificationManagerCompat.getEnabledListenerPackages(this).contains(packageName)
        binding.permissionBanner.visibility = if (hasAccess) View.GONE else View.VISIBLE
        loadChats()
    }

    private fun loadChats() {
        lifecycleScope.launch {
            val chats = withContext(Dispatchers.IO) { dbHelper.getChatSummaries() }
            adapter.submitList(chats)
            binding.messageRecyclerView.visibility = if (chats.isEmpty()) View.GONE else View.VISIBLE
            binding.messageEmptyText.visibility = if (chats.isEmpty()) View.VISIBLE else View.GONE
            binding.clearLogButton.visibility = if (chats.isEmpty()) View.GONE else View.VISIBLE
        }
    }

    private fun openChat(chat: ChatSummary) {
        val intent = Intent(this, ChatMessagesActivity::class.java).apply {
            putExtra(ChatMessagesActivity.EXTRA_PACKAGE_NAME, chat.packageName)
            putExtra(ChatMessagesActivity.EXTRA_CHAT_NAME, chat.chatName)
        }
        startActivity(intent)
    }

    private fun confirmClearLog() {
        AlertDialog.Builder(this)
            .setTitle(R.string.clear_log)
            .setMessage(R.string.clear_log_confirm)
            .setPositiveButton(R.string.clear_log) { _, _ ->
                lifecycleScope.launch {
                    withContext(Dispatchers.IO) { dbHelper.clearAll() }
                    loadChats()
                }
            }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }
}
