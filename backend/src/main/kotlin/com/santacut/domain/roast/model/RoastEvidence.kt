package com.santacut.domain.roast.model

import com.fasterxml.jackson.annotation.JsonIgnoreProperties
import com.fasterxml.jackson.annotation.JsonInclude
import com.fasterxml.jackson.annotation.JsonProperty
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

/**
 * 저장한 근거 카드 하나. 말풍선([quote])과 칩([chip])은 서버가 채우고, 라벨과 한 줄은 작가 문장이거나 서버 대체 문장이다.
 *
 * @property lineId 근거로 고른 본인 줄 번호. 칩만 쓴 통계 카드면 null이다.
 * @property chipKey 칩 후보 key(사실 key, 항목 점수는 dimension_로 시작)
 * @property chip 서버가 센 칩 값
 * @property quote 말풍선에 싣는 본인 말([QuoteText]). 이름을 가리고 20자 안으로 자른 것이다. 통계 카드면 null이다.
 * @property label 상 이름 꼴 라벨(8자 이하)
 * @property line 한 줄(50자 이하, 숫자 없음, 12차에 45자에서 늘렸다). 관찰과 펀치의 두 문장이다. 이 규칙 전에 저장한 결과는 32자 이하이거나 20자 이하 한 박자일 수 있다.
 * @property source 라벨과 한 줄의 출처
 * @property dimension 칩 방향이 가리키는 항목 점수 key([com.santacut.domain.analysis.model.ScoreDimension.key]). 근거 카드 영역 태그에 쓴다.
 * 입버릇 칩은 근거 종류에 따라 칭찬 항목이나 깎는 항목이다([RoastFact.dimensionFor]). 이어 볼 항목이 없는 칩이나 이 필드 전에 저장한 결과면 null이다.
 * @property sentAt 말풍선으로 고른 본인 줄을 보낸 한국 시각(`yyyy-MM-dd HH:mm`, 리캡 덱 착한 짓·나쁜 짓 카드의 날짜). 통계 카드이거나 시각을 모르거나
 * 이 필드 전에 저장한 결과면 null이라 저장하지 않는다.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
data class RoastEvidence(
    val kind: EvidenceKind,
    @JsonProperty("line_id") val lineId: Int?,
    @JsonProperty("chip_key") val chipKey: String,
    val chip: RoastChip?,
    val quote: String?,
    val label: String,
    val line: String,
    val source: RoastSource,
    @field:JsonInclude(JsonInclude.Include.NON_NULL) val dimension: String? = null,
    @field:JsonInclude(JsonInclude.Include.NON_NULL) @JsonProperty("sent_at") val sentAt: String? = null,
) {
    /** 말풍선이 있는 카드에 그 줄을 보낸 시각을 [sentAtOf](줄 번호로 찾는 한국 시각)로 채운 카드. 통계 카드이거나 시각을 모르면 [sentAt]이 null이다. */
    fun withSentAt(sentAtOf: (Int) -> LocalDateTime?): RoastEvidence =
        copy(sentAt = lineId?.takeIf { quote != null }?.let(sentAtOf)?.format(SENT_AT_FORMAT))

    /** 칩 아래 비교 문구가 비었으면 [note]로 채운 카드. 이미 있거나 칩이 없거나 [note]가 null이면 그대로다. */
    fun withChipNote(note: String?): RoastEvidence =
        if (chip == null || chip.note != null || note == null) this else copy(chip = chip.copy(note = note))

    /** 대체 문장이면 1, 작가 문장이면 0. */
    fun fallbackCount(): Int = if (source == RoastSource.FALLBACK) 1 else 0

    /** 말풍선 없는 항목 점수 대체 카드(`dimension_` 칩)인지. 근거가 모자랄 때 채우는 카드라 리캡 덱에서 작가 카드를 밀어내지 않는다. */
    fun isDimensionFiller(): Boolean = quote == null && chipKey.startsWith(RoastEvidences.DIMENSION_KEY_PREFIX)

    /** 본인 말풍선을 붙인 입버릇 칩 깎인 말 카드인지. 석탄·선물 덱 모두 이런 카드가 하나는 있어야 한다([RoastBrief.quoteCutKey]). */
    fun isQuotedPhraseCut(): Boolean = kind == EvidenceKind.CUT && quote != null && chipKey.startsWith(PhraseFactSpec.KEY_PREFIX)

    companion object {
        private val SENT_AT_FORMAT: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")

        /** 저장 라벨에서 떼는 글자: 띄어쓰기, 따옴표·낫표, 문장 부호. */
        private val LABEL_NOISE = Regex("[\\s'\"‘’“”「」『』?!~.,…]")

        /** 저장할 라벨. 띄어쓰기와 따옴표·문장 부호를 뗀다('말수 미달상'은 '말수미달상', ''했어?'생존상'은 '했어생존상'). */
        fun labelOf(text: String): String = LABEL_NOISE.replace(text, "")
    }
}
