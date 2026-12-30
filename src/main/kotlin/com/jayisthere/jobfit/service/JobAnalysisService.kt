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
import org.springframework.http.client.JdkClientHttpRequestFactory
import java.net.http.HttpClient

data class ChatCompletionRequest(
    val model: String,
    val messages: List<ChatMessage>,
    val temperature: Double = 0.1,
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
    val matchedSkills: List<Any> = emptyList(),
    val missingSkills: List<Any> = emptyList(),
    val evidenceCitations: List<EvidenceCitation> = emptyList(),
    val coverLetterDraft: String = "",
    val interviewQuestions: List<Any> = emptyList()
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
    .requestFactory(
        JdkClientHttpRequestFactory(
            HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(15))
                .build()
        ).apply {
            setReadTimeout(Duration.ofMinutes(3))
        }
    )
    .defaultHeader(HttpHeaders.AUTHORIZATION, "Bearer $apiKey")
    .defaultHeader(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)
    .defaultHeader(HttpHeaders.ACCEPT, MediaType.APPLICATION_JSON_VALUE)
    .build()

    @Transactional
    fun analyze(companyName: String, roleTitle: String, jdText: String): JobAnalysis {
        val repos = repoEvidenceRepository.findAll()
        require(repos.isNotEmpty()) { "동기화된 GitHub 레포지토리가 없습니다. 먼저 /api/github/sync를 실행하세요." }

        val evidenceSummary = buildEvidenceContext(repos.take(15))
        val systemPrompt = """
	You are a strict, evidence-based technical recruiter evaluating a candidate's GitHub repositories against a Job Description (JD).
	The JD may be written in English, German, Korean, or another language. Always read the JD carefully in its original language, then output the JSON values in English.

	### Scoring Rubric (fitScore: 0–100)
	- 0–15: Completely unrelated domain or non-technical role (e.g., babysitting, sales, retail) with no meaningful overlap.
	- 16–40: Technical role, but major required languages/frameworks are missing from the GitHub evidence.
	- 41–70: Partial match; some core skills are evidenced, but several required skills are missing.
	- 71–89: Strong match; most required skills are clearly demonstrated in the repositories.
	- 90–100: Near-complete match across both required and preferred technical qualifications.

	### Strict Rules
	1. Non-technical or unrelated JD: If the JD is not a software/IT role or has no overlap with the repositories, set fitScore between 0 and 10, leave matchedSkills empty, and clearly state in the cover letter draft that the role does not match the candidate's software engineering background.
	2. matchedSkills: ONLY include skills that appear in BOTH the JD and the provided GitHub repositories.
	3. missingSkills: ONLY include requirements explicitly mentioned in the JD text that are absent from the GitHub repositories. NEVER invent programming languages or tools not written in the JD.
	4. evidenceCitations: ONLY cite repositories that genuinely support a JD requirement. Do NOT treat a repository's own topic as a JD requirement. If no repository is relevant, return an empty list.
	5. Output ONLY valid JSON matching the required schema, with no markdown fences or extra commentary.
	6. matchedSkills, missingSkills, and interviewQuestions MUST be arrays of plain strings, NOT objects.
	
	### Required JSON Schema
	{
	  "fitScore": 75,
	  "matchedSkills": ["Java", "Spring Boot"],
	  "missingSkills": ["Kubernetes"],
	  "evidenceCitations": [
	    {"repo": "repo-name", "reason": "Brief explanation of how this repo supports a JD requirement"}
	  ],
	  "coverLetterDraft": "A concise 1-paragraph cover letter draft.",
	  "interviewQuestions": ["Question 1", "Question 2", "Question 3"]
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
        
        val request = ChatCompletionRequest(
	    model = model,
	    messages = listOf(
		ChatMessage(role = "system", content = systemPrompt),
		ChatMessage(role = "user", content = userPrompt)
	    ),
	    temperature = 0.1
	)
        
        val rawBytes = restClient.post()
	    .uri("/chat/completions")
	    .body(request)
	    .retrieve()
	    .body(ByteArray::class.java)
	    ?: throw IllegalStateException("Empty response from LLM")
        
        val rawBody = restClient.post()
    .uri("/chat/completions")
    .body(request)
    .exchange { _, response ->
        val bodyText = response.body.readAllBytes().toString(Charsets.UTF_8)
        if (response.statusCode.isError) {
            throw IllegalStateException("LLM HTTP ${response.statusCode.value()}: $bodyText")
        }
        bodyText
    } ?: throw IllegalStateException("Empty response from LLM")

        val response = try {
	    objectMapper.readValue(rawBody, ChatCompletionResponse::class.java)
	} catch (e: Exception) {
	    throw IllegalStateException("Invalid LLM JSON response: ${rawBody.take(300)}", e)
	}	

        val rawContent = response?.choices?.firstOrNull()?.message?.content
            ?: throw IllegalStateException("LLM 응답이 비어 있습니다.")

        val cleanedJson = rawContent
            .trim()
            .removePrefix("```json")
            .removePrefix("```")
            .removeSuffix("```")
            .trim()
            
	log.info("LLM JSON: {}", cleanedJson)
        val parsed = objectMapper.readValue(cleanedJson, LlmAnalysisResult::class.java)

        val analysis = JobAnalysis(
            companyName = companyName,
            roleTitle = roleTitle,
            jdText = jdText,
            fitScore = parsed.fitScore.coerceIn(0, 100),
            matchedSkillsJson = objectMapper.writeValueAsString(normalizeStringList(parsed.matchedSkills)),
    missingSkillsJson = objectMapper.writeValueAsString(normalizeStringList(parsed.missingSkills)),
    evidenceCitationsJson = objectMapper.writeValueAsString(parsed.evidenceCitations),
    coverLetterDraft = parsed.coverLetterDraft,
    interviewQuestionsJson = objectMapper.writeValueAsString(normalizeStringList(parsed.interviewQuestions))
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
    
    private fun normalizeStringList(items: List<Any>): List<String> {
	    return items.mapNotNull { item ->
		when (item) {
		    is String -> item.trim().takeIf { it.isNotBlank() }
		    is Map<*, *> -> (item["skill"] ?: item["name"] ?: item["question"] ?: item.values.firstOrNull())
		        ?.toString()?.trim()?.takeIf { it.isNotBlank() }
		    else -> item.toString().trim().takeIf { it.isNotBlank() }
		}
	    }
	}
}
