package com.example.petcare.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.petcare.data.model.MedicationModel
import com.example.petcare.data.model.PetModel
import com.example.petcare.data.model.ScheduleModel
import com.example.petcare.data.model.VaccinationModel
import com.example.petcare.data.repository.PetRepository
import com.example.petcare.utils.DateUtils
import com.example.petcare.utils.NotificationHelper
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.Calendar
import java.util.Locale

enum class CalendarItemType {
    SCHEDULE,
    VACCINATION,
    MEDICATION,
}

data class CalendarEntry(
    val id: String,
    val type: CalendarItemType,
    val sourceId: String,
    val petId: String,
    val petName: String = "",
    val title: String,
    val subtitle: String,
    val timeOrDateLabel: String,
    val badge: String = "",
    val isCompleted: Boolean = false,
    val sortMillis: Long = Long.MAX_VALUE,
)

data class CalendarUiState(
    val schedules: List<ScheduleModel> = emptyList(),
    val todaySchedules: List<ScheduleModel> = emptyList(),
    val upcomingSchedules: List<ScheduleModel> = emptyList(),
    val todayItems: List<CalendarEntry> = emptyList(),
    val upcomingItems: List<CalendarEntry> = emptyList(),
    val selectedSchedule: ScheduleModel? = null,
    val selectedPetId: String = "1",
    val pets: List<PetModel> = emptyList(),
    val isLoading: Boolean = false,
    val isActionSuccess: Boolean = false,
    val errorMessage: String? = null,
)

internal fun buildCalendarEntries(
    schedules: List<ScheduleModel>,
    vaccinations: List<VaccinationModel>,
    medications: List<MedicationModel>,
    pets: List<PetModel>,
    nowMillis: Long = System.currentTimeMillis(),
): Pair<List<CalendarEntry>, List<CalendarEntry>> {
    val startOfToday = Calendar.getInstance().apply {
        timeInMillis = nowMillis
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }.timeInMillis
    val startOfTomorrow = startOfToday + 86_400_000L
    val todayFormatted = DateUtils.formatDate(startOfToday)
    val todayKey = DateUtils.todayKey()
    val petNameById = pets.associate { it.id to it.name }

    val todayItems = mutableListOf<CalendarEntry>()
    val upcomingItems = mutableListOf<CalendarEntry>()

    schedules.forEach { schedule ->
        val parsedMillis = schedule.triggerAtMillis.takeIf { it > 0L }
            ?: DateUtils.parseDateMillis(schedule.dateText)
            ?: 0L
        val isToday = schedule.dateText == todayFormatted ||
            schedule.dateText.contains("hôm nay", ignoreCase = true) ||
            schedule.timeOrDateLabel.contains("hôm nay", ignoreCase = true) ||
            (parsedMillis in startOfToday until startOfTomorrow)
        val resolvedPetName = schedule.petName.ifBlank { petNameById[schedule.petId].orEmpty() }
        val entry = CalendarEntry(
            id = "sch_${schedule.id}",
            type = CalendarItemType.SCHEDULE,
            sourceId = schedule.id,
            petId = schedule.petId,
            petName = resolvedPetName,
            title = schedule.title,
            subtitle = resolvedPetName,
            timeOrDateLabel = schedule.timeOrDateLabel.ifBlank {
                schedule.timeText.ifBlank { schedule.dateText }
            },
            badge = schedule.description.ifEmpty { "Lịch hẹn" },
            isCompleted = schedule.isCompleted,
            sortMillis = if (parsedMillis > 0L) parsedMillis else Long.MAX_VALUE,
        )
        if (isToday) todayItems += entry else upcomingItems += entry
    }

    vaccinations.forEach { vaccination ->
        if (vaccination.completed || vaccination.status.equals("Đã tiêm", ignoreCase = true)) {
            return@forEach
        }
        val targetMillis = vaccination.scheduledDateMillis.takeIf { it > 0L }
            ?: DateUtils.parseDateMillis(vaccination.dateTime)
            ?: 0L
        val isToday = vaccination.dateTime.trim() == todayFormatted ||
            vaccination.dateTime.contains("hôm nay", ignoreCase = true) ||
            (targetMillis in startOfToday until startOfTomorrow)
        val label = when {
            isToday -> "Hôm nay"
            targetMillis > 0L -> DateUtils.relativeDayLabel(targetMillis).ifBlank { vaccination.dateTime }
            else -> vaccination.dateTime.ifBlank { "Tiêm phòng" }
        }
        val petName = vaccination.petName.ifBlank { petNameById[vaccination.petId].orEmpty() }
        val subtitle = listOfNotNull(
            petName.takeIf { it.isNotBlank() },
            "Tiêm phòng",
            vaccination.dateTime.takeIf { it.isNotBlank() },
        ).joinToString(" • ")

        val entry = CalendarEntry(
            id = "vac_${vaccination.id}",
            type = CalendarItemType.VACCINATION,
            sourceId = vaccination.id,
            petId = vaccination.petId,
            petName = petName,
            title = vaccination.title,
            subtitle = subtitle,
            timeOrDateLabel = label,
            badge = "Tiêm phòng",
            isCompleted = vaccination.completed,
            sortMillis = if (targetMillis > 0L) targetMillis else Long.MAX_VALUE,
        )
        if (isToday) todayItems += entry else upcomingItems += entry
    }

    medications.forEach { med ->
        val isStopped = !med.active ||
            med.status.equals("Đã xong", ignoreCase = true) ||
            med.status.equals("Đã hoàn thành", ignoreCase = true) ||
            med.status.equals("Tạm dừng", ignoreCase = true)
        val isExpired = med.endDateMillis > 0L && med.endDateMillis < startOfToday
        if (isStopped || isExpired) return@forEach

        val parsedHm = NotificationHelper.parseHourMinute(med.scheduleTime)
        val hour = (parsedHm?.first ?: med.reminderHour.toInt()).coerceIn(0, 23)
        val minute = (parsedHm?.second ?: med.reminderMinute.toInt()).coerceIn(0, 59)
        val petName = med.petName.ifBlank { petNameById[med.petId].orEmpty() }
        val doseText = med.dosage.ifBlank { med.quantity }
        val takenToday = med.lastTakenDateKey == todayKey
        val statusSuffix = if (takenToday) "Đã uống hôm nay" else "Thuốc mỗi ngày"
        val subtitle = listOfNotNull(
            petName.takeIf { it.isNotBlank() },
            doseText.takeIf { it.isNotBlank() },
            statusSuffix,
        ).joinToString(" • ")

        todayItems += CalendarEntry(
            id = "med_${med.id}",
            type = CalendarItemType.MEDICATION,
            sourceId = med.id,
            petId = med.petId,
            petName = petName,
            title = med.name,
            subtitle = subtitle,
            timeOrDateLabel = DateUtils.formatTime(hour, minute),
            badge = "Thuốc",
            isCompleted = takenToday,
            sortMillis = startOfToday + hour * 3_600_000L + minute * 60_000L,
        )
    }

    return todayItems.sortedBy { it.sortMillis } to upcomingItems.sortedBy { it.sortMillis }
}

class CalendarViewModel(
    private val repository: PetRepository = PetRepository,
) : ViewModel() {

    private val _selectedScheduleId = MutableStateFlow<String?>(null)
    private val _isActionSuccess = MutableStateFlow(false)
    private val _errorMessage = MutableStateFlow<String?>(null)

    private val metaState = combine(
        _selectedScheduleId,
        _isActionSuccess,
        repository.isLoading,
    ) { selectedScheduleId, isSuccess, loading ->
        Triple(selectedScheduleId, isSuccess, loading)
    }

    private val calendarSources = combine(
        repository.schedules,
        repository.vaccinations,
        repository.medications,
    ) { schedules, vaccinations, medications ->
        Triple(schedules, vaccinations, medications)
    }

    val uiState: StateFlow<CalendarUiState> = combine(
        calendarSources,
        repository.pets,
        repository.currentSelectedPetId,
        metaState,
    ) { sources, pets, selectedPetId, meta ->
        val (schedules, vaccinations, medications) = sources
        val (selectedScheduleId, isSuccess, loading) = meta
        val selectedSchedule = schedules.find { it.id == selectedScheduleId }
        val cal = Calendar.getInstance()
        val todayFormatted = String.format(
            Locale.getDefault(),
            "%02d/%02d/%04d",
            cal.get(Calendar.DAY_OF_MONTH),
            cal.get(Calendar.MONTH) + 1,
            cal.get(Calendar.YEAR)
        )
        val today = schedules.filter {
            it.dateText == todayFormatted ||
                it.dateText.contains("hôm nay", ignoreCase = true) ||
                it.timeOrDateLabel.contains("hôm nay", ignoreCase = true)
        }
        val upcoming = schedules.filterNot { today.contains(it) }
        val (todayItems, upcomingItems) = buildCalendarEntries(
            schedules = schedules,
            vaccinations = vaccinations,
            medications = medications,
            pets = pets,
        )

        CalendarUiState(
            schedules = schedules,
            todaySchedules = today,
            upcomingSchedules = upcoming,
            todayItems = todayItems,
            upcomingItems = upcomingItems,
            selectedSchedule = selectedSchedule,
            selectedPetId = selectedPetId,
            pets = pets,
            isLoading = loading,
            isActionSuccess = isSuccess,
            errorMessage = _errorMessage.value,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = run {
            val (todayItems, upcomingItems) = buildCalendarEntries(
                schedules = repository.schedules.value,
                vaccinations = repository.vaccinations.value,
                medications = repository.medications.value,
                pets = repository.pets.value,
            )
            CalendarUiState(
                schedules = repository.schedules.value,
                todaySchedules = repository.schedules.value,
                todayItems = todayItems,
                upcomingItems = upcomingItems,
                selectedPetId = repository.currentSelectedPetId.value,
                pets = repository.pets.value,
            )
        },
    )

    fun selectSchedule(scheduleId: String?) {
        _selectedScheduleId.value = scheduleId
    }

    fun toggleScheduleComplete(scheduleId: String) {
        val schedule = repository.getScheduleById(scheduleId) ?: return
        repository.updateSchedule(schedule.copy(isCompleted = !schedule.isCompleted))
    }

    fun addSchedule(
        title: String,
        description: String = "",
        petId: String = "",
        petName: String = "",
        dateText: String = "",
        timeText: String = "",
        timeOrDateLabel: String = "",
    ) {
        val resolvedPetName = if (petName.isBlank()) {
            repository.getPetById(petId)?.name ?: repository.pets.value.firstOrNull()?.name.orEmpty()
        } else {
            petName
        }
        val schedule = ScheduleModel(
            id = "s_${System.currentTimeMillis()}",
            title = title.trim(),
            description = description.trim(),
            petId = petId,
            petName = resolvedPetName,
            dateText = dateText.trim(),
            timeText = timeText.trim(),
            timeOrDateLabel = timeOrDateLabel.trim(),
            isCompleted = false,
        )
        viewModelScope.launch {
            repository.addSchedule(schedule)
            _isActionSuccess.value = true
        }
    }

    fun addSchedule(schedule: ScheduleModel) {
        viewModelScope.launch {
            repository.addSchedule(schedule)
            _isActionSuccess.value = true
        }
    }

    fun updateSchedule(schedule: ScheduleModel) {
        viewModelScope.launch {
            repository.updateSchedule(schedule)
            _isActionSuccess.value = true
        }
    }

    fun deleteSchedule(scheduleId: String) {
        viewModelScope.launch {
            repository.deleteSchedule(scheduleId)
            _isActionSuccess.value = true
        }
    }

    fun getScheduleById(id: String): ScheduleModel? = repository.getScheduleById(id)

    fun clearActionState() {
        _isActionSuccess.value = false
        _errorMessage.value = null
    }
}
