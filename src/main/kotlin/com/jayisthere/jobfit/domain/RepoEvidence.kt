package com.jayisthere.jobfit.domain

import jakarta.persistence.*
import java.time.Instant

@Entity
@Table(name = "repo_evidence")
class RepoEvidence(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long? = null,

    @Column(name = "repo_name", nullable = false, unique = true, length = 120)
    val repoName: String,

    @Column(columnDefinition = "TEXT")
    var description: String? = null,

    @Column(name = "primary_language", length = 60)
    var primaryLanguage: String? = null,

    @Column(name = "topics_json", columnDefinition = "TEXT")
    var topicsJson: String? = null,

    @Column(name = "dependencies_json", columnDefinition = "TEXT")
    var dependenciesJson: String? = null,

    @Column(name = "readme_excerpt", columnDefinition = "TEXT")
    var readmeExcerpt: String? = null,

    @Column(name = "repo_url", nullable = false, length = 255)
    var repoUrl: String,

    @Column(name = "synced_at", nullable = false)
    var syncedAt: Instant = Instant.now()
)
