package com.example.data

import android.content.Context
import android.net.Uri
import com.example.data.local.AlbumPhotoEntity
import com.example.data.local.CountdownEntity
import com.example.data.local.EnvelopeEntity
import com.example.data.local.LoveNoteEntity
import com.example.data.local.ReunionPreferences
import com.example.data.local.StoryMilestoneEntity
import com.example.data.local.UsDao
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.File
import java.util.UUID
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

data class VaultMigrationSummary(
    val notesCount: Int,
    val envelopesCount: Int,
    val milestonesCount: Int,
    val albumPhotosCount: Int,
    val mediaFilesCount: Int
)

class VaultMigrationManager(
    private val context: Context,
    private val dao: UsDao,
    private val preferences: ReunionPreferences
) {

    suspend fun exportVaultToZip(destinationUri: Uri): Result<VaultMigrationSummary> = withContext(Dispatchers.IO) {
        runCatching {
            val notes = dao.getAllLoveNotesSync()
            val envelopes = dao.getAllEnvelopesSync()
            val milestones = dao.getAllMilestonesSync()
            val countdowns = dao.getAllCountdownsSync()
            val albumPhotos = dao.getAllAlbumPhotosSync()
            val musicPath = preferences.getBackgroundMusicPathSync()
            val iconKey = preferences.getSelectedAppIconKeySync()

            // Track local source file -> relative zip entry ("media/...")
            val mediaFilesToWrite = LinkedHashMap<String, File>()

            fun registerMedia(pathOrUri: String?, prefix: String): String? {
                if (pathOrUri.isNullOrBlank()) return null
                val resolvedPath = if (pathOrUri.startsWith("file://")) {
                    Uri.parse(pathOrUri).path
                } else {
                    pathOrUri
                } ?: return null

                val file = File(resolvedPath)
                if (!file.exists() || !file.isFile) return null

                val existingEntry = mediaFilesToWrite.entries.firstOrNull {
                    it.value.absolutePath == file.absolutePath
                }?.key
                if (existingEntry != null) return existingEntry

                val safeName = "${prefix}_${mediaFilesToWrite.size + 1}_${file.name}"
                val zipPath = "media/$safeName"
                mediaFilesToWrite[zipPath] = file
                return zipPath
            }

            val musicZipEntry = registerMedia(musicPath, "music")

            val notesJson = JSONArray().apply {
                notes.forEach { note ->
                    put(
                        JSONObject().apply {
                            put("remoteId", note.remoteId)
                            put("noteNumber", note.noteNumber)
                            put("text", note.text)
                            put("hasBeenOpened", note.hasBeenOpened)
                            put("isFavorite", note.isFavorite)
                            put("isDefault", note.isDefault)
                            put("createdAt", note.createdAt)
                        }
                    )
                }
            }

            val envelopesJson = JSONArray().apply {
                envelopes.forEach { env ->
                    val voiceEntry = registerMedia(env.voiceNotePath, "env_voice")
                    put(
                        JSONObject().apply {
                            put("remoteId", env.remoteId)
                            put("title", env.title)
                            put("content", env.content)
                            if (env.unlockAtMillis != null) {
                                put("unlockAtMillis", env.unlockAtMillis)
                            } else {
                                put("unlockAtMillis", JSONObject.NULL)
                            }
                            put("isOpened", env.isOpened)
                            if (env.openedAt != null) {
                                put("openedAt", env.openedAt)
                            } else {
                                put("openedAt", JSONObject.NULL)
                            }
                            put("voiceMedia", voiceEntry ?: JSONObject.NULL)
                            put("voiceDurationMs", env.voiceDurationMs)
                            put("isLiked", env.isLiked)
                            put("isDefault", env.isDefault)
                            put("createdAt", env.createdAt)
                        }
                    )
                }
            }

            val milestonesJson = JSONArray().apply {
                milestones.forEach { m ->
                    val imgEntry = registerMedia(m.imageUri, "photo")
                    val voiceEntry = registerMedia(m.voiceNotePath, "voice")
                    put(
                        JSONObject().apply {
                            put("remoteId", m.remoteId)
                            put("title", m.title)
                            put("dateLabel", m.dateLabel)
                            put("storyNote", m.storyNote)
                            put("category", m.category)
                            put("addedBy", m.addedBy)
                            put("imageMedia", imgEntry ?: JSONObject.NULL)
                            put("voiceMedia", voiceEntry ?: JSONObject.NULL)
                            put("voiceDurationMs", m.voiceDurationMs)
                            put("isLiked", m.isLiked)
                            put("isDefault", m.isDefault)
                            put("milestoneDateMillis", m.milestoneDateMillis)
                            put("createdAt", m.createdAt)
                        }
                    )
                }
            }

            val countdownsJson = JSONArray().apply {
                countdowns.forEach { cd ->
                    put(
                        JSONObject().apply {
                            put("remoteId", cd.remoteId)
                            put("title", cd.title)
                            put("targetMillis", cd.targetMillis)
                            put("isSelected", cd.isSelected)
                            put("isDefault", cd.isDefault)
                            put("createdAt", cd.createdAt)
                        }
                    )
                }
            }

            val albumJson = JSONArray().apply {
                albumPhotos.forEach { p ->
                    val imgEntry = registerMedia(p.imageUri, "album")
                    if (imgEntry != null) {
                        put(
                            JSONObject().apply {
                                put("remoteId", p.remoteId)
                                put("imageMedia", imgEntry)
                                put("caption", p.caption)
                                put("dateLabel", p.dateLabel)
                                if (p.sourceMilestoneId != null) {
                                    put("sourceMilestoneId", p.sourceMilestoneId)
                                } else {
                                    put("sourceMilestoneId", JSONObject.NULL)
                                }
                                put("isLiked", p.isLiked)
                                put("createdAt", p.createdAt)
                            }
                        )
                    }
                }
            }

            val rootJson = JSONObject().apply {
                put("schemaVersion", 4)
                put("exportedAt", System.currentTimeMillis())
                put(
                    "preferences",
                    JSONObject().apply {
                        put("backgroundMusicMedia", musicZipEntry ?: JSONObject.NULL)
                        put("selectedAppIconKey", iconKey)
                    }
                )
                put("loveNotes", notesJson)
                put("envelopes", envelopesJson)
                put("milestones", milestonesJson)
                put("countdowns", countdownsJson)
                put("albumPhotos", albumJson)
            }

            val outStream = context.contentResolver.openOutputStream(destinationUri)
                ?: error("Could not open export destination")

            ZipOutputStream(BufferedOutputStream(outStream)).use { zipOut ->
                zipOut.putNextEntry(ZipEntry("vault_data.json"))
                zipOut.write(rootJson.toString(2).toByteArray(Charsets.UTF_8))
                zipOut.closeEntry()

                mediaFilesToWrite.forEach { (zipEntryName, sourceFile) ->
                    zipOut.putNextEntry(ZipEntry(zipEntryName))
                    sourceFile.inputStream().use { input ->
                        input.copyTo(zipOut)
                    }
                    zipOut.closeEntry()
                }
            }

            VaultMigrationSummary(
                notesCount = notes.size,
                envelopesCount = envelopes.size,
                milestonesCount = milestones.size,
                albumPhotosCount = albumPhotos.size,
                mediaFilesCount = mediaFilesToWrite.size
            )
        }
    }

    suspend fun importVaultFromZip(sourceUri: Uri): Result<VaultMigrationSummary> = withContext(Dispatchers.IO) {
        runCatching {
            val inStream = context.contentResolver.openInputStream(sourceUri)
                ?: error("Could not open selected ZIP file")

            val restoreRootDir = File(context.filesDir, "restored_media/${UUID.randomUUID()}").apply {
                mkdirs()
            }
            val canonicalRoot = restoreRootDir.canonicalPath

            var vaultJsonString: String? = null
            val restoredMediaMap = mutableMapOf<String, File>()

            ZipInputStream(BufferedInputStream(inStream)).use { zipIn ->
                var entry = zipIn.nextEntry
                while (entry != null) {
                    val name = entry.name
                    if (!entry.isDirectory) {
                        if (name == "vault_data.json") {
                            vaultJsonString = zipIn.readBytes().toString(Charsets.UTF_8)
                        } else if (name.startsWith("media/")) {
                            val cleanFileName = File(name).name
                            val destFile = File(restoreRootDir, cleanFileName)
                            if (destFile.canonicalPath.startsWith(canonicalRoot)) {
                                destFile.outputStream().use { output ->
                                    zipIn.copyTo(output)
                                }
                                restoredMediaMap[name] = destFile
                            }
                        }
                    }
                    zipIn.closeEntry()
                    entry = zipIn.nextEntry
                }
            }

            val rawJson = vaultJsonString ?: error("Invalid backup: vault_data.json missing")
            val root = JSONObject(rawJson)

            fun resolveRestoredUri(entryName: String?): String? {
                if (entryName.isNullOrBlank()) return null
                val file = restoredMediaMap[entryName] ?: return null
                return Uri.fromFile(file).toString()
            }

            fun resolveRestoredPath(entryName: String?): String? {
                if (entryName.isNullOrBlank()) return null
                return restoredMediaMap[entryName]?.absolutePath
            }

            val notesArray = root.optJSONArray("loveNotes") ?: JSONArray()
            val notes = buildList {
                for (i in 0 until notesArray.length()) {
                    val obj = notesArray.getJSONObject(i)
                    val num = obj.optInt("noteNumber", i + 1)
                    val rId = obj.optString("remoteId").ifBlank {
                        if (obj.optBoolean("isDefault", false)) "seed_note_%04d".format(num) else "note_${UUID.randomUUID()}"
                    }
                    add(
                        LoveNoteEntity(
                            remoteId = rId,
                            noteNumber = num,
                            text = obj.getString("text"),
                            hasBeenOpened = obj.optBoolean("hasBeenOpened", false),
                            isFavorite = obj.optBoolean("isFavorite", false),
                            isDefault = obj.optBoolean("isDefault", false),
                            createdAt = obj.optLong("createdAt", System.currentTimeMillis())
                        )
                    )
                }
            }

            val envArray = root.optJSONArray("envelopes") ?: JSONArray()
            val envelopes = buildList {
                for (i in 0 until envArray.length()) {
                    val obj = envArray.getJSONObject(i)
                    val unlockMillis = if (obj.isNull("unlockAtMillis")) {
                        null
                    } else {
                        obj.optLong("unlockAtMillis")
                    }
                    val rId = obj.optString("remoteId").ifBlank {
                        if (obj.optBoolean("isDefault", false)) "seed_env_${i + 1}" else "env_${UUID.randomUUID()}"
                    }
                    val openedAtMillis = if (obj.isNull("openedAt")) {
                        null
                    } else {
                        obj.optLong("openedAt")
                    }
                    val voiceEntry = if (obj.isNull("voiceMedia")) null else obj.optString("voiceMedia")
                    add(
                        EnvelopeEntity(
                            remoteId = rId,
                            title = obj.getString("title"),
                            content = obj.optString("content", ""),
                            unlockAtMillis = unlockMillis,
                            isOpened = obj.optBoolean("isOpened", false),
                            openedAt = openedAtMillis,
                            voiceNotePath = resolveRestoredPath(voiceEntry),
                            voiceDurationMs = obj.optLong("voiceDurationMs", 0L),
                            isLiked = obj.optBoolean("isLiked", false),
                            isDefault = obj.optBoolean("isDefault", false),
                            createdAt = obj.optLong("createdAt", System.currentTimeMillis())
                        )
                    )
                }
            }

            val milestonesArray = root.optJSONArray("milestones") ?: JSONArray()
            val milestones = buildList {
                for (i in 0 until milestonesArray.length()) {
                    val obj = milestonesArray.getJSONObject(i)
                    val imgEntry = if (obj.isNull("imageMedia")) null else obj.optString("imageMedia")
                    val voiceEntry = if (obj.isNull("voiceMedia")) null else obj.optString("voiceMedia")
                    val rId = obj.optString("remoteId").ifBlank {
                        if (obj.optBoolean("isDefault", false)) "seed_milestone_${i + 1}" else "milestone_${UUID.randomUUID()}"
                    }
                    val created = obj.optLong("createdAt", System.currentTimeMillis())
                    val mDate = obj.optLong("milestoneDateMillis", created)
                    add(
                        StoryMilestoneEntity(
                            remoteId = rId,
                            title = obj.getString("title"),
                            dateLabel = obj.optString("dateLabel", "A Special Day"),
                            storyNote = obj.getString("storyNote"),
                            category = obj.optString("category", "Major Milestone"),
                            addedBy = obj.optString("addedBy", "Rick"),
                            imageUri = resolveRestoredUri(imgEntry),
                            voiceNotePath = resolveRestoredPath(voiceEntry),
                            voiceDurationMs = obj.optLong("voiceDurationMs", 0L),
                            isLiked = obj.optBoolean("isLiked", false),
                            isDefault = obj.optBoolean("isDefault", false),
                            milestoneDateMillis = mDate,
                            createdAt = created
                        )
                    )
                }
            }

            val countdownsArray = root.optJSONArray("countdowns") ?: JSONArray()
            val countdowns = buildList {
                for (i in 0 until countdownsArray.length()) {
                    val obj = countdownsArray.getJSONObject(i)
                    val rId = obj.optString("remoteId").ifBlank {
                        if (obj.optBoolean("isDefault", false)) "seed_countdown_${i + 1}" else "countdown_${UUID.randomUUID()}"
                    }
                    add(
                        CountdownEntity(
                            remoteId = rId,
                            title = obj.getString("title"),
                            targetMillis = obj.getLong("targetMillis"),
                            isSelected = obj.optBoolean("isSelected", i == 0),
                            isDefault = obj.optBoolean("isDefault", false),
                            createdAt = obj.optLong("createdAt", System.currentTimeMillis())
                        )
                    )
                }
            }

            val albumArray = root.optJSONArray("albumPhotos") ?: JSONArray()
            val albumPhotos = buildList {
                for (i in 0 until albumArray.length()) {
                    val obj = albumArray.getJSONObject(i)
                    val imgEntry = if (obj.isNull("imageMedia")) null else obj.optString("imageMedia")
                    val resolvedUri = resolveRestoredUri(imgEntry) ?: continue
                    val srcId = if (obj.isNull("sourceMilestoneId")) null else obj.optInt("sourceMilestoneId")
                    val rId = obj.optString("remoteId").ifBlank { "album_${UUID.randomUUID()}" }
                    add(
                        AlbumPhotoEntity(
                            remoteId = rId,
                            imageUri = resolvedUri,
                            caption = obj.optString("caption", ""),
                            dateLabel = obj.optString("dateLabel", ""),
                            sourceMilestoneId = srcId,
                            isLiked = obj.optBoolean("isLiked", false),
                            createdAt = obj.optLong("createdAt", System.currentTimeMillis())
                        )
                    )
                }
            }

            dao.replaceAllVaultData(
                notes = notes,
                envelopes = envelopes,
                milestones = milestones,
                countdowns = countdowns,
                albumPhotos = albumPhotos
            )

            val prefsJson = root.optJSONObject("preferences")
            if (prefsJson != null) {
                val musicMedia = if (prefsJson.isNull("backgroundMusicMedia")) {
                    null
                } else {
                    prefsJson.optString("backgroundMusicMedia")
                }
                preferences.updateBackgroundMusicPath(resolveRestoredPath(musicMedia))

                val iconKey = prefsJson.optString("selectedAppIconKey", ReunionPreferences.ICON_BUTTERFLY)
                preferences.updateSelectedAppIconKey(iconKey)
            }

            VaultMigrationSummary(
                notesCount = notes.size,
                envelopesCount = envelopes.size,
                milestonesCount = milestones.size,
                albumPhotosCount = albumPhotos.size,
                mediaFilesCount = restoredMediaMap.size
            )
        }
    }
}
