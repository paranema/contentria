package com.contentria.curation.application.service

import com.contentria.curation.application.provided.CollectPolicyNewsResult
import com.contentria.curation.application.provided.CollectPolicyNewsUseCase
import com.contentria.curation.application.provided.PolicyNewsItem
import com.contentria.curation.application.provided.PolicyNewsPage
import com.contentria.curation.application.provided.PolicyNewsQuery
import com.contentria.curation.application.required.FetchedPolicyNews
import com.contentria.curation.application.required.PolicyNewsEntryRepository
import com.contentria.curation.application.required.PolicyNewsFetcher
import com.contentria.curation.application.required.PolicyNewsSummarizer
import com.contentria.curation.application.required.PolicyNewsSummaryRepository
import com.contentria.curation.application.required.PolicyNewsSummaryResult
import com.contentria.curation.application.required.PolicyNewsSummaryTarget
import com.contentria.curation.domain.PolicyNewsEntry
import com.contentria.curation.domain.PolicyNewsSummary
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Service
import org.springframework.transaction.support.TransactionTemplate
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

@Service
class PolicyNewsService(
    private val entryRepository: PolicyNewsEntryRepository,
    private val summaryRepository: PolicyNewsSummaryRepository,
    private val policyNewsFetcher: PolicyNewsFetcher,
    private val summarizer: PolicyNewsSummarizer,
    private val transactions: TransactionTemplate,
    private val clock: Clock,
) : PolicyNewsQuery, CollectPolicyNewsUseCase {

    private val log = LoggerFactory.getLogger(javaClass)

    override fun getDailyPolicyNews(date: LocalDate?, category: String?, limit: Int): PolicyNewsPage {
        val availableDates = entryRepository.findDistinctTrendDatesDesc().take(RETENTION_DAYS)
        val resolvedDate = date?.takeIf { it in availableDates } ?: availableDates.firstOrNull()
        if (resolvedDate == null) {
            return PolicyNewsPage(
                trendDate = null,
                availableDates = emptyList(),
                categories = emptyList(),
                items = emptyList(),
            )
        }

        val allEntries = entryRepository.findByTrendDateOrderByRankAsc(resolvedDate)
        val presentCategories = allEntries.map { it.category }.toSet()
        val categories = PolicyNewsEntry.ALLOWED_CATEGORIES.filter { it in presentCategories }
        val normalizedCategory = category?.trim()?.takeIf(String::isNotEmpty)
        val clampedLimit = limit.coerceIn(1, MAX_ITEMS)

        val items = allEntries
            .asSequence()
            .filter { entry ->
                normalizedCategory == null || entry.category.equals(normalizedCategory, ignoreCase = true)
            }
            .take(clampedLimit)
            .map { entry ->
                PolicyNewsItem(
                    rank = entry.rank.toInt(),
                    newsId = entry.newsId,
                    title = entry.title,
                    ministry = entry.ministry,
                    articleUrl = entry.articleUrl,
                    category = entry.category,
                    summaryKo = entry.summaryKo,
                    tags = entry.tagList(),
                    publishedAt = entry.publishedAt,
                )
            }
            .toList()

        return PolicyNewsPage(
            trendDate = resolvedDate,
            availableDates = availableDates,
            categories = categories,
            items = items,
        )
    }

    override fun collectDaily(targetDate: LocalDate?): CollectPolicyNewsResult {
        val now = clock.instant()
        val trendDate = targetDate ?: now.atZone(SEOUL_ZONE).toLocalDate()
        // 오전 7시 20분(KST) 수집 시 전일 발표분과 당일 새벽 발표분을 모두 포괄하도록 전일~당일 구간을 조회합니다.
        val fetched = policyNewsFetcher
            .fetchRecentPolicyNews(startDate = trendDate.minusDays(1), endDate = trendDate, limit = MAX_ITEMS)
            .take(MAX_ITEMS)

        if (fetched.isEmpty()) {
            log.warn("Policy news API returned 0 items for {}. Skipping overwrite.", trendDate)
            return CollectPolicyNewsResult(
                trendDate = trendDate,
                collectedCount = 0,
                summarizedCount = 0,
                cachedSummaryCount = 0,
                purgedEntriesCount = 0,
            )
        }

        val cacheCutoff = now.minus(SUMMARY_CACHE_TTL)
        var summarizedCount = 0
        var cachedSummaryCount = 0

        val preparedEntries = fetched.mapIndexed { index, news ->
            val cached = summaryRepository.findByNewsId(news.newsId)
                ?.takeIf { !it.summarizedAt.isBefore(cacheCutoff) }

            val summary = if (cached != null) {
                cachedSummaryCount++
                PolicyNewsSummaryResult(
                    summaryKo = cached.summaryKo,
                    category = cached.category,
                    tags = cached.tagList(),
                )
            } else {
                val fresh = summarizeSafely(news)
                if (fresh != null) {
                    summarizedCount++
                    saveSummaryCache(news.newsId, fresh, now)
                }
                fresh
            }

            PolicyNewsEntry(
                trendDate = trendDate,
                rank = (index + 1).toShort(),
                newsId = news.newsId,
                title = news.title,
                ministry = news.ministry,
                articleUrl = news.articleUrl,
                category = PolicyNewsEntry.normalizeCategory(summary?.category),
                summaryKo = summary?.summaryKo,
                tags = PolicyNewsEntry.serializeTags(summary?.tags ?: emptyList()),
                publishedAt = news.publishedAt,
                createdAt = now,
            )
        }

        val retentionCutoffDate = trendDate.minusDays(RETENTION_DAYS.toLong())
        val summaryRetentionCutoff = now.minus(Duration.ofDays(RETENTION_DAYS.toLong()))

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
            "Collected {} policy news items for {} (fresh summaries={}, cached={}, purged={})",
            preparedEntries.size,
            trendDate,
            summarizedCount,
            cachedSummaryCount,
            purgedCount,
        )

        return CollectPolicyNewsResult(
            trendDate = trendDate,
            collectedCount = preparedEntries.size,
            summarizedCount = summarizedCount,
            cachedSummaryCount = cachedSummaryCount,
            purgedEntriesCount = purgedCount,
        )
    }

    private fun summarizeSafely(news: FetchedPolicyNews): PolicyNewsSummaryResult? =
        try {
            summarizer.summarize(
                PolicyNewsSummaryTarget(
                    title = news.title,
                    ministry = news.ministry,
                    contentSnippet = news.contentSnippet,
                )
            )
        } catch (ex: Exception) {
            log.warn("Failed to summarize policy news {}: {}", news.newsId, ex.message)
            null
        }

    private fun saveSummaryCache(newsId: String, result: PolicyNewsSummaryResult, now: Instant) {
        transactions.executeWithoutResult {
            val existing = summaryRepository.findByNewsId(newsId)
            if (existing != null) {
                existing.refresh(result.summaryKo, result.category, result.tags, now)
                summaryRepository.save(existing)
            } else {
                summaryRepository.save(
                    PolicyNewsSummary(
                        newsId = newsId,
                        summaryKo = result.summaryKo,
                        category = PolicyNewsEntry.normalizeCategory(result.category),
                        tags = PolicyNewsEntry.serializeTags(result.tags),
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
