package com.statussaver.app

import android.content.Intent
import android.content.SharedPreferences
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.documentfile.provider.DocumentFile
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.GridLayoutManager
import com.google.android.material.tabs.TabLayout
import com.statussaver.app.databinding.ActivityMainBinding
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private lateinit var prefs: SharedPreferences
    private lateinit var adapter: StatusAdapter

    private var allItems: List<StatusItem> = emptyList()
    private var currentTab = 0

    private val selectedUris = mutableSetOf<Uri>()
    private var selectionMode = false

    private val backCallback = object : OnBackPressedCallback(false) {
        override fun handleOnBackPressed() {
            exitSelectionMode()
        }
    }

    private val folderPicker = registerForActivityResult(
        ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        if (uri != null) {
            contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            prefs.edit().putString(KEY_TREE_URI, uri.toString()).apply()
            loadStatuses(uri)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)
        prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE)
        onBackPressedDispatcher.addCallback(this, backCallback)

        adapter = StatusAdapter(
            isSelected = { item -> selectedUris.contains(item.uri) },
            isSelectionMode = { selectionMode },
            onClick = { item -> if (selectionMode) toggleSelection(item) else openPreview(item) },
            onLongClick = { item -> toggleSelection(item) }
        )
        binding.recyclerView.layoutManager = GridLayoutManager(this, 3)
        binding.recyclerView.adapter = adapter

        binding.selectFolderButton.setOnClickListener {
            Toast.makeText(this, getString(R.string.pick_statuses_hint), Toast.LENGTH_LONG).show()
            folderPicker.launch(null)
        }

        binding.messagesLogButton.setOnClickListener {
            startActivity(Intent(this, DeletedMessagesActivity::class.java))
        }

        binding.selectAllButton.setOnClickListener { toggleSelectAll() }
        binding.cancelSelectionButton.setOnClickListener { exitSelectionMode() }
        binding.saveSelectedButton.setOnClickListener { saveSelected() }

        binding.tabLayout.addOnTabSelectedListener(object : TabLayout.OnTabSelectedListener {
            override fun onTabSelected(tab: TabLayout.Tab) {
                currentTab = tab.position
                exitSelectionMode()
                applyTabFilter()
            }

            override fun onTabUnselected(tab: TabLayout.Tab) {}
            override fun onTabReselected(tab: TabLayout.Tab) {}
        })
    }

    override fun onResume() {
        super.onResume()
        refreshIfPermitted()
    }

    private fun refreshIfPermitted() {
        if (selectionMode) return
        val savedUri = prefs.getString(KEY_TREE_URI, null)?.let { Uri.parse(it) } ?: return
        val stillGranted = contentResolver.persistedUriPermissions.any {
            it.uri == savedUri && it.isReadPermission
        }
        if (stillGranted) loadStatuses(savedUri)
    }

    private fun loadStatuses(treeUri: Uri) {
        lifecycleScope.launch {
            allItems = withContext(Dispatchers.IO) { scanStatuses(treeUri) }
            applyTabFilter()
        }
    }

    private fun applyTabFilter() {
        val filtered = allItems.filter { it.isVideo == (currentTab == 1) }
        adapter.submitList(filtered)
        binding.recyclerView.visibility = if (filtered.isEmpty()) View.GONE else View.VISIBLE
        binding.emptyText.visibility = if (filtered.isEmpty()) View.VISIBLE else View.GONE
        binding.emptyText.text = getString(if (currentTab == 1) R.string.empty_hint_videos else R.string.empty_hint_photos)
    }

    private fun scanStatuses(treeUri: Uri): List<StatusItem> {
        val root = DocumentFile.fromTreeUri(this, treeUri) ?: return emptyList()
        return root.listFiles()
            .filter { file ->
                val type = file.type ?: ""
                file.isFile && (type.startsWith("image/") || type.startsWith("video/"))
            }
            .sortedByDescending { it.lastModified() }
            .map { file ->
                StatusItem(
                    uri = file.uri,
                    name = file.name ?: "status_${System.currentTimeMillis()}",
                    isVideo = (file.type ?: "").startsWith("video/")
                )
            }
    }

    private fun toggleSelection(item: StatusItem) {
        if (selectedUris.contains(item.uri)) {
            selectedUris.remove(item.uri)
        } else {
            selectedUris.add(item.uri)
        }
        selectionMode = selectedUris.isNotEmpty()
        backCallback.isEnabled = selectionMode
        updateSelectionBar()
        adapter.notifyDataSetChanged()
    }

    private fun toggleSelectAll() {
        val currentItems = adapter.currentList
        val allSelected = currentItems.isNotEmpty() && currentItems.all { selectedUris.contains(it.uri) }
        if (allSelected) {
            exitSelectionMode()
        } else {
            selectedUris.clear()
            selectedUris.addAll(currentItems.map { it.uri })
            selectionMode = selectedUris.isNotEmpty()
            backCallback.isEnabled = selectionMode
            updateSelectionBar()
            adapter.notifyDataSetChanged()
        }
    }

    private fun exitSelectionMode() {
        selectionMode = false
        selectedUris.clear()
        backCallback.isEnabled = false
        updateSelectionBar()
        adapter.notifyDataSetChanged()
    }

    private fun updateSelectionBar() {
        binding.selectionBar.visibility = if (selectionMode) View.VISIBLE else View.GONE
        binding.selectFolderButton.visibility = if (selectionMode) View.GONE else View.VISIBLE
        binding.selectionCountText.text = getString(R.string.selected_count, selectedUris.size)
    }

    private fun saveSelected() {
        val itemsToSave = adapter.currentList.filter { selectedUris.contains(it.uri) }
        if (itemsToSave.isEmpty()) return
        lifecycleScope.launch {
            var successCount = 0
            withContext(Dispatchers.IO) {
                itemsToSave.forEach { item ->
                    val result = SaveUtils.saveStatus(applicationContext, item.uri, item.name, item.isVideo)
                    if (result != null) successCount++
                }
            }
            Toast.makeText(
                this@MainActivity,
                getString(R.string.saved_count, successCount, itemsToSave.size),
                Toast.LENGTH_SHORT
            ).show()
            exitSelectionMode()
        }
    }

    private fun openPreview(item: StatusItem) {
        val intent = Intent(this, PreviewActivity::class.java).apply {
            putExtra(PreviewActivity.EXTRA_URI, item.uri)
            putExtra(PreviewActivity.EXTRA_IS_VIDEO, item.isVideo)
            putExtra(PreviewActivity.EXTRA_NAME, item.name)
        }
        startActivity(intent)
    }

    companion object {
        private const val PREFS_NAME = "status_saver_prefs"
        private const val KEY_TREE_URI = "tree_uri"
    }
}
