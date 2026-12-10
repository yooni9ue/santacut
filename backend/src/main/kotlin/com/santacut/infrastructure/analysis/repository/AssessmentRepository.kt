package com.santacut.infrastructure.analysis.repository

import com.santacut.domain.analysis.model.AnalysisJobStatus
import com.santacut.domain.analysis.model.Assessment
import com.santacut.domain.analysis.model.AssessmentDigest
import com.santacut.domain.ranking.model.FirstAssessment
import org.springframework.data.domain.Limit
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param

interface AssessmentRepository : JpaRepository<Assessment, String> {
    /** 참가자의 가장 최근 평가. 같은 시각이면 ID가 큰 쪽을 최신으로 본다. */
    fun findFirstByUserIdOrderByCreatedAtDescIdDesc(userId: String): Assessment?

    /** 참가자마다 가장 최근 평가 하나씩. 같은 시각이면 ID가 큰 쪽을 최신으로 본다. */
    @Query(
        """
        select a from Assessment a
        where not exists (
            select newer.id from Assessment newer
            where newer.userId = a.userId
              and (newer.createdAt > a.createdAt or (newer.createdAt = a.createdAt and newer.id > a.id))
        )
        """,
    )
    fun findLatestForEachUser(): List<Assessment>

    /** 참가자마다 시즌 첫 심사 성공 시각 하나씩. 같은 시각이면 ID가 작은 쪽을 처음으로 본다. */
    @Query(
        """
        select new com.santacut.domain.ranking.model.FirstAssessment(a.userId, a.createdAt)
        from Assessment a
        where not exists (
            select older.id from Assessment older
            where older.userId = a.userId
              and (older.createdAt < a.createdAt or (older.createdAt = a.createdAt and older.id < a.id))
        )
        """,
    )
    fun findFirstForEachUser(): List<FirstAssessment>

    /**
     * 채점 입력 해시 [digestHash]로 [status] 작업이 남긴 평가 가운데 가장 최근 것([limit]으로 한 행만 읽는다). 참가자와 상관없이 찾는다.
     * 같은 파일·같은 본인 이름이면 닉네임이 달라도 같은 점수를 주려고 쓴다.
     */
    @Query(
        """
        select a from Assessment a, AnalysisJob j
        where j.assessmentId = a.id and j.digestHash = :digestHash and j.status = :status
        order by a.createdAt desc, a.id desc
        """,
    )
    fun findScoredWithDigest(
        @Param("digestHash") digestHash: String,
        @Param("status") status: AnalysisJobStatus,
        limit: Limit,
    ): Assessment?

    /**
     * [status] 작업이 남긴 평가마다 그 채점 입력 해시(없으면 null)와 요청 해시. 순위에서 같은 제출을 합칠 때 쓴다(이슈 #226: 판과 상관없는 요청 해시로도 묶는다).
     */
    @Query(
        """
        select new com.santacut.domain.analysis.model.AssessmentDigest(j.assessmentId, j.digestHash, j.requestHash)
        from AnalysisJob j
        where j.status = :status and j.assessmentId is not null
        """,
    )
    fun findDigests(@Param("status") status: AnalysisJobStatus): List<AssessmentDigest>
}
