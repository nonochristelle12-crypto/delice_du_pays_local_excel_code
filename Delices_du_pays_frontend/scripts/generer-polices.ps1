# Regenerates src/styles/fonts.css and the files in public/fonts/.
#
# The front no longer loads Google Fonts at runtime: every font is served
# from public/fonts/ so the PWA works offline and starts instantly.
#
# Usage (from Delices_du_pays_frontend):
#   powershell -NoProfile -ExecutionPolicy Bypass -File scripts/generer-polices.ps1
#
# Keep this file ASCII-only: a .ps1 is read as ANSI on some Windows setups,
# which corrupts accented paths.

$ErrorActionPreference = 'Stop'

$ua = 'Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36'
$root = (Get-Location).Path
$fontsDir = Join-Path $root 'public\fonts'
New-Item -ItemType Directory -Force -Path $fontsDir | Out-Null

$textCssUrl = 'https://fonts.googleapis.com/css2?family=Playfair+Display:ital,wght@0,500;0,600;0,700;1,400&family=Plus+Jakarta+Sans:wght@400;500;600;700&display=swap'

# --- 1. Text fonts: keep latin + latin-ext subsets only ---------------------
$out = New-Object System.Text.StringBuilder
[void]$out.AppendLine('/*')
[void]$out.AppendLine(' * Polices auto-hebergees (genere par scripts/generer-polices.ps1).')
[void]$out.AppendLine(' * Ne pas editer a la main : relancer le script apres un changement de police.')
[void]$out.AppendLine(' */')
[void]$out.AppendLine('')

$seen = @{}
$textCss = (Invoke-WebRequest -UseBasicParsing -Uri $textCssUrl -Headers @{ 'User-Agent' = $ua } -TimeoutSec 30).Content
$regex = [regex]'/\*\s*([a-z-]+)\s*\*/\s*@font-face\s*\{([^}]*)\}'

foreach ($m in $regex.Matches($textCss)) {
  $subset = $m.Groups[1].Value
  if ($subset -notin @('latin', 'latin-ext')) { continue }

  $body = $m.Groups[2].Value
  $family = ([regex]::Match($body, "font-family:\s*'([^']+)'")).Groups[1].Value
  $style = ([regex]::Match($body, 'font-style:\s*([^;]+);')).Groups[1].Value.Trim()
  $weight = ([regex]::Match($body, 'font-weight:\s*([^;]+);')).Groups[1].Value.Trim()
  $display = ([regex]::Match($body, 'font-display:\s*([^;]+);')).Groups[1].Value.Trim()
  $src = ([regex]::Match($body, 'url\((https://[^)]+)\)')).Groups[1].Value
  $range = ([regex]::Match($body, 'unicode-range:\s*([^;]+);')).Groups[1].Value.Trim()

  $slug = ($family.ToLower() -replace '[^a-z0-9]+', '-').Trim('-')
  $weightSlug = ($weight -replace ' ', '_')
  $file = "$slug-$subset-$weightSlug-$style.woff2"
  $dest = Join-Path $fontsDir $file

  if (-not $seen.ContainsKey($file)) {
    if (-not (Test-Path $dest)) {
      Invoke-WebRequest -UseBasicParsing -Uri $src -OutFile $dest -TimeoutSec 60
    }
    $seen[$file] = $true
  }

  [void]$out.AppendLine('@font-face {')
  [void]$out.AppendLine("  font-family: '$family';")
  [void]$out.AppendLine("  font-style: $style;")
  [void]$out.AppendLine("  font-weight: $weight;")
  if ($display) { [void]$out.AppendLine("  font-display: $display;") }
  [void]$out.AppendLine("  src: url('/fonts/$file') format('woff2');")
  if ($range) { [void]$out.AppendLine("  unicode-range: $range;") }
  [void]$out.AppendLine('}')
  [void]$out.AppendLine('')
}

# --- 2. Material Symbols: subset to the icons actually used in src/ ---------
# Icons appear in three forms: plain JSX text, ternaries inside the span
# (`{actives ? 'notifications_active' : 'notifications_off'}`), and `icone:`
# fields coming from the models. All three must be collected.
$names = @{}
Get-ChildItem -Path (Join-Path $root 'src') -Recurse -Include *.jsx,*.js | ForEach-Object {
  $text = Get-Content -LiteralPath $_.FullName -Raw
  foreach ($m in [regex]::Matches($text, 'material-symbols-outlined')) {
    $bloc = $text.Substring($m.Index, [Math]::Min(600, $text.Length - $m.Index))
    $open = $bloc.IndexOf('>')
    if ($open -lt 0) { continue }
    $content = $bloc.Substring($open + 1)
    $end = $content.IndexOf('</span>')
    if ($end -ge 0) { $content = $content.Substring(0, $end) }
    foreach ($q in [regex]::Matches($content, "'([a-z][a-z0-9_]*)'")) { $names[$q.Groups[1].Value] = $true }
    $simple = $content.Trim()
    if ($simple -match '^[a-z][a-z0-9_]*$') { $names[$simple] = $true }
  }
  foreach ($m in [regex]::Matches($text, "icone:\s*'([a-z0-9_]+)'")) { $names[$m.Groups[1].Value] = $true }
  # Icon name passed as a JSX attribute: icone="inventory_2".
  foreach ($m in [regex]::Matches($text, 'icone="([a-z0-9_]+)"')) { $names[$m.Groups[1].Value] = $true }
  foreach ($m in [regex]::Matches($text, "icone:\s*urgent \? '([a-z0-9_]+)' : '([a-z0-9_]+)'")) {
    $names[$m.Groups[1].Value] = $true
    $names[$m.Groups[2].Value] = $true
  }
}

$iconList = ($names.Keys | Sort-Object) -join ','
if (-not $iconList) { throw 'No Material Symbols icon found in src/.' }

$iconCssUrl = "https://fonts.googleapis.com/css2?family=Material+Symbols+Outlined:opsz,wght,FILL,GRAD@20..48,100..700,0..1,-50..200&icon_names=$iconList&display=block"
$iconCss = (Invoke-WebRequest -UseBasicParsing -Uri $iconCssUrl -Headers @{ 'User-Agent' = $ua } -TimeoutSec 30).Content
$iconSrc = ([regex]::Match($iconCss, 'url\((https://[^)]+)\)')).Groups[1].Value
$iconFile = 'material-symbols-outlined-subset.woff2'
Invoke-WebRequest -UseBasicParsing -Uri $iconSrc -OutFile (Join-Path $fontsDir $iconFile) -TimeoutSec 60

[void]$out.AppendLine('/*')
[void]$out.AppendLine(" * Material Symbols : sous-ensemble limite aux $($names.Count) icones de src/.")
[void]$out.AppendLine(' * Si une nouvelle icone affiche son nom en toutes lettres, relancer ce script.')
[void]$out.AppendLine(' */')
[void]$out.AppendLine('@font-face {')
[void]$out.AppendLine("  font-family: 'Material Symbols Outlined';")
[void]$out.AppendLine('  font-style: normal;')
[void]$out.AppendLine('  font-weight: 100 700;')
[void]$out.AppendLine('  font-display: block;')
[void]$out.AppendLine("  src: url('/fonts/$iconFile') format('woff2');")
[void]$out.AppendLine('}')

$cssPath = Join-Path $root 'src\styles\fonts.css'
$utf8 = New-Object System.Text.UTF8Encoding($false)
[System.IO.File]::WriteAllText($cssPath, $out.ToString(), $utf8)

"fonts.css: $cssPath"
"icones: $($names.Count)"
Get-ChildItem $fontsDir | Sort-Object Name | ForEach-Object { '{0}  {1:N1} Ko' -f $_.Name, ($_.Length / 1KB) }
'TOTAL {0:N1} Ko' -f ((Get-ChildItem $fontsDir | Measure-Object Length -Sum).Sum / 1KB)
