package com.androidide.ui.activities

import android.content.Intent
import android.net.Uri
import android.view.LayoutInflater
import android.widget.ScrollView
import android.widget.TextView
import android.os.Bundle
import android.provider.DocumentsContract
import android.view.Menu
import android.view.MenuItem
import android.view.View
import android.widget.EditText
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.view.ViewCompat
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.LinearLayoutManager
import com.androidide.R
import com.androidide.core.Environment
import com.androidide.core.IdePreferences
import com.androidide.databinding.ActivityMainBinding
import com.androidide.databinding.ScreenMainHomeBinding
import com.androidide.databinding.ScreenTemplateDetailsBinding
import com.androidide.databinding.ScreenTemplateListBinding
import com.androidide.project.ProjectScanner
import com.androidide.project.TemplateProjectCreator
import com.androidide.ui.adapters.MainActionAdapter
import com.androidide.ui.adapters.ProjectListAdapter
import com.androidide.ui.adapters.TemplateListAdapter
import com.androidide.ui.adapters.TemplateParamsAdapter
import com.androidide.util.TaskRunner
import com.itsaky.androidide.app.BaseApplication
import com.itsaky.androidide.templates.EnumParameter
import com.itsaky.androidide.templates.Template
import org.eclipse.jgit.api.Git
import java.io.File

/** XML launcher matching AndroidIDE's 3-screen project creation flow. */
class MainActivity : BaseIdeActivity() {

    private lateinit var binding: ActivityMainBinding
    private lateinit var homeBinding: ScreenMainHomeBinding
    private lateinit var listBinding: ScreenTemplateListBinding
    private lateinit var detailsBinding: ScreenTemplateDetailsBinding
    private lateinit var openFolderLauncher: ActivityResultLauncher<Uri?>
    private lateinit var templateListAdapter: TemplateListAdapter
    private lateinit var recentAdapter: ProjectListAdapter

    private var screen = SCREEN_MAIN
    private var selectedTemplate: Template<*>? = null
    private var creatingProject = false
    private var lastProjectPrompted = false
    private val formValues = mutableMapOf<Int, Any>()
    private val formObservers = mutableMapOf<com.itsaky.androidide.templates.Parameter<*>, com.itsaky.androidide.templates.Parameter.Observer<*>>()

    private val backCallback = object : OnBackPressedCallback(false) {
        override fun handleOnBackPressed() {
            if (creatingProject) return
            navigateTo(if (screen == SCREEN_TEMPLATE_DETAILS) SCREEN_TEMPLATE_LIST else SCREEN_MAIN)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        BaseApplication.setInstance(this)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)
        homeBinding = ScreenMainHomeBinding.bind(binding.root.findViewById(R.id.screen_home))
        listBinding = ScreenTemplateListBinding.bind(binding.root.findViewById(R.id.screen_template_list))
        detailsBinding = ScreenTemplateDetailsBinding.bind(binding.root.findViewById(R.id.screen_template_details))
        setSupportActionBar(binding.mainToolbar)
        onBackPressedDispatcher.addCallback(this, backCallback)

        openFolderLauncher = registerForActivityResult(
            ActivityResultContracts.OpenDocumentTree()
        ) { uri -> uri?.let { fromTreeUri(it)?.let(::openProject) } }

        homeBinding.homeActions.layoutManager = LinearLayoutManager(this)
        homeBinding.homeActions.adapter = MainActionAdapter(::onMainAction)
        recentAdapter = ProjectListAdapter { openProject(it) }
        homeBinding.homeRecentProjects.layoutManager = LinearLayoutManager(this)
        homeBinding.homeRecentProjects.adapter = recentAdapter
        refreshRecentProjects()

        val spanCount = when {
            resources.configuration.screenWidthDp >= 960 -> 4
            resources.configuration.screenWidthDp >= 600 -> 3
            else -> 2
        }
        templateListAdapter = TemplateListAdapter { template ->
            selectedTemplate = template
            initializeFormValues(template)
            bindTemplateDetails(template)
            navigateTo(SCREEN_TEMPLATE_DETAILS)
        }
        listBinding.templateGrid.layoutManager = GridLayoutManager(this, spanCount)
        listBinding.templateGrid.adapter = templateListAdapter
        templateListAdapter.submitTemplates(cachedTemplates())

        detailsBinding.buttonPrevious.setOnClickListener {
            navigateTo(SCREEN_TEMPLATE_LIST)
        }
        detailsBinding.buttonCreate.setOnClickListener {
            selectedTemplate?.let(::createProject)
        }

        if (savedInstanceState != null) {
            screen = savedInstanceState.getInt(STATE_SCREEN, SCREEN_MAIN)
            creatingProject = savedInstanceState.getBoolean(STATE_CREATING, false)
            lastProjectPrompted = savedInstanceState.getBoolean(STATE_LAST_PROJECT_PROMPTED, false)
            val templateId = savedInstanceState.getString(STATE_TEMPLATE_ID)
            if (templateId != null) {
                selectedTemplate = cachedTemplates().firstOrNull { it.templateId == templateId }
            }
            selectedTemplate?.let { template ->
                initializeFormValues(template)
                restoreFormValues(template, savedInstanceState)
                bindTemplateDetails(template)
            }
        }

        if (screen == SCREEN_TEMPLATE_DETAILS && selectedTemplate == null) {
            screen = SCREEN_TEMPLATE_LIST
        }
        showScreen(screen, animate = false)
        if (savedInstanceState == null) {
            openLastProject()
        }
    }

    private fun cachedTemplates(): List<Template<*>> =
        runCatching { TemplateProjectCreator.templates() }.getOrDefault(emptyList())

    private fun initializeFormValues(template: Template<*>) {
        formObservers.forEach { (param, observer) ->
            @Suppress("UNCHECKED_CAST")
            (param as com.itsaky.androidide.templates.Parameter<Any>)
                .removeObserver(observer as com.itsaky.androidide.templates.Parameter.Observer<Any>)
        }
        formObservers.clear()
        formValues.clear()
        // Honor the template engine's pre-view hooks (e.g. unique default project name).
        template.parameters.forEach { it.beforeCreateView() }
        template.parameters.forEachIndexed { index, param ->
            param.value?.let { formValues[param.name] = it }
            val observer = com.itsaky.androidide.templates.Parameter.Observer<Any> { updated ->
                if (formValues[param.name] != updated.value) {
                    formValues[param.name] = updated.value
                    if (screen == SCREEN_TEMPLATE_DETAILS) {
                        detailsBinding.templateParams.adapter?.notifyItemChanged(index)
                    }
                }
            }
            @Suppress("UNCHECKED_CAST")
            (param as com.itsaky.androidide.templates.Parameter<Any>).observe(observer)
            formObservers[param] = observer
        }
    }

    private fun bindTemplateDetails(template: Template<*>) {
        detailsBinding.templateParams.adapter = TemplateParamsAdapter(template.parameters, formValues)
            .apply { enabled = !creatingProject }
        detailsBinding.creatingProgress.visibility = if (creatingProject) View.VISIBLE else View.GONE
        detailsBinding.buttonPrevious.isEnabled = !creatingProject
        detailsBinding.buttonCreate.isEnabled = !creatingProject
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putInt(STATE_SCREEN, screen)
        outState.putString(STATE_TEMPLATE_ID, selectedTemplate?.templateId)
        outState.putBoolean(STATE_CREATING, creatingProject)
        outState.putBoolean(STATE_LAST_PROJECT_PROMPTED, lastProjectPrompted)
        selectedTemplate?.parameters?.forEach { param ->
            val value = formValues[param.name] ?: return@forEach
            val encoded = when (value) {
                is Enum<*> -> "enum:${value.name}"
                is Boolean -> "bool:$value"
                else -> "str:$value"
            }
            outState.putString("$STATE_FORM_PREFIX${param.name}", encoded)
        }
    }

    private fun restoreFormValues(template: Template<*>, state: Bundle) {
        template.parameters.forEach { param ->
            val encoded = state.getString("$STATE_FORM_PREFIX${param.name}") ?: return@forEach
            val restored = when {
                encoded.startsWith("enum:") -> {
                    val name = encoded.removePrefix("enum:")
                    @Suppress("UNCHECKED_CAST")
                    (param as? EnumParameter<*>)?.value?.javaClass?.enumConstants
                        ?.firstOrNull { (it as Enum<*>).name == name }
                }
                encoded.startsWith("bool:") -> encoded.removePrefix("bool:").toBooleanStrictOrNull()
                encoded.startsWith("str:") -> encoded.removePrefix("str:")
                else -> encoded
            }
            if (restored != null) formValues[param.name] = restored
        }
    }

    override fun onCreateOptionsMenu(menu: Menu): Boolean {
        menuInflater.inflate(R.menu.menu_main, menu)
        return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean = when (item.itemId) {
        R.id.menu_sdk_manager -> {
            startActivity(Intent(this, SdkManagerActivity::class.java))
            true
        }
        R.id.menu_preferences -> {
            startActivity(Intent(this, PreferencesActivity::class.java))
            true
        }
        else -> super.onOptionsItemSelected(item)
    }

    private fun showScreen(next: Int, animate: Boolean = true) {
        screen = next
        backCallback.isEnabled = next != SCREEN_MAIN
        val views = listOf(homeBinding.root, listBinding.root, detailsBinding.root)
        val target = views[next]
        views.forEachIndexed { index, view ->
            if (index == next) {
                view.visibility = View.VISIBLE
            } else {
                view.visibility = View.GONE
                ViewCompat.animate(view).cancel()
            }
        }
        when (next) {
            SCREEN_MAIN -> {
                binding.mainToolbar.title = getString(R.string.app_name)
                binding.mainToolbar.navigationIcon = null
                refreshRecentProjects()
            }
            SCREEN_TEMPLATE_LIST -> {
                binding.mainToolbar.title = getString(R.string.new_project)
                binding.mainToolbar.setNavigationIcon(R.drawable.ic_arrow_back)
                binding.mainToolbar.navigationIcon?.setTint(
                    androidx.core.content.ContextCompat.getColor(this, R.color.text_primary)
                )
                binding.mainToolbar.setNavigationOnClickListener { navigateTo(SCREEN_MAIN) }
            }
            else -> {
                binding.mainToolbar.title =
                    getString(selectedTemplate?.templateName ?: R.string.create_project)
                binding.mainToolbar.setNavigationIcon(R.drawable.ic_arrow_back)
                binding.mainToolbar.navigationIcon?.setTint(
                    androidx.core.content.ContextCompat.getColor(this, R.color.text_primary)
                )
                binding.mainToolbar.setNavigationOnClickListener {
                    if (!creatingProject) navigateTo(SCREEN_TEMPLATE_LIST)
                }
            }
        }
        if (animate) {
            target.alpha = 0f
            target.translationY = 16f
            ViewCompat.animate(target)
                .alpha(1f)
                .translationY(0f)
                .setDuration(200L)
                .start()
        } else {
            target.alpha = 1f
            target.translationY = 0f
        }
    }

    private fun navigateTo(next: Int) {
        if (creatingProject) return
        showScreen(next)
    }

    private fun refreshRecentProjects() {
        val files = IdePreferences.getRecentProjects().map(::File).filter { it.isDirectory }
        recentAdapter.setProjects(files)
        homeBinding.homeNoRecent.visibility = if (files.isEmpty()) View.VISIBLE else View.GONE
    }

    private fun onMainAction(id: Int) {
        when (id) {
            0 -> navigateTo(SCREEN_TEMPLATE_LIST)
            1 -> openFolderLauncher.launch(null)
            2 -> showCloneDialog()
             3 -> showTerminalDialog()
             7 -> startActivity(Intent(this, SdkManagerActivity::class.java))
             4 -> startActivity(Intent(this, PreferencesActivity::class.java))
            5 -> openUrl(R.string.url_donate)
            6 -> openUrl(R.string.url_docs)
        }
    }

    private fun openUrl(urlRes: Int) {
        try {
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(getString(urlRes))))
        } catch (_: Exception) {
            Toast.makeText(this, R.string.msg_no_browser, Toast.LENGTH_SHORT).show()
        }
    }

    /** Working shell dialog so the home screen's Terminal shortcut is functional. */
    private fun showTerminalDialog() {
        val view = LayoutInflater.from(this).inflate(R.layout.dialog_terminal, null)
        val output = view.findViewById<TextView>(R.id.dialog_terminal_output)
        val scroll = view.findViewById<ScrollView>(R.id.dialog_terminal_scroll)
        val input = view.findViewById<EditText>(R.id.dialog_terminal_input)

        fun runCommand() {
            val command = input.text.toString().trim()
            if (command.isEmpty()) return
            input.setText("")
            output.append("$ $command\n")
            val cwd = Environment.getHome()
            TaskRunner.run({
                val shell = if (IdePreferences.isUseSystemShell()) "/system/bin/sh" else "/system/bin/mksh"
                val process = ProcessBuilder(shell, "-c", command)
                    .directory(cwd)
                    .redirectErrorStream(true)
                    .start()
                val sb = StringBuilder()
                process.inputStream.bufferedReader().useLines { lines ->
                    lines.forEach { sb.append(it).append('\n') }
                }
                process.waitFor()
                sb.toString()
            }, object : TaskRunner.ResultCallback<String> {
                override fun onSuccess(result: String) {
                    output.append(result)
                    scroll.post { scroll.fullScroll(View.FOCUS_DOWN) }
                }

                override fun onError(error: Throwable) {
                    output.append(error.message ?: error.toString())
                    output.append("\n")
                    scroll.post { scroll.fullScroll(View.FOCUS_DOWN) }
                }
            })
        }

        view.findViewById<View>(R.id.dialog_terminal_run).setOnClickListener { runCommand() }
        input.setOnEditorActionListener { _, _, event ->
            val enter = event != null && event.keyCode == android.view.KeyEvent.KEYCODE_ENTER &&
                event.action == android.view.KeyEvent.ACTION_DOWN
            if (enter) {
                runCommand()
                true
            } else {
                false
            }
        }
        MaterialAlertDialogBuilder(this)
            .setView(view)
            .setPositiveButton(android.R.string.ok, null)
            .show()
    }

    private fun createProject(template: Template<*>) {
        if (creatingProject) return
        creatingProject = true
        bindTemplateDetails(template)
        TaskRunner.run({
            TemplateProjectCreator.create(template, formValues.toMap())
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
                bindTemplateDetails(template)
                Toast.makeText(this@MainActivity,
                    error.cause?.message ?: error.message ?: getString(R.string.project_creation_failed),
                    Toast.LENGTH_LONG).show()
            }
        })
    }

    private fun openLastProject() {
        if (lastProjectPrompted || !IdePreferences.isOpenLastProject()) return
        val recent = IdePreferences.getRecentProjects()
        if (recent.isEmpty()) return
        val dir = File(recent[0])
        if (dir.isDirectory()) {
            lastProjectPrompted = true
            if (!IdePreferences.isConfirmProjectOpen()) {
                openProject(dir)
                return
            }
            MaterialAlertDialogBuilder(this)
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
        MaterialAlertDialogBuilder(this)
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

    private companion object {
        const val SCREEN_MAIN = 0
        const val SCREEN_TEMPLATE_LIST = 1
        const val SCREEN_TEMPLATE_DETAILS = 2

        const val STATE_SCREEN = "main_screen"
        const val STATE_TEMPLATE_ID = "main_selected_template"
        const val STATE_CREATING = "main_creating_project"
        const val STATE_LAST_PROJECT_PROMPTED = "main_last_project_prompted"
        const val STATE_FORM_PREFIX = "main_form_"
    }
}
