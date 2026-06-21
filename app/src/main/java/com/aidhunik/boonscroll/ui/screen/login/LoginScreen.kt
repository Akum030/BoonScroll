package com.aidhunik.boonscroll.ui.screen.login

import android.app.Activity
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SheetState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.aidhunik.boonscroll.ui.theme.BoonScrollColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LoginGateSheet(
    sheetState: SheetState,
    onDismiss: () -> Unit,
    onSuccess: () -> Unit,
    viewModel: LoginViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsState()
    val context = LocalContext.current
    val activity = context as Activity

    // Auto-dismiss on success
    LaunchedEffect(state) {
        if (state is LoginState.Success) {
            onSuccess()
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Color(0xFF1A1D2E),
        dragHandle = null
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 24.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "You've used your 10 free cards today",
                color = BoonScrollColors.TextPrimary,
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = "Sign in to keep swiping — it's free",
                color = BoonScrollColors.TextSecondary,
                fontSize = 14.sp,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(28.dp))

            AnimatedContent(
                targetState = state,
                label = "login_state"
            ) { currentState ->
                when (currentState) {
                    is LoginState.Loading -> {
                        CircularProgressIndicator(color = BoonScrollColors.Primary)
                    }
                    is LoginState.OtpSent -> {
                        OtpInput(
                            verificationId = currentState.verificationId,
                            onVerify = { otp -> viewModel.verifyOtp(currentState.verificationId, otp) },
                            onBack = { viewModel.resetState() }
                        )
                    }
                    is LoginState.Error -> {
                        Text(
                            text = currentState.message,
                            color = Color(0xFFE57373),
                            fontSize = 13.sp,
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(12.dp))
                        TextButton(onClick = { viewModel.resetState() }) {
                            Text("Try again", color = BoonScrollColors.Primary)
                        }
                    }
                    else -> {
                        PhoneAndGoogleOptions(
                            onPhoneSubmit = { phone -> viewModel.sendOtp(phone, activity) },
                            onGoogleClick = { viewModel.signInWithGoogle(activity) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PhoneAndGoogleOptions(
    onPhoneSubmit: (String) -> Unit,
    onGoogleClick: () -> Unit
) {
    var phone by remember { mutableStateOf("") }

    Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        // Phone input
        OutlinedTextField(
            value = phone,
            onValueChange = { if (it.length <= 13) phone = it },
            label = { Text("Phone number", color = BoonScrollColors.TextSecondary) },
            placeholder = { Text("+91 98765 43210", color = BoonScrollColors.TextSecondary.copy(alpha = 0.5f)) },
            leadingIcon = {
                Icon(Icons.Default.Phone, contentDescription = null, tint = BoonScrollColors.TextSecondary)
            },
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Phone,
                imeAction = ImeAction.Done
            ),
            keyboardActions = KeyboardActions(onDone = { if (phone.length >= 10) onPhoneSubmit(phone) }),
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = BoonScrollColors.Primary,
                unfocusedBorderColor = Color.White.copy(alpha = 0.2f),
                focusedTextColor = BoonScrollColors.TextPrimary,
                unfocusedTextColor = BoonScrollColors.TextPrimary,
                cursorColor = BoonScrollColors.Primary
            )
        )
        Spacer(Modifier.height(12.dp))
        Button(
            onClick = { onPhoneSubmit(phone) },
            enabled = phone.length >= 10,
            modifier = Modifier.fillMaxWidth().height(50.dp),
            colors = ButtonDefaults.buttonColors(containerColor = BoonScrollColors.Primary),
            shape = RoundedCornerShape(12.dp)
        ) {
            Text("Send OTP", fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
        }

        Spacer(Modifier.height(20.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            HorizontalDivider(modifier = Modifier.weight(1f), color = Color.White.copy(alpha = 0.15f))
            Text("  or  ", color = BoonScrollColors.TextSecondary, fontSize = 13.sp)
            HorizontalDivider(modifier = Modifier.weight(1f), color = Color.White.copy(alpha = 0.15f))
        }
        Spacer(Modifier.height(20.dp))

        // Google Sign-In
        Button(
            onClick = onGoogleClick,
            modifier = Modifier.fillMaxWidth().height(50.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Color.White),
            shape = RoundedCornerShape(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Text(
                    text = "G",
                    color = Color(0xFF4285F4),
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    text = "Continue with Google",
                    color = Color(0xFF333333),
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 15.sp
                )
            }
        }
    }
}

@Composable
private fun OtpInput(
    verificationId: String,
    onVerify: (String) -> Unit,
    onBack: () -> Unit
) {
    var otp by remember { mutableStateOf("") }

    Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Text("Enter the 6-digit OTP sent to your phone", color = BoonScrollColors.TextSecondary, fontSize = 14.sp, textAlign = TextAlign.Center)
        Spacer(Modifier.height(16.dp))
        OutlinedTextField(
            value = otp,
            onValueChange = { if (it.length <= 6) otp = it },
            label = { Text("OTP", color = BoonScrollColors.TextSecondary) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword, imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { if (otp.length == 6) onVerify(otp) }),
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = BoonScrollColors.Primary,
                unfocusedBorderColor = Color.White.copy(alpha = 0.2f),
                focusedTextColor = BoonScrollColors.TextPrimary,
                unfocusedTextColor = BoonScrollColors.TextPrimary,
                cursorColor = BoonScrollColors.Primary
            )
        )
        Spacer(Modifier.height(12.dp))
        Button(
            onClick = { onVerify(otp) },
            enabled = otp.length == 6,
            modifier = Modifier.fillMaxWidth().height(50.dp),
            colors = ButtonDefaults.buttonColors(containerColor = BoonScrollColors.Primary),
            shape = RoundedCornerShape(12.dp)
        ) {
            Text("Verify OTP", fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
        }
        Spacer(Modifier.height(8.dp))
        TextButton(onClick = onBack) {
            Text("← Change number", color = BoonScrollColors.TextSecondary, fontSize = 13.sp)
        }
    }
}
