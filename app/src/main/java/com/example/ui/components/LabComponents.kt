package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.example.R
import com.example.domain.IssueSeverity
import com.example.domain.ValidationIssue
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.SubtleGold
import kotlin.math.cos
import kotlin.math.sin

/**
 * Full-bleed AI-generated subtle textile wallpaper with a soft readability veil
 * so foreground cards and text remain effortlessly legible in both Light and Dark themes.
 */
@Composable
fun DyeProWallpaperBackground(
    isDarkTheme: Boolean,
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier.fillMaxSize()) {
        Image(
            painter = painterResource(id = R.drawable.img_textile_wallpaper_1797603708339),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    if (isDarkTheme) Color(0xFF0F1715).copy(alpha = 0.86f)
                    else Color(0xFFF7FAF8).copy(alpha = 0.45f)
                )
        )
    }
}

/**
 * Reusable long-press drag-and-drop reorderable column for Dye and Auxiliary Chemical rows.
 * Supports dragging any item smoothly to the top, middle, or bottom while preserving normal
 * scrolling and input field interaction when not long-pressing.
 */
@Composable
fun <T> ReorderableItemList(
    items: List<T>,
    keySelector: (T) -> Any,
    onMove: (fromIndex: Int, toIndex: Int) -> Unit,
    modifier: Modifier = Modifier,
    spacing: Dp = 12.dp,
    itemContent: @Composable (index: Int, item: T, isDragging: Boolean, dragModifier: Modifier) -> Unit,
) {
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val spacingPx = with(density) { spacing.toPx() }

    val currentItems by rememberUpdatedState(items)
    val currentOnMove by rememberUpdatedState(onMove)

    var draggingKey by remember { mutableStateOf<Any?>(null) }
    var dragOffsetY by remember { mutableFloatStateOf(0f) }
    val itemHeights = remember { mutableStateMapOf<Any, Int>() }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(spacing),
    ) {
        items.forEachIndexed { index, item ->
            val itemKey = keySelector(item)
            key(itemKey) {
                val isDragging = draggingKey == itemKey

                val dragGestureModifier = Modifier.pointerInput(itemKey) {
                    detectDragGesturesAfterLongPress(
                        onDragStart = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            draggingKey = itemKey
                            dragOffsetY = 0f
                        },
                        onDragEnd = {
                            draggingKey = null
                            dragOffsetY = 0f
                        },
                        onDragCancel = {
                            draggingKey = null
                            dragOffsetY = 0f
                        },
                        onDrag = { change, dragAmount ->
                            change.consume()
                            dragOffsetY += dragAmount.y

                            val list = currentItems
                            var curIdx = list.indexOfFirst { keySelector(it) == itemKey }
                            if (curIdx == -1) return@detectDragGesturesAfterLongPress

                            // Move down when dragged past neighbor midpoint
                            while (curIdx < list.lastIndex && dragOffsetY > 0f) {
                                val nextKey = keySelector(list[curIdx + 1])
                                val nextSpan = (itemHeights[nextKey]?.toFloat() ?: 160f) + spacingPx
                                if (dragOffsetY > nextSpan * 0.45f) {
                                    currentOnMove(curIdx, curIdx + 1)
                                    dragOffsetY -= nextSpan
                                    curIdx += 1
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                } else {
                                    break
                                }
                            }

                            // Move up when dragged past previous neighbor midpoint
                            while (curIdx > 0 && dragOffsetY < 0f) {
                                val prevKey = keySelector(list[curIdx - 1])
                                val prevSpan = (itemHeights[prevKey]?.toFloat() ?: 160f) + spacingPx
                                if (dragOffsetY < -prevSpan * 0.45f) {
                                    currentOnMove(curIdx, curIdx - 1)
                                    dragOffsetY += prevSpan
                                    curIdx -= 1
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                } else {
                                    break
                                }
                            }
                        }
                    )
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .zIndex(if (isDragging) 12f else 0f)
                        .onSizeChanged { size ->
                            if (size.height > 0) itemHeights[itemKey] = size.height
                        }
                        .graphicsLayer {
                            translationY = if (isDragging) dragOffsetY else 0f
                            scaleX = if (isDragging) 1.02f else 1f
                            scaleY = if (isDragging) 1.02f else 1f
                            shadowElevation = if (isDragging) 16f else 0f
                        }
                        .then(dragGestureModifier)
                ) {
                    itemContent(index, item, isDragging, dragGestureModifier)
                }
            }
        }
    }
}

/**
 * Subtle modern Islamic eight-pointed star geometric lattice rendered via Canvas.
 */
@Composable
fun IslamicGeometricOverlay(
    modifier: Modifier = Modifier,
    lineColor: Color = SubtleGold.copy(alpha = 0.12f),
) {
    Canvas(modifier = modifier) {
        val step = 64.dp.toPx()
        if (step <= 0f) return@Canvas
        val cols = (size.width / step).toInt() + 2
        val rows = (size.height / step).toInt() + 2
        val radius = step * 0.38f

        for (r in 0..rows) {
            for (c in 0..cols) {
                val cx = c * step
                val cy = r * step
                val sq1 = Path()
                val sq2 = Path()
                for (i in 0 until 4) {
                    val a1 = Math.toRadians(i * 90.0)
                    val a2 = Math.toRadians(i * 90.0 + 45.0)
                    val x1 = cx + (radius * cos(a1)).toFloat()
                    val y1 = cy + (radius * sin(a1)).toFloat()
                    val x2 = cx + (radius * cos(a2)).toFloat()
                    val y2 = cy + (radius * sin(a2)).toFloat()
                    if (i == 0) {
                        sq1.moveTo(x1, y1)
                        sq2.moveTo(x2, y2)
                    } else {
                        sq1.lineTo(x1, y1)
                        sq2.lineTo(x2, y2)
                    }
                }
                sq1.close()
                sq2.close()
                drawPath(sq1, color = lineColor, style = Stroke(width = 1.dp.toPx()))
                drawPath(sq2, color = lineColor, style = Stroke(width = 1.dp.toPx()))
                drawCircle(
                    color = lineColor.copy(alpha = lineColor.alpha * 0.6f),
                    radius = 2.dp.toPx(),
                    center = Offset(cx, cy)
                )
            }
        }
    }
}

@Composable
fun LabSectionCard(
    title: String,
    subtitle: String? = null,
    badgeText: String? = null,
    onFormulaInfoClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        if (!badgeText.isNullOrBlank()) {
                            Spacer(modifier = Modifier.width(8.dp))
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = MaterialTheme.colorScheme.primaryContainer,
                            ) {
                                Text(
                                    text = badgeText,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                )
                            }
                        }
                    }
                    if (!subtitle.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                if (onFormulaInfoClick != null) {
                    IconButton(
                        onClick = onFormulaInfoClick,
                        modifier = Modifier.testTag("formula_info_${title.lowercase().replace(" ", "_")}")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Info,
                            contentDescription = "Show calculation formula for $title",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
            content()
        }
    }
}

@Composable
fun FormulaInfoDialog(
    title: String,
    formula: String,
    variables: List<Pair<String, String>>,
    example: String,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = MaterialTheme.shapes.large,
        title = {
            Text(text = title, style = MaterialTheme.typography.titleLarge)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = formula,
                        fontFamily = JetBrainsMonoFamily,
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(14.dp)
                    )
                }
                Text(
                    text = "Variables & Units",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary
                )
                variables.forEach { (symbol, desc) ->
                    Row(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = "• $symbol: ",
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = desc,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Text(
                    text = "Example",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = example,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Close")
            }
        }
    )
}

@Composable
fun AutocompleteInputField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    suggestions: List<String>,
    modifier: Modifier = Modifier,
    placeholder: String = "",
    testTagName: String = "",
) {
    var expanded by remember { mutableStateOf(false) }
    val filtered = remember(value, suggestions) {
        val q = value.trim()
        if (q.isEmpty()) suggestions.take(8)
        else suggestions.filter { it.contains(q, ignoreCase = true) && !it.equals(q, ignoreCase = true) }.take(8)
    }

    Box(modifier = modifier) {
        OutlinedTextField(
            value = value,
            onValueChange = {
                onValueChange(it)
                expanded = it.isNotBlank()
            },
            label = { Text(label) },
            placeholder = if (placeholder.isNotBlank()) {
                { Text(placeholder) }
            } else null,
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .then(if (testTagName.isNotBlank()) Modifier.testTag(testTagName) else Modifier),
        )
        DropdownMenu(
            expanded = expanded && filtered.isNotEmpty(),
            onDismissRequest = { expanded = false },
        ) {
            filtered.forEach { item ->
                DropdownMenuItem(
                    text = { Text(item, style = MaterialTheme.typography.bodyMedium) },
                    onClick = {
                        onValueChange(item)
                        expanded = false
                    }
                )
            }
        }
    }
}

@Composable
fun DecimalNumberField(
    value: Double,
    onValueChange: (Double) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    suffix: String? = null,
    allowNegative: Boolean = false,
    isError: Boolean = false,
    testTagName: String = "",
) {
    var text by remember {
        mutableStateOf(
            if (value == 0.0) ""
            else if (value % 1.0 == 0.0) value.toInt().toString()
            else value.toString()
        )
    }

    LaunchedEffect(value) {
        val parsed = text.toDoubleOrNull()
        if (parsed == null || kotlin.math.abs(parsed - value) > 0.0001) {
            text = if (value == 0.0) "0"
            else if (value % 1.0 == 0.0) value.toInt().toString()
            else String.format(java.util.Locale.US, "%.3f", value).trimEnd('0').trimEnd('.')
        }
    }

    OutlinedTextField(
        value = text,
        onValueChange = { input ->
            val cleaned = input.filter { ch ->
                ch.isDigit() || ch == '.' || (allowNegative && ch == '-')
            }
            text = cleaned
            val parsed = cleaned.toDoubleOrNull()
            if (parsed != null) {
                if (allowNegative || parsed >= 0.0) {
                    onValueChange(parsed)
                }
            } else if (cleaned.isEmpty()) {
                onValueChange(0.0)
            }
        },
        label = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        suffix = suffix?.let { { Text(it, style = MaterialTheme.typography.labelSmall) } },
        singleLine = true,
        isError = isError,
        shape = RoundedCornerShape(14.dp),
        textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = JetBrainsMonoFamily),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        modifier = modifier.then(if (testTagName.isNotBlank()) Modifier.testTag(testTagName) else Modifier),
    )
}

@Composable
fun WorkflowStepperBar(
    currentStep: Int,
    onStepSelected: (Int) -> Unit,
    saveStatus: String?,
    modifier: Modifier = Modifier,
) {
    val steps = listOf(
        "1. Fiber",
        "2. Shade",
        "3. Dyes",
        "4. Recipe",
        "5. After-Tx",
        "6. Report"
    )
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.92f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            steps.forEachIndexed { idx, label ->
                val isSelected = idx == currentStep
                val isCompleted = idx < currentStep
                val containerColor = when {
                    isSelected -> MaterialTheme.colorScheme.primary
                    isCompleted -> MaterialTheme.colorScheme.primaryContainer
                    else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
                }
                val contentColor = when {
                    isSelected -> MaterialTheme.colorScheme.onPrimary
                    isCompleted -> MaterialTheme.colorScheme.onPrimaryContainer
                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                }
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = containerColor,
                    modifier = Modifier
                        .clip(RoundedCornerShape(24.dp))
                        .clickable { onStepSelected(idx) }
                        .testTag("workflow_step_$idx")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        if (isCompleted) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = null,
                                tint = contentColor,
                                modifier = Modifier.size(14.dp),
                            )
                        }
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelLarge,
                            color = contentColor,
                        )
                    }
                }
            }
            if (!saveStatus.isNullOrBlank()) {
                Spacer(modifier = Modifier.width(4.dp))
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.secondaryContainer,
                ) {
                    Text(
                        text = saveStatus,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    )
                }
            }
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
    }
}

@Composable
fun ValidationIssuesCard(
    issues: List<ValidationIssue>,
    modifier: Modifier = Modifier,
) {
    AnimatedVisibility(visible = issues.isNotEmpty(), modifier = modifier) {
        val hasError = issues.any { it.severity == IssueSeverity.ERROR }
        val bg = if (hasError) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.tertiaryContainer
        val fg = if (hasError) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onTertiaryContainer

        Surface(
            shape = MaterialTheme.shapes.medium,
            color = bg,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                issues.forEach { issue ->
                    Row(
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = if (issue.severity == IssueSeverity.ERROR) Icons.Default.ErrorOutline else Icons.Default.WarningAmber,
                            contentDescription = issue.severity.name,
                            tint = fg,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = issue.message,
                            style = MaterialTheme.typography.bodySmall,
                            color = fg,
                        )
                    }
                }
            }
        }
    }
}

fun parseHexColorOrDefault(hex: String, fallback: Color = Color(0xFF2B7A66)): Color {
    return try {
        val normalized = hex.trim().let { if (it.startsWith("#")) it else "#$it" }
        Color(android.graphics.Color.parseColor(normalized))
    } catch (_: Exception) {
        fallback
    }
}
