package com.jayisthere.jobfit.service

import com.fasterxml.jackson.annotation.JsonProperty
import com.jayisthere.jobfit.domain.JobAnalysis
import com.jayisthere.jobfit.domain.RepoEvidence
import com.jayisthere.jobfit.repository.JobAnalysisRepository
import com.jayisthere.jobfit.repository.RepoEvidenceRepository
import org.slf4j.LoggerFactory
import org.springframework.beans.factory.annotation.Value
import org.springframework.http.HttpHeaders
import org.springframework.http.MediaType
import org.springframework.http.client.SimpleClientHttpRequestFactory
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import org.springframework.web.client.RestClient
import tools.jackson.databind.ObjectMapper
import java.time.Duration

data class ChatCompletionRequest(
    val model: String,
    val messages: List<ChatMessage>,
    val temperature: Double = 0.2,
    @JsonProperty("response_format")
    val responseFormat: Map<String, String> = mapOf("type" to "json_object")
)

data class ChatMessage(
    val role: String,
    val content: String
)

data class ChatCompletionResponse(
    val choices: List<ChatChoice> = emptyList()
)

data class ChatChoice(
    val message: ChatMessage? = null
)

data class EvidenceCitation(
    val repo: String = "",
    val reason: String = ""
)

data class LlmAnalysisResult(
    val fitScore: Int = 0,
    val matchedSkills: List<String> = emptyList(),
    val missingSkills: List<String> = emptyList(),
    val evidenceCitations: List<EvidenceCitation> = emptyList(),
    val coverLetterDraft: String = "",
    val interviewQuestions: List<String> = emptyList()
)

@Service
class JobAnalysisService(
    private val repoEvidenceRepository: RepoEvidenceRepository,
    private val jobAnalysisRepository: JobAnalysisRepository,
    private val objectMapper: ObjectMapper,
    @Value("\${jobfit.llm.base-url}") private val baseUrl: String,
    @Value("\${jobfit.llm.api-key}") private val apiKey: String,
    @Value("\${jobfit.llm.model}") private val model: String
) {
    private val log = LoggerFactory.getLogger(javaClass)

    private val restClient: RestClient = RestClient.builder()
        .baseUrl(baseUrl)
        .requestFactory(SimpleClientHttpRequestFactory().apply {
            setConnectTimeout(Duration.ofSeconds(10))
            setReadTimeout(Duration.ofMinutes(3))
        })
        .defaultHeader(HttpHeaders.AUTHORIZATION, "Bearer $apiKey")
        .defaultHeader(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)
        .build()

    @Transactional
    fun analyze(companyName: String, roleTitle: String, jdText: String): JobAnalysis {
        val repos = repoEvidenceRepository.findAll()
        require(repos.isNotEmpty()) { "동기화된 GitHub 레포지토리가 없습니다. 먼저 /api/github/sync를 실행하세요." }

        val evidenceSummary = buildEvidenceContext(repos.take(15))
        val systemPrompt = """
            You are a strict, evidence-based technical recruiter and career analyst.
            Compare the candidate's actual GitHub repository evidence against the target Job Description (JD).
            Never invent experience that is not backed by the provided repositories.
            Respond ONLY with a valid JSON object matching this exact schema:
            {
              "fitScore": <integer 0-100>,
              "matchedSkills": ["skill1", "skill2"],
              "missingSkills": ["skill1", "skill2"],
              "evidenceCitations": [
                {"repo": "repo-name", "reason": "how this repo proves a JD requirement"}
              ],
              "coverLetterDraft": "concise, evidence-backed cover letter paragraph in the same language as the JD",
              "interviewQuestions": ["likely technical question 1", "likely technical question 2", "likely technical question 3"]
            }
        """.trimIndent()

        val userPrompt = """
            [Target Company]: $companyName
            [Target Role]: $roleTitle

            [Job Description]
            $jdText

            [Candidate GitHub Evidence]
            $evidenceSummary
        """.trimIndent()

        log.info("Requesting LLM analysis for {} - {} using model '{}'", companyName, roleTitle, model)

        val response = restClient.post()
            .uri("/chat/completions")
            .body(
                ChatCompletionRequest(
                    model = model,
                    messages = listOf(
                        ChatMessage("system", systemPrompt),
                        ChatMessage("user", userPrompt)
                    )
                )
            )
            .retrieve()
            .body(ChatCompletionResponse::class.java)

        val rawContent = response?.choices?.firstOrNull()?.message?.content
            ?: throw IllegalStateException("LLM 응답이 비어 있습니다.")

        val cleanedJson = rawContent
            .trim()
            .removePrefix("```json")
            .removePrefix("```")
            .removeSuffix("```")
            .trim()

        val parsed = objectMapper.readValue(cleanedJson, LlmAnalysisResult::class.java)

        val analysis = JobAnalysis(
            companyName = companyName,
            roleTitle = roleTitle,
            jdText = jdText,
            fitScore = parsed.fitScore.coerceIn(0, 100),
            matchedSkillsJson = objectMapper.writeValueAsString(parsed.matchedSkills),
            missingSkillsJson = objectMapper.writeValueAsString(parsed.missingSkills),
            evidenceCitationsJson = objectMapper.writeValueAsString(parsed.evidenceCitations),
            coverLetterDraft = parsed.coverLetterDraft,
            interviewQuestionsJson = objectMapper.writeValueAsString(parsed.interviewQuestions)
        )

        return jobAnalysisRepository.save(analysis)
    }

    private fun buildEvidenceContext(repos: List<RepoEvidence>): String {
        return repos.joinToString("\n---\n") { repo ->
            buildString {
                appendLine("Repo: ${repo.repoName} (${repo.repoUrl})")
                appendLine("Language: ${repo.primaryLanguage ?: "Unknown"}")
                if (!repo.description.isNullOrBlank()) appendLine("Description: ${repo.description}")
                if (!repo.topicsJson.isNullOrBlank() && repo.topicsJson != "[]") appendLine("Topics: ${repo.topicsJson}")
                if (!repo.readmeExcerpt.isNullOrBlank()) {
                    appendLine("README Excerpt: ${repo.readmeExcerpt!!.take(600)}")
                }
            }.trim()
        }
    }
}
