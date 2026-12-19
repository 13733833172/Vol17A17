// SPDX-License-Identifier: GPL-3.0-only
// Vol17A17 settings shell.

package io.github.vol17a17.ui.shell

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.plus
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.vol17a17.R
import io.github.vol17a17.SettingsUiState
import io.github.vol17a17.ui.ix.nav.LocalNavigator
import io.github.vol17a17.ui.ix.nav.Route

@Composable
fun AboutPage(
    state: SettingsUiState,
    outerPadding: PaddingValues,
) {
    val navigator = LocalNavigator.current
    FamilyPage(
        title = stringResource(R.string.section_about),
        onBack = { navigator.pop() },
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = padding + outerPadding + PaddingValues(vertical = 8.dp),
        ) {
            item {
                FamilySection(title = stringResource(R.string.about_section_app)) {
                    row {
                        FamilyInfoRow(
                            title = stringResource(R.string.app_name),
                            summary = stringResource(R.string.about_version_value, state.versionName),
                            icon = Icons.Rounded.Info,
                        )
                    }
                    row {
                        FamilyInfoRow(
                            title = stringResource(R.string.about_version_title),
                            summary = stringResource(R.string.about_version_extra),
                        )
                    }
                }
            }
            item {
                FamilySection(title = stringResource(R.string.about_section_license)) {
                    row {
                        FamilyNavRow(
                            title = stringResource(R.string.about_license_title),
                            summary = stringResource(R.string.about_license_support),
                            onClick = { navigator.push(Route.License) },
                            icon = Icons.Rounded.Description,
                        )
                    }
                    row {
                        FamilyInfoRow(
                            title = stringResource(R.string.about_license_gpl_title),
                            summary = stringResource(R.string.about_license_gpl_desc),
                        )
                    }
                    row {
                        FamilyInfoRow(
                            title = stringResource(R.string.about_license_apache_title),
                            summary = stringResource(R.string.about_license_apache_desc),
                        )
                    }
                }
            }
            item {
                FamilySection(title = stringResource(R.string.about_section_credits)) {
                    row {
                        FamilyInfoRow(
                            title = stringResource(R.string.about_credit_installerx_title),
                            summary = stringResource(R.string.about_credit_installerx_desc),
                        )
                    }
                    row {
                        FamilyInfoRow(
                            title = stringResource(R.string.about_credit_aosp_title),
                            summary = stringResource(R.string.about_credit_aosp_desc),
                        )
                    }
                    row {
                        FamilyInfoRow(
                            title = stringResource(R.string.about_credit_miuix_title),
                            summary = stringResource(R.string.about_credit_miuix_desc),
                        )
                    }
                    row {
                        FamilyInfoRow(
                            title = stringResource(R.string.about_credit_platform_title),
                            summary = stringResource(R.string.about_credit_platform_desc),
                        )
                    }
                }
            }
            item {
                FamilyFooterText(stringResource(R.string.settings_footer))
                Spacer(Modifier.height(8.dp))
            }
        }
    }
}
