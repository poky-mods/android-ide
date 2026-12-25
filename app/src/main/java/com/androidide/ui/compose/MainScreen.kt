package com.androidide.ui.compose

import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.painter.Painter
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

@Composable
fun MainHomeScreen(actions: List<MainAction>, onAction: (Int) -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().padding(horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.height(72.dp))
        Image(
            painter = painterResource(R.drawable.ic_launcher_main),
            contentDescription = null,
            modifier = Modifier.size(50.dp).clip(RoundedCornerShape(12.dp))
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = stringResource(R.string.get_started),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = stringResource(R.string.msg_create_new_project_greeting),
            style = MaterialTheme.typography.bodyMedium
        )
        Spacer(Modifier.height(16.dp))
        LazyColumn(modifier = Modifier.fillMaxSize()) {
            items(actions, key = { it.id }) { action ->
                TextButton(
                    onClick = { onAction(action.id) },
                    modifier = Modifier.fillMaxWidth().height(56.dp),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ActionIcon(action.icon)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = stringResource(action.labelRes),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun TemplateListScreen(
    templates: List<Template<*>>,
    onSelect: (Template<*>) -> Unit,
    onExit: () -> Unit
) {
    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        Text(
            text = stringResource(R.string.new_project),
            style = MaterialTheme.typography.titleLarge
        )
        Spacer(Modifier.height(16.dp))
        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(templates.chunked(3)) { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    for (template in row) {
                        TemplateCard(template, Modifier.weight(1f), onSelect)
                    }
                }
            }
        }
        OutlinedButton(onClick = onExit, modifier = Modifier.padding(top = 8.dp)) {
            Text(stringResource(R.string.exit))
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
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier.padding(8.dp).fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Image(
                painter = painterResource(template.thumb),
                contentDescription = null,
                modifier = Modifier.size(width = 100.dp, height = 140.dp).clip(RoundedCornerShape(8.dp))
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = stringResource(template.templateName),
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center,
                maxLines = 2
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
    val values = remember(template) {
        mutableStateMapOf<Int, Any>().apply {
            template.parameters.forEach { param ->
                param.value?.let { value -> put(param.name, value) }
            }
        }
    }
    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        if (creating) {
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
        }
        Text(
            text = stringResource(template.templateName),
            style = MaterialTheme.typography.titleLarge
        )
        Spacer(Modifier.height(16.dp))
        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(template.parameters.toList()) { param ->
                ParameterField(param, values[param.name], creating) { values[param.name] = it }
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            OutlinedButton(onClick = onPrevious, enabled = !creating) {
                Text(stringResource(R.string.previous))
            }
            Button(onClick = { onCreate(values.toMap()) }, enabled = !creating) {
                Text(stringResource(R.string.create_project))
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
        is BooleanParameter -> Row(
            modifier = Modifier.fillMaxWidth(),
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

        is EnumParameter<*> -> {
            val constants = param.value?.javaClass?.enumConstants?.toList().orEmpty()
            @Suppress("UNCHECKED_CAST")
            val display = param.displayName as? ((Any) -> String)?
            var expanded by remember { mutableStateOf(false) }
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
