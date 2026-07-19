package com.statussaver.app

import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

data class CapturedMessage(
    val id: Long,
    val packageName: String,
    val chatName: String,
    val messageText: String,
    val messageTimestamp: Long,
    val capturedAt: Long
)

data class ChatSummary(
    val packageName: String,
    val chatName: String,
    val lastMessageText: String,
    val lastMessageTimestamp: Long,
    val messageCount: Int
)

class MessageLogDbHelper(context: Context) : SQLiteOpenHelper(context, DB_NAME, null, DB_VERSION) {

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE $TABLE (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                package_name TEXT NOT NULL,
                chat_name TEXT NOT NULL,
                message_text TEXT NOT NULL,
                message_timestamp INTEGER NOT NULL,
                captured_at INTEGER NOT NULL,
                UNIQUE(chat_name, message_text, message_timestamp) ON CONFLICT IGNORE
            )
            """.trimIndent()
        )
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        db.execSQL("DROP TABLE IF EXISTS $TABLE")
        onCreate(db)
    }

    fun insertMessage(packageName: String, chatName: String, messageText: String, messageTimestamp: Long) {
        val values = ContentValues().apply {
            put("package_name", packageName)
            put("chat_name", chatName)
            put("message_text", messageText)
            put("message_timestamp", messageTimestamp)
            put("captured_at", System.currentTimeMillis())
        }
        writableDatabase.insertWithOnConflict(TABLE, null, values, SQLiteDatabase.CONFLICT_IGNORE)
    }

    fun getAllMessages(): List<CapturedMessage> {
        val result = mutableListOf<CapturedMessage>()
        readableDatabase.rawQuery("SELECT * FROM $TABLE ORDER BY message_timestamp DESC", null).use { cursor ->
            while (cursor.moveToNext()) {
                result.add(cursorToMessage(cursor))
            }
        }
        return result
    }

    fun getMessagesForChat(packageName: String, chatName: String): List<CapturedMessage> {
        val result = mutableListOf<CapturedMessage>()
        readableDatabase.rawQuery(
            "SELECT * FROM $TABLE WHERE package_name = ? AND chat_name = ? ORDER BY message_timestamp DESC",
            arrayOf(packageName, chatName)
        ).use { cursor ->
            while (cursor.moveToNext()) {
                result.add(cursorToMessage(cursor))
            }
        }
        return result
    }

    fun getChatSummaries(): List<ChatSummary> {
        // getAllMessages() is already ordered newest-first, so the first message
        // encountered per (packageName, chatName) group is that chat's latest one.
        val grouped = LinkedHashMap<Pair<String, String>, MutableList<CapturedMessage>>()
        for (message in getAllMessages()) {
            grouped.getOrPut(message.packageName to message.chatName) { mutableListOf() }.add(message)
        }
        return grouped.map { (key, messages) ->
            ChatSummary(
                packageName = key.first,
                chatName = key.second,
                lastMessageText = messages.first().messageText,
                lastMessageTimestamp = messages.first().messageTimestamp,
                messageCount = messages.size
            )
        }
    }

    fun clearChat(packageName: String, chatName: String) {
        writableDatabase.delete(TABLE, "package_name = ? AND chat_name = ?", arrayOf(packageName, chatName))
    }

    fun clearAll() {
        writableDatabase.delete(TABLE, null, null)
    }

    private fun cursorToMessage(cursor: Cursor): CapturedMessage {
        return CapturedMessage(
            id = cursor.getLong(cursor.getColumnIndexOrThrow("id")),
            packageName = cursor.getString(cursor.getColumnIndexOrThrow("package_name")),
            chatName = cursor.getString(cursor.getColumnIndexOrThrow("chat_name")),
            messageText = cursor.getString(cursor.getColumnIndexOrThrow("message_text")),
            messageTimestamp = cursor.getLong(cursor.getColumnIndexOrThrow("message_timestamp")),
            capturedAt = cursor.getLong(cursor.getColumnIndexOrThrow("captured_at"))
        )
    }

    companion object {
        private const val DB_NAME = "message_log.db"
        private const val DB_VERSION = 1
        private const val TABLE = "captured_messages"
    }
}
