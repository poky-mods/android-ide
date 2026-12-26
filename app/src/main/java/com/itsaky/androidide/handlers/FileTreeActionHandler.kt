/*
 *  This file is part of AndroidIDE.
 *
 *  AndroidIDE is free software: you can redistribute it and/or modify
 *  it under the terms of the GNU General Public License as published by
 *  the Free Software Foundation, either version 3 of the License, or
 *  (at your option) any later version.
 *
 *  AndroidIDE is distributed in the hope that it will be useful,
 *  but WITHOUT ANY WARRANTY; without even the implied warranty of
 *  MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 *  GNU General Public License for more details.
 *
 *  You should have received a copy of the GNU General Public License
 *   along with AndroidIDE.  If not, see <https://www.gnu.org/licenses/>.
 */
package com.itsaky.androidide.handlers

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.view.LayoutInflater
import android.widget.Toast
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import com.androidide.R
import com.androidide.databinding.LayoutDialogTextInputBinding
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.itsaky.androidide.eventbus.events.Event
import com.itsaky.androidide.eventbus.events.filetree.FileClickEvent
import com.itsaky.androidide.eventbus.events.filetree.FileLongClickEvent
import com.itsaky.androidide.events.ExpandTreeNodeRequestEvent
import com.itsaky.androidide.events.FileContextMenuItemClickEvent
import com.itsaky.androidide.events.ListProjectFilesRequestEvent
import com.itsaky.androidide.fragments.sheets.OptionsListFragment
import com.itsaky.androidide.models.SheetOption
import com.unnamed.b.atv.model.TreeNode
import org.greenrobot.eventbus.EventBus
import org.greenrobot.eventbus.Subscribe
import org.greenrobot.eventbus.ThreadMode.MAIN
import java.io.File
import java.lang.ref.WeakReference

/** Host callbacks implemented by the editor activity for the project file tree. */
interface FileTreeHost {
  fun openTreeFile(file: File)
  fun closeTreeFile(file: File)
  fun closeTreeDrawer()
}

/**
 * Handles click and long-click events from the reference AndroidTreeView-based file tree.
 * The option order, icons, labels, and dialogs match the reference AndroidIDE source.
 */
class FileTreeActionHandler(private val host: FileTreeHost) {

  companion object {
    const val TAG_FILE_OPTIONS_FRAGMENT = "file_options_fragment"
    const val MB_10: Long = 10 * 1024 * 1024

    const val ID_COPY_PATH = "ide.editor.fileTree.copyPath"
    const val ID_DELETE = "ide.editor.fileTree.delete"
    const val ID_NEW_FILE = "ide.editor.fileTree.newFile"
    const val ID_NEW_FOLDER = "ide.editor.fileTree.newFolder"
    const val ID_OPEN_WITH = "ide.editor.fileTree.openWith"
    const val ID_RENAME = "ide.editor.fileTree.rename"
  }

  private var lastHeld: TreeNode? = null

  @Subscribe(threadMode = MAIN)
  fun onFileClicked(event: FileClickEvent) {
    val context = event[Context::class.java] ?: return
    val file = event.file
    if (file.isDirectory || !file.exists()) {
      return
    }
    host.closeTreeDrawer()

    if (file.name.endsWith(".apk", ignoreCase = true)) {
      installApk(context, file)
      return
    }

    if (file.length() > MB_10) {
      Toast.makeText(context, "File is too big!", Toast.LENGTH_SHORT).show()
      return
    }
    host.openTreeFile(file)
  }

  @Subscribe(threadMode = MAIN)
  fun onFileLongClicked(event: FileLongClickEvent) {
    val context = event[Context::class.java] as? Context ?: return
    val activity = context as? androidx.fragment.app.FragmentActivity ?: return
    lastHeld = event[TreeNode::class.java]
    val file = event.file
    val fragment = createFileOptionsFragment(context, file)
    fragment.show(activity.supportFragmentManager, TAG_FILE_OPTIONS_FRAGMENT)
  }

  private fun createFileOptionsFragment(context: Context, file: File): OptionsListFragment {
    val fragment = OptionsListFragment()
    val options = linkedMapOf<String, Triple<Int, Int, Boolean>>(
      // id -> (iconRes, labelRes, visible)
      ID_COPY_PATH to Triple(R.drawable.ic_copy, R.string.copy_path, true),
      ID_DELETE to Triple(R.drawable.ic_delete, R.string.delete_file, true),
      ID_NEW_FILE to Triple(R.drawable.ic_new_file, R.string.new_file, file.isDirectory),
      ID_NEW_FOLDER to Triple(R.drawable.ic_new_folder, R.string.new_folder, file.isDirectory),
      ID_OPEN_WITH to Triple(R.drawable.ic_open_external, R.string.open_with, !file.isDirectory),
      ID_RENAME to Triple(R.drawable.ic_file_rename, R.string.rename, true)
    )
    for ((id, spec) in options) {
      val (iconRes, labelRes, visible) = spec
      if (!visible) {
        continue
      }
      val data = EventData(context, file, lastHeld)
      fragment.addOption(
        SheetOption(
          id,
          ContextCompat.getDrawable(context, iconRes),
          context.getString(labelRes),
          data
        )
      )
    }
    return fragment
  }

  @Subscribe(threadMode = MAIN)
  fun onFileOptionClicked(event: FileContextMenuItemClickEvent) {
    val data = event.option.extra as? EventData ?: return
    when (event.option.id) {
      ID_COPY_PATH -> copyPath(data.context, data.file)
      ID_DELETE -> confirmDelete(data.context, data.file, data.node)
      ID_NEW_FILE -> promptCreate(data.context, data.file, data.node, directory = false)
      ID_NEW_FOLDER -> promptCreate(data.context, data.file, data.node, directory = true)
      ID_OPEN_WITH -> openWith(data.context, data.file)
      ID_RENAME -> promptRename(data.context, data.file, data.node)
    }
  }

  private fun copyPath(context: Context, file: File) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
    clipboard.setPrimaryClip(ClipData.newPlainText(file.name, file.absolutePath))
    Toast.makeText(context, file.absolutePath, Toast.LENGTH_SHORT).show()
  }

  private fun confirmDelete(context: Context, file: File, node: TreeNode?) {
    MaterialAlertDialogBuilder(context)
      .setTitle(R.string.title_confirm_delete)
      .setMessage(
        context.getString(
          R.string.msg_confirm_delete,
          "${file.name} [${file.absolutePath}]"
        )
      )
      .setCancelable(false)
      .setNegativeButton(R.string.no, null)
      .setPositiveButton(R.string.yes) { dialog, _ ->
        dialog.dismiss()
        val deleted = deleteRecursively(file)
        Toast.makeText(
          context,
          context.getString(if (deleted) R.string.deleted else R.string.delete_failed),
          Toast.LENGTH_SHORT
        ).show()
        if (deleted) {
          host.closeTreeFile(file)
          if (node != null) {
            node.parent?.deleteChild(node)
            EventBus.getDefault().post(ExpandTreeNodeRequestEvent(node.parent ?: node))
          }
          EventBus.getDefault().post(ListProjectFilesRequestEvent())
        }
      }
      .show()
  }

  private fun promptCreate(context: Context, dir: File, node: TreeNode?, directory: Boolean) {
    val binding = LayoutDialogTextInputBinding.inflate(LayoutInflater.from(context))
    binding.name.hint = context.getString(R.string.file_name)
    val titleRes = if (directory) R.string.new_folder else R.string.new_file
    val message = context.getString(R.string.msg_can_contain_slashes) +
      "\n\n" + context.getString(R.string.msg_newfile_dest, dir.absolutePath)

    MaterialAlertDialogBuilder(context)
      .setTitle(titleRes)
      .setMessage(message)
      .setView(binding.root)
      .setCancelable(false)
      .setNegativeButton(android.R.string.cancel, null)
      .setPositiveButton(R.string.text_create) { dialog, _ ->
        dialog.dismiss()
        val raw = binding.name.editText?.text?.toString()?.trim().orEmpty()
        if (raw.isEmpty()) {
          Toast.makeText(context, R.string.msg_invalid_name, Toast.LENGTH_SHORT).show()
          return@setPositiveButton
        }
        val target = File(dir, raw)
        val ok = if (directory) {
          target.mkdirs()
        } else {
          target.parentFile?.mkdirs()
          try {
            target.createNewFile()
          } catch (_: Exception) {
            false
          }
        }
        if (ok) {
          if (!directory) {
            host.openTreeFile(target)
          }
          if (node != null) {
            EventBus.getDefault().post(ExpandTreeNodeRequestEvent(node))
          }
          EventBus.getDefault().post(ListProjectFilesRequestEvent())
        } else {
          Toast.makeText(context, R.string.msg_invalid_name, Toast.LENGTH_SHORT).show()
        }
      }
      .show()
  }

  private fun promptRename(context: Context, file: File, node: TreeNode?) {
    val binding = LayoutDialogTextInputBinding.inflate(LayoutInflater.from(context))
    binding.name.hint = context.getString(R.string.file_name)
    binding.name.editText?.setText(file.name)
    binding.name.editText?.setSelection(file.name.substringBeforeLast('.').length)

    MaterialAlertDialogBuilder(context)
      .setTitle(R.string.rename)
      .setView(binding.root)
      .setCancelable(false)
      .setNegativeButton(android.R.string.cancel, null)
      .setPositiveButton(android.R.string.ok) { dialog, _ ->
        dialog.dismiss()
        val name = binding.name.editText?.text?.toString()?.trim().orEmpty()
        if (name.isEmpty() || name.contains('/')) {
          Toast.makeText(context, R.string.msg_invalid_name, Toast.LENGTH_SHORT).show()
          return@setPositiveButton
        }
        val target = File(file.parentFile, name)
        if (target.exists() || !file.renameTo(target)) {
          Toast.makeText(context, R.string.delete_failed, Toast.LENGTH_SHORT).show()
          return@setPositiveButton
        }
        host.closeTreeFile(file)
        if (target.isFile) {
          host.openTreeFile(target)
        }
        if (node != null) {
          EventBus.getDefault().post(ExpandTreeNodeRequestEvent(node.parent ?: node))
        }
        EventBus.getDefault().post(ListProjectFilesRequestEvent())
      }
      .show()
  }

  private fun openWith(context: Context, file: File) {
    val uri = FileProvider.getUriForFile(
      context,
      "${context.packageName}.fileprovider",
      file
    )
    val intent = Intent(Intent.ACTION_VIEW).apply {
      setDataAndType(uri, contentType(file))
      addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    val chooser = Intent.createChooser(intent, context.getString(R.string.open_with))
    val activities = context.packageManager.queryIntentActivities(intent, PackageManager.MATCH_DEFAULT_ONLY)
    for (info in activities) {
      context.grantUriPermission(
        info.activityInfo.packageName,
        uri,
        Intent.FLAG_GRANT_READ_URI_PERMISSION
      )
    }
    try {
      context.startActivity(chooser)
    } catch (_: Exception) {
      Toast.makeText(context, R.string.open_with, Toast.LENGTH_SHORT).show()
    }
  }

  private fun contentType(file: File): String {
    val name = file.name.lowercase()
    return when {
      name.endsWith(".xml") -> "text/xml"
      name.endsWith(".json") -> "application/json"
      name.endsWith(".png") -> "image/png"
      name.endsWith(".jpg") || name.endsWith(".jpeg") -> "image/jpeg"
      name.endsWith(".apk") -> "application/vnd.android.package-archive"
      else -> "text/plain"
    }
  }

  private fun installApk(context: Context, file: File) {
    val uri = FileProvider.getUriForFile(
      context,
      "${context.packageName}.fileprovider",
      file
    )
    val intent = Intent(Intent.ACTION_VIEW).apply {
      setDataAndType(uri, "application/vnd.android.package-archive")
      addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    try {
      context.startActivity(intent)
    } catch (_: Exception) {
      Toast.makeText(context, R.string.open_with, Toast.LENGTH_SHORT).show()
    }
  }

  private fun deleteRecursively(file: File): Boolean {
    if (file.isDirectory) {
      val children = file.listFiles() ?: return false
      for (child in children) {
        if (!deleteRecursively(child)) {
          return false
        }
      }
    }
    return file.delete()
  }

  private data class EventData(
    val context: Context,
    val file: File,
    val node: TreeNode?
  ) : Event()
}
