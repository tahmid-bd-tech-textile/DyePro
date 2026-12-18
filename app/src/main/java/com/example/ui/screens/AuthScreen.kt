package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.School
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.domain.TextileDatabase
import com.example.model.UserProfile
import com.example.ui.components.AutocompleteInputField

@Composable
fun AcademicProfileDialog(
    currentProfile: UserProfile?,
    onDismiss: () -> Unit,
    onSave: (
        fullName: String,
        email: String,
        institution: String,
        departmentCode: String,
        studentId: String,
        batch: String,
        rollNumber: String,
    ) -> Unit,
) {
    var fullName by remember(currentProfile) {
        mutableStateOf(currentProfile?.fullName.orEmpty())
    }
    var email by remember(currentProfile) {
        mutableStateOf(currentProfile?.email.orEmpty())
    }
    var institution by remember(currentProfile) {
        mutableStateOf(currentProfile?.institution.orEmpty())
    }
    var departmentCode by remember(currentProfile) {
        mutableStateOf(currentProfile?.departmentCode.orEmpty())
    }
    var studentId by remember(currentProfile) {
        mutableStateOf(currentProfile?.studentId.orEmpty())
    }
    var batch by remember(currentProfile) {
        mutableStateOf(currentProfile?.batch.orEmpty())
    }
    var rollNumber by remember(currentProfile) {
        mutableStateOf(currentProfile?.rollNumber.orEmpty())
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.School,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Text("University Student Profile", style = MaterialTheme.typography.titleLarge)
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = "These credentials are stored locally on your device and appear on your exported A4 laboratory recipe reports.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedTextField(
                    value = fullName,
                    onValueChange = { fullName = it },
                    label = { Text("Full Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("profile_full_name_input"),
                )
                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it },
                    label = { Text("Email Address (Optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("profile_email_input"),
                )
                AutocompleteInputField(
                    value = institution,
                    onValueChange = { institution = it },
                    label = "University / Institution",
                    placeholder = "e.g., BUTEX, DUET, AUST, NITER",
                    suggestions = TextileDatabase.institutions,
                    testTagName = "profile_institution_input",
                )
                AutocompleteInputField(
                    value = departmentCode,
                    onValueChange = { departmentCode = it },
                    label = "Textile Department Code",
                    placeholder = "e.g., WPE, TE, FE",
                    suggestions = TextileDatabase.departmentCodes,
                    testTagName = "profile_department_input",
                )
                OutlinedTextField(
                    value = studentId,
                    onValueChange = { studentId = it },
                    label = { Text("Student / University ID (Flexible)") },
                    placeholder = { Text("e.g., 2021-1-4-042 or BTEX-46-019") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("profile_student_id_input"),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = batch,
                        onValueChange = { batch = it },
                        label = { Text("Batch") },
                        placeholder = { Text("e.g., 46th") },
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("profile_batch_input"),
                    )
                    OutlinedTextField(
                        value = rollNumber,
                        onValueChange = { rollNumber = it },
                        label = { Text("Roll Number") },
                        placeholder = { Text("e.g., 042") },
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("profile_roll_input"),
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(fullName, email, institution, departmentCode, studentId, batch, rollNumber)
                    onDismiss()
                },
                modifier = Modifier.testTag("profile_save_button")
            ) {
                Text("Save Profile")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
