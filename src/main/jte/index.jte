@import java.util.List
@import com.jayisthere.jobfit.domain.RepoEvidence
@import com.jayisthere.jobfit.domain.JobAnalysis

@param List<RepoEvidence> repos
@param List<JobAnalysis> analyses
@param String message = null
@param String error = null
@param boolean passcodeEnabled = false
@param boolean isUnlocked = true

<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>JobFit — Evidence-Based Job Analyzer</title>
    <script src="https://cdn.tailwindcss.com"></script>
</head>
<body class="bg-slate-50 text-slate-900 min-h-screen">
<div class="max-w-5xl mx-auto px-4 py-8 space-y-8">
    <header class="flex items-center justify-between border-b border-slate-200 pb-4">
        <div>
            <h1 class="text-2xl font-bold tracking-tight">JobFit</h1>
            <p class="text-sm text-slate-500">Evidence-based job description analyzer powered by GitHub &amp; AI</p>
        </div>
        <form action="/sync" method="post" class="flex items-center gap-2">
            <input type="text" name="username" placeholder="GitHub username (default: jayIsThere)"
       class="px-3 py-2 border border-slate-300 rounded-lg text-sm focus:outline-none focus:ring-2 focus:ring-slate-900">
            <button type="submit"
                    class="px-4 py-2 bg-slate-900 text-white text-sm font-medium rounded-lg hover:bg-slate-700 transition">
                Sync GitHub (${repos.size()})
            </button>
        </form>
    </header>
    
    @if(passcodeEnabled)
      <div class="flex items-center justify-between p-3 rounded-lg bg-slate-100 border border-slate-200 text-sm">
          @if(isUnlocked)
              <span class="text-emerald-700 font-medium">Unlocked — Sync, Analyze, and Delete enabled</span>
              <form action="/lock" method="post">
                  <button type="submit" class="px-3 py-1 bg-slate-700 text-white text-xs rounded-md hover:bg-slate-900">
                      Lock
                  </button>
              </form>
          @else
              <span class="text-slate-600">Read-only mode — Enter passcode to run analyses or modify data</span>
              <form action="/unlock" method="post" class="flex items-center gap-2">
                  <input type="password" name="passcode" placeholder="Passcode" required
                         class="px-2.5 py-1 border border-slate-300 rounded-md text-xs bg-white">
                  <button type="submit" class="px-3 py-1 bg-slate-900 text-white text-xs rounded-md hover:bg-slate-700">
                      Unlock
                  </button>
              </form>
          @endif
      </div>
  @endif

    @if(message != null)
        <div class="p-4 rounded-lg bg-emerald-50 border border-emerald-200 text-emerald-800 text-sm">
            ${message}
        </div>
    @endif

    @if(error != null)
        <div class="p-4 rounded-lg bg-rose-50 border border-rose-200 text-rose-800 text-sm">
            ${error}
        </div>
    @endif

    <div class="grid grid-cols-1 md:grid-cols-3 gap-6">
        <section class="md:col-span-2 bg-white p-6 rounded-xl shadow-sm border border-slate-200">
            <h2 class="text-lg font-semibold mb-4">New Job Description Analysis</h2>
            <form action="/analyze" method="post" class="space-y-4">
                <div class="grid grid-cols-1 sm:grid-cols-2 gap-4">
                    <div>
                        <label class="block text-sm font-medium text-slate-700 mb-1">Company</label>
                        <input type="text" name="companyName" required placeholder="e.g. rechenwerk GmbH"
                               class="w-full px-3 py-2 border border-slate-300 rounded-lg text-sm focus:outline-none focus:ring-2 focus:ring-slate-900">
                    </div>
                    <div>
                        <label class="block text-sm font-medium text-slate-700 mb-1">Role Title</label>
                        <input type="text" name="roleTitle" required placeholder="e.g. Junior Backend Developer"
                               class="w-full px-3 py-2 border border-slate-300 rounded-lg text-sm focus:outline-none focus:ring-2 focus:ring-slate-900">
                    </div>
                </div>
                <div>
                    <label class="block text-sm font-medium text-slate-700 mb-1">Job Description (JD)</label>
                    <textarea name="jdText" rows="7" required placeholder="Paste the full job description here..."
                              class="w-full px-3 py-2 border border-slate-300 rounded-lg text-sm focus:outline-none focus:ring-2 focus:ring-slate-900"></textarea>
                </div>
                <button type="submit"
                        class="w-full py-2.5 bg-blue-600 text-white text-sm font-semibold rounded-lg hover:bg-blue-700 transition">
                    Analyze Fit with AI
                </button>
            </form>
        </section>

        <section class="bg-white p-6 rounded-xl shadow-sm border border-slate-200">
            <h2 class="text-lg font-semibold mb-3">Synced Repositories</h2>
            @if(repos.isEmpty())
                <p class="text-sm text-slate-500">No repositories synced yet. Click "Sync GitHub" above to fetch evidence.</p>
            @else
                <ul class="space-y-2.5 max-h-80 overflow-y-auto pr-1">
                    @for(var repo : repos)
                    <li class="p-2.5 rounded-lg bg-slate-50 border border-slate-100 flex items-center justify-between gap-2">
                        <div class="min-w-0">
                            <a href="${repo.getRepoUrl()}" target="_blank" class="text-sm font-medium text-blue-600 hover:underline break-all">
                                ${repo.getRepoName()}
                            </a>
                            @if(repo.getPrimaryLanguage() != null)
                                <span class="ml-2 text-xs px-2 py-0.5 rounded bg-slate-200 text-slate-700">
                                    ${repo.getPrimaryLanguage()}
                                </span>
                            @endif
                        </div>
                        <form method="post" action="/repos/${repo.getId()}/delete" class="shrink-0">
                            <button type="submit"
                                    title="Remove repository"
                                    class="text-xs text-slate-400 hover:text-rose-600 px-1.5 py-0.5 rounded transition">
                                ✕
                            </button>
                        </form>
                    </li>
                @endfor
                </ul>
            @endif
        </section>
    </div>

    <section class="bg-white p-6 rounded-xl shadow-sm border border-slate-200">
        <h2 class="text-lg font-semibold mb-4">Recent Analyses</h2>
        @if(analyses.isEmpty())
            <p class="text-sm text-slate-500">No analyses yet.</p>
        @else
            <div class="divide-y divide-slate-100">
                @for(var item : analyses)
                    <a href="/analyses/${item.getId()}" class="py-3 flex items-center justify-between hover:bg-slate-50 px-2 rounded-lg transition">
                        <div>
                            <div class="font-medium text-slate-900">${item.getCompanyName()} — ${item.getRoleTitle()}</div>
                            <div class="text-xs text-slate-500 mt-0.5">${item.getCreatedAt().toString()}</div>
                        </div>
                        <div class="text-sm font-bold px-3 py-1 rounded-full bg-blue-50 text-blue-700">
                            ${item.getFitScore()} / 100
                        </div>
                    </a>
                @endfor
            </div>
        @endif
    </section>
</div>
</body>
</html>
