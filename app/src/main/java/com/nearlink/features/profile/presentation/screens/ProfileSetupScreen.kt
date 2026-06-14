package com.nearlink.features.profile.presentation.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import coil.compose.AsyncImage
import com.nearlink.features.profile.domain.model.Gender
import com.nearlink.features.profile.domain.model.RelationshipStatus
import com.nearlink.features.profile.presentation.viewmodel.ProfileViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileSetupScreen(
    onComplete: () -> Unit,
    viewModel: ProfileViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    var currentStep by remember { mutableStateOf(1) }
    
    // Step 1: Basic Info
    var username by remember { mutableStateOf("") }
    var fullName by remember { mutableStateOf("") }
    var bio by remember { mutableStateOf("") }
    var age by remember { mutableStateOf("") }
    var gender by remember { mutableStateOf(Gender.UNSPECIFIED) }
    
    // Step 2: Details
    var city by remember { mutableStateOf("") }
    var collegeJob by remember { mutableStateOf("") }
    var status by remember { mutableStateOf(RelationshipStatus.UNSPECIFIED) }
    
    // Step 3: Photos
    var profileImage by remember { mutableStateOf<Uri?>(null) }
    var galleryImages by remember { mutableStateOf<List<Uri>>(emptyList()) }

    Scaffold(
        containerColor = Color(0xFF0A0A0F),
        topBar = {
            TopAppBar(
                title = { Text("Complete Profile", color = Color.White) },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color(0xFF0A0A0F))
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .padding(20.dp)
        ) {
            // Step Indicator
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                repeat(3) { index ->
                    Box(
                        Modifier
                            .weight(1f)
                            .height(4.dp)
                            .clip(CircleShape)
                            .background(if (index + 1 <= currentStep) Color(0xFF7C4DFF) else Color.Gray)
                    )
                }
            }
            
            Spacer(Modifier.height(32.dp))

            Box(Modifier.weight(1f)) {
                when (currentStep) {
                    1 -> StepBasicInfo(
                        username = username, onUsernameChange = { username = it },
                        fullName = fullName, onFullNameChange = { fullName = it },
                        bio = bio, onBioChange = { bio = it },
                        age = age, onAgeChange = { age = it },
                        gender = gender, onGenderChange = { gender = it }
                    )
                    2 -> StepDetails(
                        city = city, onCityChange = { city = it },
                        collegeJob = collegeJob, onCollegeJobChange = { collegeJob = it },
                        status = status, onStatusChange = { status = it }
                    )
                    3 -> StepPhotos(
                        profileImage = profileImage, onProfileImageChange = { profileImage = it },
                        galleryImages = galleryImages, onGalleryImagesChange = { galleryImages = it }
                    )
                }
            }

            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                if (currentStep > 1) {
                    TextButton(onClick = { currentStep-- }) {
                        Text("Back", color = Color.Gray)
                    }
                } else {
                    Spacer(Modifier.width(8.dp))
                }
                
                Button(
                    onClick = {
                        if (currentStep < 3) {
                            currentStep++
                        } else {
                            viewModel.saveProfile(
                                username = username,
                                fullName = fullName,
                                bio = bio,
                                age = age,
                                gender = gender,
                                city = city,
                                collegeJob = collegeJob,
                                status = status,
                                profileImageUri = profileImage,
                                onSuccess = onComplete
                            )
                        }
                    },
                    enabled = !uiState.isLoading,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF7C4DFF))
                ) {
                    if (uiState.isLoading) {
                        CircularProgressIndicator(modifier = Modifier.size(24.dp), color = Color.White)
                    } else {
                        Text(if (currentStep == 3) "Finish" else "Next")
                    }
                }
            }
        }
    }
}

@Composable
private fun StepBasicInfo(
    username: String, onUsernameChange: (String) -> Unit,
    fullName: String, onFullNameChange: (String) -> Unit,
    bio: String, onBioChange: (String) -> Unit,
    age: String, onAgeChange: (String) -> Unit,
    gender: Gender, onGenderChange: (Gender) -> Unit
) {
    Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
        Text("Tell us about yourself", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Color.White)
        Spacer(Modifier.height(24.dp))
        
        ProfileTextField("Username", username, onUsernameChange)
        ProfileTextField("Full Name", fullName, onFullNameChange)
        ProfileTextField("Age", age, onAgeChange)
        ProfileTextField("Bio", bio, onBioChange, singleLine = false)
        
        Spacer(Modifier.height(16.dp))
        Text("Gender", color = Color.Gray, fontSize = 14.sp)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Gender.values().filter { it != Gender.UNSPECIFIED }.forEach { g ->
                FilterChip(
                    selected = gender == g,
                    onClick = { onGenderChange(g) },
                    label = { Text(g.displayName) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = Color(0xFF7C4DFF).copy(0.2f),
                        selectedLabelColor = Color(0xFF7C4DFF)
                    )
                )
            }
        }
    }
}

@Composable
private fun StepDetails(
    city: String, onCityChange: (String) -> Unit,
    collegeJob: String, onCollegeJobChange: (String) -> Unit,
    status: RelationshipStatus, onStatusChange: (RelationshipStatus) -> Unit
) {
    Column {
        Text("More details", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Color.White)
        Spacer(Modifier.height(24.dp))
        
        ProfileTextField("City", city, onCityChange)
        ProfileTextField("College or Job", collegeJob, onCollegeJobChange)
        
        Spacer(Modifier.height(16.dp))
        Text("Relationship Status", color = Color.Gray, fontSize = 14.sp)
        // Similar chips for status...
    }
}

@Composable
private fun StepPhotos(
    profileImage: Uri?, onProfileImageChange: (Uri) -> Unit,
    galleryImages: List<Uri>, onGalleryImagesChange: (List<Uri>) -> Unit
) {
    val profileLauncher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { 
        it?.let { onProfileImageChange(it) } 
    }
    val galleryLauncher = rememberLauncherForActivityResult(ActivityResultContracts.GetMultipleContents()) {
        onGalleryImagesChange((galleryImages + it).take(5))
    }

    Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
        Text("Add photos", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Color.White)
        Spacer(Modifier.height(24.dp))
        
        Text("Profile Picture", color = Color.Gray, fontSize = 14.sp)
        Box(
            Modifier.size(120.dp).clip(CircleShape).background(Color(0xFF161622)).clickable { profileLauncher.launch("image/*") },
            contentAlignment = Alignment.Center
        ) {
            if (profileImage != null) {
                AsyncImage(model = profileImage, contentDescription = null, modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
            } else {
                Icon(Icons.Default.AddAPhoto, contentDescription = null, tint = Color.Gray)
            }
        }
        
        Spacer(Modifier.height(32.dp))
        Text("Gallery (Max 5)", color = Color.Gray, fontSize = 14.sp)
        // Gallery row...
    }
}

@Composable
private fun ProfileTextField(label: String, value: String, onValueChange: (String) -> Unit, singleLine: Boolean = true) {
    Column(Modifier.padding(vertical = 8.dp)) {
        Text(label, color = Color.Gray, fontSize = 14.sp)
        TextField(
            value = value,
            onValueChange = onValueChange,
            modifier = Modifier.fillMaxWidth(),
            singleLine = singleLine,
            colors = TextFieldDefaults.colors(
                focusedContainerColor = Color.Transparent,
                unfocusedContainerColor = Color.Transparent,
                focusedTextColor = Color.White,
                unfocusedTextColor = Color.White,
                focusedIndicatorColor = Color(0xFF7C4DFF)
            )
        )
    }
}
