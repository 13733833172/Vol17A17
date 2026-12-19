// SPDX-License-Identifier: GPL-3.0-only
// Vol17A17 settings shell.

package io.github.vol17a17.ui.shell

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.plus
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.vol17a17.R
import io.github.vol17a17.ui.ix.nav.LocalNavigator
import io.github.vol17a17.ui.ix.theme.InstallerTheme
import io.github.vol17a17.ui.ix.theme.UiFamily
import top.yukonga.miuix.kmp.basic.Text as MiuixText
import top.yukonga.miuix.kmp.theme.MiuixTheme

/** Full license and third-party notice texts bundled inside the APK. */
@Composable
fun LicensePage(outerPadding: PaddingValues) {
    val navigator = LocalNavigator.current
    val context = LocalContext.current
    val gpl = remember { readAsset(context, "licenses/GPL-3.0-only.txt") }
    val notices = remember { readAsset(context, "licenses/THIRD_PARTY_NOTICES.txt") }
    val apache = remember { readAsset(context, "licenses/APACHE-2.0.txt") }

    FamilyPage(
        title = stringResource(R.string.license_page_title),
        onBack = { navigator.pop() },
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = padding + outerPadding + PaddingValues(vertical = 8.dp),
        ) {
            item {
                FamilySection(title = stringResource(R.string.license_gpl_section)) {
                    row { LicenseTextBlock(gpl) }
                }
            }
            item {
                FamilySection(title = stringResource(R.string.license_third_party_section)) {
                    row { LicenseTextBlock(notices) }
                }
            }
            item {
                FamilySection(title = stringResource(R.string.license_apache_section)) {
                    row { LicenseTextBlock(apache) }
                }
            }
            item { Spacer(Modifier.height(8.dp)) }
        }
    }
}

private fun readAsset(context: android.content.Context, path: String): String = try {
    context.assets.open(path).bufferedReader().use { it.readText() }
} catch (_: Throwable) {
    ""
}

@Composable
private fun LicenseTextBlock(text: String) {
    if (InstallerTheme.uiFamily == UiFamily.MIUIX) {
        MiuixText(
            text = text.ifBlank { "—" },
            style = MiuixTheme.textStyles.footnote1,
            color = MiuixTheme.colorScheme.onSurface,
            modifier = Modifier.padding(16.dp),
        )
    } else {
        Text(
            text = text.ifBlank { "—" },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(16.dp),
        )
    }
}
