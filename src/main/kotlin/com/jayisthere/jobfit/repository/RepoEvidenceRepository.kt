package com.jayisthere.jobfit.repository

import com.jayisthere.jobfit.domain.RepoEvidence
import org.springframework.data.jpa.repository.JpaRepository

interface RepoEvidenceRepository : JpaRepository<RepoEvidence, Long> {
    fun findByRepoName(repoName: String): RepoEvidence?
}
