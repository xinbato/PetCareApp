package com.example.petcare.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.petcare.data.model.PetModel
import com.example.petcare.data.model.ScheduleModel
import com.example.petcare.data.repository.PetRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

data class HomeUiState(
    val userName: String = "",
    val pets: List<PetModel> = emptyList(),
    val selectedPetId: String = "",
    val schedules: List<ScheduleModel> = emptyList(),
    val todayItems: List<CalendarEntry> = emptyList(),
    val isLoading: Boolean = false,
) {
    val selectedPet: PetModel?
        get() = pets.find { it.id == selectedPetId } ?: pets.firstOrNull()
}

class HomeViewModel(
    private val repository: PetRepository = PetRepository,
) : ViewModel() {

    private val calendarSources = combine(
        repository.schedules,
        repository.vaccinations,
        repository.medications,
    ) { schedules, vaccinations, medications ->
        Triple(schedules, vaccinations, medications)
    }

    val uiState: StateFlow<HomeUiState> = combine(
        repository.userProfile,
        repository.pets,
        repository.currentSelectedPetId,
        calendarSources,
        repository.isLoading,
    ) { userProfile, pets, selectedPetId, sources, loading ->
        val (schedules, vaccinations, medications) = sources
        val (todayItems, _) = buildCalendarEntries(
            schedules = schedules,
            vaccinations = vaccinations,
            medications = medications,
            pets = pets,
        )
        HomeUiState(
            userName = userProfile.name,
            pets = pets,
            selectedPetId = selectedPetId.ifEmpty { pets.firstOrNull()?.id ?: "1" },
            schedules = schedules,
            todayItems = todayItems,
            isLoading = loading,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = run {
            val (todayItems, _) = buildCalendarEntries(
                schedules = repository.schedules.value,
                vaccinations = repository.vaccinations.value,
                medications = repository.medications.value,
                pets = repository.pets.value,
            )
            HomeUiState(
                userName = repository.userProfile.value.name,
                pets = repository.pets.value,
                selectedPetId = repository.currentSelectedPetId.value,
                schedules = repository.schedules.value,
                todayItems = todayItems,
                isLoading = false,
            )
        },
    )

    fun selectPet(petId: String) {
        repository.selectPet(petId)
    }

    fun toggleScheduleComplete(scheduleId: String) {
        val schedule = repository.getScheduleById(scheduleId) ?: return
        repository.updateSchedule(schedule.copy(isCompleted = !schedule.isCompleted))
    }

    fun toggleEntryComplete(entry: CalendarEntry) {
        when (entry.type) {
            CalendarItemType.SCHEDULE -> toggleScheduleComplete(entry.sourceId)
            CalendarItemType.MEDICATION -> {
                val med = repository.medications.value.find { it.id == entry.sourceId } ?: return
                repository.toggleMedicationTakenToday(med)
            }
            CalendarItemType.VACCINATION -> {
                val vac = repository.vaccinations.value.find { it.id == entry.sourceId } ?: return
                repository.toggleVaccinationCompleted(vac)
            }
        }
    }
}
