package com.logix.transit.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import com.logix.transit.domain.AppLanguage
import com.logix.transit.ui.theme.TransitColors
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun LoginScreen(
    strings: Strings,
    lang: AppLanguage,
    onLang: (AppLanguage) -> Unit,
    onLogin: (name: String, phone: String) -> Unit
) {
    // Pre-filled dummy autofill credentials (editable anytime)
    var name by rememberSaveable { mutableStateOf("Rushi") }
    var phone by rememberSaveable { mutableStateOf("9876543210") }
    var isSigningIn by remember { mutableStateOf(false) }
    val focusManager = LocalFocusManager.current
    val scrollState = rememberScrollState()
    val scope = rememberCoroutineScope()

    val performLogin: (String, String) -> Unit = { rawName, rawPhone ->
        if (!isSigningIn) {
            focusManager.clearFocus()
            isSigningIn = true
            val resolvedName = rawName.trim().ifBlank { "Rushi" }
            val resolvedPhone = rawPhone.trim().ifBlank { "9876543210" }
            scope.launch {
                // Brief tactile hold so the login state is clearly felt before entering the map
                delay(850L)
                onLogin(resolvedName, resolvedPhone)
            }
        }
    }

    val submitLogin = {
        performLogin(name, phone)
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
                    // Right-aligned minimal EN | मराठी pill
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        LoginLangPill(
                            strings = strings,
                            lang = lang,
                            onLang = onLang
                        )
                    }

                    Spacer(modifier = Modifier.height(32.dp))

                    // Editorial brand header directly on white
                    Image(
                        painter = painterResource(id = R.drawable.ic_launcher_foreground),
                        contentDescription = strings.appName,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(64.dp)
                            .clip(RoundedCornerShape(18.dp))
                    )

                    Spacer(modifier = Modifier.height(20.dp))

                    Text(
                        text = strings.appName,
                        fontSize = 32.sp,
                        lineHeight = 38.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = (-0.9).sp,
                        color = TransitColors.Obsidian
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    Text(
                        text = strings.citySubtitle,
                        fontSize = 15.sp,
                        lineHeight = 22.sp,
                        fontWeight = FontWeight.Medium,
                        color = TransitColors.Muted
                    )

                    Spacer(modifier = Modifier.height(36.dp))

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
                            performLogin("Rushi", "9876543210")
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

                // Subtle centered footer note directly on white
                Text(
                    text = strings.loginDemoNote,
                    fontSize = 12.sp,
                    lineHeight = 18.sp,
                    color = TransitColors.Subtle,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 28.dp, start = 8.dp, end = 8.dp)
                )
            }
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
