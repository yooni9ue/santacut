package com.santacut.infrastructure.global.config

import org.springframework.ai.google.genai.common.GoogleGenAiThinkingLevel
import org.springframework.boot.context.properties.ConfigurationProperties
import java.math.BigDecimal
import java.time.Duration

/**
 * 「팩폭 산타」 작가 호출에 쓰는 Gemini 모델 설정. 채점 모델 설정([ScoreModelProperties])과 따로 둔다.
 *
 * @property model 작가 모델 ID. 비어 있으면 작가를 부르지 않고 서버 대체 문장만 쓴다.
 * @property temperature 생성 온도. 같은 사람에게도 매번 다른 문장이 나오게 높게 둔다.
 * @property maxOutputTokens 호출 한 번의 출력 토큰 상한. 생각 토큰도 이 한도를 함께 쓰므로 넉넉히 둔다(잘림 방지).
 * @property thinkingLevel 생각 수준(MINIMAL, LOW, MEDIUM, HIGH). 비면 모델 기본값이다.
 * @property callTimeout 호출 하나의 시간 상한. 실제 HTTP 상한은 채점과 같은 클라이언트 설정이고, 작업 리스는 둘 중 긴 값으로 잡는다.
 * @property maxRewrites 첫 호출 뒤에 더 부르는 최대 횟수(0~[MAX_REWRITES], 기본 1: 첫 호출과 고쳐 쓰기 한 번으로 카드 단계를 15초 안팎에 끝낸다). 편집 호출([editorEnabled])과 빈 필드 고쳐 쓰기 호출이 이 몫을 함께 쓴다. 호출은 많아야 1 + 이 값이다.
 * @property editorEnabled 첫 호출 뒤 편집 호출을 부르는지(작가 프롬프트 17판). 2026-12-15 오너 결정(속도 우선)으로 기본 끔이다. 켜면 [maxRewrites] 몫을 하나 쓰므로
 *   편집 뒤 고쳐 쓰기까지 하려면 [maxRewrites]를 2로 둔다(호출은 첫 호출, 편집, 고쳐 쓰기 한 번으로 많아야 세 번).
 * @property editorThinkingLevel 편집 호출에만 쓰는 생각 수준(13차, MINIMAL·LOW·MEDIUM·HIGH). 편집이 점검표를 따라 둘째 문장을 다시 쓰게 작가 호출보다 한 단계 높게 둔다.
 *   비면 [thinkingLevel]을 쓴다. 생각 토큰은 출력 단가로 청구된다.
 * @property repairThinkingLevel 좁은 고쳐 쓰기 호출(빈 필드만 맡김)에만 쓰는 생각 수준. 글자 수·베낌·낱말 같은 기계적인 고침이라 낮게 둔다.
 *   비면 [thinkingLevel]을 쓴다. 첫 응답을 읽지 못해 전체를 다시 쓰는 호출은 작가와 같은 [thinkingLevel]이다.
 * @property estimatedOutputTokens 호출 전 비용 예약에 쓰는 호출 한 번의 어림 출력 토큰 수. 작가 프롬프트 15판은 문장 필드마다 후보 두세 개를 받아
 *   14판 실측 출력(약 400토큰)의 세 배 안팎에 JSON 키와 생각 토큰 여유를 더한 값이다. 출력 상한([maxOutputTokens])으로 예약하면 실제 출력의 예닐곱 배를 잡는다.
 *   실제 사용량 기록은 이 값과 상관없이 응답 메타데이터로 한다.
 * @property inputUsdPerMillionTokens 작가 모델 입력 토큰 100만 개 단가(달러). 비용 가드가 작가 호출을 채점과 따로 이 단가로 센다.
 * @property cachedInputUsdPerMillionTokens 작가 모델의 암묵적 캐시 읽기 입력 토큰 100만 개 단가(달러)
 * @property outputUsdPerMillionTokens 작가 모델 출력(답 본문) 토큰 100만 개 단가(달러)
 * @property reportEnabled 채점 뒤 작가와 나란히 장문 보고서 호출(recap-report 프롬프트)을 부르는지. [model]이 비면 함께 꺼진다.
 * @property reportThinkingLevel 장문 보고서 호출의 생각 수준(MINIMAL, LOW, MEDIUM, HIGH). 비면 [thinkingLevel]을 쓴다. 기본 LOW다(이슈 #226: MEDIUM은 절마다 생각 토큰
 *   2,500~3,900개로 한 절이 20~25초 걸려 보고서 지연의 대부분이었다. LOW 호출은 같은 모델에서 생각 토큰 0개, 3~4초였다).
 * @property reportEstimatedOutputTokens 장문 보고서 호출 한 번의 어림 출력 토큰 수(비용 예약). 한글 2,500~4,000자와 생각 토큰 여유다.
 * @property reportMinRemainingUsd 장문 보고서를 부르려면 그 예약 뒤에도 하루·한 달 한도에 남아야 하는 비용(달러). 남은 예산이 이보다 적으면 보고서를 부르지 않아
 *   채점과 카드 작가 몫을 먹지 않는다. 기본 1달러는 보고서(호출 한 번 약 0.1달러) 열 번쯤, 한 달 한도 기본값(9달러)의 약 11%다.
 * @property reportMaxAttempts 장문 보고서 호출을 많아야 몇 번 하는지(1~[MAX_REPORT_ATTEMPTS]). 첫 호출이 실패하거나 응답을 읽지 못하거나 검증에 떨어지면 같은 입력으로
 *   전체를 한 번 더 부른다. 두 번째 호출도 첫 호출처럼 비용을 예약하고, 보고서 대기 상한(리캡 대기 100초) 안에 끝날 것 같을 때만 부른다. 1이면 다시 부르지 않는다.
 * @property reportPolishEnabled 검증을 통과한 장문 보고서를 윤문 호출(recap-report-polish 프롬프트)로 한 번 더 다듬는지. 윤문본도 같은 검증을 통과해야 쓰고,
 *   실패하거나 떨어지거나 리캡 대기 안에 끝나지 않으면 원본을 쓴다.
 * @property reportPolishOnlyWhenTrimmed 참이면 검증이 문장을 뺀 몫(빠진 자리 때문에 글이 끊길 수 있다)만 윤문하고, 뺀 문장이 없는 몫은 원본을 바로 쓴다.
 *   윤문 한 번(3~4초)이 몫마다 보고서 완성 시간에 그대로 더해져서 둔 조건이다(이슈 #226). 거짓이면 예전처럼 통과한 몫을 모두 윤문한다.
 * @property reportPolishTimeout 윤문 호출을 기다리는 최대 시간. 리캡 대기 안에 남은 시간이 더 길어도 이만큼만 기다리고, 넘으면 원본을 쓴다.
 *   느린 윤문 한 번이 보고서 완성을 붙잡지 않게 하는 상한이다(실측 윤문 2.5~3.6초).
 * @property reportPolishThinkingLevel 윤문 호출의 생각 수준(MINIMAL, LOW, MEDIUM, HIGH). 문장만 고치는 일이라 낮게 둔다. 비면 [thinkingLevel]을 쓴다.
 * @property reportParallelEnabled 장문 보고서를 세 묶음(판결, 착한 짓·나쁜 짓, 증거·제언)으로 나눠 동시에 부르고 끝난 묶음부터 저장하는지(recap-report 7판).
 *   묶음마다 다시 부르기와 윤문을 따로 하고, 비용 예약의 어림 출력은 [reportEstimatedOutputTokens]를 묶음 몫으로 나눈다. 끄면 예전처럼 보고서 전체를 한 번에 부른다
 *   (7판 프롬프트에 여섯 절을 모두 쓰라고 넘긴다).
 * @property reportGrouping 나눠 쓸 때 묶음을 나누는 방식([REPORT_GROUPINGS] 중 하나, 도메인의 ReportGrouping 이름). 기본 SECTION은 절마다 따로 여섯 번 동시에 부르고(가장 느린 호출이 짧아 보고서가 빨리 찬다),
 *   TRIO는 예전 세 묶음(판결·채점, 착한 짓·나쁜 짓, 증거·제언)으로 부른다. [reportParallelEnabled]가 거짓이면 보지 않는다.
 * @property thinkingUsdPerMillionTokens 작가 모델 생각 토큰 100만 개 단가(달러). Gemini는 생각 토큰을 출력 단가로 청구한다.
 */
@ConfigurationProperties(prefix = "santacut.ai.roast")
data class RoastModelProperties(
    val model: String = DEFAULT_MODEL,
    val temperature: Double = DEFAULT_TEMPERATURE,
    val maxOutputTokens: Int = DEFAULT_MAX_OUTPUT_TOKENS,
    val thinkingLevel: String = DEFAULT_THINKING_LEVEL,
    val callTimeout: Duration = DEFAULT_CALL_TIMEOUT,
    val maxRewrites: Int = DEFAULT_MAX_REWRITES,
    val editorEnabled: Boolean = DEFAULT_EDITOR_ENABLED,
    val editorThinkingLevel: String = DEFAULT_EDITOR_THINKING_LEVEL,
    val repairThinkingLevel: String = DEFAULT_REPAIR_THINKING_LEVEL,
    val estimatedOutputTokens: Int = DEFAULT_ESTIMATED_OUTPUT_TOKENS,
    val inputUsdPerMillionTokens: BigDecimal = DEFAULT_INPUT_USD,
    val cachedInputUsdPerMillionTokens: BigDecimal = DEFAULT_CACHED_INPUT_USD,
    val outputUsdPerMillionTokens: BigDecimal = DEFAULT_OUTPUT_USD,
    val thinkingUsdPerMillionTokens: BigDecimal = DEFAULT_OUTPUT_USD,
    val reportEnabled: Boolean = DEFAULT_REPORT_ENABLED,
    val reportThinkingLevel: String = DEFAULT_REPORT_THINKING_LEVEL,
    val reportEstimatedOutputTokens: Int = DEFAULT_REPORT_ESTIMATED_OUTPUT_TOKENS,
    val reportMinRemainingUsd: BigDecimal = DEFAULT_REPORT_MIN_REMAINING_USD,
    val reportMaxAttempts: Int = DEFAULT_REPORT_MAX_ATTEMPTS,
    val reportPolishEnabled: Boolean = DEFAULT_REPORT_POLISH_ENABLED,
    val reportPolishOnlyWhenTrimmed: Boolean = DEFAULT_REPORT_POLISH_ONLY_WHEN_TRIMMED,
    val reportPolishTimeout: Duration = DEFAULT_REPORT_POLISH_TIMEOUT,
    val reportPolishThinkingLevel: String = DEFAULT_REPORT_POLISH_THINKING_LEVEL,
    val reportParallelEnabled: Boolean = DEFAULT_REPORT_PARALLEL_ENABLED,
    val reportGrouping: String = DEFAULT_REPORT_GROUPING,
) {
    init {
        require(maxRewrites in 0..MAX_REWRITES) { "santacut.ai.roast.max-rewrites는 0부터 ${MAX_REWRITES}까지여야 한다(호출은 많아야 세 번): $maxRewrites" }
        require(estimatedOutputTokens in 1..maxOutputTokens) {
            "santacut.ai.roast.estimated-output-tokens는 1부터 max-output-tokens까지여야 한다: $estimatedOutputTokens"
        }
        require(thinkingLevel.isBlank() || thinkingLevel in THINKING_LEVELS) {
            "santacut.ai.roast.thinking-level은 비우거나 $THINKING_LEVELS 중 하나여야 한다: $thinkingLevel"
        }
        require(editorThinkingLevel.isBlank() || editorThinkingLevel in THINKING_LEVELS) {
            "santacut.ai.roast.editor-thinking-level은 비우거나 $THINKING_LEVELS 중 하나여야 한다: $editorThinkingLevel"
        }
        require(reportThinkingLevel.isBlank() || reportThinkingLevel in THINKING_LEVELS) {
            "santacut.ai.roast.report-thinking-level은 비우거나 $THINKING_LEVELS 중 하나여야 한다: $reportThinkingLevel"
        }
        require(reportPolishThinkingLevel.isBlank() || reportPolishThinkingLevel in THINKING_LEVELS) {
            "santacut.ai.roast.report-polish-thinking-level은 비우거나 $THINKING_LEVELS 중 하나여야 한다: $reportPolishThinkingLevel"
        }
        require(reportEstimatedOutputTokens in 1..maxOutputTokens) {
            "santacut.ai.roast.report-estimated-output-tokens는 1부터 max-output-tokens까지여야 한다: $reportEstimatedOutputTokens"
        }
        require(reportMaxAttempts in 1..MAX_REPORT_ATTEMPTS) {
            "santacut.ai.roast.report-max-attempts는 1부터 ${MAX_REPORT_ATTEMPTS}까지여야 한다: $reportMaxAttempts"
        }
        require(reportPolishTimeout.isPositive) { "santacut.ai.roast.report-polish-timeout은 0보다 길어야 한다: $reportPolishTimeout" }
        require(reportGrouping in REPORT_GROUPINGS) { "santacut.ai.roast.report-grouping은 $REPORT_GROUPINGS 중 하나여야 한다: $reportGrouping" }
        require(reportMinRemainingUsd >= BigDecimal.ZERO) { "santacut.ai.roast.report-min-remaining-usd는 0 이상이어야 한다: $reportMinRemainingUsd" }
        require(repairThinkingLevel.isBlank() || repairThinkingLevel in THINKING_LEVELS) {
            "santacut.ai.roast.repair-thinking-level은 비우거나 $THINKING_LEVELS 중 하나여야 한다: $repairThinkingLevel"
        }
    }

    /** 편집 호출의 생각 수준. [editorThinkingLevel]이 비면 작가 호출과 같은 [thinkingLevel]이다. */
    fun editThinkingLevel(): String = editorThinkingLevel.ifBlank { thinkingLevel }

    /** 좁은 고쳐 쓰기 호출의 생각 수준. [repairThinkingLevel]이 비면 작가 호출과 같은 [thinkingLevel]이다. */
    fun fixThinkingLevel(): String = repairThinkingLevel.ifBlank { thinkingLevel }

    /** 장문 보고서 호출의 생각 수준. [reportThinkingLevel]이 비면 작가 호출과 같은 [thinkingLevel]이다. */
    fun reportLevel(): String = reportThinkingLevel.ifBlank { thinkingLevel }

    /** 장문 보고서 윤문 호출의 생각 수준. [reportPolishThinkingLevel]이 비면 작가 호출과 같은 [thinkingLevel]이다. */
    fun reportPolishLevel(): String = reportPolishThinkingLevel.ifBlank { thinkingLevel }

    /** 작업 하나가 작가를 부르는 최대 횟수. */
    fun maxCalls(): Int = 1 + maxRewrites

    companion object {
        private const val DEFAULT_MODEL = "gemini-3.5-flash"
        private const val DEFAULT_TEMPERATURE = 1.0
        private const val DEFAULT_MAX_OUTPUT_TOKENS = 8192
        private const val DEFAULT_THINKING_LEVEL = "LOW"
        private const val DEFAULT_MAX_REWRITES = 1
        private const val DEFAULT_EDITOR_ENABLED = false
        private const val DEFAULT_EDITOR_THINKING_LEVEL = "MEDIUM"
        private const val DEFAULT_REPAIR_THINKING_LEVEL = "LOW"
        private const val DEFAULT_REPORT_ENABLED = true
        private const val DEFAULT_REPORT_THINKING_LEVEL = "LOW"
        private const val DEFAULT_REPORT_ESTIMATED_OUTPUT_TOKENS = 8000
        private const val DEFAULT_REPORT_MAX_ATTEMPTS = 2
        private const val DEFAULT_REPORT_POLISH_ENABLED = true
        private const val DEFAULT_REPORT_POLISH_ONLY_WHEN_TRIMMED = true
        private const val DEFAULT_REPORT_POLISH_THINKING_LEVEL = "LOW"
        private const val DEFAULT_REPORT_PARALLEL_ENABLED = true
        private const val DEFAULT_REPORT_GROUPING = "SECTION"

        /** 장문 보고서 묶음 나누기 이름. 도메인 ReportGrouping의 값과 같다. */
        val REPORT_GROUPINGS = setOf("SECTION", "TRIO")

        /** 장문 보고서 호출 수 상한. 보고서 대기 상한(100초) 안에 호출 세 번이 들어가기 어려워 셋까지만 받는다. */
        const val MAX_REPORT_ATTEMPTS = 3

        /** 고쳐 쓰기 호출 수 상한. 작가 호출은 첫 호출을 더해 많아야 세 번이다(비용 예약과 작업 리스가 이 수를 믿는다). */
        const val MAX_REWRITES = 2
        private const val DEFAULT_ESTIMATED_OUTPUT_TOKENS = 2500
        private val DEFAULT_CALL_TIMEOUT: Duration = Duration.ofSeconds(60)
        private val DEFAULT_REPORT_POLISH_TIMEOUT: Duration = Duration.ofSeconds(8)

        /**
         * Gemini 3.5 Flash 표준 등급 정가(100만 토큰당 입력 1.5달러, 캐시 읽기 0.15달러, 출력·생각 9달러). 2026-11-20 확인.
         * 출처: https://simonwillison.net/2026/May/19/gemini-35-flash/ (입력·출력), https://llm-stats.com/blog/research/gemini-3.5-flash-launch (캐시 읽기).
         * 공식 단가표(https://ai.google.dev/gemini-api/docs/pricing)에는 확인한 날 3.5 Flash 항목이 없었다.
         */
        private val DEFAULT_INPUT_USD = BigDecimal("1.5")
        private val DEFAULT_CACHED_INPUT_USD = BigDecimal("0.15")
        private val DEFAULT_OUTPUT_USD = BigDecimal("9")
        private val DEFAULT_REPORT_MIN_REMAINING_USD = BigDecimal.ONE

        /** 클라이언트가 받는 생각 수준 이름. 앱이 뜰 때 틀린 값을 막아 호출마다 예외로 대체 문장이 되지 않게 한다. */
        private val THINKING_LEVELS: Set<String> = GoogleGenAiThinkingLevel.entries.map(GoogleGenAiThinkingLevel::name).toSet()
    }
}
