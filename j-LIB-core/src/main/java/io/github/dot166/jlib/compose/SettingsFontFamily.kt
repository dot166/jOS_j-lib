/*
 * Copyright (C) 2022 The Android Open Source Project
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package io.github.dot166.jlib.compose

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.DeviceFontFamilyName
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily

// This is originally from SettingsLibSpa, its license should be preserved
internal interface SettingsFontFamily {
    val brand: FontFamily
    val plain: FontFamily

    val displayLargeEmphasized: FontFamily
    val displayMediumEmphasized: FontFamily
    val displaySmallEmphasized: FontFamily
    val headlineLargeEmphasized: FontFamily
    val headlineMediumEmphasized: FontFamily
    val headlineSmallEmphasized: FontFamily
    val titleLargeEmphasized: FontFamily
    val titleMediumEmphasized: FontFamily
    val titleSmallEmphasized: FontFamily
    val bodyLargeEmphasized: FontFamily
    val bodyMediumEmphasized: FontFamily
    val bodySmallEmphasized: FontFamily
    val labelLargeEmphasized: FontFamily
    val labelMediumEmphasized: FontFamily
    val labelSmallEmphasized: FontFamily
}

// This is originally from SettingsLibSpa, its license should be preserved
private fun Context.getSettingsFontFamily() = object : SettingsFontFamily {
    // use default as brand and plain, as that was always the fallback anyway and this fixes a bug
    // as the old font config broke when you used a font weight other than Normal or Medium
    override val brand = FontFamily.Default
    override val plain = FontFamily.Default
    override val displayLargeEmphasized = fontFamily("variable-display-large-emphasized")
    override val displayMediumEmphasized = fontFamily("variable-display-medium-emphasized")
    override val displaySmallEmphasized = fontFamily("variable-display-small-emphasized")
    override val headlineLargeEmphasized = fontFamily("variable-headline-large-emphasized")
    override val headlineMediumEmphasized = fontFamily("variable-headline-medium-emphasized")
    override val headlineSmallEmphasized = fontFamily("variable-headline-small-emphasized")
    override val titleLargeEmphasized = fontFamily("variable-title-large-emphasized")
    override val titleMediumEmphasized = fontFamily("variable-title-medium-emphasized")
    override val titleSmallEmphasized = fontFamily("variable-title-small-emphasized")
    override val bodyLargeEmphasized = fontFamily("variable-body-large-emphasized")
    override val bodyMediumEmphasized = fontFamily("variable-body-medium-emphasized")
    override val bodySmallEmphasized = fontFamily("variable-body-small-emphasized")
    override val labelLargeEmphasized = fontFamily("variable-label-large-emphasized")
    override val labelMediumEmphasized = fontFamily("variable-label-medium-emphasized")
    override val labelSmallEmphasized = fontFamily("variable-label-small-emphasized")

    private fun fontFamily(name: String): FontFamily =
        FontFamily(Font(DeviceFontFamilyName(name)))
}

// This is originally from SettingsLibSpa, its license should be preserved
@Composable
internal fun rememberSettingsFontFamily(): SettingsFontFamily {
    return rememberContext(Context::getSettingsFontFamily)
}

// This is originally from SettingsLibSpa, its license should be preserved
@Composable
fun <T> rememberContext(constructor: (Context) -> T): T {
    val context = LocalContext.current
    return remember(context) { constructor(context) }
}