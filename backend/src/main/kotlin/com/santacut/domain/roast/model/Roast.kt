package com.santacut.domain.roast.model

import com.santacut.domain.analysis.model.Assessment
import com.santacut.domain.global.model.ForeignKeyColumns
import com.santacut.domain.global.model.UtcDatabaseTime
import com.santacut.domain.global.model.UtcInstantConverter
import jakarta.persistence.Column
import jakarta.persistence.Convert
import jakarta.persistence.Entity
import jakarta.persistence.Id
import jakarta.persistence.Index
import jakarta.persistence.Table
import java.time.Duration
import java.time.Instant
import java.util.UUID

/**
 * 평가 하나의 팩폭 결과(「팩폭 산타」 작가 문장). 채점을 끝낸 트랜잭션에서 함께 저장한다. 평가 하나에 하나다(seed.sql의 유일 인덱스).
 * 평가나 참가자를 지우면 외래 키 삭제 규칙으로 함께 지워진다.
 *
 * 채점 직후에는 서버 대체 문장만으로 채운 결과를 작가 대기 표시([pendingSince])와 함께 먼저 저장하고([pending]), 작가가 끝나면 그 문장으로 바꾼다([complete]).
 * 대기 표시가 [RECAP_WAIT]보다 오래됐으면(작가가 아직이거나 작업자가 죽었으면) 더 기다리지 않고 저장한 대체 문장 덱을 완성본으로 본다([isPendingAt]).
 *
 * @property contentJson 검증을 통과한 문장과 대체 문장, 필드별 출처([RoastContent]) JSON. 말풍선 원문은 담지 않는다.
 * @property promptVersion 작가 프롬프트 판. 작가를 부르지 않았으면(꺼짐, 프롬프트 없음, 예산 막힘, 기능 전 평가 재사용) null이다.
 * @property model 작가 모델 ID. 작가를 부르지 않았으면 빈 문자열이다.
 * @property pendingSince 작가 문장을 기다리기 시작한 시각. 대체 문장으로 먼저 저장했을 때만 있고, 작가 결과를 반영하면 지운다.
 * @property reportJson 장문 보고서([RoastReport]) JSON. 보고서 호출이 꺼졌거나 실패했거나 아직이면 null이다.
 * @property reportPendingSince 장문 보고서를 기다리기 시작한 시각. 보고서를 부를 때만 있고, 결과(실패 포함)를 반영하면 지운다.
 * @property reportSectionsPending 보고서를 묶음([ReportSectionGroup])으로 나눠 쓸 때 아직 끝나지 않은 절 key(쉼표로 잇는다). 보고서를 기다리는데 null이면
 *   아직 아무 묶음도 끝나지 않은 것(모든 절을 쓰는 중)이고, 기다리지 않으면 늘 null이다. [reportJson]은 그때까지 끝난 묶음을 합친 보고서다.
 * @property settledAt 카드 문장과 장문 보고서를 더 기다리지 않게 된 시각(리캡 완성 시각). 대기 시간이 지나 끝났거나 이 값이 생기기 전 결과면 null이다.
 * @property reportSettledAt 장문 보고서를 더 기다리지 않게 된 시각(결과 반영, 실패 포함). 카드 문장 대기와 따로 남기며, 보고서를 부르지 않았으면 저장 시각이다.
 *   보고서 대기 시간이 지나 끝났거나 이 값이 생기기 전 결과면 null이다(이슈 #231).
 *
 * 리캡은 완성되면 고정이다. 대기 시간([RECAP_WAIT])이 지나 조회가 이미 완성본으로 보여 준 뒤에 도착한 작가·보고서 결과는 반영하지 않는다.
 * 그래서 새로 고침해도 카드·보고서의 숫자가 바뀌지 않는다.
 */
@Entity
@Table(name = "roasts", indexes = [Index(name = "roasts_user", columnList = "user_id")])
class Roast(
    id: String,
    assessmentId: String,
    userId: String,
    contentJson: String,
    promptVersion: Int?,
    model: String,
    createdAt: Instant,
    pendingSince: Instant? = null,
    reportJson: String? = null,
    reportPendingSince: Instant? = null,
    reportSectionsPending: String? = null,
    settledAt: Instant? = null,
    reportSettledAt: Instant? = null,
) {
    @Id
    @Column(name = "id")
    var id: String = id
        protected set

    @Column(name = "assessment_id", nullable = false, columnDefinition = ForeignKeyColumns.ASSESSMENT)
    var assessmentId: String = assessmentId
        protected set

    @Column(name = "user_id", nullable = false, columnDefinition = ForeignKeyColumns.PARTICIPANT)
    var userId: String = userId
        protected set

    @Column(name = "content_json", nullable = false)
    var contentJson: String = contentJson
        protected set

    @Column(name = "prompt_version")
    var promptVersion: Int? = promptVersion
        protected set

    @Column(name = "model", nullable = false)
    var model: String = model
        protected set

    @Convert(converter = UtcInstantConverter::class)
    @Column(name = "created_at", nullable = false, columnDefinition = UtcDatabaseTime.CREATED_AT_COLUMN_DEFINITION)
    var createdAt: Instant = createdAt
        protected set

    @Convert(converter = UtcInstantConverter::class)
    @Column(name = "pending_since")
    var pendingSince: Instant? = pendingSince
        protected set

    @Column(name = "report_json")
    var reportJson: String? = reportJson
        protected set

    @Convert(converter = UtcInstantConverter::class)
    @Column(name = "report_pending_since")
    var reportPendingSince: Instant? = reportPendingSince
        protected set

    @Column(name = "report_sections_pending")
    var reportSectionsPending: String? = reportSectionsPending
        protected set

    /**
     * [now]에 아직 작가 문장(카드)을 기다리는 중인지. 대기 표시가 없거나 [RECAP_WAIT]가 지났으면 거짓이고, 저장한 덱이 완성본이다.
     * 장문 보고서 대기([isReportPendingAt])와는 따로 본다. 보고서만 남았을 때 다 쓴 카드를 숨기지 않으려는 것이다.
     */
    @Convert(converter = UtcInstantConverter::class)
    @Column(name = "settled_at")
    var settledAt: Instant? = settledAt
        protected set

    @Convert(converter = UtcInstantConverter::class)
    @Column(name = "report_settled_at")
    var reportSettledAt: Instant? = reportSettledAt
        protected set

    fun isPendingAt(now: Instant): Boolean = pendingSince?.let { since -> now.isBefore(since.plus(RECAP_WAIT)) } == true

    /** [now]에 아직 장문 보고서를 기다리는 중인지. 대기 표시가 없거나 [RECAP_WAIT]가 지났으면 거짓이고, 그때 보고서가 없으면 카드만 보여 준다. */
    fun isReportPendingAt(now: Instant): Boolean = reportPendingSince?.let { since -> now.isBefore(since.plus(RECAP_WAIT)) } == true

    /**
     * [now]에 장문 보고서 결과 [json]을 반영하고 보고서 대기 표시를 지운다. 보고서가 떨어졌거나 실패했으면 [json]이 null이고, 대기만 끝낸다(카드로 보여 준다).
     * 보고서를 기다리지 않았거나 대기 시간이 이미 지났으면(조회가 이미 완성본으로 보여 줬으면) 바꾸지 않고 거짓이다.
     */
    fun completeReport(json: String?, now: Instant): Boolean {
        if (!isReportPendingAt(now)) return false
        reportJson = json
        reportPendingSince = null
        reportSectionsPending = null
        reportSettledAt = now
        settleIfDone(now)
        return true
    }

    /**
     * [now]에 아직 쓰는 중인 보고서 절 key(보고서 순서). 보고서를 기다리지 않으면 비었다. 아직 아무 묶음도 끝나지 않았으면(한 번에 다 쓰는 흐름 포함) 모든 절이다.
     */
    fun pendingReportSectionsAt(now: Instant): List<String> = if (isReportPendingAt(now)) pendingKeys() else emptyList()

    /**
     * 끝난 묶음 [keys]의 결과를 반영한다. [json]은 그 묶음을 지금까지 끝난 묶음과 합친 보고서다(묶음이 실패했으면 합치지 않은 그대로다).
     * 남은 묶음이 없으면 보고서 대기를 끝낸다. 보고서를 기다리지 않거나 대기 시간이 이미 지났거나 그 묶음이 이미 끝났으면 바꾸지 않고 거짓이다.
     */
    fun applyReportPart(keys: List<String>, json: String?, now: Instant): Boolean {
        if (!isReportPendingAt(now)) return false
        val pending = pendingKeys()
        if (keys.none(pending::contains)) return false
        reportJson = json
        val left = pending - keys.toSet()
        reportSectionsPending = left.joinToString(KEY_SEPARATOR).ifEmpty { null }
        if (left.isEmpty()) {
            reportPendingSince = null
            reportSettledAt = now
        }
        settleIfDone(now)
        return true
    }

    /**
     * 남은 묶음을 기다리지 않고 보고서 대기를 끝낸다(묶음이 시간 안에 끝나지 않았거나 실행기가 멈췄을 때). 판결 묶음이 끝났으면 그때까지 합친 보고서를 남기고,
     * 아니면 보고서 없이 끝낸다. 기다리지 않았거나 대기 시간이 이미 지났으면 바꾸지 않고 거짓이다.
     */
    fun finishReport(now: Instant): Boolean = completeReport(visibleReportJson(), now)

    /** 보여 줄 수 있는 보고서 JSON. 판결 절(ruling)이 아직 끝나지 않았으면(대기 시간이 지났어도) 다른 묶음만 있는 보고서라 보여 주지 않는다. */
    fun visibleReportJson(): String? = reportJson.takeUnless { reportPendingSince != null && ReportSectionKind.RULING.key in pendingKeys() }

    /** [now]에 다 쓴(더 기다리지 않는) 보고서가 있는지. 같은 입력 재사용이 지난 보고서를 옮길지 새로 쓸지 가른다. */
    fun hasReportAt(now: Instant): Boolean = !isReportPendingAt(now) && visibleReportJson() != null

    private fun pendingKeys(): List<String> = reportSectionsPending?.split(KEY_SEPARATOR)?.filter(String::isNotEmpty) ?: ReportSectionKind.keys()

    /**
     * [now]에 작가가 쓴 결과 [draft]로 대체 문장을 바꾸고 대기 표시를 지운다.
     * 이미 작가 결과를 반영했거나 대기 시간이 지났으면(조회가 대체 문장 덱을 이미 완성본으로 보여 줬으면) 바꾸지 않고 거짓이다. 늦게 온 문장으로 완성본을 바꾸지 않는다.
     */
    fun complete(draft: RoastDraft, now: Instant): Boolean {
        if (!isPendingAt(now)) return false
        contentJson = draft.contentJson
        promptVersion = draft.promptVersion
        model = draft.model
        pendingSince = null
        settleIfDone(now)
        return true
    }

    /** 카드 문장도 장문 보고서도 더 기다리지 않으면 [now]를 리캡 완성 시각으로 남긴다. */
    private fun settleIfDone(now: Instant) {
        if (pendingSince == null && reportPendingSince == null) settledAt = now
    }

    /**
     * 같은 채점 입력으로 다시 낸 새 평가 [assessment]에 이 결과를 옮겨 적는다. 장문 보고서를 이번 작업에서 새로 쓰면([reportPlanned]) 보고서 대기를 [copiedAt]부터 센다
     * (옮길 보고서가 없을 때만 새로 쓴다). [carryReport]가 거짓이면(보고서 호출이 꺼져 있으면) 카드만 옮기고 보고서는 옮기지 않는다.
     */
    fun copyFor(assessment: Assessment, copiedAt: Instant, reportPlanned: Boolean = false, carryReport: Boolean = true): Roast = Roast(
        UUID.randomUUID().toString(), assessment.id, assessment.userId, contentJson, promptVersion, model, copiedAt,
        reportJson = visibleReportJson().takeUnless { reportPlanned || !carryReport }, reportPendingSince = copiedAt.takeIf { reportPlanned },
        settledAt = copiedAt.takeUnless { reportPlanned }, reportSettledAt = copiedAt.takeUnless { reportPlanned },
    )

    companion object {
        private const val KEY_SEPARATOR = ","

        /**
         * 작가 문장을 기다리는 최대 시간. 프론트 결과 화면은 `ranking_pending`이 참인 동안 3초마다 40번(약 2분) 리캡을 다시 부르므로,
         * 결과 화면이 뜬 뒤 그 안에 대기가 끝나 완성 덱(작가 문장 또는 대체 문장)을 받게 2분보다 짧게 둔다. 작가는 보통 45~90초 걸린다.
         */
        val RECAP_WAIT: Duration = Duration.ofSeconds(100)

        /**
         * [assessment]의 작가 문장을 기다리며 대체 문장 결과 [fallback]을 먼저 저장한다. 대기는 [recordedAt]부터다.
         * 장문 보고서도 부르면([reportPlanned]) 보고서 대기도 같은 시각부터 센다.
         */
        fun pending(assessment: Assessment, fallback: RoastDraft, recordedAt: Instant, reportPlanned: Boolean = false): Roast = Roast(
            UUID.randomUUID().toString(), assessment.id, assessment.userId, fallback.contentJson, fallback.promptVersion, fallback.model, recordedAt, recordedAt,
            reportPendingSince = recordedAt.takeIf { reportPlanned }, reportSettledAt = recordedAt.takeUnless { reportPlanned },
        )

        /**
         * [assessment]의 팩폭 결과. 문장과 JSON은 [draft]에 미리 만들어 둔 것이다. 옮겨 적을 장문 보고서 [reportJson]이 있으면 함께 싣는다.
         * 장문 보고서를 새로 쓰면([reportPlanned]) 보고서 대기를 [recordedAt]부터 센다.
         */
        fun record(assessment: Assessment, draft: RoastDraft, recordedAt: Instant, reportJson: String? = null, reportPlanned: Boolean = false): Roast = Roast(
            UUID.randomUUID().toString(), assessment.id, assessment.userId, draft.contentJson, draft.promptVersion, draft.model, recordedAt,
            reportJson = reportJson, reportPendingSince = recordedAt.takeIf { reportPlanned }, settledAt = recordedAt.takeUnless { reportPlanned },
            reportSettledAt = recordedAt.takeUnless { reportPlanned },
        )
    }
}
