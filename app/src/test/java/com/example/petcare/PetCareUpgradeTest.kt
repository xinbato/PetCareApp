package com.example.petcare

import androidx.lifecycle.ViewModelStore
import androidx.test.core.app.ApplicationProvider
import com.example.petcare.data.model.AppSettings
import com.example.petcare.data.model.MedicationModel
import com.example.petcare.data.model.PetModel
import com.example.petcare.data.model.PetPlaceModel
import com.example.petcare.data.model.ScheduleModel
import com.example.petcare.data.model.ThemeMode
import com.example.petcare.data.model.VaccinationModel
import com.example.petcare.data.repository.PetRepository
import com.example.petcare.data.repository.PlacesRepository
import com.example.petcare.data.repository.RouteInfo
import com.example.petcare.data.repository.SettingsRepository
import com.example.petcare.firebase.OperationType
import com.example.petcare.firebase.firestoreCrashlyticsReporter
import com.example.petcare.firebase.handleFirestoreError
import com.example.petcare.ui.screens.buildPetSummaryText
import com.example.petcare.ui.screens.resolveMedicalRecordPhotoUri
import com.example.petcare.ui.viewmodel.CalendarItemType
import com.example.petcare.ui.viewmodel.MapViewModel
import com.example.petcare.ui.viewmodel.buildCalendarEntries
import com.example.petcare.utils.DateUtils
import com.example.petcare.utils.GeminiPetScanner
import com.example.petcare.utils.NotificationHelper
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.util.CustomClassMapper
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class PetCareUpgradeTest {

    @Test
    fun `appSettings weight conversion between kg and lb`() {
        val kgSettings = AppSettings(usePounds = false, themeMode = ThemeMode.DARK)
        assertEquals("kg", kgSettings.weightUnitLabel)
        assertEquals("10.0 kg", kgSettings.formatWeight(10.0))

        val lbSettings = kgSettings.copy(usePounds = true)
        assertEquals("lb", lbSettings.weightUnitLabel)
        val lbs = lbSettings.toDisplayWeight(10.0)
        assertEquals(22.0462, lbs, 0.01)
        assertTrue(lbSettings.formatWeight(10.0).endsWith("lb"))
    }

    @Test
    fun `dateUtils parsing and formatting helpers handle valid and edge inputs`() {
        assertEquals(7.5, DateUtils.parseWeightKg("7,5 kg"), 0.001)
        assertEquals(0.0, DateUtils.parseWeightKg("chưa có"), 0.001)
        assertEquals("5.5 kg", DateUtils.formatWeight(5.5))

        val parsed = DateUtils.parseDateMillis("25/12/2026")
        assertNotNull(parsed)
        assertEquals("25/12/2026", DateUtils.formatDate(parsed!!))
        assertNull(DateUtils.parseDateMillis("invalid"))

        val key = DateUtils.todayKey()
        assertTrue(key.matches(Regex("""\d{4}-\d{2}-\d{2}""")))
    }

    @Test
    fun `placesRepository parses overpass nodes and ways and computes distance`() {
        val overpassJson = """
            {
              "elements": [
                {
                  "type": "node",
                  "id": 1001,
                  "lat": 10.7780,
                  "lon": 106.7010,
                  "tags": {
                    "name": "Phòng Khám Thú Y PetCare",
                    "amenity": "veterinary",
                    "addr:street": "Nguyễn Thị Minh Khai",
                    "addr:city": "TP.HCM",
                    "phone": "0909123456",
                    "opening_hours": "08:00-20:00"
                  }
                },
                {
                  "type": "way",
                  "id": 1002,
                  "center": { "lat": 10.7850, "lon": 106.6950 },
                  "tags": {
                    "name": "Cửa Hàng Pet Shop",
                    "shop": "pet"
                  }
                }
              ]
            }
        """.trimIndent()

        val places = PlacesRepository.parseOverpassPlaces(overpassJson, 10.7769, 106.7009)
        assertEquals(2, places.size)
        assertEquals("Thú y", places[0].category)
        assertEquals("Phòng Khám Thú Y PetCare", places[0].name)
        assertEquals("08:00-20:00", places[0].openingHours)
        assertTrue(places[0].distanceKm >= 0.0)
        assertEquals("Cửa hàng", places[1].category)
        assertTrue(places[0].distanceKm <= places[1].distanceKm)
    }

    @Test
    fun `placesRepository parses nominatim coordinates cleanly`() {
        val geoJson = """[{"lat":"10.7769","lon":"106.7009","display_name":"Ho Chi Minh City"}]"""
        val coords = PlacesRepository.parseNominatimCoordinates(geoJson, "Ho Chi Minh City").getOrNull()
        assertNotNull(coords)
        assertEquals(10.7769, coords!!.first, 0.0001)
        assertEquals(106.7009, coords.second, 0.0001)
        assertTrue(PlacesRepository.parseNominatimCoordinates("[]", "Empty").isFailure)

        val nomPlacesJson = """
            [
              {
                "osm_id": 5501,
                "lat": "10.7800",
                "lon": "106.7020",
                "type": "veterinary",
                "name": "Phòng khám Thú y Sài Gòn",
                "display_name": "Phòng khám Thú y Sài Gòn, Quận 1, TP. Hồ Chí Minh",
                "extratags": {
                  "phone": "0909123456",
                  "opening_hours": "08:00-20:00"
                }
              }
            ]
        """.trimIndent()
        val nomPlaces = PlacesRepository.parseNominatimPlaces(nomPlacesJson, 10.7769, 106.7009)
        assertEquals(1, nomPlaces.size)
        assertEquals("Thú y", nomPlaces[0].category)
        assertEquals("Phòng khám Thú y Sài Gòn", nomPlaces[0].name)
        assertEquals("0909123456", nomPlaces[0].phone)
        assertEquals("08:00-20:00", nomPlaces[0].openingHours)
        assertTrue(nomPlaces[0].distanceKm > 0.0)

        val osrmJson = """
            {
              "routes": [
                {
                  "distance": 1450.5,
                  "duration": 260.0,
                  "geometry": {
                    "type": "LineString",
                    "coordinates": [[106.7009, 10.7769], [106.7020, 10.7800]]
                  }
                }
              ]
            }
        """.trimIndent()
        val route = PlacesRepository.parseOsrmRoute(osrmJson).getOrNull()
        assertNotNull(route)
        assertEquals(2, route!!.points.size)
        assertEquals(10.7769, route.points[0].first, 0.0001)
        assertEquals(106.7009, route.points[0].second, 0.0001)
        assertEquals(1450.5, route.distanceMeters, 0.1)
    }

    @Test
    fun `geminiPetScanner parses markdown fenced JSON with suggested vaccines`() {
        val raw = """
            ```json
            {
              "name": "Milo",
              "species": "Chó",
              "breed": "Corgi",
              "gender": "Đực",
              "ageText": "6 tháng",
              "weightKg": 7.2,
              "color": "Vàng trắng",
              "notes": "Thích chạy nhảy",
              "careSummary": "Chế độ vận động vừa phải, giữ ấm khi trời lạnh.",
              "suggestedVaccines": [
                {
                  "vaccineName": "Vaccine 5 trong 1",
                  "daysFromNow": 14,
                  "notes": "Mũi nhắc định kỳ"
                },
                {
                  "vaccineName": "Tiêm phòng Dại",
                  "daysFromNow": 30,
                  "notes": "Bắt buộc hàng năm"
                }
              ]
            }
            ```
        """.trimIndent()

        val parsed = GeminiPetScanner.parseScanResultJson(raw)
        assertEquals("Milo", parsed.name)
        assertEquals("Chó", parsed.species)
        assertEquals("Corgi", parsed.breed)
        assertEquals("6 tháng", parsed.ageText)
        assertEquals(7.2, parsed.weightKg, 0.01)
        assertEquals(2, parsed.suggestedVaccines.size)
        assertEquals("Vaccine 5 trong 1", parsed.suggestedVaccines[0].vaccineName)
        assertEquals(14, parsed.suggestedVaccines[0].daysFromNow)

        val fallback = GeminiPetScanner.parseScanResultJson("not valid json")
        assertEquals("Chó", fallback.species)

        assertTrue(GeminiPetScanner.isTransientOverloadError("This model is currently experiencing high demand."))
        assertFalse(GeminiPetScanner.isTransientOverloadError("Firebase App Check token is invalid."))
        assertTrue(GeminiPetScanner.mapAiErrorMessage("This model is currently experiencing high demand.").contains("quá tải"))
    }

    @Test
    fun `notificationHelper parses schedule hours and avoids past trigger timestamps`() {
        assertEquals(8 to 30, NotificationHelper.parseHourMinute("08:30 AM"))
        assertEquals(9 to 15, NotificationHelper.parseHourMinute("09:15"))
        assertEquals(14 to 5, NotificationHelper.parseHourMinute("14:05"))
        assertNull(NotificationHelper.parseHourMinute("invalid"))

        val now = 1_700_000_000_000L
        val pastVacc = NotificationHelper.computeVaccinationTriggerMillis(now - 100_000_000L, reminderDaysBefore = 3L, nowMillis = now)
        assertNull(pastVacc)

        val futureVacc = NotificationHelper.computeVaccinationTriggerMillis(now + 10L * 86_400_000L, reminderDaysBefore = 3L, nowMillis = now)
        assertNotNull(futureVacc)
        assertTrue(futureVacc!! > now)

        val nextDaily = NotificationHelper.computeNextDailyTriggerMillis(hour = 8, minute = 0, endDateMillis = 0L, nowMillis = now)
        assertNotNull(nextDaily)
        assertTrue(nextDaily!! > now)

        val parsedSchedMillis = NotificationHelper.parseScheduleMillis("15/12/2026", "09:00")
        assertNotNull(parsedSchedMillis)
        assertTrue(parsedSchedMillis!! > 0L)
    }

    @Test
    fun `buildPetSummaryText formats pet summary without emojis`() {
        val pets = listOf(
            PetModel(
                id = "p1",
                name = "Bông",
                species = "Mèo",
                breed = "ALN",
                age = "1 tuổi",
                weight = "4.2 kg",
                weightKg = 4.2,
                gender = "Cái",
                notes = "Ăn hạt Royal Canin",
            )
        )
        val vaccinations = listOf(
            VaccinationModel(
                id = "v1",
                petId = "p1",
                title = "4 bệnh mèo",
                dateTime = "10/12/2026",
                completed = false,
            )
        )
        val text = buildPetSummaryText("Minh", pets, vaccinations, AppSettings())
        assertTrue(text.contains("Bông (Mèo - ALN)"))
        assertTrue(text.contains("4 bệnh mèo"))
        assertTrue(text.contains("4.2 kg"))
        assertFalse(text.contains(Regex("[\uD800-\uDBFF]")))
    }

    @Test
    fun `firestore mapping preserves isCompleted and isFavorite property names`() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val appName = "test-firestore-mapping"
        val app = FirebaseApp.getApps(context).firstOrNull { it.name == appName }
            ?: FirebaseApp.initializeApp(
                context,
                FirebaseOptions.Builder()
                    .setProjectId("test-project")
                    .setApplicationId("1:123456:android:abcdef")
                    .setApiKey("test-api-key")
                    .build(),
                appName,
            )
        val firestore = FirebaseFirestore.getInstance(app)

        val scheduleRef = firestore.document("users/u1/schedules/s_1")
        val decodedSchedule = CustomClassMapper.convertToCustomClass(
            mapOf(
                "title" to "Tiêm ngừa",
                "petId" to "pet_1",
                "petName" to "ba",
                "dateText" to "29/11/2026",
                "timeText" to "16:50",
                "isCompleted" to true,
            ),
            ScheduleModel::class.java,
            scheduleRef,
        )
        assertEquals("s_1", decodedSchedule.id)
        assertTrue(decodedSchedule.isCompleted)

        @Suppress("UNCHECKED_CAST")
        val encodedSchedule = CustomClassMapper.convertToPlainJavaTypes(decodedSchedule) as Map<String, Any?>
        assertEquals(true, encodedSchedule["isCompleted"])

        val petRef = firestore.document("users/u1/pets/pet_1")
        val decodedPet = CustomClassMapper.convertToCustomClass(
            mapOf(
                "name" to "Milo",
                "isFavorite" to true,
            ),
            PetModel::class.java,
            petRef,
        )
        assertEquals("pet_1", decodedPet.id)
        assertTrue(decodedPet.isFavorite)

        @Suppress("UNCHECKED_CAST")
        val encodedPet = CustomClassMapper.convertToPlainJavaTypes(decodedPet) as Map<String, Any?>
        assertEquals(true, encodedPet["isFavorite"])
    }

    @Test
    fun `settingsRepository persists toggled saved place ids`() = runTest {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val repo = SettingsRepository(context)
        val initial = repo.savedPlaceIdsFlow.first()
        repo.toggleSavedPlaceId("osm_node_99")
        val afterAdd = repo.savedPlaceIdsFlow.first()
        assertEquals("osm_node_99" !in initial, "osm_node_99" in afterAdd)
        repo.toggleSavedPlaceId("osm_node_99")
        assertEquals(initial, repo.savedPlaceIdsFlow.first())
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun `mapViewModel cancels stale searches and clears places when new area has no results`() = runTest {
        Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
        val vmStore = ViewModelStore()
        try {
            val hcmGate = CompletableDeferred<Unit>()
            val fakePlaces = object : PlacesRepository() {
                override suspend fun searchNearbyPetFacilities(
                    lat: Double,
                    lon: Double,
                    radiusMeters: Int,
                ): Result<List<PetPlaceModel>> {
                    return when {
                        lat == 10.7769 -> {
                            hcmGate.await()
                            Result.success(listOf(PetPlaceModel(id = "hcm_1", name = "HCM Vet", lat = lat, lng = lon)))
                        }
                        lat == 21.0285 -> Result.success(emptyList())
                        else -> Result.success(listOf(PetPlaceModel(id = "dn_1", name = "Da Nang Vet", lat = lat, lng = lon)))
                    }
                }

                override suspend fun geocodeArea(areaName: String): Result<Pair<Double, Double>> =
                    if (areaName == "Hà Nội") Result.success(21.0285 to 105.8542)
                    else Result.success(16.0544 to 108.2022)

                override suspend fun fetchRoute(
                    fromLat: Double,
                    fromLon: Double,
                    toLat: Double,
                    toLon: Double,
                ): Result<RouteInfo> = Result.success(
                    RouteInfo(
                        points = listOf(fromLat to fromLon, toLat to toLon),
                        distanceMeters = 1200.0,
                        durationSeconds = 180.0,
                    )
                )
            }

            PetRepository.resetToDefaults()
            val vm = MapViewModel(repository = PetRepository, placesRepository = fakePlaces)
            vmStore.put("test", vm)
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                vm.uiState.collect {}
            }

            // Starts clean without hardcoded mock places before real fetch runs.
            assertTrue(vm.uiState.value.places.isEmpty())

            // Start a slower HCM search and verify faster Đà Nẵng search cancels it cleanly.
            vm.loadNearbyFromCoordinates(10.7769, 106.7009, "TP. HCM")
            vm.searchByAreaName("Đà Nẵng")
            assertEquals("Đà Nẵng", vm.uiState.value.locationLabel)
            assertFalse(vm.uiState.value.isLoading)
            assertEquals(listOf("dn_1"), vm.uiState.value.places.map { it.id })

            // Unblock the stale HCM job and verify it does not overwrite Đà Nẵng.
            hcmGate.complete(Unit)
            assertEquals(listOf("dn_1"), vm.uiState.value.places.map { it.id })

            // Requesting route draws real route coordinates and updates routeTargetPlaceId.
            val dnPlace = vm.uiState.value.places.first()
            vm.requestRouteTo(dnPlace)
            assertEquals("dn_1", vm.uiState.value.routeTargetPlaceId)
            assertEquals(2, vm.uiState.value.activeRoute?.points?.size)

            // Empty result for Hà Nội must clear stale places and active route.
            vm.searchByAreaName("Hà Nội")
            assertEquals("Hà Nội", vm.uiState.value.locationLabel)
            assertTrue(vm.uiState.value.places.isEmpty())
            assertNull(vm.uiState.value.activeRoute)
            assertNotNull(vm.uiState.value.errorMessage)
        } finally {
            vmStore.clear()
            Dispatchers.resetMain()
        }
    }

    @Test
    fun `handleFirestoreError reports permission-denied to Crashlytics and skips standalone cancellation`() {
        val previousReporter = firestoreCrashlyticsReporter
        val recorded = mutableListOf<Triple<Throwable, OperationType, String?>>()
        firestoreCrashlyticsReporter = { rootError, opType, path, _ ->
            recorded += Triple(rootError, opType, path)
        }
        try {
            val permissionDenied = FirebaseFirestoreException(
                "Missing or insufficient permissions.",
                FirebaseFirestoreException.Code.PERMISSION_DENIED,
            )
            val wrapped = RuntimeException("wrapper", permissionDenied)

            val json = handleFirestoreError(wrapped, OperationType.LIST, "users/u1/pets")
            assertTrue(json.contains("Missing or insufficient permissions."))
            assertEquals(1, recorded.size)
            assertEquals(permissionDenied, recorded.single().first)
            assertEquals(OperationType.LIST, recorded.single().second)
            assertEquals("users/u1/pets", recorded.single().third)

            handleFirestoreError(CancellationException("cancelled"), OperationType.GET, "users/u1")
            assertEquals(1, recorded.size)
        } finally {
            firestoreCrashlyticsReporter = previousReporter
        }

        // Default Crashlytics reporter must not crash when Firebase is not initialized in unit tests.
        val fallbackJson = handleFirestoreError(
            FirebaseFirestoreException("Denied", FirebaseFirestoreException.Code.PERMISSION_DENIED),
            OperationType.WRITE,
            "users/u1",
        )
        assertTrue(fallbackJson.contains("Denied"))
    }

    @Test
    fun `resolveMedicalRecordPhotoUri rejects legacy flag and missing files while keeping valid uris`() {
        assertNull(resolveMedicalRecordPhotoUri(null))
        assertNull(resolveMedicalRecordPhotoUri(""))
        assertNull(resolveMedicalRecordPhotoUri("attached"))
        assertNull(resolveMedicalRecordPhotoUri("file:///nonexistent/path/photo.jpg"))
        assertEquals("https://example.com/pet.jpg", resolveMedicalRecordPhotoUri(" https://example.com/pet.jpg "))
        assertEquals("content://media/external/images/1", resolveMedicalRecordPhotoUri("content://media/external/images/1"))

        val tempFile = java.io.File.createTempFile("medical_record_", ".jpg")
        try {
            val androidFileUri = android.net.Uri.fromFile(tempFile).toString()
            assertEquals(androidFileUri, resolveMedicalRecordPhotoUri(androidFileUri))
            val javaFileUri = tempFile.toURI().toString()
            assertEquals(javaFileUri, resolveMedicalRecordPhotoUri(javaFileUri))
        } finally {
            tempFile.delete()
        }
    }

    @Test
    fun `buildCalendarEntries includes upcoming vaccinations and active medications`() {
        val todayStr = DateUtils.formatDate(DateUtils.startOfTodayMillis())
        val tomorrowMillis = DateUtils.daysFromNowMillis(1)
        val tomorrowStr = DateUtils.formatDate(tomorrowMillis)
        val pets = listOf(PetModel(id = "p1", name = "Milo"))

        val schedules = listOf(
            ScheduleModel(
                id = "s1",
                title = "cơm tấm nước tương",
                petId = "p1",
                petName = "Milo",
                dateText = tomorrowStr,
                timeOrDateLabel = "Ngày mai",
                triggerAtMillis = tomorrowMillis,
            )
        )
        val vaccinations = listOf(
            VaccinationModel(
                id = "v1",
                petId = "p1",
                title = "Kennel Cough",
                dateTime = tomorrowStr,
                status = "Sắp tới",
                scheduledDateMillis = tomorrowMillis,
                completed = false,
            ),
            VaccinationModel(
                id = "v2",
                petId = "p1",
                title = "Dại",
                dateTime = todayStr,
                status = "Đã tiêm",
                completed = true,
            ),
        )
        val medications = listOf(
            MedicationModel(
                id = "m1",
                petId = "p1",
                name = "Omega 3",
                dosage = "1 viên",
                scheduleTime = "08:00 • mỗi ngày",
                status = "Đang dùng",
                reminderHour = 8L,
                reminderMinute = 0L,
                active = true,
            ),
            MedicationModel(
                id = "m2",
                petId = "p1",
                name = "Kháng sinh cũ",
                status = "Đã xong",
                active = false,
            ),
        )

        val (todayItems, upcomingItems) = buildCalendarEntries(
            schedules = schedules,
            vaccinations = vaccinations,
            medications = medications,
            pets = pets,
        )

        assertEquals(1, todayItems.size)
        assertEquals(CalendarItemType.MEDICATION, todayItems.single().type)
        assertEquals("Omega 3", todayItems.single().title)
        assertEquals("08:00", todayItems.single().timeOrDateLabel)
        assertEquals("Milo", todayItems.single().petName)
        assertEquals("Thuốc", todayItems.single().badge)
        assertFalse(todayItems.single().isCompleted)

        val (takenTodayItems, _) = buildCalendarEntries(
            schedules = emptyList(),
            vaccinations = emptyList(),
            medications = listOf(medications.first().copy(lastTakenDateKey = DateUtils.todayKey())),
            pets = pets,
        )
        assertTrue(takenTodayItems.single().isCompleted)

        assertEquals(2, upcomingItems.size)
        assertTrue(upcomingItems.any { it.type == CalendarItemType.SCHEDULE && it.title == "cơm tấm nước tương" })
        val vacEntry = upcomingItems.first { it.type == CalendarItemType.VACCINATION }
        assertEquals("Kennel Cough", vacEntry.title)
        assertEquals("Ngày mai", vacEntry.timeOrDateLabel)
        assertTrue(vacEntry.subtitle.contains("Milo"))
    }
}
