package com.jayisthere.jobfit.service

import com.fasterxml.jackson.annotation.JsonProperty
import com.jayisthere.jobfit.domain.RepoEvidence
import com.jayisthere.jobfit.repository.RepoEvidenceRepository
import org.slf4j.LoggerFactory
import org.springframework.beans.factory.annotation.Value
import org.springframework.http.HttpHeaders
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import org.springframework.web.client.RestClient
import java.time.Instant

data class GitHubRepoDto(
    val name: String,
    val description: String? = null,
    val language: String? = null,
    val topics: List<String> = emptyList(),
    @JsonProperty("html_url")
    val htmlUrl: String,
    val fork: Boolean = false
)

@Service
class GitHubSyncService(
    private val repoEvidenceRepository: RepoEvidenceRepository,
    @Value("\${jobfit.github.username}") private val username: String,
    @Value("\${jobfit.github.token:}") private val token: String
) {
    private val log = LoggerFactory.getLogger(javaClass)

    private val restClient: RestClient = RestClient.builder()
        .baseUrl("https://api.github.com")
        .defaultHeader(HttpHeaders.USER_AGENT, "JobFit-App")
        .defaultHeader(HttpHeaders.ACCEPT, "application/vnd.github+json")
        .apply {
            if (token.isNotBlank()) {
                it.defaultHeader(HttpHeaders.AUTHORIZATION, "Bearer $token")
            }
        }
        .build()

    @Transactional
    fun syncRepositories(targetUsername: String? = null): List<RepoEvidence> {
    	val effectiveUsername = targetUsername?.takeIf { it.isNotBlank() } ?: username
        val repos = restClient.get()
            .uri("/users/{targetUsername}/repos?sort=updated&per_page=100", effectiveUsername)
            .retrieve()
            .body(Array<GitHubRepoDto>::class.java)
            ?.filter { !it.fork }
            ?: emptyList()

        log.info("Fetched {} non-fork repositories for user '{}'", repos.size, effectiveUsername)

        val now = Instant.now()
	repoEvidenceRepository.deleteAllInBatch()
	
        return repos.map { dto ->
            val readmeExcerpt = fetchReadmeExcerpt(effectiveUsername, dto.name)
            val topicsJson = toJsonArray(dto.topics)

            val existing = repoEvidenceRepository.findByRepoName(dto.name)
            val entity = if (existing != null) {
                existing.apply {
                    description = dto.description
                    primaryLanguage = dto.language
                    this.topicsJson = topicsJson
                    this.readmeExcerpt = readmeExcerpt
                    repoUrl = dto.htmlUrl
                    syncedAt = now
                }
            } else {
                RepoEvidence(
                    repoName = dto.name,
                    description = dto.description,
                    primaryLanguage = dto.language,
                    topicsJson = topicsJson,
                    readmeExcerpt = readmeExcerpt,
                    repoUrl = dto.htmlUrl,
                    syncedAt = now
                )
            }
            repoEvidenceRepository.save(entity)
        }
    }

    private fun fetchReadmeExcerpt(targetUsername: String, repoName: String): String? {
        return try {
            restClient.get()
                .uri("/repos/{targetUsername}/{repo}/readme", targetUsername, repoName)
                .header(HttpHeaders.ACCEPT, "application/vnd.github.raw+json")
                .retrieve()
                .body(String::class.java)
                ?.trim()
                ?.take(2000)
        } catch (e: Exception) {
            log.debug("No README found for {}/{}: {}", targetUsername, repoName, e.message)
            null
        }
    }

    private fun toJsonArray(items: List<String>): String {
        return items.joinToString(prefix = "[", postfix = "]") { item ->
            "\"${item.replace("\\", "\\\\").replace("\"", "\\\"")}\""
        }
    }
}
