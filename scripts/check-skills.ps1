# Fails when .agents/skills and .claude/skills drift apart.
# Claude Code reads .claude/skills; Codex and agy read .agents/skills.
# pullboard-* stays Claude-only on purpose (the repo does not run pullboard).
param([string]$Root = (Split-Path -Parent $PSScriptRoot))

$agents = Join-Path $Root '.agents\skills'
$claude = Join-Path $Root '.claude\skills'

function Get-SkillFiles([string]$base) {
    $map = @{}
    foreach ($file in Get-ChildItem -LiteralPath $base -Recurse -File) {
        $relative = $file.FullName.Substring($base.Length + 1)
        if ($relative -like 'pullboard-*') { continue }
        # Compare text without line-ending differences.
        $map[$relative] = [IO.File]::ReadAllText($file.FullName) -replace "`r`n", "`n"
    }
    return $map
}

$a = Get-SkillFiles $agents
$c = Get-SkillFiles $claude
$problems = @()
foreach ($key in ($a.Keys + $c.Keys | Sort-Object -Unique)) {
    if (-not $a.ContainsKey($key)) { $problems += "missing in .agents: $key" }
    elseif (-not $c.ContainsKey($key)) { $problems += "missing in .claude: $key" }
    elseif ($a[$key] -cne $c[$key]) { $problems += "different: $key" }
}

if ($problems.Count -gt 0) {
    $problems | ForEach-Object { Write-Output $_ }
    exit 1
}
Write-Output "skills in sync: $($a.Count) files"
exit 0
