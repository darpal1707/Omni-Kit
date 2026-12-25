package com.omnikit.app.ui.tools

import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.omnikit.app.engines.SecurityEngine
import com.omnikit.app.engines.UsernameType
import com.omnikit.app.ui.components.TapPillGlideSegmentBar
import com.omnikit.app.util.FileExportHelper
import kotlin.math.roundToInt

private data class GeneratorHistoryEntry(
    val kind: String,
    val value: String
)

@Composable
fun PasswordGeneratorWorkspace(
    initialTabOverride: Int = 0
) {
    val context = LocalContext.current
    var selectedTab by remember { mutableIntStateOf(initialTabOverride.coerceIn(0, 2)) }
    var showTipBanner by remember { mutableStateOf(true) }

    // Password options (matching screenshot 1 defaults)
    var pwLengthText by remember { mutableStateOf("18") }
    var pwLength by remember { mutableIntStateOf(18) }
    var useUpper by remember { mutableStateOf(true) }
    var useLower by remember { mutableStateOf(true) }
    var useDigits by remember { mutableStateOf(true) }
    var useSymbols by remember { mutableStateOf(true) }
    var minNumbersText by remember { mutableStateOf("2") }
    var minSpecialText by remember { mutableStateOf("3") }
    var avoidAmbiguous by remember { mutableStateOf(false) }

    // Passphrase options (matching screenshot 2 defaults)
    var wordCountText by remember { mutableStateOf("6") }
    var wordCount by remember { mutableIntStateOf(6) }
    var wordSeparator by remember { mutableStateOf("-") }
    var passphraseCapitalize by remember { mutableStateOf(false) }
    var passphraseIncludeNumber by remember { mutableStateOf(false) }

    // Username options (matching screenshot 3 defaults)
    var usernameType by remember { mutableStateOf(UsernameType.RANDOM_WORD) }
    var usernameCapitalize by remember { mutableStateOf(false) }
    var usernameIncludeNumber by remember { mutableStateOf(false) }
    var usernameEmailOrDomain by remember { mutableStateOf("") }
    var usernameDropdownExpanded by remember { mutableStateOf(false) }

    // Generated outputs
    fun buildPassword(): String = SecurityEngine.generatePassword(
        length = pwLength,
        upper = useUpper,
        lower = useLower,
        digits = useDigits,
        symbols = useSymbols,
        minNumbers = minNumbersText.toIntOrNull()?.coerceIn(0, 9) ?: 0,
        minSpecial = minSpecialText.toIntOrNull()?.coerceIn(0, 9) ?: 0,
        excludeAmbiguous = avoidAmbiguous
    )

    fun buildPassphrase(): String = SecurityEngine.generatePassphrase(
        wordCount = wordCount,
        separator = wordSeparator,
        capitalize = passphraseCapitalize,
        includeNumber = passphraseIncludeNumber
    )

    fun buildUsername(): String = SecurityEngine.generateUsername(
        type = usernameType,
        capitalize = usernameCapitalize,
        includeNumber = usernameIncludeNumber,
        emailOrDomain = usernameEmailOrDomain
    )

    var generatedPassword by remember { mutableStateOf(buildPassword()) }
    var generatedPassphrase by remember { mutableStateOf(buildPassphrase()) }
    var generatedUsername by remember { mutableStateOf(buildUsername()) }

    var historyExpanded by remember { mutableStateOf(false) }
    var history by remember {
        mutableStateOf(
            listOf(
                GeneratorHistoryEntry("Password", generatedPassword)
            )
        )
    }

    fun recordHistory(kind: String, value: String) {
        if (value.isBlank()) return
        history = (listOf(GeneratorHistoryEntry(kind, value)) + history.filterNot { it.value == value }).take(20)
    }

    fun regeneratePassword() {
        val next = buildPassword()
        generatedPassword = next
        recordHistory("Password", next)
    }

    fun regeneratePassphrase() {
        val next = buildPassphrase()
        generatedPassphrase = next
        recordHistory("Passphrase", next)
    }

    fun regenerateUsername() {
        val next = buildUsername()
        generatedUsername = next
        recordHistory("Username", next)
    }

    val currentValue = when (selectedTab) {
        0 -> generatedPassword
        1 -> generatedPassphrase
        else -> generatedUsername
    }

    val currentKind = when (selectedTab) {
        0 -> "Password"
        1 -> "Passphrase"
        else -> "Username"
    }

    val isDarkSurface = MaterialTheme.colorScheme.surface.luminance() < 0.5f || isSystemInDarkTheme()
    val digitHighlight = if (isDarkSurface) Color(0xFF60A5FA) else Color(0xFF1D4ED8)
    val symbolHighlight = if (isDarkSurface) Color(0xFFFF6B81) else Color(0xFFDC2626)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 3-Way Segmented Switcher: Password | Passphrase | Username
        item(key = "mode_segment") {
            TapPillGlideSegmentBar(
                options = listOf("Password", "Passphrase", "Username"),
                selectedIndex = selectedTab,
                onSelect = { idx ->
                    selectedTab = idx
                    when (idx) {
                        0 -> recordHistory("Password", generatedPassword)
                        1 -> recordHistory("Passphrase", generatedPassphrase)
                        2 -> recordHistory("Username", generatedUsername)
                    }
                },
                modifier = Modifier.fillMaxWidth()
            )
        }

        // Dismissible Quick Tip Card
        if (showTipBanner) {
            item(key = "quick_tip") {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(start = 14.dp, top = 12.dp, bottom = 12.dp, end = 6.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "Quickly create passwords",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Text(
                                text = "Easily create strong and unique passwords, passphrases, or usernames by tapping refresh to keep your logins secure.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                            )
                        }
                        IconButton(
                            onClick = { showTipBanner = false },
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Dismiss tip",
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }

        // Generated Output Display Card
        item(key = "output_card") {
            val audit = remember(currentValue, selectedTab) {
                if (selectedTab != 2) SecurityEngine.auditPassword(currentValue) else null
            }

            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .animateContentSize()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = buildColorCodedSecret(
                                    value = currentValue,
                                    highlightSymbolsAndDigits = selectedTab != 2 || usernameIncludeNumber,
                                    digitColor = digitHighlight,
                                    symbolColor = symbolHighlight,
                                    letterColor = MaterialTheme.colorScheme.onSurface
                                ),
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Medium
                                )
                            )
                            if (selectedTab == 1) {
                                Text(
                                    text = "Length: ${currentValue.length}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = {
                                    when (selectedTab) {
                                        0 -> regeneratePassword()
                                        1 -> regeneratePassphrase()
                                        else -> regenerateUsername()
                                    }
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Refresh,
                                    contentDescription = "Generate new $currentKind",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                            IconButton(
                                onClick = {
                                    FileExportHelper.copyToClipboard(context, currentKind, currentValue)
                                    Toast.makeText(context, "$currentKind copied!", Toast.LENGTH_SHORT).show()
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ContentCopy,
                                    contentDescription = "Copy $currentKind",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    // Animated strength bar + cleanly line-broken entropy & crack time
                    if (audit != null) {
                        val animScore by animateFloatAsState(
                            targetValue = audit.score01,
                            animationSpec = spring(dampingRatio = 0.78f, stiffness = 320f),
                            label = "pwGenScoreAnim"
                        )
                        val meterColor by animateColorAsState(
                            targetValue = when {
                                audit.score01 < 0.35f -> Color(0xFFE53935)
                                audit.score01 < 0.65f -> Color(0xFFFB8C00)
                                audit.score01 < 0.85f -> Color(0xFF00897B)
                                else -> Color(0xFF2E7D32)
                            },
                            animationSpec = tween(260),
                            label = "pwGenMeterColor"
                        )
                        LinearProgressIndicator(
                            progress = { animScore },
                            color = meterColor,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(7.dp)
                                .clip(RoundedCornerShape(4.dp))
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "${audit.label}, ${"%.1f".format(audit.entropyBits)} bits entropy",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = meterColor
                            )
                            Text(
                                text = "Crack time: ${audit.crackEstimate}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        // Options Section Heading
        item(key = "options_label") {
            Text(
                text = "Options",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(top = 2.dp)
            )
        }

        // Mode-Specific Options
        when (selectedTab) {
            0 -> {
                // PASSWORD OPTIONS (Screenshot 1)
                item(key = "pw_length_card") {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "Length",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold
                            )
                            OutlinedTextField(
                                value = pwLengthText,
                                onValueChange = { raw ->
                                    val digitsOnly = raw.filter { it.isDigit() }.take(3)
                                    pwLengthText = digitsOnly
                                    val parsed = digitsOnly.toIntOrNull()
                                    if (parsed != null && parsed in 7..128) {
                                        pwLength = parsed
                                        regeneratePassword()
                                    }
                                },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            )
                            Slider(
                                value = pwLength.toFloat(),
                                onValueChange = { v ->
                                    val n = v.roundToInt().coerceIn(7, 128)
                                    if (n != pwLength) {
                                        pwLength = n
                                        pwLengthText = n.toString()
                                        regeneratePassword()
                                    }
                                },
                                valueRange = 7f..128f
                            )
                            Text(
                                text = "Value must be between 7 and 128.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                item(key = "pw_include_card") {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = "Include",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )

                            val enabledCount = listOf(useUpper, useLower, useDigits, useSymbols).count { it }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                CompactCheckboxItem(
                                    label = "A-Z",
                                    checked = useUpper,
                                    onCheckedChange = { checked ->
                                        if (checked || enabledCount > 1) {
                                            useUpper = checked
                                            regeneratePassword()
                                        }
                                    }
                                )
                                CompactCheckboxItem(
                                    label = "a-z",
                                    checked = useLower,
                                    onCheckedChange = { checked ->
                                        if (checked || enabledCount > 1) {
                                            useLower = checked
                                            regeneratePassword()
                                        }
                                    }
                                )
                                CompactCheckboxItem(
                                    label = "0-9",
                                    checked = useDigits,
                                    onCheckedChange = { checked ->
                                        if (checked || enabledCount > 1) {
                                            useDigits = checked
                                            regeneratePassword()
                                        }
                                    }
                                )
                                CompactCheckboxItem(
                                    label = "!@#\$%^&*",
                                    checked = useSymbols,
                                    onCheckedChange = { checked ->
                                        if (checked || enabledCount > 1) {
                                            useSymbols = checked
                                            regeneratePassword()
                                        }
                                    }
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = "Minimum numbers",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    OutlinedTextField(
                                        value = minNumbersText,
                                        onValueChange = { raw ->
                                            val clean = raw.filter { it.isDigit() }.take(1)
                                            minNumbersText = clean
                                            regeneratePassword()
                                        },
                                        enabled = useDigits,
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = "Minimum special",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    OutlinedTextField(
                                        value = minSpecialText,
                                        onValueChange = { raw ->
                                            val clean = raw.filter { it.isDigit() }.take(1)
                                            minSpecialText = clean
                                            regeneratePassword()
                                        },
                                        enabled = useSymbols,
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }

                            CheckboxOptionRow(
                                label = "Avoid ambiguous characters",
                                checked = avoidAmbiguous,
                                onCheckedChange = {
                                    avoidAmbiguous = it
                                    regeneratePassword()
                                }
                            )
                        }
                    }
                }
            }

            1 -> {
                // PASSPHRASE OPTIONS (Screenshot 2)
                item(key = "pp_words_card") {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "Number of words",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold
                            )
                            OutlinedTextField(
                                value = wordCountText,
                                onValueChange = { raw ->
                                    val digitsOnly = raw.filter { it.isDigit() }.take(2)
                                    wordCountText = digitsOnly
                                    val parsed = digitsOnly.toIntOrNull()
                                    if (parsed != null && parsed in 3..20) {
                                        wordCount = parsed
                                        regeneratePassphrase()
                                    }
                                },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            )
                            Slider(
                                value = wordCount.toFloat(),
                                onValueChange = { v ->
                                    val n = v.roundToInt().coerceIn(3, 20)
                                    if (n != wordCount) {
                                        wordCount = n
                                        wordCountText = n.toString()
                                        regeneratePassphrase()
                                    }
                                },
                                valueRange = 3f..20f
                            )
                            Text(
                                text = "Value must be between 3 and 20. Use 6 words or more to generate a strong passphrase.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                item(key = "pp_sep_card") {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "Word separator",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold
                            )
                            OutlinedTextField(
                                value = wordSeparator,
                                onValueChange = {
                                    wordSeparator = it.take(3)
                                    regeneratePassphrase()
                                },
                                singleLine = true,
                                placeholder = { Text("e.g. -") },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            )
                            CheckboxOptionRow(
                                label = "Capitalize",
                                checked = passphraseCapitalize,
                                onCheckedChange = {
                                    passphraseCapitalize = it
                                    regeneratePassphrase()
                                }
                            )
                            CheckboxOptionRow(
                                label = "Include number",
                                checked = passphraseIncludeNumber,
                                onCheckedChange = {
                                    passphraseIncludeNumber = it
                                    regeneratePassphrase()
                                }
                            )
                        }
                    }
                }
            }

            else -> {
                // USERNAME OPTIONS (Screenshot 3)
                item(key = "un_options_card") {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = "Type",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold
                            )

                            Box(modifier = Modifier.fillMaxWidth()) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(
                                        1.dp,
                                        if (usernameDropdownExpanded) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(54.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable { usernameDropdownExpanded = true }
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(horizontal = 14.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = usernameType.label,
                                            style = MaterialTheme.typography.bodyLarge
                                        )
                                        Icon(
                                            imageVector = Icons.Rounded.ArrowDropDown,
                                            contentDescription = "Select username type"
                                        )
                                    }
                                }

                                DropdownMenu(
                                    expanded = usernameDropdownExpanded,
                                    onDismissRequest = { usernameDropdownExpanded = false }
                                ) {
                                    UsernameType.entries.forEach { t ->
                                        DropdownMenuItem(
                                            text = {
                                                Text(
                                                    text = t.label,
                                                    fontWeight = if (t == usernameType) FontWeight.Bold else FontWeight.Normal,
                                                    color = if (t == usernameType) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                                )
                                            },
                                            onClick = {
                                                usernameType = t
                                                usernameDropdownExpanded = false
                                                regenerateUsername()
                                            }
                                        )
                                    }
                                }
                            }

                            if (usernameType == UsernameType.PLUS_ADDRESSED_EMAIL || usernameType == UsernameType.CATCH_ALL_EMAIL) {
                                OutlinedTextField(
                                    value = usernameEmailOrDomain,
                                    onValueChange = {
                                        usernameEmailOrDomain = it
                                        regenerateUsername()
                                    },
                                    label = {
                                        Text(
                                            if (usernameType == UsernameType.PLUS_ADDRESSED_EMAIL) "Email address"
                                            else "Domain name"
                                        )
                                    },
                                    placeholder = {
                                        Text(
                                            if (usernameType == UsernameType.PLUS_ADDRESSED_EMAIL) "e.g. alex@example.com"
                                            else "e.g. example.com"
                                        )
                                    },
                                    singleLine = true,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth()
                                )
                            } else {
                                CheckboxOptionRow(
                                    label = "Capitalize",
                                    checked = usernameCapitalize,
                                    onCheckedChange = {
                                        usernameCapitalize = it
                                        regenerateUsername()
                                    }
                                )
                                CheckboxOptionRow(
                                    label = "Include number",
                                    checked = usernameIncludeNumber,
                                    onCheckedChange = {
                                        usernameIncludeNumber = it
                                        regenerateUsername()
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }

        // Generator History expandable card (matching bottom row in all 3 screenshots)
        item(key = "generator_history") {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .animateContentSize()
            ) {
                Column {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { historyExpanded = !historyExpanded }
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "Generator history",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.secondaryContainer
                            ) {
                                Text(
                                    text = "${history.size}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                        }
                        Icon(
                            imageVector = if (historyExpanded) Icons.Rounded.ExpandMore else Icons.Rounded.ChevronRight,
                            contentDescription = "Toggle generator history",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    AnimatedVisibility(visible = historyExpanded) {
                        Column(
                            modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                            if (history.isEmpty()) {
                                Text(
                                    text = "No generated items in this session yet.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            } else {
                                history.forEach { entry ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Surface(
                                            shape = CircleShape,
                                            color = MaterialTheme.colorScheme.primaryContainer
                                        ) {
                                            Text(
                                                text = entry.kind.take(4).uppercase(),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                            )
                                        }
                                        Text(
                                            text = buildColorCodedSecret(
                                                value = entry.value,
                                                highlightSymbolsAndDigits = true,
                                                digitColor = digitHighlight,
                                                symbolColor = symbolHighlight,
                                                letterColor = MaterialTheme.colorScheme.onSurface
                                            ),
                                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        IconButton(
                                            onClick = {
                                                FileExportHelper.copyToClipboard(context, entry.kind, entry.value)
                                                Toast.makeText(context, "Copied!", Toast.LENGTH_SHORT).show()
                                            },
                                            modifier = Modifier.size(32.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.ContentCopy,
                                                contentDescription = "Copy history item",
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.End
                                ) {
                                    TextButton(onClick = { history = emptyList() }) {
                                        Icon(
                                            imageVector = Icons.Rounded.DeleteOutline,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        Text("Clear history")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun buildColorCodedSecret(
    value: String,
    highlightSymbolsAndDigits: Boolean,
    digitColor: Color,
    symbolColor: Color,
    letterColor: Color
): AnnotatedString = buildAnnotatedString {
    if (!highlightSymbolsAndDigits) {
        withStyle(SpanStyle(color = letterColor)) { append(value) }
        return@buildAnnotatedString
    }
    for (ch in value) {
        val color = when {
            ch.isDigit() -> digitColor
            !ch.isLetter() -> symbolColor
            else -> letterColor
        }
        withStyle(SpanStyle(color = color)) {
            append(ch)
        }
    }
}

@Composable
private fun CompactCheckboxItem(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .clickable { onCheckedChange(!checked) }
            .padding(end = 4.dp)
    ) {
        Checkbox(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.size(36.dp)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium
        )
    }
}

@Composable
private fun CheckboxOptionRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .clickable { onCheckedChange(!checked) }
    ) {
        Checkbox(
            checked = checked,
            onCheckedChange = onCheckedChange
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium
        )
    }
}
