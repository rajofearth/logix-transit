package com.logix.transit.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.logix.transit.R
import com.logix.transit.data.VehiclePreset
import com.logix.transit.domain.AppLanguage
import com.logix.transit.ui.theme.TransitColors
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private data class OnboardingVehicleOption(
    val preset: VehiclePreset,
    val titleEn: String,
    val titleMr: String,
    val mileageTag: String
)

private val MaharashtraVehicleOptions = listOf(
    OnboardingVehicleOption(VehiclePreset.NONE, "No vehicle", "वाहन नाही", "Bus & apps"),
    OnboardingVehicleOption(VehiclePreset.COMMUTER_BIKE, "Activa / Splendor", "अ‍ॅक्टिव्हा / स्प्लेंडर", "58 km/L"),
    OnboardingVehicleOption(VehiclePreset.MOTORCYCLE_150, "Pulsar / Shine", "पल्सर / शाईन", "38 km/L"),
    OnboardingVehicleOption(VehiclePreset.EV_SCOOTER, "EV Scooter", "ईव्ही स्कूटर", "₹0.35/km"),
    OnboardingVehicleOption(VehiclePreset.CAR_HATCHBACK, "Swift / WagonR", "स्विफ्ट / वॅगनआर", "16 km/L"),
    OnboardingVehicleOption(VehiclePreset.HEAVY_BIKE, "Bullet / 350cc", "बुलेट / ३५० सीसी", "14 km/L"),
    OnboardingVehicleOption(VehiclePreset.SUV_V8, "Scorpio / SUV", "स्कॉर्पिओ / एसयूव्ही", "8 km/L")
)

@Composable
fun LoginScreen(
    strings: Strings,
    lang: AppLanguage,
    onLang: (AppLanguage) -> Unit,
    onLogin: (name: String, phone: String) -> Unit,
    initialVehicle: VehiclePreset = VehiclePreset.NONE,
    onSelectVehicle: (VehiclePreset) -> Unit = {}
) {
    // Pre-filled dummy autofill credentials (editable anytime)
    var name by rememberSaveable { mutableStateOf("Rushi") }
    var phone by rememberSaveable { mutableStateOf("9876543210") }
    var selectedVehicle by rememberSaveable { mutableStateOf(initialVehicle) }
    var isSigningIn by remember { mutableStateOf(false) }
    // Interactive onboarding: 0 = Voice/Map MVP, 1 = Multi-App & Fuel Economics MVP, 2 = Quick Setup & Sign In
    var onboardingStep by rememberSaveable { mutableIntStateOf(0) }
    val focusManager = LocalFocusManager.current
    val scrollState = rememberScrollState()
    val scope = rememberCoroutineScope()

    val performLogin: (String, String, VehiclePreset) -> Unit = { rawName, rawPhone, preset ->
        if (!isSigningIn) {
            focusManager.clearFocus()
            isSigningIn = true
            val resolvedName = rawName.trim().ifBlank { "Rushi" }
            val resolvedPhone = rawPhone.trim().ifBlank { "9876543210" }
            onSelectVehicle(preset)
            scope.launch {
                // Brief tactile hold so the login state is clearly felt before entering the map
                delay(850L)
                onLogin(resolvedName, resolvedPhone)
            }
        }
    }

    val submitLogin = {
        performLogin(name, phone, selectedVehicle)
    }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedTextColor = TransitColors.Ink,
        unfocusedTextColor = TransitColors.Ink,
        focusedContainerColor = Color.White,
        unfocusedContainerColor = TransitColors.SurfaceSubtle,
        focusedBorderColor = TransitColors.Teal,
        unfocusedBorderColor = Color.Transparent,
        focusedLabelColor = TransitColors.Teal,
        unfocusedLabelColor = TransitColors.Muted,
        cursorColor = TransitColors.Teal
    )

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.White)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
    ) {
        val viewportHeight = maxHeight

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
                .padding(horizontal = 24.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = viewportHeight)
                    .padding(top = 8.dp, bottom = 20.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    // Top row: optional Skip during interactive preview + minimal EN | मराठी pill
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (onboardingStep < 2) {
                            TextButton(
                                onClick = { onboardingStep = 2 },
                                contentPadding = PaddingValues(horizontal = 4.dp)
                            ) {
                                Text(
                                    text = if (lang == AppLanguage.MR) "वगळा" else "Skip",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = TransitColors.Muted
                                )
                            }
                        } else {
                            Spacer(modifier = Modifier.width(1.dp))
                        }
                        LoginLangPill(
                            strings = strings,
                            lang = lang,
                            onLang = onLang
                        )
                    }

                    Spacer(modifier = Modifier.height(20.dp))

                    // Editorial brand header directly on white
                    Image(
                        painter = painterResource(id = R.drawable.ic_launcher_foreground),
                        contentDescription = strings.appName,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(56.dp)
                            .clip(RoundedCornerShape(16.dp))
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    Text(
                        text = strings.appName,
                        fontSize = 30.sp,
                        lineHeight = 36.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = (-0.8).sp,
                        color = TransitColors.Obsidian
                    )

                    Spacer(modifier = Modifier.height(3.dp))

                    Text(
                        text = strings.citySubtitle,
                        fontSize = 14.sp,
                        lineHeight = 20.sp,
                        fontWeight = FontWeight.Medium,
                        color = TransitColors.Muted
                    )

                    Spacer(modifier = Modifier.height(22.dp))

                    // Interactive MVP onboarding preview -> Smoothly transitions into Quick Login + Vehicle Picker
                    AnimatedContent(
                        targetState = onboardingStep,
                        transitionSpec = {
                            val forward = targetState >= initialState
                            (fadeIn(tween(220, easing = FastOutSlowInEasing)) +
                                slideInHorizontally(tween(220, easing = FastOutSlowInEasing)) { w ->
                                    if (forward) w / 6 else -w / 6
                                }) togetherWith
                                (fadeOut(tween(160, easing = FastOutSlowInEasing)) +
                                    slideOutHorizontally(tween(180, easing = FastOutSlowInEasing)) { w ->
                                        if (forward) -w / 6 else w / 6
                                    })
                        },
                        label = "onboardingStep"
                    ) { step ->
                        if (step < 2) {
                            OnboardingMvpPreview(
                                step = step,
                                lang = lang,
                                onNext = { onboardingStep = step + 1 },
                                onSelectStep = { onboardingStep = it }
                            )
                        } else {
                            Column(modifier = Modifier.fillMaxWidth()) {
                    // Sleek filled-surface inputs directly on white (pre-filled with editable dummy data)
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it.take(40) },
                        enabled = !isSigningIn,
                        label = { Text(strings.loginNameLabel) },
                        placeholder = {
                            Text(
                                text = if (lang == AppLanguage.MR) strings.demoCommuter else "Rushi",
                                color = TransitColors.Subtle
                            )
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Words,
                            imeAction = ImeAction.Next
                        ),
                        keyboardActions = KeyboardActions(
                            onNext = { focusManager.moveFocus(FocusDirection.Down) }
                        ),
                        colors = fieldColors,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 56.dp)
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    OutlinedTextField(
                        value = phone,
                        onValueChange = { input ->
                            phone = input.filter { it.isDigit() }.take(12)
                        },
                        enabled = !isSigningIn,
                        label = { Text(strings.loginPhoneLabel) },
                        placeholder = {
                            Text(
                                text = "9876543210",
                                color = TransitColors.Subtle
                            )
                        },
                        prefix = {
                            Text(
                                text = "+91 ",
                                fontWeight = FontWeight.Medium,
                                color = TransitColors.Muted
                            )
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Number,
                            imeAction = ImeAction.Done
                        ),
                        keyboardActions = KeyboardActions(
                            onDone = { submitLogin() }
                        ),
                        colors = fieldColors,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 56.dp)
                    )

                    Spacer(modifier = Modifier.height(18.dp))

                    // Optional onboarding vehicle picker (Maharashtra bikes & cars for live mileage/savings comparison)
                    val mr = lang == AppLanguage.MR
                    Text(
                        text = if (mr) "तुमचे स्वतःचे वाहन आहे का? (ऐच्छिक)" else "Your vehicle (optional)",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = TransitColors.Ink
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = if (mr) "बस व अ‍ॅप्ससोबत इंधन खर्चाची तुलना करण्यासाठी निवडा" else "Compare petrol/EV cost vs Bus, Rapido, Ola & Uber",
                        fontSize = 12.sp,
                        color = TransitColors.Muted
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        MaharashtraVehicleOptions.forEach { opt ->
                            val isSelected = selectedVehicle == opt.preset
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (isSelected) TransitColors.Obsidian else TransitColors.SurfaceSubtle,
                                border = if (isSelected) null else BorderStroke(1.dp, TransitColors.Border),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable(enabled = !isSigningIn, role = Role.RadioButton) {
                                        selectedVehicle = opt.preset
                                    }
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = if (mr) opt.titleMr else opt.titleEn,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (isSelected) Color.White else TransitColors.Ink,
                                        maxLines = 1
                                    )
                                    Text(
                                        text = opt.mileageTag,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = if (isSelected) TransitColors.OlaLime else TransitColors.Muted,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(20.dp))

                    // Primary 56dp solid Obsidian CTA with brief signing-in hold
                    Button(
                        onClick = submitLogin,
                        enabled = !isSigningIn,
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = TransitColors.Obsidian,
                            contentColor = Color.White,
                            disabledContainerColor = TransitColors.Obsidian.copy(alpha = 0.85f),
                            disabledContentColor = Color.White
                        ),
                        elevation = ButtonDefaults.buttonElevation(
                            defaultElevation = 0.dp,
                            pressedElevation = 0.dp
                        ),
                        contentPadding = PaddingValues(horizontal = 20.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp)
                    ) {
                        if (isSigningIn) {
                            CircularProgressIndicator(
                                color = TransitColors.OlaLime,
                                strokeWidth = 2.2.dp,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = if (lang == AppLanguage.MR) "लॉगिन होत आहे…" else "Signing in…",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White,
                                maxLines = 1
                            )
                        } else {
                            Text(
                                text = strings.loginContinue,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Secondary 52dp soft TealTint guest button (zero border)
                    Button(
                        onClick = {
                            name = "Rushi"
                            phone = "9876543210"
                            performLogin("Rushi", "9876543210", selectedVehicle)
                        },
                        enabled = !isSigningIn,
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = TransitColors.TealTint,
                            contentColor = TransitColors.TealDark
                        ),
                        elevation = ButtonDefaults.buttonElevation(
                            defaultElevation = 0.dp,
                            pressedElevation = 0.dp
                        ),
                        contentPadding = PaddingValues(horizontal = 20.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                    ) {
                        Text(
                            text = strings.loginQuickGuest,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = TransitColors.TealDark,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                            }
                        }
                    }
                }

                // Subtle centered footer note directly on white
                Text(
                    text = strings.loginDemoNote,
                    fontSize = 12.sp,
                    lineHeight = 18.sp,
                    color = TransitColors.Subtle,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 20.dp, start = 8.dp, end = 8.dp)
                )
            }
        }
    }
}

@Composable
private fun OnboardingMvpPreview(
    step: Int,
    lang: AppLanguage,
    onNext: () -> Unit,
    onSelectStep: (Int) -> Unit
) {
    val mr = lang == AppLanguage.MR
    var selectedCompareIdx by rememberSaveable { mutableIntStateOf(0) }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        if (step == 0) {
            // MVP 1: Voice + Road-Snapped Map + Satellite + Offline
            Text(
                text = if (mr) "बोला किंवा टॅप करा, थेट मार्ग पहा" else "Speak or tap. Real road routes.",
                fontSize = 22.sp,
                lineHeight = 28.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.5).sp,
                color = TransitColors.Obsidian
            )
            Text(
                text = if (mr) "इंग्रजी, हिंग्लिश किंवा मराठीत बोला — ऑफलाइन मार्ग, सॅटेलाइट नकाशा आणि आवाजात मार्गदर्शन." else "Speak in English, Hinglish, or Marathi — clean local road routes, Satellite view, and voice steps even offline.",
                fontSize = 14.sp,
                lineHeight = 20.sp,
                color = TransitColors.Muted
            )

            // Interactive mini visual preview card
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = TransitColors.Canvas,
                border = BorderStroke(1.dp, TransitColors.Border),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(TransitColors.Teal),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = TransitIcons.Mic,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Text(
                            text = if (mr) "\"माझे ठिकाण ते प्रोझोन मॉल\"" else "\"My location to Prozone Mall\"",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = TransitColors.Obsidian
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OnboardingMiniPill(TransitProvider.SMART_CITY_BUS, if (mr) "बस" else "Bus", Modifier.weight(1f))
                        OnboardingMiniPill(TransitProvider.OLA_AUTO, if (mr) "ऑटो" else "Auto", Modifier.weight(1f))
                        OnboardingMiniPill(TransitProvider.FLIGHT_IXU, "IXU", Modifier.weight(1f))
                    }
                }
            }
        } else {
            // MVP 2: Interactive Multi-App & Own-Vehicle Economics Comparison
            Text(
                text = if (mr) "सर्व अ‍ॅप्स व इंधन खर्च एकाच ठिकाणी" else "Compare Bus, your bike & ride apps.",
                fontSize = 22.sp,
                lineHeight = 28.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.5).sp,
                color = TransitColors.Obsidian
            )
            Text(
                text = if (mr) "स्मार्ट सिटी बस, स्वतःचे वाहन (पेट्रोल/EV), रॅपिडो, ओला आणि उबरची एका नजरेत तुलना करा व थेट अ‍ॅप उघडा." else "See Smart City Bus, your vehicle fuel cost, Rapido, Ola & Uber side-by-side — then jump straight into any app.",
                fontSize = 14.sp,
                lineHeight = 20.sp,
                color = TransitColors.Muted
            )

            // Interactive tappable mini economics preview (Railway Station -> Prozone Mall ~6.8 km)
            val rows = listOf(
                Triple(TransitProvider.SMART_CITY_BUS, if (mr) "स्मार्ट सिटी बस · ३५ मि." else "Smart City Bus · 35 min", "₹15"),
                Triple(TransitProvider.OWN_VEHICLE, if (mr) "अ‍ॅक्टिव्हा (58 km/L) · १८ मि." else "Activa (58 km/L) · 18 min", "₹12"),
                Triple(TransitProvider.RAPIDO, if (mr) "रॅपिडो बाईक · १९ मि." else "Rapido Bike · 19 min", "₹45–59"),
                Triple(TransitProvider.OLA_AUTO, if (mr) "ओला ऑटो · २२ मि." else "Ola Auto · 22 min", "₹95–125")
            )
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = TransitColors.Canvas,
                border = BorderStroke(1.dp, TransitColors.Border),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    rows.forEachIndexed { idx, (provider, title, price) ->
                        val active = selectedCompareIdx == idx
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (active) Color.White else Color.Transparent,
                            border = if (active) BorderStroke(1.2.dp, TransitColors.Teal) else null,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { selectedCompareIdx = idx }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                ProviderLogoBadge(provider = provider, size = 26.dp)
                                Text(
                                    text = title,
                                    fontSize = 13.sp,
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                    color = TransitColors.Obsidian,
                                    modifier = Modifier.weight(1f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = price,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = if (active) TransitColors.Teal else TransitColors.Obsidian
                                )
                            }
                        }
                    }
                }
            }
        }

        // Animated progress indicator dots
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            repeat(3) { idx ->
                val isActive = idx == step
                val width by animateDpAsState(
                    targetValue = if (isActive) 22.dp else 7.dp,
                    animationSpec = tween(220, easing = FastOutSlowInEasing),
                    label = "dotW"
                )
                Box(
                    modifier = Modifier
                        .padding(horizontal = 4.dp)
                        .height(7.dp)
                        .width(width)
                        .clip(CircleShape)
                        .background(if (isActive) TransitColors.Obsidian else TransitColors.BorderStrong)
                        .clickable { onSelectStep(idx) }
                )
            }
        }

        Button(
            onClick = onNext,
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = TransitColors.Obsidian,
                contentColor = Color.White
            ),
            elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp, pressedElevation = 0.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
        ) {
            Text(
                text = if (step == 0) {
                    if (mr) "पुढे पहा" else "Next"
                } else {
                    if (mr) "सुरू करा" else "Get started"
                },
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                color = Color.White
            )
        }
    }
}

@Composable
private fun OnboardingMiniPill(
    provider: TransitProvider,
    label: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = Color.White,
        border = BorderStroke(1.dp, TransitColors.Border),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            ProviderLogoBadge(provider = provider, size = 20.dp)
            Text(
                text = label,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = TransitColors.Obsidian,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun LoginLangPill(
    strings: Strings,
    lang: AppLanguage,
    onLang: (AppLanguage) -> Unit
) {
    Row(
        modifier = Modifier
            .height(48.dp)
            .semantics { contentDescription = strings.switchLanguage },
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier
                .height(34.dp)
                .clip(RoundedCornerShape(17.dp))
                .background(TransitColors.SurfaceSubtle)
                .padding(3.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            LoginLangSegment(
                label = strings.langEn,
                active = lang == AppLanguage.EN,
                onClick = { onLang(AppLanguage.EN) }
            )
            LoginLangSegment(
                label = strings.langMr,
                active = lang == AppLanguage.MR,
                onClick = { onLang(AppLanguage.MR) }
            )
        }
    }
}

@Composable
private fun LoginLangSegment(
    label: String,
    active: Boolean,
    onClick: () -> Unit
) {
    val bg by animateColorAsState(
        targetValue = if (active) TransitColors.Obsidian else Color.Transparent,
        label = "loginLangBg"
    )
    Box(
        modifier = Modifier
            .fillMaxHeight()
            .clip(RoundedCornerShape(14.dp))
            .background(bg)
            .clickable(role = Role.Tab, onClick = onClick)
            .semantics {
                selected = active
                contentDescription = label
            }
            .padding(horizontal = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            fontSize = 12.sp,
            fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
            color = if (active) Color.White else TransitColors.Muted,
            maxLines = 1
        )
    }
}
