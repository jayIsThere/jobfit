package com.jayisthere.jobfit.controller

import com.jayisthere.jobfit.domain.RepoEvidence
import com.jayisthere.jobfit.repository.RepoEvidenceRepository
import com.jayisthere.jobfit.service.GitHubSyncService
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/api/github")
class GitHubSyncController(
    private val gitHubSyncService: GitHubSyncService,
    private val repoEvidenceRepository: RepoEvidenceRepository
) {
    @PostMapping("/sync")
    fun sync(): Map<String, Any> {
        val synced = gitHubSyncService.syncRepositories()
        return mapOf(
            "syncedCount" to synced.size,
            "repos" to synced.map { it.repoName }
        )
    }

    @GetMapping("/repos")
    fun listRepos(): List<RepoEvidence> = repoEvidenceRepository.findAll()
}
