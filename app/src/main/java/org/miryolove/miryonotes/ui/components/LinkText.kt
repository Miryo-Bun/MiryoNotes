package org.miryolove.miryonotes.ui.components

import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.DpOffset
import org.miryolove.miryonotes.ui.theme.LocalLinkColor
import org.miryolove.miryonotes.util.LinkDetector
import org.miryolove.miryonotes.util.LinkPresenter
import org.miryolove.miryonotes.util.PresentedLink

/**
 * Draws detected links in blue with an underline while the user types.
 *
 * [OffsetMapping.Identity] is used on purpose: offsets between the raw note text and the
 * decorated text are identical, so the cursor, the selection and the composing region behave
 * exactly as before. The note text itself is never converted to HTML or rewritten; Markdown
 * syntax stays visible here and is collapsed only in the reading view.
 */
class LinkVisualTransformation(private val linkColor: Color) : VisualTransformation {

    private var cachedInput: AnnotatedString? = null
    private var cachedResult: TransformedText? = null

    override fun filter(text: AnnotatedString): TransformedText {
        val source = text.text
        val hit = cachedResult
        // Compare the whole AnnotatedString, not only its characters: the IME composing region
        // and selection spans must not be frozen by the cache.
        if (hit != null && cachedInput == text) return hit

        val decorated = buildAnnotatedString {
            append(text)
            for (link in LinkDetector.detect(source)) {
                addStyle(
                    SpanStyle(color = linkColor, textDecoration = TextDecoration.Underline),
                    link.start,
                    link.end
                )
            }
        }
        val result = TransformedText(decorated, OffsetMapping.Identity)
        cachedInput = text
        cachedResult = result
        return result
    }

    override fun equals(other: Any?): Boolean =
        other is LinkVisualTransformation && other.linkColor == linkColor

    override fun hashCode(): Int = linkColor.hashCode()
}

/**
 * Read-only text with highlighted links.
 *
 * - single tap: action menu (Открыть · Редактировать · Копировать · Поделиться);
 * - double tap: link editor directly, and the link is never opened by that double tap;
 * - long press: the same menu as a single tap.
 */
@Composable
fun LinkifiedText(
    text: String,
    onOpen: (PresentedLink) -> Unit,
    onEdit: (PresentedLink) -> Unit,
    onCopy: (PresentedLink) -> Unit,
    onShare: (PresentedLink) -> Unit,
    modifier: Modifier = Modifier,
    style: TextStyle = MaterialTheme.typography.bodyLarge,
    color: Color = MaterialTheme.colorScheme.onSurface
) {
    val linkColor = LocalLinkColor.current
    val presentation = remember(text) { LinkPresenter.present(text) }
    val links = presentation.links
    val annotated = remember(presentation, linkColor) {
        buildAnnotatedString {
            append(presentation.text)
            for (link in presentation.links) {
                addStyle(
                    SpanStyle(color = linkColor, textDecoration = TextDecoration.Underline),
                    link.displayStart,
                    link.displayEnd
                )
            }
        }
    }

    var layout by remember { mutableStateOf<TextLayoutResult?>(null) }
    var menuLink by remember { mutableStateOf<PresentedLink?>(null) }
    var menuOffset by remember { mutableStateOf(Offset.Zero) }
    val density = LocalDensity.current

    fun linkAt(position: Offset): PresentedLink? {
        val result = layout ?: return null
        if (links.isEmpty()) return null
        val offset = result.getOffsetForPosition(position)
        return links.firstOrNull { offset >= it.displayStart && offset < it.displayEnd }
    }

    Box {
        Text(
            text = annotated,
            modifier = modifier
                .pointerInput(links) {
                    detectTapGestures(
                        onTap = { position ->
                            linkAt(position)?.let { link ->
                                menuLink = link
                                menuOffset = position
                            }
                        },
                        onDoubleTap = { position -> linkAt(position)?.let(onEdit) },
                        onLongPress = { position ->
                            linkAt(position)?.let { link ->
                                menuLink = link
                                menuOffset = position
                            }
                        }
                    )
                }
                .then(
                    if (links.isEmpty()) Modifier else Modifier.semantics {
                        customActions = listOf(
                            CustomAccessibilityAction("Открыть ссылку") {
                                onOpen(links.first())
                                true
                            },
                            CustomAccessibilityAction("Изменить ссылку") {
                                onEdit(links.first())
                                true
                            },
                            CustomAccessibilityAction("Действия со ссылкой") {
                                menuLink = links.first()
                                menuOffset = Offset.Zero
                                true
                            }
                        )
                    }
                ),
            onTextLayout = { layout = it },
            style = style.copy(color = color)
        )

        DropdownMenu(
            expanded = menuLink != null,
            onDismissRequest = { menuLink = null },
            offset = with(density) { DpOffset(menuOffset.x.toDp(), menuOffset.y.toDp()) }
        ) {
            val link = menuLink
            if (link != null) {
                DropdownMenuItem(
                    text = { Text("Открыть") },
                    leadingIcon = { Icon(Icons.AutoMirrored.Outlined.OpenInNew, contentDescription = null) },
                    onClick = {
                        menuLink = null
                        onOpen(link)
                    }
                )
                DropdownMenuItem(
                    text = { Text("Редактировать ссылку") },
                    leadingIcon = { Icon(Icons.Outlined.Edit, contentDescription = null) },
                    onClick = {
                        menuLink = null
                        onEdit(link)
                    }
                )
                DropdownMenuItem(
                    text = { Text("Копировать ссылку") },
                    leadingIcon = { Icon(Icons.Outlined.ContentCopy, contentDescription = null) },
                    onClick = {
                        menuLink = null
                        onCopy(link)
                    }
                )
                HorizontalDivider()
                DropdownMenuItem(
                    text = { Text("Поделиться ссылкой") },
                    leadingIcon = { Icon(Icons.Outlined.Share, contentDescription = null) },
                    onClick = {
                        menuLink = null
                        onShare(link)
                    }
                )
            }
        }
    }
}
