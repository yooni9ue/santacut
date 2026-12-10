package com.santacut.domain.dossier.model

import com.fasterxml.jackson.annotation.JsonInclude
import com.fasterxml.jackson.annotation.JsonProperty
import java.time.LocalDateTime

/**
 * 저장하는 입버릇 횟수 하나. 허용 어휘의 key, 표기, 분류, 그 사전 표면형 가운데 본인이 가장 많이 친 꼴과 그 횟수만 담고 원문은 담지 않는다.
 * [count]는 같은 말로 묶은 표면형 합('고마워'·'땡큐')이라 점수·특이도에 쓰고, 화면에는 본인이 실제로 친 꼴과 그 횟수([shownPhrase], [shownCount])를 찍는다.
 *
 * @property surface 본인이 가장 많이 친 사전 표면형('아님', '미쳤'). 이 값을 세기 전 집계면 null이라 대표 표기 [display]를 쓴다.
 * @property surfaceCount [surface]를 친 횟수. [surface]가 없으면 null이다.
 * @property firstAt 분석 기간에 [shownPhrase]를 처음 쓴 때(한국 시각). 이 값을 세기 전 집계면 null이다(이슈 #226, 새 필드라 집계 판을 올리지 않는다).
 */
data class PhraseTally(
    val key: String,
    val display: String,
    val category: String,
    val count: Int,
    @field:JsonInclude(JsonInclude.Include.NON_NULL)
    @JsonProperty("surface") val surface: String? = null,
    @field:JsonInclude(JsonInclude.Include.NON_NULL)
    @JsonProperty("surface_count") val surfaceCount: Int? = null,
    @field:JsonInclude(JsonInclude.Include.NON_NULL)
    @JsonProperty("first_at") val firstAt: LocalDateTime? = null,
) {
    /** 화면에 찍는 말. 본인이 가장 많이 친 꼴이고, 그 값을 세기 전 집계면 대표 표기다. */
    fun shownPhrase(): String = surface ?: display

    /** 화면에 찍는 횟수. [shownPhrase]를 친 횟수이고, 표면형을 세기 전 집계면 묶음 횟수다. */
    fun shownCount(): Int = surfaceCount ?: count

    /** 입버릇 템플릿 슬롯(phrase, count). 본인이 친 꼴과 그 횟수다. */
    fun slots(): Slots = Slots.of(PHRASE to shownPhrase(), COUNT to DossierFormat.times(shownCount()))

    companion object {
        private const val PHRASE = "phrase"
        private const val COUNT = "count"
    }
}
