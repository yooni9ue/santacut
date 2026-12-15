package com.santacut.domain.roast.model

import com.santacut.domain.dossier.model.RoomStanding
import com.santacut.domain.dossier.model.RoomTitle
import com.santacut.domain.dossier.model.SpeakerTally

/**
 * 심판 덱 판정 유형(리캡 덱 3판). 모델이 아니라 방 칭호 순위와 서버 집계로만 정해서([of]) 같은 파일·같은 본인이면 늘 같은 유형이다.
 * 문구는 유형마다 고정이라 새로고침해도 바뀌지 않는다. 나쁜 아이도 공유하고 싶게 웃기게 포장한다.
 *
 * @property title 유형 이름(예: 총대 메는 애)
 * @property gift 착한 아이가 받을 선물의 바탕 이름([GiftName])
 * @property niceMild 착한 아이 순한맛 한 줄
 * @property niceSpicy 착한 아이 매운맛 한 줄
 * @property naughtyMild 나쁜 아이 순한맛 한 줄
 * @property naughtySpicy 나쁜 아이 매운맛 한 줄
 */
enum class JudgmentType(
    val title: String,
    val gift: String,
    private val niceMild: String,
    private val niceSpicy: String,
    private val naughtyMild: String,
    private val naughtySpicy: String,
) {
    STARTER(
        "총대 메는 애", "모임장 전용 메가폰",
        "조용한 방을 먼저 깨우는 건 늘 너였어", "아무도 안 열면 내가 연다, 단톡방 셔터맨",
        "먼저 말 거는 건 좋은데 받아 주는 사람도 생각해 줘", "선톡은 1등인데 분위기 파악은 꼴등",
    ),
    FAST_REPLY(
        "칼답 요정", "칼답 인증 키보드",
        "답장이 빨라서 기다리는 사람이 없었어", "읽자마자 답장, 손가락에 알림 달린 사람",
        "답은 빠른데 생각은 조금 천천히 해도 돼", "답장 속도는 광속, 내용 검수는 생략",
    ),
    CHATTER(
        "단톡방 확성기", "무제한 수다 이용권",
        "네 덕에 방이 심심할 틈이 없었어", "단톡방 지분 독점, 혼자 라디오 진행 중",
        "말이 많은 만큼 남의 말도 들어 주자", "알림 폭탄 제조기, 무음 설정 1순위",
    ),
    OWL(
        "새벽 감성 올빼미", "숙면 안대",
        "모두 잘 때도 방을 지켜 준 야간 경비", "새벽 감성 전문 DJ, 출근은 해가 뜬 뒤",
        "새벽에는 좀 자도 방은 안 없어져", "남들 꿈꿀 때 혼자 단톡방 야근",
    ),
    QUESTION(
        "물음표 살포기", "만능 답변 사전",
        "궁금한 걸 물어봐 줘서 대화가 이어졌어", "질문으로 대화 멱살 잡고 끌고 가는 사람",
        "물어보기 전에 위에 한 번만 올려 보자", "물음표 난사, 검색창보다 단톡방이 먼저",
    ),
    LURKER(
        "눈팅 장인", "투명 망토",
        "말은 적어도 할 말은 했던 조용한 강자", "읽기만 백 번, 말은 한 번, 존재감 절약형",
        "가끔은 읽씹 말고 한마디만 남겨 줘", "숫자 1은 지워도 대답은 안 지우는 사람",
    ),
    STEADY(
        "무난한 모범생", "모범 어린이 표창장",
        "튀지 않게, 그래도 꾸준히 착했어", "선 넘는 법이 없는 단톡방 교과서",
        "무난하긴 한데 한 끗이 모자랐어", "착한 척 평균값, 산타도 기억 못 할 무난함",
    ),
    ;

    /** 판정([passed])과 톤([spicy])에 맞는 한 줄. */
    fun lineOf(passed: Boolean, spicy: Boolean): String = when {
        passed && spicy -> niceSpicy
        passed -> niceMild
        spicy -> naughtySpicy
        else -> naughtyMild
    }

    companion object {
        /** 올빼미로 부르는 새벽(0~5시) 말풍선 비율. */
        const val OWL_RATIO = 0.2

        /** 물음표 살포기로 부르는 물음표 말풍선 비율. */
        const val QUESTION_RATIO = 0.3

        /** 눈팅 장인으로 부르는 말풍선 지분: 한 사람 몫(1 ÷ 사람 수)의 이 배 아래다. */
        const val LURKER_SHARE = 0.5

        /**
         * 방 사람들 [speakers] 가운데 [tally]의 유형. 앞 규칙부터 맞는 첫 유형이다: 선톡 1위 → 총대 메는 애, 답장 속도 1위 → 칼답 요정,
         * 말풍선 1위 → 단톡방 확성기, 새벽 비율 [OWL_RATIO] 이상 → 새벽 감성 올빼미, 물음표 비율 [QUESTION_RATIO] 이상 → 물음표 살포기,
         * 말풍선 지분이 한 사람 몫의 [LURKER_SHARE]배 아래 → 눈팅 장인, 나머지 → 무난한 모범생. 같은 입력이면 늘 같다.
         */
        fun of(tally: SpeakerTally, speakers: List<SpeakerTally>): JudgmentType {
            val leads = RoomTitle.standingsOf(tally, speakers).filter(RoomStanding::leads).map(RoomStanding::title).toSet()
            val total = speakers.sumOf(SpeakerTally::messageCount)
            return when {
                RoomTitle.STARTER in leads -> STARTER
                RoomTitle.FAST_REPLY in leads -> FAST_REPLY
                RoomTitle.CHATTER in leads -> CHATTER
                tally.messageCount >= RoomTitle.ACTIVE_MIN_MESSAGES && tally.nightRatio() >= OWL_RATIO -> OWL
                tally.messageCount >= RoomTitle.ACTIVE_MIN_MESSAGES && tally.questionRatio() >= QUESTION_RATIO -> QUESTION
                total > 0 && tally.messageCount.toDouble() / total < LURKER_SHARE / speakers.size -> LURKER
                else -> STEADY
            }
        }
    }
}
