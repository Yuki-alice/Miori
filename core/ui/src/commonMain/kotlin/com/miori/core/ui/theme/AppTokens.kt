package com.miori.core.ui.theme

import androidx.compose.ui.unit.dp

/**
 * Shared spacing ladder, including intermediate steps used by existing Miuix layouts.
 */
object AppSpacing {
    val none = 0.dp
    val hairline = 1.dp

    /** Hairline separation, badge inner padding. */
    val xxs = 2.dp

    val subtle = 3.dp

    /** Tight icon-to-label gap. */
    val xs = 4.dp
    val close = 5.dp

    val compact = 6.dp
    val narrow = 7.dp

    /** Default inline gap between sibling elements. */
    val s = 8.dp
    val interItem = 9.dp

    val tight = 10.dp

    /** Card inner margin and list row gap. */
    val m = 12.dp

    val inset = 14.dp

    /** Page horizontal inset and card content padding. */
    val l = 16.dp

    val roomy = 18.dp

    /** Generous section padding. */
    val xl = 20.dp

    /** Gap between distinct sections. */
    val xxl = 24.dp

    val section = 28.dp

    /** Page bottom breathing room. */
    val xxxl = 32.dp
    val emptyStateCompact = 36.dp
    val emptyState = 40.dp
}

/**
 * Corner radius ladder. Cover art keeps its own dedicated step so the shelf grid reads as one
 * family even when other surfaces change.
 */
object AppRadius {
    val square = 0.dp
    val indicator = 2.dp
    val progress = 3.dp
    val chart = 4.dp
    val sourceGlyph = 4.5.dp

    /** Overlay pill badges drawn on top of cover art. */
    val badge = 6.dp

    val thumbnail = 8.dp

    /** Filter chips and small thumbnails. */
    val chip = 10.dp

    val action = 12.dp

    /** Inline banners and compact list cards. */
    val compactRow = 14.dp

    /** Grouped list and settings rows. */
    val row = 16.dp

    val panel = 20.dp
    val themeTile = 26.dp
    val navigationPill = 22.dp
    val navigationCapsule = 32.dp

    /** Media cover art (shared by every grid and carousel). */
    val cover = 9.dp
}

/** Border weights for outlines and selection feedback. */
object AppStroke {
    val subtle = 0.5.dp
    val standard = 1.dp
    val emphasis = 1.5.dp
    val selected = 2.dp
}

/** Shared glyph sizes and minimum dimensions for interactive controls. */
object AppSize {
    val statusDot = 6.dp
    val statusGlyph = 10.dp
    val badgeIcon = 12.dp
    val checkIcon = 13.dp
    val captionIcon = 14.dp
    val inlineIcon = 16.dp
    val smallIcon = 18.dp
    val actionIcon = 20.dp
    val railIcon = 22.dp
    val toolbarIcon = 24.dp
    val emblem = 26.dp
    val largeToolbarIcon = 28.dp
    val prominentIcon = 32.dp
    val progressButton = 34.dp
    val smallControl = 36.dp
    val compactControl = 40.dp
    val touchTarget = 48.dp
    val headerAction = 56.dp
    val chapterRow = 60.dp
    val thumbnailWidth = 54.dp
}

/**
 * Content measure caps for wide viewports. Every screen must cap its scrollable content to one of
 * these tiers and centre it, otherwise a maximised desktop window stretches line lengths and grid
 * columns far past comfortable reading distance.
 */
object AppContentWidth {
    val compactNavigation = 264.dp
    val readerDialog = 360.dp
    val readerSidePanel = 380.dp
    val statusCard = 420.dp
    val chapterMenu = 448.dp
    val bulkActionMenu = 460.dp
    val wideCard = 640.dp

    /** Long-form reading surfaces: settings, stats, storage. */
    val reading = 720.dp

    val profile = 760.dp
    val novelReader = 780.dp
    val settings = 820.dp

    /** Standard list pages. */
    val list = 960.dp

    /** History, updates and downloads. */
    val activityList = 1080.dp

    val wideProfile = 1120.dp

    /** Media grids and detail layouts: library, explore, detail. */
    val wide = 1200.dp
    val wideSettings = 1240.dp
}
