package com.israadev.nuxlauncher.core.files

import android.database.Cursor
import android.database.MatrixCursor
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.provider.DocumentsContract.Document
import android.provider.DocumentsContract.Root
import android.provider.DocumentsProvider
import android.webkit.MimeTypeMap
import java.io.File
import java.io.FileNotFoundException

/** Membagikan folder data RadeonLauncher ke pengelola file (tanpa Shizuku atau root). */
class RadeonFolderProvider : DocumentsProvider() {

    private val rootDir: File
        get() = (context!!.getExternalFilesDir(null) ?: context!!.filesDir).canonicalFile

    private val rootColumns = arrayOf(
        Root.COLUMN_ROOT_ID, Root.COLUMN_DOCUMENT_ID, Root.COLUMN_TITLE, Root.COLUMN_FLAGS, Root.COLUMN_ICON
    )
    private val docColumns = arrayOf(
        Document.COLUMN_DOCUMENT_ID, Document.COLUMN_DISPLAY_NAME, Document.COLUMN_MIME_TYPE,
        Document.COLUMN_SIZE, Document.COLUMN_LAST_MODIFIED, Document.COLUMN_FLAGS
    )

    override fun onCreate() = true

    override fun queryRoots(projection: Array<out String>?): Cursor =
        MatrixCursor(projection ?: rootColumns).apply {
            newRow()
                .add(Root.COLUMN_ROOT_ID, "radeon")
                .add(Root.COLUMN_DOCUMENT_ID, "root")
                .add(Root.COLUMN_TITLE, "RadeonLauncher")
                .add(Root.COLUMN_FLAGS, Root.FLAG_SUPPORTS_CREATE or Root.FLAG_SUPPORTS_IS_CHILD)
                .add(Root.COLUMN_ICON, context!!.applicationInfo.icon)
        }

    // Id dokumen = "root" atau "root/jalur/relatif". Jalur di luar folder launcher ditolak.
    private fun fileOf(id: String): File {
        val file = File(rootDir, id.removePrefix("root").trimStart('/')).canonicalFile
        if (file != rootDir && !file.path.startsWith(rootDir.path + File.separator)) {
            throw FileNotFoundException("Di luar folder launcher")
        }
        return file
    }

    private fun idOf(file: File): String =
        if (file == rootDir) "root" else "root/" + file.path.removePrefix(rootDir.path + File.separator)

    private fun mimeOf(file: File): String =
        if (file.isDirectory) Document.MIME_TYPE_DIR
        else MimeTypeMap.getSingleton().getMimeTypeFromExtension(file.extension.lowercase())
            ?: "application/octet-stream"

    private fun addRow(cursor: MatrixCursor, file: File) {
        var flags = Document.FLAG_SUPPORTS_DELETE or Document.FLAG_SUPPORTS_RENAME
        flags = flags or if (file.isDirectory) Document.FLAG_DIR_SUPPORTS_CREATE else Document.FLAG_SUPPORTS_WRITE
        if (file == rootDir) flags = Document.FLAG_DIR_SUPPORTS_CREATE
        cursor.newRow()
            .add(Document.COLUMN_DOCUMENT_ID, idOf(file))
            .add(Document.COLUMN_DISPLAY_NAME, if (file == rootDir) "RadeonLauncher" else file.name)
            .add(Document.COLUMN_MIME_TYPE, mimeOf(file))
            .add(Document.COLUMN_SIZE, file.length())
            .add(Document.COLUMN_LAST_MODIFIED, file.lastModified())
            .add(Document.COLUMN_FLAGS, flags)
    }

    override fun queryDocument(documentId: String, projection: Array<out String>?): Cursor {
        val file = fileOf(documentId)
        if (!file.exists()) throw FileNotFoundException(documentId)
        return MatrixCursor(projection ?: docColumns).also { addRow(it, file) }
    }

    override fun queryChildDocuments(parentDocumentId: String, projection: Array<out String>?, sortOrder: String?): Cursor =
        MatrixCursor(projection ?: docColumns).also { cursor ->
            fileOf(parentDocumentId).listFiles()?.forEach { addRow(cursor, it.canonicalFile) }
        }

    override fun isChildDocument(parentDocumentId: String, documentId: String): Boolean =
        fileOf(documentId).path.startsWith(fileOf(parentDocumentId).path + File.separator)

    override fun openDocument(documentId: String, mode: String, signal: CancellationSignal?): ParcelFileDescriptor =
        ParcelFileDescriptor.open(fileOf(documentId), ParcelFileDescriptor.parseMode(mode))

    override fun createDocument(parentDocumentId: String, mimeType: String, displayName: String): String {
        val parent = fileOf(parentDocumentId)
        val name = displayName.replace('/', '_')
        var file = File(parent, name)
        var n = 1
        while (file.exists()) file = File(parent, "($n) $name").also { n++ }
        file = fileOf(idOf(file))
        val ok = if (mimeType == Document.MIME_TYPE_DIR) file.mkdir() else file.createNewFile()
        if (!ok) throw FileNotFoundException("Gagal membuat $name")
        return idOf(file)
    }

    override fun deleteDocument(documentId: String) {
        val file = fileOf(documentId)
        if (file == rootDir || !file.deleteRecursively()) throw FileNotFoundException("Gagal menghapus")
    }

    override fun renameDocument(documentId: String, displayName: String): String {
        val file = fileOf(documentId)
        val target = File(file.parentFile, displayName.replace('/', '_'))
        if (file == rootDir || target.exists() || !file.renameTo(target)) throw FileNotFoundException("Gagal mengganti nama")
        return idOf(target.canonicalFile)
    }
}
