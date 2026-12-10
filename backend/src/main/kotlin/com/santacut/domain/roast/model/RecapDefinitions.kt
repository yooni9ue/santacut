package com.santacut.domain.roast.model

import com.santacut.domain.analysis.model.GiftVerdict
import com.santacut.domain.analysis.model.ScoreDimension
import com.santacut.domain.analysis.model.ScoreFormula
import com.santacut.domain.analysis.model.ScoreFormulaVersion
import com.santacut.domain.dossier.model.DossierFormat
import com.santacut.domain.dossier.model.RoomStats
import com.santacut.domain.dossier.model.StyleCounter
import com.santacut.domain.global.model.SeoulTime
import java.math.BigDecimal
import java.time.Instant
import java.time.format.DateTimeFormatter

/**
 * 결과 화면 '점수와 지표 기준'에 싣는 정의 목록(2026-12-10 오너 보고: 비교 집단과 점수 공식을 밝히지 않았다).
 * 가중치와 컷이 산타컷이 정한 값이라는 것, 총점 공식과 바꾼 전후, 연타·방 평균·방 순위·산타컷 순위의 정의와 모집단, 비교 규칙, 배송 시뮬레이션을 담는다.
 * 숫자는 모두 서버 상수와 이 결과의 집계에서 가져온다.
 */
class RecapDefinitions(private val values: List<RecapDefinition>) {
    fun toList(): List<RecapDefinition> = values.toList()

    companion object {
        private const val HUNDREDTHS_SCALE = 2
        private const val PEOPLE_UNIT = "명"
        private val COMPUTED_AT_FORMAT: DateTimeFormatter = DateTimeFormatter.ofPattern("M월 d일 HH:mm").withZone(SeoulTime.ZONE)

        /**
         * 총점 공식 [formula], 방 집계 [room](없으면 방 정의를 뺀다), 산타컷 순위 계산의 참가자 수 [rankTotal]와 계산 시각 [computedAt](순위가 없으면 null이라 뺀다)으로 정의 목록을 만든다.
         */
        fun of(formula: ScoreFormula, room: RoomStats?, rankTotal: Long?, computedAt: Instant?): RecapDefinitions = RecapDefinitions(
            listOfNotNull(
                weights(), formula(formula), cutLine(), messageCount(), phraseCount(), questionRatio(), burst(), roomAverage(room), roomRank(room),
                serviceRank(rankTotal, computedAt), comparison(), delivery(),
            ),
        )

        /** 메시지 수를 세는 법(이슈 #217: 사진·이모티콘을 버려 파일 수와 화자별 수가 실제보다 적었다). */
        private fun messageCount(): RecapDefinition = RecapDefinition(
            "message_count", "메시지 수",
            "말풍선 하나를 메시지 하나로 세요. 사진·동영상·이모티콘·삭제된 메시지도 보낸 사람의 말풍선으로 세고, 여러 줄로 쓴 메시지는 하나로 세요. " +
                "날짜 줄과 입장·퇴장 같은 안내 줄은 세지 않아요. 사람별 메시지 수를 더하면 분석한 메시지 수와 같아요.",
        )

        /** 입버릇 횟수를 세는 법. */
        private fun phraseCount(): RecapDefinition = RecapDefinition(
            "phrase_count", "입버릇 횟수",
            "분석 기간의 내 말풍선 전부에서 그 말이 나온 자리를 모두 세요. 한 말풍선에 두 번 나오면 2번이에요. " +
                "'ㅇㅋㅇㅋ'는 'ㅇㅋ' 2번으로 세고 'ㅇㅋㅇㅋ'로도 따로 1번 세요. 'ㄱㄱ?'는 'ㄱㄱ' 1번, 'ㄱ?' 1번이에요. 일부만 골라 세지 않아요.",
        )

        /** 물음표 비율을 세는 법. */
        private fun questionRatio(): RecapDefinition = RecapDefinition(
            "question_ratio", "물음표 비율",
            "물음표(? 또는 ？)가 하나라도 든 내 말풍선 수를 분석 기간 내 말풍선 전부(사진·이모티콘 포함)로 나눈 값이에요. 한 말풍선에 물음표가 여러 개여도 하나로 세고, " +
                "여러 줄로 쓴 말풍선은 모든 줄에서 찾아요. 백분율은 소수 둘째 자리에서 반올림해 소수 첫째 자리까지 써요(예: 82개 ÷ 244개 = 33.6%).",
        )

        private fun weights(): RecapDefinition = RecapDefinition(
            "weights", "점수 항목과 가중치",
            ScoreDimension.entries.joinToString(" · ") { dimension -> "${dimension.label} ${dimension.weight}%" } +
                ". 가중치는 산타컷이 정한 값이에요. 실제 사람들을 재서 정한 값이 아니에요.",
        )

        private fun formula(formula: ScoreFormula): RecapDefinition {
            val text = when {
                formula.version == ScoreFormulaVersion.ALL_DIMENSIONS ->
                    "이 결과는 네 항목을 모두 합산한 예전 공식으로 냈어요. 2026년 12월 10일부터 새 결과는 대화 근거가 부족한 항목을 총점에서 빼요. 예전 결과의 점수와 순위는 다시 계산하지 않아요."
                formula.excluded.isEmpty() -> "모든 항목에 대화 근거가 있어 네 항목을 그대로 합산했어요. 바꾸기 전 공식과 같은 ${points(formula.hundredths)}이에요."
                else -> excludedText(formula)
            }
            return RecapDefinition("score_formula", "총점 공식", text)
        }

        private fun excludedText(formula: ScoreFormula): String {
            val labels = ScoreDimension.entries.filter { dimension -> dimension in formula.excluded }.joinToString(", ") { dimension -> dimension.label }
            val before = formula.hundredthsBefore?.let(::points) ?: return "근거 부족으로 총점에서 뺀 항목: $labels."
            return "근거 부족으로 총점에서 뺀 항목: $labels. 대화에서 판단할 근거가 없는 항목을 짐작 점수로 넣지 않고, 남은 항목의 가중치로 다시 나눠 100점 만점으로 맞췄어요. " +
                "바꾸기 전 공식(네 항목 모두 합산)이면 $before, 지금 공식은 ${points(formula.hundredths)}이에요."
        }

        private fun cutLine(): RecapDefinition = RecapDefinition(
            "cut_line", "선물 기준선",
            "${GiftVerdict.CUT_POINTS}점 컷은 산타컷이 정한 선물 기준선이에요. ${GiftVerdict.CUT_POINTS}점 이상이면 선물, 아래면 내년 유망주예요.",
        )

        private fun burst(): RecapDefinition = RecapDefinition(
            "burst", "연타",
            "내가 연달아 보낸 말풍선 묶음이에요. 사이에 다른 사람 말이 끼지 않고, 앞 말풍선과 ${StyleCounter.BURST_GAP.toMinutes()}분 안에 이어진 것만 한 묶음으로 세요.",
        )

        private fun roomAverage(room: RoomStats?): RecapDefinition? {
            room ?: return null
            if (room.isPair()) return RecapDefinition("room_average", "상대와 비교", "'상대'는 이 대화의 다른 한 사람이에요. 분석 기간 대화만 셉니다.")
            return RecapDefinition(
                "room_average", "나를 뺀 평균",
                "'나를 뺀 ${room.averageDivisor()}명 평균'은 분석 기간에 말풍선을 ${RoomStats.ACTIVE_MIN_MESSAGES}개 이상 보낸 다른 참여자 ${room.averageDivisor()}명의 한 사람 평균이에요. " +
                    "시간대 비교('나를 뺀 ${room.otherMembers()}명 비율')는 나를 뺀 ${room.otherMembers()}명의 말풍선을 합친 비율과 견줘요.",
            )
        }

        private fun roomRank(room: RoomStats?): RecapDefinition? = room?.takeUnless(RoomStats::isPair)?.let { group ->
            RecapDefinition(
                "room_rank", "이 방 순위",
                "'이 방 참여자 ${group.memberCount}명 중 ${group.selfRank}위'는 분석 기간에 이 방에서 한 번이라도 말한 ${group.memberCount}명 사이에서 말풍선 수로 매긴 순위예요.",
            )
        }

        private fun serviceRank(rankTotal: Long?, computedAt: Instant?): RecapDefinition? {
            if (rankTotal == null || computedAt == null) return null
            return RecapDefinition(
                "service_rank", "산타컷 순위",
                "'참가자 중 순위'는 ${COMPUTED_AT_FORMAT.format(computedAt)} 기준 산타컷에서 점수를 받은 참가자 ${DossierFormat.amount(rankTotal.toDouble(), PEOPLE_UNIT)} 사이의 총점 순위예요. " +
                    "새 참가자가 들어오면 다시 계산해요.",
            )
        }

        private fun comparison(): RecapDefinition = RecapDefinition(
            "comparison", "비교 기준",
            "비교 문구는 같은 방 사람들처럼 실제로 센 사람들하고만 견주고, 누구와 견줬는지 함께 적어요. '보통 사람' 같은 가상의 기준과는 견주지 않아요.",
        )

        private fun delivery(): RecapDefinition = RecapDefinition(
            "delivery", "선물 배송",
            "실제 선물은 배송되지 않아요. 점수와 배송 시각은 순위로 정한 재미용 시뮬레이션이에요.",
        )

        private fun points(hundredths: Int): String = BigDecimal.valueOf(hundredths.toLong(), HUNDREDTHS_SCALE).toPlainString() + "점"
    }
}
