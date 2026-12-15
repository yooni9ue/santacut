package com.santacut.domain.analysis.service

import com.santacut.domain.analysis.model.Assessment
import com.santacut.domain.analysis.model.ScoreCache
import com.santacut.domain.analysis.model.ScoredAssessment
import com.santacut.domain.analysis.model.ScoringAttempt
import com.santacut.infrastructure.analysis.repository.ScoreCacheRepository
import org.springframework.stereotype.Service
import java.time.Instant

/**
 * 같은 채점 입력으로 처음 받은 점수([ScoreCache])를 찾고 남긴다. 같은 파일을 다시 올리면 채점 AI 대신 이 숫자를 써 총점·판정이 늘 같게 한다.
 */
@Service
class ScoreCacheService(
    private val scoreCacheRepository: ScoreCacheRepository,
) {
    /** [attempt]와 같은 채점 입력으로 남긴 점수로 만든 채점 결과. 없으면 null이다(채점 AI를 부른다). */
    fun findScored(attempt: ScoringAttempt): ScoredAssessment? =
        scoreCacheRepository.findById(attempt.digestHash).orElse(null)?.toScoredAssessment(attempt)

    /**
     * 채점 입력 해시 [digestHash]로 처음 받은 점수만 남긴다. 이미 있으면 덮어쓰지 않는다(먼저 받은 점수가 기준이다).
     * 기본 키가 정해진 엔티티의 save는 있으면 덮어쓰므로 먼저 있는지 확인한다.
     */
    fun remember(digestHash: String, assessment: Assessment, now: Instant) {
        if (scoreCacheRepository.existsById(digestHash)) return
        scoreCacheRepository.save(ScoreCache.of(digestHash, assessment, now))
    }
}
