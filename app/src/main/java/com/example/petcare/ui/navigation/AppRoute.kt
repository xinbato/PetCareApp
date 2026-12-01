package com.example.petcare.ui.navigation

sealed class AppRoute(val route: String) {
    data object Onboarding : AppRoute("onboarding")
    data object Login : AppRoute("login")
    data object Register : AppRoute("register")
    data object ForgotPassword : AppRoute("forgot_password")
    data object Home : AppRoute("home")
    data object AddPetOption : AppRoute("add_pet_option")
    data object AddPetCamera : AppRoute("add_pet_camera")
    data object AddPetHandmade : AppRoute("add_pet_handmade?breed={breed}&species={species}&weight={weight}") {
        const val ARG_BREED = "breed"
        const val ARG_SPECIES = "species"
        const val ARG_WEIGHT = "weight"

        fun createRoute(
            breed: String = "",
            species: String = "Chó",
            weight: String = "5.0 kg",
        ): String {
            val encodedBreed = android.net.Uri.encode(breed)
            val encodedSpecies = android.net.Uri.encode(species)
            val encodedWeight = android.net.Uri.encode(weight)
            return "add_pet_handmade?breed=$encodedBreed&species=$encodedSpecies&weight=$encodedWeight"
        }
    }
    data object ListPet : AppRoute("list_pet")
    data object Health : AppRoute("health")
    data object SelectPetToEdit : AppRoute("select_pet_to_edit")
    data object EditPet : AppRoute("edit_pet/{petId}") {
        const val ARG_PET_ID = "petId"
        fun createRoute(petId: String): String = "edit_pet/$petId"
    }
    data object HealthDetail : AppRoute("health_detail/{petId}") {
        const val ARG_PET_ID = "petId"
        fun createRoute(petId: String): String = "health_detail/$petId"
    }
    data object Vaccination : AppRoute("vaccination/{petId}") {
        const val ARG_PET_ID = "petId"
        fun createRoute(petId: String): String = "vaccination/$petId"
    }
    data object AddNewVaccination : AppRoute("add_new_vaccination/{petId}") {
        const val ARG_PET_ID = "petId"
        fun createRoute(petId: String): String = "add_new_vaccination/$petId"
    }
    data object Medication : AppRoute("medication/{petId}") {
        const val ARG_PET_ID = "petId"
        fun createRoute(petId: String): String = "medication/$petId"
    }
    data object AddNewMedication : AppRoute("add_new_medication/{petId}") {
        const val ARG_PET_ID = "petId"
        fun createRoute(petId: String): String = "add_new_medication/$petId"
    }
    data object MedicalRecordBook : AppRoute("medical_record_book/{petId}") {
        const val ARG_PET_ID = "petId"
        fun createRoute(petId: String): String = "medical_record_book/$petId"
    }
    data object AddNewMedicalRecordBook : AppRoute("add_new_medical_record_book/{petId}") {
        const val ARG_PET_ID = "petId"
        fun createRoute(petId: String): String = "add_new_medical_record_book/$petId"
    }
    data object WeightHistory : AppRoute("weight_history")
    data object CheckupHistory : AppRoute("checkup_history")
    data object Calendar : AppRoute("calendar")
    data object AddEditSchedule : AppRoute("add_edit_schedule?scheduleId={scheduleId}") {
        const val ARG_SCHEDULE_ID = "scheduleId"
        fun createRoute(scheduleId: String? = null): String =
            if (!scheduleId.isNullOrEmpty()) "add_edit_schedule?scheduleId=$scheduleId" else "add_edit_schedule"
    }
    data object Profile : AppRoute("profile")
    data object UserProfileDetail : AppRoute("user_profile_detail")
    data object PersonalInfo : AppRoute("personal_info")
    data object Settings : AppRoute("settings")
    data object HelpSupport : AppRoute("help_support")
    data object NotificationReminders : AppRoute("notification_reminders")
    data object Map : AppRoute("map")
}
