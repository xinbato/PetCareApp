package com.example.petcare.ui.screens
import androidx.compose.material3.MaterialTheme

import androidx.compose.foundation.Image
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.petcare.ui.components.KeyboardArrowLeftIcon
import com.example.petcare.ui.components.PetAvatar
import com.example.petcare.ui.components.PetCareIcons
import com.example.petcare.ui.components.PetCareTab
import com.example.petcare.ui.components.PetCareTabBar
import com.example.petcare.ui.theme.PetCareTheme
import com.example.petcare.ui.theme.accentText
import com.example.petcare.ui.viewmodel.HealthViewModel
import com.example.petcare.ui.viewmodel.SettingsViewModel

@Composable
fun HealthDetailScreen(
    modifier: Modifier = Modifier,
    petId: String = "",
    viewModel: HealthViewModel = viewModel(),
    settingsViewModel: SettingsViewModel = viewModel(),
    onBackClick: () -> Unit = {},
    onVaccinationClick: (String) -> Unit = {},
    onMedicationClick: (String) -> Unit = {},
    onMedicalRecordBookClick: (String) -> Unit = {},
    onEditPetClick: (String) -> Unit = {},
    onTabSelected: (PetCareTab) -> Unit = {},
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val settings by settingsViewModel.settings.collectAsStateWithLifecycle()
    val pet = uiState.pets.find { it.id == petId } ?: uiState.currentPet ?: viewModel.getSelectedPet()
    val petDisplayName = pet.name.ifBlank { "Thú cưng" }
    var showEditHealthDialog by remember { mutableStateOf(false) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
        ) {
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBackClick,
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        imageVector = KeyboardArrowLeftIcon,
                        contentDescription = "Quay lại",
                        tint = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.size(28.dp)
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Chi tiết sức khỏe",
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Theo dõi chỉ số của $petDisplayName",
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Text(
                    text = "Sửa",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(enabled = pet.id.isNotBlank()) { showEditHealthDialog = true }
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                )
            }

            // Scrollable Content
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Spacer(modifier = Modifier.height(4.dp))

                // Top Pet Status Card
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(52.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primaryContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                PetAvatar(
                                    photoUri = pet.photoUri,
                                    fallbackIconRes = pet.safeIconRes,
                                    contentDescription = petDisplayName,
                                    modifier = Modifier.fillMaxSize(),
                                )
                            }
                            Spacer(modifier = Modifier.width(14.dp))
                            Column {
                                Text(
                                    text = "$petDisplayName • ${pet.statusText.ifBlank { "Bình thường" }}",
                                    fontSize = 17.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "Cập nhật gần nhất: ${pet.lastUpdated.ifBlank { "Chưa cập nhật" }}",
                                    fontSize = 13.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                // Metric Card 1: Cân nặng
                val displayWeight = if (pet.weightKg > 0) {
                    String.format(java.util.Locale.US, "%.1f %s", settings.toDisplayWeight(pet.weightKg), settings.weightUnitLabel)
                } else {
                    pet.weight
                }
                HealthMetricRowCard(
                    label = "Cân nặng",
                    value = if (displayWeight.isNotBlank()) "$displayWeight • ổn định" else "Chưa có dữ liệu"
                )

                // Metric Card 2: Nhiệt độ
                HealthMetricRowCard(
                    label = "Nhiệt độ",
                    value = pet.temperature.ifBlank { "Chưa có dữ liệu" }
                )

                // Metric Card 3: Hoạt động
                HealthMetricRowCard(
                    label = "Hoạt động",
                    value = pet.activity.ifBlank { "Chưa có dữ liệu" }
                )

                // Metric Card 4: Ăn uống
                HealthMetricRowCard(
                    label = "Ăn uống",
                    value = pet.diet.ifBlank { "Chưa có dữ liệu" }
                )

                Spacer(modifier = Modifier.height(6.dp))

                // Action buttons: Tiêm phòng & Thuốc side-by-side
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        modifier = Modifier
                            .weight(1f)
                            .height(54.dp)
                            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp))
                            .clickable { onVaccinationClick(pet.id) }
                    ) {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = PetCareIcons.Syringe,
                                    contentDescription = "Tiêm phòng",
                                    tint = MaterialTheme.colorScheme.accentText,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Tiêm phòng",
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }

                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        modifier = Modifier
                            .weight(1f)
                            .height(54.dp)
                            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp))
                            .clickable { onMedicationClick(pet.id) }
                    ) {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = PetCareIcons.Pill,
                                    contentDescription = "Thuốc",
                                    tint = MaterialTheme.colorScheme.accentText,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Thuốc",
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }

                // Full-width button: Xem sổ bệnh
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp))
                        .clickable { onMedicalRecordBookClick(pet.id) }
                ) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Xem sổ bệnh",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.accentText
                        )
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))
            }

            // Bottom Navigation Bar docked
            PetCareTabBar(
                currentTab = PetCareTab.HEALTH,
                onTabSelected = onTabSelected,
                modifier = Modifier.fillMaxWidth()
            )
        }

        if (showEditHealthDialog) {
            var statusText by remember(pet.id) { mutableStateOf(pet.statusText) }
            var temperature by remember(pet.id) {
                mutableStateOf(pet.temperature.filter { it.isDigit() || it == '.' || it == ',' })
            }
            var activity by remember(pet.id) { mutableStateOf(pet.activity) }
            var diet by remember(pet.id) { mutableStateOf(pet.diet) }
            androidx.compose.material3.AlertDialog(
                onDismissRequest = { showEditHealthDialog = false },
                title = { Text("Cập nhật chỉ số sức khỏe", fontWeight = FontWeight.Bold) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        androidx.compose.material3.OutlinedTextField(
                            value = statusText,
                            onValueChange = { statusText = it },
                            label = { Text("Tình trạng") },
                            placeholder = { Text("Ví dụ: Khỏe mạnh") },
                            singleLine = true,
                        )
                        androidx.compose.material3.OutlinedTextField(
                            value = temperature,
                            onValueChange = { input ->
                                var hasDot = false
                                temperature = input.filter { ch ->
                                    if (ch.isDigit()) true
                                    else if ((ch == '.' || ch == ',') && !hasDot) {
                                        hasDot = true
                                        true
                                    } else false
                                }
                            },
                            label = { Text("Nhiệt độ (°C)") },
                            placeholder = { Text("Ví dụ: 38.5") },
                            keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                                keyboardType = androidx.compose.ui.text.input.KeyboardType.Decimal
                            ),
                            singleLine = true,
                        )
                        androidx.compose.material3.OutlinedTextField(
                            value = activity,
                            onValueChange = { activity = it },
                            label = { Text("Hoạt động") },
                            placeholder = { Text("Ví dụ: Bình thường, năng động") },
                            singleLine = true,
                        )
                        androidx.compose.material3.OutlinedTextField(
                            value = diet,
                            onValueChange = { diet = it },
                            label = { Text("Ăn uống") },
                            placeholder = { Text("Ví dụ: Ăn ngon miệng") },
                            singleLine = true,
                        )
                    }
                },
                confirmButton = {
                    androidx.compose.material3.Button(
                        onClick = {
                            viewModel.updatePetHealth(
                                pet.copy(
                                    statusText = statusText.trim().ifBlank { "Khỏe mạnh" },
                                    temperature = temperature.trim().let { if (it.isNotEmpty()) "${it.replace(',', '.')}°C" else "" },
                                    activity = activity.trim(),
                                    diet = diet.trim(),
                                    lastUpdated = "vừa xong",
                                )
                            )
                            showEditHealthDialog = false
                        }
                    ) { Text("Lưu") }
                },
                dismissButton = {
                    androidx.compose.material3.OutlinedButton(onClick = { showEditHealthDialog = false }) {
                        Text("Hủy")
                    }
                },
            )
        }
    }
}

@Composable
fun HealthMetricRowCard(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 14.dp)
        ) {
            Text(
                text = label,
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = FontWeight.Normal
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = value,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
fun HealthDetailScreenPreview() {
    PetCareTheme {
        HealthDetailScreen()
    }
}
