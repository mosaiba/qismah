package com.example.qismah.presentation.common

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.example.qismah.R
import com.example.qismah.core.phone.SUPPORTED_DIAL_COUNTRIES

/**
 * منتقي دولة رقم الهاتف (المفتاح) — الافتراضي مكتشف من الشريحة.
 * @param region رمز الدولة الحالي (YE) — فارغ يعني تلقائي.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CountryCodeDropdown(
    region: String,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }
    val current = SUPPORTED_DIAL_COUNTRIES.firstOrNull { it.region == region }
    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = !expanded },
        modifier = modifier
    ) {
        OutlinedTextField(
            value = current?.let { "${it.nameAr} (${it.dialCode})" }
                ?: stringResource(R.string.country_auto),
            onValueChange = {},
            readOnly = true,
            label = { Text(stringResource(R.string.country)) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded) },
            modifier = Modifier
                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                .fillMaxWidth()
        )
        ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            DropdownMenuItem(
                text = { Text(stringResource(R.string.country_auto)) },
                onClick = {
                    onSelect("")
                    expanded = false
                }
            )
            SUPPORTED_DIAL_COUNTRIES.forEach { c ->
                DropdownMenuItem(
                    text = { Text("${c.nameAr} (${c.dialCode})") },
                    onClick = {
                        onSelect(c.region)
                        expanded = false
                    }
                )
            }
        }
    }
}
