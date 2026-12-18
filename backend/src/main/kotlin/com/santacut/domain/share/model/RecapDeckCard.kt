package com.santacut.domain.share.model

import com.fasterxml.jackson.annotation.JsonIgnoreProperties
import com.fasterxml.jackson.annotation.JsonInclude
import com.santacut.domain.global.model.SeoulTime
import java.time.Instant
import java.time.format.DateTimeFormatter

/**
 * 공유한 리캡 카드 한 장(저장 형식 2판). 종류([kind])마다 쓰는 필드만 채우고 나머지는 null로 두어 JSON에서 뺀다.
 * 모든 카드에 상단 바 값([rank], [topPercent])과 총점 표시([scoreText])가 있다.
 *
 * @property rank 전국 순위. 공유할 때 순위가 없었으면 null이다.
 * @property topPercent 상위 비율(%). 순위가 없으면 null이다.
 * @property rankLabel 상단 바 순위 표시(서버 글, 예: 전국 3등 · 상위 12%, 참가자 4명 중 2등). 이 필드 전에 공유했으면 null이고 그때는 [rank]로 그린다.
 * @property verdict 판정·결론 카드의 큰 글자(착한 아이, 내년 유망주. 저장 당시 문구 그대로라 옛 덱은 나쁜 아이일 수 있다)
 * @property grade 판정·컷 표·결론 카드의 구간 이름
 * @property cutDistance 판정·결론 카드의 컷 거리 표시("+8.73")
 * @property verdictLine 판정 카드의 한 줄
 * @property deliveryEta 판정 카드의 선물 도착 예정 시각(UTC, ISO-8601). 석탄이거나 순위 계산 전이면 null이다.
 * @property bandDetail 컷 표 카드(옛 덱)의 구간 고정 문구
 * @property bands 판정 카드(옛 덱은 컷 표 카드)의 여섯 칸
 * @property bandPosition 판정 카드 미니 컷 표에서 내 칸의 자리(0부터). 이 필드 전에 공유했으면 null이다.
 * @property deliveryNote 판정 카드의 배송 한 줄(컷 아래 덱만, 예: 선물은 내년 크리스마스로 예약됨)
 * @property ordinal 근거 카드의 같은 종류 안 순번(1부터)
 * @property quote 근거 카드의 본인 말풍선(이름 가림). 통계 카드면 null이다.
 * @property chipText 근거 카드의 서버 칩 글자
 * @property chipNote 근거 카드의 칩 아래 비교 문구("상위 8%급"). 견줄 근거가 없거나 이 필드 전에 공유했으면 null이다.
 * @property label 근거 카드의 상 이름 라벨
 * @property line 근거 카드의 한 줄
 * @property dimTag 근거 카드의 영역 태그("협력 +"). 새 덱은 싣지 않는다.
 * @property kicker 근거 카드("산타 픽 · 인정 부문")·캐릭터 카드("올해의 단톡 캐릭터")의 키커. 이 필드 전에 공유했으면 null이다.
 * @property title 결론·캐릭터 카드의 칭호
 * @property archetypeName 결론·캐릭터 카드의 산타 유형 이름
 * @property personaLine 캐릭터 카드의 한 줄. 작가가 쓰기 전 결과면 null이다.
 * @property traits 캐릭터 카드의 특징(많아야 세 줄)
 * @property highlights 결론 카드의 요약 칸(많아야 여섯 칸)
 * @property bandTag 결론 카드의 해시태그 낱말
 * @property heroQuote 결론 카드의 대표 말풍선
 * @property heroChipText 결론 카드의 대표 칩 글자
 * @property finalLine 결론 카드의 마지막 한 줄
 * @property santaMemo 결론 카드의 산타의 한마디. 이 필드 전에 공유했으면 null이다.
 * @property friendCall 결론 카드의 친구 소환 고정문
 * @property teaser 숫자·기록·판정 카드의 첫 박자 문구
 * @property bigValue 숫자·기록 카드의 큰 값(예: 3,412개, 새벽 2시)
 * @property comparison 숫자·기록 카드의 비교. 견줄 근거가 없으면 null이다.
 * @property streakLine 숫자 카드의 최장 연속 한 줄. 연속 일수를 세기 전 집계면 null이다.
 * @property santaAside 숫자·기록 카드의 산타 혼잣말
 * @property stat 기록 카드의 종류(TIME, HABIT, DAYS, STYLE)
 * @property metricKey 기록 카드가 말하는 지표 key
 * @property caption 기록 카드의 한 줄
 * @property secondaryLine 기록 카드의 덧붙는 사실. 없으면 null이다.
 * @property details 숫자·기록 카드의 보조 사실 줄(16차). 이 필드 전에 공유했거나 없으면 null이다.
 * @property ranking 입버릇 TOP 5 순위 줄(16차). 옛 덱은 입버릇 기록 카드에, 2026-12-15부터는 숫자 카드에 싣는다. 없으면 null이다.
 * @property peakLine 숫자 카드의 시간대 한 줄(2026-12-15, 예: 새벽 2시 · 남들 잘 때 제일 말 많았음). 이 필드 전에 공유했거나 없으면 null이다.
 * @property side 근거 카드의 쪽(NICE 착한 짓, NAUGHTY 나쁜 짓, 리캡 덱 17판). 이 필드 전에 공유했으면 null이고 그때는 [kind]로 쪽을 정한다.
 * 이 값이 있으면 [kicker]에 쪽 순번이 이미 들어 있다(착한 짓 2).
 * @property sentAt 근거 카드 말풍선 줄을 보낸 한국 시각(`yyyy-MM-dd HH:mm`). 통계 카드이거나 모르면 null이다.
 * @property rarityLine 캐릭터 카드의 희귀도 줄(참가자 1,204명 중 12%가 같은 유형). 같은 유형 비율이 없으면 null이다.
 * @property bestNice 결론 카드의 착한 짓 칸(덱의 첫 착한 짓 카드). 착한 짓 카드가 없거나 이 필드 전에 공유했으면 null이다.
 * @property worstNaughty 결론 카드의 나쁜 짓 칸(덱의 첫 나쁜 짓 카드). 나쁜 짓 카드가 없거나 이 필드 전에 공유했으면 null이다.
 * @property topNice 결론 카드의 착한 짓 요약 목록(덱 순서로 많아야 세 개, 카드 내용 19판). 결론 카드가 아니거나 이 필드 전에 공유했으면 null이다.
 * @property topNaughty 결론 카드의 나쁜 짓 요약 목록(덱 순서로 많아야 세 개, 카드 내용 19판). 결론 카드가 아니거나 이 필드 전에 공유했으면 null이다.
 * @property giftEligible 판정·결론 카드의 선물 여부(착한 아이면 true, 카드 내용 18판). 이 필드 전에 공유했으면 null이고 그때는 [passed]를 쓴다.
 * @property deliveryLabel 판정·결론 카드의 선물 도착 표시(한국 시각, 날짜·때 이름·시분, 카드 내용 18판). 컷 아래이거나 순위 계산 전이거나 이 필드 전에 공유했으면 null이다.
 *   남이 보는 공개 결과 응답에는 날짜만 싣는다([forPublic]).
 * @property stamp 판정 카드(옛 덱)의 도장 문구(카드 내용 21판). 이 필드 전에 공유했으면 null이다.
 * 아래는 심판 덱 카드가 본인 결과 화면과 같은 모양으로 그려지도록 싣는 구조 값이다(카드 내용 21판). 이 필드 전에 공유했으면 모두 null이고, 그때는 [title]과 [details]만 있다.
 * @property items 점수 내역 카드의 항목 줄
 * @property excluded 점수 내역 카드에서 근거가 모자라 뺀 항목
 * @property weightSum 점수 내역 카드의 넣은 항목 가중치 합
 * @property formula 점수 내역 카드의 계산식 표시
 * @property titles 방 칭호 카드의 본인 칭호 순위
 * @property messageCount 올해의 장면 카드의 그날 방 말풍선 수
 * @property lines 올해의 장면 카드의 본인 대화 줄. 상대 줄은 싣지 않는다.
 * @property months 활동 카드의 달별 본인 말풍선 수
 * @property hours 활동 카드의 시간대별 본인 말풍선 수
 * @property exchangeCount 단짝 카드의 주고받은 횟수
 * @property medianReplyMinutes 단짝 카드의 답장 간격 중앙값(분). 표본이 모자라면 null이다.
 * @property headlineTitle 판정 요약 카드의 방 칭호
 * @property niceLabel 판정 요약 카드의 착한 짓 상 이름
 * @property naughtyLabel 판정 요약 카드의 나쁜 짓 상 이름
 * @property rows 단체 판정표 카드의 줄
 * @property basis 단체 판정표 카드의 판정 근거 설명
 * @property reason 착한 짓·나쁜 짓 대표 카드의 이유(카드 내용 22판, 왜 점수를 올렸는지·깎았는지). 이 필드 전에 공유했으면 null이고 그때는 이유 줄을 숨긴다.
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
@JsonIgnoreProperties(ignoreUnknown = true)
data class RecapDeckCard(
    val index: Int,
    val kind: RecapDeckKind,
    val scoreText: String,
    val rank: Int? = null,
    val topPercent: Int? = null,
    val rankLabel: String? = null,
    val verdict: String? = null,
    val passed: Boolean? = null,
    val grade: String? = null,
    val cutDistance: String? = null,
    val verdictLine: String? = null,
    val deliveryEta: String? = null,
    val bandDetail: String? = null,
    val bands: RecapDeckBands? = null,
    val bandPosition: Int? = null,
    val deliveryNote: String? = null,
    val ordinal: Int? = null,
    val quote: String? = null,
    val chipText: String? = null,
    val chipNote: String? = null,
    val label: String? = null,
    val line: String? = null,
    val dimTag: String? = null,
    val kicker: String? = null,
    val title: String? = null,
    val archetypeName: String? = null,
    val personaLine: String? = null,
    val traits: List<String>? = null,
    val highlights: RecapDeckHighlights? = null,
    val bandTag: String? = null,
    val heroQuote: String? = null,
    val heroChipText: String? = null,
    val finalLine: String? = null,
    val santaMemo: String? = null,
    val friendCall: String? = null,
    val teaser: String? = null,
    val bigValue: String? = null,
    val comparison: String? = null,
    val streakLine: String? = null,
    val santaAside: String? = null,
    val stat: String? = null,
    val metricKey: String? = null,
    val caption: String? = null,
    val secondaryLine: String? = null,
    val details: List<String>? = null,
    val ranking: List<String>? = null,
    val peakLine: String? = null,
    val side: String? = null,
    val sentAt: String? = null,
    val rarityLine: String? = null,
    val bestNice: RecapDeckSidePick? = null,
    val worstNaughty: RecapDeckSidePick? = null,
    val topNice: List<RecapDeckSidePick>? = null,
    val topNaughty: List<RecapDeckSidePick>? = null,
    val giftEligible: Boolean? = null,
    val deliveryLabel: String? = null,
    val stamp: String? = null,
    val items: List<RecapDeckScoreItem>? = null,
    val excluded: List<RecapDeckScoreExcluded>? = null,
    val weightSum: Int? = null,
    val formula: String? = null,
    val titles: List<RecapDeckRoomTitle>? = null,
    val messageCount: Int? = null,
    val lines: List<RecapDeckSceneLine>? = null,
    val months: List<RecapDeckMonthCount>? = null,
    val hours: List<RecapDeckHourCount>? = null,
    val exchangeCount: Int? = null,
    val medianReplyMinutes: Int? = null,
    val headlineTitle: String? = null,
    val niceLabel: String? = null,
    val naughtyLabel: String? = null,
    val rows: List<RecapDeckGroupRow>? = null,
    val basis: String? = null,
    val reason: String? = null,
) {
    /** 서울 날짜로 표시한 선물 도착 예정일. 남이 보는 화면이라 시각은 뺀다. 없으면 null이다. */
    fun displayDeliveryEta(): String? = deliveryEta?.let { Instant.parse(it).atZone(SeoulTime.ZONE).format(SEOUL_DATE_FORMAT) }

    /**
     * 남이 보는 공개 결과 응답에 실을 카드. 선물 도착은 날짜만 남긴다(`12월 25일`): 정확한 도착 시각([deliveryEta])을 빼고,
     * 분까지 찍힌 도착 표시([deliveryLabel])는 날짜 부분만 남기며, 도착 표시를 줄로 품은 선고·요약 카드의 [details]도 뺀다.
     */
    fun forPublic(): RecapDeckCard = copy(
        deliveryEta = null,
        deliveryLabel = publicDeliveryDate(),
        details = details.takeUnless { kind in DELIVERY_DETAIL_KINDS },
    )

    /** 도착 표시의 날짜 부분. 도착 표시가 없던 옛 카드는 도착 예정 시각의 서울 날짜이고, 둘 다 없거나 날짜를 찾지 못하면 null이다. */
    private fun publicDeliveryDate(): String? {
        if (deliveryLabel != null) return DELIVERY_DATE.find(deliveryLabel)?.value
        return deliveryEta?.let { Instant.parse(it).atZone(SeoulTime.ZONE).format(MONTH_DAY_FORMAT) }
    }

    companion object {
        private val SEOUL_DATE_FORMAT: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyy년 M월 d일")
        private val MONTH_DAY_FORMAT: DateTimeFormatter = DateTimeFormatter.ofPattern("M월 d일")
        private val DELIVERY_DATE = Regex("^\\d{1,2}월 \\d{1,2}일")

        /** 표시 줄([details])에 분까지 찍힌 선물 도착 표시를 함께 싣는 카드 종류. */
        private val DELIVERY_DETAIL_KINDS = setOf(RecapDeckKind.GIFT_SENTENCE, RecapDeckKind.SHARE_SUMMARY)
    }
}
