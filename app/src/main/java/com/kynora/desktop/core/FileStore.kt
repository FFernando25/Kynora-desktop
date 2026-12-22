package com.kynora.desktop.core

import java.io.File

/** Arquivos do espaço KYNORA. Nenhuma operação sai da pasta raiz; excluir envia para a Lixeira. */
class FileStore(rootDir: File) {
    val root: File = rootDir.canonicalFile
    val documents = File(root, "Documentos")
    val images = File(root, "Imagens")
    val trash = File(root, "Lixeira")

    init { listOf(root, documents, images, trash).forEach { it.mkdirs() } }

    fun contains(f: File): Boolean {
        val p = f.canonicalFile
        return p == root || p.path.startsWith(root.path + File.separator)
    }

    fun isProtected(f: File) = f.canonicalFile.let { it == root || it == documents || it == images || it == trash }

    fun list(dir: File): List<File> {
        require(contains(dir))
        return dir.listFiles()?.sortedWith(compareBy({ !it.isDirectory }, { it.name.lowercase() })) ?: emptyList()
    }

    fun validName(name: String) =
        name.isNotBlank() && name != "." && name != ".." && name.length <= 120 && name.none { it == '/' || it == '\\' || it == '\u0000' }

    fun uniqueName(dir: File, name: String): File {
        var f = File(dir, name)
        val dot = name.lastIndexOf('.')
        val base = if (dot > 0) name.substring(0, dot) else name
        val ext = if (dot > 0) name.substring(dot) else ""
        var n = 2
        while (f.exists()) f = File(dir, "$base ($n)$ext").also { n++ }
        return f
    }

    fun createFolder(dir: File, name: String): File? {
        if (!validName(name) || !contains(dir)) return null
        val f = uniqueName(dir, name.trim())
        return if (f.mkdir()) f else null
    }

    fun createFile(dir: File, name: String, text: String = ""): File? {
        if (!validName(name) || !contains(dir)) return null
        val f = uniqueName(dir, name.trim())
        return runCatching { f.writeText(text); f }.getOrNull()
    }

    fun rename(f: File, name: String): File? {
        if (!validName(name) || !contains(f) || isProtected(f)) return null
        val dest = File(f.parentFile, name.trim())
        if (dest.exists()) return null
        return if (f.renameTo(dest)) dest else null
    }

    fun delete(f: File): Boolean {
        if (!contains(f) || isProtected(f)) return false
        return if (f.canonicalPath.startsWith(trash.path + File.separator)) f.deleteRecursively()
        else f.renameTo(uniqueName(trash, f.name))
    }

    fun emptyTrash() { trash.listFiles()?.forEach { it.deleteRecursively() } }

    fun paste(source: File, dir: File, move: Boolean): File? {
        if (!contains(source) || !contains(dir) || !source.exists() || !dir.isDirectory) return null
        if (move && isProtected(source)) return null
        val src = source.canonicalFile
        val target = dir.canonicalFile
        if (src.isDirectory && (target == src || target.path.startsWith(src.path + File.separator))) return null
        if (move && src.parentFile == target) return src
        val dest = uniqueName(target, src.name)
        return runCatching {
            if (move) check(src.renameTo(dest)) else check(src.copyRecursively(dest))
            dest
        }.getOrNull()
    }
}
