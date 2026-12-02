package com.qiekj.hotwater.ui.login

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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.qiekj.hotwater.ui.AuthUiState
import com.qiekj.hotwater.ui.components.MorphButtonState
import com.qiekj.hotwater.ui.components.MorphingActionButton
import com.qiekj.hotwater.ui.components.ShakeableInputCard
import com.qiekj.hotwater.ui.theme.HotWaterColors

@Composable
fun LoginScreen(
    auth: AuthUiState,
    onPhoneChange: (String) -> Unit,
    onCodeChange: (String) -> Unit,
    onSendCode: () -> Unit,
    onSubmitLogin: () -> Unit
) {
    val codeFocusRequester = remember { FocusRequester() }
    val scrollState = rememberScrollState()

    LaunchedEffect(auth.sendCodeSuccessTick) {
        if (auth.sendCodeSuccessTick > 0) {
            runCatching { codeFocusRequester.requestFocus() }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(HotWaterColors.Bg)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
                .verticalScroll(scrollState)
                .padding(horizontal = 30.dp, vertical = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Spacer(Modifier.height(12.dp))

            Text(
                text = "Musy Water",
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                color = HotWaterColors.OnSurface,
                letterSpacing = (-0.4).sp
            )

            Spacer(Modifier.height(24.dp))

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(9.dp)
            ) {
                Text(
                    text = "手机号",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = HotWaterColors.OnSurfaceVar,
                    modifier = Modifier.fillMaxWidth().padding(start = 2.dp, bottom = 1.dp)
                )
                ShakeableInputCard(
                    shakeTick = auth.phoneShakeTick,
                    modifier = Modifier.height(52.dp)
                ) {
                    BasicTextField(
                        value = auth.phoneInput,
                        onValueChange = onPhoneChange,
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Number,
                            imeAction = ImeAction.Next
                        ),
                        keyboardActions = KeyboardActions(
                            onNext = { runCatching { codeFocusRequester.requestFocus() } }
                        ),
                        textStyle = TextStyle(
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = HotWaterColors.OnSurface,
                            fontFeatureSettings = "tnum"
                        ),
                        cursorBrush = SolidColor(HotWaterColors.Primary),
                        modifier = Modifier
                            .fillMaxWidth()
                    )
                }

                Text(
                    text = "验证码",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = HotWaterColors.OnSurfaceVar,
                    modifier = Modifier.fillMaxWidth().padding(start = 2.dp, bottom = 1.dp)
                )
                ShakeableInputCard(
                    shakeTick = auth.codeShakeTick,
                    modifier = Modifier.height(52.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        BasicTextField(
                            value = auth.codeInput,
                            onValueChange = onCodeChange,
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Number,
                                imeAction = ImeAction.Done
                            ),
                            keyboardActions = KeyboardActions(
                                onDone = { onSubmitLogin() }
                            ),
                            textStyle = TextStyle(
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = HotWaterColors.OnSurface,
                                fontFeatureSettings = "tnum"
                            ),
                            cursorBrush = SolidColor(HotWaterColors.Primary),
                            modifier = Modifier
                                .weight(1f)
                                .focusRequester(codeFocusRequester)
                        )

                        val canSend = !auth.sendingCode && auth.sendCodeCountdown <= 0
                        val sendLabel = when {
                            auth.sendingCode -> "发送中…"
                            auth.sendCodeCountdown > 0 -> "${auth.sendCodeCountdown}s 后重发"
                            else -> "发送验证码"
                        }
                        Text(
                            text = sendLabel,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (canSend) HotWaterColors.Primary else Color(0xFFC4B4AE),
                            modifier = Modifier
                                .clickable(enabled = canSend, onClick = onSendCode)
                                .padding(start = 12.dp, top = 6.dp, bottom = 6.dp)
                        )
                    }
                }

                auth.loginBubbleText?.takeIf { it.isNotBlank() }?.let { message ->
                    Text(
                        text = message,
                        fontSize = 12.sp,
                        color = if (auth.loginBubbleError) HotWaterColors.Danger else HotWaterColors.OnSurfaceVar,
                        modifier = Modifier.fillMaxWidth().padding(start = 2.dp, top = 2.dp)
                    )
                }

                Spacer(Modifier.height(6.dp))

                MorphingActionButton(
                    text = "登 录",
                    loadingText = "登录中…",
                    state = if (auth.loggingIn) MorphButtonState.LOADING else MorphButtonState.IDLE,
                    onClick = onSubmitLogin
                )
            }


        }
    }
}
