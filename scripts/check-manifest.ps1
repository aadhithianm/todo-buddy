param(
    [string]$ManifestPath = "app/build/intermediates/merged_manifest/debug/processDebugMainManifest/AndroidManifest.xml"
)

if (-not (Test-Path $ManifestPath)) {
    Write-Error "Merged manifest not found at: $ManifestPath"
    exit 1
}

$content = Get-Content -Path $ManifestPath -Raw
if ($content -match "android\.permission\.INTERNET") {
    Write-Error "ERROR: android.permission.INTERNET found in merged manifest ($ManifestPath)"
    exit 1
}

Write-Output "OK: No android.permission.INTERNET in merged manifest ($ManifestPath)"
