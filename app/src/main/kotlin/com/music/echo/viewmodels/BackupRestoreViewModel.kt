package echo.music.iad1tya.viewmodels

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.lifecycle.ViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import echo.music.iad1tya.MainActivity
import echo.music.iad1tya.R
import echo.music.iad1tya.db.InternalDatabase
import echo.music.iad1tya.db.MusicDatabase
import echo.music.iad1tya.db.entities.ArtistEntity
import echo.music.iad1tya.db.entities.Song
import echo.music.iad1tya.db.entities.SongEntity
import echo.music.iad1tya.extensions.div
import echo.music.iad1tya.extensions.tryOrNull
import echo.music.iad1tya.extensions.zipInputStream
import echo.music.iad1tya.extensions.zipOutputStream
import echo.music.iad1tya.playback.MusicService
import echo.music.iad1tya.playback.MusicService.Companion.PERSISTENT_QUEUE_FILE
import echo.music.iad1tya.utils.reportException
import java.io.FileInputStream
import java.io.FileOutputStream
import java.util.zip.ZipEntry
import javax.inject.Inject
import kotlin.system.exitProcess
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import timber.log.Timber

data class CsvImportState(
  val previewRows: List<List<String>> = emptyList(),
  val artistColumnIndex: Int = 0,
  val titleColumnIndex: Int = 1,
  val urlColumnIndex: Int = -1,
  val hasHeader: Boolean = true,
)

data class ConvertedSongLog(
  val title: String,
  val artists: String,
)

@HiltViewModel
class BackupRestoreViewModel
@Inject
constructor(
  val database: MusicDatabase,
) : ViewModel() {

  suspend fun backup(context: Context, uri: Uri) =
    withContext(Dispatchers.IO) {
      runCatching {
          context.applicationContext.contentResolver.openOutputStream(uri)?.use {
            it.buffered().zipOutputStream().use { outputStream ->
              (context.filesDir / "datastore" / SETTINGS_FILENAME).inputStream().buffered().use {
                inputStream ->
                outputStream.putNextEntry(ZipEntry(SETTINGS_FILENAME))
                inputStream.copyTo(outputStream)
              }
              database.checkpoint()
              FileInputStream(database.openHelper.writableDatabase.path).use { inputStream ->
                outputStream.putNextEntry(ZipEntry(InternalDatabase.DB_NAME))
                inputStream.copyTo(outputStream)
              }
            }
          }
        }
        .onSuccess {
          withContext(Dispatchers.Main) {
            Toast.makeText(context, R.string.backup_create_success, Toast.LENGTH_SHORT).show()
          }
        }
        .onFailure {
          reportException(it)
          withContext(Dispatchers.Main) {
            Toast.makeText(context, R.string.backup_create_failed, Toast.LENGTH_SHORT).show()
          }
        }
    }

  suspend fun restore(context: Context, uri: Uri) =
    withContext(Dispatchers.IO) {
      val stagingDir = java.io.File(context.cacheDir, "restore-${System.currentTimeMillis()}")
      val stagedSettings = java.io.File(stagingDir, SETTINGS_FILENAME)
      val stagedDatabase = java.io.File(stagingDir, InternalDatabase.DB_NAME)
      var databaseClosed = false
      var rollbackDatabase: java.io.File? = null
      var rollbackSettings: java.io.File? = null
      var dbFile: java.io.File? = null
      val settingsFile = context.filesDir / "datastore" / SETTINGS_FILENAME
      val hadSettings = settingsFile.isFile

      try {
        stagingDir.mkdirs()
        var entryCount = 0
        var totalBytes = 0L
        context.applicationContext.contentResolver.openInputStream(uri)?.use { raw ->
          raw.zipInputStream().use { inputStream ->
            var entry = inputStream.nextEntry
            while (entry != null) {
              entryCount++
              require(entryCount <= MAX_BACKUP_ENTRIES) { "Backup contains too many entries" }
              require(entry.size < 0 || entry.size <= MAX_BACKUP_ENTRY_BYTES) {
                "Backup entry is too large"
              }
              val output =
                when (entry.name) {
                  SETTINGS_FILENAME -> stagedSettings
                  InternalDatabase.DB_NAME -> stagedDatabase
                  else -> null
                }
              if (!entry.isDirectory && output != null) {
                output.parentFile?.mkdirs()
                output.outputStream().buffered().use { destination ->
                  totalBytes += copyLimited(inputStream, destination, MAX_BACKUP_ENTRY_BYTES)
                }
                require(totalBytes <= MAX_BACKUP_TOTAL_BYTES) { "Backup expands beyond the safe limit" }
              }
              inputStream.closeEntry()
              entry = inputStream.nextEntry
            }
          }
        } ?: error("Unable to open backup file")

        require(stagedSettings.isFile && stagedSettings.length() in 1..MAX_SETTINGS_BYTES) {
          "Backup settings are missing or invalid"
        }
        require(stagedDatabase.isFile && stagedDatabase.length() in 100..MAX_BACKUP_ENTRY_BYTES) {
          "Backup database is missing or invalid"
        }
        require(hasSqliteHeader(stagedDatabase)) { "Backup database is not a valid SQLite file" }

        val writableDatabase = database.openHelper.writableDatabase
        val currentVersion = writableDatabase.version
        val backupVersion = readSqliteUserVersion(stagedDatabase)
        require(backupVersion in 1..currentVersion) {
          if (backupVersion > currentVersion) {
            "Backup is from a newer app version"
          } else {
            "Backup database version is invalid"
          }
        }
        val dbPath = writableDatabase.path ?: error("Database path is unavailable")
        dbFile = java.io.File(dbPath)
        require(dbFile!!.isFile) { "Current database file is missing" }

        database.checkpoint()
        rollbackDatabase = java.io.File(stagingDir, "database.rollback")
        rollbackSettings = java.io.File(stagingDir, "settings.rollback")
        dbFile!!.copyTo(rollbackDatabase!!, overwrite = true)
        if (settingsFile.isFile) settingsFile.copyTo(rollbackSettings!!, overwrite = true)

        database.close()
        databaseClosed = true
        java.io.File(dbPath + "-wal").delete()
        java.io.File(dbPath + "-shm").delete()
        stagedDatabase.copyTo(dbFile!!, overwrite = true)
        settingsFile.parentFile?.mkdirs()
        stagedSettings.copyTo(settingsFile, overwrite = true)
        java.io.File(context.filesDir, "clear_export_state").createNewFile()

        withContext(Dispatchers.Main) { restartAfterRestore(context) }
      } catch (failure: Exception) {
        reportException(failure)
        Timber.tag("RESTORE").e(failure, "Backup restore failed")
        if (databaseClosed) {
          runCatching {
            rollbackDatabase?.takeIf { it.isFile }?.copyTo(dbFile!!, overwrite = true)
            rollbackSettings?.takeIf { it.isFile }?.copyTo(settingsFile, overwrite = true)
            if (!hadSettings) settingsFile.delete()
          }.onFailure { rollbackFailure ->
            reportException(rollbackFailure)
            Timber.tag("RESTORE").e(rollbackFailure, "Restore rollback failed")
          }
        }
        withContext(Dispatchers.Main) {
          Toast.makeText(
              context,
              context.getString(R.string.restore_failed) + ": " +
                (failure.message ?: "Invalid backup file"),
              Toast.LENGTH_LONG
            )
            .show()
          if (databaseClosed) restartAfterRestore(context)
        }
      } finally {
        stagingDir.deleteRecursively()
      }
    }

  suspend fun previewCsvFile(context: Context, uri: Uri): CsvImportState =
    withContext(Dispatchers.IO) {
      var csvState = CsvImportState()
      runCatching {
          context.contentResolver.openInputStream(uri)?.use { stream ->
            stream.bufferedReader().useLines { linesSeq ->
              val rowsToPreviewRaw = linesSeq.take(6).toList()
              val previewRows = rowsToPreviewRaw.map { parseCsvLine(it) }
              val hasHeader = rowsToPreviewRaw.isNotEmpty() && rowsToPreviewRaw[0].contains(",")
              csvState =
                CsvImportState(
                  previewRows = previewRows,
                  hasHeader = hasHeader,
                )
            }
          }
        }
        .onFailure {
          reportException(it)
          withContext(Dispatchers.Main) {
            Toast.makeText(context, "Failed to preview CSV file", Toast.LENGTH_SHORT).show()
          }
        }
      csvState
    }

  suspend fun importPlaylistFromCsv(
    context: Context,
    uri: Uri,
    columnMapping: CsvImportState,
    onProgress: (Int) -> Unit = {},
    onLogUpdate: (List<ConvertedSongLog>) -> Unit = {},
  ): ArrayList<Song> =
    withContext(Dispatchers.IO) {
      val songs = arrayListOf<Song>()
      val recentLogs = mutableListOf<ConvertedSongLog>()

      runCatching {
          val totalLines =
            context.contentResolver.openInputStream(uri)?.use { stream ->
              stream.bufferedReader().useLines { it.count() }
            } ?: 0

          context.contentResolver.openInputStream(uri)?.use { stream ->
            val startIndex = if (columnMapping.hasHeader) 1 else 0
            val linesToProcess = totalLines - startIndex

            stream.bufferedReader().useLines { linesSeq ->
              linesSeq.drop(startIndex).forEachIndexed { index, line ->
                val parts = parseCsvLine(line)

                if (parts.isNotEmpty()) {
                  if (
                    columnMapping.artistColumnIndex < parts.size &&
                      columnMapping.titleColumnIndex < parts.size
                  ) {
                    val title = parts[columnMapping.titleColumnIndex].trim()
                    val artistStr = parts[columnMapping.artistColumnIndex].trim()
                    val url =
                      if (
                        columnMapping.urlColumnIndex >= 0 &&
                          columnMapping.urlColumnIndex < parts.size
                      ) {
                        parts[columnMapping.urlColumnIndex].trim()
                      } else {
                        ""
                      }

                    if (title.isNotEmpty() && artistStr.isNotEmpty()) {
                      val artists =
                        artistStr
                          .split(";", ",")
                          .map { it.trim() }
                          .filter { it.isNotEmpty() }
                          .map { ArtistEntity(id = "", name = it) }

                      val mockSong =
                        Song(
                          song =
                            SongEntity(
                              id = "",
                              title = title,
                            ),
                          artists = artists,
                        )
                      songs.add(mockSong)

                      val logEntry =
                        ConvertedSongLog(
                          title = title,
                          artists = artists.joinToString(", ") { it.name },
                        )
                      recentLogs.add(0, logEntry)
                      if (recentLogs.size > 3) {
                        recentLogs.removeAt(recentLogs.size - 1)
                      }
                    }
                  }
                }

                if (linesToProcess > 0) {
                  if (index % 50 == 0 || index == linesToProcess - 1) {
                    val progress = ((index + 1) * 100) / linesToProcess
                    val currentLogs = recentLogs.toList()
                    withContext(Dispatchers.Main) {
                      onLogUpdate(currentLogs)
                      onProgress(progress.coerceIn(0, 99))
                    }
                  }
                }
              }
            }
          }
        }
        .onFailure {
          reportException(it)
          Timber.tag("CSV_IMPORT").e(it, "CSV import failed")
          withContext(Dispatchers.Main) {
            Toast.makeText(context, "Failed to import CSV file", Toast.LENGTH_SHORT).show()
          }
        }

      withContext(Dispatchers.Main) {
        if (songs.isEmpty()) {
          Toast.makeText(
              context,
              "No songs found. Invalid file, or perhaps no song matches were found.",
              Toast.LENGTH_SHORT
            )
            .show()
        }
      }

      songs
    }

  suspend fun importPlaylistFromCsv(context: Context, uri: Uri): ArrayList<Song> {
    return importPlaylistFromCsv(context, uri, CsvImportState())
  }

  private fun parseCsvLine(line: String): List<String> {
    val result = mutableListOf<String>()
    var current = StringBuilder()
    var inQuotes = false

    for (char in line) {
      when {
        char == '"' -> inQuotes = !inQuotes
        char == ',' && !inQuotes -> {
          result.add(current.toString())
          current = StringBuilder()
        }
        else -> current.append(char)
      }
    }
    result.add(current.toString())
    return result.map { it.trim().trim('"') }
  }

  private fun copyLimited(
    input: java.io.InputStream,
    output: java.io.OutputStream,
    maxBytes: Long,
  ): Long {
    val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
    var total = 0L
    while (true) {
      val read = input.read(buffer)
      if (read == -1) break
      total += read
      require(total <= maxBytes) { "Backup entry exceeds the safe limit" }
      output.write(buffer, 0, read)
    }
    return total
  }

  private fun hasSqliteHeader(file: java.io.File): Boolean {
    val expected = "SQLite format 3\u0000".toByteArray(Charsets.US_ASCII)
    val actual = ByteArray(expected.size)
    file.inputStream().use { input ->
      if (input.read(actual) != actual.size) return false
    }
    return actual.contentEquals(expected)
  }

  private fun readSqliteUserVersion(file: java.io.File): Int =
    java.io.RandomAccessFile(file, "r").use { raf ->
      require(raf.length() >= 64) { "Backup database header is incomplete" }
      raf.seek(60)
      raf.readInt()
    }

  private fun restartAfterRestore(context: Context) {
    context.stopService(Intent(context, MusicService::class.java))
    context.filesDir.resolve(PERSISTENT_QUEUE_FILE).delete()
    val restartIntent =
      Intent(context, MainActivity::class.java).apply {
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
      }
    context.startActivity(restartIntent)
    exitProcess(0)
  }

  suspend fun loadM3UOnline(
    context: Context,
    uri: Uri,
  ): ArrayList<Song> =
    withContext(Dispatchers.IO) {
      val songs = ArrayList<Song>()

      runCatching {
        context.applicationContext.contentResolver.openInputStream(uri)?.use { stream ->
          stream.bufferedReader().useLines { linesSeq ->
            val lines = linesSeq.iterator()
            if (lines.hasNext() && lines.next().startsWith("#EXTM3U")) {
              while (lines.hasNext()) {
                val rawLine = lines.next()
                if (rawLine.startsWith("#EXTINF:")) {
                  val artists =
                    rawLine
                      .substringAfter("#EXTINF:")
                      .substringAfter(',')
                      .substringBefore(" - ")
                      .split(';')
                  val title =
                    rawLine.substringAfter("#EXTINF:").substringAfter(',').substringAfter(" - ")

                  val mockSong =
                    Song(
                      song =
                        SongEntity(
                          id = "",
                          title = title,
                        ),
                      artists = artists.map { ArtistEntity("", it) },
                    )
                  songs.add(mockSong)
                }
              }
            }
          }
        }
      }

      withContext(Dispatchers.Main) {
        if (songs.isEmpty()) {
          Toast.makeText(
              context,
              "No songs found. Invalid file, or perhaps no song matches were found.",
              Toast.LENGTH_SHORT
            )
            .show()
        }
      }

      songs
    }

  companion object {
    const val SETTINGS_FILENAME = "settings.preferences_pb"
    private const val MAX_BACKUP_ENTRIES = 16
    private const val MAX_SETTINGS_BYTES = 8L * 1024L * 1024L
    private const val MAX_BACKUP_ENTRY_BYTES = 256L * 1024L * 1024L
    private const val MAX_BACKUP_TOTAL_BYTES = 264L * 1024L * 1024L
  }
}
