package com.example.campusfindit.ui.screens

import android.content.Context
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Divider
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.campusfindit.data.RegNoValidator
import com.example.campusfindit.data.UserProfile
import com.example.campusfindit.data.UserRepository
import com.google.firebase.auth.FirebaseAuth

@Composable
fun ProfileScreen(
    userProfile: UserProfile,
    onUpdateProfile: (UserProfile) -> Unit,
    onLogout: () -> Unit
) {
    val context = LocalContext.current
    var isEditing by remember { mutableStateOf(false) }

    var editableName by remember { mutableStateOf(userProfile.fullName) }
    var editableRegNo by remember { mutableStateOf(userProfile.regNo) }
    var editablePhone by remember { mutableStateOf(userProfile.phoneNumber) }

    var regNoError by remember { mutableStateOf<String?>(null) }
    var nameError by remember { mutableStateOf<String?>(null) }

    // Launcher for picking profile image from gallery
    val imagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            val base64Str = UserRepository.uriToBase64(context, uri)
            val localUpdated = userProfile.copy(
                profileImageUri = uri,
                profileImageBase64 = base64Str
            )
            onUpdateProfile(localUpdated)

            val uid = FirebaseAuth.getInstance().currentUser?.uid
            if (uid != null) {
                UserRepository.uploadProfileImage(uid, uri, context) { base64Result ->
                    onUpdateProfile(
                        localUpdated.copy(
                            profileImageBase64 = base64Result ?: base64Str
                        )
                    )
                }
            }
        }
    }

    // Load ImageBitmap safely with EXIF rotation correction
    val loadedBitmap = remember(userProfile.profileImageUri) {
        userProfile.profileImageUri?.let { uri ->
            UserRepository.decodeAndRotateBitmap(context, uri)?.asImageBitmap()
        }
    }

    // Load ImageBitmap from Base64 string if available
    val base64Bitmap = remember(userProfile.profileImageBase64) {
        userProfile.profileImageBase64?.let { base64Str ->
            try {
                val decodedBytes = android.util.Base64.decode(base64Str, android.util.Base64.NO_WRAP)
                BitmapFactory.decodeByteArray(decodedBytes, 0, decodedBytes.size)?.asImageBitmap()
            } catch (e: Exception) {
                null
            }
        }
    }

    val hasPhoto = loadedBitmap != null || base64Bitmap != null || !userProfile.profileImageUrl.isNullOrEmpty()

    fun handleSave() {
        var isValid = true

        if (editableName.trim().isEmpty()) {
            nameError = "Name cannot be empty"
            isValid = false
        } else {
            nameError = null
        }

        val regErr = RegNoValidator.getErrorMessage(editableRegNo)
        if (regErr != null) {
            regNoError = regErr
            isValid = false
        } else {
            regNoError = null
        }

        if (isValid) {
            val updatedProfile = userProfile.copy(
                fullName = editableName.trim(),
                regNo = editableRegNo.trim(),
                phoneNumber = editablePhone.trim()
            )
            onUpdateProfile(updatedProfile)

            val uid = FirebaseAuth.getInstance().currentUser?.uid
            if (uid != null) {
                UserRepository.saveUserProfile(uid, updatedProfile)
            }
            isEditing = false
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(modifier = Modifier.height(12.dp))

        // Profile Avatar Header with Upload / Remove Option
        Box(
            contentAlignment = Alignment.BottomEnd,
            modifier = Modifier.padding(8.dp)
        ) {
            Surface(
                modifier = Modifier
                    .size(116.dp)
                    .clip(CircleShape)
                    .border(
                        3.dp,
                        androidx.compose.ui.graphics.Brush.sweepGradient(
                            listOf(
                                androidx.compose.ui.graphics.Color(0xFF4F46E5),
                                androidx.compose.ui.graphics.Color(0xFF7C3AED),
                                androidx.compose.ui.graphics.Color(0xFF06B6D4),
                                androidx.compose.ui.graphics.Color(0xFF4F46E5)
                            )
                        ),
                        CircleShape
                    )
                    .clickable { imagePickerLauncher.launch("image/*") },
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                shadowElevation = 6.dp
            ) {
                val imageModel: Any? = userProfile.profileImageUri ?: userProfile.profileImageUrl
                if (loadedBitmap != null) {
                    Image(
                        bitmap = loadedBitmap,
                        contentDescription = "Profile Picture",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else if (base64Bitmap != null) {
                    Image(
                        bitmap = base64Bitmap,
                        contentDescription = "Profile Picture",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else if (imageModel != null) {
                    AsyncImage(
                        model = imageModel,
                        contentDescription = "Profile Picture",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.Person,
                            contentDescription = "Profile Avatar",
                            modifier = Modifier.size(64.dp),
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                if (hasPhoto) {
                    Surface(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .clickable {
                                val clearedProfile = userProfile.copy(
                                    profileImageUri = null,
                                    profileImageUrl = null,
                                    profileImageBase64 = null
                                )
                                onUpdateProfile(clearedProfile)
                                val uid = FirebaseAuth.getInstance().currentUser?.uid
                                if (uid != null) {
                                    UserRepository.removeProfileImage(uid)
                                }
                            },
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.error,
                        shadowElevation = 6.dp
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.Delete,
                                contentDescription = "Remove Profile Photo",
                                modifier = Modifier.size(16.dp),
                                tint = MaterialTheme.colorScheme.onError
                            )
                        }
                    }
                }

                // Camera / Edit badge for image upload
                Surface(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .clickable { imagePickerLauncher.launch("image/*") },
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.secondary,
                    shadowElevation = 6.dp
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.CameraAlt,
                            contentDescription = "Upload Profile Photo",
                            modifier = Modifier.size(20.dp),
                            tint = MaterialTheme.colorScheme.onSecondary
                        )
                    }
                }
            }
        }

        Text(
            text = "Tap photo to upload image",
            fontSize = 11.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
        )

        Spacer(modifier = Modifier.height(12.dp))

        // Name & Reg. No Display Title
        Text(
            text = userProfile.fullName.ifBlank { "User Profile" },
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground
        )

        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.1f),
            modifier = Modifier.padding(top = 4.dp, bottom = 4.dp)
        ) {
            Text(
                text = if (userProfile.regNo.isNotBlank()) "Reg No: ${userProfile.regNo}" else "Reg No: Not Set",
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
            )
        }

        Text(
            text = userProfile.email,
            fontSize = 13.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(modifier = Modifier.height(24.dp))

        // User Details Card (View & Edit Mode)
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surface
            ),
            elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
        ) {
            Column(
                modifier = Modifier.padding(20.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isEditing) "Edit User Profile" else "Personal Information",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    if (!isEditing) {
                        IconButton(
                            onClick = {
                                editableName = userProfile.fullName
                                editableRegNo = userProfile.regNo
                                editablePhone = userProfile.phoneNumber
                                nameError = null
                                regNoError = null
                                isEditing = true
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Default.Edit,
                                contentDescription = "Edit Details",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                Spacer(modifier = Modifier.height(16.dp))

                if (isEditing) {
                    // EDIT MODE FORM
                    // 1. Full Name (Editable)
                    OutlinedTextField(
                        value = editableName,
                        onValueChange = {
                            editableName = it
                            nameError = null
                        },
                        label = { Text("Full Name (Editable)") },
                        leadingIcon = {
                            Icon(Icons.Default.Person, contentDescription = null)
                        },
                        isError = nameError != null,
                        supportingText = nameError?.let { { Text(it, color = MaterialTheme.colorScheme.error) } },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    // 2. Registration No (Editable, Digits only, 5 or 8 digits)
                    OutlinedTextField(
                        value = editableRegNo,
                        onValueChange = { newValue ->
                            val filtered = newValue.filter { it.isDigit() }
                            if (filtered.length <= 8) {
                                editableRegNo = filtered
                                regNoError = null
                            }
                        },
                        label = { Text("Registration No. (Editable - 5 or 8 digits)") },
                        placeholder = { Text("e.g. 12345 or 12345678") },
                        leadingIcon = {
                            Icon(Icons.Default.Badge, contentDescription = null)
                        },
                        isError = regNoError != null,
                        supportingText = {
                            if (regNoError != null) {
                                Text(regNoError!!, color = MaterialTheme.colorScheme.error)
                            } else {
                                Text("Must be 5 or 8 digits only", fontSize = 11.sp)
                            }
                        },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Number,
                            imeAction = ImeAction.Next
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    // 3. Phone Number (Editable)
                    OutlinedTextField(
                        value = editablePhone,
                        onValueChange = { editablePhone = it },
                        label = { Text("Phone Number (Editable)") },
                        placeholder = { Text("e.g. +1234567890 or 9876543210") },
                        leadingIcon = {
                            Icon(Icons.Default.Phone, contentDescription = null)
                        },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Phone,
                            imeAction = ImeAction.Done
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    // 4. Email (Unchangeable)
                    OutlinedTextField(
                        value = userProfile.email,
                        onValueChange = { },
                        enabled = false,
                        label = { Text("Campus Email (Unchangeable)") },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.Email,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                            )
                        },
                        trailingIcon = {
                            Icon(
                                imageVector = Icons.Default.Lock,
                                contentDescription = "Locked",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                            )
                        },
                        supportingText = {
                            Text("Email address cannot be changed", fontSize = 11.sp)
                        },
                        colors = OutlinedTextFieldDefaults.colors(
                            disabledContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f),
                            disabledTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            disabledBorderColor = MaterialTheme.colorScheme.outlineVariant
                        ),
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    // 5. Password (Unchangeable)
                    OutlinedTextField(
                        value = userProfile.passwordMasked,
                        onValueChange = { },
                        enabled = false,
                        label = { Text("Password (Unchangeable)") },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.Lock,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                            )
                        },
                        trailingIcon = {
                            Icon(
                                imageVector = Icons.Default.Lock,
                                contentDescription = "Locked",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                            )
                        },
                        supportingText = {
                            Text("Password cannot be changed here", fontSize = 11.sp)
                        },
                        colors = OutlinedTextFieldDefaults.colors(
                            disabledContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f),
                            disabledTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            disabledBorderColor = MaterialTheme.colorScheme.outlineVariant
                        ),
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(20.dp))

                    // Edit Actions Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        OutlinedButton(
                            onClick = { isEditing = false },
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text("Cancel")
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Button(
                            onClick = { handleSave() },
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary
                            )
                        ) {
                            Text("Save Changes", fontWeight = FontWeight.Bold)
                        }
                    }
                } else {
                    // VIEW MODE READ-ONLY DISPLAY
                    ProfileDetailItem(
                        icon = Icons.Default.Person,
                        label = "Full Name",
                        value = userProfile.fullName,
                        isEditable = true
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    ProfileDetailItem(
                        icon = Icons.Default.Badge,
                        label = "Registration Number",
                        value = userProfile.regNo,
                        isEditable = true
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    ProfileDetailItem(
                        icon = Icons.Default.Phone,
                        label = "Phone Number",
                        value = userProfile.phoneNumber.ifBlank { "Not Set" },
                        isEditable = true
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    ProfileDetailItem(
                        icon = Icons.Default.Email,
                        label = "Campus Email",
                        value = userProfile.email,
                        isEditable = false,
                        note = "Unchangeable"
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    ProfileDetailItem(
                        icon = Icons.Default.Lock,
                        label = "Password",
                        value = userProfile.passwordMasked,
                        isEditable = false,
                        note = "Unchangeable"
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(28.dp))

        // Log Out Button
        Button(
            onClick = onLogout,
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp),
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.error
            )
        ) {
            Text(
                text = "Log Out",
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp
            )
        }

        Spacer(modifier = Modifier.height(24.dp))
    }
}

@Composable
fun ProfileDetailItem(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    value: String,
    isEditable: Boolean,
    note: String? = null
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.08f),
            modifier = Modifier.size(40.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        Spacer(modifier = Modifier.width(14.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = value,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
        }

        if (!isEditable) {
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
                modifier = Modifier.padding(start = 8.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Lock,
                        contentDescription = "Locked",
                        modifier = Modifier.size(12.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = note ?: "Fixed",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
