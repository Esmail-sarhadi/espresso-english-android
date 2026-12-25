package ir.esmail.espresso.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import ir.esmail.espresso.data.OnlineTranslator
import ir.esmail.espresso.ui.theme.espresso

@Composable
fun LanguagePicker(label: String, code: String, allowAuto: Boolean = false, modifier: Modifier = Modifier, onSelect: (String) -> Unit) {
    var open by remember { mutableStateOf(false) }
    var search by rememberSaveable { mutableStateOf("") }
    OutlinedButton(onClick = { search = ""; open = true }, modifier = modifier, colors = ButtonDefaults.outlinedButtonColors(contentColor = espresso.textPrimary)) {
        Column {
            Text(label, style = MaterialTheme.typography.labelSmall, color = espresso.textTertiary)
            Text(OnlineTranslator.languageName(code), style = MaterialTheme.typography.labelLarge)
        }
    }
    if (open) {
        val options = (if (allowAuto) listOf("auto" to "تشخیص خودکار") else emptyList()) + OnlineTranslator.languages
        AlertDialog(
            onDismissRequest = { open = false },
            title = { Text(label) },
            containerColor = espresso.surface,
            text = {
                Column {
                    OutlinedTextField(value = search, onValueChange = { search = it }, label = { Text("جستجوی زبان یا کد آن") }, singleLine = true)
                    Spacer(Modifier.height(8.dp))
                    LazyColumn(Modifier.heightIn(max = 340.dp)) {
                        items(options.filter { search.isBlank() || it.first.contains(search, true) || it.second.contains(search, true) }, key = { it.first }) { (value, name) ->
                            Text("$name · $value", color = if (value == code) espresso.accent else espresso.textPrimary,
                                modifier = Modifier.fillMaxWidth().clickable { onSelect(value); open = false }.padding(vertical = 14.dp))
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { open = false }) { Text("بستن") } },
        )
    }
}
