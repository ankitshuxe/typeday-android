package com.typeday.journal.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.IosShare
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.typeday.journal.data.archive.CompiledMonth
import com.typeday.journal.data.local.SheetEntity
import com.typeday.journal.ui.MontserratFontFamily
import com.typeday.journal.ui.typewriter.ShareCardExporter
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun FolioArchiveScreen(
    sheets: List<SheetEntity>,
    compiledMonths: List<CompiledMonth>,
    onOpenToday: () -> Unit,
    onOpenSheet: (Long) -> Unit,
    onOpenSettings: () -> Unit
) {
    val context = LocalContext.current
    val todayEpochDay = LocalDate.now().toEpochDay()
    val dateFormatter = DateTimeFormatter.ofPattern("MMM dd · EEE", Locale.getDefault())

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFF5F1E8))
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        // Editorial Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "TYPEDAY",
                fontFamily = MontserratFontFamily,
                fontSize = 18.sp,
                letterSpacing = 3.sp,
                color = Color(0xFF1F1D1A)
            )
            Spacer(modifier = Modifier.weight(1f))
            IconButton(onClick = onOpenToday) {
                Icon(
                    imageVector = Icons.Outlined.Edit,
                    contentDescription = "Today's Sheet",
                    tint = Color(0xFF1F1D1A),
                    modifier = Modifier.size(20.dp)
                )
            }
            IconButton(onClick = onOpenSettings) {
                Icon(
                    imageVector = Icons.Outlined.Settings,
                    contentDescription = "Settings",
                    tint = Color(0xFF5A554C),
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        HorizontalDivider(color = Color(0xFFE2DDD1))

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Quick CTA for today's sheet
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenToday() }
                        .padding(vertical = 8.dp)
                ) {
                    Text(
                        text = "TODAY",
                        fontFamily = MontserratFontFamily,
                        fontSize = 11.sp,
                        letterSpacing = 1.5.sp,
                        color = Color(0xFF7D766A)
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Continue today's page →",
                        fontFamily = MontserratFontFamily,
                        fontSize = 16.sp,
                        color = Color(0xFF1F1D1A)
                    )
                }
                HorizontalDivider(color = Color(0xFFE5E0D5))
            }

            // Compiled Monthly Transcripts
            if (compiledMonths.isNotEmpty()) {
                item {
                    Text(
                        text = "COMPILED MONTHS",
                        fontFamily = MontserratFontFamily,
                        fontSize = 11.sp,
                        letterSpacing = 1.5.sp,
                        color = Color(0xFF7D766A),
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
                items(compiledMonths, key = { it.yearMonth.toString() }) { item ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { ShareCardExporter.openTextFile(context, item.file) }
                            .padding(vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Description,
                            contentDescription = null,
                            tint = Color(0xFF4F4A42),
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = item.title,
                            fontFamily = MontserratFontFamily,
                            fontSize = 14.sp,
                            color = Color(0xFF1F1D1A),
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(
                            onClick = { ShareCardExporter.shareTextFile(context, item.file, item.title) },
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.IosShare,
                                contentDescription = "Share compiled transcript",
                                tint = Color(0xFF7A7368),
                                modifier = Modifier.size(17.dp)
                            )
                        }
                    }
                }
                item { HorizontalDivider(color = Color(0xFFE5E0D5)) }
            }

            // Past Daily Sheets
            item {
                Text(
                    text = "PAGES",
                    fontFamily = MontserratFontFamily,
                    fontSize = 11.sp,
                    letterSpacing = 1.5.sp,
                    color = Color(0xFF7D766A)
                )
            }

            val visibleSheets = sheets.filter { it.content.isNotBlank() || it.dateEpochDay == todayEpochDay }
            items(visibleSheets, key = { it.dateEpochDay }) { sheet ->
                val dateLabel = LocalDate.ofEpochDay(sheet.dateEpochDay)
                    .format(dateFormatter)
                    .uppercase(Locale.getDefault())
                val preview = sheet.content.trim().ifEmpty { "Blank sheet…" }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenSheet(sheet.dateEpochDay) }
                        .padding(vertical = 6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = dateLabel,
                            fontFamily = MontserratFontFamily,
                            fontSize = 11.sp,
                            color = Color(0xFF7D766A)
                        )
                        Text(
                            text = "${sheet.content.length} chars",
                            fontFamily = MontserratFontFamily,
                            fontSize = 11.sp,
                            color = Color(0xFF9A9285)
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = preview,
                        fontFamily = MontserratFontFamily,
                        fontSize = 14.sp,
                        color = Color(0xFF23211E),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}
