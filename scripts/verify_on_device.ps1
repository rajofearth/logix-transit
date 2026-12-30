param(
    [string]$ApkPath = "P:\Projects\MIT-AWS-MLH\app\build\outputs\apk\debug\app-debug.apk",
    [string]$AdbPath = "P:\Applications\Android\Sdk\platform-tools\adb.exe",
    [string]$PackageName = "com.logix.transit",
    [string]$MainActivity = "com.logix.transit/.MainActivity",
    [string]$ScreenshotPath = "P:\Projects\MIT-AWS-MLH\screenshots\launch.png",
    [int]$SettleSeconds = 4
)

$ErrorActionPreference = "Stop"

function Fail($Message) {
    Write-Error $Message
    exit 1
}

if (-not (Test-Path -LiteralPath $AdbPath)) {
    Fail "adb not found at: $AdbPath"
}

if (-not (Test-Path -LiteralPath $ApkPath)) {
    Fail "APK not found at: $ApkPath"
}

# Verify a device is connected and online
$devicesOutput = & $AdbPath devices | Out-String
$onlineDevices = ($devicesOutput -split "`r?`n") | Where-Object { $_ -match "\tdevice$" }
if (-not $onlineDevices) {
    Fail "No online Android device detected.`n$devicesOutput"
}
Write-Host "Device connected: $($onlineDevices -join ', ')" -ForegroundColor Cyan

# 1. Install APK
Write-Host "`n[1/5] Installing APK: $ApkPath" -ForegroundColor Yellow
$installOutput = & $AdbPath install -r $ApkPath 2>&1 | Out-String
Write-Host $installOutput.Trim()
if ($LASTEXITCODE -ne 0 -or $installOutput -notmatch "Success") {
    Fail "APK install failed."
}

# 2. Clear logcat and force-stop previous instance for clean cold start
Write-Host "`n[2/5] Clearing logcat and cold-launching $MainActivity" -ForegroundColor Yellow
& $AdbPath shell am force-stop $PackageName | Out-Null
& $AdbPath logcat -c
$launchOutput = & $AdbPath shell am start -W -n $MainActivity 2>&1 | Out-String
Write-Host $launchOutput.Trim()
if ($LASTEXITCODE -ne 0) {
    Fail "Failed to launch $MainActivity"
}

$totalTimeMatch = [regex]::Match($launchOutput, "TotalTime:\s*(\d+)")
if ($totalTimeMatch.Success) {
    $totalTimeMs = $totalTimeMatch.Groups[1].Value
    Write-Host "Cold launch TotalTime: $totalTimeMs ms" -ForegroundColor Green
} else {
    Write-Host "Cold launch TotalTime: not reported" -ForegroundColor DarkYellow
}

# 3. Wait and capture memory info
Write-Host "`n[3/5] Waiting $SettleSeconds seconds, then reading meminfo..." -ForegroundColor Yellow
Start-Sleep -Seconds $SettleSeconds
$memInfo = & $AdbPath shell dumpsys meminfo $PackageName 2>&1 | Out-String
$totalPssMatch = [regex]::Match($memInfo, "TOTAL PSS:\s*(\d+)")
if (-not $totalPssMatch.Success) {
    $totalPssMatch = [regex]::Match($memInfo, "(?m)^\s*TOTAL\s+(\d+)\s+")
}

if ($totalPssMatch.Success) {
    $pssKb = [double]$totalPssMatch.Groups[1].Value
    $pssMb = [math]::Round($pssKb / 1024, 2)
    Write-Host "Total PSS: $pssMb MB ($pssKb KB)" -ForegroundColor Green
} else {
    Write-Host "Could not parse TOTAL PSS from dumpsys meminfo." -ForegroundColor DarkYellow
    Write-Host $memInfo
}

# 4. Check logcat for crashes in this package
Write-Host "`n[4/5] Checking logcat for FATAL EXCEPTION / AndroidRuntime crashes..." -ForegroundColor Yellow
$logcatDump = & $AdbPath logcat -d 2>&1 | Out-String
$crashLines = ($logcatDump -split "`r?`n") | Where-Object {
    ($_ -match "FATAL EXCEPTION" -or $_ -match "AndroidRuntime") -and $_ -match [regex]::Escape($PackageName)
}

if ($crashLines) {
    Write-Host "CRASH DETECTED for ${PackageName}:" -ForegroundColor Red
    $crashLines | ForEach-Object { Write-Host $_ -ForegroundColor Red }
    $hasCrash = $true
} else {
    # Also surface any FATAL EXCEPTION block mentioning the package within a few lines
    $lines = $logcatDump -split "`r?`n"
    $blockHits = New-Object System.Collections.Generic.List[string]
    for ($i = 0; $i -lt $lines.Length; $i++) {
        if ($lines[$i] -match "FATAL EXCEPTION") {
            $end = [math]::Min($i + 10, $lines.Length - 1)
            $snippet = ($lines[$i..$end]) -join "`n"
            if ($snippet -match [regex]::Escape($PackageName)) {
                $blockHits.Add($snippet)
            }
        }
    }
    if ($blockHits.Count -gt 0) {
        Write-Host "CRASH DETECTED for ${PackageName}:" -ForegroundColor Red
        $blockHits | ForEach-Object { Write-Host $_ -ForegroundColor Red }
        $hasCrash = $true
    } else {
        Write-Host "No FATAL EXCEPTION or AndroidRuntime crashes found for $PackageName." -ForegroundColor Green
        $hasCrash = $false
    }
}

# 5. Capture screenshot (using cmd.exe redirect so PNG binary bytes stay intact)
Write-Host "`n[5/5] Capturing screenshot to: $ScreenshotPath" -ForegroundColor Yellow
$screenshotDir = Split-Path -Parent $ScreenshotPath
if ($screenshotDir -and -not (Test-Path -LiteralPath $screenshotDir)) {
    New-Item -ItemType Directory -Path $screenshotDir -Force | Out-Null
}

cmd.exe /c "`"$AdbPath`" exec-out screencap -p > `"$ScreenshotPath`""
if ($LASTEXITCODE -ne 0 -or -not (Test-Path -LiteralPath $ScreenshotPath)) {
    Fail "Screenshot capture failed."
}

$fileSize = (Get-Item -LiteralPath $ScreenshotPath).Length
if ($fileSize -le 0) {
    Fail "Screenshot file is empty: $ScreenshotPath"
}
Write-Host "Screenshot saved ($fileSize bytes): $ScreenshotPath" -ForegroundColor Green

Write-Host "`n--- Summary ---" -ForegroundColor Cyan
Write-Host "Package:   $PackageName"
Write-Host "Launch:    $(if ($totalTimeMatch.Success) { "$($totalTimeMatch.Groups[1].Value) ms" } else { "n/a" })"
Write-Host "Total PSS: $(if ($totalPssMatch.Success) { "$pssMb MB" } else { "n/a" })"
Write-Host "Crashes:   $(if ($hasCrash) { "FOUND" } else { "None" })"
Write-Host "PNG:       $ScreenshotPath"

if ($hasCrash) {
    exit 2
}
exit 0
