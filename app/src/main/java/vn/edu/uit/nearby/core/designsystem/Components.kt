package vn.edu.uit.nearby.core.designsystem

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Login
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Eco
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.PersonAddAlt
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Verified
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalMinimumInteractiveComponentSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import vn.edu.uit.nearby.domain.model.PasswordCheckResult

enum class BannerTone {
    INFO,
    SUCCESS,
    WARNING,
    ERROR
}

@Composable
fun AuthBrandHeader(
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    icon: ImageVector = Icons.Outlined.Eco
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier.size(72.dp),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                shape = CircleShape,
                color = NearbyColors.SurfaceContainer,
                modifier = Modifier.size(68.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = "Biểu tượng Nearby",
                        tint = NearbyColors.OlivePrimaryText,
                        modifier = Modifier.size(32.dp)
                    )
                }
            }
            Surface(
                shape = CircleShape,
                color = NearbyColors.AmberIconBg,
                border = BorderStroke(2.dp, NearbyColors.CanvasMint),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .offset(x = (-2).dp, y = (-2).dp)
                    .size(24.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Outlined.Verified,
                        contentDescription = null,
                        tint = NearbyColors.AmberTitleDark,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
        }

        Text(
            text = title,
            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
            color = NearbyColors.CharcoalSlate,
            textAlign = TextAlign.Center
        )

        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = NearbyColors.MutedSlate,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 8.dp)
        )
    }
}

@Composable
fun AuthModeSegmentedSwitch(
    isRegisterSelected: Boolean,
    onSelectRegister: () -> Unit,
    onSelectLogin: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = CircleShape,
        color = NearbyColors.SurfaceHigh
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            SegmentedTabItem(
                label = "Đăng ký",
                icon = Icons.Outlined.PersonAddAlt,
                selected = isRegisterSelected,
                onClick = onSelectRegister,
                modifier = Modifier.weight(1f)
            )
            SegmentedTabItem(
                label = "Đăng nhập",
                icon = Icons.AutoMirrored.Outlined.Login,
                selected = !isRegisterSelected,
                onClick = onSelectLogin,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun SegmentedTabItem(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val containerColor = if (selected) NearbyColors.LeafGreen else Color.Transparent
    val contentColor = if (selected) NearbyColors.PureWhite else NearbyColors.CharcoalSlate

    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = containerColor,
        shadowElevation = if (selected) 2.dp else 0.dp,
        modifier = modifier.defaultMinSize(minHeight = 44.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = contentColor
            )
        }
    }
}

@Composable
fun NearbyTrustCalloutCard(
    title: String,
    badgeText: String,
    description: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = NearbyColors.WarmAmberBg
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = NearbyColors.AmberIconBg,
                modifier = Modifier.size(44.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Outlined.VerifiedUser,
                        contentDescription = null,
                        tint = NearbyColors.AmberTitleDark,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        color = NearbyColors.AmberTitleDark
                    )
                    Surface(
                        shape = CircleShape,
                        color = NearbyColors.AmberBadgeBg
                    ) {
                        Text(
                            text = badgeText,
                            style = MaterialTheme.typography.labelSmall,
                            color = NearbyColors.AmberTextDark,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = NearbyColors.AmberTextDark
                )
            }
        }
    }
}

@Composable
fun AuthSecurityStrip(
    text: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = NearbyColors.SurfaceLow
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Outlined.Shield,
                contentDescription = null,
                tint = NearbyColors.DeepPine,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = text,
                style = MaterialTheme.typography.bodySmall,
                color = NearbyColors.MutedSlate
            )
        }
    }
}

@Composable
fun AuthTrustFooter(
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(NearbyColors.LeafGreen)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = "Bảo vệ bởi hệ thống an toàn khu phố Nearby",
            style = MaterialTheme.typography.labelMedium,
            color = NearbyColors.MutedSlate
        )
    }
}

fun passwordStrengthLabel(password: String, checkResult: PasswordCheckResult): String? {
    if (password.isEmpty()) return null
    val score = passwordStrengthLevel(password, checkResult)
    return when {
        score >= 4 -> "Mạnh"
        score >= 2 -> "Trung bình"
        else -> "Yếu"
    }
}

private fun passwordStrengthLevel(password: String, checkResult: PasswordCheckResult): Int {
    if (password.isEmpty()) return 0
    var level = 0
    if (checkResult.hasMinLength) level++
    if (checkResult.hasLetterAndDigit) level++
    if (checkResult.withinMaxUtf8Bytes) level++
    if (checkResult.isValid && password.length >= 10) level++
    return level.coerceIn(0, 4)
}

@Composable
fun PasswordStrengthIndicator(
    password: String,
    checkResult: PasswordCheckResult,
    modifier: Modifier = Modifier,
    serverViolations: List<String> = emptyList()
) {
    val activeSegments = passwordStrengthLevel(password, checkResult)

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            repeat(4) { index ->
                val color = when {
                    index >= activeSegments -> NearbyColors.SurfaceHighest
                    activeSegments <= 1 -> NearbyColors.BrickRed
                    activeSegments == 2 -> NearbyColors.AmberIconBg
                    else -> NearbyColors.LeafGreen
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(4.dp)
                        .clip(CircleShape)
                        .background(color)
                )
            }
        }

        Text(
            text = "Tối thiểu 8 ký tự, gồm cả chữ và số.",
            style = MaterialTheme.typography.bodySmall,
            color = NearbyColors.MutedSlate
        )

        if (serverViolations.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                serverViolations.forEach { violation ->
                    Text(
                        text = "• $violation",
                        style = MaterialTheme.typography.bodySmall,
                        color = NearbyColors.BrickRed
                    )
                }
            }
        }
    }
}

private val CompactButtonPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp)

/** Fixed, because Material buttons never go under 40dp by themselves; grows with the user's font size. */
@Composable
private fun Modifier.compactButtonHeight(): Modifier =
    height(36.dp * LocalDensity.current.fontScale.coerceAtLeast(1f))

/**
 * Material reserves 48dp of layout for a button, which would stick out of the compact height and break
 * scrolling to the last button of a page. Taps just outside a compact button still count.
 */
@Composable
private fun ButtonSlot(compact: Boolean, content: @Composable () -> Unit) {
    if (compact) {
        CompositionLocalProvider(LocalMinimumInteractiveComponentSize provides Dp.Unspecified, content = content)
    } else {
        content()
    }
}

/** [compact] is for buttons inside a card, next to other content: only as wide as its text. */
@Composable
fun NearbyPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    loading: Boolean = false,
    leadingIcon: ImageVector? = null,
    compact: Boolean = false
) {
    ButtonSlot(compact = compact) {
        Button(
            onClick = onClick,
            enabled = enabled && !loading,
            shape = CircleShape,
            elevation = ButtonDefaults.buttonElevation(
                defaultElevation = 2.dp,
                pressedElevation = 1.dp,
                disabledElevation = 0.dp
            ),
            colors = ButtonDefaults.buttonColors(
                containerColor = NearbyColors.LeafGreen,
                contentColor = NearbyColors.PureWhite,
                disabledContainerColor = NearbyColors.LeafGreen.copy(alpha = 0.45f),
                disabledContentColor = NearbyColors.PureWhite.copy(alpha = 0.9f)
            ),
            contentPadding = if (compact) CompactButtonPadding else PaddingValues(horizontal = 24.dp, vertical = 14.dp),
            modifier = if (compact) {
                modifier.compactButtonHeight()
            } else {
                modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 54.dp)
            }
        ) {
            if (loading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(20.dp),
                    color = NearbyColors.PureWhite,
                    strokeWidth = 2.dp
                )
                Spacer(modifier = Modifier.width(10.dp))
            } else if (leadingIcon != null) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge
            )
        }
    }
}

@Composable
fun NearbySecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        shape = CircleShape,
        elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp, pressedElevation = 0.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = NearbyColors.TonalGreenBg,
            contentColor = NearbyColors.DeepPine,
            disabledContainerColor = NearbyColors.SurfaceLow,
            disabledContentColor = NearbyColors.MutedSlate.copy(alpha = 0.5f)
        ),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 48.dp)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge
        )
    }
}

@Composable
fun NearbyOutlinedButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    borderColor: Color = NearbyColors.LeafGreen,
    contentColor: Color = NearbyColors.DeepPine,
    compact: Boolean = false
) {
    ButtonSlot(compact = compact) {
        OutlinedButton(
            onClick = onClick,
            enabled = enabled,
            shape = CircleShape,
            border = BorderStroke(1.5.dp, if (enabled) borderColor else NearbyColors.SubtleBorder),
            colors = ButtonDefaults.outlinedButtonColors(
                contentColor = contentColor,
                disabledContentColor = NearbyColors.MutedSlate.copy(alpha = 0.5f)
            ),
            contentPadding = if (compact) CompactButtonPadding else PaddingValues(horizontal = 20.dp, vertical = 12.dp),
            modifier = if (compact) {
                modifier.compactButtonHeight()
            } else {
                modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 48.dp)
            }
        ) {
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge
            )
        }
    }
}

/** Text-only action that lines up with the compact buttons. */
@Composable
fun NearbyTextButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    contentColor: Color = NearbyColors.DeepPine
) {
    ButtonSlot(compact = true) {
        TextButton(
            onClick = onClick,
            enabled = enabled,
            colors = ButtonDefaults.textButtonColors(contentColor = contentColor),
            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
            modifier = modifier.compactButtonHeight()
        ) {
            Text(text = text, style = MaterialTheme.typography.labelLarge)
        }
    }
}

@Composable
fun NearbyCard(
    modifier: Modifier = Modifier,
    borderColor: Color = NearbyColors.GhostGreenBorder,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = NearbyColors.PureWhite,
        shadowElevation = 2.dp,
        border = BorderStroke(1.dp, borderColor)
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            content = content
        )
    }
}

@Composable
fun NearbyBanner(
    message: String,
    tone: BannerTone,
    modifier: Modifier = Modifier,
    title: String? = null
) {
    val (bgColor, borderColor, contentColor, icon) = when (tone) {
        BannerTone.INFO -> Quad(
            NearbyColors.SurfaceLow,
            NearbyColors.GhostGreenBorder,
            NearbyColors.DeepPine,
            Icons.Outlined.Info
        )
        BannerTone.SUCCESS -> Quad(
            NearbyColors.TonalGreenBg,
            NearbyColors.LeafGreen.copy(alpha = 0.45f),
            NearbyColors.DeepPine,
            Icons.Outlined.CheckCircle
        )
        BannerTone.WARNING -> Quad(
            NearbyColors.WarmAmberBg,
            NearbyColors.WarmAmber.copy(alpha = 0.45f),
            NearbyColors.AmberTextDark,
            Icons.Outlined.WarningAmber
        )
        BannerTone.ERROR -> Quad(
            NearbyColors.ErrorContainer,
            NearbyColors.BrickRed.copy(alpha = 0.35f),
            NearbyColors.OnErrorContainer,
            Icons.Outlined.ErrorOutline
        )
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = bgColor,
        border = BorderStroke(1.dp, borderColor)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier
                    .padding(top = 2.dp)
                    .size(20.dp)
            )
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                if (!title.isNullOrBlank()) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.labelLarge,
                        color = contentColor
                    )
                }
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = contentColor
                )
            }
        }
    }
}

@Composable
fun NearbyTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    placeholder: String? = null,
    trailingLabel: String? = null,
    trailingLabelColor: Color = NearbyColors.OlivePrimaryText,
    errorText: String? = null,
    supportingText: String? = null,
    enabled: Boolean = true,
    isPassword: Boolean = false,
    fieldTestTag: String? = null,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    leadingIcon: @Composable (() -> Unit)? = null
) {
    var passwordVisible by rememberSaveable { mutableStateOf(false) }

    // The caller may reformat what was typed, e.g. group a phone number, so the cursor has to follow.
    var typed by remember { mutableStateOf(TextFieldValue(value, TextRange(value.length))) }
    val fieldValue = if (typed.text == value) {
        typed
    } else {
        TextFieldValue(value, TextRange(cursorAfterReformat(typed.text, typed.selection.end, value)))
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 2.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = NearbyColors.CharcoalSlate
            )
            if (!trailingLabel.isNullOrBlank()) {
                Text(
                    text = trailingLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = trailingLabelColor
                )
            }
        }

        val fieldModifier = if (fieldTestTag != null) {
            Modifier
                .fillMaxWidth()
                .testTag(fieldTestTag)
        } else {
            Modifier.fillMaxWidth()
        }

        OutlinedTextField(
            value = fieldValue,
            onValueChange = { new ->
                val textChanged = new.text != value || new.text != typed.text
                typed = new
                if (textChanged) onValueChange(new.text)
            },
            enabled = enabled,
            singleLine = true,
            placeholder = placeholder?.let {
                {
                    Text(
                        text = it,
                        style = MaterialTheme.typography.bodyMedium,
                        color = NearbyColors.OutlineSlate
                    )
                }
            },
            isError = !errorText.isNullOrBlank(),
            leadingIcon = leadingIcon,
            trailingIcon = if (isPassword) {
                {
                    IconButton(
                        onClick = { passwordVisible = !passwordVisible },
                        modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                    ) {
                        Icon(
                            imageVector = if (passwordVisible) {
                                Icons.Outlined.VisibilityOff
                            } else {
                                Icons.Outlined.Visibility
                            },
                            contentDescription = if (passwordVisible) "Ẩn mật khẩu" else "Hiện mật khẩu",
                            tint = NearbyColors.MutedSlate
                        )
                    }
                }
            } else {
                null
            },
            visualTransformation = if (isPassword && !passwordVisible) {
                PasswordVisualTransformation()
            } else {
                visualTransformation
            },
            keyboardOptions = keyboardOptions,
            keyboardActions = keyboardActions,
            shape = RoundedCornerShape(14.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = NearbyColors.PureWhite,
                unfocusedContainerColor = NearbyColors.PureWhite,
                disabledContainerColor = NearbyColors.SurfaceLow,
                errorContainerColor = NearbyColors.PureWhite,
                focusedBorderColor = NearbyColors.LeafGreen,
                unfocusedBorderColor = NearbyColors.SubtleBorder,
                errorBorderColor = NearbyColors.BrickRed,
                focusedTextColor = NearbyColors.CharcoalSlate,
                unfocusedTextColor = NearbyColors.CharcoalSlate,
                cursorColor = NearbyColors.OlivePrimaryText
            ),
            modifier = fieldModifier
        )
        if (!errorText.isNullOrBlank()) {
            Text(
                text = errorText,
                style = MaterialTheme.typography.bodySmall,
                color = NearbyColors.BrickRed,
                modifier = Modifier.padding(start = 4.dp)
            )
        } else if (!supportingText.isNullOrBlank()) {
            Text(
                text = supportingText,
                style = MaterialTheme.typography.bodySmall,
                color = NearbyColors.MutedSlate,
                modifier = Modifier.padding(start = 4.dp)
            )
        }
    }
}

@Composable
fun OtpCodeInput(
    otp: String,
    onOtpChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    isError: Boolean = false,
    enabled: Boolean = true,
    onDone: () -> Unit = {}
) {
    val focusRequester = remember { FocusRequester() }
    val digits = otp.filter(Char::isDigit).take(6)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) {
                contentDescription = "Ô nhập mã xác thực 6 chữ số, đã nhập ${digits.length} trên 6 số"
            }
            .clickable(enabled = enabled) { focusRequester.requestFocus() }
    ) {
        BasicTextField(
            value = digits,
            onValueChange = { raw ->
                val sanitized = raw.filter(Char::isDigit).take(6)
                onOtpChange(sanitized)
            },
            enabled = enabled,
            singleLine = true,
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.NumberPassword,
                imeAction = ImeAction.Done
            ),
            keyboardActions = KeyboardActions(onDone = { onDone() }),
            cursorBrush = SolidColor(Color.Transparent),
            modifier = Modifier
                .focusRequester(focusRequester)
                .testTag("otp_input_field")
                .fillMaxWidth(),
            decorationBox = {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    repeat(6) { index ->
                        val char = digits.getOrNull(index)?.toString().orEmpty()
                        val isCurrent = index == digits.length.coerceAtMost(5)
                        val borderColor = when {
                            isError -> NearbyColors.BrickRed
                            char.isNotEmpty() || isCurrent -> NearbyColors.LeafGreen
                            else -> NearbyColors.SubtleBorder
                        }
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 54.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(
                                    if (enabled) NearbyColors.PureWhite else NearbyColors.SurfaceLow
                                )
                                .border(
                                    width = if (isCurrent || isError) 2.dp else 1.dp,
                                    color = borderColor,
                                    shape = RoundedCornerShape(14.dp)
                                )
                                .padding(vertical = 12.dp)
                        ) {
                            Text(
                                text = char,
                                style = MaterialTheme.typography.headlineSmall,
                                color = NearbyColors.CharcoalSlate,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }
        )
    }
}

@Composable
fun PasswordRequirementsHint(
    checkResult: PasswordCheckResult,
    modifier: Modifier = Modifier,
    serverViolations: List<String> = emptyList()
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .background(NearbyColors.SurfaceLow)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        PasswordRuleRow(
            satisfied = checkResult.hasMinLength,
            text = "Ít nhất 8 ký tự"
        )
        PasswordRuleRow(
            satisfied = checkResult.hasLetterAndDigit,
            text = "Gồm cả chữ cái và chữ số"
        )
        PasswordRuleRow(
            satisfied = checkResult.withinMaxUtf8Bytes,
            text = "Tối đa 72 byte UTF-8"
        )
        serverViolations.forEach { violation ->
            Text(
                text = "• $violation",
                style = MaterialTheme.typography.bodySmall,
                color = NearbyColors.BrickRed
            )
        }
    }
}

@Composable
private fun PasswordRuleRow(
    satisfied: Boolean,
    text: String
) {
    val tint = if (satisfied) NearbyColors.DeepPine else NearbyColors.MutedSlate
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(
            imageVector = if (satisfied) {
                Icons.Outlined.CheckCircle
            } else {
                Icons.Outlined.RadioButtonUnchecked
            },
            contentDescription = null,
            tint = if (satisfied) NearbyColors.LeafGreen else NearbyColors.OutlineSlate,
            modifier = Modifier.size(16.dp)
        )
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = tint
        )
    }
}

private data class Quad<A, B, C, D>(
    val first: A,
    val second: B,
    val third: C,
    val fourth: D
)
