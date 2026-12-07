package com.miori.core.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.Add
import top.yukonga.miuix.kmp.icon.symbol.AddFolder
import top.yukonga.miuix.kmp.icon.symbol.Back
import top.yukonga.miuix.kmp.icon.symbol.ChevronBackward
import top.yukonga.miuix.kmp.icon.symbol.ChevronForward
import top.yukonga.miuix.kmp.icon.symbol.Close1
import top.yukonga.miuix.kmp.icon.symbol.Contacts
import top.yukonga.miuix.kmp.icon.symbol.ContactsBook
import top.yukonga.miuix.kmp.icon.symbol.Download
import top.yukonga.miuix.kmp.icon.symbol.Filter
import top.yukonga.miuix.kmp.icon.symbol.Folder
import top.yukonga.miuix.kmp.icon.symbol.Hide
import top.yukonga.miuix.kmp.icon.symbol.HomeScreen
import top.yukonga.miuix.kmp.icon.symbol.Image
import top.yukonga.miuix.kmp.icon.symbol.Info
import top.yukonga.miuix.kmp.icon.symbol.ListView
import top.yukonga.miuix.kmp.icon.symbol.Messages
import top.yukonga.miuix.kmp.icon.symbol.More
import top.yukonga.miuix.kmp.icon.symbol.Ok
import top.yukonga.miuix.kmp.icon.symbol.Play
import top.yukonga.miuix.kmp.icon.symbol.Recent
import top.yukonga.miuix.kmp.icon.symbol.Refresh
import top.yukonga.miuix.kmp.icon.symbol.Search
import top.yukonga.miuix.kmp.icon.symbol.Settings
import top.yukonga.miuix.kmp.icon.symbol.Sort1
import top.yukonga.miuix.kmp.icon.symbol.Tune
import top.yukonga.miuix.kmp.symbol.SymbolWeights
import top.yukonga.miuix.kmp.symbol.toImageVector

/**
 * Centralized crisp vector icons backed by `miuix-icons-symbol` (`SymbolWeights.Regular` default,
 * `SymbolWeights.Demibold` for active/selected navigation emphasis) and domain-specific vectors.
 */
object AppIcons {
    val Add: ImageVector by lazy { MiuixIcons.Symbol.Add.toImageVector(weight = SymbolWeights.Regular) }
    val AddFolder: ImageVector by lazy { MiuixIcons.Symbol.AddFolder.toImageVector(weight = SymbolWeights.Regular) }
    val Back: ImageVector by lazy { MiuixIcons.Symbol.Back.toImageVector(weight = SymbolWeights.Regular) }
    val ChevronBackward: ImageVector by lazy { MiuixIcons.Symbol.ChevronBackward.toImageVector(weight = SymbolWeights.Regular) }
    val ChevronForward: ImageVector by lazy { MiuixIcons.Symbol.ChevronForward.toImageVector(weight = SymbolWeights.Regular) }
    val Close: ImageVector by lazy { MiuixIcons.Symbol.Close1.toImageVector(weight = SymbolWeights.Regular) }
    val Contacts: ImageVector by lazy { MiuixIcons.Symbol.Contacts.toImageVector(weight = SymbolWeights.Regular) }
    val ContactsBook: ImageVector by lazy { MiuixIcons.Symbol.ContactsBook.toImageVector(weight = SymbolWeights.Regular) }
    val Download: ImageVector by lazy { MiuixIcons.Symbol.Download.toImageVector(weight = SymbolWeights.Regular) }
    val Filter: ImageVector by lazy { MiuixIcons.Symbol.Filter.toImageVector(weight = SymbolWeights.Regular) }
    val Folder: ImageVector by lazy { MiuixIcons.Symbol.Folder.toImageVector(weight = SymbolWeights.Regular) }
    val Hide: ImageVector by lazy { MiuixIcons.Symbol.Hide.toImageVector(weight = SymbolWeights.Regular) }
    val Home: ImageVector by lazy { MiuixIcons.Symbol.HomeScreen.toImageVector(weight = SymbolWeights.Regular) }
    val Image: ImageVector by lazy { MiuixIcons.Symbol.Image.toImageVector(weight = SymbolWeights.Regular) }
    val Info: ImageVector by lazy { MiuixIcons.Symbol.Info.toImageVector(weight = SymbolWeights.Regular) }
    val ListView: ImageVector by lazy { MiuixIcons.Symbol.ListView.toImageVector(weight = SymbolWeights.Regular) }
    val Messages: ImageVector by lazy { MiuixIcons.Symbol.Messages.toImageVector(weight = SymbolWeights.Regular) }
    val More: ImageVector by lazy { MiuixIcons.Symbol.More.toImageVector(weight = SymbolWeights.Regular) }
    val Ok: ImageVector by lazy { MiuixIcons.Symbol.Ok.toImageVector(weight = SymbolWeights.Regular) }
    val Play: ImageVector by lazy { MiuixIcons.Symbol.Play.toImageVector(weight = SymbolWeights.Regular) }
    val Recent: ImageVector by lazy { MiuixIcons.Symbol.Recent.toImageVector(weight = SymbolWeights.Regular) }
    val Refresh: ImageVector by lazy { MiuixIcons.Symbol.Refresh.toImageVector(weight = SymbolWeights.Regular) }
    val Search: ImageVector by lazy { MiuixIcons.Symbol.Search.toImageVector(weight = SymbolWeights.Regular) }
    val Settings: ImageVector by lazy { MiuixIcons.Symbol.Settings.toImageVector(weight = SymbolWeights.Regular) }
    val Sort: ImageVector by lazy { MiuixIcons.Symbol.Sort1.toImageVector(weight = SymbolWeights.Regular) }
    val Tune: ImageVector by lazy { MiuixIcons.Symbol.Tune.toImageVector(weight = SymbolWeights.Regular) }

    val HomeSelected: ImageVector by lazy { MiuixIcons.Symbol.HomeScreen.toImageVector(weight = SymbolWeights.Demibold) }
    val ContactsSelected: ImageVector by lazy { MiuixIcons.Symbol.Contacts.toImageVector(weight = SymbolWeights.Demibold) }
    val SettingsSelected: ImageVector by lazy { MiuixIcons.Symbol.Settings.toImageVector(weight = SymbolWeights.Demibold) }

    /**
     * Bookshelf icon with standing books to visually distinguish the Library tab from the Profile person icon.
     */
    val LibraryBookshelf: ImageVector by lazy { buildLibraryBookshelfIcon(strokeWidth = 1.9f) }

    val LibraryBookshelfSelected: ImageVector by lazy { buildLibraryBookshelfIcon(strokeWidth = 2.2f) }

    private fun buildLibraryBookshelfIcon(strokeWidth: Float): ImageVector =
        ImageVector.Builder(
            name = "LibraryBookshelf",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
        ).apply {
            val stroke = SolidColor(Color.Black)
            // Left standing book
            path(
                fill = null,
                stroke = stroke,
                strokeLineWidth = strokeWidth,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(4.5f, 5.5f)
                lineTo(8.5f, 5.5f)
                lineTo(8.5f, 18.5f)
                lineTo(4.5f, 18.5f)
                close()
            }
            // Middle standing book
            path(
                fill = null,
                stroke = stroke,
                strokeLineWidth = strokeWidth,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(8.5f, 4.5f)
                lineTo(12.8f, 4.5f)
                lineTo(12.8f, 18.5f)
                lineTo(8.5f, 18.5f)
                close()
            }
            // Right slightly leaning book
            path(
                fill = null,
                stroke = stroke,
                strokeLineWidth = strokeWidth,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(13.8f, 6.2f)
                lineTo(17.7f, 5.2f)
                lineTo(20.6f, 17.6f)
                lineTo(16.7f, 18.5f)
                close()
            }
            // Shelf baseline
            path(
                fill = null,
                stroke = stroke,
                strokeLineWidth = strokeWidth,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(3f, 20.2f)
                lineTo(21f, 20.2f)
            }
        }.build()
}
