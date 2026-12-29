package com.jayisthere.jobfit.domain

import jakarta.persistence.*
import java.time.Instant

@Entity
@Table(name = "job_analyses")
class JobAnalysis(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long? = null,

    @Column(name = "company_name", nullable = false, length = 150)
    val companyName: String,

    @Column(name = "role_title", nullable = false, length = 150)
    val roleTitle: String,

    @Column(name = "jd_text", nullable = false, columnDefinition = "MEDIUMTEXT")
    val jdText: String,

    @Column(name = "fit_score")
    var fitScore: Int? = null,

    @Column(name = "matched_skills_json", columnDefinition = "TEXT")
    var matchedSkillsJson: String? = null,

    @Column(name = "missing_skills_json", columnDefinition = "TEXT")
    var missingSkillsJson: String? = null,

    @Column(name = "evidence_citations_json", columnDefinition = "TEXT")
    var evidenceCitationsJson: String? = null,

    @Column(name = "cover_letter_draft", columnDefinition = "MEDIUMTEXT")
    var coverLetterDraft: String? = null,

    @Column(name = "interview_questions_json", columnDefinition = "TEXT")
    var interviewQuestionsJson: String? = null,

    @Column(name = "created_at", nullable = false)
    val createdAt: Instant = Instant.now()
)
