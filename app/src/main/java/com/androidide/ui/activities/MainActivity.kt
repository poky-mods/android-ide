package com.androidide.ui.activities

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.DocumentsContract
import android.widget.EditText
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.compose.setContent
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.core.view.WindowCompat
import com.androidide.R
import com.androidide.core.Environment
import com.androidide.core.IdePreferences
import com.androidide.project.ProjectScanner
import com.androidide.project.TemplateProjectCreator
import com.androidide.ui.compose.AndroidIdeTheme
import com.androidide.ui.compose.MainHomeScreen
import com.androidide.ui.compose.TemplateDetailsScreen
import com.androidide.ui.compose.TemplateListScreen
import com.androidide.ui.compose.referenceMainActions
import com.androidide.util.TaskRunner
import com.itsaky.androidide.app.BaseApplication
import com.itsaky.androidide.templates.Template
import org.eclipse.jgit.api.Git
import java.io.File

/** Compose launcher matching AndroidIDE's 3-screen project creation flow. */
class MainActivity : ComponentActivity() {

    companion object {
        const val SCREEN_MAIN = 0
        const val SCREEN_TEMPLATE_LIST = 1
        const val SCREEN_TEMPLATE_DETAILS = 2

        private const val STATE_SCREEN = "main_screen"
        private const val STATE_TEMPLATE_ID = "main_selected_template"
        private const val STATE_CREATING = "main_creating_project"
        private const val STATE_LAST_PROJECT_PROMPTED = "main_last_project_prompted"
    }

    private var screen by mutableIntStateOf(SCREEN_MAIN)
    private var selectedTemplate by mutableStateOf<Template<*>?>(null)
    private var creatingProject by mutableStateOf(false)
    private var lastProjectPrompted = false
    private lateinit var openFolderLauncher: ActivityResultLauncher<Uri?>

    private val backCallback = object : OnBackPressedCallback(false) {
        override fun handleOnBackPressed() {
            if (creatingProject) return
            navigateTo(if (screen == SCREEN_TEMPLATE_DETAILS) SCREEN_TEMPLATE_LIST else SCREEN_MAIN)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        BaseApplication.setInstance(this)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        onBackPressedDispatcher.addCallback(this, backCallback)

        openFolderLauncher = registerForActivityResult(
            ActivityResultContracts.OpenDocumentTree()
        ) { uri -> uri?.let { fromTreeUri(it)?.let(::openProject) } }

        if (savedInstanceState != null) {
            screen = savedInstanceState.getInt(STATE_SCREEN, SCREEN_MAIN)
            creatingProject = savedInstanceState.getBoolean(STATE_CREATING, false)
            lastProjectPrompted = savedInstanceState.getBoolean(STATE_LAST_PROJECT_PROMPTED, false)
            val templateId = savedInstanceState.getString(STATE_TEMPLATE_ID)
            if (templateId != null) {
                selectedTemplate = cachedTemplates().firstOrNull { it.templateId == templateId }
            }
        }
        backCallback.isEnabled = screen != SCREEN_MAIN

        setContent {
            AndroidIdeTheme {
                AnimatedContent(
                    targetState = screen,
                    modifier = Modifier.fillMaxSize(),
                    transitionSpec = {
                        val horizontal = (initialState == SCREEN_TEMPLATE_LIST &&
                                targetState == SCREEN_TEMPLATE_DETAILS) ||
                                (initialState == SCREEN_TEMPLATE_DETAILS &&
                                        targetState == SCREEN_TEMPLATE_LIST)
                        val forward = targetState > initialState
                        if (horizontal) {
                            (slideInHorizontally(tween(250)) { if (forward) it else -it } + fadeIn()) togetherWith
                                    (slideOutHorizontally(tween(250)) { if (forward) -it else it } + fadeOut())
                        } else {
                            (slideInVertically(tween(250)) { if (forward) it else -it } + fadeIn()) togetherWith
                                    (slideOutVertically(tween(250)) { if (forward) -it else it } + fadeOut())
                        }
                    },
                    label = "mainScreens"
                ) { current ->
                    when (current) {
                        SCREEN_MAIN -> MainHomeScreen(referenceMainActions(), ::onMainAction)
                        SCREEN_TEMPLATE_LIST -> TemplateListScreen(
                            templates = cachedTemplates(),
                            onSelect = { template ->
                                selectedTemplate = template
                                navigateTo(SCREEN_TEMPLATE_DETAILS)
                            },
                            onExit = { navigateTo(SCREEN_MAIN) }
                        )
                        else -> selectedTemplate?.let { template ->
                            TemplateDetailsScreen(
                                template = template,
                                creating = creatingProject,
                                onPrevious = { navigateTo(SCREEN_TEMPLATE_LIST) },
                                onCreate = { values -> createProject(template, values) }
                            )
                        }
                    }
                }
            }
        }

        if (savedInstanceState == null) {
            openLastProject()
        }
    }

    private fun cachedTemplates(): List<Template<*>> =
        runCatching { TemplateProjectCreator.templates() }.getOrDefault(emptyList())

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putInt(STATE_SCREEN, screen)
        outState.putString(STATE_TEMPLATE_ID, selectedTemplate?.templateId)
        outState.putBoolean(STATE_CREATING, creatingProject)
        outState.putBoolean(STATE_LAST_PROJECT_PROMPTED, lastProjectPrompted)
    }

    private fun navigateTo(next: Int) {
        screen = next
        backCallback.isEnabled = next != SCREEN_MAIN
    }

    private fun onMainAction(id: Int) {
        when (id) {
            0 -> navigateTo(SCREEN_TEMPLATE_LIST)
            1 -> openFolderLauncher.launch(null)
            2 -> showCloneDialog()
            3 -> Toast.makeText(this, R.string.bottom_empty, Toast.LENGTH_SHORT).show()
            4 -> startActivity(Intent(this, PreferencesActivity::class.java))
            5, 6 -> Toast.makeText(this, R.string.app_name, Toast.LENGTH_SHORT).show()
        }
    }

    private fun createProject(template: Template<*>, values: Map<Int, Any>) {
        if (creatingProject) return
        creatingProject = true
        TaskRunner.run({
            TemplateProjectCreator.create(template, values)
        }, object : TaskRunner.ResultCallback<File> {
            override fun onSuccess(result: File) {
                creatingProject = false
                Toast.makeText(this@MainActivity, R.string.project_created_successfully,
                    Toast.LENGTH_SHORT).show()
                navigateTo(SCREEN_MAIN)
                openProject(result)
            }

            override fun onError(error: Throwable) {
                creatingProject = false
                Toast.makeText(this@MainActivity,
                    error.cause?.message ?: error.message ?: getString(R.string.project_creation_failed),
                    Toast.LENGTH_LONG).show()
            }
        })
    }

    private fun openLastProject() {
        if (lastProjectPrompted) return
        val recent = IdePreferences.getRecentProjects()
        if (recent.isEmpty()) return
        val dir = File(recent[0])
        if (dir.isDirectory()) {
            lastProjectPrompted = true
            AlertDialog.Builder(this)
                .setTitle(R.string.title_confirm_open_project)
                .setMessage(getString(R.string.msg_confirm_open_project, dir.absolutePath))
                .setPositiveButton(R.string.yes) { _, _ -> openProject(dir) }
                .setNegativeButton(R.string.no, null)
                .show()
        }
    }

    private fun openProject(dir: File) {
        if (!ProjectScanner.isAndroidProject(dir)) {
            Toast.makeText(this, R.string.error_not_android_project, Toast.LENGTH_LONG).show()
            return
        }
        IdePreferences.addRecentProject(dir.absolutePath)
        startActivity(Intent(this, EditorActivity::class.java)
            .putExtra(EditorActivity.EXTRA_PROJECT_DIR, dir.absolutePath))
    }

    private fun showCloneDialog() {
        val input = EditText(this).apply {
            hint = getString(R.string.hint_git_url)
            inputType = android.text.InputType.TYPE_CLASS_TEXT or
                    android.text.InputType.TYPE_TEXT_VARIATION_URI
        }
        AlertDialog.Builder(this)
            .setTitle(R.string.git_clone_repo)
            .setView(input)
            .setPositiveButton(R.string.action_clone) { _, _ ->
                val url = input.text.toString().trim().ifEmpty { return@setPositiveButton }
                val normalized = if (url.endsWith(".git")) url else "$url.git"
                Toast.makeText(this, R.string.cloning, Toast.LENGTH_SHORT).show()
                TaskRunner.run({
                    val name = normalized.substringAfterLast('/').substringBeforeLast(".git")
                        .replace(Regex("[^A-Za-z0-9_.-]"), "_")
                    val dir = File(Environment.getProjectsDir(), name.ifEmpty { "cloned_project" })
                    if (dir.exists()) throw IllegalStateException("Directory already exists: ${dir.name}")
                    Git.cloneRepository().setURI(normalized).setDirectory(dir).call().use { dir }
                }, object : TaskRunner.ResultCallback<File> {
                    override fun onSuccess(result: File) = openProject(result)
                    override fun onError(error: Throwable) {
                        Toast.makeText(this@MainActivity, error.message, Toast.LENGTH_LONG).show()
                    }
                })
            }
            .setNegativeButton(android.R.string.cancel, null)
            .show()
    }

    private fun fromTreeUri(uri: Uri): File? {
        // Tree URIs picked from our own SAF provider carry the absolute path as the document id
        // (see IDEDocumentsProvider); the primary external storage provider uses "primary:<path>".
        val docId = runCatching { DocumentsContract.getTreeDocumentId(uri) }.getOrNull()
        when (uri.authority) {
            "$packageName.documents" -> {
                if (!docId.isNullOrEmpty()) return File(docId)
            }
            "com.android.externalstorage.documents" -> {
                if (!docId.isNullOrEmpty()) {
                    val split = docId.split(':', limit = 2)
                    if (split.size == 2 && split[0] == "primary") {
                        return File(android.os.Environment.getExternalStorageDirectory(), split[1])
                    }
                }
            }
        }
        val path = uri.path ?: return null
        val primary = path.indexOf("/document/primary:")
        if (primary >= 0) {
            return File("/storage/emulated/0", path.substring(primary + "/document/primary:".length))
        }
        val tree = path.indexOf("/tree/primary:")
        if (tree >= 0) {
            return File("/storage/emulated/0", path.substring(tree + "/tree/primary:".length))
        }
        return if (path.startsWith("/")) File(path) else null
    }
}
