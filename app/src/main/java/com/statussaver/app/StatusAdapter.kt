package com.statussaver.app

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import coil.load
import com.statussaver.app.databinding.ItemStatusBinding

class StatusAdapter(
    private val isSelected: (StatusItem) -> Boolean,
    private val isSelectionMode: () -> Boolean,
    private val onClick: (StatusItem) -> Unit,
    private val onLongClick: (StatusItem) -> Unit
) : ListAdapter<StatusItem, StatusAdapter.ViewHolder>(DIFF) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemStatusBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val item = getItem(position)
        holder.bind(item, isSelectionMode() && isSelected(item), onClick, onLongClick)
    }

    class ViewHolder(private val binding: ItemStatusBinding) : RecyclerView.ViewHolder(binding.root) {
        fun bind(item: StatusItem, selected: Boolean, onClick: (StatusItem) -> Unit, onLongClick: (StatusItem) -> Unit) {
            binding.thumbnail.load(item.uri, ImageLoaderProvider.get(binding.root.context))
            binding.playIcon.visibility = if (item.isVideo) View.VISIBLE else View.GONE
            binding.selectedScrim.visibility = if (selected) View.VISIBLE else View.GONE
            binding.checkIcon.visibility = if (selected) View.VISIBLE else View.GONE
            binding.root.setOnClickListener { onClick(item) }
            binding.root.setOnLongClickListener {
                onLongClick(item)
                true
            }
        }
    }

    companion object {
        private val DIFF = object : DiffUtil.ItemCallback<StatusItem>() {
            override fun areItemsTheSame(oldItem: StatusItem, newItem: StatusItem) = oldItem.uri == newItem.uri
            override fun areContentsTheSame(oldItem: StatusItem, newItem: StatusItem) = oldItem == newItem
        }
    }
}
