package com.rua.emergencysos.data

import android.content.ContentValues
import android.content.Context
import android.database.DatabaseUtils
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

/**
 * Local SQLite database (stored in the app's private storage, so it works offline and
 * survives restarts). Two tables: contacts and sos_history.
 */
class DatabaseHelper private constructor(context: Context) :
    SQLiteOpenHelper(context, DB_NAME, null, DB_VERSION) {

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE $TABLE_CONTACTS (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "name TEXT NOT NULL, " +
                "phone TEXT NOT NULL UNIQUE)"
        )
        db.execSQL(
            "CREATE TABLE $TABLE_HISTORY (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "timestamp INTEGER NOT NULL, " +
                "latitude REAL, " +
                "longitude REAL, " +
                "status TEXT NOT NULL, " +
                "recipients INTEGER NOT NULL DEFAULT 0)"
        )
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        db.execSQL("DROP TABLE IF EXISTS $TABLE_HISTORY")
        db.execSQL("DROP TABLE IF EXISTS $TABLE_CONTACTS")
        onCreate(db)
    }

    // ---------- Contacts ----------

    /** Returns the new row id, or -1 if the phone number already exists. */
    fun insertContact(name: String, phone: String): Long {
        val values = ContentValues().apply {
            put("name", name)
            put("phone", phone)
        }
        return writableDatabase.insertWithOnConflict(
            TABLE_CONTACTS, null, values, SQLiteDatabase.CONFLICT_IGNORE
        )
    }

    /** Returns number of rows updated (0 if the new phone number clashes with another contact). */
    fun updateContact(contact: Contact): Int {
        val values = ContentValues().apply {
            put("name", contact.name)
            put("phone", contact.phone)
        }
        return writableDatabase.updateWithOnConflict(
            TABLE_CONTACTS, values, "id = ?", arrayOf(contact.id.toString()),
            SQLiteDatabase.CONFLICT_IGNORE
        )
    }

    fun deleteContact(id: Long): Int =
        writableDatabase.delete(TABLE_CONTACTS, "id = ?", arrayOf(id.toString()))

    fun getAllContacts(): List<Contact> {
        val list = mutableListOf<Contact>()
        readableDatabase.query(
            TABLE_CONTACTS, null, null, null, null, null, "name COLLATE NOCASE ASC"
        ).use { c ->
            val idIdx = c.getColumnIndexOrThrow("id")
            val nameIdx = c.getColumnIndexOrThrow("name")
            val phoneIdx = c.getColumnIndexOrThrow("phone")
            while (c.moveToNext()) {
                list.add(Contact(c.getLong(idIdx), c.getString(nameIdx), c.getString(phoneIdx)))
            }
        }
        return list
    }

    fun getContactCount(): Int =
        DatabaseUtils.queryNumEntries(readableDatabase, TABLE_CONTACTS).toInt()

    // ---------- History ----------

    fun insertHistory(record: SosRecord): Long {
        val values = ContentValues().apply {
            put("timestamp", record.timestamp)
            if (record.latitude != null) put("latitude", record.latitude) else putNull("latitude")
            if (record.longitude != null) put("longitude", record.longitude) else putNull("longitude")
            put("status", record.status)
            put("recipients", record.recipients)
        }
        return writableDatabase.insert(TABLE_HISTORY, null, values)
    }

    fun getAllHistory(): List<SosRecord> {
        val list = mutableListOf<SosRecord>()
        readableDatabase.query(
            TABLE_HISTORY, null, null, null, null, null, "timestamp DESC"
        ).use { c ->
            val idIdx = c.getColumnIndexOrThrow("id")
            val tsIdx = c.getColumnIndexOrThrow("timestamp")
            val latIdx = c.getColumnIndexOrThrow("latitude")
            val lngIdx = c.getColumnIndexOrThrow("longitude")
            val stIdx = c.getColumnIndexOrThrow("status")
            val rcIdx = c.getColumnIndexOrThrow("recipients")
            while (c.moveToNext()) {
                list.add(
                    SosRecord(
                        c.getLong(idIdx),
                        c.getLong(tsIdx),
                        if (c.isNull(latIdx)) null else c.getDouble(latIdx),
                        if (c.isNull(lngIdx)) null else c.getDouble(lngIdx),
                        c.getString(stIdx),
                        c.getInt(rcIdx)
                    )
                )
            }
        }
        return list
    }

    fun clearHistory(): Int = writableDatabase.delete(TABLE_HISTORY, null, null)

    companion object {
        private const val DB_NAME = "sos.db"
        private const val DB_VERSION = 1
        private const val TABLE_CONTACTS = "contacts"
        private const val TABLE_HISTORY = "sos_history"

        @Volatile
        private var instance: DatabaseHelper? = null

        fun getInstance(context: Context): DatabaseHelper =
            instance ?: synchronized(this) {
                instance ?: DatabaseHelper(context.applicationContext).also { instance = it }
            }
    }
}
