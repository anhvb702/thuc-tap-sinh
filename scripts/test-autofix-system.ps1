<#
.SYNOPSIS
  Kiem thu he thong Auto-Fix v2: unit test ham thuan, parse cu phap, kiem tra workflow,
  va 6 mutation test in-memory (moi mutation phai bi bat = KILLED).

.EXAMPLE
  powershell -ExecutionPolicy Bypass -File scripts\test-autofix-system.ps1
#>
$ErrorActionPreference = "Stop"
$RepoRoot = (Resolve-Path (Join-Path $PSScriptRoot "..")).Path
$ScriptPath = Join-Path $RepoRoot "scripts\local-agent-fix.ps1"
$WorkflowPath = Join-Path $RepoRoot ".github\workflows\issue-triage.yml"

# Nap cac ham (khong chay luong chinh)
. $ScriptPath -FunctionsOnly

$script:TotalPass = 0
$script:TotalFail = 0

function Assert-Case {
    param($Results, [string]$Name, $Actual, $Expected)
    $pass = ("$Actual" -eq "$Expected")
    $Results.Add([pscustomobject]@{ Name = $Name; Pass = $pass; Actual = "$Actual"; Expected = "$Expected" })
}

function Invoke-FunctionalSuite {
    # Tra ve danh sach ket qua; moi mutation se chay lai dung bo nay sau khi nap ban da dot bien.
    $r = New-Object System.Collections.Generic.List[object]

    # 1. Test-IsQuotaError
    Assert-Case $r "Quota: usage limit" (Test-IsQuotaError "You've hit your usage limit. Upgrade to Pro") $true
    Assert-Case $r "Quota: 429 Too Many Requests" (Test-IsQuotaError "HTTP 429 Too Many Requests") $true
    Assert-Case $r "Quota: rate limit" (Test-IsQuotaError "rate limit exceeded for model") $true
    Assert-Case $r "Quota: try again at (chi alternative nay)" (Test-IsQuotaError "Please try again at 3pm") $true
    Assert-Case $r "Quota: 429 don le" (Test-IsQuotaError "Error 429 from upstream") $true
    Assert-Case $r "Quota: khong match BUILD SUCCESSFUL" (Test-IsQuotaError "BUILD SUCCESSFUL in 2m") $false

    # 2. Get-FallbackAgent
    Assert-Case $r "Fallback: codex -> claude" (Get-FallbackAgent "codex") "claude"
    Assert-Case $r "Fallback: claude -> codex" (Get-FallbackAgent "claude") "codex"

    # 3. Test-LocalRiskGate
    $lowFiles = @("composeApp/src/commonMain/kotlin/A.kt", "composeApp/src/commonMain/kotlin/B.kt")
    Assert-Case $r "Risk: 2 file / 45 dong composeApp = LOW" (Test-LocalRiskGate -Files $lowFiles -LinesChanged 45).IsHighRisk $false
    Assert-Case $r "Risk: dung 8 file = LOW (bien)" (Test-LocalRiskGate -Files @(1..8 | ForEach-Object { "composeApp/src/F$_.kt" }) -LinesChanged 45).IsHighRisk $false
    Assert-Case $r "Risk: AndroidManifest.xml = HIGH" (Test-LocalRiskGate -Files @("composeApp/src/main/AndroidManifest.xml") -LinesChanged 10).IsHighRisk $true
    Assert-Case $r "Risk: build.gradle.kts = HIGH" (Test-LocalRiskGate -Files @("composeApp/build.gradle.kts") -LinesChanged 10).IsHighRisk $true
    Assert-Case $r "Risk: migrations/10.sqm = HIGH" (Test-LocalRiskGate -Files @("shared/src/commonMain/migrations/10.sqm") -LinesChanged 10).IsHighRisk $true
    Assert-Case $r "Risk: .github/workflows/ci.yml = HIGH" (Test-LocalRiskGate -Files @(".github/workflows/ci.yml") -LinesChanged 10).IsHighRisk $true
    Assert-Case $r "Risk: 9 file = HIGH" (Test-LocalRiskGate -Files @(1..9 | ForEach-Object { "composeApp/src/F$_.kt" }) -LinesChanged 45).IsHighRisk $true
    Assert-Case $r "Risk: 320 dong = HIGH" (Test-LocalRiskGate -Files $lowFiles -LinesChanged 320).IsHighRisk $true
    Assert-Case $r "Risk: 300 dong = LOW (bien)" (Test-LocalRiskGate -Files $lowFiles -LinesChanged 300).IsHighRisk $false

    # 4. Test-ShouldRunCrossReview
    Assert-Case $r "Cross: 20 dong composeApp = false" (Test-ShouldRunCrossReview -Files @("composeApp/a.kt") -LinesChanged 20) $false
    Assert-Case $r "Cross: 50 dong composeApp = true" (Test-ShouldRunCrossReview -Files @("composeApp/a.kt") -LinesChanged 50) $true
    Assert-Case $r "Cross: 5 dong shared/ = true" (Test-ShouldRunCrossReview -Files @("shared/src/commonMain/kotlin/X.kt") -LinesChanged 5) $true

    # 5. Test-QuotaCooldown
    $t0 = Get-Date "2026-01-01 10:00"
    Assert-Case $r "Cooldown: 1 gio sau = nghi" (Test-QuotaCooldown -DeferredAt $t0 -Now $t0.AddHours(1)) $true
    Assert-Case $r "Cooldown: dung 6 gio = chay lai (bien)" (Test-QuotaCooldown -DeferredAt $t0 -Now $t0.AddHours(6)) $false

    return , $r
}

function Write-Section([string]$Title) {
    Write-Host ""
    Write-Host "== $Title ==" -ForegroundColor Cyan
}

# ---------------------------------------------------------------- 1-4 unit
Write-Section "1-4. Unit test ham thuan (ban goc)"
$base = Invoke-FunctionalSuite
foreach ($c in $base) {
    if ($c.Pass) { $script:TotalPass++; Write-Host "  PASS  $($c.Name)" -ForegroundColor Green }
    else { $script:TotalFail++; Write-Host "  FAIL  $($c.Name) (got '$($c.Actual)', want '$($c.Expected)')" -ForegroundColor Red }
}
$baseFails = @($base | Where-Object { -not $_.Pass }).Count
Write-Host "  Tong unit: $($base.Count) case, fail $baseFails"

# ---------------------------------------------------------------- 5 parse
Write-Section "5. Parser PowerShell (0 parse errors)"
foreach ($rel in @("scripts\local-agent-fix.ps1", "scripts\install-autofix-schedule.ps1", "scripts\test-autofix-system.ps1", "scripts\set-report-token.ps1")) {
    $path = Join-Path $RepoRoot $rel
    $tokens = $null
    $errors = $null
    [void][System.Management.Automation.Language.Parser]::ParseFile($path, [ref]$tokens, [ref]$errors)
    $n = @($errors).Count
    if ($n -eq 0) { $script:TotalPass++; Write-Host "  PASS  ${rel}: 0 parse errors" -ForegroundColor Green }
    else { $script:TotalFail++; Write-Host "  FAIL  ${rel}: $n parse error(s)" -ForegroundColor Red; $errors | ForEach-Object { Write-Host "        $($_.Message)" } }
}

# ---------------------------------------------------------------- 6 workflow
Write-Section "6. issue-triage.yml co du thanh phan /autofix"
$wf = [System.IO.File]::ReadAllText($WorkflowPath, [System.Text.Encoding]::UTF8)
$wfNeedles = @('issue_comment', 'owner-command', 'context.repo.owner', '/^\s*\/autofix\b/i')
foreach ($needle in $wfNeedles) {
    if ($wf.Contains($needle)) {
        $script:TotalPass++; Write-Host "  PASS  co '$needle'" -ForegroundColor Green
    } else {
        $script:TotalFail++; Write-Host "  FAIL  thieu '$needle'" -ForegroundColor Red
    }
}

# ---------------------------------------------------------------- 6b board
Write-Section "6b. autofix-board.yml (Bang duyet Auto-Fix) co du thanh phan"
$BoardWorkflowPath = Join-Path $RepoRoot ".github\workflows\autofix-board.yml"
if (Test-Path $BoardWorkflowPath) {
    $script:TotalPass++; Write-Host "  PASS  ton tai autofix-board.yml" -ForegroundColor Green
    $bwf = [System.IO.File]::ReadAllText($BoardWorkflowPath, [System.Text.Encoding]::UTF8)
    $boardNeedles = @('autofix-board', 'context.repo.owner', 'board-approved-by-owner', 'concurrency', 'workflow_dispatch')
    foreach ($needle in $boardNeedles) {
        if ($bwf.Contains($needle)) {
            $script:TotalPass++; Write-Host "  PASS  co '$needle'" -ForegroundColor Green
        } else {
            $script:TotalFail++; Write-Host "  FAIL  thieu '$needle'" -ForegroundColor Red
        }
    }
} else {
    $script:TotalFail++; Write-Host "  FAIL  khong tim thay .github\workflows\autofix-board.yml" -ForegroundColor Red
}

# ---------------------------------------------------------------- 7 board approval recognition
Write-Section "7. local-agent-fix.ps1 nhan dien duyet tu Bang duyet & PS 5.1 JSON array"
$localScriptText = [System.IO.File]::ReadAllText($ScriptPath, [System.Text.Encoding]::UTF8)
if ($localScriptText.Contains('board-approved-by-owner')) {
    $script:TotalPass++; Write-Host "  PASS  local-agent-fix.ps1 co marker 'board-approved-by-owner'" -ForegroundColor Green
} else {
    $script:TotalFail++; Write-Host "  FAIL  local-agent-fix.ps1 thieu marker 'board-approved-by-owner'" -ForegroundColor Red
}
$emptyArr = ConvertFrom-JsonArray -JsonText "[]"
if ($emptyArr.Count -eq 0) {
    $script:TotalPass++; Write-Host "  PASS  ConvertFrom-JsonArray '[]' -> Count 0 (khong dinh bug PS 5.1)" -ForegroundColor Green
} else {
    $script:TotalFail++; Write-Host "  FAIL  ConvertFrom-JsonArray '[]' -> Count $($emptyArr.Count)" -ForegroundColor Red
}
$twoArr = ConvertFrom-JsonArray -JsonText '[{"n":1},{"n":2}]'
if ($twoArr.Count -eq 2 -and $twoArr[1].n -eq 2) {
    $script:TotalPass++; Write-Host "  PASS  ConvertFrom-JsonArray 2 phan tu -> flat array Count 2" -ForegroundColor Green
} else {
    $script:TotalFail++; Write-Host "  FAIL  ConvertFrom-JsonArray 2 phan tu sai (Count=$($twoArr.Count))" -ForegroundColor Red
}

# ---------------------------------------------------------------- 8 guards
Write-Section "8. local-agent-fix.ps1 chan lap goi AI va khoa repo"
$guardText = [System.IO.File]::ReadAllText($ScriptPath, [System.Text.Encoding]::UTF8)
foreach ($needle in @('$env:GH_REPO = $Repo', '-Add @("needs-human-triage", "agent-attempted") -Remove @("auto-fix")', 'if ($script:AiSpentOnIssue)', 'if ($script:RetryInFlight)', 'QUOTA_COOLDOWN')) {
    if ($guardText.Contains($needle)) { $script:TotalPass++; Write-Host "  PASS  co '$needle'" -ForegroundColor Green }
    else { $script:TotalFail++; Write-Host "  FAIL  thieu '$needle'" -ForegroundColor Red }
}

# ---------------------------------------------------------------- mutation
Write-Section "Mutation test in-memory (6 bien doi)"
$source = [System.IO.File]::ReadAllText($ScriptPath, [System.Text.Encoding]::UTF8)
$mutations = @(
    @{ Id = "M1 quota regex";        Find = '|try again at)';                          Replace = ')' },
    @{ Id = "M2 risk pattern";       Find = "'AndroidManifest\.xml`$'";               Replace = "'AndroidManifestX\.xml`$'" },
    @{ Id = "M3 max files";          Find = 'if ($Files.Count -gt $MaxFiles)';         Replace = 'if ($Files.Count -gt ($MaxFiles + 1))' },
    @{ Id = "M4 max lines";          Find = 'if ($LinesChanged -gt $MaxLines)';        Replace = 'if ($LinesChanged -gt ($MaxLines * 2))' },
    @{ Id = "M5 cross-review limit"; Find = 'if ($LinesChanged -gt 40)';               Replace = 'if ($LinesChanged -gt 400)' },
    @{ Id = "M6 fallback mapping";   Find = '"codex" { return "claude" }';             Replace = '"codex" { return "codex" }' }
)

$killed = 0
$mutationReport = @()
foreach ($m in $mutations) {
    $occurrences = ([regex]::Matches($source, [regex]::Escape($m.Find))).Count
    if ($occurrences -ne 1) {
        $mutationReport += "  INVALID  $($m.Id): chuoi can doi xuat hien $occurrences lan (phai = 1)"
        continue
    }
    $mutated = $source.Replace($m.Find, $m.Replace)
    # Nap ban bi dot bien vao bo nho (khong ghi file), chay lai bo test chuc nang
    . ([scriptblock]::Create($mutated)) -FunctionsOnly
    $res = Invoke-FunctionalSuite
    $failed = @($res | Where-Object { -not $_.Pass })
    if ($failed.Count -gt 0) {
        $killed++
        $mutationReport += "  KILLED   $($m.Id) (bi bat boi: $($failed[0].Name))"
    } else {
        $mutationReport += "  SURVIVED $($m.Id)"
    }
}
# Khoi phuc ban goc
. $ScriptPath -FunctionsOnly
$mutationReport | ForEach-Object { if ($_ -match 'KILLED') { Write-Host $_ -ForegroundColor Green } else { Write-Host $_ -ForegroundColor Red } }
Write-Host ("  Ket qua mutation: {0}/{1} KILLED" -f $killed, $mutations.Count)
$mutationOk = ($killed -eq $mutations.Count)

# ---------------------------------------------------------------- tong ket
Write-Section "Tong ket"
$allOk = ($script:TotalFail -eq 0) -and $mutationOk
Write-Host ("  Kiem tra thuong: PASS {0}, FAIL {1}" -f $script:TotalPass, $script:TotalFail)
Write-Host ("  Mutation: {0}/{1} KILLED" -f $killed, $mutations.Count)
if ($allOk) {
    Write-Host "  => TOAN BO PASS" -ForegroundColor Green
    exit 0
}
Write-Host "  => CO LOI" -ForegroundColor Red
exit 1
