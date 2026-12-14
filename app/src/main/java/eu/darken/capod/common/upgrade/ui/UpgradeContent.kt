package eu.darken.capod.common.upgrade.ui

import androidx.annotation.StringRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.twotone.ArrowBack
import androidx.compose.material3.CardColors
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.material3.IconButton
import eu.darken.capod.R
import eu.darken.capod.common.compose.Preview2
import eu.darken.capod.common.compose.PreviewWrapper

internal object UpgradeScreenTags {
    const val MASCOT_HAPPY = "upgrade_mascot_happy"
    const val MASCOT_GRUMPY = "upgrade_mascot_grumpy"
    const val FOSS_STATUS_UPGRADED = "upgrade_foss_status_upgraded"
}

// The app's brand title, composed through the flavor's title template so translators own the word
// order and punctuation instead of the code assuming "name, space, qualifier". Replaces a split on
// spaces that required exactly two tokens: Arabic ("كابود – النسخة الاحترافية") had four and lost
// its branding entirely, while Estonian puts the qualifier FIRST ("Tasuline CAPod") and so passed
// the token count while highlighting the wrong word.
//
// The two flags are deliberately separate. `includeQualifier` decides whether the tier word is part
// of the title at all (the toolbar drops it while free); `highlightQualifier` only decides whether
// it is colored.
//
// `highlightColor` exists because capod tints by flavor: the toolbar paints FOSS on brand_secondary
// and Pro on brand_tertiary, so the color cannot be baked in the way the upstream app bakes it.
@Composable
internal fun brandTitle(
    includeQualifier: Boolean,
    highlightQualifier: Boolean,
    highlightColor: Color = colorResource(R.color.brand_tertiary),
): AnnotatedString {
    val name = AnnotatedString(stringResource(R.string.app_name))
    if (!includeQualifier) return name

    val qualifier = buildAnnotatedString {
        if (highlightQualifier) pushStyle(SpanStyle(color = highlightColor))
        append(stringResource(R.string.upgrade_badge_label))
        if (highlightQualifier) pop()
    }
    return spliceTitleTemplate(
        formatted = stringResource(
            R.string.app_name_upgraded_template,
            BRAND_TITLE_MARKER,
            BRAND_QUALIFIER_MARKER,
        ),
        name = name,
        qualifier = qualifier,
    )
}

// Same composition for call sites that need a plain String. Routed through brandTitle so the two
// forms cannot drift apart.
@Composable
internal fun brandTitleText(includeQualifier: Boolean): String =
    brandTitle(includeQualifier = includeQualifier, highlightQualifier = false).text

// Composed app title with the flavor qualifier highlighted in the upgraded color while Pro is
// active — the same treatment the toolbar uses.
@Composable
internal fun upgradeScreenTitle(upgraded: Boolean): AnnotatedString = brandTitle(
    // Unconditional: this title names the flavor even when the screen is showing the free state.
    includeQualifier = true,
    highlightQualifier = upgraded,
)

// Marker char for brand-title splicing: formatted into the translated pattern via the normal
// Android format path (so %1$s vs %s, argument reordering, and %% all behave), then replaced
// with the styled brand. U+FFFC (object replacement) cannot occur in a real translation.
internal const val BRAND_TITLE_MARKER = "￼"

// The title template's second slot. U+FFF9 (interlinear annotation anchor) is likewise absent from
// real translations, and being distinct from BRAND_TITLE_MARKER is what lets the splice tell the
// two slots apart after the formatter has reordered them.
internal const val BRAND_QUALIFIER_MARKER = "￹"

internal fun spliceBrandTitle(formatted: String, brand: AnnotatedString): AnnotatedString = buildAnnotatedString {
    var rest = formatted
    var found = false
    while (true) {
        val idx = rest.indexOf(BRAND_TITLE_MARKER)
        if (idx < 0) break
        found = true
        append(rest.substring(0, idx))
        append(brand)
        rest = rest.substring(idx + BRAND_TITLE_MARKER.length)
    }
    append(rest)
    if (!found) {
        // Defensive: a translation that lost its placeholder still shows the brand.
        append(" ")
        append(brand)
    }
}

// Splices the two title slots into an already-formatted template. Stricter than spliceBrandTitle on
// purpose: that one splices a brand into a *sentence*, where a repeated marker is a legitimate (if
// odd) translation. A *title* template has exactly two slots, so anything else is damage — and once
// a slot is missing or doubled the template can no longer tell us the intended order or
// punctuation, which is the whole reason it exists. So a broken template is discarded whole and the
// default title is rebuilt from the parts; patching it up piecewise would emit a title no
// translator wrote.
internal fun spliceTitleTemplate(
    formatted: String,
    name: AnnotatedString,
    qualifier: AnnotatedString,
): AnnotatedString {
    val slots = listOf(
        BRAND_TITLE_MARKER to name,
        BRAND_QUALIFIER_MARKER to qualifier,
    ).map { (marker, value) -> Triple(formatted.indexOf(marker), marker, value) }

    val intact = slots.all { (index, marker, _) ->
        index >= 0 && formatted.indexOf(marker, index + marker.length) < 0
    }
    if (!intact) {
        return buildAnnotatedString {
            append(name)
            append(" ")
            append(qualifier)
        }
    }

    return buildAnnotatedString {
        var cursor = 0
        slots.sortedBy { it.first }.forEach { (index, marker, value) ->
            append(formatted.substring(cursor, index))
            append(value)
            cursor = index + marker.length
        }
        append(formatted.substring(cursor))
    }
}

// All three flag combinations the app actually uses, in one place — the pair (true, false) is the
// one that reads as a mistake at a glance, so seeing it render the qualifier in plain text is what
// documents it.
@Preview2
@Composable
private fun BrandTitlePreview() {
    PreviewWrapper {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(text = brandTitle(includeQualifier = false, highlightQualifier = false))
            Text(text = brandTitle(includeQualifier = true, highlightQualifier = false))
            Text(text = brandTitle(includeQualifier = true, highlightQualifier = true))
            Text(
                text = brandTitle(
                    includeQualifier = true,
                    highlightQualifier = true,
                    highlightColor = colorResource(R.color.brand_secondary),
                ),
            )
            Text(text = brandTitleText(includeQualifier = true))
        }
    }
}

@Composable
internal fun UpgradeScreenScaffold(
    @StringRes titleRes: Int,
    onNavigateUp: () -> Unit,
    snackbarHostState: SnackbarHostState? = null,
    content: @Composable (PaddingValues) -> Unit,
) = UpgradeScreenScaffold(
    title = AnnotatedString(stringResource(titleRes)),
    onNavigateUp = onNavigateUp,
    snackbarHostState = snackbarHostState,
    content = content,
)

@Composable
internal fun UpgradeScreenScaffold(
    title: AnnotatedString,
    onNavigateUp: () -> Unit,
    snackbarHostState: SnackbarHostState? = null,
    content: @Composable (PaddingValues) -> Unit,
) {
    val topAppBarState = rememberTopAppBarState()
    val scrollBehavior = TopAppBarDefaults.enterAlwaysScrollBehavior(topAppBarState)

    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text(title) },
                navigationIcon = {
                    IconButton(onClick = onNavigateUp) {
                        Icon(
                            imageVector = Icons.AutoMirrored.TwoTone.ArrowBack,
                            contentDescription = stringResource(R.string.general_navigate_up_action),
                        )
                    }
                },
                scrollBehavior = scrollBehavior,
            )
        },
        snackbarHost = {
            snackbarHostState?.let { SnackbarHost(it) }
        },
        content = content,
    )
}

@Composable
internal fun UpgradeScreenContent(
    paddingValues: PaddingValues,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(horizontal = 24.dp, vertical = 24.dp),
    content: @Composable ColumnScope.() -> Unit,
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(paddingValues)
            .verticalScroll(rememberScrollState()),
    ) {
        Box(
            modifier = Modifier.fillMaxWidth(),
            contentAlignment = Alignment.TopCenter,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 560.dp)
                    .padding(contentPadding),
                verticalArrangement = Arrangement.spacedBy(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                content = content,
            )
        }
    }
}

@Composable
internal fun UpgradeMascot(
    size: Dp,
    modifier: Modifier = Modifier,
    happy: Boolean = true,
) {
    Image(
        // capod has no mascot; splash_graphic2 stands in for it. The happy/grumpy split stays in
        // the tags so the mood is still expressed to tests and future artwork.
        painter = painterResource(R.drawable.splash_graphic2),
        contentDescription = null,
        modifier = modifier
            .size(size)
            .testTag(if (happy) UpgradeScreenTags.MASCOT_HAPPY else UpgradeScreenTags.MASCOT_GRUMPY),
    )
}

@Composable
internal fun UpgradeHeader(
    mascotSize: Dp,
    modifier: Modifier = Modifier,
    happy: Boolean = true,
) {
    Box(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.35f),
            shape = CircleShape,
        ) {
            UpgradeMascot(
                size = mascotSize,
                modifier = Modifier.padding(16.dp),
                happy = happy,
            )
        }
    }
}

@Composable
internal fun UpgradeSectionCard(
    title: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    iconTint: Color = Color.Unspecified,
    colors: CardColors? = null,
    leading: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val cardColors = colors ?: CardDefaults.elevatedCardColors(
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    )

    ElevatedCard(
        modifier = modifier.fillMaxWidth(),
        colors = cardColors,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            UpgradeSectionHeader(
                title = title,
                icon = icon,
                iconTint = iconTint,
                leading = leading,
            )
            content()
        }
    }
}

// The icon+title header every section card leads with — also usable standalone so headerless
// cards (like the offers action card) can join the same visual pattern.
@Composable
internal fun UpgradeSectionHeader(
    title: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    iconTint: Color = Color.Unspecified,
    leading: (@Composable () -> Unit)? = null,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        if (leading != null) {
            leading()
        } else {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (iconTint == Color.Unspecified) MaterialTheme.colorScheme.primary else iconTint,
            )
        }
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
        )
    }
}

@Composable
internal fun UpgradeSectionBody(
    text: String,
    modifier: Modifier = Modifier,
) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier.fillMaxWidth(),
    )
}
