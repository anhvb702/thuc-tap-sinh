<#
.SYNOPSIS
  Dang ky / go Windows Scheduled Task `YourRefri-AutoFix-Runner` chay scripts\local-agent-fix.ps1
  (-ScanOpen -RetryFailedPrs -MaxIssues N) theo chu ky hoac mot gio co dinh moi ngay.

.EXAMPLE
  .\scripts\install-autofix-schedule.ps1 -DryRun                 # chi in lenh, khong chay gi
  .\scripts\install-autofix-schedule.ps1                         # moi 60 phut
  .\scripts\install-autofix-schedule.ps1 -IntervalMinutes 30 -MaxIssues 2
  .\scripts\install-autofix-schedule.ps1 -DailyAt "23:00"        # 1 lan moi ngay luc 23:00
  .\scripts\install-autofix-schedule.ps1 -Remove                 # go task

.NOTES
  Task chay duoi tai khoan nguoi dung hien tai (gh/claude/codex dang nhap theo user). Khong can quyen admin.
  Tam dung khong can go task: tao file .agents\PAUSE_AUTOFIX.
#>
[CmdletBinding()]
param(
    [int]$IntervalMinutes = 60,
    [string]$DailyAt = "",
    [int]$MaxIssues = 3,
    [switch]$Remove,
    [switch]$DryRun
)

$ErrorActionPreference = "Stop"
$TaskName = "YourRefri-AutoFix-Runner"
$RepoRoot = (Resolve-Path (Join-Path $PSScriptRoot "..")).Path
$RunnerScript = Join-Path $RepoRoot "scripts\local-agent-fix.ps1"

if ($Remove) {
    $cmd = "Unregister-ScheduledTask -TaskName '$TaskName' -Confirm:`$false"
    if ($DryRun) {
        Write-Host "[DRY-RUN] Se chay: $cmd"
        exit 0
    }
    if (Get-ScheduledTask -TaskName $TaskName -ErrorAction SilentlyContinue) {
        Unregister-ScheduledTask -TaskName $TaskName -Confirm:$false
        Write-Host "Da go task $TaskName."
    } else {
        Write-Host "Task $TaskName khong ton tai - khong can go."
    }
    exit 0
}

if ($MaxIssues -lt 1) { throw "-MaxIssues phai >= 1." }
if ($IntervalMinutes -lt 5) { throw "-IntervalMinutes phai >= 5." }
if ($DailyAt -ne "" -and $DailyAt -notmatch '^\d{2}:\d{2}$') { throw "-DailyAt phai theo dang HH:mm, vi du 23:00." }

$psArgs = "-NoProfile -ExecutionPolicy Bypass -WindowStyle Hidden -File `"$RunnerScript`" -ScanOpen -RetryFailedPrs -MaxIssues $MaxIssues"

if ($DailyAt -ne "") {
    $triggerText = "New-ScheduledTaskTrigger -Daily -At '$DailyAt'"
} else {
    $triggerText = "New-ScheduledTaskTrigger -Once -At (Get-Date).AddMinutes(1) -RepetitionInterval (New-TimeSpan -Minutes $IntervalMinutes) -RepetitionDuration (New-TimeSpan -Days 3650)"
}
$registerText = @(
    "`$action = New-ScheduledTaskAction -Execute 'powershell.exe' -Argument '$psArgs' -WorkingDirectory '$RepoRoot'",
    "`$trigger = $triggerText",
    "`$settings = New-ScheduledTaskSettingsSet -StartWhenAvailable -MultipleInstancesPolicy IgnoreNew -ExecutionTimeLimit (New-TimeSpan -Hours 2) -AllowStartIfOnBatteries -DontStopIfGoingOnBatteries",
    "Register-ScheduledTask -TaskName '$TaskName' -Action `$action -Trigger `$trigger -Settings `$settings -Description 'YourRefri Auto-Fix v2 local runner' -Force"
) -join "`n"

if ($DryRun) {
    Write-Host "[DRY-RUN] Khong chay gi tren he thong. Lenh se chay:"
    Write-Host $registerText
    exit 0
}

if (-not (Test-Path $RunnerScript)) { throw "Khong tim thay $RunnerScript" }

if ($DailyAt -ne "") {
    $trigger = New-ScheduledTaskTrigger -Daily -At $DailyAt
} else {
    $trigger = New-ScheduledTaskTrigger -Once -At (Get-Date).AddMinutes(1) `
        -RepetitionInterval (New-TimeSpan -Minutes $IntervalMinutes) -RepetitionDuration (New-TimeSpan -Days 3650)
}
$action = New-ScheduledTaskAction -Execute "powershell.exe" -Argument $psArgs -WorkingDirectory $RepoRoot
$settings = New-ScheduledTaskSettingsSet -StartWhenAvailable -MultipleInstancesPolicy IgnoreNew `
    -ExecutionTimeLimit (New-TimeSpan -Hours 2) -AllowStartIfOnBatteries -DontStopIfGoingOnBatteries

Register-ScheduledTask -TaskName $TaskName -Action $action -Trigger $trigger -Settings $settings `
    -Description "YourRefri Auto-Fix v2 local runner" -Force | Out-Null
Write-Host "Da dang ky task $TaskName (chay: $(if ($DailyAt -ne '') { "moi ngay $DailyAt" } else { "moi $IntervalMinutes phut" }), MaxIssues=$MaxIssues)."
