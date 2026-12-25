package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AppConstants
import com.example.data.BusinessLogic
import com.example.data.PaperRate
import com.example.ui.AppUiState
import com.example.ui.theme.AmberGold
import com.example.ui.theme.EmeraldDark
import com.example.ui.theme.EmeraldGreen
import com.example.ui.theme.OrangeDiff
import com.example.ui.theme.OrangeDiffBorder
import com.example.ui.theme.RoyalNavy
import com.example.ui.theme.SlateBorder
import com.example.ui.theme.SlateText
import com.example.ui.theme.paperCategoryColor

@Composable
fun RatesScreen(
    state: AppUiState,
    onSaveRates: (List<PaperRate>) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    val draftRates = remember { mutableStateListOf<PaperRate>() }

    LaunchedEffect(state.db.paperRates) {
        draftRates.clear()
        draftRates.addAll(state.db.paperRates)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Toggle Button matching v32
        item {
            Button(
                onClick = { expanded = !expanded },
                colors = ButtonDefaults.buttonColors(
                    containerColor = AmberGold,
                    contentColor = SlateText
                ),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp)
                    .testTag("toggle_rates_button")
            ) {
                Text(
                    text = "₹ પેપરના દર લખો / જુઓ",
                    fontSize = 17.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }

        item {
            AnimatedVisibility(visible = expanded) {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    border = BorderStroke(1.dp, SlateBorder)
                ) {
                    Column {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(RoyalNavy)
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("પેપરના દર અને સર્વિસ ચાર્જ", color = Color.White, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    "ફક્ત પેપરનો દર અને કુલ બિલ લખો. સર્વિસ ચાર્જ આપોઆપ ગણાશે.",
                                    color = Color(0xFFDBEAFE),
                                    fontSize = 11.sp
                                )
                            }
                            Button(
                                onClick = { onSaveRates(draftRates.toList()) },
                                colors = ButtonDefaults.buttonColors(containerColor = EmeraldGreen),
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("save_rates_button")
                            ) {
                                Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("સેવ", fontWeight = FontWeight.Bold)
                            }
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                        ) {
                            Column(modifier = Modifier.padding(8.dp)) {
                                // Header row
                                Row(
                                    modifier = Modifier
                                        .background(Color(0xFFF1F5F9))
                                        .padding(vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("પેપર", fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.width(60.dp).padding(start = 6.dp))
                                    AppConstants.DAY_LABELS_SHORT.forEach { d ->
                                        Text(d, fontSize = 11.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, modifier = Modifier.width(58.dp))
                                    }
                                    Text("💰 કુલ બિલ", fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, color = RoyalNavy, textAlign = TextAlign.Center, modifier = Modifier.width(74.dp))
                                    Text("સર્વિસ (Auto)", fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, color = EmeraldDark, textAlign = TextAlign.Center, modifier = Modifier.width(74.dp))
                                }

                                draftRates.forEachIndexed { idx, rate ->
                                    // Determine baseline mode price to highlight differing weekday rates in orange
                                    val freq = rate.rates.values.groupingBy { it }.eachCount()
                                    val baseRate = freq.maxByOrNull { it.value }?.key ?: 0.0
                                    val autoSvc = BusinessLogic.computeAutoServiceCharge(rate)

                                    HorizontalDivider(color = SlateBorder.copy(alpha = 0.5f))
                                    Row(
                                        modifier = Modifier.padding(vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = rate.category,
                                            color = paperCategoryColor(rate.category),
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 13.sp,
                                            modifier = Modifier.width(60.dp).padding(start = 6.dp)
                                        )
                                        AppConstants.WEEK_DAYS_ORDERED.forEach { dayName ->
                                            val value = rate.rateFor(dayName)
                                            val isDiff = value != baseRate
                                            OutlinedTextField(
                                                value = BusinessLogic.formatNumberCompact(value),
                                                onValueChange = { raw ->
                                                    val parsed = raw.toDoubleOrNull() ?: 0.0
                                                    draftRates[idx] = rate.copy(
                                                        rates = rate.rates + (dayName to parsed)
                                                    )
                                                },
                                                singleLine = true,
                                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                                colors = OutlinedTextFieldDefaults.colors(
                                                    focusedContainerColor = if (isDiff) OrangeDiff else Color.White,
                                                    unfocusedContainerColor = if (isDiff) OrangeDiff else Color.White,
                                                    focusedTextColor = if (isDiff) Color.White else SlateText,
                                                    unfocusedTextColor = if (isDiff) Color.White else SlateText,
                                                    focusedBorderColor = if (isDiff) OrangeDiffBorder else SlateBorder,
                                                    unfocusedBorderColor = if (isDiff) OrangeDiffBorder else SlateBorder
                                                ),
                                                shape = RoundedCornerShape(8.dp),
                                                modifier = Modifier
                                                    .width(58.dp)
                                                    .padding(horizontal = 2.dp)
                                            )
                                        }
                                        OutlinedTextField(
                                            value = BusinessLogic.formatNumberCompact(rate.monthlyMax),
                                            onValueChange = { raw ->
                                                val parsed = raw.toDoubleOrNull() ?: 0.0
                                                draftRates[idx] = rate.copy(monthlyMax = parsed)
                                            },
                                            singleLine = true,
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                            shape = RoundedCornerShape(8.dp),
                                            modifier = Modifier
                                                .width(74.dp)
                                                .padding(horizontal = 3.dp)
                                        )
                                        OutlinedTextField(
                                            value = BusinessLogic.formatNumberCompact(autoSvc),
                                            onValueChange = {},
                                            readOnly = true,
                                            singleLine = true,
                                            colors = OutlinedTextFieldDefaults.colors(
                                                unfocusedContainerColor = Color(0xFFF1F5F9),
                                                focusedContainerColor = Color(0xFFF1F5F9)
                                            ),
                                            shape = RoundedCornerShape(8.dp),
                                            modifier = Modifier
                                                .width(74.dp)
                                                .padding(horizontal = 3.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }
}
