# =====================================================================
# VetCare - instalación de la base de datos desde cero (RNF-04)
#
# Uso (en una terminal de PowerShell):
#   powershell -ExecutionPolicy Bypass -File database\instalar_bd.ps1
#
# 1. Pide la contraseña de la cuenta administradora de MySQL (root).
# 2. Ejecuta vetcare.sql: borra y vuelve a crear la base vetcare con datos de prueba.
# 3. Crea el usuario vetcare_app (SELECT, INSERT, UPDATE) con una contraseña aleatoria,
#    o reutiliza la que ya esté en la variable VETCARE_DB_PASSWORD.
# 4. Guarda esa contraseña en la variable de entorno VETCARE_DB_PASSWORD del usuario
#    de Windows. Ninguna contraseña se escribe en el repositorio.
# =====================================================================
param([string]$UsuarioAdmin = 'root')
$ErrorActionPreference = 'Stop'

$mysql = (Get-Command mysql -ErrorAction SilentlyContinue).Source
if (-not $mysql) {
    $mysql = Get-ChildItem 'C:\Program Files\MySQL\MySQL Server*\bin\mysql.exe' -ErrorAction SilentlyContinue |
        Sort-Object FullName -Descending | Select-Object -First 1 -ExpandProperty FullName
}
if (-not $mysql) { throw 'No se encontró mysql.exe. Instale MySQL Server 8 o agregue su carpeta bin al PATH.' }

$script = (Join-Path $PSScriptRoot 'vetcare.sql') -replace '\\', '/'
$seguro = Read-Host "Contraseña de '$UsuarioAdmin' en MySQL" -AsSecureString
$bstr = [Runtime.InteropServices.Marshal]::SecureStringToBSTR($seguro)
$claveAdmin = [Runtime.InteropServices.Marshal]::PtrToStringAuto($bstr)
[Runtime.InteropServices.Marshal]::ZeroFreeBSTR($bstr)

# La contraseña se pasa en un archivo temporal de opciones y no en la línea de comandos.
$opciones = Join-Path $env:TEMP ("vetcare-" + [guid]::NewGuid().ToString('N') + '.cnf')
Set-Content -Path $opciones -Value "[client]`nuser=$UsuarioAdmin`npassword=`"$claveAdmin`"" -Encoding ascii
$claveAdmin = $null

try {
    Write-Host '1/3 Creando la base de datos vetcare desde cero...' -ForegroundColor Cyan
    & $mysql "--defaults-extra-file=$opciones" --default-character-set=utf8mb4 --table -e "source $script"
    if ($LASTEXITCODE -ne 0) { throw 'MySQL devolvió un error al ejecutar vetcare.sql (revise la contraseña de root).' }

    Write-Host '2/3 Creando el usuario de la aplicación vetcare_app...' -ForegroundColor Cyan
    $clave = [Environment]::GetEnvironmentVariable('VETCARE_DB_PASSWORD', 'User')
    if ([string]::IsNullOrWhiteSpace($clave) -or $clave -notmatch '^[A-Za-z0-9]{16,}$') {
        $bytes = New-Object byte[] 24
        [Security.Cryptography.RandomNumberGenerator]::Create().GetBytes($bytes)
        $alfabeto = 'ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnopqrstuvwxyz23456789'
        $clave = -join ($bytes | ForEach-Object { $alfabeto[$_ % $alfabeto.Length] })
    }
    $sql = "CREATE USER IF NOT EXISTS 'vetcare_app'@'localhost' IDENTIFIED BY '$clave'; " +
           "ALTER USER 'vetcare_app'@'localhost' IDENTIFIED BY '$clave'; " +
           "GRANT SELECT, INSERT, UPDATE ON vetcare.* TO 'vetcare_app'@'localhost';"
    & $mysql "--defaults-extra-file=$opciones" -e $sql
    if ($LASTEXITCODE -ne 0) { throw 'No se pudo crear el usuario vetcare_app.' }

    Write-Host '3/3 Guardando la contraseña en la variable de entorno VETCARE_DB_PASSWORD...' -ForegroundColor Cyan
    [Environment]::SetEnvironmentVariable('VETCARE_DB_PASSWORD', $clave, 'User')

    Write-Host ''
    Write-Host 'Listo. La base vetcare quedó creada y la aplicación puede conectarse.' -ForegroundColor Green
    Write-Host 'Cierre y vuelva a abrir IntelliJ IDEA para que tome la variable VETCARE_DB_PASSWORD.'
}
finally {
    Remove-Item $opciones -Force -ErrorAction SilentlyContinue
}
