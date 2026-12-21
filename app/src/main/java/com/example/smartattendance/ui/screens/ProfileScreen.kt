package com.example.smartattendance.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Badge
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.ui.semantics.Role
import com.example.smartattendance.ui.theme.ThemeMode
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.School
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.smartattendance.data.network.UserDto
import com.example.smartattendance.data.repository.ApiResult
import com.example.smartattendance.data.repository.SmartAttendanceRepository
import com.example.smartattendance.ui.components.staggeredEntrance
import com.example.smartattendance.ui.theme.ThemeState
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(
    userId: String,
    theme: ThemeState,
    onBack: () -> Unit
) {
    val id = userId.toLongOrNull() ?: 1L

    val viewModel: ProfileViewModel = androidx.hilt.navigation.compose.hiltViewModel()
    val user by viewModel::user
    val isLoading by viewModel::isLoading
    val loadError by viewModel::loadError
    var isEditing by viewModel::isEditing
    var editName by viewModel::editName
    var editDepartment by viewModel::editDepartment
    var editPhone by viewModel::editPhone
    val isSaving by viewModel::isSaving
    var saveError by viewModel::saveError
    var departmentMenu by remember { mutableStateOf(false) }
    var notificationsEnabled by remember { mutableStateOf(true) }
    LaunchedEffect(id) { viewModel.load(id) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Profile") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    if (user != null && !isEditing) {
                        IconButton(onClick = { isEditing = true }) {
                            Icon(Icons.Default.Edit, contentDescription = "Edit profile")
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer
                )
            )
        }
    ) { paddingValues ->
        when {
            isLoading -> Box(
                modifier = Modifier.fillMaxSize().padding(paddingValues),
                contentAlignment = Alignment.Center
            ) { CircularProgressIndicator() }

            loadError != null && user == null -> Box(
                modifier = Modifier.fillMaxSize().padding(paddingValues).padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Couldn't load profile", fontWeight = FontWeight.Bold)
                    Text(loadError ?: "", style = MaterialTheme.typography.bodySmall)
                    AppearancePicker(theme.mode, theme::select)
                }
            }

            else -> {
                val u = user!!
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(paddingValues)
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    item { DeviceButton() }
                    item { PushCard() }
                    item {
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .staggeredEntrance(0),
                            shape = MaterialTheme.shapes.large,
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.primaryContainer
                            )
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.surface,
                                    modifier = Modifier.size(84.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            u.name.split(" ").mapNotNull { it.firstOrNull() }.take(2).joinToString(""),
                                            style = MaterialTheme.typography.headlineMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(12.dp))
                                if (isEditing) {
                                    OutlinedTextField(
                                        value = editName,
                                        onValueChange = { editName = it },
                                        label = { Text("Name") },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                } else {
                                    Text(u.name, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                                }
                                Text(
                                    u.role.lowercase().replaceFirstChar { it.uppercase() },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    item {
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .staggeredEntrance(1),
                            shape = MaterialTheme.shapes.large
                        ) {
                            Column(modifier = Modifier.padding(4.dp)) {
                                InfoListItem(Icons.Default.Email, "Email", u.email)
                                u.rollNumber?.let { InfoListItem(Icons.Default.Badge, "Roll Number", it) }
                                u.employeeId?.let { InfoListItem(Icons.Default.Badge, "Employee ID", it) }
                                if (isEditing && u.role.equals("TEACHER", true)) {
                                    Box {
                                        TextButton(onClick = { departmentMenu = true }) { Text("Choose department") }
                                        DropdownMenu(expanded = departmentMenu, onDismissRequest = { departmentMenu = false }) {
                                            listOf("Computer Science", "Information Technology", "Electronics", "Electrical Engineering", "Mechanical Engineering", "Civil Engineering", "Artificial Intelligence", "Data Science", "Cyber Security", "Mathematics", "Physics", "Custom").forEach { option ->
                                                DropdownMenuItem(text = { Text(option) }, onClick = {
                                                    editDepartment = if (option == "Custom") "" else option
                                                    departmentMenu = false
                                                })
                                            }
                                        }
                                    }
                                    OutlinedTextField(value = editDepartment, onValueChange = { editDepartment = it }, label = { Text("Department") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                                } else u.department?.let { InfoListItem(Icons.Default.School, "Department", it) }
                                u.semester?.let { InfoListItem(Icons.Default.Info, "Semester", it.toString()) }
                                if (isEditing) {
                                    OutlinedTextField(
                                        value = editPhone,
                                        onValueChange = { editPhone = it },
                                        label = { Text("Phone") },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp)
                                    )
                                } else {
                                    u.phoneNumber?.let { InfoListItem(Icons.Default.Phone, "Phone", it) }
                                }
                            }
                        }
                    }

                    if (isEditing) {
                        item {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                saveError?.let {
                                    Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    OutlinedButton(
                                        onClick = {
                                            isEditing = false
                                            editName = u.name
                                            editPhone = u.phoneNumber ?: ""
                                            editDepartment = u.department ?: ""
                                            saveError = null
                                        },
                                        modifier = Modifier.weight(1f)
                                    ) { Text("Cancel") }
                                    Button(
                                        onClick = {
                                            viewModel.save(id, u.role.equals("TEACHER", true))
                                        },
                                        enabled = !isSaving && editName.isNotBlank(),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        if (isSaving) {
                                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                        } else {
                                            Text("Save")
                                        }
                                    }
                                }
                            }
                        }
                    }

                    item {
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .staggeredEntrance(2),
                            shape = MaterialTheme.shapes.large
                        ) {
                            Column(modifier = Modifier.padding(4.dp)) {
                                Text(
                                    "Preferences",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(start = 16.dp, top = 12.dp, bottom = 4.dp)
                                )
                                SwitchListItem(
                                    icon = Icons.Default.Notifications,
                                    title = "Notifications",
                                    checked = notificationsEnabled,
                                    onCheckedChange = { notificationsEnabled = it }
                                )
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                AppearancePicker(theme.mode, theme::select)
                            }
                        }
                    }

                    item {
                        OutlinedButton(
                            onClick = onBack,
                            modifier = Modifier
                                .fillMaxWidth()
                                .staggeredEntrance(3),
                            shape = MaterialTheme.shapes.medium,
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = MaterialTheme.colorScheme.error
                            )
                        ) {
                            Text("Close")
                        }
                    }

                    item { Spacer(modifier = Modifier.height(8.dp)) }
                }
            }
        }
    }
}

@Composable
private fun InfoListItem(icon: ImageVector, label: String, value: String) {
    ListItem(
        leadingContent = {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        },
        headlineContent = { Text(value, fontWeight = FontWeight.SemiBold) },
        supportingContent = { Text(label, style = MaterialTheme.typography.bodySmall) }
    )
}

@Composable
private fun SwitchListItem(
    icon: ImageVector,
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    ListItem(
        leadingContent = { Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
        headlineContent = { Text(title) },
        trailingContent = { Switch(checked = checked, onCheckedChange = onCheckedChange) }
    )
}

@Composable
private fun AppearancePicker(mode: ThemeMode, select: (ThemeMode) -> Unit) {
    Column(Modifier.fillMaxWidth().padding(16.dp).selectableGroup()) {
        Text("Appearance", style = MaterialTheme.typography.titleMedium)
        Text(
            "System follows your device settings.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(8.dp))
        ThemeMode.entries.forEach { option ->
            val selected = mode == option
            Row(
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    .selectable(selected, role = Role.RadioButton, onClick = { select(option) }),
                verticalAlignment = Alignment.CenterVertically
            ) {
                RadioButton(selected, onClick = null)
                Spacer(Modifier.width(12.dp))
                Text(option.name.lowercase().replaceFirstChar { it.uppercase() })
            }
        }
    }
}
