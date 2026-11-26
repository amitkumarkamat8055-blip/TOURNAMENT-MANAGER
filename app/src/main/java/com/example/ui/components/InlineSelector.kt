package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

/**
 * In-layout dropdown trigger field that avoids spawning an Android PopupWindow,
 * preventing BLASTBufferQueue pending-transaction errors inside dialogs.
 */
@Composable
fun InlineSelectField(
  value: String,
  label: String,
  expanded: Boolean,
  onToggle: () -> Unit,
  modifier: Modifier = Modifier,
  placeholder: String? = null,
  fieldTestTag: String? = null
) {
  val keyboardController = LocalSoftwareKeyboardController.current
  val focusManager = LocalFocusManager.current

  Box(modifier = modifier) {
    OutlinedTextField(
      value = value,
      onValueChange = {},
      readOnly = true,
      singleLine = true,
      label = { Text(label) },
      placeholder = placeholder?.let { { Text(it) } },
      trailingIcon = {
        Icon(
          imageVector = if (expanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
          contentDescription = if (expanded) "Collapse $label" else "Expand $label"
        )
      },
      modifier = Modifier.fillMaxWidth()
    )
    Box(
      modifier = Modifier
        .matchParentSize()
        .clip(RoundedCornerShape(4.dp))
        .then(if (fieldTestTag != null) Modifier.testTag(fieldTestTag) else Modifier)
        .semantics { role = Role.DropdownList }
        .clickable {
          keyboardController?.hide()
          focusManager.clearFocus()
          onToggle()
        }
    )
  }
}

@Composable
fun InlineOptionListPanel(
  expanded: Boolean,
  options: List<String>,
  selectedOption: String,
  onSelect: (String) -> Unit,
  modifier: Modifier = Modifier,
  optionTestTagPrefix: String? = null,
  leadingIconForOption: ((String) -> ImageVector)? = null
) {
  AnimatedVisibility(
    visible = expanded,
    enter = expandVertically() + fadeIn(),
    exit = shrinkVertically() + fadeOut(),
    modifier = modifier
  ) {
    Surface(
      shape = RoundedCornerShape(12.dp),
      color = MaterialTheme.colorScheme.surfaceContainerHigh,
      tonalElevation = 2.dp,
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
      modifier = Modifier
        .fillMaxWidth()
        .padding(top = 6.dp)
    ) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .heightIn(max = 220.dp)
          .verticalScroll(rememberScrollState())
      ) {
        options.forEachIndexed { index, option ->
          val isSelected = selectedOption.equals(option, ignoreCase = true)
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .then(
                if (optionTestTagPrefix != null) {
                  Modifier.testTag("${optionTestTagPrefix}${option.lowercase()}")
                } else {
                  Modifier
                }
              )
              .clickable { onSelect(option) }
              .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
          ) {
            if (leadingIconForOption != null) {
              Icon(
                imageVector = leadingIconForOption(option),
                contentDescription = null,
                tint = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp)
              )
              Spacer(modifier = Modifier.width(10.dp))
            }
            Text(
              text = option,
              style = MaterialTheme.typography.bodyMedium.copy(
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
              ),
              color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
              modifier = Modifier.weight(1f)
            )
            if (isSelected) {
              Icon(
                imageVector = Icons.Default.Check,
                contentDescription = "Selected",
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp)
              )
            }
          }
          if (index < options.lastIndex) {
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
          }
        }
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun InlineChipSelectorPanel(
  expanded: Boolean,
  title: String,
  options: List<String>,
  selectedOption: String,
  onSelect: (String) -> Unit,
  modifier: Modifier = Modifier
) {
  AnimatedVisibility(
    visible = expanded,
    enter = expandVertically() + fadeIn(),
    exit = shrinkVertically() + fadeOut(),
    modifier = modifier
  ) {
    Surface(
      shape = RoundedCornerShape(12.dp),
      color = MaterialTheme.colorScheme.surfaceContainerHigh,
      tonalElevation = 2.dp,
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
      modifier = Modifier
        .fillMaxWidth()
        .padding(top = 4.dp)
    ) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        Text(
          text = title,
          style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
          color = MaterialTheme.colorScheme.primary
        )
        FlowRow(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          options.forEach { option ->
            val isSelected = selectedOption.equals(option, ignoreCase = true)
            Surface(
              shape = RoundedCornerShape(8.dp),
              color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
              border = BorderStroke(
                1.dp,
                if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
              ),
              modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .clickable { onSelect(option) }
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
              ) {
                if (isSelected) {
                  Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(14.dp)
                  )
                }
                Text(
                  text = option,
                  style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                  ),
                  color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                )
              }
            }
          }
        }
      }
    }
  }
}

@Composable
fun InlineDropdownSelector(
  value: String,
  label: String,
  expanded: Boolean,
  onExpandedChange: (Boolean) -> Unit,
  options: List<String>,
  onSelect: (String) -> Unit,
  modifier: Modifier = Modifier,
  placeholder: String? = null,
  fieldTestTag: String? = null,
  optionTestTagPrefix: String? = null,
  leadingIconForOption: ((String) -> ImageVector)? = null
) {
  Column(modifier = modifier.fillMaxWidth()) {
    InlineSelectField(
      value = value,
      label = label,
      expanded = expanded,
      onToggle = { onExpandedChange(!expanded) },
      placeholder = placeholder,
      fieldTestTag = fieldTestTag,
      modifier = Modifier.fillMaxWidth()
    )
    InlineOptionListPanel(
      expanded = expanded,
      options = options,
      selectedOption = value,
      onSelect = {
        onSelect(it)
        onExpandedChange(false)
      },
      optionTestTagPrefix = optionTestTagPrefix,
      leadingIconForOption = leadingIconForOption
    )
  }
}
