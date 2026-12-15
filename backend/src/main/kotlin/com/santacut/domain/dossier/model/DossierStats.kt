package com.santacut.domain.dossier.model

import com.fasterxml.jackson.annotation.JsonInclude
import com.santacut.domain.analysis.model.AnalysisScope

/**
 * 조서 집계값(저장용 stats_json). 본인 메시지를 세고, 상대 메시지는 답장 간격의 시각과 방 비교 집계([room], 개수만)에만 쓴다.
 * 원문, 이름, 링크, 전화번호는 담지 않는다. 입버릇은 허용 어휘의 key와 표기, 날짜는 월과 시간대까지만 담는다.
 *
 * @property version 집계 규칙 판([VERSION]). 규칙이 바뀌면 올리고, 같은 입력 재사용 때 판이 다르면 다시 센다.
 * @property room 방 전체와 견줄 집계(사람 수, 본인 순위, 남들의 시각 분포·입버릇 횟수, [RoomStats]). 남은 이름과 원문 없이 개수만 담는다.
 *   이 값을 세기 전에 저장한 집계와 견줄 사람이 없는 대화는 null이다. 새 필드일 뿐 기존 값 규칙은 그대로라 판을 올리지 않는다.
 * @property scope 원본 파일 가운데 실제로 분석한 범위([AnalysisScope], 개수와 날짜만). 원본 파일을 정규화할 때만 채운다.
 *   이 값을 세기 전에 저장한 집계, 이벤트 JSON 제출, 표본으로 다시 센 집계는 null이다. 새 필드라 판을 올리지 않는다.
 * @property judgment 심판 덱(리캡 덱 3판)의 방 안 비교 재료([JudgmentStats], 사람마다 개수, 가장 많이 주고받은 상대, 올해의 장면 몇 줄).
 *   원본 파일을 정규화할 때만 채우고 장면 줄은 참여자 이름을 가린 뒤 저장한다. 이 값을 세기 전 집계, 이벤트 JSON 제출, 표본으로 다시 센 집계는 null이다. 새 필드라 판을 올리지 않는다.
 */
data class DossierStats(
    val version: Int,
    val volume: VolumeStats,
    val laugh: LaughStats,
    val emoji: EmojiStats,
    val clock: ClockStats,
    val reply: ReplyStats,
    val style: MessageStyle,
    val words: WordStats,
    @field:JsonInclude(JsonInclude.Include.NON_NULL)
    val room: RoomStats? = null,
    @field:JsonInclude(JsonInclude.Include.NON_NULL)
    val scope: AnalysisScope? = null,
    @field:JsonInclude(JsonInclude.Include.NON_NULL)
    val judgment: JudgmentStats? = null,
) {
    /** 입버릇을 지금 사전 [entries]로 다시 읽은 집계. 조회할 때 쓴다. */
    fun refreshedBy(entries: PhraseEntries): DossierStats = copy(words = words.refreshedBy(entries))

    /** 본인 메시지 수. */
    fun messageCount(): Int = volume.messageCount

    /** 자리표시를 뺀 본인 글 메시지 수. 밀도의 분모다. */
    fun textCount(): Int = volume.textCount

    companion object {
        const val VERSION = 3
    }
}
