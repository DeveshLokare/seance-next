# Shows how much of every COBOL file (.cbl, .cob, .cobol) in a folder Seance can translate, and which
# constructs stand in the way. Reads the files only: nothing is compiled or run, and GnuCOBOL is not needed.
# Usage: scripts\coverage.ps1 <folder>
param([Parameter(Mandatory = $true)][string]$Folder)
$ErrorActionPreference = 'Stop'
if (-not (Test-Path -LiteralPath $Folder -PathType Container)) {
    [Console]::Error.WriteLine("Not a folder: $Folder")
    exit 2
}
$full = (Resolve-Path -LiteralPath $Folder).ProviderPath
$root = Split-Path -Parent $PSScriptRoot
Push-Location $root
try {
    & mvn -q -pl seance-core -am compile
    if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }
    & java -cp (Join-Path $root 'seance-core/target/classes') dev.seance.core.coverage.CoverageMain $full
    exit $LASTEXITCODE
} finally {
    Pop-Location
}
