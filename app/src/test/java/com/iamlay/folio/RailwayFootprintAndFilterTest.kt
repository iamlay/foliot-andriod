package com.iamlay.folio

import com.iamlay.folio.core.models.CardCategory
import com.iamlay.folio.core.models.SampleData
import com.iamlay.folio.core.models.StationPinyinCache
import com.iamlay.folio.features.deck.FolderSortField
import com.iamlay.folio.features.deck.FolderSortOrder
import com.iamlay.folio.features.deck.MovieFolderFilterState
import com.iamlay.folio.features.deck.MovieFolderLiveStats
import com.iamlay.folio.features.deck.StampFilterOption
import com.iamlay.folio.features.deck.TrainFolderFilterState
import com.iamlay.folio.features.deck.TrainFolderLiveStats
import com.iamlay.folio.features.deck.TrainTypeFilterOption
import com.iamlay.folio.features.footprint.RailwayCityNormalizer
import com.iamlay.folio.features.footprint.RailwayFootprintStats
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RailwayFootprintAndFilterTest {

    @Test
    fun cityNormalizer_stripsDirectionalAndCompoundSuffixes() {
        assertEquals("上海", RailwayCityNormalizer.cityName("上海虹桥"))
        assertEquals("上海", RailwayCityNormalizer.cityName("上海虹桥站"))
        assertEquals("北京", RailwayCityNormalizer.cityName("北京南"))
        assertEquals("杭州", RailwayCityNormalizer.cityName("杭州东站"))
        assertEquals("成都", RailwayCityNormalizer.cityName("成都东"))
        assertEquals("苏州", RailwayCityNormalizer.cityName("苏州北"))
    }

    @Test
    fun stationPinyin_resolvesMajorChineseRailwayStations() {
        assertEquals("ShangHaiHongQiao", StationPinyinCache.camelPinyin("上海虹桥"))
        assertEquals("BeiJingNan", StationPinyinCache.camelPinyin("北京南"))
        assertEquals("HangZhouDong", StationPinyinCache.camelPinyin("杭州东"))
    }

    @Test
    fun footprintStats_aggregatesTripsCitiesAndPostmarks() {
        val sampleCards = SampleData.cards(1_735_000_000_000L)
        val stats = RailwayFootprintStats.build(sampleCards, selectedYear = null)

        assertTrue(stats.tripCount >= 2)
        assertTrue(stats.cityCount >= 2)
        assertTrue(stats.totalSpend > 0.0)
        assertTrue(stats.monthlyGroups.isNotEmpty())
    }

    @Test
    fun folderFilters_matchTrainAndMovieSamples() {
        val sampleCards = SampleData.cards(1_735_000_000_000L)
        val trainCards = sampleCards.filter { it.category == CardCategory.TRAIN_TICKET }
        val movieCards = sampleCards.filter { it.category == CardCategory.MOVIE_TICKET }

        val trainStats = TrainFolderLiveStats.build(trainCards)
        assertEquals(trainCards.size, trainStats.count)

        val hsFilter = TrainFolderFilterState(trainType = TrainTypeFilterOption.HIGH_SPEED)
        assertTrue(hsFilter.apply(trainCards, FolderSortField.DATE, FolderSortOrder.DESCENDING).isNotEmpty())

        val movieStats = MovieFolderLiveStats.build(movieCards)
        assertEquals(movieCards.size, movieStats.count)

        val stampedFilter = MovieFolderFilterState(stamp = StampFilterOption.STAMPED)
        val unstampedFilter = MovieFolderFilterState(stamp = StampFilterOption.UNSTAMPED)
        assertEquals(
            movieCards.size,
            stampedFilter.apply(movieCards, FolderSortField.DATE, FolderSortOrder.DESCENDING).size +
                unstampedFilter.apply(movieCards, FolderSortField.DATE, FolderSortOrder.DESCENDING).size
        )
    }
}
