package com.phutthada.moneytracker.feature.security

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.phutthada.moneytracker.R
import com.phutthada.moneytracker.core.designsystem.components.NothingBadgePill
import com.phutthada.moneytracker.core.designsystem.components.NothingCard
import com.phutthada.moneytracker.core.designsystem.theme.NothingColors
import com.phutthada.moneytracker.core.designsystem.theme.NothingThemeTokens
import com.phutthada.moneytracker.core.designsystem.theme.NothingTypographyHelper

@Composable
fun PinSettingsScreen(
    contentPadding: PaddingValues,
    onBack: () -> Unit,
    viewModel: SecurityViewModel = hiltViewModel(),
) {
    val state by viewModel.securityState.collectAsStateWithLifecycle()
    val colors = NothingThemeTokens.colors

    var newPin by remember { mutableStateOf("") }
    var confirmPin by remember { mutableStateOf("") }
    var statusError by remember { mutableStateOf(false) }
    var savedSuccess by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(contentPadding)
            .padding(horizontal = 18.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(
                    Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = stringResource(R.string.action_back),
                    tint = colors.textPrimary,
                )
            }
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = stringResource(R.string.pin_settings_title),
                color = colors.textPrimary,
                style = NothingTypographyHelper.groteskStyle(
                    text = stringResource(R.string.pin_settings_title),
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                ),
            )
        }

        NothingCard(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = stringResource(
                    if (state.isPinEnabled) R.string.pin_change_label else R.string.pin_enable_label,
                ),
                color = colors.textPrimary,
                style = NothingTypographyHelper.groteskStyle(
                    text = stringResource(R.string.pin_enable_label),
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                ),
            )
            Spacer(modifier = Modifier.height(10.dp))

            OutlinedTextField(
                value = newPin,
                onValueChange = { raw ->
                    newPin = raw.filter { it.isDigit() }.take(6)
                    statusError = false
                    savedSuccess = false
                },
                label = { Text(stringResource(R.string.pin_enter_new)) },
                singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = confirmPin,
                onValueChange = { raw ->
                    confirmPin = raw.filter { it.isDigit() }.take(6)
                    statusError = false
                    savedSuccess = false
                },
                label = { Text(stringResource(R.string.pin_confirm_new)) },
                singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                modifier = Modifier.fillMaxWidth(),
            )

            if (statusError) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = stringResource(R.string.pin_mismatch),
                    color = NothingColors.NothingRed,
                    style = NothingTypographyHelper.groteskStyle(
                        text = stringResource(R.string.pin_mismatch),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                    ),
                )
            }
            if (savedSuccess) {
                Spacer(modifier = Modifier.height(8.dp))
                NothingBadgePill(
                    text = stringResource(R.string.pin_saved),
                    ledColor = colors.income,
                )
            }

            Spacer(modifier = Modifier.height(12.dp))
            Button(
                onClick = {
                    if (newPin.length == 6 && newPin == confirmPin) {
                        viewModel.saveNewPin(newPin) {
                            newPin = ""
                            confirmPin = ""
                            savedSuccess = true
                        }
                    } else {
                        statusError = true
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.textPrimary,
                    contentColor = colors.background,
                ),
            ) {
                Text(stringResource(R.string.action_save))
            }

            if (state.isPinEnabled) {
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedButton(
                    onClick = {
                        viewModel.disablePin()
                        savedSuccess = true
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(0.8.dp, NothingColors.NothingRed),
                ) {
                    Text(stringResource(R.string.pin_disable_label), color = NothingColors.NothingRed)
                }
            }
        }

        if (state.isPinEnabled && viewModel.isBiometricAvailable) {
            NothingCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(R.string.pin_biometrics_toggle),
                        color = colors.textPrimary,
                        style = NothingTypographyHelper.groteskStyle(
                            text = stringResource(R.string.pin_biometrics_toggle),
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium,
                        ),
                        modifier = Modifier.weight(1f),
                    )
                    Switch(
                        checked = state.isBiometricsEnabled,
                        onCheckedChange = viewModel::setBiometricsEnabled,
                    )
                }
            }
        }
    }
}
