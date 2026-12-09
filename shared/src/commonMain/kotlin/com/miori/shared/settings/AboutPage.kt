package com.miori.shared.settings

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.isSpecified
import com.mikepenz.aboutlibraries.Libs
import com.mikepenz.aboutlibraries.entity.Library
import com.miori.core.database.repository.TopBarBlurStyle
import com.miori.core.ui.components.AppEmptyState
import com.miori.core.ui.components.AppIcons
import com.miori.core.ui.components.AppModalDialog
import com.miori.core.ui.components.appVerticalScroll
import com.miori.core.ui.effect.BlurredBar
import com.miori.core.ui.effect.rememberBarBackdrop
import com.miori.core.ui.theme.AppContentWidth
import com.miori.core.ui.theme.AppRadius
import com.miori.core.ui.theme.AppSize
import com.miori.core.ui.theme.AppSpacing
import com.miori.shared.resources.Res
import com.miori.shared.resources.about_app_name
import com.miori.shared.resources.about_close
import com.miori.shared.resources.about_libraries_unavailable
import com.miori.shared.resources.about_library_license_text_unavailable
import com.miori.shared.resources.about_library_license_unlisted
import com.miori.shared.resources.about_open_license_website
import com.miori.shared.resources.about_project_repository
import com.miori.shared.resources.about_project_repository_host
import com.miori.shared.resources.about_third_party_licenses
import com.miori.shared.resources.about_title
import com.miori.shared.resources.about_version
import com.miori.shared.resources.about_version_unavailable
import com.miori.shared.resources.shell_back
import kotlin.math.cos
import kotlin.math.sin
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.stringResource
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.InfiniteProgressIndicator
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.SmallTopAppBar
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.basic.TopAppBarDefaults
import top.yukonga.miuix.kmp.blur.BlendColorEntry
import top.yukonga.miuix.kmp.blur.BlurBlendMode
import top.yukonga.miuix.kmp.blur.BlurColors
import top.yukonga.miuix.kmp.blur.BlurDefaults
import top.yukonga.miuix.kmp.blur.LayerBackdrop
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.blur.textureBlur
import top.yukonga.miuix.kmp.preference.ArrowPreference
import top.yukonga.miuix.kmp.theme.MiuixTheme

private const val PROJECT_REPOSITORY = "https://github.com/Yuki-alice/Miori"
private const val VERSION_FILE = "files/about-version.txt"
private const val LIBRARIES_FILE = "files/aboutlibraries.json"

internal suspend fun readBundledAppVersion(): String =
    Res.readBytes(VERSION_FILE).decodeToString().trim().also { check(it.isNotEmpty()) }

internal suspend fun readBundledLibraries(): Libs = withContext(Dispatchers.Default) {
    Libs.Builder().withJson(Res.readBytes(LIBRARIES_FILE).decodeToString()).build().also {
        check(it.libraries.isNotEmpty() && it.licenses.isNotEmpty()) {
            "The bundled runtime dependency license inventory is empty"
        }
    }
}

private sealed interface AboutLoad<out T> {
    data object Loading : AboutLoad<Nothing>
    data object Unavailable : AboutLoad<Nothing>
    data class Ready<T>(val result: T) : AboutLoad<T>
}

private suspend fun <T> aboutLoad(block: suspend () -> T): AboutLoad<T> = try {
    AboutLoad.Ready(block())
} catch (cancelled: CancellationException) {
    throw cancelled
} catch (_: Exception) {
    AboutLoad.Unavailable
}

private const val ABOUT_HERO_SPACER = "brand-clearance"
private const val ABOUT_ACTIONS = "about-actions"
private const val ABOUT_VERSION_FADE_END = 0.24f
private val AboutMarkSize = AppSize.headerAction * 2
private val AboutBrandClearance = AppSize.chapterRow + AppSpacing.xxxl
private val AboutShortViewportHeight = AboutMarkSize * 3 + AppSpacing.xxl * 2
private val AboutPaneTitleHeight = TopAppBarDefaults.CollapsedHeight + AppSpacing.inset * 2

/** The brand is a separate surface behind the scrolling panel, not another settings row. */
@Composable
internal fun AboutPage(
    blurStyle: TopBarBlurStyle,
    onBack: () -> Unit,
    onOpenLicenses: () -> Unit,
) {
    val listState = rememberLazyListState()
    val progress = rememberAboutProgress(listState)
    val backdrop = rememberBarBackdrop()
    val colors = MiuixTheme.colorScheme
    val titleAlpha = aboutTitleAlpha(progress())
    Scaffold(
        topBar = {
            BlurredBar(
                backdrop = backdrop.takeIf { titleAlpha > 0f },
                style = blurStyle,
                surfaceColor = colors.surface.copy(alpha = titleAlpha),
            ) {
                SmallTopAppBar(
                    title = if (titleAlpha > 0f) stringResource(Res.string.about_title) else "",
                    titleColor = colors.onSurface.copy(alpha = titleAlpha),
                    color = Color.Transparent,
                    navigationIcon = {
                        IconButton(onClick = onBack) {
                            Icon(AppIcons.Back, contentDescription = stringResource(Res.string.shell_back))
                        }
                    },
                )
            }
        },
    ) { padding ->
        AboutComposition(
            modifier = Modifier.fillMaxSize().appVerticalScroll(),
            contentPadding = padding,
            listState = listState,
            progress = progress,
            backdrop = backdrop,
            onOpenLicenses = onOpenLicenses,
        )
    }
}

@Composable
internal fun AboutSettingsPage(
    modifier: Modifier,
    contentPadding: PaddingValues,
    blurStyle: TopBarBlurStyle,
    onOpenLicenses: () -> Unit,
) {
    val listState = rememberLazyListState()
    AboutComposition(
        modifier = modifier,
        contentPadding = contentPadding,
        listState = listState,
        progress = rememberAboutProgress(listState),
        backdrop = rememberBarBackdrop(),
        onOpenLicenses = onOpenLicenses,
        paneTitleBlurStyle = blurStyle,
    )
}

private fun aboutTitleAlpha(progress: Float): Float = ramp(progress, start = 0.35f, end = 1f)

@Composable
private fun rememberAboutProgress(listState: LazyListState): () -> Float = remember(listState) {
    val progress = derivedStateOf {
        // Read the spacer offset and extent from one layout pass (including during resize).
        val visible = listState.layoutInfo.visibleItemsInfo
        val spacer = visible.firstOrNull { it.key == ABOUT_HERO_SPACER }
        when {
            spacer != null && spacer.size > 0 -> (-spacer.offset.toFloat() / spacer.size).coerceIn(0f, 1f)
            visible.any { it.key == ABOUT_ACTIONS } -> 1f
            else -> 0f
        }
    }
    val readProgress: () -> Float = { progress.value }
    readProgress
}

@Composable
private fun AboutComposition(
    modifier: Modifier,
    contentPadding: PaddingValues,
    listState: LazyListState,
    progress: () -> Float,
    backdrop: LayerBackdrop?,
    onOpenLicenses: () -> Unit,
    paneTitleBlurStyle: TopBarBlurStyle? = null,
) {
    val version by produceState<AboutLoad<String>>(AboutLoad.Loading) { value = aboutLoad { readBundledAppVersion() } }
    val layoutDirection = LocalLayoutDirection.current
    val density = LocalDensity.current
    val palette = MiuixTheme.colorScheme
    val isDark = palette.surface.luminance() < 0.5f
    val brandIsVisible by remember(progress) { derivedStateOf { progress() < 1f } }
    val showMotion = backdrop != null && brandIsVisible
    val phase = if (showMotion) {
        val lightDrift = rememberInfiniteTransition(label = "About color drift")
        lightDrift.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(20_000, easing = LinearEasing)),
            label = "About ambient light",
        )
    } else {
        null
    }
    BoxWithConstraints(Modifier.fillMaxSize().clipToBounds()) {
        val usableHeight = (maxHeight - contentPadding.calculateTopPadding() - contentPadding.calculateBottomPadding())
            .coerceAtLeast(AppSpacing.none)
        val topClearance = (usableHeight * 0.14f).coerceIn(AppSpacing.l, AboutBrandClearance)
        val shortViewport = usableHeight < AboutShortViewportHeight
        val iconExtent = if (shortViewport) AppSize.headerAction + AppSpacing.xl else AboutMarkSize
        var brandHeight by remember { mutableStateOf(iconExtent + AppSize.chapterRow) }
        val brandBottom = topClearance + brandHeight
        val breathingRoom = (usableHeight * 0.17f).coerceIn(AppSpacing.xxl, AppSize.chapterRow * 2 + AppSpacing.s)
        val actionViewportBudget = usableHeight - AppSize.headerAction * 2 - AppSpacing.l
        val firstPanelTop = (brandBottom + breathingRoom).coerceAtMost(actionViewportBudget)
            .coerceAtLeast(brandBottom + AppSpacing.m)
        // Reserve space only above the collapsed card, without adding a band over the initial view.
        val actionsInset = if (paneTitleBlurStyle != null) AboutPaneTitleHeight else AppSpacing.none

        Spacer(
            Modifier.matchParentSize()
                .then(if (backdrop != null) Modifier.layerBackdrop(backdrop) else Modifier)
                .aboutAurora(
                    surface = palette.surface,
                    colors = aboutAmbientColors(palette.primary, isDark),
                    phase = { phase?.value ?: 0f },
                    opacity = { 1f - progress() },
                ),
        )
        AboutBrand(
            version = version,
            iconExtent = iconExtent,
            backdrop = backdrop,
            progress = progress,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .padding(
                    start = contentPadding.calculateStartPadding(layoutDirection) + AppSpacing.l,
                    top = contentPadding.calculateTopPadding() + topClearance,
                    end = contentPadding.calculateEndPadding(layoutDirection) + AppSpacing.l,
                )
                .onSizeChanged { with(density) { brandHeight = it.height.toDp() } },
        )
        LazyColumn(
            modifier = modifier,
            state = listState,
            contentPadding = contentPadding,
            horizontalAlignment = Alignment.CenterHorizontally,
            overscrollEffect = null,
        ) {
            item(key = ABOUT_HERO_SPACER) {
                Spacer(Modifier.height(firstPanelTop - actionsInset))
            }
            item(key = ABOUT_ACTIONS) {
                // Leave enough scroll range for the card to reach the app bar after the brand dissolves.
                Box(
                    Modifier.fillParentMaxHeight().padding(top = actionsInset),
                    contentAlignment = Alignment.TopCenter,
                ) {
                    AboutActionsCard(backdrop = backdrop, onOpenLicenses = onOpenLicenses)
                }
            }
        }
        if (paneTitleBlurStyle != null) {
            AboutPaneScrollTitle(progress, backdrop, paneTitleBlurStyle, Modifier.align(Alignment.TopCenter))
        }
    }
}

@Composable
private fun AboutPaneScrollTitle(
    progress: () -> Float,
    backdrop: LayerBackdrop?,
    blurStyle: TopBarBlurStyle,
    modifier: Modifier = Modifier,
) {
    val visible by remember(progress) { derivedStateOf { aboutTitleAlpha(progress()) > 0f } }
    if (!visible) return

    BlurredBar(
        backdrop = backdrop,
        style = blurStyle,
        modifier = modifier.fillMaxWidth().graphicsLayer { alpha = aboutTitleAlpha(progress()) },
    ) {
        SmallTopAppBar(
            title = stringResource(Res.string.about_title),
            color = Color.Transparent,
            defaultWindowInsetsPadding = false, // The wide detail pane already applies its safe top inset.
            modifier = Modifier
                .testTag("settings-about-scroll-header")
                .semantics { heading() }
                .padding(vertical = AppSpacing.inset)
                .height(TopAppBarDefaults.CollapsedHeight),
        )
    }
}

private fun aboutAmbientColors(accent: Color, dark: Boolean): List<Color> {
    val palette = if (dark) {
        listOf(Color(0xFF5543B8), Color(0xFF286DB7), Color(0xFF833A80), Color(0xFF233260))
    } else {
        listOf(Color(0xFFB6AFF8), Color(0xFFADCDF9), Color(0xFFF2BBD4), Color(0xFFCDD9F8))
    }
    return palette.mapIndexed { index, color -> lerp(color, accent, if (index == 1) 0.22f else 0.06f) }
}

private fun Modifier.aboutAurora(
    surface: Color,
    colors: List<Color>,
    phase: () -> Float,
    opacity: () -> Float,
): Modifier = drawWithCache {
    val field = maxOf(size.width, size.height * 0.78f).coerceAtLeast(1f)
    val glowOrigins = listOf(
        Offset(size.width * 0.05f, size.height * 0.19f),
        Offset(size.width * 0.90f, size.height * 0.39f),
        Offset(size.width * 0.18f, size.height * 0.62f),
        Offset(size.width * 0.68f, size.height * 0.87f),
    )
    val radii = listOf(0.62f, 0.63f, 0.60f, 0.53f).map { it * field }
    val brushes = colors.mapIndexed { index, color ->
        Brush.radialGradient(
            0f to color.copy(alpha = 0.85f),
            0.46f to color.copy(alpha = 0.63f),
            1f to color.copy(alpha = 0f),
            center = glowOrigins[index],
            radius = radii[index],
        )
    }
    onDrawBehind {
        drawRect(surface)
        val strength = opacity()
        if (strength > 0f) {
            val angle = phase() * 6.283185f
            brushes.forEachIndexed { index, brush ->
                val x = cos(angle + index * 1.6f) * field * 0.045f
                val y = sin(angle + index * 1.6f) * field * 0.04f
                translate(x, y) {
                    drawCircle(brush, radius = radii[index], center = glowOrigins[index], alpha = strength)
                }
            }
        }
    }
}

@Composable
private fun AboutActionsCard(backdrop: LayerBackdrop?, onOpenLicenses: () -> Unit) {
    val uriHandler = LocalUriHandler.current
    val colors = MiuixTheme.colorScheme
    val dark = colors.surface.luminance() < 0.5f
    val frosted = if (backdrop != null) {
        Modifier.textureBlur(
            backdrop = backdrop,
            shape = RoundedCornerShape(AppRadius.row),
            blurRadius = 58f,
            noiseCoefficient = BlurDefaults.NoiseCoefficient,
            colors = BlurDefaults.blurColors(
                blendColors = listOf(
                    BlendColorEntry(colors.surfaceContainer.copy(alpha = if (dark) 0.66f else 0.62f), BlurBlendMode.SrcOver),
                ),
            ),
        )
    } else {
        Modifier
    }
    Card(
        modifier = Modifier.widthIn(max = AppContentWidth.wideCard).fillMaxWidth()
            .padding(horizontal = AppSpacing.m)
            .then(frosted),
        cornerRadius = AppRadius.row,
        colors = CardDefaults.defaultColors(
            color = if (backdrop == null) colors.surfaceContainer else Color.Transparent,
            contentColor = colors.onSurfaceContainer,
        ),
    ) {
        ArrowPreference(
            title = stringResource(Res.string.about_project_repository),
            endActions = {
                Text(
                    text = stringResource(Res.string.about_project_repository_host),
                    style = MiuixTheme.textStyles.body2,
                    color = colors.onSurfaceVariantSummary,
                )
            },
            onClick = { uriHandler.openUri(PROJECT_REPOSITORY) },
        )
        ArrowPreference(
            title = stringResource(Res.string.about_third_party_licenses),
            onClick = onOpenLicenses,
        )
    }
}

@Composable
private fun AboutBrand(
    version: AboutLoad<String>,
    iconExtent: Dp,
    backdrop: LayerBackdrop?,
    progress: () -> Float,
    modifier: Modifier = Modifier,
) {
    val scheme = MiuixTheme.colorScheme
    val ink = lerp(scheme.onSurface, scheme.primary, 0.22f)
    val mask = BlurDefaults.blurColors(
        blendColors = listOf(BlendColorEntry(ink.copy(alpha = 0.87f), BlurBlendMode.SrcOver)),
    )
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Icon(
            imageVector = AppIcons.BookSelected,
            contentDescription = null,
            tint = ink,
            modifier = Modifier.size(iconExtent)
                .brandDissolve(progress, start = 0.29f, end = 0.56f)
                .texturedInk(backdrop, mask, AppRadius.themeTile, 128f),
        )
        Text(
            text = stringResource(Res.string.about_app_name),
            style = MiuixTheme.textStyles.title1,
            fontWeight = FontWeight.Bold,
            color = ink,
            modifier = Modifier.padding(top = AppSpacing.s, bottom = AppSpacing.xs)
                .brandDissolve(progress, start = 0.13f, end = 0.43f)
                .texturedInk(backdrop, mask, AppRadius.row, 96f),
        )
        val versionStyle = MiuixTheme.textStyles.footnote1
        val versionHeight = with(LocalDensity.current) {
            (versionStyle.lineHeight.takeIf { it.isSpecified } ?: versionStyle.fontSize * 1.25f).toDp()
        }
        // Retain the measured slot when removing the text so the spacer and scroll progress do not jump.
        Box(Modifier.heightIn(min = maxOf(AppSpacing.xl, versionHeight)), contentAlignment = Alignment.Center) {
            val showVersion by remember(progress) { derivedStateOf { progress() < ABOUT_VERSION_FADE_END } }
            if (showVersion) {
                val versionText = when (version) {
                    AboutLoad.Loading -> null
                    AboutLoad.Unavailable -> stringResource(Res.string.about_version_unavailable)
                    is AboutLoad.Ready -> stringResource(Res.string.about_version, version.result)
                }
                if (versionText != null) {
                    Text(
                        text = versionText,
                        style = versionStyle,
                        color = scheme.onSurfaceVariantSummary,
                        maxLines = 1,
                        modifier = Modifier.brandDissolve(progress, start = 0.03f, end = ABOUT_VERSION_FADE_END),
                    )
                }
            }
        }
    }
}

private fun ramp(value: Float, start: Float, end: Float): Float =
    ((value - start) / (end - start)).coerceIn(0f, 1f)

private fun Modifier.brandDissolve(progress: () -> Float, start: Float, end: Float) = graphicsLayer {
    val fade = ramp(progress(), start, end)
    alpha = 1f - fade
    val scale = 1f - 0.05f * fade
    scaleX = scale
    scaleY = scale
}

private fun Modifier.texturedInk(backdrop: LayerBackdrop?, colors: BlurColors, radius: Dp, blur: Float): Modifier =
    if (backdrop == null) this else textureBlur(
        backdrop = backdrop,
        shape = RoundedCornerShape(radius),
        blurRadius = blur,
        colors = colors,
        contentBlendMode = BlendMode.DstIn,
    )

@Composable
internal fun AboutLibrariesScreen(
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
    scrollBehavior: top.yukonga.miuix.kmp.basic.ScrollBehavior? = null,
    loadLibraries: suspend () -> Libs = ::readBundledLibraries,
) {
    val libraries by produceState<AboutLoad<Libs>>(AboutLoad.Loading, loadLibraries) {
        value = aboutLoad(loadLibraries)
    }
    var selected by remember { mutableStateOf<Library?>(null) }
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = modifier.widthIn(max = AppContentWidth.settings).fillMaxSize().appVerticalScroll(scrollBehavior),
            contentPadding = contentPadding,
            overscrollEffect = null,
            verticalArrangement = Arrangement.spacedBy(AppSpacing.s),
        ) {
            when (val loaded = libraries) {
                AboutLoad.Loading -> item {
                    Box(Modifier.fillMaxWidth().padding(AppSpacing.section), contentAlignment = Alignment.Center) {
                        InfiniteProgressIndicator()
                    }
                }
                AboutLoad.Unavailable -> item {
                    AppEmptyState(title = stringResource(Res.string.about_libraries_unavailable), icon = AppIcons.Info)
                }
                is AboutLoad.Ready -> {
                    val entries = loaded.result.libraries.sortedWith(compareBy({ it.name.lowercase() }, { it.uniqueId }))
                    items(entries, key = { it.uniqueId }, contentType = { "third-party-library" }) { library ->
                        val licenseNames = licenseNamesFor(library)
                        val summary = listOfNotNull(library.artifactVersion, licenseNames).joinToString(" · ")
                        SettingsCard {
                            ArrowPreference(
                                title = library.name,
                                summary = summary,
                                onClick = { selected = library },
                            )
                        }
                    }
                }
            }
        }
    }
    selected?.let { LicenseDetails(library = it, onDismiss = { selected = null }) }
}

@Composable
private fun licenseNamesFor(library: Library): String =
    library.licenses.map { it.name }.distinct().sorted().joinToString(" / ")
        .ifBlank { stringResource(Res.string.about_library_license_unlisted) }

@Composable
private fun LicenseDetails(library: Library, onDismiss: () -> Unit) {
    val uriHandler = LocalUriHandler.current
    AppModalDialog(
        show = true,
        title = library.name,
        summary = listOfNotNull(library.artifactVersion, library.uniqueId).joinToString(" · "),
        onDismissRequest = onDismiss,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(AppSpacing.m)) {
            Column(
                modifier = Modifier.fillMaxWidth().heightIn(max = AppSize.touchTarget * 7).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(AppSpacing.m),
            ) {
                if (library.licenses.isEmpty()) {
                    Text(stringResource(Res.string.about_library_license_unlisted))
                }
                library.licenses.sortedBy { it.name }.forEach { license ->
                    Text(license.name, style = MiuixTheme.textStyles.headline2, fontWeight = FontWeight.Medium)
                    Text(
                        text = license.licenseContent?.takeIf(String::isNotBlank)
                            ?: stringResource(Res.string.about_library_license_text_unavailable),
                        style = MiuixTheme.textStyles.body2,
                    )
                    val url = license.url?.takeIf { it.startsWith("https://", true) || it.startsWith("http://", true) }
                    if (url != null) {
                        TextButton(
                            text = stringResource(Res.string.about_open_license_website),
                            onClick = { uriHandler.openUri(url) },
                        )
                    }
                }
            }
            TextButton(
                text = stringResource(Res.string.about_close),
                modifier = Modifier.fillMaxWidth(),
                onClick = onDismiss,
            )
        }
    }
}
