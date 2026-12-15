package com.santacut.domain.dossier.model

import com.santacut.domain.analysis.model.AnalysisScope
import com.santacut.domain.roast.model.MaskPattern
import com.santacut.domain.roast.model.QuoteText

/**
 * 메시지에서 센 조서 집계값과 톤. 위기 표현 횟수는 톤을 정하는 데만 쓰고 담지 않는다.
 * 원본 파일 제출에서는 작업 페이로드에도 실린다([com.santacut.domain.analysis.model.AnalysisSubmission.dossier]).
 */
data class DossierTally(val stats: DossierStats, val tone: DossierTone) {
    /** 지금 집계 규칙 판으로 센 값인지. 배포 전에 대기열에 들어간 작업의 집계는 판이 다를 수 있다. */
    fun isCurrentVersion(): Boolean = stats.version == DossierStats.VERSION

    /**
     * 방 집계를 뺀 값. 제출 한도에 맞춰 고른 표본 이벤트로 다시 센 집계는 남들 메시지가 잘려 방 비교가 실제와 어긋나므로 이것을 쓴다.
     */
    fun withoutRoom(): DossierTally = copy(stats = stats.copy(room = null, judgment = null))

    /**
     * 심판 덱 장면 줄에서 참여자 표시 이름 [speakerNames](본인 포함)를 ○○로 가린 집계. 이름 전체와, 한글 세 글자 이름이면 뒤 두 글자(부르는 이름)도 가린다.
     * 저장 전에 한 번 부른다.
     */
    fun withNamesMasked(speakerNames: List<String>): DossierTally {
        val judgment = stats.judgment ?: return this
        return copy(stats = stats.copy(judgment = judgment.maskedWith(namePatternOf(speakerNames))))
    }

    /** 원본 파일 가운데 실제로 분석한 범위 [scope]를 담은 집계. */
    fun withScope(scope: AnalysisScope): DossierTally = copy(stats = stats.copy(scope = scope))

    /** 저장할 조서. [statsJson]은 [stats]를 JSON으로 쓴 것이다. */
    fun toDraft(statsJson: String): DossierDraft = DossierDraft(statsJson, tone, stats.version)

    companion object {
        private const val MIN_NAME_LENGTH = 2
        private const val FULL_NAME_LENGTH = 3
        private val HANGUL_NAME = Regex("[가-힣]+")

        private fun namePatternOf(speakerNames: List<String>): MaskPattern? {
            val names = speakerNames.map(String::trim).flatMap { name ->
                listOf(name) + (if (name.length == FULL_NAME_LENGTH && HANGUL_NAME.matches(name)) listOf(name.takeLast(MIN_NAME_LENGTH)) else emptyList())
            }.filter { name -> name.length >= MIN_NAME_LENGTH }.distinct().sortedByDescending(String::length)
            if (names.isEmpty()) return null
            return MaskPattern(Regex(names.joinToString("|") { name -> Regex.escape(name) }), QuoteText.NAME_MASK)
        }
    }
}
