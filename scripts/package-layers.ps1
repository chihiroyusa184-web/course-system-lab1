$ErrorActionPreference = 'Stop'
Add-Type -AssemblyName System.IO.Compression.FileSystem

$projectRoot = Split-Path -Path $PSScriptRoot -Parent
$layers = @(
    @{ Archive = 'view.zip'; Source = 'src/main/webapp'; Root = 'webapp'; JavaOnly = $false },
    @{ Archive = 'controller.zip'; Source = 'src/main/java/edu/course/controller'; Root = 'controller'; JavaOnly = $true },
    @{ Archive = 'service.zip'; Source = 'src/main/java/edu/course/service'; Root = 'service'; JavaOnly = $true },
    @{ Archive = 'dao.zip'; Source = 'src/main/java/edu/course/dao'; Root = 'dao'; JavaOnly = $true }
)

function Write-LayerArchive {
    param([hashtable]$Layer)

    $sourceDirectory = (Resolve-Path -LiteralPath (Join-Path $projectRoot $Layer.Source)).Path
    $files = @(Get-ChildItem -LiteralPath $sourceDirectory -File -Recurse | Sort-Object FullName)
    if ($files.Count -eq 0) {
        throw "Layer has no source files: $($Layer.Source)"
    }

    $entries = @()
    foreach ($file in $files) {
        $relativePath = $file.FullName.Substring($sourceDirectory.Length).TrimStart('\', '/').Replace('\', '/')
        if ($relativePath -match '(^|/)(__MACOSX|\.git|\.idea|node_modules)(/|$)' -or $file.Name -eq '.DS_Store') {
            throw "Remove unrelated files before packaging: $relativePath"
        }
        if ($Layer.JavaOnly -and $file.Extension -ne '.java') {
            throw "Only Java source is allowed in this layer: $relativePath"
        }
        if ($file.Extension -in @('.class', '.jar', '.war', '.zip', '.iml', '.log', '.tmp', '.bak')) {
            throw "Compiled or unrelated file in layer: $relativePath"
        }
        $entries += @{ File = $file.FullName; Name = "$($Layer.Root)/$relativePath" }
    }

    $outputPath = Join-Path $projectRoot $Layer.Archive
    $temporaryPath = Join-Path $projectRoot ([guid]::NewGuid().ToString('N') + '.zip')
    try {
        $archive = [IO.Compression.ZipFile]::Open($temporaryPath, 'Create')
        try {
            foreach ($entry in $entries) {
                [IO.Compression.ZipFileExtensions]::CreateEntryFromFile(
                    $archive, $entry.File, $entry.Name, [IO.Compression.CompressionLevel]::Optimal
                ) | Out-Null
            }
        } finally {
            $archive.Dispose()
        }

        $archive = [IO.Compression.ZipFile]::OpenRead($temporaryPath)
        try {
            if ($archive.Entries.Count -ne $entries.Count) {
                throw "Unexpected ZIP entry count: $($Layer.Archive)"
            }
            $roots = @($archive.Entries | ForEach-Object { $_.FullName.Split('/')[0] } | Select-Object -Unique)
            if ($roots.Count -ne 1 -or $roots[0] -ne $Layer.Root) {
                throw "Unexpected top-level ZIP directory: $($Layer.Archive)"
            }
            foreach ($expected in $entries) {
                $entry = $archive.GetEntry($expected.Name)
                if ($null -eq $entry) {
                    throw "ZIP entry missing: $($expected.Name)"
                }
                $stream = $entry.Open()
                try {
                    $archiveHash = (Get-FileHash -InputStream $stream -Algorithm SHA256).Hash
                    $sourceHash = (Get-FileHash -LiteralPath $expected.File -Algorithm SHA256).Hash
                    if ($archiveHash -ne $sourceHash) {
                        throw "ZIP contents differ from source: $($expected.Name)"
                    }
                } finally {
                    $stream.Dispose()
                }
            }
        } finally {
            $archive.Dispose()
        }
        Move-Item -LiteralPath $temporaryPath -Destination $outputPath -Force
        Write-Output "PASS $($Layer.Archive) - $($entries.Count) verified source files"
    } finally {
        if (Test-Path -LiteralPath $temporaryPath) {
            Remove-Item -LiteralPath $temporaryPath
        }
    }
}

foreach ($layer in $layers) {
    Write-LayerArchive -Layer $layer
}
