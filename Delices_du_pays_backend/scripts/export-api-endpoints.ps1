# Régénère l'inventaire des endpoints de l'API à partir des contrôleurs.
# Sorties : docs/API-Endpoints.csv (Excel, séparateur ';') et docs/API-Reference.md
# Usage : powershell -ExecutionPolicy Bypass -File scripts\export-api-endpoints.ps1

$ErrorActionPreference = 'Stop'
$root = Split-Path -Parent $PSScriptRoot
$controllerDir = Join-Path $root 'src\main\java\com\lesdelicesdupays\backend\controller'
$docsDir = Join-Path $root 'docs'

$rows = New-Object System.Collections.Generic.List[object]

foreach ($file in Get-ChildItem $controllerDir -Filter *.java | Sort-Object Name) {
    $content = [System.IO.File]::ReadAllText($file.FullName, [System.Text.Encoding]::UTF8)
    $lines = $content -split "`r?`n"
    $baseMatch = [regex]::Match($content, '@RequestMapping\("([^"]+)"\)')
    $base = if ($baseMatch.Success) { $baseMatch.Groups[1].Value } else { '' }

    for ($i = 0; $i -lt $lines.Count; $i++) {
        $m = [regex]::Match($lines[$i], '@(Get|Post|Put|Patch|Delete)Mapping(?:\(([^)]*)\))?')
        if (-not $m.Success) { continue }

        $verb = switch ($m.Groups[1].Value) { 'Get' { 'GET' } 'Post' { 'POST' } 'Put' { 'PUT' } 'Patch' { 'PATCH' } 'Delete' { 'DELETE' } }
        # Le chemin est la premiere chaine entre guillemets : gere les cas @GetMapping("/x") et @GetMapping(value = "/x", produces = ...)
        $arguments = $m.Groups[2].Value.Trim()
        $pathMatch = [regex]::Match($arguments, '"([^"]*)"')
        $pathArg = if ($pathMatch.Success) { $pathMatch.Groups[1].Value } else { '' }
        $path = ($base + $pathArg) -replace '//', '/'
        if ([string]::IsNullOrWhiteSpace($path)) { $path = '/' }

        # Bloc Javadoc le plus proche au-dessus de l'annotation
        $docLines = @()
        for ($j = $i - 1; $j -ge [Math]::Max(0, $i - 25); $j--) {
            if ($lines[$j] -match '^\s*\*/') { continue }
            if ($lines[$j] -match '^\s*/\*\*') {
                $docLines = $lines[$j..($i - 1)]
                break
            }
            if ($lines[$j] -match '@(Get|Post|Put|Patch|Delete)Mapping') { break }
        }

        $summary = ''
        $responses = ''
        if ($docLines.Count -gt 0) {
            $clean = $docLines | ForEach-Object {
                ($_ -replace '^\s*/\*\*', '' -replace '^\s*\*', '' -replace '\*/\s*$', '').Trim()
            } | Where-Object { $_ -ne '' -and $_ -ne '/' -and $_ -ne '*/' }
            $summary = ($clean | Select-Object -First 1)
            $respIndex = -1
            for ($k = 0; $k -lt $clean.Count; $k++) {
                if ($clean[$k] -match '^Réponses\s*:') { $respIndex = $k; break }
            }
            if ($respIndex -ge 0) {
                $responses = ($clean[$respIndex..($clean.Count - 1)] -join ' ') -replace '^Réponses\s*:\s*', ''
            }
        }

        $access = if ($path -like '/api/admin/*') { 'ADMIN (JWT)' }
                  elseif ($path -like '/api/staff/*') { 'STAFF (JWT)' }
                  elseif ($path -like '/api/client/*') { 'CLIENT (jeton de session)' }
                  elseif ($path -like '/api/auth/*') { 'PUBLIC / JWT' }
                  else { 'PUBLIC' }

        $rows.Add([pscustomobject]@{
            Methode     = $verb
            Chemin      = $path
            Acces       = $access
            Description = $summary
            Reponses    = $responses
            Controleur  = $file.BaseName
        })
    }
}

$sorted = $rows | Sort-Object Chemin, Methode

# CSV pour Excel français : BOM UTF-8 + séparateur ';'
$csvPath = Join-Path $docsDir 'API-Endpoints.csv'
$csvLines = New-Object System.Collections.Generic.List[string]
$csvLines.Add('Methode;Chemin;Acces;Description;Reponses;Controleur')
foreach ($r in $sorted) {
    $fields = @($r.Methode, $r.Chemin, $r.Acces, $r.Description, $r.Reponses, $r.Controleur) |
        ForEach-Object { '"' + ($_ -replace '"', '""') + '"' }
    $csvLines.Add($fields -join ';')
}
[System.IO.File]::WriteAllLines($csvPath, $csvLines, (New-Object System.Text.UTF8Encoding($true)))

# Markdown lisible sur GitHub
$md = New-Object System.Collections.Generic.List[string]
$md.Add('# Inventaire des endpoints de l''API')
$md.Add('')
$md.Add('> Généré automatiquement par `scripts/export-api-endpoints.ps1` le ' + (Get-Date -Format 'dd/MM/yyyy HH:mm') + '.')
$md.Add('> Total : **' + $sorted.Count + ' endpoints**. La version Excel est dans `docs/API-Endpoints.csv`.')
$md.Add('')
$md.Add('| Méthode | Chemin | Accès | Description | Réponses |')
$md.Add('|---|---|---|---|---|')
foreach ($r in $sorted) {
    $desc = ($r.Description -replace '\|', '\|')
    $resp = ($r.Reponses -replace '\|', '\|')
    $md.Add("| $($r.Methode) | ``$($r.Chemin)`` | $($r.Acces) | $desc | $resp |")
}
$mdPath = Join-Path $docsDir 'API-Reference.md'
[System.IO.File]::WriteAllLines($mdPath, $md, (New-Object System.Text.UTF8Encoding($true)))

"Endpoints exportés : $($sorted.Count)"
"CSV : $csvPath"
"MD  : $mdPath"
