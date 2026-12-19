// SPDX-License-Identifier: GPL-3.0-only
// Vol17A17 settings shell.

package io.github.vol17a17.ui.shell

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import io.github.vol17a17.R
import io.github.vol17a17.ShizukuStatus
import io.github.vol17a17.ui.ix.theme.PredictiveBackAnimation
import io.github.vol17a17.ui.ix.theme.PredictiveBackExitDirection
import io.github.vol17a17.ui.ix.theme.ThemeMode
import io.github.vol17a17.ui.ix.theme.UiFamily

@Composable
fun shizukuStatusText(status: ShizukuStatus): String = stringResource(
    when (status) {
        ShizukuStatus.NOT_INSTALLED -> R.string.shizuku_status_not_installed
        ShizukuStatus.NOT_RUNNING -> R.string.shizuku_status_not_running
        ShizukuStatus.WAITING_PERMISSION -> R.string.shizuku_status_waiting
        ShizukuStatus.NEED_AUTH -> R.string.shizuku_status_need_auth
        ShizukuStatus.APPLIED -> R.string.shizuku_status_applied
        ShizukuStatus.AUTHORIZED -> R.string.shizuku_status_authorized
    },
)

@Composable
fun themeModeText(mode: ThemeMode): String = stringResource(
    when (mode) {
        ThemeMode.SYSTEM -> R.string.settings_theme_system
        ThemeMode.LIGHT -> R.string.settings_theme_light
        ThemeMode.DARK -> R.string.settings_theme_dark
    },
)

@Composable
fun uiFamilyName(family: UiFamily): String = stringResource(
    when (family) {
        UiFamily.MATERIAL3 -> R.string.theme_family_material3
        UiFamily.MIUIX -> R.string.theme_family_miuix
    },
)

@Composable
fun predictiveBackText(animation: PredictiveBackAnimation): String = stringResource(
    when (animation) {
        PredictiveBackAnimation.None -> R.string.theme_predictive_back_none
        PredictiveBackAnimation.AOSP -> R.string.theme_predictive_back_aosp
        PredictiveBackAnimation.MIUIX -> R.string.theme_predictive_back_miuix
        PredictiveBackAnimation.Scale -> R.string.theme_predictive_back_scale
        PredictiveBackAnimation.Classic -> R.string.theme_predictive_back_classic
    },
)

@Composable
fun exitDirectionText(direction: PredictiveBackExitDirection): String = stringResource(
    when (direction) {
        PredictiveBackExitDirection.FOLLOW_GESTURE -> R.string.theme_exit_direction_follow
        PredictiveBackExitDirection.ALWAYS_RIGHT -> R.string.theme_exit_direction_right
        PredictiveBackExitDirection.ALWAYS_LEFT -> R.string.theme_exit_direction_left
    },
)
