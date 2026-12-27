param(
    [Parameter(Mandatory = $true, Position = 0)]
    [string]$Version,
    [switch]$Force
)

$ErrorActionPreference = "Stop"
Set-Location $PSScriptRoot

$tag = if ($Version.StartsWith("v")) { $Version } else { "v$Version" }
$expectedVersionName = $tag.Substring(1)

Write-Host "=== DueBook Release Publisher ($tag) ===" -ForegroundColor Cyan

# 1. Ensure working tree is clean
$dirty = git status --porcelain
if ($dirty) {
    Write-Host "Warning: You have uncommitted changes:" -ForegroundColor Yellow
    Write-Host $dirty
    throw "Please commit or stash your changes before publishing a release."
}

# 2. Check versionName in app/build.gradle.kts matches tag
$gradleContent = Get-Content ".\app\build.gradle.kts" -Raw
$versionNameMatch = [regex]::Match($gradleContent, 'versionName\s*=\s*"([^"]+)"')
$versionCodeMatch = [regex]::Match($gradleContent, 'versionCode\s*=\s*(\d+)')

$currentVersionName = if ($versionNameMatch.Success) { $versionNameMatch.Groups[1].Value } else { "unknown" }
$currentVersionCode = if ($versionCodeMatch.Success) { $versionCodeMatch.Groups[1].Value } else { "unknown" }

Write-Host "Gradle versionName: $currentVersionName (versionCode: $currentVersionCode)" -ForegroundColor DarkGray

if (-not $Force -and $currentVersionName -ne $expectedVersionName) {
    throw "Tag '$tag' does not match versionName '$currentVersionName' in app/build.gradle.kts. Update versionName (and increment versionCode) first, commit, then re-run (or pass -Force)."
}

# 3. Ensure tag doesn't already exist locally or on origin
$localTag = git tag -l $tag
if ($localTag) {
    throw "Local tag '$tag' already exists. Use a new version tag."
}
$remoteTag = git ls-remote --tags origin "refs/tags/$tag"
if ($remoteTag) {
    throw "Remote tag '$tag' already exists on origin. Use a new version tag."
}

# 4. Push main branch + new release tag (triggers GitHub Actions release workflow)
Write-Host "Pushing branch 'main'..." -ForegroundColor Cyan
git push origin main
if ($LASTEXITCODE -ne 0) { throw "Failed to push main branch." }

Write-Host "Creating and pushing tag '$tag'..." -ForegroundColor Cyan
git tag -a $tag -m "DueBook $tag"
if ($LASTEXITCODE -ne 0) { throw "Failed to create tag '$tag'." }

git push origin $tag
if ($LASTEXITCODE -ne 0) { throw "Failed to push tag '$tag'." }

Write-Host ""
Write-Host "Release triggered successfully!" -ForegroundColor Green
Write-Host "Track progress: https://github.com/hadialhamza/DueBook/actions" -ForegroundColor Cyan
Write-Host "Published page: https://github.com/hadialhamza/DueBook/releases/tag/$tag" -ForegroundColor Cyan
