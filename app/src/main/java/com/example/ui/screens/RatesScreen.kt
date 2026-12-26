package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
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
        contentPadding = PaddingValues(10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Toggle button — rates stay hidden until tapped
        item {
            Button(
                onClick = { expanded = !expanded },
                colors = ButtonDefaults.buttonColors(
                    containerColor = AmberGold,
                    contentColor = SlateText
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp)
                    .testTag("toggle_rates_button")
            ) {
                Text(
                    text = "₹ પેપરના દર લખો / જુઓ",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                Spacer(modifier = Modifier.width(6.dp))
                Icon(
                    imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        item {
            AnimatedVisibility(visible = expanded) {
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    border = BorderStroke(1.5.dp, SlateBorder)
                ) {
                    Column {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(RoyalNavy)
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "પેપરના દર અને સર્વિસ ચાર્જ",
                                    color = Color.White,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.ExtraBold
                                )
                                Text(
                                    text = "ફક્ત પેપરનો દર અને કુલ બિલ લખો. સર્વિસ ચાર્જ આપોઆપ ગણાશે.",
                                    color = Color(0xFFDBEAFE),
                                    fontSize = 10.sp
                                )
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                            Button(
                                onClick = { onSaveRates(draftRates.toList()) },
                                colors = ButtonDefaults.buttonColors(containerColor = EmeraldGreen),
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("save_rates_button")
                            ) {
                                Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("સેવ", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        }

                        // Compact table with smaller columns
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                        ) {
                            Column(modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp)) {
                                // Header row
                                Row(
                                    modifier = Modifier
                                        .background(Color(0xFFF1F5F9))
                                        .border(1.dp, SlateBorder)
                                        .padding(vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        "પેપર",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        modifier = Modifier
                                            .width(44.dp)
                                            .padding(start = 4.dp)
                                    )
                                    AppConstants.DAY_LABELS_SHORT.forEach { d ->
                                        Text(
                                            d,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            textAlign = TextAlign.Center,
                                            modifier = Modifier.width(40.dp)
                                        )
                                    }
                                    Text(
                                        "કુલ બિલ",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = RoyalNavy,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.width(52.dp)
                                    )
                                    Text(
                                        "સર્વિસ",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = EmeraldDark,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.width(50.dp)
                                    )
                                }

                                draftRates.forEachIndexed { idx, rate ->
                                    val freq = rate.rates.values.groupingBy { it }.eachCount()
                                    val baseRate = freq.maxByOrNull { it.value }?.key ?: 0.0
                                    val autoSvc = BusinessLogic.computeAutoServiceCharge(rate)

                                    HorizontalDivider(color = SlateBorder.copy(alpha = 0.6f))
                                    Row(
                                        modifier = Modifier.padding(vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = rate.category,
                                            color = paperCategoryColor(rate.category),
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 11.sp,
                                            modifier = Modifier
                                                .width(44.dp)
                                                .padding(start = 4.dp),
                                            maxLines = 1
                                        )
                                        AppConstants.WEEK_DAYS_ORDERED.forEach { dayName ->
                                            val value = rate.rateFor(dayName)
                                            val isDiff = value != baseRate
                                            CompactRateCell(
                                                value = BusinessLogic.formatNumberCompact(value),
                                                onValueChange = { raw ->
                                                    val parsed = raw.toDoubleOrNull() ?: 0.0
                                                    draftRates[idx] = rate.copy(
                                                        rates = rate.rates + (dayName to parsed)
                                                    )
                                                },
                                                background = if (isDiff) OrangeDiff else Color.White,
                                                borderColor = if (isDiff) OrangeDiffBorder else SlateBorder,
                                                textColor = if (isDiff) Color.White else SlateText,
                                                modifier = Modifier
                                                    .width(40.dp)
                                                    .padding(horizontal = 1.dp)
                                            )
                                        }
                                        CompactRateCell(
                                            value = BusinessLogic.formatNumberCompact(rate.monthlyMax),
                                            onValueChange = { raw ->
                                                val parsed = raw.toDoubleOrNull() ?: 0.0
                                                draftRates[idx] = rate.copy(monthlyMax = parsed)
                                            },
                                            background = Color(0xFFEFF6FF),
                                            borderColor = RoyalNavy.copy(alpha = 0.45f),
                                            textColor = RoyalNavy,
                                            modifier = Modifier
                                                .width(52.dp)
                                                .padding(horizontal = 2.dp)
                                        )
                                        Box(
                                            modifier = Modifier
                                                .width(50.dp)
                                                .height(34.dp)
                                                .padding(horizontal = 2.dp)
                                                .clip(RoundedCornerShape(6.dp))
                                                .background(Color(0xFFECFDF5))
                                                .border(1.dp, EmeraldDark.copy(alpha = 0.4f), RoundedCornerShape(6.dp)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = "₹${BusinessLogic.formatNumberCompact(autoSvc)}",
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = EmeraldDark,
                                                maxLines = 1
                                            )
                                        }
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

@Composable
private fun CompactRateCell(
    value: String,
    onValueChange: (String) -> Unit,
    background: Color,
    borderColor: Color,
    textColor: Color,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .height(34.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(background)
            .border(1.dp, borderColor, RoundedCornerShape(6.dp)),
        contentAlignment = Alignment.Center
    ) {
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = true,
            cursorBrush = SolidColor(textColor),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            textStyle = TextStyle(
                color = textColor,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            ),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 2.dp)
        )
    }
}
