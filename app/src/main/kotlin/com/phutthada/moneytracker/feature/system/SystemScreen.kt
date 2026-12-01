package com.phutthada.moneytracker.feature.system

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.phutthada.moneytracker.R
import com.phutthada.moneytracker.core.designsystem.components.NothingCard
import com.phutthada.moneytracker.core.designsystem.theme.NothingThemeTokens
import com.phutthada.moneytracker.core.designsystem.theme.NothingTypographyHelper
import com.phutthada.moneytracker.domain.model.AppLanguage
import com.phutthada.moneytracker.domain.model.AppThemeMode

@Composable
fun SystemScreen(
    contentPadding: PaddingValues,
    onOpenDataManagement: () -> Unit,
    onOpenPinSettings: () -> Unit,
    viewModel: SystemViewModel = hiltViewModel(),
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val colors = NothingThemeTokens.colors
    var profileName by remember { mutableStateOf(settings.userName) }

    LaunchedEffect(settings.userName) {
        if (profileName != settings.userName) {
            profileName = settings.userName
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(contentPadding)
            .padding(horizontal = 18.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Text(
            text = stringResource(R.string.system_title),
            color = colors.textPrimary,
            style = NothingTypographyHelper.groteskStyle(
                text = stringResource(R.string.system_title),
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
            ),
        )

        NothingCard(modifier = Modifier.fillMaxWidth()) {
            OutlinedTextField(
                value = profileName,
                onValueChange = {
                    profileName = it
                    viewModel.setUserName(it)
                },
                label = { Text(stringResource(R.string.system_profile_label)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = stringResource(R.string.system_theme_label),
                color = colors.textSecondary,
                style = NothingTypographyHelper.groteskStyle(
                    text = stringResource(R.string.system_theme_label),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                ),
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                SelectorPill(
                    label = stringResource(R.string.system_theme_system),
                    selected = settings.themeMode == AppThemeMode.SYSTEM,
                    onClick = { viewModel.setThemeMode(AppThemeMode.SYSTEM) },
                    modifier = Modifier.weight(1f),
                )
                SelectorPill(
                    label = stringResource(R.string.system_theme_light),
                    selected = settings.themeMode == AppThemeMode.LIGHT,
                    onClick = { viewModel.setThemeMode(AppThemeMode.LIGHT) },
                    modifier = Modifier.weight(1f),
                )
                SelectorPill(
                    label = stringResource(R.string.system_theme_dark),
                    selected = settings.themeMode == AppThemeMode.DARK,
                    onClick = { viewModel.setThemeMode(AppThemeMode.DARK) },
                    modifier = Modifier.weight(1f),
                )
            }

            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = stringResource(R.string.system_language_label),
                color = colors.textSecondary,
                style = NothingTypographyHelper.groteskStyle(
                    text = stringResource(R.string.system_language_label),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                ),
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                SelectorPill(
                    label = stringResource(R.string.system_lang_system),
                    selected = settings.language == AppLanguage.SYSTEM,
                    onClick = { viewModel.setLanguage(AppLanguage.SYSTEM) },
                    modifier = Modifier.weight(1f),
                )
                SelectorPill(
                    label = stringResource(R.string.system_lang_th),
                    selected = settings.language == AppLanguage.THAI,
                    onClick = { viewModel.setLanguage(AppLanguage.THAI) },
                    modifier = Modifier.weight(1f),
                )
                SelectorPill(
                    label = stringResource(R.string.system_lang_en),
                    selected = settings.language == AppLanguage.ENGLISH,
                    onClick = { viewModel.setLanguage(AppLanguage.ENGLISH) },
                    modifier = Modifier.weight(1f),
                )
            }

            Spacer(modifier = Modifier.height(14.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.system_slip_autosave),
                    color = colors.textPrimary,
                    style = NothingTypographyHelper.groteskStyle(
                        text = stringResource(R.string.system_slip_autosave),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                    ),
                    modifier = Modifier.weight(1f),
                )
                Switch(
                    checked = settings.slipAutoSave,
                    onCheckedChange = viewModel::setSlipAutoSave,
                )
            }
        }

        NothingCard(
            modifier = Modifier.fillMaxWidth(),
            cornerRadius = 20.dp,
            onClick = onOpenDataManagement,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.action_data_management),
                    color = colors.textPrimary,
                    style = NothingTypographyHelper.groteskStyle(
                        text = stringResource(R.string.action_data_management),
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                    ),
                )
                Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = colors.textSecondary)
            }
        }

        NothingCard(
            modifier = Modifier.fillMaxWidth(),
            cornerRadius = 20.dp,
            onClick = onOpenPinSettings,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.action_pin_settings),
                    color = colors.textPrimary,
                    style = NothingTypographyHelper.groteskStyle(
                        text = stringResource(R.string.action_pin_settings),
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                    ),
                )
                Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = colors.textSecondary)
            }
        }

        Spacer(modifier = Modifier.height(88.dp))
    }
}

@Composable
private fun SelectorPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = NothingThemeTokens.colors
    val shape = RoundedCornerShape(12.dp)
    Box(
        modifier = modifier
            .clip(shape)
            .background(if (selected) colors.textPrimary else colors.surfaceSecondary)
            .border(0.8.dp, colors.border, shape)
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            color = if (selected) colors.background else colors.textPrimary,
            style = NothingTypographyHelper.groteskStyle(
                text = label,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
            ),
        )
    }
}
