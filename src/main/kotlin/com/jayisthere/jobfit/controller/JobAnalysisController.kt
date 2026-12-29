package com.jayisthere.jobfit.controller

import com.jayisthere.jobfit.domain.JobAnalysis
import com.jayisthere.jobfit.repository.JobAnalysisRepository
import com.jayisthere.jobfit.service.JobAnalysisService
import jakarta.validation.Valid
import jakarta.validation.constraints.NotBlank
import org.springframework.http.HttpStatus
import org.springframework.web.bind.annotation.*
import org.springframework.web.server.ResponseStatusException

data class CreateAnalysisRequest(
    @field:NotBlank val companyName: String,
    @field:NotBlank val roleTitle: String,
    @field:NotBlank val jdText: String
)

@RestController
@RequestMapping("/api/analyses")
class JobAnalysisController(
    private val jobAnalysisService: JobAnalysisService,
    private val jobAnalysisRepository: JobAnalysisRepository
) {
    @PostMapping
    fun create(@Valid @RequestBody request: CreateAnalysisRequest): JobAnalysis {
        return jobAnalysisService.analyze(
            companyName = request.companyName,
            roleTitle = request.roleTitle,
            jdText = request.jdText
        )
    }

    @GetMapping
    fun list(): List<JobAnalysis> = jobAnalysisRepository.findAllByOrderByCreatedAtDesc()

    @GetMapping("/{id}")
    fun getOne(@PathVariable id: Long): JobAnalysis {
        return jobAnalysisRepository.findById(id)
            .orElseThrow { ResponseStatusException(HttpStatus.NOT_FOUND, "Analysis not found: $id") }
    }
}
