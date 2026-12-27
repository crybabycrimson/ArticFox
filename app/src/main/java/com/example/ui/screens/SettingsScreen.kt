package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.BuildConfig
import com.example.R
import com.example.model.AppearanceMode
import com.example.model.BrowserSettings
import com.example.model.SearchEngine
import com.example.ui.theme.BouncyIconButton
import com.example.ui.theme.LocalReduceMotion
import com.example.ui.theme.PandaFoxMotion
import com.example.ui.theme.bouncyPress

/**
 * Clean, minimal native Android Settings screen styled with the Arctic Fox palette
 * and unified spring/fade motion for rows, toggles, and popups.
 */
@Composable
fun SettingsScreen(
  settings: BrowserSettings,
  bookmarkCount: Int,
  onNavigateBack: () -> Unit,
  onSelectAppearanceMode: (AppearanceMode) -> Unit,
  onSetShowBookmarkButton: (Boolean) -> Unit,
  onSetShowHomeButton: (Boolean) -> Unit,
  onSetShowBookmarksInMenu: (Boolean) -> Unit,
  onSetShowHistoryInMenu: (Boolean) -> Unit,
  onSetShowDownloadsInMenu: (Boolean) -> Unit,
  onManageBookmarks: () -> Unit,
  onSelectSearchEngine: (SearchEngine) -> Unit,
  modifier: Modifier = Modifier,
) {
  var showSearchEngineDialog by remember { mutableStateOf(false) }
  var showLicensesDialog by remember { mutableStateOf(false) }

  BackHandler(enabled = showSearchEngineDialog || showLicensesDialog) {
    showSearchEngineDialog = false
    showLicensesDialog = false
  }

  Box(modifier = modifier.fillMaxSize()) {
    Scaffold(
      modifier = Modifier
        .fillMaxSize()
        .background(MaterialTheme.colorScheme.background)
        .testTag("settings_screen"),
      containerColor = MaterialTheme.colorScheme.background,
      contentWindowInsets = WindowInsets(0, 0, 0, 0),
      topBar = {
        Surface(
          color = MaterialTheme.colorScheme.surface,
          tonalElevation = 0.dp,
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(modifier = Modifier.statusBarsPadding()) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .padding(horizontal = 4.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              BouncyIconButton(
                onClick = onNavigateBack,
                modifier = Modifier.testTag("settings_back_button"),
              ) {
                Icon(
                  imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                  contentDescription = stringResource(R.string.action_back),
                  tint = MaterialTheme.colorScheme.onSurface,
                  modifier = Modifier.size(22.dp),
                )
              }
              Spacer(modifier = Modifier.width(8.dp))
              Text(
                text = stringResource(R.string.action_settings),
                style = MaterialTheme.typography.titleMedium.copy(
                  fontSize = 19.sp,
                  fontWeight = FontWeight.Medium,
                ),
                color = MaterialTheme.colorScheme.onSurface,
              )
            }
            HorizontalDivider(
              thickness = 0.5.dp,
              color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f),
            )
          }
        }
      },
    ) { innerPadding ->
      LazyColumn(
        modifier = Modifier
          .fillMaxSize()
          .padding(innerPadding)
          .navigationBarsPadding(),
      ) {
        // 1. Appearance
        item {
          SettingsSectionHeader(title = stringResource(R.string.settings_appearance))
          AppearanceMode.entries.forEach { mode ->
            SettingsRadioRow(
              title = stringResource(mode.labelRes),
              description = stringResource(mode.descRes),
              selected = settings.appearanceMode == mode,
              onClick = { onSelectAppearanceMode(mode) },
              testTag = "appearance_${mode.name.lowercase()}_option",
            )
          }
          SectionDivider()
        }

        // 2. Toolbar
        item {
          SettingsSectionHeader(title = stringResource(R.string.settings_toolbar))
          SettingsSwitchRow(
            title = stringResource(R.string.settings_show_bookmark_button),
            description = stringResource(R.string.settings_show_bookmark_button_desc),
            checked = settings.showBookmarkButton,
            onCheckedChange = onSetShowBookmarkButton,
            testTag = "settings_show_bookmark_button_switch",
          )
          SettingsSwitchRow(
            title = stringResource(R.string.settings_show_home_button),
            description = stringResource(R.string.settings_show_home_button_desc),
            checked = settings.showHomeButton,
            onCheckedChange = onSetShowHomeButton,
            testTag = "settings_show_home_button_switch",
          )
          SectionDivider()
        }

        // 3. Overflow menu
        item {
          SettingsSectionHeader(title = stringResource(R.string.settings_overflow_menu))
          SettingsSwitchRow(
            title = stringResource(R.string.settings_show_bookmarks_in_menu),
            description = stringResource(R.string.settings_show_bookmarks_in_menu_desc),
            checked = settings.showBookmarksInMenu,
            onCheckedChange = onSetShowBookmarksInMenu,
            testTag = "settings_show_bookmarks_in_menu_switch",
          )
          SettingsSwitchRow(
            title = stringResource(R.string.settings_show_history_in_menu),
            description = stringResource(R.string.settings_show_history_in_menu_desc),
            checked = settings.showHistoryInMenu,
            onCheckedChange = onSetShowHistoryInMenu,
            testTag = "settings_show_history_in_menu_switch",
          )
          SettingsSwitchRow(
            title = stringResource(R.string.settings_show_downloads_in_menu),
            description = stringResource(R.string.settings_show_downloads_in_menu_desc),
            checked = settings.showDownloadsInMenu,
            onCheckedChange = onSetShowDownloadsInMenu,
            testTag = "settings_show_downloads_in_menu_switch",
          )
          SettingsActionRow(
            title = stringResource(R.string.settings_manage_bookmarks),
            description = if (bookmarkCount == 0) {
              stringResource(R.string.settings_manage_bookmarks_empty)
            } else {
              stringResource(R.string.settings_manage_bookmarks_count, bookmarkCount)
            },
            showChevron = true,
            onClick = onManageBookmarks,
            testTag = "settings_manage_bookmarks_row",
          )
          SectionDivider()
        }

        // 4. Search
        item {
          SettingsSectionHeader(title = stringResource(R.string.settings_search))
          SettingsActionRow(
            title = stringResource(R.string.settings_default_search_engine),
            description = settings.searchEngine.label,
            showChevron = false,
            onClick = { showSearchEngineDialog = true },
            testTag = "settings_search_engine_row",
          )
          SectionDivider()
        }

        // 5. About
        item {
          SettingsSectionHeader(title = stringResource(R.string.settings_about))
          SettingsInfoRow(
            title = stringResource(R.string.settings_app_version),
            description = "${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
          )
          SettingsInfoRow(
            title = stringResource(R.string.settings_geckoview_version),
            description = BuildConfig.GECKOVIEW_VERSION,
          )
          SettingsActionRow(
            title = stringResource(R.string.settings_licenses),
            description = stringResource(R.string.settings_licenses_desc),
            showChevron = true,
            onClick = { showLicensesDialog = true },
            testTag = "settings_licenses_row",
          )
          Spacer(modifier = Modifier.height(24.dp))
        }
      }
    }

    AnimatedArcticDialog(
      visible = showSearchEngineDialog,
      title = stringResource(R.string.settings_default_search_engine),
      onDismiss = { showSearchEngineDialog = false },
    ) {
      Column {
        SearchEngine.entries.forEach { engine ->
          val interactionSource = remember { MutableInteractionSource() }
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .height(48.dp)
              .bouncyPress(interactionSource = interactionSource, pressedScale = 0.97f)
              .clickable(
                interactionSource = interactionSource,
                indication = ripple(),
                onClick = {
                  onSelectSearchEngine(engine)
                  showSearchEngineDialog = false
                },
              ),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            RadioButton(
              selected = settings.searchEngine == engine,
              onClick = {
                onSelectSearchEngine(engine)
                showSearchEngineDialog = false
              },
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
              text = engine.label,
              style = MaterialTheme.typography.bodyLarge,
              color = MaterialTheme.colorScheme.onSurface,
            )
          }
        }
      }
    }

    AnimatedArcticDialog(
      visible = showLicensesDialog,
      title = stringResource(R.string.settings_licenses),
      onDismiss = { showLicensesDialog = false },
    ) {
      val licenses = listOf(
        "Mozilla GeckoView" to "Mozilla Public License 2.0",
        "AndroidX / Jetpack Compose" to "Apache License 2.0",
        "Kotlin & Coroutines" to "Apache License 2.0",
        "jni-rs (Rust JNI crate)" to "Apache License 2.0 / MIT",
      )
      Column {
        licenses.forEachIndexed { index, (name, license) ->
          Column(modifier = Modifier.padding(vertical = 6.dp)) {
            Text(
              text = name,
              style = MaterialTheme.typography.bodyLarge,
              color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
              text = license,
              style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.sp),
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          if (index < licenses.lastIndex) {
            HorizontalDivider(
              thickness = 0.5.dp,
              color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f),
            )
          }
        }
      }
    }
  }
}

@Composable
private fun SettingsSectionHeader(title: String) {
  Text(
    text = title,
    style = MaterialTheme.typography.labelMedium.copy(
      fontSize = 13.sp,
      fontWeight = FontWeight.SemiBold,
      letterSpacing = 0.2.sp,
    ),
    color = MaterialTheme.colorScheme.primary,
    modifier = Modifier
      .fillMaxWidth()
      .padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 6.dp),
  )
}

@Composable
private fun SectionDivider() {
  HorizontalDivider(
    modifier = Modifier.padding(top = 8.dp),
    thickness = 0.5.dp,
    color = MaterialTheme.colorScheme.outline.copy(alpha = 0.55f),
  )
}

@Composable
private fun SettingsRadioRow(
  title: String,
  description: String,
  selected: Boolean,
  onClick: () -> Unit,
  testTag: String,
) {
  val reduceMotion = LocalReduceMotion.current
  val interactionSource = remember { MutableInteractionSource() }
  val titleColor by animateColorAsState(
    targetValue = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onBackground,
    animationSpec = PandaFoxMotion.microTween(reduceMotion),
    label = "radio_title_color",
  )

  Row(
    modifier = Modifier
      .fillMaxWidth()
      .bouncyPress(interactionSource = interactionSource, pressedScale = 0.985f)
      .clickable(
        interactionSource = interactionSource,
        indication = ripple(),
        onClick = onClick,
      )
      .padding(start = 12.dp, end = 20.dp, top = 10.dp, bottom = 10.dp)
      .testTag(testTag),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    RadioButton(selected = selected, onClick = onClick)
    Spacer(modifier = Modifier.width(8.dp))
    Column(modifier = Modifier.weight(1f)) {
      Text(
        text = title,
        style = MaterialTheme.typography.bodyLarge,
        color = titleColor,
      )
      Text(
        text = description,
        style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.sp),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }
}

@Composable
private fun SettingsSwitchRow(
  title: String,
  description: String,
  checked: Boolean,
  onCheckedChange: (Boolean) -> Unit,
  testTag: String,
) {
  val interactionSource = remember { MutableInteractionSource() }

  Row(
    modifier = Modifier
      .fillMaxWidth()
      .bouncyPress(interactionSource = interactionSource, pressedScale = 0.985f)
      .clickable(
        interactionSource = interactionSource,
        indication = ripple(),
        onClick = { onCheckedChange(!checked) },
      )
      .padding(horizontal = 20.dp, vertical = 12.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Column(modifier = Modifier.weight(1f)) {
      Text(
        text = title,
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.onBackground,
      )
      Spacer(modifier = Modifier.height(2.dp))
      Text(
        text = description,
        style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.sp),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
    Spacer(modifier = Modifier.width(16.dp))
    Switch(
      checked = checked,
      onCheckedChange = onCheckedChange,
      modifier = Modifier.testTag(testTag),
    )
  }
}

@Composable
private fun SettingsActionRow(
  title: String,
  description: String,
  showChevron: Boolean,
  onClick: () -> Unit,
  testTag: String,
) {
  val interactionSource = remember { MutableInteractionSource() }

  Row(
    modifier = Modifier
      .fillMaxWidth()
      .bouncyPress(interactionSource = interactionSource, pressedScale = 0.985f)
      .clickable(
        interactionSource = interactionSource,
        indication = ripple(),
        onClick = onClick,
      )
      .padding(horizontal = 20.dp, vertical = 14.dp)
      .testTag(testTag),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Column(modifier = Modifier.weight(1f)) {
      Text(
        text = title,
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.onBackground,
      )
      Spacer(modifier = Modifier.height(2.dp))
      Text(
        text = description,
        style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.sp),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
    if (showChevron) {
      Icon(
        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
        modifier = Modifier.size(20.dp),
      )
    }
  }
}

@Composable
private fun SettingsInfoRow(
  title: String,
  description: String,
) {
  Column(
    modifier = Modifier
      .fillMaxWidth()
      .padding(horizontal = 20.dp, vertical = 14.dp),
  ) {
    Text(
      text = title,
      style = MaterialTheme.typography.bodyLarge,
      color = MaterialTheme.colorScheme.onBackground,
    )
    Spacer(modifier = Modifier.height(2.dp))
    Text(
      text = description,
      style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.sp),
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
  }
}

/**
 * Lightweight Arctic Fox popup dialog with smooth backdrop fade and
 * gentle spring scale-and-fade entrance/exit that honors Reduce Motion.
 */
@Composable
private fun AnimatedArcticDialog(
  visible: Boolean,
  title: String,
  onDismiss: () -> Unit,
  content: @Composable () -> Unit,
) {
  val reduceMotion = LocalReduceMotion.current
  val dialogShape = RoundedCornerShape(22.dp)

  Box(modifier = Modifier.fillMaxSize()) {
    AnimatedVisibility(
      visible = visible,
      enter = fadeIn(PandaFoxMotion.microTween(reduceMotion)),
      exit = fadeOut(PandaFoxMotion.microTween(reduceMotion, durationMs = 130)),
    ) {
      Box(
        modifier = Modifier
          .fillMaxSize()
          .background(Color(0xFF0E1822).copy(alpha = 0.44f))
          .clickable(
            indication = null,
            interactionSource = remember { MutableInteractionSource() },
            onClick = onDismiss,
          ),
      )
    }

    AnimatedVisibility(
      visible = visible,
      enter = fadeIn(PandaFoxMotion.microTween(reduceMotion, durationMs = 160)) + scaleIn(
        initialScale = 0.90f,
        animationSpec = PandaFoxMotion.bouncyFloatSpring(reduceMotion),
      ),
      exit = fadeOut(PandaFoxMotion.microTween(reduceMotion, durationMs = 120)) + scaleOut(
        targetScale = 0.93f,
        animationSpec = PandaFoxMotion.microTween(reduceMotion, durationMs = 120),
      ),
      modifier = Modifier
        .align(Alignment.Center)
        .padding(horizontal = 24.dp),
    ) {
      Surface(
        modifier = Modifier
          .fillMaxWidth()
          .widthIn(max = 360.dp)
          .shadow(elevation = 16.dp, shape = dialogShape, clip = false)
          .clickable(
            indication = null,
            interactionSource = remember { MutableInteractionSource() },
            onClick = {},
          ),
        shape = dialogShape,
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp,
      ) {
        Column(modifier = Modifier.padding(start = 24.dp, end = 24.dp, top = 22.dp, bottom = 14.dp)) {
          Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
          )
          Spacer(modifier = Modifier.height(14.dp))
          content()
          Spacer(modifier = Modifier.height(12.dp))
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
          ) {
            val closeInteraction = remember { MutableInteractionSource() }
            TextButton(
              onClick = onDismiss,
              interactionSource = closeInteraction,
              modifier = Modifier.bouncyPress(closeInteraction, pressedScale = 0.94f),
            ) {
              Text(stringResource(R.string.settings_close))
            }
          }
        }
      }
    }
  }
}
