package com.androidide.ui.compose

import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.mapSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.androidide.R
import com.itsaky.androidide.templates.BooleanParameter
import com.itsaky.androidide.templates.EnumParameter
import com.itsaky.androidide.templates.Parameter
import com.itsaky.androidide.templates.StringParameter
import com.itsaky.androidide.templates.Template

data class MainAction(val id: Int, val labelRes: Int, val icon: Any)

fun referenceMainActions(): List<MainAction> = listOf(
    MainAction(0, R.string.create_project, R.drawable.ic_add),
    MainAction(1, R.string.msg_open_existing_project, R.drawable.ic_folder),
    MainAction(2, R.string.git_clone_repo, R.drawable.ic_git),
    MainAction(3, R.string.title_terminal, R.drawable.ic_terminal),
    MainAction(4, R.string.msg_preferences, R.drawable.ic_settings),
    MainAction(5, R.string.btn_donate, R.drawable.ic_heart),
    MainAction(6, R.string.btn_docs, R.drawable.ic_docs)
)

@Composable
private fun ActionIcon(icon: Any) {
    when (icon) {
        is ImageVector -> Icon(icon, contentDescription = null, modifier = Modifier.size(24.dp))
        is Int -> Icon(painterResource(icon), contentDescription = null, modifier = Modifier.size(24.dp))
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainHomeScreen(actions: List<MainAction>, onAction: (Int) -> Unit) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Image(
                            painter = painterResource(R.drawable.ic_launcher_main),
                            contentDescription = null,
                            modifier = Modifier.size(28.dp).clip(RoundedCornerShape(8.dp))
                        )
                        Spacer(Modifier.width(12.dp))
                        Text(stringResource(R.string.app_name), style = MaterialTheme.typography.titleLarge)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    titleContentColor = MaterialTheme.colorScheme.onSurface
                )
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            item {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.size(72.dp)
                    ) {
                        Image(
                            painter = painterResource(R.drawable.ic_launcher_main),
                            contentDescription = null,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = stringResource(R.string.get_started),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = stringResource(R.string.msg_create_new_project_greeting),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(12.dp))
                }
            }
            items(actions, key = { it.id }) { action ->
                Card(
                    modifier = Modifier.fillMaxWidth().clickable { onAction(action.id) },
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                            contentColor = MaterialTheme.colorScheme.primary
                        ) {
                            BoxIcon(action.icon)
                        }
                        Spacer(Modifier.width(14.dp))
                        Text(
                            text = stringResource(action.labelRes),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f)
                        )
                        Icon(
                            Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BoxIcon(icon: Any) {
    androidx.compose.foundation.layout.Box(
        modifier = Modifier.padding(10.dp),
        contentAlignment = Alignment.Center
    ) {
        ActionIcon(icon)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TemplateListScreen(
    templates: List<Template<*>>,
    onSelect: (Template<*>) -> Unit,
    onExit: () -> Unit
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.new_project)) },
                navigationIcon = {
                    IconButton(onClick = onExit) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    titleContentColor = MaterialTheme.colorScheme.onSurface
                )
            )
        }
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding).padding(16.dp)) {
            Text(
                text = stringResource(R.string.msg_create_new_project_greeting),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(16.dp))
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(templates.chunked(3), key = { row -> row.joinToString { it.templateId } }) { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        for (template in row) {
                            TemplateCard(template, Modifier.weight(1f), onSelect)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TemplateCard(
    template: Template<*>,
    modifier: Modifier,
    onSelect: (Template<*>) -> Unit
) {
    Card(
        modifier = modifier.clickable { onSelect(template) },
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier = Modifier.padding(10.dp).fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Image(
                painter = painterResource(template.thumb),
                contentDescription = null,
                modifier = Modifier.fillMaxWidth().height(130.dp).clip(RoundedCornerShape(10.dp))
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = stringResource(template.templateName),
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Medium,
                textAlign = TextAlign.Center,
                maxLines = 2,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TemplateDetailsScreen(
    template: Template<*>,
    creating: Boolean,
    onPrevious: () -> Unit,
    onCreate: (Map<Int, Any>) -> Unit
) {
    val valuesSaver = remember(template) {
        mapSaver(
            save = { map ->
                map.entries.associate { (key, value) ->
                    key.toString() to when (value) {
                        is Enum<*> -> "enum:${value.name}"
                        is Boolean -> "bool:$value"
                        is String -> "str:$value"
                        else -> "raw:$value"
                    }
                }
            },
            restore = { saved ->
                mutableStateMapOf<Int, Any>().apply {
                    template.parameters.forEach { param ->
                        val encoded: String? = saved[param.name.toString()]?.toString()
                        val restored = if (encoded == null) {
                            null
                        } else when {
                            encoded.startsWith("enum:") -> {
                                val name = encoded.removePrefix("enum:")
                                @Suppress("UNCHECKED_CAST")
                                (param as? EnumParameter<*>)?.value?.javaClass?.enumConstants
                                    ?.firstOrNull { (it as Enum<*>).name == name }
                            }
                            encoded.startsWith("bool:") ->
                                encoded.removePrefix("bool:").toBooleanStrictOrNull()
                            encoded.startsWith("str:") -> encoded.removePrefix("str:")
                            else -> encoded.removePrefix("raw:")
                        }
                        put(param.name, restored ?: param.value ?: "")
                    }
                }
            }
        )
    }
    val values = rememberSaveable(template.templateId, saver = valuesSaver) {
        mutableStateMapOf<Int, Any>().apply {
            template.parameters.forEach { param ->
                param.value?.let { value -> put(param.name, value) }
            }
        }
    }
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(template.templateName)) },
                navigationIcon = {
                    IconButton(onClick = onPrevious, enabled = !creating) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    titleContentColor = MaterialTheme.colorScheme.onSurface
                )
            )
        },
        bottomBar = {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shadowElevation = 4.dp
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedButton(
                        onClick = onPrevious,
                        enabled = !creating,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(stringResource(R.string.previous))
                    }
                    Button(
                        onClick = { onCreate(values.toMap()) },
                        enabled = !creating,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(stringResource(R.string.create_project))
                    }
                }
            }
        }
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            if (creating) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }
            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                items(template.parameters.toList(), key = { it.name }) { param ->
                    ParameterField(param, values[param.name], creating) { values[param.name] = it }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ParameterField(
    param: Parameter<*>,
    current: Any?,
    enabled: Boolean,
    onValue: (Any) -> Unit
) {
    val label = stringResource(param.name)
    when (param) {
        is BooleanParameter -> Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                Switch(
                    checked = (current as? Boolean) ?: (param.value as? Boolean ?: false),
                    onCheckedChange = { onValue(it) },
                    enabled = enabled
                )
            }
        }

        is EnumParameter<*> -> {
            val constants = param.value?.javaClass?.enumConstants?.toList().orEmpty()
            @Suppress("UNCHECKED_CAST")
            val display = param.displayName as? ((Any) -> String)?
            var expanded by rememberSaveable { mutableStateOf(false) }
            val selected = current ?: param.value
            ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = !expanded }) {
                OutlinedTextField(
                    value = display?.invoke(selected) ?: selected.toString(),
                    onValueChange = {},
                    readOnly = true,
                    label = { Text(label) },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded) },
                    modifier = Modifier.menuAnchor().fillMaxWidth(),
                    enabled = enabled
                )
                ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                    for (constant in constants) {
                        DropdownMenuItem(
                            text = { Text(display?.invoke(constant) ?: constant.toString()) },
                            onClick = {
                                onValue(constant)
                                expanded = false
                            }
                        )
                    }
                }
            }
        }

        is StringParameter -> OutlinedTextField(
            value = (current as? String) ?: (param.value as? String ?: ""),
            onValueChange = onValue,
            label = { Text(label) },
            modifier = Modifier.fillMaxWidth(),
            enabled = enabled,
            singleLine = true
        )

        else -> OutlinedTextField(
            value = current?.toString() ?: param.value?.toString() ?: "",
            onValueChange = onValue,
            label = { Text(label) },
            modifier = Modifier.fillMaxWidth(),
            enabled = enabled,
            singleLine = true
        )
    }
}
