package com.santacut.domain.analysis.model

import com.santacut.domain.global.model.UtcDatabaseTime
import com.santacut.domain.global.model.UtcInstantConverter
import jakarta.persistence.Column
import jakarta.persistence.Convert
import jakarta.persistence.Entity
import jakarta.persistence.Id
import jakarta.persistence.Table
import org.hibernate.annotations.Check
import java.time.Instant

/**
 * 같은 채점 입력(파일·본인 이름·분석 기간의 대화문, 모델·프롬프트·점수 규칙 판)으로 처음 받은 점수. 다시 올리면 채점 AI를 부르지 않고 이 숫자를 그대로 쓴다.
 * 참가자와 잇지 않은 독립 행이라 참가자를 지워도(DELETE /v1/me) 남는다. 그래서 다시 가입해 같은 파일을 올려도 같은 총점·판정이 나온다.
 * 원문을 담지 않는다: 열쇠는 채점 입력의 SHA-256 해시([digestHash])이고 나머지는 숫자와 항목 키뿐이다. 본인 한마디(quote)처럼 대화에서 고른 글은 담지 않는다.
 *
 * @property digestHash 채점 입력 해시([ScoringAttempt.digestHash]). 해시라 원문을 되살릴 수 없다.
 * @property scoreHundredths 총점(100분의 1점 단위)
 * @property components 소수 둘째 자리로 반올림한 항목 점수 JSON 숫자 배열
 * @property rawComponents 수축 전 항목별 평균 JSON 숫자 배열. 유형을 고를 때 쓴다.
 * @property lowConfidence 근거 부족 항목 키를 쉼표로 이은 값([LowConfidenceDimensions])
 * @property playfulness 장난기 성향(0~100). 모르면 null이다.
 * @property scoreBeforeHundredths 근거 부족 항목을 빼기 전 공식 합계. 옛 공식이면 null이다.
 */
@Entity
@Table(name = "score_caches")
@Check(constraints = "score_hundredths BETWEEN 0 AND 10000")
class ScoreCache(
    digestHash: String,
    scoreHundredths: Int,
    components: String,
    rawComponents: String?,
    lowConfidence: String?,
    playfulness: Int?,
    scoreBeforeHundredths: Int?,
    createdAt: Instant,
) {
    @Id
    @Column(name = "digest_hash")
    var digestHash: String = digestHash
        protected set

    @Column(name = "score_hundredths", nullable = false)
    var scoreHundredths: Int = scoreHundredths
        protected set

    @Column(name = "components", nullable = false)
    var components: String = components
        protected set

    @Column(name = "raw_components")
    var rawComponents: String? = rawComponents
        protected set

    @Column(name = "low_confidence")
    var lowConfidence: String? = lowConfidence
        protected set

    @Column(name = "playfulness")
    var playfulness: Int? = playfulness
        protected set

    @Column(name = "score_before_hundredths")
    var scoreBeforeHundredths: Int? = scoreBeforeHundredths
        protected set

    @Convert(converter = UtcInstantConverter::class)
    @Column(name = "created_at", nullable = false, columnDefinition = UtcDatabaseTime.CREATED_AT_COLUMN_DEFINITION)
    var createdAt: Instant = createdAt
        protected set

    /**
     * 저장한 숫자로 [attempt]의 채점 결과를 만든다. 프롬프트 판은 해시에 들어 있어 [attempt] 것과 같다.
     * 배지는 대화문에서 규칙으로 다시 세고, 한마디는 원문이라 저장하지 않았으므로 없다.
     */
    fun toScoredAssessment(attempt: ScoringAttempt): ScoredAssessment {
        val stored = ScoreComponents.fromColumn(components)
        val score = Score.restored(
            scoreHundredths, stored, LowConfidenceDimensions.fromColumn(lowConfidence), playfulness,
            rawComponents?.let(ScoreComponents::fromColumn) ?: stored, scoreBeforeHundredths,
        )
        return ScoredAssessment(score, attempt.prompt.version, null, EarnedBadges.countedIn(attempt.digest.turns))
    }

    companion object {
        /** 채점 입력 해시 [digestHash]로 받은 평가 [assessment]의 숫자만 옮긴다. 한마디·배지·판정 문구는 옮기지 않는다. */
        fun of(digestHash: String, assessment: Assessment, createdAt: Instant): ScoreCache = ScoreCache(
            digestHash, assessment.scoreHundredths, assessment.components, assessment.rawComponents,
            assessment.lowConfidence, assessment.playfulness, assessment.scoreBeforeHundredths, createdAt,
        )
    }
}
