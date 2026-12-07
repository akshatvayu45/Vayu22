package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Apartment
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.MeetingRoom
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.CampusSnapshot
import com.example.data.local.TimetableSlotEntity
import com.example.data.local.UserRole
import com.example.domain.CampusConstants
import com.example.ui.components.MetricTile
import com.example.ui.components.MonoCodeChip
import com.example.ui.components.RolePill
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.CrimsonContainer
import com.example.ui.theme.CrimsonDanger
import com.example.ui.theme.CrimsonOnContainer
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.IndigoVibrant
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.TealAccent
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun AdminDashboardScreen(
    snapshot: CampusSnapshot,
    onNavigateToManage: (Int) -> Unit,
    onNavigateToTimetable: () -> Unit,
    modifier: Modifier = Modifier
) {
    val studentCount = snapshot.users.count { it.role == UserRole.STUDENT }
    val teacherCount = snapshot.users.count { it.role == UserRole.TEACHER }
    val courseCount = snapshot.courses.size
    val roomCount = snapshot.rooms.size

    val usersById = snapshot.users.associateBy { it.id }
    val sessionsById = snapshot.sessions.associateBy { it.id }
    val slotsById = snapshot.slots.associateBy { it.id }
    val sectionsById = snapshot.sections.associateBy { it.id }
    val coursesById = snapshot.courses.associateBy { it.id }
    val dateFmt = remember { SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US) }

    val deptSubtitle = snapshot.departments.firstOrNull()?.let {
        "Department of ${it.name} · Academic year 2026-27"
    } ?: "Academic Operations Overview"

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column {
                Text(
                    text = "Administrator Dashboard",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = deptSubtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MetricTile(
                    title = "Students",
                    value = studentCount.toString(),
                    icon = Icons.Filled.Group,
                    tint = IndigoVibrant,
                    onClick = { onNavigateToManage(0) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("metric_students")
                )
                MetricTile(
                    title = "Teachers",
                    value = teacherCount.toString(),
                    icon = Icons.Filled.Person,
                    tint = TealAccent,
                    onClick = { onNavigateToManage(0) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("metric_teachers")
                )
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MetricTile(
                    title = "Courses",
                    value = courseCount.toString(),
                    icon = Icons.Filled.Book,
                    tint = EmeraldSuccess,
                    onClick = { onNavigateToManage(1) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("metric_courses")
                )
                MetricTile(
                    title = "Rooms",
                    value = roomCount.toString(),
                    icon = Icons.Filled.MeetingRoom,
                    tint = AmberWarning,
                    onClick = { onNavigateToManage(2) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("metric_rooms")
                )
            }
        }

        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = MaterialTheme.shapes.medium,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Quick actions",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = { onNavigateToManage(0) },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("quick_manage_users")
                        ) {
                            Text("Manage users", maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        Button(
                            onClick = { onNavigateToManage(1) },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("quick_manage_courses")
                        ) {
                            Text("Courses", maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { onNavigateToManage(2) },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("quick_manage_rooms")
                        ) {
                            Text("Rooms & Depts", maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        OutlinedButton(
                            onClick = onNavigateToTimetable,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("quick_timetable_slots")
                        ) {
                            Text("Timetable slots", maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = "${snapshot.slots.size} timetable slots scheduled · ${snapshot.sessions.size} attendance sessions held so far",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = MaterialTheme.shapes.medium,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Recent attendance activity",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(Modifier.height(10.dp))
                    val recent = snapshot.records.take(6)
                    if (recent.isEmpty()) {
                        Text(
                            text = "No attendance records yet.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        recent.forEachIndexed { idx, record ->
                            val student = usersById[record.studentId]
                            val session = sessionsById[record.sessionId]
                            val slot = session?.let { slotsById[it.slotId] }
                            val section = slot?.let { sectionsById[it.sectionId] }
                            val course = section?.let { coursesById[it.courseId] }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = student?.fullName ?: "Student",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Medium
                                    )
                                    Text(
                                        text = student?.registrationNo?.ifBlank { student.username } ?: "",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                MonoCodeChip(text = course?.code ?: "—")
                                Spacer(Modifier.width(10.dp))
                                Text(
                                    text = dateFmt.format(Date(record.markedAtMillis)),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (idx < recent.lastIndex) {
                                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AdminManageScreen(
    snapshot: CampusSnapshot,
    initialTab: Int = 0,
    onCreateUser: (String, String, String, UserRole, String, Long?) -> Unit,
    onCreateDepartment: (String, String) -> Unit,
    onCreateCourse: (String, String, Int, Long) -> Unit,
    onCreateSection: (Long, String, String, Long) -> Unit,
    onCreateRoom: (String, Int) -> Unit,
    onToggleEnrollment: (Long, Long) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedTab by rememberSaveable(initialTab) { mutableIntStateOf(initialTab) }
    var showAddUserDialog by remember { mutableStateOf(false) }
    var showAddCourseDialog by remember { mutableStateOf(false) }
    var showAddSectionDialog by remember { mutableStateOf(false) }
    var showAddRoomDialog by remember { mutableStateOf(false) }
    var showAddDeptDialog by remember { mutableStateOf(false) }

    val usersById = snapshot.users.associateBy { it.id }
    val coursesById = snapshot.courses.associateBy { it.id }
    val deptsById = snapshot.departments.associateBy { it.id }
    val sections = snapshot.sections

    var selectedSectionId by rememberSaveable { mutableLongStateOf(sections.firstOrNull()?.id ?: 0L) }
    val activeSectionId = if (sections.any { it.id == selectedSectionId }) selectedSectionId else (sections.firstOrNull()?.id ?: 0L)

    Box(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            Text(
                text = "Campus Directory & Setup",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
            Spacer(Modifier.height(10.dp))

            val tabs = listOf("Users", "Courses", "Rooms", "Enrol")
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                tabs.forEachIndexed { idx, label ->
                    SegmentedButton(
                        selected = selectedTab == idx,
                        onClick = { selectedTab = idx },
                        shape = SegmentedButtonDefaults.itemShape(index = idx, count = tabs.size),
                        modifier = Modifier.testTag("manage_tab_$idx")
                    ) {
                        Text(label, maxLines = 1)
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            when (selectedTab) {
                0 -> {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(bottom = 84.dp)
                    ) {
                        items(snapshot.users, key = { it.id }) { user ->
                            Card(
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(user.fullName, style = MaterialTheme.typography.titleSmall)
                                        Text(
                                            text = "@${user.username}" + if (user.registrationNo.isNotBlank()) " · ${user.registrationNo}" else "",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    RolePill(role = user.role)
                                }
                            }
                        }
                    }
                }
                1 -> {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(bottom = 84.dp)
                    ) {
                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = { showAddCourseDialog = true },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("add_course_button")
                                ) {
                                    Icon(Icons.Filled.Add, contentDescription = null)
                                    Spacer(Modifier.width(6.dp))
                                    Text("Course")
                                }
                                OutlinedButton(
                                    onClick = { showAddSectionDialog = true },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("add_section_button")
                                ) {
                                    Icon(Icons.Filled.Add, contentDescription = null)
                                    Spacer(Modifier.width(6.dp))
                                    Text("Section")
                                }
                            }
                        }
                        items(snapshot.sections, key = { it.id }) { sec ->
                            val course = coursesById[sec.courseId]
                            val teacher = usersById[sec.teacherId]
                            val enrolledCount = snapshot.enrollments.count { it.sectionId == sec.id }
                            Card(
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            MonoCodeChip(text = course?.code ?: "—")
                                            Spacer(Modifier.width(8.dp))
                                            Text(
                                                text = course?.title ?: "Course",
                                                style = MaterialTheme.typography.titleSmall,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        Spacer(Modifier.height(4.dp))
                                        Text(
                                            text = "Section: ${sec.name} · ${sec.academicYear} · Teacher: ${teacher?.fullName ?: "—"}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = "$enrolledCount enrolled",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = IndigoVibrant
                                    )
                                }
                            }
                        }
                    }
                }
                2 -> {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(bottom = 84.dp)
                    ) {
                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = { showAddRoomDialog = true },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("add_room_button")
                                ) {
                                    Icon(Icons.Filled.Add, contentDescription = null)
                                    Spacer(Modifier.width(6.dp))
                                    Text("Room")
                                }
                                OutlinedButton(
                                    onClick = { showAddDeptDialog = true },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("add_dept_button")
                                ) {
                                    Icon(Icons.Filled.Add, contentDescription = null)
                                    Spacer(Modifier.width(6.dp))
                                    Text("Department")
                                }
                            }
                        }
                        item {
                            Text("Classrooms & Labs", style = MaterialTheme.typography.titleSmall)
                        }
                        items(snapshot.rooms, key = { it.id }) { room ->
                            Card(
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Filled.MeetingRoom, contentDescription = null, tint = IndigoVibrant)
                                        Spacer(Modifier.width(10.dp))
                                        Text(room.name, style = MaterialTheme.typography.titleSmall)
                                    }
                                    Text(
                                        text = "Capacity ${room.capacity}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                        item {
                            Spacer(Modifier.height(6.dp))
                            Text("Departments", style = MaterialTheme.typography.titleSmall)
                        }
                        items(snapshot.departments, key = { it.id }) { dept ->
                            Card(
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                        Icon(Icons.Filled.Apartment, contentDescription = null, tint = TealAccent)
                                        Spacer(Modifier.width(10.dp))
                                        Text(dept.name, style = MaterialTheme.typography.bodyMedium)
                                    }
                                    MonoCodeChip(text = dept.code)
                                }
                            }
                        }
                    }
                }
                3 -> {
                    val students = snapshot.users.filter { it.role == UserRole.STUDENT }
                    val enrolledIds = snapshot.enrollments
                        .filter { it.sectionId == activeSectionId }
                        .map { it.studentId }
                        .toSet()
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(bottom = 84.dp)
                    ) {
                        item {
                            Text(
                                text = "Select Section",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.height(6.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                sections.take(4).forEach { sec ->
                                    val cCode = coursesById[sec.courseId]?.code ?: sec.name
                                    FilterChip(
                                        selected = activeSectionId == sec.id,
                                        onClick = { selectedSectionId = sec.id },
                                        label = { Text(cCode) }
                                    )
                                }
                            }
                            if (sections.size > 4) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    sections.drop(4).forEach { sec ->
                                        val cCode = coursesById[sec.courseId]?.code ?: sec.name
                                        FilterChip(
                                            selected = activeSectionId == sec.id,
                                            onClick = { selectedSectionId = sec.id },
                                            label = { Text(cCode) }
                                        )
                                    }
                                }
                            }
                        }
                        items(students, key = { it.id }) { stu ->
                            val isEnrolled = stu.id in enrolledIds
                            Card(
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(stu.fullName, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                                        Text(
                                            text = stu.registrationNo.ifBlank { stu.username },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Switch(
                                        checked = isEnrolled,
                                        onCheckedChange = {
                                            if (activeSectionId > 0L) {
                                                onToggleEnrollment(stu.id, activeSectionId)
                                            }
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        if (selectedTab == 0) {
            FloatingActionButton(
                onClick = { showAddUserDialog = true },
                containerColor = IndigoVibrant,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(16.dp)
                    .testTag("fab_add_user")
            ) {
                Icon(Icons.Filled.Add, contentDescription = "Add user")
            }
        }
    }

    if (showAddUserDialog) {
        AddUserDialog(
            departments = snapshot.departments,
            onDismiss = { showAddUserDialog = false },
            onSave = { uname, fname, pass, role, reg, deptId ->
                onCreateUser(uname, fname, pass, role, reg, deptId)
                showAddUserDialog = false
            }
        )
    }
    if (showAddCourseDialog) {
        AddCourseDialog(
            departments = snapshot.departments,
            onDismiss = { showAddCourseDialog = false },
            onSave = { code, title, credits, deptId ->
                onCreateCourse(code, title, credits, deptId)
                showAddCourseDialog = false
            }
        )
    }
    if (showAddSectionDialog) {
        AddSectionDialog(
            courses = snapshot.courses,
            teachers = snapshot.users.filter { it.role == UserRole.TEACHER },
            onDismiss = { showAddSectionDialog = false },
            onSave = { courseId, name, year, teacherId ->
                onCreateSection(courseId, name, year, teacherId)
                showAddSectionDialog = false
            }
        )
    }
    if (showAddRoomDialog) {
        AddRoomDialog(
            onDismiss = { showAddRoomDialog = false },
            onSave = { name, cap ->
                onCreateRoom(name, cap)
                showAddRoomDialog = false
            }
        )
    }
    if (showAddDeptDialog) {
        AddDepartmentDialog(
            onDismiss = { showAddDeptDialog = false },
            onSave = { name, code ->
                onCreateDepartment(name, code)
                showAddDeptDialog = false
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminTimetableScreen(
    snapshot: CampusSnapshot,
    clashMessages: List<String>,
    onSaveSlot: (sectionId: Long, roomId: Long, day: Int, startMinutes: Int, endMinutes: Int, editSlotId: Long?) -> Unit,
    onDeleteSlot: (Long) -> Unit,
    onClearClashes: () -> Unit,
    modifier: Modifier = Modifier
) {
    val coursesById = snapshot.courses.associateBy { it.id }
    val usersById = snapshot.users.associateBy { it.id }
    val sectionsById = snapshot.sections.associateBy { it.id }
    val roomsById = snapshot.rooms.associateBy { it.id }

    var editingSlot by remember { mutableStateOf<TimetableSlotEntity?>(null) }
    var selectedSectionId by remember(snapshot.sections) { mutableLongStateOf(snapshot.sections.firstOrNull()?.id ?: 0L) }
    var selectedRoomId by remember(snapshot.rooms) { mutableLongStateOf(snapshot.rooms.firstOrNull()?.id ?: 0L) }
    var selectedDay by rememberSaveable { mutableIntStateOf(0) }
    var startMinutes by rememberSaveable { mutableIntStateOf(9 * 60 + 30) }
    var endMinutes by rememberSaveable { mutableIntStateOf(10 * 60 + 30) }

    val timeOptions = remember {
        (8 * 60..17 * 60 + 45 step 15).toList()
    }

    var sectionMenuOpen by remember { mutableStateOf(false) }
    var roomMenuOpen by remember { mutableStateOf(false) }
    var startMenuOpen by remember { mutableStateOf(false) }
    var endMenuOpen by remember { mutableStateOf(false) }

    val activeSection = sectionsById[selectedSectionId] ?: snapshot.sections.firstOrNull()
    val activeRoom = roomsById[selectedRoomId] ?: snapshot.rooms.firstOrNull()

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Column {
                Text(
                    text = "Timetable Slots",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "Add or edit a class slot. Clashes are checked automatically before saving.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        item {
            AnimatedVisibility(visible = clashMessages.isNotEmpty()) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = CrimsonContainer),
                    border = BorderStroke(1.dp, CrimsonDanger.copy(alpha = 0.5f)),
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("clash_warning_banner")
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Filled.Warning,
                                    contentDescription = "Clash warning",
                                    tint = CrimsonOnContainer,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "Slot not saved — clash detected",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = CrimsonOnContainer
                                )
                            }
                            IconButton(onClick = onClearClashes) {
                                Icon(Icons.Filled.Close, contentDescription = "Dismiss", tint = CrimsonOnContainer)
                            }
                        }
                        Spacer(Modifier.height(4.dp))
                        clashMessages.forEach { msg ->
                            Text(
                                text = "• $msg",
                                style = MaterialTheme.typography.bodySmall,
                                color = CrimsonOnContainer
                            )
                        }
                    }
                }
            }
        }

        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                shape = MaterialTheme.shapes.medium
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (editingSlot == null) "Add new slot" else "Edit slot #${editingSlot?.id}",
                            style = MaterialTheme.typography.titleMedium
                        )
                        if (editingSlot != null) {
                            TextButton(onClick = { editingSlot = null }) {
                                Text("Cancel edit")
                            }
                        }
                    }

                    // Section Dropdown
                    ExposedDropdownMenuBox(
                        expanded = sectionMenuOpen,
                        onExpandedChange = { sectionMenuOpen = !sectionMenuOpen }
                    ) {
                        val secCourse = activeSection?.let { coursesById[it.courseId] }
                        val secLabel = if (activeSection != null && secCourse != null) {
                            "${secCourse.code} · ${secCourse.title} (${usersById[activeSection.teacherId]?.fullName ?: ""})"
                        } else {
                            "Select section"
                        }
                        OutlinedTextField(
                            value = secLabel,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Section") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = sectionMenuOpen) },
                            modifier = Modifier
                                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                .fillMaxWidth()
                                .testTag("slot_section_dropdown")
                        )
                        ExposedDropdownMenu(
                            expanded = sectionMenuOpen,
                            onDismissRequest = { sectionMenuOpen = false }
                        ) {
                            snapshot.sections.forEach { sec ->
                                val c = coursesById[sec.courseId]
                                val t = usersById[sec.teacherId]
                                DropdownMenuItem(
                                    text = { Text("${c?.code ?: ""} · ${c?.title ?: sec.name} (${t?.fullName ?: ""})") },
                                    onClick = {
                                        selectedSectionId = sec.id
                                        sectionMenuOpen = false
                                    }
                                )
                            }
                        }
                    }

                    // Room Dropdown
                    ExposedDropdownMenuBox(
                        expanded = roomMenuOpen,
                        onExpandedChange = { roomMenuOpen = !roomMenuOpen }
                    ) {
                        OutlinedTextField(
                            value = activeRoom?.let { "${it.name} (cap ${it.capacity})" } ?: "Select room",
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Room") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = roomMenuOpen) },
                            modifier = Modifier
                                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                .fillMaxWidth()
                                .testTag("slot_room_dropdown")
                        )
                        ExposedDropdownMenu(
                            expanded = roomMenuOpen,
                            onDismissRequest = { roomMenuOpen = false }
                        ) {
                            snapshot.rooms.forEach { r ->
                                DropdownMenuItem(
                                    text = { Text("${r.name} (capacity ${r.capacity})") },
                                    onClick = {
                                        selectedRoomId = r.id
                                        roomMenuOpen = false
                                    }
                                )
                            }
                        }
                    }

                    // Day selector chips
                    Text("Day", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        CampusConstants.DAYS.forEachIndexed { idx, dayName ->
                            FilterChip(
                                selected = selectedDay == idx,
                                onClick = { selectedDay = idx },
                                label = { Text(dayName, maxLines = 1) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    // Start & End Time Dropdowns
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        ExposedDropdownMenuBox(
                            expanded = startMenuOpen,
                            onExpandedChange = { startMenuOpen = !startMenuOpen },
                            modifier = Modifier.weight(1f)
                        ) {
                            OutlinedTextField(
                                value = CampusConstants.formatMinutes12h(startMinutes),
                                onValueChange = {},
                                readOnly = true,
                                label = { Text("Start") },
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = startMenuOpen) },
                                modifier = Modifier
                                    .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                    .fillMaxWidth()
                                    .testTag("slot_start_dropdown")
                            )
                            ExposedDropdownMenu(
                                expanded = startMenuOpen,
                                onDismissRequest = { startMenuOpen = false }
                            ) {
                                timeOptions.forEach { mins ->
                                    DropdownMenuItem(
                                        text = { Text(CampusConstants.formatMinutes12h(mins)) },
                                        onClick = {
                                            startMinutes = mins
                                            startMenuOpen = false
                                        }
                                    )
                                }
                            }
                        }

                        ExposedDropdownMenuBox(
                            expanded = endMenuOpen,
                            onExpandedChange = { endMenuOpen = !endMenuOpen },
                            modifier = Modifier.weight(1f)
                        ) {
                            OutlinedTextField(
                                value = CampusConstants.formatMinutes12h(endMinutes),
                                onValueChange = {},
                                readOnly = true,
                                label = { Text("End") },
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = endMenuOpen) },
                                modifier = Modifier
                                    .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                    .fillMaxWidth()
                                    .testTag("slot_end_dropdown")
                            )
                            ExposedDropdownMenu(
                                expanded = endMenuOpen,
                                onDismissRequest = { endMenuOpen = false }
                            ) {
                                timeOptions.forEach { mins ->
                                    DropdownMenuItem(
                                        text = { Text(CampusConstants.formatMinutes12h(mins)) },
                                        onClick = {
                                            endMinutes = mins
                                            endMenuOpen = false
                                        }
                                    )
                                }
                            }
                        }
                    }

                    Button(
                        onClick = {
                            if (activeSection != null && activeRoom != null) {
                                onSaveSlot(
                                    activeSection.id,
                                    activeRoom.id,
                                    selectedDay,
                                    startMinutes,
                                    endMinutes,
                                    editingSlot?.id
                                )
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = IndigoVibrant),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("save_slot_button")
                    ) {
                        Icon(Icons.Filled.Schedule, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(if (editingSlot == null) "Save slot" else "Update slot")
                    }
                }
            }
        }

        item {
            Text(
                text = "Current timetable (${snapshot.slots.size} slots)",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(top = 4.dp)
            )
        }

        items(snapshot.slots, key = { it.id }) { slot ->
            val section = sectionsById[slot.sectionId]
            val course = section?.let { coursesById[it.courseId] }
            val teacher = section?.let { usersById[it.teacherId] }
            val room = roomsById[slot.roomId]
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                shape = MaterialTheme.shapes.medium
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            MonoCodeChip(text = CampusConstants.dayName(slot.day))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = CampusConstants.formatSlotRange(slot.startMinutes, slot.endMinutes),
                                fontFamily = JetBrainsMonoFontFamily,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Spacer(Modifier.width(8.dp))
                            MonoCodeChip(text = room?.name ?: "Room")
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "${course?.code ?: ""} · ${course?.title ?: "Class"}",
                            style = MaterialTheme.typography.titleSmall
                        )
                        Text(
                            text = "Teacher: ${teacher?.fullName ?: "—"} · Section ${section?.name ?: ""}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(
                        onClick = {
                            editingSlot = slot
                            selectedSectionId = slot.sectionId
                            selectedRoomId = slot.roomId
                            selectedDay = slot.day
                            startMinutes = slot.startMinutes
                            endMinutes = slot.endMinutes
                            onClearClashes()
                        }
                    ) {
                        Icon(Icons.Filled.Edit, contentDescription = "Edit slot")
                    }
                    IconButton(onClick = { onDeleteSlot(slot.id) }) {
                        Icon(Icons.Filled.Delete, contentDescription = "Delete slot", tint = CrimsonDanger)
                    }
                }
            }
        }
    }
}

@Composable
private fun AddUserDialog(
    departments: List<com.example.data.local.DepartmentEntity>,
    onDismiss: () -> Unit,
    onSave: (String, String, String, UserRole, String, Long?) -> Unit
) {
    var fullName by remember { mutableStateOf("") }
    var username by remember { mutableStateOf("") }
    var regNo by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("pass123") }
    var role by remember { mutableStateOf(UserRole.STUDENT) }
    var deptId by remember { mutableStateOf(departments.firstOrNull()?.id) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Campus User") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = fullName, onValueChange = { fullName = it }, label = { Text("Full Name") }, singleLine = true)
                OutlinedTextField(value = username, onValueChange = { username = it }, label = { Text("Username") }, singleLine = true)
                OutlinedTextField(value = regNo, onValueChange = { regNo = it }, label = { Text("Reg No. / Faculty ID") }, singleLine = true)
                OutlinedTextField(value = password, onValueChange = { password = it }, label = { Text("Initial Password (min 6)") }, singleLine = true)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    UserRole.entries.forEach { r ->
                        FilterChip(selected = role == r, onClick = { role = r }, label = { Text(r.label) })
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = { onSave(username, fullName, password, role, regNo, deptId) }) { Text("Save") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun AddCourseDialog(
    departments: List<com.example.data.local.DepartmentEntity>,
    onDismiss: () -> Unit,
    onSave: (String, String, Int, Long) -> Unit
) {
    var code by remember { mutableStateOf("") }
    var title by remember { mutableStateOf("") }
    var credits by remember { mutableStateOf("3") }
    val deptId = departments.firstOrNull()?.id ?: 1L

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Course") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = code, onValueChange = { code = it }, label = { Text("Course Code (e.g. CS306)") }, singleLine = true)
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Course Title") }, singleLine = true)
                OutlinedTextField(value = credits, onValueChange = { credits = it }, label = { Text("Credits") }, singleLine = true)
            }
        },
        confirmButton = {
            Button(onClick = { onSave(code, title, credits.toIntOrNull() ?: 3, deptId) }) { Text("Save") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun AddSectionDialog(
    courses: List<com.example.data.local.CourseEntity>,
    teachers: List<com.example.data.local.UserEntity>,
    onDismiss: () -> Unit,
    onSave: (Long, String, String, Long) -> Unit
) {
    var selectedCourseId by remember { mutableLongStateOf(courses.firstOrNull()?.id ?: 0L) }
    var selectedTeacherId by remember { mutableLongStateOf(teachers.firstOrNull()?.id ?: 0L) }
    var name by remember { mutableStateOf("5th Sem B") }
    var year by remember { mutableStateOf("2026-27") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Teaching Section") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Course", style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    courses.take(3).forEach { c ->
                        FilterChip(selected = selectedCourseId == c.id, onClick = { selectedCourseId = c.id }, label = { Text(c.code) })
                    }
                }
                Text("Teacher", style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    teachers.take(3).forEach { t ->
                        FilterChip(selected = selectedTeacherId == t.id, onClick = { selectedTeacherId = t.id }, label = { Text(t.fullName.substringBefore(" ")) })
                    }
                }
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Section Name") }, singleLine = true)
                OutlinedTextField(value = year, onValueChange = { year = it }, label = { Text("Academic Year") }, singleLine = true)
            }
        },
        confirmButton = {
            Button(onClick = { if (selectedCourseId > 0L && selectedTeacherId > 0L) onSave(selectedCourseId, name, year, selectedTeacherId) }) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun AddRoomDialog(
    onDismiss: () -> Unit,
    onSave: (String, Int) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var capacity by remember { mutableStateOf("60") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Room") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Room Name (e.g. C105)") }, singleLine = true)
                OutlinedTextField(value = capacity, onValueChange = { capacity = it }, label = { Text("Capacity") }, singleLine = true)
            }
        },
        confirmButton = {
            Button(onClick = { onSave(name, capacity.toIntOrNull() ?: 40) }) { Text("Save") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun AddDepartmentDialog(
    onDismiss: () -> Unit,
    onSave: (String, String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var code by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Department") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Department Name") }, singleLine = true)
                OutlinedTextField(value = code, onValueChange = { code = it }, label = { Text("Code (e.g. ECE)") }, singleLine = true)
            }
        },
        confirmButton = {
            Button(onClick = { onSave(name, code) }) { Text("Save") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
