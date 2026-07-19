package com.statussaver.app

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.statussaver.app.databinding.ItemCapturedMessageBinding
import java.text.DateFormat
import java.util.Date

class CapturedMessageAdapter : RecyclerView.Adapter<CapturedMessageAdapter.ViewHolder>() {

    private var items: List<CapturedMessage> = emptyList()

    fun submitList(newItems: List<CapturedMessage>) {
        items = newItems
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemCapturedMessageBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(items[position])
    }

    override fun getItemCount() = items.size

    class ViewHolder(private val binding: ItemCapturedMessageBinding) : RecyclerView.ViewHolder(binding.root) {
        fun bind(item: CapturedMessage) {
            binding.messageText.text = item.messageText
            binding.timeText.text = DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT)
                .format(Date(item.messageTimestamp))
        }
    }
}
