package com.miori.core.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.dp

private data class VectorPathSpec(
    val pathData: String,
    val fillAlpha: Float = 1f,
    val pathFillType: PathFillType = PathFillType.NonZero,
)

private fun buildVectorIcon(
    name: String,
    vararg paths: VectorPathSpec,
    autoMirror: Boolean = false,
): ImageVector = ImageVector.Builder(
    name = name,
    defaultWidth = 24.dp,
    defaultHeight = 24.dp,
    viewportWidth = 24f,
    viewportHeight = 24f,
    autoMirror = autoMirror,
).apply {
    for (spec in paths) {
        addPath(
            pathData = PathParser().parsePathString(spec.pathData).toNodes(),
            pathFillType = spec.pathFillType,
            fill = SolidColor(Color.Black),
            fillAlpha = spec.fillAlpha,
        )
    }
}.build()

/**
 * Centralized cross-platform vector icons aligned with Komikku's icon design.
 *
 * Vector geometries are derived from Google Material Icons and Komikku's
 * `ic_download_chapter_24dp` under the Apache License, Version 2.0, compiled directly
 * into `commonMain` without adding runtime icon-pack dependencies.
 */
object AppIcons {
    val AddFolder: ImageVector by lazy {
        buildVectorIcon(
            name = "AddFolder",
            VectorPathSpec("M20,6h-8l-2,-2L4,4c-1.11,0 -1.99,0.89 -1.99,2L2,18c0,1.11 0.89,2 2,2h16c1.11,0 2,-0.89 2,-2L22,8c0,-1.11 -0.89,-2 -2,-2ZM20,18L4,18L4,6h5.17l2,2L20,8v10ZM12,14h2v2h2v-2h2v-2h-2v-2h-2v2h-2Z"),
        )
    }
    val Back: ImageVector by lazy {
        buildVectorIcon(
            name = "Back",
            VectorPathSpec("M20,11H7.83l5.59,-5.59L12,4l-8,8l8,8l1.41,-1.41L7.83,13H20v-2Z"),
            autoMirror = true,
        )
    }
    val Book: ImageVector by lazy {
        buildVectorIcon(
            name = "Book",
            VectorPathSpec("M4,6L2,6v14c0,1.1 0.9,2 2,2h14v-2L4,20L4,6ZM20,2L8,2c-1.1,0 -2,0.9 -2,2v12c0,1.1 0.9,2 2,2h12c1.1,0 2,-0.9 2,-2L22,4c0,-1.1 -0.9,-2 -2,-2ZM17,4v5l-1,-0.75L15,9L15,4h2ZM20,16L8,16L8,4h5v9l3,-2.25L19,13L19,4h1v12Z"),
        )
    }
    val BookSelected: ImageVector by lazy {
        buildVectorIcon(
            name = "BookSelected",
            VectorPathSpec("M4,6H2v14c0,1.1 0.9,2 2,2h14v-2H4V6Z"),
            VectorPathSpec("M20,2L8,2c-1.1,0 -2,0.9 -2,2v12c0,1.1 0.9,2 2,2h12c1.1,0 2,-0.9 2,-2L22,4c0,-1.1 -0.9,-2 -2,-2ZM20,12l-2.5,-1.5L15,12L15,4h5v8Z"),
        )
    }
    val Bookmark: ImageVector by lazy {
        buildVectorIcon(
            name = "Bookmark",
            VectorPathSpec("M17,3L7,3c-1.1,0 -2,0.9 -2,2v16l7,-3l7,3L19,5c0,-1.1 -0.9,-2 -2,-2ZM17,18l-5,-2.18L7,18L7,5h10v13Z"),
        )
    }
    val Bookmarked: ImageVector by lazy {
        buildVectorIcon(
            name = "Bookmarked",
            VectorPathSpec("M17,3H7c-1.1,0 -1.99,0.9 -1.99,2L5,21l7,-3l7,3V5c0,-1.1 -0.9,-2 -2,-2Z"),
        )
    }
    val Channels: ImageVector by lazy {
        buildVectorIcon(
            name = "Channels",
            VectorPathSpec("M11.99,18.54l-7.37,-5.73L3,14.07l9,7l9,-7l-1.63,-1.27ZM12,16l7.36,-5.73L21,9l-9,-7l-9,7l1.63,1.27L12,16ZM12,4.53L17.74,9L12,13.47L6.26,9L12,4.53Z"),
        )
    }
    val ChevronBackward: ImageVector by lazy {
        buildVectorIcon(
            name = "ChevronBackward",
            VectorPathSpec("M15.41,7.41L14,6l-6,6l6,6l1.41,-1.41L10.83,12l4.58,-4.59Z"),
        )
    }
    val ChevronForward: ImageVector by lazy {
        buildVectorIcon(
            name = "ChevronForward",
            VectorPathSpec("M10,6L8.59,7.41L13.17,12l-4.58,4.59L10,18l6,-6l-6,-6Z"),
        )
    }
    val Close: ImageVector by lazy {
        buildVectorIcon(
            name = "Close",
            VectorPathSpec("M19,6.41L17.59,5L12,10.59L6.41,5L5,6.41L10.59,12L5,17.59L6.41,19L12,13.41L17.59,19L19,17.59L13.41,12L19,6.41Z"),
        )
    }
    val Compass: ImageVector by lazy {
        buildVectorIcon(
            name = "Compass",
            VectorPathSpec("M12,2C6.48,2 2,6.48 2,12s4.48,10 10,10s10,-4.48 10,-10S17.52,2 12,2ZM12,20c-4.41,0 -8,-3.59 -8,-8s3.59,-8 8,-8s8,3.59 8,8s-3.59,8 -8,8ZM6.5,17.5l7.51,-3.49L17.5,6.5L9.99,9.99L6.5,17.5ZM12,10.9c0.61,0 1.1,0.49 1.1,1.1s-0.49,1.1 -1.1,1.1s-1.1,-0.49 -1.1,-1.1s0.49,-1.1 1.1,-1.1Z"),
        )
    }
    val CompassSelected: ImageVector by lazy {
        buildVectorIcon(
            name = "CompassSelected",
            VectorPathSpec("M12,10.9c-0.61,0 -1.1,0.49 -1.1,1.1s0.49,1.1 1.1,1.1c0.61,0 1.1,-0.49 1.1,-1.1s-0.49,-1.1 -1.1,-1.1ZM12,2C6.48,2 2,6.48 2,12s4.48,10 10,10s10,-4.48 10,-10S17.52,2 12,2ZM14.19,14.19L6,18l3.81,-8.19L18,6l-3.81,8.19Z"),
        )
    }
    val Download: ImageVector by lazy {
        buildVectorIcon(
            name = "Download",
            VectorPathSpec("M11.99,2C6.47,2 2,6.48 2,12C2,17.52 6.47,22 11.99,22C17.52,22 22,17.52 22,12C22,6.48 17.52,2 11.99,2zM12,4C16.42,4 20,7.58 20,12C20,16.42 16.42,20 12,20C7.58,20 4,16.42 4,12C4,7.58 7.58,4 12,4z"),
            VectorPathSpec("M18.041,12 L16.976,10.935 12.755,15.149L12.755,5.959L11.245,5.959L11.245,15.149L7.031,10.928 5.959,12l6.041,6.041z"),
        )
    }
    val ExpandLess: ImageVector by lazy {
        buildVectorIcon(
            name = "ExpandLess",
            VectorPathSpec("M7.41,15.41L12,10.83l4.59,4.58L18,14l-6,-6l-6,6l1.41,1.41Z"),
        )
    }
    val ExpandMore: ImageVector by lazy {
        buildVectorIcon(
            name = "ExpandMore",
            VectorPathSpec("M7.41,8.59L12,13.17l4.59,-4.58L18,10l-6,6l-6,-6l1.41,-1.41Z"),
        )
    }
    val Filter: ImageVector by lazy {
        buildVectorIcon(
            name = "Filter",
            VectorPathSpec("M10,18h4v-2h-4v2ZM3,6v2h18L21,6L3,6ZM6,13h12v-2L6,11v2Z"),
        )
    }
    val Folder: ImageVector by lazy {
        buildVectorIcon(
            name = "Folder",
            VectorPathSpec("M9.17,6l2,2H20v10H4V6h5.17M10,4H4c-1.1,0 -1.99,0.9 -1.99,2L2,18c0,1.1 0.9,2 2,2h16c1.1,0 2,-0.9 2,-2V8c0,-1.1 -0.9,-2 -2,-2h-8l-2,-2Z"),
        )
    }
    val GridView: ImageVector by lazy {
        buildVectorIcon(
            name = "GridView",
            VectorPathSpec("M3,3v8h8V3H3ZM9,9H5V5h4V9ZM3,13v8h8v-8H3ZM9,19H5v-4h4V19ZM13,3v8h8V3H13ZM19,9h-4V5h4V9ZM13,13v8h8v-8H13ZM19,19h-4v-4h4V19Z"),
        )
    }
    val Hide: ImageVector by lazy {
        buildVectorIcon(
            name = "Hide",
            VectorPathSpec("M12,6c3.79,0 7.17,2.13 8.82,5.5c-0.59,1.22 -1.42,2.27 -2.41,3.12l1.41,1.41c1.39,-1.23 2.49,-2.77 3.18,-4.53C21.27,7.11 17,4 12,4c-1.27,0 -2.49,0.2 -3.64,0.57l1.65,1.65C10.66,6.09 11.32,6 12,6ZM10.93,7.14L13,9.21c0.57,0.25 1.03,0.71 1.28,1.28l2.07,2.07c0.08,-0.34 0.14,-0.7 0.14,-1.07C16.5,9.01 14.48,7 12,7c-0.37,0 -0.72,0.05 -1.07,0.14ZM2.01,3.87l2.68,2.68C3.06,7.83 1.77,9.53 1,11.5C2.73,15.89 7,19 12,19c1.52,0 2.98,-0.29 4.32,-0.82l3.42,3.42l1.41,-1.41L3.42,2.45L2.01,3.87ZM9.51,11.37l2.61,2.61c-0.04,0.01 -0.08,0.02 -0.12,0.02c-1.38,0 -2.5,-1.12 -2.5,-2.5c0,-0.05 0.01,-0.08 0.01,-0.13ZM6.11,7.97l1.75,1.75c-0.23,0.55 -0.36,1.15 -0.36,1.78c0,2.48 2.02,4.5 4.5,4.5c0.63,0 1.23,-0.13 1.77,-0.36l0.98,0.98c-0.88,0.24 -1.8,0.38 -2.75,0.38c-3.79,0 -7.17,-2.13 -8.82,-5.5c0.7,-1.43 1.72,-2.61 2.93,-3.53Z"),
        )
    }
    val Info: ImageVector by lazy {
        buildVectorIcon(
            name = "Info",
            VectorPathSpec("M11,7h2v2h-2ZM11,11h2v6h-2ZM12,2C6.48,2 2,6.48 2,12s4.48,10 10,10s10,-4.48 10,-10S17.52,2 12,2ZM12,20c-4.41,0 -8,-3.59 -8,-8s3.59,-8 8,-8s8,3.59 8,8s-3.59,8 -8,8Z"),
        )
    }
    val ListView: ImageVector by lazy {
        buildVectorIcon(
            name = "ListView",
            VectorPathSpec("M4,10.5c-0.83,0 -1.5,0.67 -1.5,1.5s0.67,1.5 1.5,1.5s1.5,-0.67 1.5,-1.5s-0.67,-1.5 -1.5,-1.5ZM4,4.5c-0.83,0 -1.5,0.67 -1.5,1.5S3.17,7.5 4,7.5S5.5,6.83 5.5,6S4.83,4.5 4,4.5ZM4,16.5c-0.83,0 -1.5,0.68 -1.5,1.5s0.68,1.5 1.5,1.5s1.5,-0.68 1.5,-1.5s-0.67,-1.5 -1.5,-1.5ZM7,19h14v-2L7,17v2ZM7,13h14v-2L7,11v2ZM7,5v2h14L21,5L7,5Z"),
            autoMirror = true,
        )
    }
    val Messages: ImageVector by lazy {
        buildVectorIcon(
            name = "Messages",
            VectorPathSpec("M20,2L4,2c-1.1,0 -2,0.9 -2,2v18l4,-4h14c1.1,0 2,-0.9 2,-2L22,4c0,-1.1 -0.9,-2 -2,-2ZM20,16L6,16l-2,2L4,4h16v12Z"),
        )
    }
    val More: ImageVector by lazy {
        buildVectorIcon(
            name = "More",
            VectorPathSpec("M12,8c1.1,0 2,-0.9 2,-2s-0.9,-2 -2,-2s-2,0.9 -2,2s0.9,2 2,2ZM12,10c-1.1,0 -2,0.9 -2,2s0.9,2 2,2s2,-0.9 2,-2s-0.9,-2 -2,-2ZM12,16c-1.1,0 -2,0.9 -2,2s0.9,2 2,2s2,-0.9 2,-2s-0.9,-2 -2,-2Z"),
        )
    }
    val Ok: ImageVector by lazy {
        buildVectorIcon(
            name = "Ok",
            VectorPathSpec("M9,16.17L4.83,12l-1.42,1.41L9,19L21,7l-1.41,-1.41L9,16.17Z"),
        )
    }
    val Pause: ImageVector by lazy {
        buildVectorIcon(
            name = "Pause",
            VectorPathSpec("M9,16h2L11,8L9,8v8ZM12,2C6.48,2 2,6.48 2,12s4.48,10 10,10s10,-4.48 10,-10S17.52,2 12,2ZM12,20c-4.41,0 -8,-3.59 -8,-8s3.59,-8 8,-8s8,3.59 8,8s-3.59,8 -8,8ZM13,16h2L15,8h-2v8Z"),
        )
    }
    val Plugin: ImageVector by lazy {
        buildVectorIcon(
            name = "Plugin",
            VectorPathSpec("M10.5,4.5c0.28,0 0.5,0.22 0.5,0.5v2h6v6h2c0.28,0 0.5,0.22 0.5,0.5s-0.22,0.5 -0.5,0.5h-2v6h-2.12c-0.68,-1.75 -2.39,-3 -4.38,-3s-3.7,1.25 -4.38,3H4v-2.12c1.75,-0.68 3,-2.39 3,-4.38c0,-1.99 -1.24,-3.7 -2.99,-4.38L4,7h6V5c0,-0.28 0.22,-0.5 0.5,-0.5m0,-2C9.12,2.5 8,3.62 8,5H4c-1.1,0 -1.99,0.9 -1.99,2v3.8h0.29c1.49,0 2.7,1.21 2.7,2.7s-1.21,2.7 -2.7,2.7H2V20c0,1.1 0.9,2 2,2h3.8v-0.3c0,-1.49 1.21,-2.7 2.7,-2.7s2.7,1.21 2.7,2.7v0.3H17c1.1,0 2,-0.9 2,-2v-4c1.38,0 2.5,-1.12 2.5,-2.5S20.38,11 19,11V7c0,-1.1 -0.9,-2 -2,-2h-4c0,-1.38 -1.12,-2.5 -2.5,-2.5Z"),
        )
    }
    val Profile: ImageVector by lazy {
        buildVectorIcon(
            name = "Profile",
            VectorPathSpec("M12,6c1.1,0 2,0.9 2,2s-0.9,2 -2,2s-2,-0.9 -2,-2s0.9,-2 2,-2m0,10c2.7,0 5.8,1.29 6,2L6,18c0.23,-0.72 3.31,-2 6,-2m0,-12C9.79,4 8,5.79 8,8s1.79,4 4,4s4,-1.79 4,-4s-1.79,-4 -4,-4ZM12,14c-2.67,0 -8,1.34 -8,4v2h16v-2c0,-2.66 -5.33,-4 -8,-4Z"),
        )
    }
    val ProfileSelected: ImageVector by lazy {
        buildVectorIcon(
            name = "ProfileSelected",
            VectorPathSpec("M12,12c2.21,0 4,-1.79 4,-4s-1.79,-4 -4,-4s-4,1.79 -4,4s1.79,4 4,4ZM12,14c-2.67,0 -8,1.34 -8,4v2h16v-2c0,-2.66 -5.33,-4 -8,-4Z"),
        )
    }
    val ReadingRecord: ImageVector by lazy {
        buildVectorIcon(
            name = "ReadingRecord",
            VectorPathSpec("M19.88,18.47c0.44,-0.7 0.7,-1.51 0.7,-2.39c0,-2.49 -2.01,-4.5 -4.5,-4.5s-4.5,2.01 -4.5,4.5s2.01,4.5 4.49,4.5c0.88,0 1.7,-0.26 2.39,-0.7L21.58,23L23,21.58L19.88,18.47ZM16.08,18.58c-1.38,0 -2.5,-1.12 -2.5,-2.5c0,-1.38 1.12,-2.5 2.5,-2.5s2.5,1.12 2.5,2.5C18.58,17.46 17.46,18.58 16.08,18.58ZM15.72,10.08c-0.74,0.02 -1.45,0.18 -2.1,0.45l-0.55,-0.83l-3.8,6.18l-3.01,-3.52l-3.63,5.81L1,17l5,-8l3,3.5L13,6C13,6 15.72,10.08 15.72,10.08ZM18.31,10.58c-0.64,-0.28 -1.33,-0.45 -2.05,-0.49c0,0 5.12,-8.09 5.12,-8.09L23,3.18L18.31,10.58Z"),
        )
    }
    val Recent: ImageVector by lazy {
        buildVectorIcon(
            name = "Recent",
            VectorPathSpec("M13,3c-4.97,0 -9,4.03 -9,9L1,12l3.89,3.89l0.07,0.14L9,12L6,12c0,-3.87 3.13,-7 7,-7s7,3.13 7,7s-3.13,7 -7,7c-1.93,0 -3.68,-0.79 -4.94,-2.06l-1.42,1.42C8.27,19.99 10.51,21 13,21c4.97,0 9,-4.03 9,-9s-4.03,-9 -9,-9ZM12,8v5l4.25,2.52l0.77,-1.28l-3.52,-2.09L13.5,8Z"),
        )
    }
    val Refresh: ImageVector by lazy {
        buildVectorIcon(
            name = "Refresh",
            VectorPathSpec("M17.65,6.35C16.2,4.9 14.21,4 12,4c-4.42,0 -7.99,3.58 -7.99,8s3.57,8 7.99,8c3.73,0 6.84,-2.55 7.73,-6h-2.08c-0.82,2.33 -3.04,4 -5.65,4c-3.31,0 -6,-2.69 -6,-6s2.69,-6 6,-6c1.66,0 3.14,0.69 4.22,1.78L13,11h7V4l-2.35,2.35Z"),
        )
    }
    val Search: ImageVector by lazy {
        buildVectorIcon(
            name = "Search",
            VectorPathSpec("M15.5,14h-0.79l-0.28,-0.27C15.41,12.59 16,11.11 16,9.5C16,5.91 13.09,3 9.5,3S3,5.91 3,9.5S5.91,16 9.5,16c1.61,0 3.09,-0.59 4.23,-1.57l0.27,0.28v0.79l5,4.99L20.49,19l-4.99,-5ZM9.5,14C7.01,14 5,11.99 5,9.5S7.01,5 9.5,5S14,7.01 14,9.5S11.99,14 9.5,14Z"),
        )
    }
    val Settings: ImageVector by lazy {
        buildVectorIcon(
            name = "Settings",
            VectorPathSpec("M19.43,12.98c0.04,-0.32 0.07,-0.64 0.07,-0.98c0,-0.34 -0.03,-0.66 -0.07,-0.98l2.11,-1.65c0.19,-0.15 0.24,-0.42 0.12,-0.64l-2,-3.46c-0.09,-0.16 -0.26,-0.25 -0.44,-0.25c-0.06,0 -0.12,0.01 -0.17,0.03l-2.49,1c-0.52,-0.4 -1.08,-0.73 -1.69,-0.98l-0.38,-2.65C14.46,2.18 14.25,2 14,2h-4c-0.25,0 -0.46,0.18 -0.49,0.42l-0.38,2.65c-0.61,0.25 -1.17,0.59 -1.69,0.98l-2.49,-1c-0.06,-0.02 -0.12,-0.03 -0.18,-0.03c-0.17,0 -0.34,0.09 -0.43,0.25l-2,3.46c-0.13,0.22 -0.07,0.49 0.12,0.64l2.11,1.65c-0.04,0.32 -0.07,0.65 -0.07,0.98c0,0.33 0.03,0.66 0.07,0.98l-2.11,1.65c-0.19,0.15 -0.24,0.42 -0.12,0.64l2,3.46c0.09,0.16 0.26,0.25 0.44,0.25c0.06,0 0.12,-0.01 0.17,-0.03l2.49,-1c0.52,0.4 1.08,0.73 1.69,0.98l0.38,2.65c0.03,0.24 0.24,0.42 0.49,0.42h4c0.25,0 0.46,-0.18 0.49,-0.42l0.38,-2.65c0.61,-0.25 1.17,-0.59 1.69,-0.98l2.49,1c0.06,0.02 0.12,0.03 0.18,0.03c0.17,0 0.34,-0.09 0.43,-0.25l2,-3.46c0.12,-0.22 0.07,-0.49 -0.12,-0.64l-2.11,-1.65ZM17.45,11.27c0.04,0.31 0.05,0.52 0.05,0.73c0,0.21 -0.02,0.43 -0.05,0.73l-0.14,1.13l0.89,0.7l1.08,0.84l-0.7,1.21l-1.27,-0.51l-1.04,-0.42l-0.9,0.68c-0.43,0.32 -0.84,0.56 -1.25,0.73l-1.06,0.43l-0.16,1.13l-0.2,1.35h-1.4l-0.19,-1.35l-0.16,-1.13l-1.06,-0.43c-0.43,-0.18 -0.83,-0.41 -1.23,-0.71l-0.91,-0.7l-1.06,0.43l-1.27,0.51l-0.7,-1.21l1.08,-0.84l0.89,-0.7l-0.14,-1.13c-0.03,-0.31 -0.05,-0.54 -0.05,-0.74s0.02,-0.43 0.05,-0.73l0.14,-1.13l-0.89,-0.7l-1.08,-0.84l0.7,-1.21l1.27,0.51l1.04,0.42l0.9,-0.68c0.43,-0.32 0.84,-0.56 1.25,-0.73l1.06,-0.43l0.16,-1.13l0.2,-1.35h1.39l0.19,1.35l0.16,1.13l1.06,0.43c0.43,0.18 0.83,0.41 1.23,0.71l0.91,0.7l1.06,-0.43l1.27,-0.51l0.7,1.21l-1.07,0.85l-0.89,0.7l0.14,1.13ZM12,8c-2.21,0 -4,1.79 -4,4s1.79,4 4,4s4,-1.79 4,-4s-1.79,-4 -4,-4ZM12,14c-1.1,0 -2,-0.9 -2,-2s0.9,-2 2,-2s2,0.9 2,2s-0.9,2 -2,2Z"),
        )
    }
    val Sort: ImageVector by lazy {
        buildVectorIcon(
            name = "Sort",
            VectorPathSpec("M16,17.01L16,10h-2v7.01h-3L15,21l4,-3.99h-3ZM9,3L5,6.99h3L8,14h2L10,6.99h3L9,3ZM16,17.01L16,10h-2v7.01h-3L15,21l4,-3.99h-3ZM9,3L5,6.99h3L8,14h2L10,6.99h3L9,3Z"),
        )
    }
    val Storage: ImageVector by lazy {
        buildVectorIcon(
            name = "Storage",
            VectorPathSpec("M2,20h20v-4L2,16v4ZM4,17h2v2L4,19v-2ZM2,4v4h20L22,4L2,4ZM6,7L4,7L4,5h2v2ZM2,14h20v-4L2,10v4ZM4,11h2v2L4,13v-2Z"),
        )
    }
    val Store: ImageVector by lazy {
        buildVectorIcon(
            name = "Store",
            VectorPathSpec("M21.9,8.89l-1.05,-4.37c-0.22,-0.9 -1,-1.52 -1.91,-1.52H5.05C4.15,3 3.36,3.63 3.15,4.52L2.1,8.89c-0.24,1.02 -0.02,2.06 0.62,2.88C2.8,11.88 2.91,11.96 3,12.06V19c0,1.1 0.9,2 2,2h14c1.1,0 2,-0.9 2,-2v-6.94c0.09,-0.09 0.2,-0.18 0.28,-0.28C21.92,10.96 22.15,9.91 21.9,8.89ZM18.91,4.99l1.05,4.37c0.1,0.42 0.01,0.84 -0.25,1.17C19.57,10.71 19.27,11 18.77,11c-0.61,0 -1.14,-0.49 -1.21,-1.14L16.98,5L18.91,4.99ZM13,5h1.96l0.54,4.52c0.05,0.39 -0.07,0.78 -0.33,1.07C14.95,10.85 14.63,11 14.22,11C13.55,11 13,10.41 13,9.69V5ZM8.49,9.52L9.04,5H11v4.69C11,10.41 10.45,11 9.71,11c-0.34,0 -0.65,-0.15 -0.89,-0.41C8.57,10.3 8.45,9.91 8.49,9.52ZM4.04,9.36L5.05,5h1.97L6.44,9.86C6.36,10.51 5.84,11 5.23,11c-0.49,0 -0.8,-0.29 -0.93,-0.47C4.03,10.21 3.94,9.78 4.04,9.36ZM5,19v-6.03C5.08,12.98 5.15,13 5.23,13c0.87,0 1.66,-0.36 2.24,-0.95c0.6,0.6 1.4,0.95 2.31,0.95c0.87,0 1.65,-0.36 2.23,-0.93c0.59,0.57 1.39,0.93 2.29,0.93c0.84,0 1.64,-0.35 2.24,-0.95c0.58,0.59 1.37,0.95 2.24,0.95c0.08,0 0.15,-0.02 0.23,-0.03V19H5Z"),
        )
    }
    val Tags: ImageVector by lazy {
        buildVectorIcon(
            name = "Tags",
            VectorPathSpec("M17.63,5.84C17.27,5.33 16.67,5 16,5L5,5.01C3.9,5.01 3,5.9 3,7v10c0,1.1 0.9,1.99 2,1.99L16,19c0.67,0 1.27,-0.33 1.63,-0.84L22,12l-4.37,-6.16ZM16,17H5V7h11l3.55,5L16,17Z"),
            autoMirror = true,
        )
    }
    val Tune: ImageVector by lazy {
        buildVectorIcon(
            name = "Tune",
            VectorPathSpec("M3,17v2h6v-2L3,17ZM3,5v2h10L13,5L3,5ZM13,21v-2h8v-2h-8v-2h-2v6h2ZM7,9v2L3,11v2h4v2h2L9,9L7,9ZM21,13v-2L11,11v2h10ZM15,9h2L17,7h4L21,5h-4L17,3h-2v6Z"),
        )
    }
    val Update: ImageVector by lazy {
        buildVectorIcon(
            name = "Update",
            VectorPathSpec("M11,8v5l4.25,2.52l0.77,-1.28l-3.52,-2.09V8H11ZM21,10V3l-2.64,2.64C16.74,4.01 14.49,3 12,3c-4.97,0 -9,4.03 -9,9s4.03,9 9,9s9,-4.03 9,-9h-2c0,3.86 -3.14,7 -7,7s-7,-3.14 -7,-7s3.14,-7 7,-7c1.93,0 3.68,0.79 4.95,2.05L14,10H21Z"),
        )
    }
    val Waiting: ImageVector by lazy {
        buildVectorIcon(
            name = "Waiting",
            VectorPathSpec("M11.99,2C6.47,2 2,6.48 2,12s4.47,10 9.99,10C17.52,22 22,17.52 22,12S17.52,2 11.99,2ZM12,20c-4.42,0 -8,-3.58 -8,-8s3.58,-8 8,-8s8,3.58 8,8s-3.58,8 -8,8ZM12.5,7L11,7v6l5.25,3.15l0.75,-1.23l-4.5,-2.67Z"),
        )
    }
}
