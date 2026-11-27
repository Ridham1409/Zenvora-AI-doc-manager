package com.zenvora.app.core.util

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zenvora.app.core.designsystem.theme.PrimaryAccent

data class CountryItem(
    val name: String,
    val code: String,
    val flag: String,
    val minLength: Int = 7,
    val maxLength: Int = 12,
    val placeholder: String = "Mobile number"
)

object CountryCodeHelper {
    val defaultCountry = CountryItem("India", "+91", "🇮🇳", 10, 10, "98765 43210")

    val supportedCountries = listOf(
        CountryItem("India", "+91", "🇮🇳", 10, 10, "98765 43210"),
        CountryItem("United States", "+1", "🇺🇸", 10, 10, "202 555 0123"),
        CountryItem("United Kingdom", "+44", "🇬🇧", 10, 11, "7911 123456"),
        CountryItem("United Arab Emirates", "+971", "🇦🇪", 9, 9, "50 123 4567"),
        CountryItem("Canada", "+1", "🇨🇦", 10, 10, "416 555 0123"),
        CountryItem("Australia", "+61", "🇦🇺", 9, 10, "412 345 678"),
        CountryItem("Germany", "+49", "🇩🇪", 10, 11, "151 12345678"),
        CountryItem("Saudi Arabia", "+966", "🇸🇦", 9, 9, "50 123 4567"),
        CountryItem("Singapore", "+65", "🇸🇬", 8, 8, "8123 4567"),
        CountryItem("France", "+33", "🇫🇷", 9, 9, "6 12 34 56 78"),
        CountryItem("New Zealand", "+64", "🇳🇿", 8, 10, "21 123 4567"),
        CountryItem("Qatar", "+974", "🇶🇦", 8, 8, "3312 3456"),
        CountryItem("Kuwait", "+965", "🇰🇼", 8, 8, "9123 4567"),
        CountryItem("Oman", "+968", "🇴🇲", 8, 8, "9123 4567"),
        CountryItem("Bahrain", "+973", "🇧🇭", 8, 8, "3612 3456"),
        CountryItem("Malaysia", "+60", "🇲🇾", 9, 10, "12 345 6789"),
        CountryItem("South Africa", "+27", "🇿🇦", 9, 9, "71 123 4567"),
        CountryItem("Japan", "+81", "🇯🇵", 10, 10, "90 1234 5678"),
        CountryItem("South Korea", "+82", "🇰🇷", 9, 10, "10 1234 5678"),
        CountryItem("Nepal", "+977", "🇳🇵", 10, 10, "984 1234567"),
        CountryItem("Bangladesh", "+880", "🇧🇩", 10, 10, "1712 345678"),
        CountryItem("Sri Lanka", "+94", "🇱🇰", 9, 9, "71 234 5678"),
        CountryItem("Pakistan", "+92", "🇵🇰", 10, 10, "301 2345678"),
        CountryItem("Brazil", "+55", "🇧🇷", 10, 11, "11 91234 5678"),
        CountryItem("Italy", "+39", "🇮🇹", 9, 10, "312 345 6789"),
        CountryItem("Spain", "+34", "🇪🇸", 9, 9, "612 34 56 78"),
        CountryItem("Netherlands", "+31", "🇳🇱", 9, 9, "6 12345678"),
        CountryItem("Switzerland", "+41", "🇨🇭", 9, 9, "78 123 45 67"),
        CountryItem("Sweden", "+46", "🇸🇪", 9, 9, "70 123 45 67"),
        CountryItem("Norway", "+47", "🇳🇴", 8, 8, "412 34 567")
    )

    fun findCountryByCode(code: String): CountryItem {
        val cleanCode = if (code.startsWith("+")) code else "+$code"
        return supportedCountries.firstOrNull { it.code == cleanCode } ?: defaultCountry
    }
}

@Composable
fun CountryPickerDialog(
    selectedCountry: CountryItem,
    onCountrySelected: (CountryItem) -> Unit,
    onDismissRequest: () -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    val filteredCountries = remember(searchQuery) {
        if (searchQuery.isBlank()) {
            CountryCodeHelper.supportedCountries
        } else {
            val q = searchQuery.trim().lowercase()
            CountryCodeHelper.supportedCountries.filter {
                it.name.lowercase().contains(q) || it.code.contains(q)
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismissRequest,
        shape = RoundedCornerShape(24.dp),
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Select Country",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                IconButton(onClick = onDismissRequest) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Close",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search country or code...", fontSize = 13.sp) },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = PrimaryAccent,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(12.dp))

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 350.dp)
                ) {
                    items(filteredCountries, key = { it.name + it.code }) { country ->
                        val isSelected = country.name == selectedCountry.name
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (isSelected) PrimaryAccent.copy(alpha = 0.12f) else MaterialTheme.colorScheme.surface,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onCountrySelected(country)
                                    onDismissRequest()
                                }
                                .padding(vertical = 2.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(text = country.flag, fontSize = 20.sp)
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(
                                    text = country.name,
                                    fontSize = 14.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isSelected) PrimaryAccent else MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = country.code,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (isSelected) PrimaryAccent else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {}
    )
}
