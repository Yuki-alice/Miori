package com.miori.core.ui.components

import androidx.compose.ui.graphics.vector.ImageVector
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.Add
import top.yukonga.miuix.kmp.icon.symbol.AddFolder
import top.yukonga.miuix.kmp.icon.symbol.AllSdCardData
import top.yukonga.miuix.kmp.icon.symbol.Back
import top.yukonga.miuix.kmp.icon.symbol.Book
import top.yukonga.miuix.kmp.icon.symbol.Bookmark
import top.yukonga.miuix.kmp.icon.symbol.Bookmarked
import top.yukonga.miuix.kmp.icon.symbol.ChevronBackward
import top.yukonga.miuix.kmp.icon.symbol.ChevronForward
import top.yukonga.miuix.kmp.icon.symbol.Close1
import top.yukonga.miuix.kmp.icon.symbol.Compass
import top.yukonga.miuix.kmp.icon.symbol.DigitalStatistics
import top.yukonga.miuix.kmp.icon.symbol.Download
import top.yukonga.miuix.kmp.icon.symbol.ExpandLess
import top.yukonga.miuix.kmp.icon.symbol.ExpandMore1
import top.yukonga.miuix.kmp.icon.symbol.Filter
import top.yukonga.miuix.kmp.icon.symbol.Folder
import top.yukonga.miuix.kmp.icon.symbol.GridView
import top.yukonga.miuix.kmp.icon.symbol.Hide
import top.yukonga.miuix.kmp.icon.symbol.Image
import top.yukonga.miuix.kmp.icon.symbol.Info
import top.yukonga.miuix.kmp.icon.symbol.Layers
import top.yukonga.miuix.kmp.icon.symbol.ListView
import top.yukonga.miuix.kmp.icon.symbol.Messages
import top.yukonga.miuix.kmp.icon.symbol.More
import top.yukonga.miuix.kmp.icon.symbol.MultiSelect
import top.yukonga.miuix.kmp.icon.symbol.Ok
import top.yukonga.miuix.kmp.icon.symbol.Pause
import top.yukonga.miuix.kmp.icon.symbol.Play
import top.yukonga.miuix.kmp.icon.symbol.Profile
import top.yukonga.miuix.kmp.icon.symbol.Recent
import top.yukonga.miuix.kmp.icon.symbol.Refresh
import top.yukonga.miuix.kmp.icon.symbol.Search
import top.yukonga.miuix.kmp.icon.symbol.Settings
import top.yukonga.miuix.kmp.icon.symbol.Sort1
import top.yukonga.miuix.kmp.icon.symbol.Store
import top.yukonga.miuix.kmp.icon.symbol.Tags
import top.yukonga.miuix.kmp.icon.symbol.Tune
import top.yukonga.miuix.kmp.icon.symbol.Update
import top.yukonga.miuix.kmp.icon.symbol.Waiting
import top.yukonga.miuix.kmp.icon.symbol.Widget
import top.yukonga.miuix.kmp.symbol.SymbolWeights
import top.yukonga.miuix.kmp.symbol.toImageVector

/**
 * Centralized vector icons backed by `miuix-icons-symbol` (`SymbolWeights.Regular` default,
 * `SymbolWeights.Demibold` for active/selected navigation emphasis).
 */
object AppIcons {
    val Add: ImageVector by lazy { MiuixIcons.Symbol.Add.toImageVector(weight = SymbolWeights.Regular) }
    val AddFolder: ImageVector by lazy { MiuixIcons.Symbol.AddFolder.toImageVector(weight = SymbolWeights.Regular) }
    val Back: ImageVector by lazy { MiuixIcons.Symbol.Back.toImageVector(weight = SymbolWeights.Regular) }
    val Book: ImageVector by lazy { MiuixIcons.Symbol.Book.toImageVector(weight = SymbolWeights.Regular) }
    val BookSelected: ImageVector by lazy { MiuixIcons.Symbol.Book.toImageVector(weight = SymbolWeights.Demibold) }
    val Bookmark: ImageVector by lazy { MiuixIcons.Symbol.Bookmark.toImageVector(weight = SymbolWeights.Regular) }
    val Bookmarked: ImageVector by lazy { MiuixIcons.Symbol.Bookmarked.toImageVector(weight = SymbolWeights.Demibold) }
    val Channels: ImageVector by lazy { MiuixIcons.Symbol.Layers.toImageVector(weight = SymbolWeights.Regular) }
    val ChevronBackward: ImageVector by lazy { MiuixIcons.Symbol.ChevronBackward.toImageVector(weight = SymbolWeights.Regular) }
    val ChevronForward: ImageVector by lazy { MiuixIcons.Symbol.ChevronForward.toImageVector(weight = SymbolWeights.Regular) }
    val Close: ImageVector by lazy { MiuixIcons.Symbol.Close1.toImageVector(weight = SymbolWeights.Regular) }
    val Compass: ImageVector by lazy { MiuixIcons.Symbol.Compass.toImageVector(weight = SymbolWeights.Regular) }
    val CompassSelected: ImageVector by lazy { MiuixIcons.Symbol.Compass.toImageVector(weight = SymbolWeights.Demibold) }
    val Download: ImageVector by lazy { MiuixIcons.Symbol.Download.toImageVector(weight = SymbolWeights.Regular) }
    val ExpandLess: ImageVector by lazy { MiuixIcons.Symbol.ExpandLess.toImageVector(weight = SymbolWeights.Regular) }
    val ExpandMore: ImageVector by lazy { MiuixIcons.Symbol.ExpandMore1.toImageVector(weight = SymbolWeights.Regular) }
    val Filter: ImageVector by lazy { MiuixIcons.Symbol.Filter.toImageVector(weight = SymbolWeights.Regular) }
    val Folder: ImageVector by lazy { MiuixIcons.Symbol.Folder.toImageVector(weight = SymbolWeights.Regular) }
    val GridView: ImageVector by lazy { MiuixIcons.Symbol.GridView.toImageVector(weight = SymbolWeights.Regular) }
    val Hide: ImageVector by lazy { MiuixIcons.Symbol.Hide.toImageVector(weight = SymbolWeights.Regular) }
    val Image: ImageVector by lazy { MiuixIcons.Symbol.Image.toImageVector(weight = SymbolWeights.Regular) }
    val Info: ImageVector by lazy { MiuixIcons.Symbol.Info.toImageVector(weight = SymbolWeights.Regular) }
    val ListView: ImageVector by lazy { MiuixIcons.Symbol.ListView.toImageVector(weight = SymbolWeights.Regular) }
    val Messages: ImageVector by lazy { MiuixIcons.Symbol.Messages.toImageVector(weight = SymbolWeights.Regular) }
    val More: ImageVector by lazy { MiuixIcons.Symbol.More.toImageVector(weight = SymbolWeights.Regular) }
    val MultiSelect: ImageVector by lazy { MiuixIcons.Symbol.MultiSelect.toImageVector(weight = SymbolWeights.Regular) }
    val Ok: ImageVector by lazy { MiuixIcons.Symbol.Ok.toImageVector(weight = SymbolWeights.Regular) }
    val Pause: ImageVector by lazy { MiuixIcons.Symbol.Pause.toImageVector(weight = SymbolWeights.Regular) }
    val Play: ImageVector by lazy { MiuixIcons.Symbol.Play.toImageVector(weight = SymbolWeights.Regular) }
    val Plugin: ImageVector by lazy { MiuixIcons.Symbol.Widget.toImageVector(weight = SymbolWeights.Regular) }
    val Profile: ImageVector by lazy { MiuixIcons.Symbol.Profile.toImageVector(weight = SymbolWeights.Regular) }
    val ProfileSelected: ImageVector by lazy { MiuixIcons.Symbol.Profile.toImageVector(weight = SymbolWeights.Demibold) }
    val ReadingRecord: ImageVector by lazy { MiuixIcons.Symbol.DigitalStatistics.toImageVector(weight = SymbolWeights.Regular) }
    val Recent: ImageVector by lazy { MiuixIcons.Symbol.Recent.toImageVector(weight = SymbolWeights.Regular) }
    val Refresh: ImageVector by lazy { MiuixIcons.Symbol.Refresh.toImageVector(weight = SymbolWeights.Regular) }
    val Search: ImageVector by lazy { MiuixIcons.Symbol.Search.toImageVector(weight = SymbolWeights.Regular) }
    val Settings: ImageVector by lazy { MiuixIcons.Symbol.Settings.toImageVector(weight = SymbolWeights.Regular) }
    val Sort: ImageVector by lazy { MiuixIcons.Symbol.Sort1.toImageVector(weight = SymbolWeights.Regular) }
    val Storage: ImageVector by lazy { MiuixIcons.Symbol.AllSdCardData.toImageVector(weight = SymbolWeights.Regular) }
    val Store: ImageVector by lazy { MiuixIcons.Symbol.Store.toImageVector(weight = SymbolWeights.Regular) }
    val Tags: ImageVector by lazy { MiuixIcons.Symbol.Tags.toImageVector(weight = SymbolWeights.Regular) }
    val Tune: ImageVector by lazy { MiuixIcons.Symbol.Tune.toImageVector(weight = SymbolWeights.Regular) }
    val Update: ImageVector by lazy { MiuixIcons.Symbol.Update.toImageVector(weight = SymbolWeights.Regular) }
    val Waiting: ImageVector by lazy { MiuixIcons.Symbol.Waiting.toImageVector(weight = SymbolWeights.Regular) }
}
