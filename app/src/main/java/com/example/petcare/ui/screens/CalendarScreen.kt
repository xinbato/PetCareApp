package com.example.petcare.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.petcare.ui.components.PetCareAdaptiveTabScaffold
import com.example.petcare.ui.components.PetCareTab
import com.example.petcare.ui.components.ScheduleSkeleton
import com.example.petcare.ui.components.SmoothSkeletonWrapper
import com.example.petcare.ui.theme.PetCareTheme
import com.example.petcare.ui.theme.accentText
import com.example.petcare.ui.viewmodel.CalendarEntry
import com.example.petcare.ui.viewmodel.CalendarItemType
import com.example.petcare.ui.viewmodel.CalendarViewModel

@Composable
fun CalendarScreen(
    modifier: Modifier = Modifier,
    viewModel: CalendarViewModel = viewModel(),
    onAddScheduleClick: () -> Unit = {},
    onEditScheduleClick: (String) -> Unit = {},
    onVaccinationClick: (String) -> Unit = {},
    onMedicationClick: (String) -> Unit = {},
    onTabSelected: (PetCareTab) -> Unit = {},
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val hasAnyItems = uiState.todayItems.isNotEmpty() || uiState.upcomingItems.isNotEmpty()
    val colorScheme = MaterialTheme.colorScheme

    PetCareAdaptiveTabScaffold(
        currentTab = PetCareTab.CALENDAR,
        onTabSelected = onTabSelected,
        modifier = modifier,
        floatingActionButton = {
            Surface(
                modifier = Modifier
                    .clip(RoundedCornerShape(50.dp))
                    .clickable { onAddScheduleClick() },
                color = MaterialTheme.colorScheme.primary,
                shadowElevation = 6.dp
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = "Thêm lịch",
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Thêm",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                }
            }
        },
    ) { innerPadding ->
        SmoothSkeletonWrapper(
            isLoading = uiState.isLoading && !hasAnyItems,
            skeleton = {
                ScheduleSkeleton(
                    modifier = Modifier
                        .padding(innerPadding)
                        .statusBarsPadding(),
                )
            },
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .statusBarsPadding()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp)
            ) {
                Spacer(modifier = Modifier.height(16.dp))

                // Title: Lịch chăm sóc
                Text(
                    text = "Lịch chăm sóc",
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )

                Spacer(modifier = Modifier.height(4.dp))

                // Subtitle: Tất cả lịch nhắc quan trọng
                Text(
                    text = "Tất cả lịch nhắc quan trọng",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Normal,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(20.dp))

                // Today Green Banner Card
                TodayGreenBannerCard(
                    todayCount = uiState.todayItems.size
                )

                Spacer(modifier = Modifier.height(24.dp))

                // Schedule list
                if (!hasAnyItems) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Chưa có lịch nhắc nào. Hãy nhấn + Thêm để tạo mới!",
                            fontSize = 14.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    val onEntryClick: (CalendarEntry) -> Unit = { entry ->
                        when (entry.type) {
                            CalendarItemType.SCHEDULE -> onEditScheduleClick(entry.sourceId)
                            CalendarItemType.VACCINATION -> onVaccinationClick(entry.petId)
                            CalendarItemType.MEDICATION -> onMedicationClick(entry.petId)
                        }
                    }
                    if (uiState.todayItems.isNotEmpty()) {
                        Text(
                            text = "Việc hôm nay",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            uiState.todayItems.forEach { entry ->
                                ScheduleCardItem(
                                    entry = entry,
                                    onClick = { onEntryClick(entry) }
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(20.dp))
                    }

                    if (uiState.upcomingItems.isNotEmpty()) {
                        Text(
                            text = "Việc sắp tới",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            uiState.upcomingItems.forEach { entry ->
                                ScheduleCardItem(
                                    entry = entry,
                                    onClick = { onEntryClick(entry) }
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(90.dp))
            }
        }
    }
}

@Composable
private fun TodayGreenBannerCard(
    todayCount: Int,
) {
    val calendar = androidx.compose.runtime.remember { java.util.Calendar.getInstance() }
    val monthYearText = androidx.compose.runtime.remember(calendar) {
        val month = calendar.get(java.util.Calendar.MONTH) + 1
        val year = calendar.get(java.util.Calendar.YEAR)
        "THÁNG $month, $year"
    }
    val dayOfMonthText = androidx.compose.runtime.remember(calendar) {
        calendar.get(java.util.Calendar.DAY_OF_MONTH).toString()
    }
    val dayOfWeekText = androidx.compose.runtime.remember(calendar) {
        when (calendar.get(java.util.Calendar.DAY_OF_WEEK)) {
            java.util.Calendar.MONDAY -> "Thứ Hai"
            java.util.Calendar.TUESDAY -> "Thứ Ba"
            java.util.Calendar.WEDNESDAY -> "Thứ Tư"
            java.util.Calendar.THURSDAY -> "Thứ Năm"
            java.util.Calendar.FRIDAY -> "Thứ Sáu"
            java.util.Calendar.SATURDAY -> "Thứ Bảy"
            else -> "Chủ Nhật"
        }
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.primary,
        shape = RoundedCornerShape(20.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 18.dp)
        ) {
            Text(
                text = monthYearText,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.9f),
                letterSpacing = 0.5.sp
            )

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = dayOfMonthText,
                        fontSize = 38.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = dayOfWeekText,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                }

                Text(
                    text = "$todayCount việc hôm nay",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Normal,
                    color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.95f)
                )
            }
        }
    }
}

@Composable
private fun ScheduleCardItem(
    entry: CalendarEntry,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(20.dp))
            .clickable { onClick() }
            .padding(horizontal = 20.dp, vertical = 18.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Time / Tag Label (e.g., 08:00, Ngày mai, Hôm nay)
            Text(
                text = entry.timeOrDateLabel,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.accentText,
                modifier = Modifier.width(90.dp)
            )

            Spacer(modifier = Modifier.width(12.dp))

            // Title & Pet / Type Subtitle
            Column(
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = entry.title,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
                if (entry.subtitle.isNotBlank()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = entry.subtitle,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Normal,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
fun CalendarScreenPreview() {
    PetCareTheme {
        CalendarScreen()
    }
}
