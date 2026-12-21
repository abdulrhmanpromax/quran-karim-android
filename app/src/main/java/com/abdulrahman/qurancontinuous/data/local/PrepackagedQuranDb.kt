package com.abdulrahman.qurancontinuous.data.local

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import com.abdulrahman.qurancontinuous.data.model.AyahData
import com.abdulrahman.qurancontinuous.data.model.AyahTafsir
import com.abdulrahman.qurancontinuous.data.model.SurahInfo
import java.io.File

/**
 * Instant read-only SQLite reader for all 114 surahs, 6,236 Uthmani ayahs
 * (normalized for KFGQPC Uthmanic Script HAFS), and 4 offline classic tafsirs.
 */
class PrepackagedQuranDb(private val context: Context) {

    companion object {
        private const val ASSET_NAME = "quran_data.db"
        private const val DB_FILE_NAME = "quran_data_v5.db"

        @Volatile
        private var cachedDb: SQLiteDatabase? = null
    }

    @Synchronized
    private fun openDb(): SQLiteDatabase {
        cachedDb?.let { if (it.isOpen) return it }
        val dbFile = context.getDatabasePath(DB_FILE_NAME)
        dbFile.parentFile?.mkdirs()

        if (!dbFile.exists() || dbFile.length() < 1_000_000L) {
            val tmpFile = File(dbFile.parentFile, "$DB_FILE_NAME.tmp")
            context.assets.open(ASSET_NAME).use { input ->
                tmpFile.outputStream().use { output ->
                    val buffer = ByteArray(64 * 1024)
                    while (true) {
                        val read = input.read(buffer)
                        if (read <= 0) break
                        output.write(buffer, 0, read)
                    }
                    output.flush()
                }
            }
            if (dbFile.exists()) dbFile.delete()
            tmpFile.renameTo(dbFile)
        }

        return SQLiteDatabase.openDatabase(
            dbFile.absolutePath,
            null,
            SQLiteDatabase.OPEN_READONLY
        ).also { cachedDb = it }
    }

    fun getAllSurahs(): List<SurahInfo> {
        val db = openDb()
        val list = ArrayList<SurahInfo>(114)
        db.rawQuery(
            "SELECT id, name, type, ayah_count, juz FROM surahs ORDER BY id ASC",
            null
        ).use { c ->
            while (c.moveToNext()) {
                list.add(
                    SurahInfo(
                        id = c.getInt(0),
                        name = c.getString(1),
                        type = c.getString(2),
                        ayahCount = c.getInt(3),
                        juz = c.getInt(4)
                    )
                )
            }
        }
        return list
    }

    fun getAyahsForSurah(surahId: Int): List<AyahData> {
        val db = openDb()
        val list = ArrayList<AyahData>(64)
        db.rawQuery(
            "SELECT surah_id, number, text, juz FROM ayahs WHERE surah_id = ? ORDER BY number ASC",
            arrayOf(surahId.toString())
        ).use { c ->
            while (c.moveToNext()) {
                list.add(
                    AyahData(
                        surahId = c.getInt(0),
                        number = c.getInt(1),
                        text = c.getString(2),
                        juz = c.getInt(3)
                    )
                )
            }
        }
        return list
    }

    fun getAyahTafsir(surahId: Int, surahName: String, ayahNumber: Int): AyahTafsir? {
        val db = openDb()
        db.rawQuery(
            """
            SELECT text, muyassar, mukhtasar, jalalayn, words
            FROM ayahs
            WHERE surah_id = ? AND number = ?
            LIMIT 1
            """.trimIndent(),
            arrayOf(surahId.toString(), ayahNumber.toString())
        ).use { c ->
            if (c.moveToFirst()) {
                return AyahTafsir(
                    surahId = surahId,
                    surahName = surahName,
                    ayahNumber = ayahNumber,
                    ayahText = c.getString(0),
                    muyassar = c.getString(1),
                    mukhtasar = c.getString(2),
                    jalalayn = c.getString(3),
                    words = c.getString(4)
                )
            }
        }
        return null
    }
}
