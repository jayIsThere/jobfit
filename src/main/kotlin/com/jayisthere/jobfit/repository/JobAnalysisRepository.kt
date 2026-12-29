package com.jayisthere.jobfit.repository

import com.jayisthere.jobfit.domain.JobAnalysis
import org.springframework.data.jpa.repository.JpaRepository

interface JobAnalysisRepository : JpaRepository<JobAnalysis, Long> {
    fun findAllByOrderByCreatedAtDesc(): List<JobAnalysis>
}
