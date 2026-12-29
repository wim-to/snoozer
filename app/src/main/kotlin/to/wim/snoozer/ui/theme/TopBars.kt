package to.wim.snoozer.ui.theme

import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.add
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.Text
import androidx.compose.material3.TooltipAnchorPosition
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.TwoRowsTopAppBar
import androidx.compose.material3.rememberTooltipState
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.Hyphens
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import to.wim.snoozer.R

// Design kit for this app. It needs R.drawable.ic_arrow_back.

/**
 * A large top app bar with a bold title that shrinks into the bar on scroll. Once content
 * scrolls under it, the bar takes a tone between the page and the tiles.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun BoldLargeTopAppBar(
    title: String,
    modifier: Modifier = Modifier,
    navigationIcon: @Composable () -> Unit = {},
    actions: @Composable RowScope.() -> Unit = {},
    scrollBehavior: TopAppBarScrollBehavior? = null,
) {
    val type = MaterialTheme.typography
    TwoRowsTopAppBar(
        title = { open ->
            // A single long word (German) that doesn't fit gets a hyphen; more words break between them.
            val oneWord = ' ' !in title
            Text(
                title,
                // The closed bar has room for one line; the open one shows a long title (large
                // text, German) in full.
                maxLines = if (open) 2 else 1,
                overflow = TextOverflow.Ellipsis,
                style =
                    if (open) {
                        type.headlineLarge.copy(
                            fontWeight = FontWeight.SemiBold,
                            hyphens = if (oneWord) Hyphens.Auto else Hyphens.None,
                            lineBreak = if (oneWord) LineBreak.Heading else LineBreak.Simple,
                        )
                    } else {
                        type.titleLarge.copy(hyphens = Hyphens.None)
                    },
                modifier = if (open) Modifier.padding(bottom = 16.dp) else Modifier,
            )
        },
        modifier = modifier,
        navigationIcon = navigationIcon,
        actions = actions,
        expandedHeight = TopAppBarDefaults.LargeFlexibleAppBarWithoutSubtitleExpandedHeight,
        windowInsets = readableBarInsets(),
        colors = TopAppBarDefaults.topAppBarColors(scrolledContainerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        scrollBehavior = scrollBehavior,
    )
}

/**
 * Insets that line a top bar's content up with a centered column of [max] below it on a wide
 * window; the bar's color still runs from edge to edge.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun readableBarInsets(max: Dp = ReadableWidth): WindowInsets {
    val insets = TopAppBarDefaults.windowInsets
    val density = LocalDensity.current
    val direction = LocalLayoutDirection.current
    val room = LocalWindowInfo.current.containerSize.width - insets.getLeft(density, direction) - insets.getRight(density, direction)
    val side = ((room - with(density) { max.roundToPx() }) / 2).coerceAtLeast(0)
    return insets.add(WindowInsets(left = side, right = side))
}

/** The Back button of a page: an arrow in a round container, so it stands apart from the title. */
@Composable
fun BackButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    IconTooltip(label) {
        FilledTonalIconButton(
            onClick = onClick,
            shapes = IconButtonDefaults.shapes(),
            modifier = modifier,
            colors =
                IconButtonDefaults.filledTonalIconButtonColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                ),
        ) {
            Icon(painterResource(R.drawable.ic_arrow_back), contentDescription = label)
        }
    }
}

/** Shows [label] in a plain tooltip when the icon button in [content] is long-pressed or hovered. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun IconTooltip(
    label: String,
    content: @Composable () -> Unit,
) {
    TooltipBox(
        positionProvider = TooltipDefaults.rememberTooltipPositionProvider(TooltipAnchorPosition.Below),
        tooltip = { PlainTooltip { Text(label) } },
        state = rememberTooltipState(),
        content = content,
    )
}
