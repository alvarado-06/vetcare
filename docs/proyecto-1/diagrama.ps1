# Genera la Figura 1: diagrama de componentes de VetCare (PNG)
param([string]$Out = (Join-Path $PSScriptRoot 'figura1-componentes.png'))
Add-Type -AssemblyName System.Drawing

$W = 1800; $H = 1000
$bmp = New-Object System.Drawing.Bitmap $W, $H
$g = [System.Drawing.Graphics]::FromImage($bmp)
$g.SmoothingMode = 'AntiAlias'; $g.TextRenderingHint = 'ClearTypeGridFit'
$g.Clear([System.Drawing.Color]::White)

$dark   = [System.Drawing.Color]::FromArgb(27, 58, 75)
$light  = [System.Drawing.Color]::FromArgb(232, 240, 244)
$accent = [System.Drawing.Color]::FromArgb(46, 125, 107)
$grey   = [System.Drawing.Color]::FromArgb(110, 120, 128)

$fTitle = New-Object System.Drawing.Font 'Arial', 26, ([System.Drawing.FontStyle]::Bold)
$fBox   = New-Object System.Drawing.Font 'Arial', 22, ([System.Drawing.FontStyle]::Bold)
$fSmall = New-Object System.Drawing.Font 'Arial', 17
$fLbl   = New-Object System.Drawing.Font 'Arial', 18, ([System.Drawing.FontStyle]::Italic)
$center = New-Object System.Drawing.StringFormat; $center.Alignment = 'Center'; $center.LineAlignment = 'Center'

function Box($x, $y, $w, $h, $title, $sub, $fill, $textColor) {
    $rect = New-Object System.Drawing.Rectangle $x, $y, $w, $h
    $g.FillRectangle((New-Object System.Drawing.SolidBrush $fill), $rect)
    $g.DrawRectangle((New-Object System.Drawing.Pen $dark, 3), $rect)
    $tb = New-Object System.Drawing.SolidBrush $textColor
    if ($sub) {
        $g.DrawString($title, $fBox, $tb, (New-Object System.Drawing.RectangleF $x, ($y + 8), $w, ($h / 2)), $center)
        $g.DrawString($sub, $fSmall, $tb, (New-Object System.Drawing.RectangleF $x, ($y + $h / 2 - 4), $w, ($h / 2)), $center)
    } else {
        $g.DrawString($title, $fBox, $tb, (New-Object System.Drawing.RectangleF $x, $y, $w, $h), $center)
    }
}
function Arrow($x1, $y1, $x2, $y2, $label, $both) {
    $pen = New-Object System.Drawing.Pen $accent, 5
    $cap = New-Object System.Drawing.Drawing2D.AdjustableArrowCap 5, 5
    $pen.CustomEndCap = $cap
    if ($both) { $pen.CustomStartCap = $cap }
    $g.DrawLine($pen, $x1, $y1, $x2, $y2)
    if ($label) {
        $g.DrawString($label, $fLbl, (New-Object System.Drawing.SolidBrush $grey),
            (New-Object System.Drawing.RectangleF ([Math]::Min($x1, $x2) - 60), ([Math]::Min($y1, $y2) - 46), ([Math]::Abs($x2 - $x1) + 120), 40), $center)
    }
}

$white = [System.Drawing.Color]::White

# Cliente
Box 40 380 300 160 'Navegador web' "Administrador`nRecepcionista`nVeterinario" $light $dark

# Contenedor de la aplicacion
$app = New-Object System.Drawing.Rectangle 470, 60, 840, 880
$dash = New-Object System.Drawing.Pen $dark, 3; $dash.DashStyle = 'Dash'
$g.DrawRectangle($dash, $app)
$g.DrawString('Aplicación VetCare (Spring Boot)', $fTitle, (New-Object System.Drawing.SolidBrush $dark),
    (New-Object System.Drawing.RectangleF 470, 70, 840, 50), $center)

Box 530 140 720 110 'Spring Security' 'Inicio de sesión, BCrypt y autorización por rol' $dark $white
Box 530 290 340 130 'Vistas' "Thymeleaf`nHTML5 + CSS3" $light $dark
Box 910 290 340 130 'Controladores' 'Spring MVC' $light $dark
Box 530 460 720 110 'Servicios' 'Reglas de negocio RN-01 a RN-15 y transacciones' $light $dark
Box 530 610 720 110 'Repositorios' 'Spring Data JPA + Hibernate' $light $dark
Box 530 760 720 110 'Entidades y DTO' 'Modelo de dominio y validaciones (Bean Validation)' $light $dark

# Base de datos
Box 1440 380 320 160 'MySQL 8' "Base de datos`nvetcare" $dark $white

# Flechas
Arrow 340 460 525 195 'HTTP' $true
Arrow 890 250 890 288 '' $false
Arrow 908 355 873 355 '' $false
Arrow 1080 420 1080 458 '' $false
Arrow 1080 570 1080 608 '' $false
Arrow 1080 720 1080 758 '' $false
Arrow 1250 665 1438 470 'JDBC' $true

$bmp.Save($Out, [System.Drawing.Imaging.ImageFormat]::Png)
$g.Dispose(); $bmp.Dispose()
"Figura guardada en $Out"
