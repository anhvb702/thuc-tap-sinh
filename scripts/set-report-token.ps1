# Creates one new REPORT_SOURCE_TOKEN, stores it on GitHub and on the Cloudflare Worker,
# then starts a dry run of the report worker. The token is never printed or written to disk.
# Run it yourself; safe to run again (it rotates the token on both sides).
$ErrorActionPreference = "Stop"
$repo = "anhvb702/thuc-tap-sinh"
$config = Join-Path (Split-Path -Parent $PSScriptRoot) "tools\cloudflare-report-worker\wrangler.toml"
$OutputEncoding = [Text.Encoding]::ASCII

function Assert-LastExit([string]$step) {
    if ($LASTEXITCODE -ne 0) { throw "$step failed (exit $LASTEXITCODE). Run this script again after fixing it." }
}

# Check both logins first so a problem on either side stops us before anything changes.
gh secret list --repo $repo | Out-Null
Assert-LastExit "gh secret list"
npx --yes wrangler whoami
Assert-LastExit "wrangler whoami"
npx --yes wrangler secret list --config $config | Out-Null
if ($LASTEXITCODE -ne 0) {
    npx --yes wrangler login
    Assert-LastExit "wrangler login"
}

$bytes = New-Object byte[] 32
[Security.Cryptography.RandomNumberGenerator]::Create().GetBytes($bytes)
$token = -join ($bytes | ForEach-Object { $_.ToString("x2") })

$token | npx --yes wrangler secret put REPORT_SOURCE_TOKEN --config $config
Assert-LastExit "wrangler secret put"
# The Worker already has the new token, so retry GitHub before giving up.
foreach ($attempt in 1..3) {
    gh secret set REPORT_SOURCE_TOKEN --repo $repo --body $token
    if ($LASTEXITCODE -eq 0) { break }
    if ($attempt -lt 3) { Start-Sleep -Seconds 5 }
}
Assert-LastExit "gh secret set (Worker and GitHub tokens now differ)"
$token = $null

gh workflow run report-worker.yml --repo $repo -f dry_run=true
Assert-LastExit "gh workflow run"
Write-Host "Done. Dry run started: https://github.com/$repo/actions/workflows/report-worker.yml"
