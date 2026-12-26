package com.contentria.curation.application.service

import com.contentria.curation.application.provided.AssemblyBillItem
import com.contentria.curation.application.provided.AssemblyBillPage
import com.contentria.curation.application.provided.AssemblyBillQuery
import com.contentria.curation.application.provided.CollectAssemblyBillsResult
import com.contentria.curation.application.provided.CollectAssemblyBillsUseCase
import com.contentria.curation.application.required.AssemblyBillEntryRepository
import com.contentria.curation.application.required.AssemblyBillFetcher
import com.contentria.curation.application.required.AssemblyBillReasonFetcher
import com.contentria.curation.application.required.AssemblyBillSummarizer
import com.contentria.curation.application.required.AssemblyBillSummaryRepository
import com.contentria.curation.application.required.AssemblyBillSummaryResult
import com.contentria.curation.application.required.AssemblyBillSummaryTarget
import com.contentria.curation.application.required.FetchedAssemblyBill
import com.contentria.curation.domain.AssemblyBillEntry
import com.contentria.curation.domain.AssemblyBillSummary
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Service
import org.springframework.transaction.support.TransactionTemplate
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

@Service
class AssemblyBillService(
    private val entryRepository: AssemblyBillEntryRepository,
    private val summaryRepository: AssemblyBillSummaryRepository,
    private val billFetcher: AssemblyBillFetcher,
    private val reasonFetcher: AssemblyBillReasonFetcher,
    private val summarizer: AssemblyBillSummarizer,
    private val transactions: TransactionTemplate,
    private val clock: Clock,
) : AssemblyBillQuery, CollectAssemblyBillsUseCase {

    private val log = LoggerFactory.getLogger(javaClass)

    override fun getDailyBills(date: LocalDate?, category: String?, limit: Int): AssemblyBillPage {
        val availableDates = entryRepository.findDistinctTrendDatesDesc().take(RETENTION_DAYS)
        val resolvedDate = date?.takeIf { it in availableDates } ?: availableDates.firstOrNull()
        if (resolvedDate == null) {
            return AssemblyBillPage(
                trendDate = null,
                availableDates = emptyList(),
                categories = emptyList(),
                items = emptyList(),
            )
        }

        val allEntries = entryRepository.findByTrendDateOrderByRankAsc(resolvedDate)
        val presentCategories = allEntries.map { it.category }.toSet()
        val categories = AssemblyBillEntry.ALLOWED_CATEGORIES.filter { it in presentCategories }
        val normalizedCategory = category?.trim()?.takeIf(String::isNotEmpty)
        val clampedLimit = limit.coerceIn(1, MAX_ITEMS)

        val items = allEntries
            .asSequence()
            .filter { entry ->
                normalizedCategory == null || entry.category.equals(normalizedCategory, ignoreCase = true)
            }
            .take(clampedLimit)
            .map { entry ->
                AssemblyBillItem(
                    rank = entry.rank.toInt(),
                    billId = entry.billId,
                    billNo = entry.billNo,
                    billName = entry.billName,
                    easyTitle = entry.easyTitle,
                    proposer = entry.proposer,
                    committee = entry.committee,
                    proposeDate = entry.proposeDate,
                    procResult = entry.procResult,
                    detailUrl = entry.detailUrl,
                    category = entry.category,
                    summaryKo = entry.summaryKo,
                    tags = entry.tagList(),
                )
            }
            .toList()

        return AssemblyBillPage(
            trendDate = resolvedDate,
            availableDates = availableDates,
            categories = categories,
            items = items,
        )
    }

    override fun collectDaily(targetDate: LocalDate?): CollectAssemblyBillsResult {
        val now = clock.instant()
        val trendDate = targetDate ?: now.atZone(SEOUL_ZONE).toLocalDate()
        val fetched = billFetcher.fetchRecentBills(MAX_ITEMS).take(MAX_ITEMS)

        if (fetched.isEmpty()) {
            log.warn("Open Assembly API returned 0 bills for {}. Skipping overwrite.", trendDate)
            return CollectAssemblyBillsResult(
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

        val preparedEntries = fetched.mapIndexed { index, bill ->
            val cached = summaryRepository.findByBillId(bill.billId)
                ?.takeIf { !it.summarizedAt.isBefore(cacheCutoff) }

            val summary = if (cached != null) {
                cachedSummaryCount++
                AssemblyBillSummaryResult(
                    easyTitle = cached.easyTitle,
                    summaryKo = cached.summaryKo,
                    category = cached.category,
                    tags = cached.tagList(),
                )
            } else {
                val fresh = summarizeSafely(bill)
                if (fresh != null) {
                    summarizedCount++
                    saveSummaryCache(bill.billId, fresh, now)
                }
                fresh
            }

            AssemblyBillEntry(
                trendDate = trendDate,
                rank = (index + 1).toShort(),
                billId = bill.billId,
                billNo = bill.billNo,
                billName = bill.billName,
                easyTitle = summary?.easyTitle,
                proposer = bill.proposer,
                committee = bill.committee,
                proposeDate = bill.proposeDate,
                procResult = bill.procResult,
                detailUrl = bill.detailUrl,
                category = AssemblyBillEntry.normalizeCategory(summary?.category),
                summaryKo = summary?.summaryKo,
                tags = AssemblyBillEntry.serializeTags(summary?.tags ?: emptyList()),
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
            "Collected {} assembly bills for {} (fresh summaries={}, cached={}, purged={})",
            preparedEntries.size,
            trendDate,
            summarizedCount,
            cachedSummaryCount,
            purgedCount,
        )

        return CollectAssemblyBillsResult(
            trendDate = trendDate,
            collectedCount = preparedEntries.size,
            summarizedCount = summarizedCount,
            cachedSummaryCount = cachedSummaryCount,
            purgedEntriesCount = purgedCount,
        )
    }

    private fun summarizeSafely(bill: FetchedAssemblyBill): AssemblyBillSummaryResult? =
        try {
            val reasonSnippet = reasonFetcher.fetchReasonSnippet(bill.detailUrl)
            summarizer.summarize(
                AssemblyBillSummaryTarget(
                    billName = bill.billName,
                    proposer = bill.proposer,
                    committee = bill.committee,
                    reasonSnippet = reasonSnippet,
                )
            )
        } catch (ex: Exception) {
            log.warn("Failed to summarize assembly bill {}: {}", bill.billId, ex.message)
            null
        }

    private fun saveSummaryCache(billId: String, result: AssemblyBillSummaryResult, now: Instant) {
        transactions.executeWithoutResult {
            val existing = summaryRepository.findByBillId(billId)
            if (existing != null) {
                existing.refresh(result.easyTitle, result.summaryKo, result.category, result.tags, now)
                summaryRepository.save(existing)
            } else {
                summaryRepository.save(
                    AssemblyBillSummary(
                        billId = billId,
                        easyTitle = result.easyTitle,
                        summaryKo = result.summaryKo,
                        category = AssemblyBillEntry.normalizeCategory(result.category),
                        tags = AssemblyBillEntry.serializeTags(result.tags),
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
