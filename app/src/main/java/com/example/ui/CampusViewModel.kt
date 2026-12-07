package com.example.ui

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.CampusRepository
import com.example.data.CampusSnapshot
import com.example.data.MarkAttendanceResult
import com.example.data.local.AttendanceSessionEntity
import com.example.data.local.UserEntity
import com.example.data.local.UserRole
import com.example.domain.CampusConstants
import com.example.util.ReportExporter
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

sealed interface AuthUiState {
    data object Loading : AuthUiState
    data object Unauthenticated : AuthUiState
    data class Authenticated(val user: UserEntity) : AuthUiState
}

data class ActiveQrSessionUi(
    val session: AttendanceSessionEntity,
    val secondsUntilRefresh: Long,
    val secondsRemainingTtl: Long
)

class CampusViewModel(
    private val repository: CampusRepository
) : ViewModel() {

    val authState: StateFlow<AuthUiState> = repository.currentUser
        .map { user ->
            if (user == null) AuthUiState.Unauthenticated else AuthUiState.Authenticated(user)
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = AuthUiState.Loading
        )

    val campusSnapshot: StateFlow<CampusSnapshot> = repository.campusData
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = CampusSnapshot()
        )

    private val _authError = MutableStateFlow<String?>(null)
    val authError: StateFlow<String?> = _authError.asStateFlow()

    private val _clashMessages = MutableStateFlow<List<String>>(emptyList())
    val clashMessages: StateFlow<List<String>> = _clashMessages.asStateFlow()

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    private val _activeQrSession = MutableStateFlow<ActiveQrSessionUi?>(null)
    val activeQrSession: StateFlow<ActiveQrSessionUi?> = _activeQrSession.asStateFlow()

    private val _scanResult = MutableStateFlow<MarkAttendanceResult?>(null)
    val scanResult: StateFlow<MarkAttendanceResult?> = _scanResult.asStateFlow()

    private var qrTickerJob: Job? = null

    init {
        viewModelScope.launch {
            repository.ensureSeeded()
        }
    }

    fun clearAuthError() {
        _authError.value = null
    }

    fun clearClashMessages() {
        _clashMessages.value = emptyList()
    }

    fun clearStatusBanner() {
        _statusBanner.value = null
    }

    fun clearScanResult() {
        _scanResult.value = null
    }

    fun login(username: String, password: String) {
        viewModelScope.launch {
            _authError.value = null
            val res = repository.login(username, password)
            if (res.isFailure) {
                _authError.value = res.exceptionOrNull()?.message ?: "Invalid username or password."
            }
        }
    }

    fun quickDemoLogin(role: UserRole) {
        viewModelScope.launch {
            _authError.value = null
            val res = repository.quickDemoLogin(role)
            if (res.isFailure) {
                _authError.value = res.exceptionOrNull()?.message ?: "Failed to load demo account."
            }
        }
    }

    fun register(
        username: String,
        fullName: String,
        password: String,
        role: UserRole,
        registrationNo: String,
        departmentId: Long?
    ) {
        viewModelScope.launch {
            _authError.value = null
            val res = repository.registerUser(username, fullName, password, role, registrationNo, departmentId)
            if (res.isFailure) {
                _authError.value = res.exceptionOrNull()?.message ?: "Registration failed."
            }
        }
    }

    fun logout() {
        stopQrTicker()
        _activeQrSession.value = null
        _scanResult.value = null
        _clashMessages.value = emptyList()
        viewModelScope.launch {
            repository.logout()
        }
    }

    // --- Admin Actions ---
    fun createDepartment(name: String, code: String) {
        viewModelScope.launch {
            repository.createDepartment(name, code)
                .onSuccess { _statusBanner.value = "Department '$code' created." }
                .onFailure { _statusBanner.value = it.message ?: "Failed to create department." }
        }
    }

    fun createUser(
        username: String,
        fullName: String,
        password: String,
        role: UserRole,
        registrationNo: String,
        departmentId: Long?
    ) {
        viewModelScope.launch {
            repository.createUserAsAdmin(username, fullName, password, role, registrationNo, departmentId)
                .onSuccess { _statusBanner.value = "${role.label} '$fullName' added." }
                .onFailure { _statusBanner.value = it.message ?: "Failed to add user." }
        }
    }

    fun createCourse(code: String, title: String, credits: Int, departmentId: Long) {
        viewModelScope.launch {
            repository.createCourse(code, title, credits, departmentId)
                .onSuccess { _statusBanner.value = "Course '${code.uppercase()}' created." }
                .onFailure { _statusBanner.value = it.message ?: "Failed to create course." }
        }
    }

    fun createSection(courseId: Long, name: String, academicYear: String, teacherId: Long) {
        viewModelScope.launch {
            repository.createSection(courseId, name, academicYear, teacherId)
                .onSuccess { _statusBanner.value = "Section '$name' created." }
                .onFailure { _statusBanner.value = it.message ?: "Failed to create section." }
        }
    }

    fun toggleEnrollment(studentId: Long, sectionId: Long) {
        viewModelScope.launch {
            repository.toggleEnrollment(studentId, sectionId)
        }
    }

    fun createRoom(name: String, capacity: Int) {
        viewModelScope.launch {
            repository.createRoom(name, capacity)
                .onSuccess { _statusBanner.value = "Room '$name' added." }
                .onFailure { _statusBanner.value = it.message ?: "Failed to add room." }
        }
    }

    fun saveTimetableSlot(
        sectionId: Long,
        roomId: Long,
        day: Int,
        startMinutes: Int,
        endMinutes: Int,
        editSlotId: Long? = null,
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch {
            val clashes = repository.saveTimetableSlot(
                sectionId = sectionId,
                roomId = roomId,
                day = day,
                startMinutes = startMinutes,
                endMinutes = endMinutes,
                editSlotId = editSlotId
            )
            _clashMessages.value = clashes
            if (clashes.isEmpty()) {
                _statusBanner.value = if (editSlotId == null) "Timetable slot saved." else "Timetable slot updated."
                onSuccess()
            }
        }
    }

    fun deleteTimetableSlot(slotId: Long) {
        viewModelScope.launch {
            repository.deleteTimetableSlot(slotId)
            _statusBanner.value = "Timetable slot removed."
        }
    }

    // --- Teacher QR Session ---
    fun openSessionForSlot(slotId: Long) {
        viewModelScope.launch {
            val session = repository.openOrGetSession(slotId)
            startQrTicker(session)
        }
    }

    fun rotateActiveSessionNow() {
        val current = _activeQrSession.value?.session ?: return
        viewModelScope.launch {
            val updated = repository.rotateSessionToken(current.id)
            startQrTicker(updated)
        }
    }

    fun closeActiveSession() {
        val current = _activeQrSession.value?.session ?: return
        stopQrTicker()
        _activeQrSession.value = null
        viewModelScope.launch {
            repository.closeSession(current.id)
            _statusBanner.value = "Attendance session closed."
        }
    }

    fun toggleManualAttendance(sessionId: Long, studentId: Long) {
        viewModelScope.launch {
            repository.toggleManualAttendance(sessionId, studentId)
        }
    }

    private fun startQrTicker(initialSession: AttendanceSessionEntity) {
        stopQrTicker()
        qrTickerJob = viewModelScope.launch {
            var session = initialSession
            var lastRotatedAt = System.currentTimeMillis()
            while (isActive) {
                val now = System.currentTimeMillis()
                val elapsedSinceRotate = (now - lastRotatedAt) / 1000L
                if (elapsedSinceRotate >= CampusConstants.QR_ROTATION_SECONDS) {
                    session = repository.rotateSessionToken(session.id, now)
                    lastRotatedAt = now
                }
                val refreshIn = (CampusConstants.QR_ROTATION_SECONDS - ((now - lastRotatedAt) / 1000L)).coerceAtLeast(0L)
                val ttlLeft = ((session.expiresAtMillis - now) / 1000L).coerceAtLeast(0L)
                _activeQrSession.value = ActiveQrSessionUi(
                    session = session,
                    secondsUntilRefresh = refreshIn,
                    secondsRemainingTtl = ttlLeft
                )
                delay(1000L)
            }
        }
    }

    private fun stopQrTicker() {
        qrTickerJob?.cancel()
        qrTickerJob = null
    }

    // --- Student QR Scan ---
    fun submitScannedToken(studentId: Long, token: String) {
        viewModelScope.launch {
            val res = repository.markAttendanceByToken(studentId, token)
            _scanResult.value = res
        }
    }

    // --- Notices & Reports ---
    fun postNotice(
        authorId: Long,
        title: String,
        body: String,
        departmentId: Long?,
        sectionId: Long?,
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch {
            repository.postNotice(authorId, title, body, departmentId, sectionId)
                .onSuccess {
                    _statusBanner.value = "Notice posted."
                    onSuccess()
                }
                .onFailure {
                    _statusBanner.value = it.message ?: "Failed to post notice."
                }
        }
    }

    fun exportCsv(context: Context, user: UserEntity) {
        viewModelScope.launch {
            runCatching {
                val file = ReportExporter.exportCsv(context, campusSnapshot.value, user)
                ReportExporter.shareExportedFile(context, file, "text/csv")
                _statusBanner.value = "CSV exported: ${file.name}"
            }.onFailure {
                _statusBanner.value = "CSV export failed: ${it.message}"
            }
        }
    }

    fun exportPdf(context: Context, user: UserEntity) {
        viewModelScope.launch {
            runCatching {
                val file = ReportExporter.exportPdf(context, campusSnapshot.value, user)
                ReportExporter.shareExportedFile(context, file, "application/pdf")
                _statusBanner.value = "PDF exported: ${file.name}"
            }.onFailure {
                _statusBanner.value = "PDF export failed: ${it.message}"
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        stopQrTicker()
    }

    class Factory(private val context: Context) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return CampusViewModel(CampusRepository.getInstance(context)) as T
        }
    }
}
