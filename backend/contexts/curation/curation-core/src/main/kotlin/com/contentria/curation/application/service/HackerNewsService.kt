package com.contentria.curation.application.service

import com.contentria.curation.application.provided.CollectHackerNewsResult
import com.contentria.curation.application.provided.CollectHackerNewsUseCase
import com.contentria.curation.application.provided.HackerNewsItem
import com.contentria.curation.application.provided.HackerNewsPage
import com.contentria.curation.application.provided.HackerNewsQuery
import com.contentria.curation.application.required.ArticleMetaFetcher
import com.contentria.curation.application.required.FetchedHackerNewsStory
import com.contentria.curation.application.required.HackerNewsEntryRepository
import com.contentria.curation.application.required.HackerNewsFetcher
import com.contentria.curation.application.required.HackerNewsSummaryRepository
import com.contentria.curation.application.required.NewsSummarizer
import com.contentria.curation.application.required.NewsSummaryResult
import com.contentria.curation.application.required.NewsSummaryTarget
import com.contentria.curation.domain.HackerNewsEntry
import com.contentria.curation.domain.HackerNewsSummary
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Service
import org.springframework.transaction.support.TransactionTemplate
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

@Service
class HackerNewsService(
    private val entryRepository: HackerNewsEntryRepository,
    private val summaryRepository: HackerNewsSummaryRepository,
    private val newsFetcher: HackerNewsFetcher,
    private val articleMetaFetcher: ArticleMetaFetcher,
    private val summarizer: NewsSummarizer,
    private val transactions: TransactionTemplate,
    private val clock: Clock,
) : HackerNewsQuery, CollectHackerNewsUseCase {

    private val log = LoggerFactory.getLogger(javaClass)

    override fun getDailyNews(date: LocalDate?, category: String?, limit: Int): HackerNewsPage {
        val availableDates = entryRepository.findDistinctTrendDatesDesc().take(RETENTION_DAYS)
        val resolvedDate = date?.takeIf { it in availableDates } ?: availableDates.firstOrNull()
        if (resolvedDate == null) {
            return HackerNewsPage(
                trendDate = null,
                hasPreviousDate = false,
                availableDates = emptyList(),
                categories = emptyList(),
                items = emptyList(),
            )
        }

        val allEntries = entryRepository.findByTrendDateOrderByRankAsc(resolvedDate)
        val hasPreviousDate = availableDates.any { it.isBefore(resolvedDate) } ||
            allEntries.any { it.previousRank != null }
        val presentCategories = allEntries.map { it.category }.toSet()
        val categories = HackerNewsEntry.ALLOWED_CATEGORIES.filter { it in presentCategories }
        val normalizedCategory = category?.trim()?.takeIf(String::isNotEmpty)
        val clampedLimit = limit.coerceIn(1, MAX_ITEMS)

        val items = allEntries
            .asSequence()
            .filter { entry ->
                normalizedCategory == null || entry.category.equals(normalizedCategory, ignoreCase = true)
            }
            .take(clampedLimit)
            .map { entry ->
                HackerNewsItem(
                    rank = entry.rank.toInt(),
                    previousRank = entry.previousRank?.toInt(),
                    hnItemId = entry.hnItemId,
                    titleEn = entry.titleEn,
                    titleKo = entry.titleKo,
                    articleUrl = entry.articleUrl,
                    sourceDomain = entry.sourceDomain,
                    hnUrl = entry.hnUrl,
                    score = entry.score,
                    commentCount = entry.commentCount,
                    category = entry.category,
                    summaryKo = entry.summaryKo,
                    tags = entry.tagList(),
                    postedAt = entry.postedAt,
                )
            }
            .toList()

        return HackerNewsPage(
            trendDate = resolvedDate,
            hasPreviousDate = hasPreviousDate,
            availableDates = availableDates,
            categories = categories,
            items = items,
        )
    }

    override fun collectDaily(targetDate: LocalDate?): CollectHackerNewsResult {
        val now = clock.instant()
        val trendDate = targetDate ?: now.atZone(SEOUL_ZONE).toLocalDate()
        val fetched = newsFetcher.fetchTopStories(MAX_ITEMS).take(MAX_ITEMS)

        if (fetched.isEmpty()) {
            log.warn("Hacker News API returned 0 stories for {}. Skipping overwrite.", trendDate)
            return CollectHackerNewsResult(
                trendDate = trendDate,
                collectedCount = 0,
                summarizedCount = 0,
                cachedSummaryCount = 0,
                purgedEntriesCount = 0,
            )
        }

        val retentionCutoffDate = trendDate.minusDays(RETENTION_DAYS.toLong())
        val previousDate = entryRepository.findDistinctTrendDatesDesc()
            .firstOrNull { it.isBefore(trendDate) && !it.isBefore(retentionCutoffDate) }
        val previousRankByItemId: Map<Long, Short> = previousDate
            ?.let { entryRepository.findByTrendDateOrderByRankAsc(it) }
            ?.associate { it.hnItemId to it.rank }
            ?: emptyMap()

        val cacheCutoff = now.minus(SUMMARY_CACHE_TTL)
        var summarizedCount = 0
        var cachedSummaryCount = 0

        val preparedEntries = fetched.map { story ->
            val cached = summaryRepository.findByHnItemId(story.hnItemId)
                ?.takeIf { !it.summarizedAt.isBefore(cacheCutoff) }

            val summary = if (cached != null) {
                cachedSummaryCount++
                NewsSummaryResult(
                    titleKo = cached.titleKo,
                    summaryKo = cached.summaryKo,
                    category = cached.category,
                    tags = cached.tagList(),
                )
            } else {
                val fresh = summarizeStorySafely(story)
                if (fresh != null) {
                    summarizedCount++
                    saveSummaryCache(story.hnItemId, fresh, now)
                }
                fresh
            }

            HackerNewsEntry(
                trendDate = trendDate,
                rank = story.rank.toShort(),
                previousRank = previousRankByItemId[story.hnItemId],
                hnItemId = story.hnItemId,
                titleEn = story.titleEn,
                titleKo = summary?.titleKo,
                articleUrl = story.articleUrl,
                sourceDomain = story.sourceDomain,
                hnUrl = story.hnUrl,
                score = story.score,
                commentCount = story.commentCount,
                category = HackerNewsEntry.normalizeCategory(summary?.category),
                summaryKo = summary?.summaryKo,
                tags = HackerNewsEntry.serializeTags(summary?.tags ?: emptyList()),
                postedAt = story.postedAt,
                createdAt = now,
            )
        }

        val summaryRetentionCutoff = now.minus(Duration.ofDays(RETENTION_DAYS.toLong()))

        // 동일 날짜 재수집 시 Hibernate의 INSERT-before-DELETE 플러시로 인한 유니크 제약 충돌을 방지합니다.
        transactions.executeWithoutResult {
            entryRepository.deleteByTrendDate(trendDate)
        }

        val purgedCount = transactions.execute {
            entryRepository.saveAll(preparedEntries)
            val removedEntries = entryRepository.deleteByTrendDateBefore(retentionCutoffDate).toInt()
            summaryRepository.deleteBySummarizedAtBefore(summaryRetentionCutoff)
            removedEntries
        }

        log.info(
            "Collected {} Hacker News stories for {} (fresh summaries={}, cached={}, purged={})",
            preparedEntries.size,
            trendDate,
            summarizedCount,
            cachedSummaryCount,
            purgedCount,
        )

        return CollectHackerNewsResult(
            trendDate = trendDate,
            collectedCount = preparedEntries.size,
            summarizedCount = summarizedCount,
            cachedSummaryCount = cachedSummaryCount,
            purgedEntriesCount = purgedCount,
        )
    }

    private fun summarizeStorySafely(story: FetchedHackerNewsStory): NewsSummaryResult? =
        try {
            val metaDescription = if (story.articleUrl != story.hnUrl) {
                articleMetaFetcher.fetchMetaDescription(story.articleUrl)
            } else {
                null
            }
            summarizer.summarize(
                NewsSummaryTarget(
                    titleEn = story.titleEn,
                    sourceDomain = story.sourceDomain,
                    metaDescription = metaDescription,
                )
            )
        } catch (ex: Exception) {
            log.warn("Failed to summarize Hacker News story {}: {}", story.hnItemId, ex.message)
            null
        }

    private fun saveSummaryCache(hnItemId: Long, result: NewsSummaryResult, now: Instant) {
        transactions.executeWithoutResult {
            val existing = summaryRepository.findByHnItemId(hnItemId)
            if (existing != null) {
                existing.refresh(result.titleKo, result.summaryKo, result.category, result.tags, now)
                summaryRepository.save(existing)
            } else {
                summaryRepository.save(
                    HackerNewsSummary(
                        hnItemId = hnItemId,
                        titleKo = result.titleKo,
                        summaryKo = result.summaryKo,
                        category = HackerNewsEntry.normalizeCategory(result.category),
                        tags = HackerNewsEntry.serializeTags(result.tags),
                        summarizedAt = now,
                    )
                )
            }
        }
    }

    companion object {
        const val MAX_ITEMS = 20
        const val RETENTION_DAYS = 30
        private val SUMMARY_CACHE_TTL: Duration = Duration.ofDays(7)
        private val SEOUL_ZONE: ZoneId = ZoneId.of("Asia/Seoul")
    }
}
