package com.photopdf.converter.ui.about

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.HelpOutline
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withLink
import androidx.compose.ui.unit.dp
import com.photopdf.converter.BuildConfig
import com.photopdf.converter.R

/**
 * Version, the tour of the overview, privacy information and the licenses of the open-source software
 * and the typeface the app is built with.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AboutScreen(onBack: () -> Unit, onShowTour: () -> Unit) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.about_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = stringResource(R.string.action_back))
                    }
                },
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(24.dp),
        ) {
            Column {
                Text(stringResource(R.string.app_name), style = MaterialTheme.typography.headlineSmall)
                Text(
                    text = stringResource(R.string.about_version, BuildConfig.VERSION_NAME),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Section(R.string.about_tour_title) {
                OutlinedButton(onClick = onShowTour, contentPadding = ButtonDefaults.ButtonWithIconContentPadding) {
                    Icon(Icons.AutoMirrored.Outlined.HelpOutline, contentDescription = null)
                    Spacer(Modifier.size(ButtonDefaults.IconSpacing))
                    Text(stringResource(R.string.about_tour_action))
                }
            }
            Section(R.string.about_privacy_title) {
                Paragraph(stringResource(R.string.about_privacy_offline))
                Paragraph(stringResource(R.string.about_privacy_storage))
                Paragraph(stringResource(R.string.about_privacy_permissions))
            }
            Section(R.string.about_licenses_title) {
                Paragraph(stringResource(R.string.about_licenses_intro))
                OpenSourceSoftware.forEach { name -> Paragraph("•  $name") }
                LicenseLink(R.string.about_license_link, APACHE_LICENSE_URL)
                Paragraph(stringResource(R.string.about_font_license))
                LicenseLink(R.string.about_font_license_link, OPEN_FONT_LICENSE_URL)
            }
        }
    }
}

@Composable
private fun Section(@StringRes title: Int, content: @Composable ColumnScope.() -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(stringResource(title), style = MaterialTheme.typography.titleMedium)
        content()
    }
}

@Composable
private fun Paragraph(text: String) {
    Text(text, style = MaterialTheme.typography.bodyMedium)
}

/** Opens a license text in the browser; the app itself has no internet access. */
@Composable
private fun LicenseLink(@StringRes label: Int, url: String) {
    val uriHandler = LocalUriHandler.current
    val text = stringResource(label)
    val linkStyle = TextLinkStyles(
        SpanStyle(color = MaterialTheme.colorScheme.primary, textDecoration = TextDecoration.Underline),
    )
    val linkText = buildAnnotatedString {
        val link = LinkAnnotation.Url(url, linkStyle) {
            // Without a browser there is nothing to open the link with.
            runCatching { uriHandler.openUri(url) }
        }
        withLink(link) { append(text) }
    }
    Text(linkText, style = MaterialTheme.typography.bodyMedium)
}

/** The open-source software in the app, all published under the Apache License 2.0. */
private val OpenSourceSoftware = listOf(
    "AndroidX (Activity, Core, ExifInterface, Graphics, Lifecycle, Navigation)",
    "Jetpack Compose, Material 3, Material Icons",
    "Kotlin standard library, kotlinx.coroutines, kotlinx.serialization",
)

private const val APACHE_LICENSE_URL = "https://www.apache.org/licenses/LICENSE-2.0"
private const val OPEN_FONT_LICENSE_URL = "https://openfontlicense.org"
