@import com.jayisthere.jobfit.controller.AnalysisDetailView

@param AnalysisDetailView view

<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>${view.getAnalysis().getCompanyName()} — JobFit Analysis</title>
    <script src="https://cdn.tailwindcss.com"></script>
</head>
<body class="bg-slate-50 text-slate-900 min-h-screen">
<div class="max-w-4xl mx-auto px-4 py-8 space-y-6">
    <div class="flex items-center justify-between">
        <a href="/" class="text-sm text-slate-600 hover:text-slate-900">&larr; Back to Dashboard</a>
        <form action="/analyses/${view.getAnalysis().getId()}/delete" method="post" onsubmit="return confirm('Delete this analysis?')"><button class="bg-rose-600 text-white" type="submit">Delete</button></form>
        <span class="text-xs text-slate-400">Analysis #${view.getAnalysis().getId()}</span>
    </div>

    <section class="bg-white p-6 rounded-xl shadow-sm border border-slate-200 flex items-center justify-between">
        <div>
            <h1 class="text-2xl font-bold">${view.getAnalysis().getCompanyName()}</h1>
            <p class="text-slate-600 mt-1">${view.getAnalysis().getRoleTitle()}</p>
        </div>
        <div class="text-center px-5 py-3 rounded-xl bg-blue-50 border border-blue-100">
            <div class="text-xs text-blue-600 font-medium">Fit Score</div>
            <div class="text-3xl font-bold text-blue-700">${view.getAnalysis().getFitScore()}</div>
        </div>
    </section>

    <div class="grid grid-cols-1 md:grid-cols-2 gap-6">
        <section class="bg-white p-6 rounded-xl shadow-sm border border-slate-200">
            <h2 class="text-base font-semibold mb-3 text-emerald-700">Matched Skills</h2>
            <div class="flex flex-wrap gap-2">
                @for(var skill : view.getMatchedSkills())
                    <span class="px-2.5 py-1 rounded-full text-xs font-medium bg-emerald-50 text-emerald-700 border border-emerald-200">
                        ${skill}
                    </span>
                @endfor
            </div>
        </section>

        <section class="bg-white p-6 rounded-xl shadow-sm border border-slate-200">
            <h2 class="text-base font-semibold mb-3 text-amber-700">Missing / Gap Skills</h2>
            <div class="flex flex-wrap gap-2">
                @for(var skill : view.getMissingSkills())
                    <span class="px-2.5 py-1 rounded-full text-xs font-medium bg-amber-50 text-amber-700 border border-amber-200">
                        ${skill}
                    </span>
                @endfor
            </div>
        </section>
    </div>

    <section class="bg-white p-6 rounded-xl shadow-sm border border-slate-200">
        <h2 class="text-base font-semibold mb-3">GitHub Evidence Citations</h2>
        <div class="space-y-3">
            @for(var citation : view.getEvidenceCitations())
                <div class="p-3.5 rounded-lg bg-slate-50 border border-slate-200">
                    <div class="font-semibold text-sm text-slate-900">${citation.getRepo()}</div>
                    <p class="text-sm text-slate-600 mt-1">${citation.getReason()}</p>
                </div>
            @endfor
        </div>
    </section>

    <section class="bg-white p-6 rounded-xl shadow-sm border border-slate-200">
        <h2 class="text-base font-semibold mb-3">Cover Letter Draft</h2>
        <p class="text-sm text-slate-700 leading-relaxed whitespace-pre-line">${view.getAnalysis().getCoverLetterDraft()}</p>
    </section>

    <section class="bg-white p-6 rounded-xl shadow-sm border border-slate-200">
        <h2 class="text-base font-semibold mb-3">Likely Technical Interview Questions</h2>
        <ol class="list-decimal list-inside space-y-2 text-sm text-slate-700">
            @for(var q : view.getInterviewQuestions())
                <li>${q}</li>
            @endfor
        </ol>
    </section>
</div>
</body>
</html>
