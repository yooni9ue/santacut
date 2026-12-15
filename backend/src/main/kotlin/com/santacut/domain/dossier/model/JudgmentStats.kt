package com.santacut.domain.dossier.model

import com.fasterxml.jackson.annotation.JsonInclude
import com.santacut.domain.roast.model.MaskPattern

/**
 * 심판 덱(리캡 덱 3판)의 방 안 비교 재료. 원본 파일 분석 기간 전체에서 센다. 사람마다 개수만 담고 이름은 가린 화자 표시로만 담는다.
 * 원문은 올해의 장면 몇 줄([scene])만 담고, 그 줄도 링크·숫자열을 지우고 참여자 이름을 가린다([maskedWith]).
 * 새 필드라 이 값을 세기 전 집계와 표본으로 다시 센 집계, 이벤트 JSON 제출은 null이고 집계 판은 올리지 않는다.
 *
 * @property speakers 방 사람마다의 집계(말풍선 많은 순, 같으면 화자 표시 순). 본인 줄이 늘 있다.
 * @property partner 본인과 가장 많이 주고받은 상대. 주고받은 적이 없으면 null이다.
 * @property scene 올해의 장면. 이어진 줄이 모자라면 null이다.
 */
data class JudgmentStats(
    val speakers: List<SpeakerTally>,
    @field:JsonInclude(JsonInclude.Include.NON_NULL)
    val partner: PartnerTally? = null,
    @field:JsonInclude(JsonInclude.Include.NON_NULL)
    val scene: SceneTally? = null,
) {
    /** 본인 줄. */
    fun self(): SpeakerTally? = speakers.firstOrNull(SpeakerTally::isSelf)

    /** 장면 줄 글에서 참여자 이름 [names]를 가린 값. */
    fun maskedWith(names: MaskPattern?): JudgmentStats = copy(scene = scene?.maskedWith(names))
}
