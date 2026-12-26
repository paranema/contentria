package com.contentria.curation.application.service

import com.contentria.curation.application.provided.CollectGithubTrendsResult
import com.contentria.curation.application.provided.CollectGithubTrendsUseCase
import com.contentria.curation.application.provided.GithubTrendItem
import com.contentria.curation.application.provided.GithubTrendsPage
import com.contentria.curation.application.provided.GithubTrendsQuery
import com.contentria.curation.application.required.FetchedTrendingRepo
import com.contentria.curation.application.required.GithubReadmeFetcher
import com.contentria.curation.application.required.GithubRepoSummaryRepository
import com.contentria.curation.application.required.GithubTrendingEntryRepository
import com.contentria.curation.application.required.GithubTrendingFetcher
import com.contentria.curation.application.required.RepoSummarizer
import com.contentria.curation.application.required.RepoSummaryResult
import com.contentria.curation.application.required.RepoSummaryTarget
import com.contentria.curation.domain.GithubRepoSummary
import com.contentria.curation.domain.GithubTrendingEntry
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Service
import org.springframework.transaction.support.TransactionTemplate
import java.time.Clock
import java.time.Duration
import java.time.LocalDate
import java.time.ZoneId

@Service
class GithubTrendsService(
    private val entryRepository: GithubTrendingEntryRepository,
    private val summaryRepository: GithubRepoSummaryRepository,
    private val trendingFetcher: GithubTrendingFetcher,
    private val readmeFetcher: GithubReadmeFetcher,
    private val summarizer: RepoSummarizer,
    private val transactions: TransactionTemplate,
    private val clock: Clock,
) : GithubTrendsQuery, CollectGithubTrendsUseCase {

    private val log = LoggerFactory.getLogger(javaClass)

    override fun getDailyTrends(date: LocalDate?, language: String?, limit: Int): GithubTrendsPage {
        val availableDates = entryRepository.findDistinctTrendDatesDesc().take(RETENTION_DAYS)
        val resolvedDate = date?.takeIf { it in availableDates } ?: availableDates.firstOrNull()
        if (resolvedDate == null) {
            return GithubTrendsPage(
                trendDate = null,
                hasPreviousDate = false,
                availableDates = emptyList(),
                languages = emptyList(),
                items = emptyList(),
            )
        }

        val allEntries = entryRepository.findByTrendDateOrderByRankAsc(resolvedDate)
        val hasPreviousDate = availableDates.any { it.isBefore(resolvedDate) } ||
            allEntries.any { it.previousRank != null }
        val languages = allEntries.mapNotNull { it.language?.takeIf(String::isNotBlank) }.distinct().sorted()
        val normalizedLanguage = language?.trim()?.takeIf(String::isNotEmpty)
        val clampedLimit = limit.coerceIn(1, MAX_ITEMS)

        val items = allEntries
            .asSequence()
            .filter { entry ->
                normalizedLanguage == null || entry.language.equals(normalizedLanguage, ignoreCase = true)
            }
            .take(clampedLimit)
            .map { entry ->
                GithubTrendItem(
                    rank = entry.rank.toInt(),
                    previousRank = entry.previousRank?.toInt(),
                    repoFullName = entry.repoFullName,
                    repoUrl = entry.repoUrl,
                    description = entry.description,
                    language = entry.language,
                    totalStars = entry.totalStars,
                    starsToday = entry.starsToday,
                    forks = entry.forks,
                    summaryKo = entry.summaryKo,
                    backgroundKo = entry.backgroundKo,
                    problemKo = entry.problemKo,
                    useCases = entry.useCaseList(),
                    tags = entry.tagList(),
                )
            }
            .toList()

        return GithubTrendsPage(
            trendDate = resolvedDate,
            hasPreviousDate = hasPreviousDate,
            availableDates = availableDates,
            languages = languages,
            items = items,
        )
    }

    override fun collectDaily(targetDate: LocalDate?): CollectGithubTrendsResult {
        val now = clock.instant()
        val trendDate = targetDate ?: now.atZone(SEOUL_ZONE).toLocalDate()
        val fetched = trendingFetcher.fetchDailyTrending().take(MAX_ITEMS)

        if (fetched.isEmpty()) {
            log.warn("GitHub Trending HTML parsing returned 0 repositories for {}. Skipping overwrite.", trendDate)
            return CollectGithubTrendsResult(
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
        val previousRankByRepo: Map<String, Short> = previousDate
            ?.let { entryRepository.findByTrendDateOrderByRankAsc(it) }
            ?.associate { it.repoFullName to it.rank }
            ?: emptyMap()

        val cacheCutoff = now.minus(SUMMARY_CACHE_TTL)
        var summarizedCount = 0
        var cachedSummaryCount = 0

        val preparedEntries = fetched.map { repo ->
            val cached = summaryRepository.findByRepoFullName(repo.repoFullName)
                ?.takeIf { !it.summarizedAt.isBefore(cacheCutoff) }

            val summary = if (cached != null) {
                cachedSummaryCount++
                RepoSummaryResult(
                    summaryKo = cached.summaryKo,
                    backgroundKo = cached.backgroundKo,
                    problemKo = cached.problemKo,
                    useCases = cached.useCaseList(),
                    tags = cached.tagList(),
                )
            } else {
                val fresh = summarizeRepoSafely(repo)
                if (fresh != null) {
                    summarizedCount++
                    saveSummaryCache(repo.repoFullName, fresh, now)
                }
                fresh
            }

            GithubTrendingEntry(
                trendDate = trendDate,
                rank = repo.rank.toShort(),
                previousRank = previousRankByRepo[repo.repoFullName],
                repoFullName = repo.repoFullName,
                repoUrl = repo.repoUrl,
                description = repo.description,
                language = repo.language,
                totalStars = repo.totalStars,
                starsToday = repo.starsToday,
                forks = repo.forks,
                summaryKo = summary?.summaryKo,
                backgroundKo = summary?.backgroundKo,
                problemKo = summary?.problemKo,
                useCases = GithubTrendingEntry.serializeUseCases(summary?.useCases ?: emptyList()),
                tags = GithubTrendingEntry.serializeTags(summary?.tags ?: emptyList()),
                createdAt = now,
            )
        }

        val summaryRetentionCutoff = now.minus(Duration.ofDays(RETENTION_DAYS.toLong()))

        // Hibernate는 동일 트랜잭션 내에서 INSERT를 DELETE보다 먼저 플러시할 수 있으므로,
        // 같은 날짜 재수집 시 유니크 제약 충돌을 막기 위해 기존 날짜 스냅샷 삭제를 먼저 커밋합니다.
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
            "Collected {} GitHub trending repos for {} (fresh summaries={}, cached={}, purged={})",
            preparedEntries.size,
            trendDate,
            summarizedCount,
            cachedSummaryCount,
            purgedCount,
        )

        return CollectGithubTrendsResult(
            trendDate = trendDate,
            collectedCount = preparedEntries.size,
            summarizedCount = summarizedCount,
            cachedSummaryCount = cachedSummaryCount,
            purgedEntriesCount = purgedCount,
        )
    }

    private fun summarizeRepoSafely(repo: FetchedTrendingRepo): RepoSummaryResult? =
        try {
            val readme = readmeFetcher.fetchReadmeSnippet(repo.repoFullName, README_MAX_CHARS)
            summarizer.summarize(
                RepoSummaryTarget(
                    repoFullName = repo.repoFullName,
                    description = repo.description,
                    language = repo.language,
                    readmeSnippet = readme,
                )
            )
        } catch (ex: Exception) {
            log.warn("Failed to summarize repository {}: {}", repo.repoFullName, ex.message)
            null
        }

    private fun saveSummaryCache(repoFullName: String, result: RepoSummaryResult, now: java.time.Instant) {
        transactions.executeWithoutResult {
            val existing = summaryRepository.findByRepoFullName(repoFullName)
            if (existing != null) {
                existing.refresh(
                    result.summaryKo,
                    result.backgroundKo,
                    result.problemKo,
                    result.useCases,
                    result.tags,
                    now,
                )
                summaryRepository.save(existing)
            } else {
                summaryRepository.save(
                    GithubRepoSummary(
                        repoFullName = repoFullName,
                        summaryKo = result.summaryKo,
                        backgroundKo = result.backgroundKo,
                        problemKo = result.problemKo,
                        useCases = GithubTrendingEntry.serializeUseCases(result.useCases),
                        tags = GithubTrendingEntry.serializeTags(result.tags),
                        summarizedAt = now,
                    )
                )
            }
        }
    }

    companion object {
        const val MAX_ITEMS = 25
        const val RETENTION_DAYS = 30
        const val README_MAX_CHARS = 3500
        private val SUMMARY_CACHE_TTL: Duration = Duration.ofDays(7)
        private val SEOUL_ZONE: ZoneId = ZoneId.of("Asia/Seoul")
    }
}
