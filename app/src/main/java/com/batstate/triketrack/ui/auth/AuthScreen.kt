package com.batstate.triketrack.ui.auth

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.batstate.triketrack.ui.theme.Background
import com.batstate.triketrack.ui.theme.Ink
import com.batstate.triketrack.ui.theme.Teal

@Composable
fun AuthScreen(role: String, onSuccess: () -> Unit, onBack: () -> Unit) {
    var isSignUp by remember { mutableStateOf(false) }
    var name by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var plate by remember { mutableStateOf("") }
    var bodyNo by remember { mutableStateOf("") }
    val isRider = role == "rider"

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Background)
            .statusBarsPadding()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(24.dp)
    ) {
        IconButton(onClick = onBack) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
        }
        Spacer(Modifier.height(12.dp))
        Text(
            text = if (isSignUp) "Create your account" else "Welcome back",
            fontSize = 28.sp,
            fontWeight = FontWeight.Bold,
            color = Ink
        )
        Text(
            text = if (isRider) "Rider account" else "Passenger account",
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            color = Teal
        )
        Spacer(Modifier.height(24.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFFE9E9E9), RoundedCornerShape(50))
                .padding(4.dp)
        ) {
            ModeTab("Log in", !isSignUp, Modifier.weight(1f)) { isSignUp = false }
            ModeTab("Sign up", isSignUp, Modifier.weight(1f)) { isSignUp = true }
        }
        Spacer(Modifier.height(24.dp))

        if (isSignUp) {
            AuthField("Full name", name, { name = it })
            Spacer(Modifier.height(12.dp))
        }
        AuthField("Email", email, { email = it }, KeyboardType.Email)
        Spacer(Modifier.height(12.dp))
        if (isSignUp) {
            AuthField("Mobile number", phone, { phone = it }, KeyboardType.Phone)
            Spacer(Modifier.height(12.dp))
        }
        AuthField("Password", password, { password = it }, KeyboardType.Password, true)

        if (isSignUp && isRider) {
            Spacer(Modifier.height(12.dp))
            AuthField("Plate number", plate, { plate = it })
            Spacer(Modifier.height(12.dp))
            AuthField("Body number", bodyNo, { bodyNo = it })
        }

        Spacer(Modifier.height(28.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(Teal, RoundedCornerShape(50))
                .clickable { onSuccess() }
                .padding(vertical = 18.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = if (isSignUp) "Create account" else "Log in",
                color = Color.White,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun ModeTab(label: String, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    Box(
        modifier = modifier
            .background(if (selected) Color.White else Color.Transparent, RoundedCornerShape(50))
            .clickable { onClick() }
            .padding(vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            fontWeight = FontWeight.Bold,
            color = if (selected) Ink else Color.Gray
        )
    }
}

@Composable
private fun AuthField(
    label: String,
    value: String,
    onChange: (String) -> Unit,
    keyboardType: KeyboardType = KeyboardType.Text,
    isPassword: Boolean = false
) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(label) },
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        visualTransformation = if (isPassword) PasswordVisualTransformation() else VisualTransformation.None,
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = Teal,
            focusedLabelColor = Teal,
            cursorColor = Teal,
            focusedContainerColor = Color.White,
            unfocusedContainerColor = Color.White
        )
    )
}