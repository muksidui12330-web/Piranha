package com.example.ui.auth

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.credentials.CredentialManager
import com.example.R
import com.example.i18n.AppLanguage
import com.example.i18n.AppStrings
import com.example.ui.components.DeliveryBannerStrip
import com.example.ui.components.KiranaTopHeader
import com.example.ui.components.onGoogleSignInClicked
import com.example.ui.theme.KiranaGreen
import com.example.ui.theme.KiranaGreenDark
import com.example.ui.theme.KiranaGreenLight
import com.example.ui.theme.KiranaOutline
import com.example.ui.theme.KiranaRed
import com.example.ui.theme.KiranaRedLight
import com.example.ui.theme.KiranaSurfaceTint
import com.example.ui.theme.KiranaSurfaceWhite
import com.example.util.LocationHelper
import kotlinx.coroutines.launch

@Composable
fun AuthScreen(
    language: AppLanguage,
    onToggleLanguage: () -> Unit,
    externalError: String?,
    onClearExternalError: () -> Unit,
    onRegisterCustomer: suspend (name: String, mobile: String, address: String, lat: Double?, lng: Double?) -> Result<Unit>,
    onStaffAuthSuccess: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val strings = AppStrings.get(language)

    var name by remember { mutableStateOf("") }
    var mobile by remember { mutableStateOf("") }
    var address by remember { mutableStateOf("") }
    var latitude by remember { mutableStateOf<Double?>(null) }
    var longitude by remember { mutableStateOf<Double?>(null) }
    var fetchingLocation by remember { mutableStateOf(false) }
    var savingCustomer by remember { mutableStateOf(false) }
    var staffLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    fun fetchLocationNow() {
        fetchingLocation = true
        errorMessage = null
        onClearExternalError()
        scope.launch {
            LocationHelper.fetchCurrentLocation(context)
                .onSuccess { coords ->
                    latitude = coords.latitude
                    longitude = coords.longitude
                }
                .onFailure { err ->
                    errorMessage = err.localizedMessage ?: "Could not get GPS location"
                }
            fetchingLocation = false
        }
    }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val granted = grants[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            fetchLocationNow()
        } else {
            errorMessage = if (language == AppLanguage.BN) {
                "লোকেশন অনুমতি দেওয়া হয়নি। ঠিকানা লিখে এগিয়ে যান।"
            } else {
                "Location permission denied. You can still type your full address."
            }
        }
    }

    val activeError = errorMessage ?: externalError

    Scaffold(
        topBar = {
            Column {
                KiranaTopHeader(
                    title = strings.appTitle,
                    language = language,
                    onToggleLanguage = onToggleLanguage
                )
                DeliveryBannerStrip(
                    bannerText = if (language == AppLanguage.BN) "৩০ মিনিটে ডেলিভারি" else "Delivery in 30 minutes"
                )
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(KiranaSurfaceTint)
                .padding(innerPadding)
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_shop_hero),
                contentDescription = "Gramin Kirana Storefront",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(170.dp)
                    .clip(RoundedCornerShape(18.dp))
            )

            // Customer passwordless registration card (first-open only)
            Card(
                colors = CardDefaults.cardColors(containerColor = KiranaSurfaceWhite),
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, KiranaOutline),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = strings.signInTitle,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Surface(
                        color = KiranaGreenLight,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = strings.customerNoLoginNote,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium,
                            color = KiranaGreenDark,
                            modifier = Modifier.padding(12.dp)
                        )
                    }

                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text(strings.fullName, fontSize = 16.sp) },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("onboarding_name_input")
                    )

                    OutlinedTextField(
                        value = mobile,
                        onValueChange = { mobile = it.filter { ch -> ch.isDigit() || ch == '+' }.take(15) },
                        label = { Text(strings.mobileNumber, fontSize = 16.sp) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("onboarding_mobile_input")
                    )

                    OutlinedTextField(
                        value = address,
                        onValueChange = { address = it },
                        label = { Text(strings.fullAddress, fontSize = 16.sp) },
                        minLines = 3,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("onboarding_address_input")
                    )

                    OutlinedButton(
                        onClick = {
                            val fine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION)
                            val coarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION)
                            if (fine == PackageManager.PERMISSION_GRANTED || coarse == PackageManager.PERMISSION_GRANTED) {
                                fetchLocationNow()
                            } else {
                                locationPermissionLauncher.launch(
                                    arrayOf(
                                        Manifest.permission.ACCESS_FINE_LOCATION,
                                        Manifest.permission.ACCESS_COARSE_LOCATION
                                    )
                                )
                            }
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp)
                            .testTag("use_live_location_button")
                    ) {
                        if (fetchingLocation) {
                            CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
                        } else {
                            Icon(Icons.Default.MyLocation, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = strings.useLiveLocation,
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp
                            )
                        }
                    }

                    if (latitude != null && longitude != null) {
                        Surface(
                            color = KiranaGreenLight,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.CheckCircle, contentDescription = null, tint = KiranaGreenDark)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "${strings.locationSaved} (${"%.4f".format(latitude)}, ${"%.4f".format(longitude)})",
                                    color = KiranaGreenDark,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    if (!activeError.isNullOrBlank()) {
                        Surface(
                            color = KiranaRedLight,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = activeError,
                                color = KiranaRed,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }

                    Button(
                        onClick = {
                            onClearExternalError()
                            when {
                                name.trim().isEmpty() -> errorMessage = if (language == AppLanguage.BN) {
                                    "অনুগ্রহ করে আপনার নাম লিখুন"
                                } else {
                                    "Please enter your name"
                                }
                                mobile.trim().length < 6 -> errorMessage = if (language == AppLanguage.BN) {
                                    "সঠিক মোবাইল নম্বর লিখুন"
                                } else {
                                    "Please enter a valid mobile number"
                                }
                                address.trim().length < 3 -> errorMessage = if (language == AppLanguage.BN) {
                                    "অনুগ্রহ করে আপনার সম্পূর্ণ ঠিকানা লিখুন"
                                } else {
                                    "Please enter your full address"
                                }
                                else -> {
                                    savingCustomer = true
                                    errorMessage = null
                                    scope.launch {
                                        onRegisterCustomer(name, mobile, address, latitude, longitude)
                                            .onFailure { err ->
                                                errorMessage = err.localizedMessage ?: "Could not start customer session"
                                            }
                                        savingCustomer = false
                                    }
                                }
                            }
                        },
                        enabled = !savingCustomer && !staffLoading,
                        colors = ButtonDefaults.buttonColors(containerColor = KiranaGreen),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 56.dp)
                            .testTag("save_profile_button")
                    ) {
                        if (savingCustomer) {
                            CircularProgressIndicator(
                                color = KiranaSurfaceWhite,
                                modifier = Modifier.size(24.dp),
                                strokeWidth = 2.dp
                            )
                        } else {
                            Text(
                                text = strings.saveContinue,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            // Admin / Staff Google Sign-In section (Gmail login kept strictly for Admin & Packer)
            Card(
                colors = CardDefaults.cardColors(containerColor = KiranaSurfaceWhite),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, KiranaOutline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = strings.staffAdminLoginSubtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                    OutlinedButton(
                        onClick = {
                            onClearExternalError()
                            errorMessage = null
                            staffLoading = true
                            onGoogleSignInClicked(
                                context = context,
                                credentialManager = credentialManager,
                                onAuthSuccess = {
                                    staffLoading = false
                                    onStaffAuthSuccess()
                                },
                                onAuthError = { msg ->
                                    staffLoading = false
                                    errorMessage = msg
                                },
                                scope = scope,
                                onAuthCancelled = { staffLoading = false }
                            )
                        },
                        enabled = !staffLoading && !savingCustomer,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 50.dp)
                            .testTag("staff_google_sign_in_button")
                    ) {
                        if (staffLoading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(22.dp),
                                color = KiranaGreen,
                                strokeWidth = 2.dp
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Default.AdminPanelSettings,
                                contentDescription = null,
                                tint = KiranaGreenDark
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = strings.staffAdminLogin,
                                fontWeight = FontWeight.Bold,
                                color = KiranaGreenDark
                            )
                        }
                    }
                }
            }
        }
    }
}
