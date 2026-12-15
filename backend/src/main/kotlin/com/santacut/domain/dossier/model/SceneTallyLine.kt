package com.santacut.domain.dossier.model

import com.fasterxml.jackson.annotation.JsonProperty

/**
 * 올해의 장면 한 줄. 파일에 실제로 있는 말풍선이다. 링크·전화번호·계좌번호는 지우고 참여자 이름은 ○○로 가린다([SceneTally.maskedWith]).
 *
 * @property speaker 가린 화자 표시(본인은 [SpeakerTally.SELF])
 * @property text 말풍선 표시
 * @property sentAt 보낸 한국 시각(`yyyy-MM-dd HH:mm`)
 */
data class SceneTallyLine(
    val speaker: String,
    val text: String,
    @JsonProperty("sent_at") val sentAt: String,
)
