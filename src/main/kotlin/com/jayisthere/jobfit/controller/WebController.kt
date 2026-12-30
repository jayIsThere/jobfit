package com.jayisthere.jobfit.controller

import com.jayisthere.jobfit.domain.JobAnalysis
import com.jayisthere.jobfit.repository.JobAnalysisRepository
import com.jayisthere.jobfit.repository.RepoEvidenceRepository
import com.jayisthere.jobfit.service.EvidenceCitation
import com.jayisthere.jobfit.service.GitHubSyncService
import com.jayisthere.jobfit.service.JobAnalysisService
import org.springframework.http.HttpStatus
import org.springframework.stereotype.Controller
import org.springframework.ui.Model
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.server.ResponseStatusException
import org.springframework.web.servlet.mvc.support.RedirectAttributes
import tools.jackson.databind.ObjectMapper

data class AnalysisDetailView(
    val analysis: JobAnalysis,
    val matchedSkills: List<String>,
    val missingSkills: List<String>,
    val evidenceCitations: List<EvidenceCitation>,
    val interviewQuestions: List<String>
)

@Controller
class WebController(
    private val repoEvidenceRepository: RepoEvidenceRepository,
    private val jobAnalysisRepository: JobAnalysisRepository,
    private val gitHubSyncService: GitHubSyncService,
    private val jobAnalysisService: JobAnalysisService,
    private val objectMapper: ObjectMapper
) {
    @GetMapping("/")
    fun index(model: Model): String {
        model.addAttribute("repos", repoEvidenceRepository.findAll())
        model.addAttribute("analyses", jobAnalysisRepository.findAllByOrderByCreatedAtDesc())
        return "index"
    }

    @PostMapping("/sync")
    fun syncRepos(
    	@RequestParam(required = false) username: String?, 
    	redirectAttributes: RedirectAttributes
    ): String {
        
        return try {
        val synced = if (username.isNullOrBlank()) {
        	gitHubSyncService.syncRepositories()
        } else {
        	gitHubSyncService.syncRepositories(username.trim())
        }
        	redirectAttributes.addFlashAttribute("message", "Synced ${synced.size} GitHub repositories.")
        	"redirect:/"
        } catch (e: Exception) {
    	  redirectAttributes.addFlashAttribute("error", "Sync failed: ${e.message}")
          "redirect:/"
        }
    }
    
    @PostMapping("/repos/{id}/delete")
	fun deleteRepo(@PathVariable id: Long, redirectAttributes: RedirectAttributes): String {
	    repoEvidenceRepository.deleteById(id)
	    redirectAttributes.addFlashAttribute("message", "Repository removed from analysis list.")
	    return "redirect:/"
	}
    
    @PostMapping("/analyses/{id}/delete")
    fun deleteAnalysis(
    	@PathVariable id: Long,
    	redirectAttributes: RedirectAttributes
    ): String {
    	return try {
    	  jobAnalysisRepository.deleteById(id)
    	  redirectAttributes.addFlashAttribute("message", "Analysis #$id deleted.")
    	  "redirect:/"
    	} catch (e: Exception) {
    	  redirectAttributes.addFlashAttribute("error", "Analysis couldn't be deleted: ${e.message}")
          "redirect:/"
        }
    }
    

    @PostMapping("/analyze")
    fun analyze(
        @RequestParam companyName: String,
        @RequestParam roleTitle: String,
        @RequestParam jdText: String,
        redirectAttributes: RedirectAttributes
    ): String {
        return try {
            val saved = jobAnalysisService.analyze(companyName, roleTitle, jdText)
            "redirect:/analyses/${saved.id}"
        } catch (e: Exception) {
            redirectAttributes.addFlashAttribute("error", "Analysis failed: ${e.message}")
            "redirect:/"
        }
    }

    @GetMapping("/analyses/{id}")
    fun detail(@PathVariable id: Long, model: Model): String {
        val analysis = jobAnalysisRepository.findById(id)
            .orElseThrow { ResponseStatusException(HttpStatus.NOT_FOUND, "Analysis not found: $id") }

        val view = AnalysisDetailView(
            analysis = analysis,
            matchedSkills = parseStringList(analysis.matchedSkillsJson),
            missingSkills = parseStringList(analysis.missingSkillsJson),
            evidenceCitations = parseCitations(analysis.evidenceCitationsJson),
            interviewQuestions = parseStringList(analysis.interviewQuestionsJson)
        )
        model.addAttribute("view", view)
        return "detail"
    }

    private fun parseStringList(json: String?): List<String> {
        if (json.isNullOrBlank()) return emptyList()
        return runCatching {
            objectMapper.readValue(json, Array<String>::class.java).toList()
        }.getOrDefault(emptyList())
    }

    private fun parseCitations(json: String?): List<EvidenceCitation> {
        if (json.isNullOrBlank()) return emptyList()
        return runCatching {
            objectMapper.readValue(json, Array<EvidenceCitation>::class.java).toList()
        }.getOrDefault(emptyList())
    }
}
