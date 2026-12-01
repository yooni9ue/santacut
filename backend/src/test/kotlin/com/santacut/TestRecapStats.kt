package com.santacut

import com.santacut.domain.dossier.model.BusiestDay
import com.santacut.domain.dossier.model.DossierStats
import com.santacut.domain.dossier.model.EmojiStats
import com.santacut.domain.dossier.model.EmojiTallies
import com.santacut.domain.dossier.model.EmojiTally
import com.santacut.domain.dossier.model.LaughRun
import com.santacut.domain.dossier.model.LaughStats
import com.santacut.domain.dossier.model.MessageStyle
import com.santacut.domain.dossier.model.PhraseTallies
import com.santacut.domain.dossier.model.PhraseTally
import com.santacut.domain.dossier.model.VolumeStats
import com.santacut.domain.global.config.RecapCopyConfiguration
import com.santacut.domain.roast.model.RecapStatBuilder
import com.santacut.domain.roast.model.RecapStatCopy
import java.nio.file.Files
import java.nio.file.Path

/**
 * 리캡 기록 카드 테스트가 쓰는 실제 문구(recap/stats.json)와 합성 조서 집계. 집계는 실제 사전으로 센 작은 집계의 틀에 값만 바꿔 끼운다.
 * 숫자는 보정 실험의 페르소나(밤 11시 소집러, 평범한 사용자, 말수 적은 사용자)를 본떴다.
 */
object TestRecapStats {
    private val STATS_JSON: Path = Path.of("src/main/resources/recap/stats.json")

    val copy: RecapStatCopy by lazy { RecapCopyConfiguration.readCopy(TestDossiers.mapper, Files.readString(STATS_JSON)) }

    /** 집계 [stats]의 기록 카드 재료. 실제 입버릇 사전과 기준 분포를 쓴다. */
    fun builderOf(stats: DossierStats): RecapStatBuilder {
        val catalog = TestRoasts.dossier
        val refreshed = stats.refreshedBy(catalog.phrases)
        return RecapStatBuilder(refreshed, catalog.metrics.readings(refreshed), catalog.phrases, TestRoasts.catalog.phrase.negative.toSet(), copy)
    }

    private val base: DossierStats by lazy { TestDossiers.tally(TestDossiers.selves(List(BASE_MESSAGES) { "빨리 와 ㅋㅋ" }), TestRoasts.dossier).stats }

    /** 말풍선 3,412개, 밤 11시에 몰리고 새벽 비율이 높으며 'ㄱㄱ'을 남들보다 훨씬 자주 치는 단톡 소집러. */
    val heavy: DossierStats by lazy {
        base.copy(
            volume = VolumeStats(3_412, 3_300, 40_000, 187, BusiestDay(214, 8), 23),
            laugh = LaughStats(4_210, 127.6, LaughRun(37, 7, 2), 40, 1.2),
            emoji = EmojiStats(EmojiTallies(listOf(EmojiTally("😂", 120), EmojiTally("🎄", 40))), 5.0),
            clock = base.clock.copy(hourly = HEAVY_HOURLY, monthly = HEAVY_MONTHLY, weekday = HEAVY_WEEKDAY, peakHour = 23, nightRatio = 0.31, busiestMonth = 8),
            style = MessageStyle(11.0, 0.42, 2.4, 17, 0.12, 0.04, 210),
            words = base.words.copy(phrasesFrequent = HEAVY_PHRASES, phrasesDistinct = PhraseTallies(emptyList())),
        )
    }

    /** 말풍선 900개, 점심시간에 많고 입버릇 1위가 흔한 말('진짜')인 평범한 사용자. 시그니처 멘트는 'ㄱ?'다. */
    val average: DossierStats by lazy {
        base.copy(
            volume = VolumeStats(900, 860, 9_000, 120, BusiestDay(18, 3), 6),
            laugh = LaughStats(500, 58.1, LaughRun(9, 3, 12), 30, 3.5),
            emoji = EmojiStats(EmojiTallies(emptyList()), 2.0),
            clock = base.clock.copy(hourly = AVERAGE_HOURLY, monthly = AVERAGE_MONTHLY, weekday = FLAT_WEEKDAY, peakHour = 12, nightRatio = 0.02, busiestMonth = 3),
            style = MessageStyle(12.0, 0.38, 1.9, 12, 0.13, 0.05, 160),
            words = base.words.copy(phrasesFrequent = AVERAGE_PHRASES, phrasesDistinct = AVERAGE_DISTINCT),
        )
    }

    /** 말풍선 124개, 짧게 치고 '축하해'만 몇 번 쓴 말수 적은 사용자. 시간대 카드(200개)와 최다일 카드(300개)를 만들 수 없다. */
    val quiet: DossierStats by lazy {
        base.copy(
            volume = VolumeStats(124, 120, 700, 41, BusiestDay(9, 5), 2),
            laugh = LaughStats(0, 0.0, null, 0, 0.0),
            emoji = EmojiStats(EmojiTallies(emptyList()), 0.0),
            clock = base.clock.copy(hourly = QUIET_HOURLY, monthly = QUIET_MONTHLY, weekday = QUIET_WEEKDAY, peakHour = 12, nightRatio = 0.0, busiestMonth = 5),
            style = MessageStyle(5.8, 0.62, 1.2, 3, 0.05, 0.01, 14),
            words = base.words.copy(phrasesFrequent = QUIET_PHRASES, phrasesDistinct = PhraseTallies(emptyList()), thanksCount = 0),
        )
    }

    private const val BASE_MESSAGES = 300

    /** 23시 249개가 가장 많고 0~4시가 많다. */
    private val HEAVY_HOURLY = listOf(
        420, 300, 220, 100, 18, 5, 3, 10, 20, 40, 60, 80,
        120, 100, 90, 110, 130, 150, 170, 190, 220, 260, 300, 249 + 100,
    )
    private val HEAVY_MONTHLY = listOf(250, 240, 260, 270, 280, 290, 300, 420, 280, 270, 260, 292)
    private val HEAVY_WEEKDAY = listOf(400, 420, 430, 450, 700, 500, 512)

    private val AVERAGE_HOURLY = listOf(
        5, 2, 0, 0, 0, 0, 0, 10, 30, 50, 70, 80,
        120, 90, 60, 50, 50, 60, 70, 60, 50, 30, 20, 3,
    )
    private val AVERAGE_MONTHLY = listOf(70, 75, 90, 80, 70, 75, 80, 70, 75, 70, 75, 70)
    private val FLAT_WEEKDAY = listOf(130, 128, 129, 128, 130, 127, 128)

    private val QUIET_HOURLY = listOf(
        0, 0, 0, 0, 0, 0, 0, 2, 5, 10, 12, 14,
        25, 18, 8, 6, 5, 5, 4, 4, 3, 2, 1, 0,
    )
    private val QUIET_MONTHLY = listOf(8, 9, 10, 11, 16, 12, 10, 9, 10, 11, 9, 9)
    private val QUIET_WEEKDAY = listOf(15, 16, 30, 16, 17, 15, 15)

    private val HEAVY_PHRASES = PhraseTallies(
        listOf(
            PhraseTally("gogo", "ㄱㄱ", "agree", 141),
            PhraseTally("jinjja", "진짜", "reaction", 31),
            PhraseTally("ok", "ㅇㅋ", "agree", 23),
        ),
    )

    private val AVERAGE_PHRASES = PhraseTallies(
        listOf(
            PhraseTally("jinjja", "진짜", "reaction", 40),
            PhraseTally("oo_2", "ㅇㅇ", "agree", 30),
            PhraseTally("giyeok_q", "ㄱ?", "question", 12),
        ),
    )

    /** 특이도 상위 입버릇. 최소 횟수 max(5, 900/200)을 넘은 말만 담긴다. */
    private val AVERAGE_DISTINCT = PhraseTallies(listOf(PhraseTally("giyeok_q", "ㄱ?", "question", 12)))

    private val QUIET_PHRASES = PhraseTallies(listOf(PhraseTally("chukhahae", "축하해", "polite", 4)))
}
