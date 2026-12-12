package com.example.ui.screens

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.TextDecrease
import androidx.compose.material.icons.rounded.TextIncrease
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.AppLanguage
import com.example.domain.DuaCategory
import com.example.domain.DuaKalimaCatalog
import com.example.domain.DuaKalimaItem
import com.example.i18n.AppStrings
import com.example.ui.theme.UrduFontFamily
import java.util.Locale
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DuasKalimasScreen(
  language: AppLanguage,
  strings: AppStrings,
  initialCategoryId: String? = null,
  onBack: () -> Unit,
) {
  val isUrdu = language == AppLanguage.URDU
  val context = LocalContext.current
  val clipboard = LocalClipboardManager.current
  val snackbarHostState = remember { SnackbarHostState() }
  val scope = rememberCoroutineScope()

  var query by remember { mutableStateOf("") }
  var selectedCategory by remember(initialCategoryId) {
    mutableStateOf(DuaCategory.entries.firstOrNull { it.id == initialCategoryId })
  }
  var arabicFontSizeSp by remember { mutableFloatStateOf(24f) }

  val filteredItems = remember(query, selectedCategory) {
    val q = query.trim().lowercase(Locale.ENGLISH)
    DuaKalimaCatalog.items.filter { item ->
      val catMatch = selectedCategory == null || item.category == selectedCategory
      val queryMatch = q.isEmpty() ||
        item.titleEn.lowercase(Locale.ENGLISH).contains(q) ||
        item.titleUr.contains(q) ||
        item.translationEn.lowercase(Locale.ENGLISH).contains(q) ||
        item.translationUr.contains(q) ||
        item.arabicText.contains(q) ||
        item.transliteration.lowercase(Locale.ENGLISH).contains(q)
      catMatch && queryMatch
    }
  }

  Scaffold(
    containerColor = Color.Transparent,
    snackbarHost = { SnackbarHost(snackbarHostState) },
    topBar = {
      TopAppBar(
        colors = androidx.compose.material3.TopAppBarDefaults.topAppBarColors(
          containerColor = MaterialTheme.colorScheme.background.copy(alpha = 0.65f),
        ),
        title = {
          Text(
            text = strings.duasKalimasTitle,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        },
        navigationIcon = {
          IconButton(onClick = onBack, modifier = Modifier.testTag("duas_back_btn")) {
            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = strings.back)
          }
        },
        actions = {
          IconButton(
            onClick = { arabicFontSizeSp = (arabicFontSizeSp - 2f).coerceAtLeast(18f) },
            modifier = Modifier.testTag("duas_font_decrease_btn"),
          ) {
            Icon(Icons.Rounded.TextDecrease, contentDescription = strings.fontSizeLabel)
          }
          IconButton(
            onClick = { arabicFontSizeSp = (arabicFontSizeSp + 2f).coerceAtMost(34f) },
            modifier = Modifier.testTag("duas_font_increase_btn"),
          ) {
            Icon(Icons.Rounded.TextIncrease, contentDescription = strings.fontSizeLabel)
          }
        },
      )
    },
  ) { innerPadding ->
    Column(
      modifier = Modifier
        .fillMaxSize()
        .padding(innerPadding),
    ) {
      // Search Box
      OutlinedTextField(
        value = query,
        onValueChange = { query = it },
        placeholder = { Text(strings.duasSearchHint, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
        trailingIcon = {
          if (query.isNotEmpty()) {
            IconButton(onClick = { query = "" }) {
              Icon(Icons.Rounded.Close, contentDescription = strings.close)
            }
          }
        },
        singleLine = true,
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 16.dp, vertical = 6.dp)
          .testTag("duas_search_input"),
      )

      // Category Filter Strip
      LazyRow(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        item {
          FilterChip(
            selected = selectedCategory == null,
            onClick = { selectedCategory = null },
            label = { Text("${strings.duasAllCategory} (${DuaKalimaCatalog.items.size})") },
            modifier = Modifier.testTag("duas_cat_all"),
          )
        }
        items(DuaCategory.entries, key = { it.id }) { cat ->
          val count = DuaKalimaCatalog.items.count { it.category == cat }
          FilterChip(
            selected = selectedCategory == cat,
            onClick = { selectedCategory = if (selectedCategory == cat) null else cat },
            label = { Text("${if (isUrdu) cat.titleUr else cat.titleEn} ($count)") },
            modifier = Modifier.testTag("duas_cat_${cat.id}"),
          )
        }
      }

      // List of Kalimas, Namaz Recitations & Duas
      LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        items(filteredItems, key = { it.id }) { item ->
          DuaKalimaCard(
            item = item,
            isUrdu = isUrdu,
            arabicFontSizeSp = arabicFontSizeSp,
            strings = strings,
            onCopy = {
              val shareBody = buildShareText(item, isUrdu)
              clipboard.setText(AnnotatedString(shareBody))
              scope.launch {
                snackbarHostState.showSnackbar(strings.copiedToClipboard)
              }
            },
            onShare = {
              val shareBody = buildShareText(item, isUrdu)
              val sendIntent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, shareBody)
              }
              context.startActivity(Intent.createChooser(sendIntent, strings.shareText))
            },
          )
        }
        item { Spacer(Modifier.height(16.dp)) }
      }
    }
  }
}

@Composable
private fun DuaKalimaCard(
  item: DuaKalimaItem,
  isUrdu: Boolean,
  arabicFontSizeSp: Float,
  strings: AppStrings,
  onCopy: () -> Unit,
  onShare: () -> Unit,
) {
  Surface(
    shape = MaterialTheme.shapes.large,
    color = MaterialTheme.colorScheme.surface,
    tonalElevation = 2.dp,
    modifier = Modifier
      .fillMaxWidth()
      .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.large)
      .testTag("dua_card_${item.id}"),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = if (isUrdu) item.titleUr else item.titleEn,
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
          color = MaterialTheme.colorScheme.primary,
          modifier = Modifier.weight(1f),
        )
        Spacer(Modifier.width(8.dp))
        Surface(
          shape = RoundedCornerShape(50),
          color = MaterialTheme.colorScheme.secondaryContainer,
        ) {
          Text(
            text = if (isUrdu) item.category.titleUr else item.category.titleEn,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSecondaryContainer,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
          )
        }
      }

      // Arabic Text Box (Always RTL for Arabic script)
      CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f))
            .padding(horizontal = 14.dp, vertical = 14.dp),
        ) {
          Text(
            text = item.arabicText,
            fontFamily = UrduFontFamily,
            fontSize = arabicFontSizeSp.sp,
            lineHeight = (arabicFontSizeSp * 1.65f).sp,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Start,
            modifier = Modifier.fillMaxWidth(),
          )
        }
      }

      if (!isUrdu) {
        Text(
          text = item.transliteration,
          style = MaterialTheme.typography.bodySmall,
          fontStyle = FontStyle.Italic,
          color = MaterialTheme.colorScheme.secondary,
        )
      }

      Text(
        text = if (isUrdu) item.translationUr else item.translationEn,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurface,
      )

      // Show secondary translation nicely so bilingual users always see Urdu too
      if (!isUrdu) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
          Text(
            text = item.translationUr,
            fontFamily = UrduFontFamily,
            fontSize = 14.sp,
            lineHeight = 22.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.fillMaxWidth(),
          )
        }
      }

      HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Text(
          text = item.reference,
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.weight(1f),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
          TextButton(onClick = onCopy, contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)) {
            Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text(strings.copyText, style = MaterialTheme.typography.labelMedium)
          }
          TextButton(onClick = onShare, contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)) {
            Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text(strings.shareText, style = MaterialTheme.typography.labelMedium)
          }
        }
      }
    }
  }
}

private fun buildShareText(item: DuaKalimaItem, isUrdu: Boolean): String {
  val title = if (isUrdu) item.titleUr else item.titleEn
  val translation = if (isUrdu) item.translationUr else item.translationEn
  return "$title\n\n${item.arabicText}\n\n$translation\n(${item.reference})"
}
