package com.pal.app.ui

import com.pal.app.R
import com.pal.app.tr
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.pal.app.data.ProfileRepository
import kotlinx.coroutines.launch

private val ProfileBlue = Color(0xFF087BFF)
private val ProfileBlack = Color(0xFF000000)
private val ProfileCard = Color(0xFF0D1015)
private val ProfileMuted = Color(0xFF8C929D)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileEditScreen(onBack: () -> Unit, onCreatePost: () -> Unit) {
    val scope = rememberCoroutineScope()

    var firstName by remember { mutableStateOf("") }
    var lastName by remember { mutableStateOf("") }
    var username by remember { mutableStateOf("") }
    var birthDate by remember { mutableStateOf("") }
    var gender by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }

    var loading by remember { mutableStateOf(true) }
    var saving by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }
    var genderExpanded by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        try {
            val result = ProfileRepository.getProfile()
            if (result.success && result.profile != null) {
                firstName = result.profile.optString("firstName")
                lastName = result.profile.optString("lastName")
                username = result.profile.optString("username")
                birthDate = result.profile.optString("birthDate")
                gender = result.profile.optString("gender")
                email = result.profile.optString("email")
            } else {
                error = result.message.ifBlank { tr(R.string.err_profile_load) }
            }
        } catch (e: Exception) {
            error = e.message ?: tr(R.string.err_loading)
        }
        loading = false
    }

    BackHandler(onBack = onBack)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ProfileBlack)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.Default.ArrowBack, tr(R.string.back), tint = Color.White)
            }
            Text(
                tr(R.string.edit_profile_title),
                color = Color.White,
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.titleLarge
            )
        }

        if (loading) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = ProfileBlue)
            }
        } else {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 20.dp),
                verticalArrangement = Arrangement.spacedBy(15.dp)
            ) {
                Text(
                    tr(R.string.personal_info_header),
                    color = ProfileMuted,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold
                )

                ProfileField(tr(R.string.first_name), firstName) { firstName = it }
                ProfileField(tr(R.string.last_name), lastName) { lastName = it }
                ProfileField(tr(R.string.username), username) { username = it }
                ProfileField(
                    tr(R.string.birth_date),
                    birthDate,
                    tr(R.string.date_hint)
                ) { birthDate = it }

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(tr(R.string.gender), color = Color.White)
                    ExposedDropdownMenuBox(
                        expanded = genderExpanded,
                        onExpandedChange = { genderExpanded = it }
                    ) {
                        OutlinedTextField(
                            value = when (gender) {
                                "female" -> tr(R.string.female)
                                "male" -> tr(R.string.male)
                                "other" -> tr(R.string.other)
                                "prefer_not_say" -> tr(R.string.prefer_not)
                                else -> tr(R.string.not_set)
                            },
                            onValueChange = {},
                            readOnly = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .menuAnchor(),
                            trailingIcon = {
                                ExposedDropdownMenuDefaults.TrailingIcon(
                                    expanded = genderExpanded
                                )
                            },
                            colors = profileFieldColors()
                        )

                        ExposedDropdownMenu(
                            expanded = genderExpanded,
                            onDismissRequest = { genderExpanded = false }
                        ) {
                            listOf(
                                tr(R.string.not_set) to "",
                                tr(R.string.female) to "female",
                                tr(R.string.male) to "male",
                                tr(R.string.other) to "other",
                                tr(R.string.prefer_not) to "prefer_not_say"
                            ).forEach { (label, value) ->
                                DropdownMenuItem(
                                    text = { Text(label) },
                                    onClick = {
                                        gender = value
                                        genderExpanded = false
                                    }
                                )
                            }
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(tr(R.string.email), color = Color.White)
                    OutlinedTextField(
                        value = email,
                        onValueChange = {},
                        readOnly = true,
                        modifier = Modifier.fillMaxWidth(),
                        colors = profileFieldColors()
                    )
                    Text(
                        tr(R.string.email_locked),
                        color = ProfileMuted,
                        style = MaterialTheme.typography.bodySmall
                    )
                }

                OutlinedButton(
                    onClick = onCreatePost,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = ProfileBlue
                    ),
                    shape = RoundedCornerShape(13.dp)
                ) {
                    Text(tr(R.string.create_post), fontWeight = FontWeight.Bold)
                }

                if (error.isNotBlank()) {
                    Text(error, color = Color(0xFFFF6B6B))
                }
                if (message.isNotBlank()) {
                    Text(message, color = ProfileBlue)
                }
            }

            Button(
                onClick = {
                    if (firstName.isBlank() || lastName.isBlank()) {
                        error = tr(R.string.err_names_required)
                        return@Button
                    }
                    if (!username.matches(Regex("[a-zA-Z0-9_]{3,24}"))) {
                        error = tr(R.string.err_username)
                        return@Button
                    }

                    scope.launch {
                        saving = true
                        error = ""
                        message = ""
                        try {
                            val result = ProfileRepository.updateProfile(
                                firstName,
                                lastName,
                                username,
                                birthDate,
                                gender
                            )
                            if (result.success) {
                                message = tr(R.string.profile_saved)
                            } else {
                                error = result.message.ifBlank {
                                    tr(R.string.err_profile_save)
                                }
                            }
                        } catch (e: Exception) {
                            error = e.message ?: tr(R.string.err_saving)
                        }
                        saving = false
                    }
                },
                enabled = !saving,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 22.dp)
                    .height(52.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = ProfileBlue
                ),
                shape = RoundedCornerShape(13.dp)
            ) {
                if (saving) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(21.dp),
                        color = Color.White,
                        strokeWidth = 2.dp
                    )
                } else {
                    Text(tr(R.string.save), fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun ProfileField(
    label: String,
    value: String,
    hint: String = "",
    onValueChange: (String) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(label, color = Color.White)
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            placeholder = {
                if (hint.isNotBlank()) {
                    Text(hint, color = ProfileMuted)
                }
            },
            colors = profileFieldColors()
        )
    }
}

@Composable
private fun profileFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = ProfileBlue,
    unfocusedBorderColor = Color(0xFF303640),
    focusedTextColor = Color.White,
    unfocusedTextColor = Color.White,
    focusedContainerColor = ProfileCard,
    unfocusedContainerColor = ProfileCard,
    focusedLabelColor = ProfileBlue,
    unfocusedLabelColor = ProfileMuted,
    cursorColor = ProfileBlue
)
