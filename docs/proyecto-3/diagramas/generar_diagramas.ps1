# Genera los diagramas del Proyecto 2 en SVG y PNG (el PNG se obtiene con Chrome sin interfaz).
#   powershell -ExecutionPolicy Bypass -File docs\proyecto-2\diagramas\generar_diagramas.ps1
# Figuras: arquitectura.svg (sección 11), er.svg (12.1) y navegacion.svg (13.1).
$ErrorActionPreference = 'Stop'
$dir = $PSScriptRoot
$OSC = '#1B3A4B'; $ACE = '#2E7D6B'; $SUA = '#E8F0F4'; $GRI = '#55656F'; $BOR = '#8A9BA5'
function Esc([string]$s) { $s.Replace('&', '&amp;').Replace('<', '&lt;').Replace('>', '&gt;') }
function T($x, $y, $txt, $tam = 15, $peso = 'normal', $color = '#1F2A30', $ancla = 'start', $estilo = 'normal') {
    "<text x='$x' y='$y' font-size='$tam' font-weight='$peso' fill='$color' text-anchor='$ancla' font-style='$estilo'>$(Esc $txt)</text>"
}
function Guardar($nombre, $ancho, $alto, $cuerpo) {
    $svg = @"
<svg xmlns='http://www.w3.org/2000/svg' width='$ancho' height='$alto' viewBox='0 0 $ancho $alto' font-family='Arial, Helvetica, sans-serif'>
<rect width='100%' height='100%' fill='#FFFFFF'/>
$($cuerpo -join "`n")
</svg>
"@
    [IO.File]::WriteAllText((Join-Path $dir "$nombre.svg"), $svg, (New-Object Text.UTF8Encoding $false))
}

# =====================================================================
# 1. Diagrama entidad-relación (notación de pata de gallo)
# =====================================================================
$W = 300; $FILA = 22; $CAB = 34
$entidades = [ordered]@{
  ROL = @(20, 330, @('PK|id_rol|TINYINT', 'UK|nombre|VARCHAR(20)', '|descripcion|VARCHAR(150)'))
  USUARIO = @(20, 500, @('PK|id_usuario|INT', 'FK|id_rol|TINYINT', 'UK|nombre_usuario|VARCHAR(30)', '|contrasena_hash|CHAR(60)',
      '|nombre|VARCHAR(60)', '|apellidos|VARCHAR(80)', 'UK|correo|VARCHAR(120)', '|activo|BOOLEAN', '|fecha_creacion|DATETIME'))
  ESPECIE = @(380, 30, @('PK|id_especie|SMALLINT', 'UK|nombre|VARCHAR(40)', '|activo|BOOLEAN'))
  VETERINARIO = @(380, 640, @('PK|id_veterinario|INT', 'FK UK|id_usuario|INT', 'UK|codigo_colegiado|VARCHAR(15)', '|especialidad|VARCHAR(60)'))
  HISTORIAL_ESTADO_CITA = @(380, 1000, @('PK|id_historial|INT', 'FK|id_cita|INT', 'FK|id_usuario|INT', '|estado_anterior|VARCHAR(12) N',
      '|estado_nuevo|VARCHAR(12)', '|fecha_hora|DATETIME', '|comentario|VARCHAR(200)'))
  RAZA = @(740, 30, @('PK|id_raza|SMALLINT', 'FK UK*|id_especie|SMALLINT', 'UK*|nombre|VARCHAR(60)', '|activo|BOOLEAN'))
  MASCOTA = @(740, 320, @('PK|id_mascota|INT', 'FK|id_propietario|INT', 'FK|id_raza|SMALLINT', '|nombre|VARCHAR(40)', '|sexo|CHAR(1)',
      '|fecha_nacimiento|DATE N', '|peso_kg|DECIMAL(5,2)', '|color|VARCHAR(40)', '|activo|BOOLEAN', '|fecha_registro|DATETIME'))
  CITA = @(740, 640, @('PK|id_cita|INT', 'FK|id_mascota|INT', 'FK|id_veterinario|INT', 'FK|id_servicio|SMALLINT', 'FK|id_usuario_registro|INT',
      '|fecha_hora_inicio|DATETIME', '|fecha_hora_fin|DATETIME', '|motivo|VARCHAR(200)', '|estado|VARCHAR(12)', '|reprogramaciones|TINYINT',
      '|motivo_cancelacion|VARCHAR(200) N', '|fecha_registro|DATETIME'))
  PROPIETARIO = @(1100, 30, @('PK|id_propietario|INT', 'UK|identificacion|VARCHAR(12)', '|nombre|VARCHAR(60)', '|apellidos|VARCHAR(80)',
      '|telefono|CHAR(8)', 'UK|correo|VARCHAR(120)', '|direccion|VARCHAR(200)', '|activo|BOOLEAN', '|fecha_registro|DATETIME'))
  SERVICIO = @(1100, 640, @('PK|id_servicio|SMALLINT', 'UK|nombre|VARCHAR(60)', '|descripcion|VARCHAR(200)', '|duracion_minutos|SMALLINT',
      '|precio_referencia|DECIMAL(10,2)', '|activo|BOOLEAN'))
  ATENCION = @(1100, 1000, @('PK|id_atencion|INT', 'FK UK|id_cita|INT', '|diagnostico|VARCHAR(500)', '|tratamiento|VARCHAR(500) N',
      '|peso_kg|DECIMAL(5,2)', '|temperatura_c|DECIMAL(4,1)', '|observaciones|VARCHAR(500) N', '|fecha_proximo_control|DATE N', '|fecha_registro|DATETIME'))
}
$c = New-Object Collections.Generic.List[string]
$c.Add(@"
<defs>
 <marker id='uno' viewBox='0 0 20 20' refX='20' refY='10' markerWidth='20' markerHeight='20' markerUnits='userSpaceOnUse' orient='auto-start-reverse'>
  <path d='M11,3 L11,17 M15,3 L15,17' stroke='$OSC' stroke-width='2' fill='none'/></marker>
 <marker id='muchos' viewBox='0 0 24 20' refX='24' refY='10' markerWidth='24' markerHeight='20' markerUnits='userSpaceOnUse' orient='auto-start-reverse'>
  <circle cx='6' cy='10' r='4' fill='#fff' stroke='$OSC' stroke-width='2'/><path d='M24,2 L12,10 L24,18 M12,10 L24,10' stroke='$OSC' stroke-width='2' fill='none'/></marker>
 <marker id='ceroUno' viewBox='0 0 22 20' refX='22' refY='10' markerWidth='22' markerHeight='20' markerUnits='userSpaceOnUse' orient='auto-start-reverse'>
  <circle cx='8' cy='10' r='4' fill='#fff' stroke='$OSC' stroke-width='2'/><path d='M17,3 L17,17' stroke='$OSC' stroke-width='2' fill='none'/></marker>
</defs>
"@)
# Relaciones: puntos, marcador del lado "uno", marcador del otro lado, nombre, posición del nombre
$rel = @(
  @('680,80 740,80', 'uno', 'muchos', 'agrupa', 710, 70, 'middle'),
  @('890,160 890,320', 'uno', 'muchos', 'clasifica', 898, 245, 'start'),
  @('1250,270 1250,400 1040,400', 'uno', 'muchos', 'posee', 1150, 392, 'middle'),
  @('890,582 890,640', 'uno', 'muchos', 'tiene', 898, 616, 'start'),
  @('680,705 740,705', 'uno', 'muchos', 'atiende', 710, 696, 'middle'),
  @('1100,705 1040,705', 'uno', 'muchos', 'ofrece', 1070, 696, 'middle'),
  @('1040,905 1250,905 1250,1000', 'uno', 'ceroUno', 'genera', 1150, 897, 'middle'),
  @('890,946 890,1090 680,1090', 'uno', 'muchos', 'registra cambios', 785, 1082, 'middle'),
  @('170,740 170,1150 380,1150', 'uno', 'muchos', 'realiza', 275, 1142, 'middle'),
  @('170,438 170,500', 'uno', 'muchos', 'asigna', 178, 474, 'start'),
  @('320,680 380,680', 'uno', 'ceroUno', 'perfil', 350, 671, 'middle'),
  @('320,600 780,600 780,640', 'uno', 'muchos', 'agenda', 550, 592, 'middle')
)
foreach ($r in $rel) {
    $c.Add("<polyline points='$($r[0])' fill='none' stroke='$OSC' stroke-width='2' marker-start='url(#$($r[1]))' marker-end='url(#$($r[2]))'/>")
    $c.Add((T $r[4] $r[5] $r[3] 13 'normal' $GRI $r[6] 'italic'))
}
foreach ($nombre in $entidades.Keys) {
    $x, $y, $atr = $entidades[$nombre]
    $h = $CAB + $atr.Count * $FILA + 8
    $c.Add("<rect x='$x' y='$y' width='$W' height='$h' rx='6' fill='#fff' stroke='$OSC' stroke-width='2'/>")
    $c.Add("<path d='M$x,$($y+$CAB) L$x,$($y+6) Q$x,$y $($x+6),$y L$($x+$W-6),$y Q$($x+$W),$y $($x+$W),$($y+6) L$($x+$W),$($y+$CAB) Z' fill='$OSC'/>")
    $c.Add((T ($x + $W / 2) ($y + 23) $nombre.ToLower() 15 'bold' '#FFFFFF' 'middle'))
    $i = 0
    foreach ($a in $atr) {
        $k, $campo, $tipo = $a.Split('|')
        $fy = $y + $CAB + 18 + $i * $FILA
        if ($i % 2 -eq 1) { $c.Add("<rect x='$($x+1)' y='$($fy-15)' width='$($W-2)' height='$FILA' fill='#F4F7F9'/>") }
        $c.Add((T ($x + 8) $fy $k 11 'bold' $ACE))
        $c.Add((T ($x + 62) $fy $campo 13 ($(if ($k -like 'PK*') { 'bold' } else { 'normal' })) '#1F2A30'))
        $c.Add((T ($x + $W - 8) $fy $tipo 11 'normal' $GRI 'end'))
        $i++
    }
}
# Leyenda
$c.Add("<rect x='20' y='1200' width='330' height='62' rx='6' fill='#F4F7F9' stroke='$BOR'/>")
$c.Add("<line x1='34' y1='1222' x2='94' y2='1222' stroke='$OSC' stroke-width='2' marker-end='url(#uno)'/>"); $c.Add((T 104 1226 'uno (obligatorio)' 12))
$c.Add("<line x1='200' y1='1222' x2='260' y2='1222' stroke='$OSC' stroke-width='2' marker-end='url(#muchos)'/>"); $c.Add((T 268 1226 'cero o muchos' 12))
$c.Add("<line x1='34' y1='1248' x2='94' y2='1248' stroke='$OSC' stroke-width='2' marker-end='url(#ceroUno)'/>"); $c.Add((T 104 1252 'cero o uno' 12))
$c.Add((T 200 1252 'PK, FK, UK · N = nulo' 12 'normal' $GRI))
Guardar 'er' 1420 1275 $c

# =====================================================================
# 2. Arquitectura en capas
# =====================================================================
$c = New-Object Collections.Generic.List[string]
$c.Add("<defs><marker id='f' viewBox='0 0 10 10' refX='9' refY='5' markerWidth='9' markerHeight='9' orient='auto-start-reverse'><path d='M0,0 L10,5 L0,10 z' fill='$ACE'/></marker></defs>")
function Caja($x, $y, $w, $h, $titulo, $lineas, $fondo = $SUA, $texto = $OSC) {
    $c.Add("<rect x='$x' y='$y' width='$w' height='$h' rx='8' fill='$fondo' stroke='$OSC' stroke-width='2'/>")
    $c.Add((T ($x + $w / 2) ($y + 28) $titulo 18 'bold' $texto 'middle'))
    $i = 0; foreach ($l in $lineas) { $c.Add((T ($x + $w / 2) ($y + 52 + $i * 20) $l 13.5 'normal' $texto 'middle')); $i++ }
}
function Flecha($x1, $y1, $x2, $y2, $txt = '', $dos = $true, $tx = $null, $ty = $null) {
    $ini = if ($dos) { "marker-start='url(#f)'" } else { '' }
    $c.Add("<line x1='$x1' y1='$y1' x2='$x2' y2='$y2' stroke='$ACE' stroke-width='3' $ini marker-end='url(#f)'/>")
    if ($txt) { $c.Add((T $(if ($tx) { $tx } else { ($x1 + $x2) / 2 + 8 }) $(if ($ty) { $ty } else { ($y1 + $y2) / 2 + 5 }) $txt 13 'normal' $GRI 'start' 'italic')) }
}
Caja 30 380 230 150 'Navegador web' @('Administrador', 'Recepcionista', 'Veterinario', '(Chrome, Edge, Firefox)')
$c.Add("<rect x='320' y='20' width='840' height='920' rx='10' fill='none' stroke='$OSC' stroke-width='2' stroke-dasharray='8 6'/>")
$c.Add((T 740 52 'Aplicación VetCare 1.0.0 · Spring Boot 3.5 (Java 21)' 20 'bold' $OSC 'middle'))
Caja 350 75 780 95 'Seguridad · Spring Security' @('SecurityConfig: reglas de acceso por rol, CSRF, sesión de 30 min', 'DetallesUsuarioService + BCrypt: inicio y cierre de sesión') $OSC '#FFFFFF'
Caja 350 200 370 135 'Presentación · Thymeleaf' @('templates/: login, panel, citas, propietarios,', 'mascotas, servicios, especies, usuarios', 'error/403-404-500 · fragments/layout', 'static/css/vetcare.css (guía visual)')
Caja 760 200 370 135 'Controladores · Spring MVC' @('InicioController, CitaController,', 'PropietarioController, MascotaController,', 'ServicioController, EspecieController,', 'UsuarioController, AdministracionController')
Caja 350 365 780 115 'Servicios · lógica de negocio (@Transactional)' @('CitaService (Tabla 8, RN-01 a RN-10 y bitácora) · PropietarioService (RN-11, RN-12) · MascotaService', 'UsuarioService (RN-15) · ServicioService · EspecieService · PanelService · CatalogoService · EstadoBaseDatosService')
Caja 350 510 780 95 'Persistencia · Spring Data JPA + Hibernate' @('11 repositorios: CitaRepository, PropietarioRepository, UsuarioRepository, …', 'consultas JPQL con filtros y paginación de 10 en 10')
Caja 350 635 370 115 'Modelo' @('entity/: 11 entidades JPA', 'y el enum EstadoCita', 'dto/: 7 formularios con', 'Bean Validation')
Caja 760 635 370 115 'Manejo de errores' @('exception/: ReglaNegocioException,', 'RecursoNoEncontradoException,', 'ManejadorGlobalErrores', '(sin trazas técnicas al usuario)')
Caja 350 780 780 130 'Configuración' @('application.properties: credenciales leídas de VETCARE_DB_URL, VETCARE_DB_USER', 'y VETCARE_DB_PASSWORD (nada se guarda en el repositorio)', 'RelojConfig: reloj del sistema inyectable para las pruebas', 'Hibernate en modo validate: verifica que las entidades coincidan con las tablas')
Caja 1230 365 250 150 'MySQL 8.4' @('Base de datos vetcare', '11 tablas · 2 disparadores', 'usuario vetcare_app', '(SELECT, INSERT, UPDATE)') $OSC '#FFFFFF'
Flecha 262 455 347 140 '' $true
$c.Add((T 230 300 'petición HTTP' 13 'normal' $GRI 'middle' 'italic'))
$c.Add((T 230 318 'respuesta HTML' 13 'normal' $GRI 'middle' 'italic'))
Flecha 740 170 740 197 '' $false
Flecha 757 268 723 268 '' $false
Flecha 945 335 945 362 '' $false
Flecha 740 480 740 507 '' $false
Flecha 1130 557 1227 455 'JDBC' $true 1170 520
Guardar 'arquitectura' 1500 960 $c

# =====================================================================
# 3. Mapa de navegación por rol
# =====================================================================
$c = New-Object Collections.Generic.List[string]
$c.Add("<defs><marker id='f' viewBox='0 0 10 10' refX='9' refY='5' markerWidth='8' markerHeight='8' orient='auto'><path d='M0,0 L10,5 L0,10 z' fill='$OSC'/></marker></defs>")
$roles = @{ A = $OSC; R = $ACE; V = '#B7791F' }
function Nodo($id, $x, $y, $titulo, $sub, $acceso, $w = 230) {
    $script:nodos[$id] = @($x, $y, $w)
    $c.Add("<rect x='$x' y='$y' width='$w' height='66' rx='8' fill='#fff' stroke='$OSC' stroke-width='2'/>")
    $c.Add((T ($x + 12) ($y + 26) $titulo 15 'bold' $OSC))
    $c.Add((T ($x + 12) ($y + 48) $sub 12 'normal' $GRI))
    $i = 0
    foreach ($r in $acceso.ToCharArray()) {
        $cx = $x + $w - 16 - $i * 24
        $c.Add("<circle cx='$cx' cy='$($y+20)' r='10' fill='$($roles["$r"])'/>")
        $c.Add((T $cx ($y + 25) "$r" 12 'bold' '#FFFFFF' 'middle'))
        $i++
    }
}
function Enlace($puntos, $txt = '', $tx = 0, $ty = 0, $guiones = $false) {
    $d = if ($guiones) { "stroke-dasharray='6 5'" } else { '' }
    $c.Add("<polyline points='$puntos' fill='none' stroke='$OSC' stroke-width='1.8' $d marker-end='url(#f)'/>")
    if ($txt) { $c.Add((T $tx $ty $txt 12 'normal' $GRI 'middle' 'italic')) }
}
$script:nodos = @{}
Nodo login 30 430 'Inicio de sesión' '/login · público' '' 200
Nodo panel 300 430 'Panel principal' '/panel · según el rol' 'VRA' 210
Nodo agenda 600 40 'Agenda de citas' '/citas · V: solo sus citas' 'VRA'
Nodo agendar 600 160 'Agendar cita' '/citas/nueva' 'RA'
Nodo prop 600 280 'Propietarios' '/propietarios · búsqueda' 'VRA'
Nodo masc 600 400 'Mascotas' '/mascotas · búsqueda' 'VRA'
Nodo serv 600 520 'Servicios' '/servicios · catálogo' 'VRA'
Nodo usu 600 640 'Usuarios' '/usuarios' 'A'
Nodo bd 600 760 'Estado de la base' '/sistema/estado-bd' 'A'
Nodo detcita 920 40 'Detalle de cita' 'datos, atención y bitácora' 'VRA' 270
Nodo detprop 920 280 'Detalle de propietario' 'datos y sus mascotas' 'VRA' 270
Nodo exped 920 400 'Expediente de mascota' 'historial clínico y citas' 'VRA' 270
Nodo formprop 1250 280 'Nuevo / editar' 'formulario de propietario' 'RA' 190
Nodo e403 300 760 'Acceso denegado (403)' 'URL sin permiso' '' 230
# Menú lateral: desde el panel a cada módulo
$c.Add("<line x1='560' y1='73' x2='560' y2='793' stroke='$OSC' stroke-width='1.8'/>")
Enlace '510,463 560,463'
foreach ($yy in 73, 193, 313, 433, 553, 673, 793) { Enlace "560,$yy 598,$yy" }
$c.Add((T 548 30 'menú lateral' 12 'normal' $GRI 'end' 'italic'))
Enlace '230,452 298,452' 'ingresar' 264 444
Enlace '300,482 230,482' 'cerrar sesión' 264 500
Enlace '830,73 918,73' 'Detalle' 874 65
Enlace '830,178 870,178 870,95 918,95' 'guardar' 900 140
Enlace '830,313 918,313' 'Ver' 874 305
Enlace '830,433 918,433' 'Expediente' 874 425
Enlace '1190,313 1248,313' 'Editar' 1219 305
Enlace '830,330 870,330 870,372 1345,372 1345,348' 'Nuevo' 1100 388
Enlace '1190,440 1220,440 1220,212 832,212' 'Agendar cita (atajo)' 1040 230 $true
Enlace '415,498 415,758' 'URL no permitida' 470 640 $true
# Leyenda
$c.Add("<rect x='30' y='870' width='1400' height='50' rx='6' fill='#F4F7F9' stroke='$BOR'/>")
$lx = 50
foreach ($p in @(@('A', 'Administrador'), @('R', 'Recepcionista'), @('V', 'Veterinario'))) {
    $c.Add("<circle cx='$lx' cy='895' r='10' fill='$($roles[$p[0]])'/>"); $c.Add((T $lx 900 $p[0] 12 'bold' '#FFFFFF' 'middle'))
    $c.Add((T ($lx + 18) 900 $p[1] 13)); $lx += 170
}
$c.Add((T 560 900 'Línea continua: navegación principal · Línea discontinua: atajos entre pantallas y redirecciones' 13 'normal' $GRI))
Guardar 'navegacion' 1460 940 $c

# =====================================================================
# PNG con Chrome (escala 2 para que se lea bien en el documento)
# =====================================================================
$ErrorActionPreference = 'Continue'   # Chrome escribe avisos inofensivos en stderr
$chrome = 'C:\Program Files\Google\Chrome\Application\chrome.exe'
foreach ($f in @(@('er', 1420, 1275), @('arquitectura', 1500, 960), @('navegacion', 1460, 940))) {
    $svg = (Join-Path $dir "$($f[0]).svg"); $png = (Join-Path $dir "$($f[0]).png")
    & $chrome --headless=new --disable-gpu --hide-scrollbars --force-device-scale-factor=2 "--window-size=$($f[1]),$($f[2])" "--screenshot=$png" "file:///$($svg -replace '\\','/')" 2>$null | Out-Null
    Write-Host "Generado $png"
}
