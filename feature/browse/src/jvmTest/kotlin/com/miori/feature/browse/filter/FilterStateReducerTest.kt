package com.miori.feature.browse.filter

import com.miori.core.model.FilterDef
import com.miori.core.model.FilterOption
import com.miori.core.model.SortDefault
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class FilterStateReducerTest {

    private val sampleDefs = listOf(
        FilterDef.Header("h1", "Header"),
        FilterDef.Separator("s1"),
        FilterDef.Text("author", "Author", default = ""),
        FilterDef.CheckBox("color", "Color Only", default = false),
        FilterDef.Select(
            id = "status",
            label = "Status",
            options = listOf(FilterOption("all", "All"), FilterOption("ongoing", "Ongoing")),
            default = "all",
        ),
        FilterDef.MultiSelect(
            id = "formats",
            label = "Formats",
            options = listOf(FilterOption("webp", "WebP"), FilterOption("avif", "AVIF")),
            default = emptyList(),
        ),
        FilterDef.Sort(
            id = "sort",
            label = "Sort",
            options = listOf(FilterOption("popular", "Popular"), FilterOption("latest", "Latest")),
            default = SortDefault("popular", ascending = false),
        ),
        FilterDef.Group(
            id = "tags",
            label = "Tags",
            children = listOf(
                FilterDef.TriState("tag_scifi", "Sci-Fi", default = 0),
            ),
        ),
    )

    @Test
    fun `handles all filter types sort toggle and active count`() {
        var state = FilterStateReducer.defaultValues(sampleDefs)
        assertEquals(0, FilterStateReducer.activeFilterCount(sampleDefs, state))

        state = FilterStateReducer.updateText(state, "author", "Vega")
        state = FilterStateReducer.updateCheckBox(state, "color", true)
        state = FilterStateReducer.updateSelect(state, "status", "ongoing")
        state = FilterStateReducer.toggleMultiSelect(state, "formats", "webp")
        state = FilterStateReducer.cycleTriState(state, "tag_scifi")
        assertEquals(1, FilterStateReducer.readTriState(state, (sampleDefs.last() as FilterDef.Group).children.first() as FilterDef.TriState))

        // Cycle again -> exclude (2)
        state = FilterStateReducer.cycleTriState(state, "tag_scifi")
        assertEquals(2, FilterStateReducer.readTriState(state, (sampleDefs.last() as FilterDef.Group).children.first() as FilterDef.TriState))

        // Sort: tapping active option flips ascending
        state = FilterStateReducer.updateSort(state, "sort", "popular")
        val sort1 = FilterStateReducer.readSort(state, sampleDefs[6] as FilterDef.Sort)!!
        assertEquals("popular", sort1.value)
        assertTrue(sort1.ascending)

        // Sort: tapping another option switches value while preserving ascending
        state = FilterStateReducer.updateSort(state, "sort", "latest")
        val sort2 = FilterStateReducer.readSort(state, sampleDefs[6] as FilterDef.Sort)!!
        assertEquals("latest", sort2.value)
        assertTrue(sort2.ascending)

        assertEquals(6, FilterStateReducer.activeFilterCount(sampleDefs, state))
        assertTrue(FilterStateReducer.readCheckBox(state, sampleDefs[3] as FilterDef.CheckBox))
        assertEquals(setOf("webp"), FilterStateReducer.readMultiSelect(state, sampleDefs[5] as FilterDef.MultiSelect))
        state = FilterStateReducer.toggleMultiSelect(state, "formats", "webp")
        assertFalse("webp" in FilterStateReducer.readMultiSelect(state, sampleDefs[5] as FilterDef.MultiSelect))
    }
}
