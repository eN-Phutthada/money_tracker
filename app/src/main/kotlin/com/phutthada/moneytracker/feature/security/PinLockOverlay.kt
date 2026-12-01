package com.phutthada.moneytracker.feature.security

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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.phutthada.moneytracker.R
import com.phutthada.moneytracker.core.designsystem.components.NothingLedIndicator
import com.phutthada.moneytracker.core.designsystem.theme.NothingColors
import com.phutthada.moneytracker.core.designsystem.theme.NothingThemeTokens
import com.phutthada.moneytracker.core.designsystem.theme.NothingTypographyHelper

@Composable
fun PinLockOverlay(
    viewModel: SecurityViewModel,
) {
    val state by viewModel.securityState.collectAsStateWithLifecycle()
    val pinInput by viewModel.pinInput.collectAsStateWithLifecycle()
    val pinError by viewModel.pinError.collectAsStateWithLifecycle()
    val colors = NothingThemeTokens.colors
    val context = LocalContext.current
    val activity = context as? FragmentActivity

    val promptTitle = stringResource(R.string.pin_biometric_prompt_title)
    val promptSubtitle = stringResource(R.string.pin_biometric_prompt_subtitle)
    val cancelText = stringResource(R.string.action_cancel)

    LaunchedEffect(state.isLocked, state.isBiometricsEnabled) {
        if (state.isLocked && state.isBiometricsEnabled && activity != null && viewModel.isBiometricAvailable) {
            viewModel.triggerBiometricUnlock(activity, promptTitle, promptSubtitle, cancelText)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .padding(24.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier.widthIn(max = 340.dp).fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            NothingLedIndicator(
                color = if (pinError) NothingColors.NothingRed else colors.textPrimary,
                isPulsing = pinError,
                size = 10.dp,
            )
            Icon(
                imageVector = Icons.Rounded.Lock,
                contentDescription = null,
                tint = colors.textPrimary,
                modifier = Modifier.size(32.dp),
            )
            Text(
                text = stringResource(R.string.pin_lock_title),
                color = colors.textPrimary,
                style = NothingTypographyHelper.monoStyle(fontSize = 16.sp, letterSpacing = 2.sp),
            )
            Text(
                text = stringResource(R.string.pin_lock_subtitle),
                color = colors.textSecondary,
                style = NothingTypographyHelper.groteskStyle(
                    text = stringResource(R.string.pin_lock_subtitle),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Normal,
                ),
            )

            // 6-Dot Indicator
            Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                for (i in 0 until 6) {
                    val filled = i < pinInput.length
                    Box(
                        modifier = Modifier
                            .size(14.dp)
                            .clip(CircleShape)
                            .background(
                                when {
                                    pinError -> NothingColors.NothingRed
                                    filled -> colors.textPrimary
                                    else -> colors.surfaceSecondary
                                },
                            )
                            .border(0.8.dp, colors.border, CircleShape),
                    )
                }
            }

            if (pinError) {
                Text(
                    text = stringResource(R.string.pin_wrong_error),
                    color = NothingColors.NothingRed,
                    style = NothingTypographyHelper.groteskStyle(
                        text = stringResource(R.string.pin_wrong_error),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                    ),
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            val rows = listOf(
                listOf("1", "2", "3"),
                listOf("4", "5", "6"),
                listOf("7", "8", "9"),
                listOf("", "0", "DEL"),
            )
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                rows.forEach { row ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        row.forEach { key ->
                            if (key.isEmpty()) {
                                Spacer(modifier = Modifier.weight(1f))
                            } else {
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(58.dp)
                                        .clip(RoundedCornerShape(18.dp))
                                        .background(colors.surface)
                                        .border(0.8.dp, colors.border, RoundedCornerShape(18.dp))
                                        .clickable {
                                            if (key == "DEL") viewModel.backspace() else viewModel.appendDigit(key)
                                        },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    if (key == "DEL") {
                                        Icon(
                                            Icons.AutoMirrored.Rounded.Backspace,
                                            contentDescription = null,
                                            tint = colors.textPrimary,
                                        )
                                    } else {
                                        Text(
                                            text = key,
                                            color = colors.textPrimary,
                                            style = NothingTypographyHelper.monoStyle(fontSize = 20.sp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (state.isBiometricsEnabled && activity != null && viewModel.isBiometricAvailable) {
                OutlinedButton(
                    onClick = {
                        viewModel.triggerBiometricUnlock(activity, promptTitle, promptSubtitle, cancelText)
                    },
                    shape = RoundedCornerShape(16.dp),
                ) {
                    Icon(Icons.Rounded.Fingerprint, contentDescription = null, tint = NothingColors.NothingRed)
                    Spacer(modifier = Modifier.size(8.dp))
                    Text(stringResource(R.string.pin_biometric_button), color = colors.textPrimary)
                }
            }
        }
    }
}
