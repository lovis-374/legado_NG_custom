package io.legado.app.model.localBook

import android.net.Uri
import androidx.core.net.toUri
import io.legado.app.constant.AppPattern.bookFileRegex
import io.legado.app.data.appDb
import io.legado.app.help.config.AppConfig
import io.legado.app.utils.FileDoc
import io.legado.app.utils.exists
import io.legado.app.utils.isUri
import io.legado.app.utils.list
import kotlinx.coroutines.Dispatchers.IO
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.io.File

/**
 * 本地分组下拉刷新：扫描本地书籍根目录，使书架与系统文件夹保持一致。
 * 新增文件导入书架，内容变化的文件重新解析目录，已移除的文件从书架移除（不删除原文件）。
 */
object LocalBookFolderSync {

    data class SyncResult(
        val added: Int = 0,
        val updated: Int = 0,
        val removed: Int = 0,
        val message: String? = null,
    )

    suspend fun sync(): SyncResult = withContext(IO) {
        val rootStr = AppConfig.defaultBookTreeUri ?: AppConfig.importBookPath
        if (rootStr.isNullOrBlank()) {
            return@withContext SyncResult(message = "未设置本地书籍文件夹")
        }
        val rootUri = if (rootStr.isUri()) rootStr.toUri() else Uri.fromFile(File(rootStr))
        val rootDoc = runCatching { FileDoc.fromUri(rootUri, true) }.getOrNull()
            ?: return@withContext SyncResult(message = "无法访问本地书籍文件夹")
        val rootKey = rootDoc.toString()

        val found = LinkedHashMap<String, FileDoc>()
        val queue = ArrayDeque<FileDoc>()
        queue.add(rootDoc)
        var scanned = 0
        while (queue.isNotEmpty() && scanned < 20000) {
            val dir = queue.removeFirst()
            scanned++
            val children = runCatching { dir.list() }.getOrNull() ?: continue
            children.forEach { child ->
                when {
                    child.isDir -> queue.add(child)
                    child.name.matches(bookFileRegex) -> found[child.toString()] = child
                }
            }
        }

        var added = 0
        var updated = 0
        found.forEach { (key, fileDoc) ->
            runCatching {
                val existing = appDb.bookDao.getBook(key)
                if (existing == null) {
                    LocalBook.importFile(fileDoc.uri)
                    added++
                } else {
                    val lastModified = LocalBook.getLastModified(existing).getOrNull()
                    if (lastModified != null && fileDoc.lastModified != lastModified) {
                        LocalBook.importFile(fileDoc.uri)
                        updated++
                    }
                }
            }
        }

        var removed = 0
        appDb.bookDao.flowLocal().first().forEach { book ->
            if (!book.bookUrl.startsWith(rootKey)) return@forEach
            val exists = runCatching {
                FileDoc.fromUri(book.bookUrl.toUri(), false).exists()
            }.getOrDefault(true)
            if (!exists) {
                runCatching {
                    appDb.bookDao.delete(book)
                    removed++
                }
            }
        }
        SyncResult(added, updated, removed)
    }
}
