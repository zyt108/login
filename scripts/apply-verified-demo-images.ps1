# Download demo images matched to product names (Pexels/Unsplash stable CDN)
$ErrorActionPreference = "Continue"
$Base = Join-Path (Split-Path $PSScriptRoot -Parent) "frontend\public\demo"
$Headers = @{ "User-Agent" = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) Chrome/122.0.0.0" }

function Pexels($id, $w = 800, $h = 800) {
    "https://images.pexels.com/photos/$id/pexels-photo-$id.jpeg?auto=compress&cs=tinysrgb&w=$w&h=$h&fit=crop"
}
function Unsplash($id, $w = 800) {
    "https://images.unsplash.com/$id?auto=format&fit=crop&w=$w&q=80"
}

$Map = [ordered]@{
    "categories/electronics.jpg" = Pexels 5204157 600 360
    "categories/clothing.jpg"    = Pexels 994523 600 360
    "categories/home.jpg"        = Pexels 1571460 600 360
    "categories/beauty.jpg"      = Pexels 965989 600 360
    "categories/books.jpg"       = "local:english-book.png"
    "categories/food.jpg"        = Pexels 1295572 600 360
    "banners/banner-1.jpg"         = Pexels 5204157 1200 400
    "banners/banner-2.jpg"         = Pexels 1295572 1200 400
    "products/earbuds-1.jpg"     = Pexels 5204157
    "products/earbuds-2.jpg"     = Pexels 3825517
    "products/keyboard-1.jpg"    = Pexels 2115257
    "products/keyboard-2.jpg"    = "https://images.pexels.com/photos/18105/pexels-photo.jpg?auto=compress&cs=tinysrgb&w=800&h=800&fit=crop"
    "products/smartwatch-1.jpg"  = Pexels 393047
    "products/smartwatch-2.jpg"  = Pexels 4374859
    "products/smartwatch-3.jpg"  = Pexels 393096
    "products/sneakers-1.jpg"    = Pexels 2529148
    "products/sneakers-2.jpg"    = Pexels 2529148
    "products/tshirt-1.jpg"      = Pexels 994523
    "products/tshirt-2.jpg"      = Pexels 6311392
    "products/backpack-1.jpg"    = Unsplash "photo-1553062407-98eeb64c6a62"
    "products/backpack-2.jpg"    = Pexels 2905238
    "products/lamp-1.jpg"        = Pexels 1128318
    "products/lamp-2.jpg"        = Pexels 1128318
    "products/thermos-1.jpg"     = Pexels 373965
    "products/thermos-2.jpg"     = Pexels 373965
    "products/sofa-1.jpg"        = Pexels 1866144
    "products/sofa-2.jpg"        = Pexels 276583
    "products/sofa-3.jpg"        = Pexels 1350789
    "products/cream-1.jpg"       = Pexels 3685530
    "products/cream-2.jpg"       = Pexels 3762879
    "products/lipstick-1.jpg"    = Pexels 965989
    "products/lipstick-2.jpg"    = Pexels 2533265
    "products/cleanser-1.jpg"    = Pexels 4041392
    "products/cleanser-2.jpg"    = Pexels 3781535
    "products/java-book-1.jpg"   = Pexels 574071
    "products/java-book-2.jpg"   = Pexels 574071
    "products/english-book-1.jpg" = "local:english-book.png"
    "products/english-book-2.jpg" = "local:english-book.png"
    "products/pens-1.jpg"        = "local:pens.png"
    "products/pens-2.jpg"        = "local:pens.png"
    "products/nuts-1.jpg"        = Pexels 1295572
    "products/nuts-2.jpg"        = Pexels 1295572
    "products/coffee-1.jpg"      = Pexels 851555
    "products/coffee-2.jpg"      = Pexels 2396220
    "products/oats-1.jpg"        = "local:oats.png"
    "products/oats-2.jpg"        = "local:oats.png"
}

$ok = 0; $fail = 0

$GenDir = Join-Path $Base "generated"

foreach ($entry in $Map.GetEnumerator()) {
    $rel = $entry.Key
    $url = $entry.Value
    $out = Join-Path $Base ($rel -replace '/', '\')
    $dir = Split-Path $out -Parent
    if (-not (Test-Path $dir)) { New-Item -ItemType Directory -Force -Path $dir | Out-Null }
    try {
        if ($url -like 'local:*') {
            $srcName = $url.Substring(6)
            $src = Join-Path $GenDir $srcName
            if (-not (Test-Path $src)) { throw "missing $srcName" }
            Copy-Item $src $out -Force
        } else {
            Invoke-WebRequest -Uri $url -Headers $Headers -OutFile $out -UseBasicParsing -TimeoutSec 60
        }
        $size = (Get-Item $out).Length
        if ($size -lt 2000) {
            Remove-Item $out -Force -ErrorAction SilentlyContinue
            Write-Host "FAIL $rel too_small"
            $fail++
            continue
        }
        Write-Host "OK $rel size=$size"
        $ok++
    } catch {
        Write-Host "FAIL $rel error=$($_.Exception.Message)"
        $fail++
    }
}

$ph = Join-Path $Base "products\earbuds-1.jpg"
if (Test-Path $ph) { Copy-Item $ph (Join-Path $Base "placeholder-product.jpg") -Force }

Write-Host "Done ok=$ok fail=$fail"
exit $(if ($fail -gt 0) { 1 } else { 0 })
