@file:Suppress("unused")

package com.itsaky.androidide.utils

import android.text.Editable
import android.text.TextWatcher
import java.io.File
import java.io.InputStream
import java.io.OutputStream
import java.util.stream.Stream

/** Port of AndroidIDE's utility surface used by the template engine. */
object ServiceLoader {
    @JvmStatic
    fun <T> load(service: Class<T>): Stream<T> =
        java.util.ServiceLoader.load(service).stream().map { it.get() }
}

fun <T> Stream<T>.findFirstOrThrow(): T =
    findFirst().orElseThrow { IllegalStateException("No service implementation found") }

fun InputStream.transferToStream(out: OutputStream) {
    val buffer = ByteArray(8192)
    while (true) {
        val read = read(buffer)
        if (read < 0) break
        out.write(buffer, 0, read)
    }
}

abstract class SingleTextWatcher : TextWatcher {
    override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
    override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) = Unit
    override fun afterTextChanged(s: Editable?) = Unit
}

object AndroidUtils {
    @JvmStatic
    fun appNameToPackageName(appName: String, packageName: String): String {
        val clean = appName.lowercase().replace(Regex("[^a-z0-9]"), "")
        val segment = if (clean.isEmpty() || clean[0].isDigit()) "app$clean" else clean
        val base = packageName.substringBeforeLast('.', "com.example")
        return "$base.$segment"
    }

    @JvmStatic
    fun validatePackageName(input: String): String? {
        if (input.isBlank()) return "Package name cannot be empty"
        if (!input.matches(Regex("[a-zA-Z_][a-zA-Z0-9_]*(\\.[a-zA-Z_][a-zA-Z0-9_]*)+"))) {
            return "Invalid package name"
        }
        return null
    }
}

object Environment {
    @JvmField
    val PROJECTS_DIR: File = com.androidide.core.Environment.getProjectsDir()

    @JvmStatic
    fun mkdirIfNotExits(dir: File) {
        if (!dir.exists()) dir.mkdirs()
    }
}

object ToolsManager {
    @JvmStatic
    fun getCommonAsset(name: String): String = "common/$name"
}

/** Mirrors AndroidIDE's byte->int map factory used by LocaleDataTables. */
fun intByteMapOf(vararg pairs: Pair<Int, Int>): Map<Byte, Int> =
    pairs.associate { (k, v) -> k.toByte() to v }
