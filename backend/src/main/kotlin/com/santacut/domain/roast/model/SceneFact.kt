package com.santacut.domain.roast.model

import com.fasterxml.jackson.annotation.JsonIgnore
import com.fasterxml.jackson.annotation.JsonInclude
import com.fasterxml.jackson.annotation.JsonProperty
import java.time.LocalDateTime
import java.time.MonthDay
import java.time.format.DateTimeFormatter

/**
 * 앞뒤 창이 있는 본인 줄 하나의 서버 장면 사실(recap-report 13판 입력 scene_facts). 작가가 시간 간격·순서·연달아 여부를 지어내지 않고 이 값만 쓰게 하고,
 * 검증([ReportSceneGuard])도 같은 값으로 보고서 문장의 시각·간격·연달아 말을 맞춰 본다. 운영 보고서가 이틀을 한 장면으로 엮고 11분을 '1분 만의 양보'로,
 * 다른 사람 답이 끼어든 말을 '연달아'로 썼다(오너 제보).
 *
 * @property time 그 줄을 보낸 한국 시각(분 단위로 자른 것). 작가 입력에는 [at]으로만 싣는다.
 * @property scene 장면 번호. 대화 전체를 앞뒤 창과 같은 장면 끊기([LineContexts.breaksScene])로 나눈 순번이라, 번호가 다르면 다른 장면이다.
 * @property burst 연달아 묶음 번호(그 묶음의 첫 본인 줄 번호). 본인 메시지끼리 사이에 다른 사람 없이 3분 안으로 이어 보낸 묶음(조서 연달아 보내기와 같은 기준)이 아니면 null이다.
 * @property burstSize 그 묶음의 본인 메시지 수. 묶음이 아니면 null이다.
 * @property neighbors 앞뒤 창 메시지마다의 때·간격·끼어든 사람
 * @property sceneTimes 같은 장면에서 이 줄 앞뒤 [SceneTimeline.SCENE_SPAN] 안에 보낸 메시지 시각(분 단위, 겹침 없음). 검증만 쓰고 작가 입력에는 싣지 않는다.
 *   '거절에서 양보까지 11분'처럼 창 밖 메시지에서 이 줄까지 잰 간격을 맞춰 볼 때 쓴다.
 * @property mentionedDates 가운데 줄과 앞뒤 창 말풍선에 나온 날짜 표현과 말한 사람([SceneDate], 이슈 #226). 작가가 일정 장면을 날짜 없이 뭉개지 않게 하고,
 *   검증([ReportSceneGuard])이 일정 문장의 날짜를 맞춰 본다. 없으면 싣지 않는다.
 */
data class SceneFact(
    @get:JsonIgnore val time: LocalDateTime,
    val scene: Int,
    @get:JsonInclude(JsonInclude.Include.NON_NULL) val burst: Int?,
    @get:JsonInclude(JsonInclude.Include.NON_NULL) @get:JsonProperty("burst_size") val burstSize: Int?,
    val neighbors: List<SceneNeighbor>,
    @get:JsonIgnore val sceneTimes: List<LocalDateTime> = emptyList(),
    @get:JsonInclude(JsonInclude.Include.NON_EMPTY) @get:JsonProperty("mentioned_dates") val mentionedDates: List<SceneDate> = emptyList(),
) {
    /** 작가 입력 꼴 보낸 때(`03-17 14:39`). */
    val at: String
        get() = format(time)

    /** 가운데 줄과 창 메시지의 시각(분 단위로 자른 것). */
    fun times(): List<LocalDateTime> = listOf(time) + neighbors.map(SceneNeighbor::time)

    /** 본인과 다른 사람이 모두 날짜를 말한 장면인지(이슈 #232). 날짜를 주고받으며 일정을 맞춘 장면이다. */
    fun exchangesDates(): Boolean = mentionedDates.any(SceneDate::self) && mentionedDates.any { date -> !date.self }

    /** 가운데 줄과 창 메시지를 보낸 날(월·일). */
    fun dates(): Set<MonthDay> = times().map(MonthDay::from).toSet()

    companion object {
        private val MONTH_DAY_TIME = DateTimeFormatter.ofPattern("MM-dd HH:mm")

        /** 작가 입력에 싣는 때 꼴 `MM-dd HH:mm`. */
        fun format(time: LocalDateTime): String = time.format(MONTH_DAY_TIME)
    }
}
