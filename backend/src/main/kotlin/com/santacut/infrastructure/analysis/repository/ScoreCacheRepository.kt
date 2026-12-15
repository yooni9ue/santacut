package com.santacut.infrastructure.analysis.repository

import com.santacut.domain.analysis.model.ScoreCache
import org.springframework.data.jpa.repository.JpaRepository

interface ScoreCacheRepository : JpaRepository<ScoreCache, String>
