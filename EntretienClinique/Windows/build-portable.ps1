# Run on Windows with a full JDK 17+ (jpackage and jlink included).
$ErrorActionPreference = 'Stop'
Set-Location $PSScriptRoot
$jdkHome = $env:JAVA_HOME
$jpackage = if ($jdkHome -and (Test-Path (Join-Path $jdkHome 'bin\jpackage.exe'))) {
    Join-Path $jdkHome 'bin\jpackage.exe'
} else { 'jpackage.exe' }
$inputDir = Join-Path $PSScriptRoot ('package-input-' + [guid]::NewGuid().ToString('N'))
$outputDir = Join-Path $PSScriptRoot 'portable-windows'
if (Test-Path (Join-Path $outputDir 'EntretienClinique')) {
    throw 'La version portable existe déjà. Déplacez-la avant de reconstruire.'
}
New-Item -ItemType Directory -Path $inputDir -Force | Out-Null
New-Item -ItemType Directory -Path $outputDir -Force | Out-Null
try {
    Copy-Item (Join-Path $PSScriptRoot 'EntretienClinique.jar') $inputDir
    & $jpackage --type app-image --name EntretienClinique --input $inputDir --dest $outputDir --main-jar EntretienClinique.jar --main-class EntretienClinique --add-modules java.desktop --app-version 1.0.0
    if ($LASTEXITCODE -ne 0) { throw "jpackage a échoué ($LASTEXITCODE)." }
    Write-Host "Application portable créée : $outputDir\EntretienClinique"
    Write-Host 'Conservez le dossier complet, qui inclut son propre environnement Java.'
} finally {
    Remove-Item -LiteralPath $inputDir -Recurse -Force
}
