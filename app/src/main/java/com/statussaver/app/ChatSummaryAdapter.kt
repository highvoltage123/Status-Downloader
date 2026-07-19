package com.statussaver.app

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.statussaver.app.databinding.ItemChatSummaryBinding
import java.text.DateFormat
import java.util.Date

class ChatSummaryAdapter(
    private val onClick: (ChatSummary) -> Unit
) : RecyclerView.Adapter<ChatSummaryAdapter.ViewHolder>() {

    private var items: List<ChatSummary> = emptyList()

    fun submitList(newItems: List<ChatSummary>) {
        items = newItems
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemChatSummaryBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(items[position], onClick)
    }

    override fun getItemCount() = items.size

    class ViewHolder(private val binding: ItemChatSummaryBinding) : RecyclerView.ViewHolder(binding.root) {
        fun bind(item: ChatSummary, onClick: (ChatSummary) -> Unit) {
            binding.chatNameText.text = item.chatName
            binding.previewText.text = item.lastMessageText
            binding.countText.text = binding.root.context.getString(R.string.message_count, item.messageCount)
            binding.timeText.text = DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT)
                .format(Date(item.lastMessageTimestamp))
            binding.root.setOnClickListener { onClick(item) }
        }
    }
}
