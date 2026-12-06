package cl.duocuc.Induztek.ui.screens

import android.graphics.Bitmap
import android.os.Build
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.core.tween
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import cl.duocuc.Induztek.model.Rol
import cl.duocuc.Induztek.model.Usuario
import cl.duocuc.Induztek.data.ConvertidorImagen
import cl.duocuc.Induztek.permisos.Permisos
import cl.duocuc.Induztek.ui.components.BotonPrincipal
import cl.duocuc.Induztek.ui.components.BotonSecundario
import cl.duocuc.Induztek.ui.components.MarcaCompacta
import cl.duocuc.Induztek.ui.components.TarjetaSeccion
import cl.duocuc.Induztek.ui.theme.Dimens
import cl.duocuc.Induztek.ui.theme.ErrorColor
import cl.duocuc.Induztek.viewmodel.ProtocoloViewModel
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FormularioProtocoloScreen(
    onVerHistorial: (Long) -> Unit,
    onVerComprobante: (Long) -> Unit,
    viewModel: ProtocoloViewModel,
    usuarioActivo: Usuario?,
    onCerrarSesion: () -> Unit,
    onVolverInicio: () -> Unit
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    var confirmarRegistro by remember { mutableStateOf(false) }
    var confirmarAgregarEquipo by remember { mutableStateOf(false) }
    var confirmarCerrarVisita by remember { mutableStateOf(false) }
    var evidenciaEquipo by rememberSaveable(uiState.idEquipo) { mutableStateOf<ByteArray?>(null) }
    var pasoActual by rememberSaveable { mutableStateOf(0) }
    var mensajePermisoCamara by remember { mutableStateOf<String?>(null) }
    var accionNotificacionPendiente by remember { mutableStateOf<(() -> Unit)?>(null) }
    val launcherCamaraEquipo = rememberLauncherForActivityResult(
        ActivityResultContracts.TakePicturePreview()
    ) { bitmap: Bitmap? ->
        if (bitmap != null) {
            evidenciaEquipo = ConvertidorImagen.aBytes(bitmap)
            mensajePermisoCamara = null
        }
    }
    val launcherPermisoCamara = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { concedido ->
        if (concedido) {
            launcherCamaraEquipo.launch(null)
        } else {
            mensajePermisoCamara = "Se necesita permiso de cámara para fotografiar el equipo."
        }
    }
    val launcherPermisoNotificaciones = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { concedido ->
        val accion = accionNotificacionPendiente
        accionNotificacionPendiente = null
        if (!concedido) {
            scope.launch {
                snackbarHostState.showSnackbar(
                    "El registro continuará, pero no recibirás notificaciones en este dispositivo."
                )
            }
        }
        accion?.invoke()
    }
    fun ejecutarConPermisoNotificaciones(accion: () -> Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !Permisos.tiene(context, Permisos.NOTIFICACIONES)
        ) {
            accionNotificacionPendiente = accion
            launcherPermisoNotificaciones.launch(Permisos.NOTIFICACIONES)
        } else {
            accion()
        }
    }
    val esCliente = usuarioActivo?.rolCodigo.equals(Rol.CODIGO_CLIENTE, ignoreCase = true)
    val tecnicoSinAsignaciones = usuarioActivo?.rolCodigo.equals(
        Rol.CODIGO_TECNICO,
        ignoreCase = true
    ) && uiState.instalacionesDisponibles.isEmpty()
    val esTecnico = usuarioActivo?.rolCodigo.equals(Rol.CODIGO_TECNICO, ignoreCase = true)
    val esIngenieria = usuarioActivo?.rolCodigo.equals(Rol.CODIGO_INGENIERO, ignoreCase = true) ||
        usuarioActivo?.rolCodigo.equals(Rol.CODIGO_JEFE_TECNICO, ignoreCase = true)
    val visitaEnCurso = uiState.protocolosPendientesVisita > 0
    val tagsSeleccionables = uiState.tagsDisponibles.filterNot { it in uiState.tagsPendientesVisita }

    LaunchedEffect(uiState.idProtocoloRegistrado) {
        val idProtocolo = uiState.idProtocoloRegistrado ?: return@LaunchedEffect
        pasoActual = 0
        evidenciaEquipo = null
        viewModel.limpiarProtocoloRegistrado()
        viewModel.descartarNotificacionExito()
        onVerComprobante(idProtocolo)
    }

    LaunchedEffect(uiState.mensajeErrorFormulario) {
        uiState.mensajeErrorFormulario?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.descartarErrorFormulario()
        }
    }

    LaunchedEffect(uiState.mensajeNotificacionExito, uiState.idProtocoloRegistrado) {
        val mensaje = uiState.mensajeNotificacionExito ?: return@LaunchedEffect
        if (uiState.idProtocoloRegistrado == null) {
            snackbarHostState.showSnackbar(mensaje)
            viewModel.descartarNotificacionExito()
        }
    }

    LaunchedEffect(usuarioActivo) {
        if (usuarioActivo != null) {
            viewModel.inicializarParaUsuario(usuarioActivo)
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            CenterAlignedTopAppBar(
                navigationIcon = {
                    TextButton(onClick = onVolverInicio) {
                        Text("Volver")
                    }
                },
                title = {
                    MarcaCompacta(
                        subtitulo = "Registro FT-03 · OT ${uiState.otNumero}",
                        sobreFondoOscuro = true
                    )
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    titleContentColor = MaterialTheme.colorScheme.onPrimary
                )
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(Dimens.espacioPantalla),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {

            if (esCliente) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    shape = MaterialTheme.shapes.medium
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            "El registro de protocolos es para el equipo técnico.",
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                        Text(
                            "Consulta los protocolos autorizados desde «Mi Portal».",
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                }
            } else {
                val nombresPasos = listOf(
                    "Seleccionar equipo",
                    "Revisar datos",
                    "Realizar mediciones",
                    "Fotografía y registro"
                )
                Text(
                    "PASO ${pasoActual + 1} DE ${nombresPasos.size}",
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(nombresPasos[pasoActual], style = MaterialTheme.typography.titleLarge)

                if (tecnicoSinAsignaciones) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        shape = MaterialTheme.shapes.medium
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                "SIN INSTALACIONES ASIGNADAS",
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                            Text(
                                "Solicita al Jefe Técnico que asigne tus instalaciones para habilitar el registro de protocolos.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                    }
                }

                if (pasoActual == 0) {
                    TarjetaSeccion(titulo = "1. SELECCIONAR EQUIPO") {
                        SelectorDesplegable(
                            label = "Cliente",
                            opciones = uiState.clientesDisponibles,
                            seleccionActual = uiState.clienteNombre,
                            onSeleccion = { viewModel.onClienteSeleccionado(it) },
                            habilitado = !visitaEnCurso
                        )
                        SelectorDesplegable(
                            label = "Instalación",
                            opciones = uiState.instalacionesDisponibles,
                            seleccionActual = uiState.instalacionNombre,
                            onSeleccion = { viewModel.onInstalacionSeleccionada(it) },
                            habilitado = !visitaEnCurso
                        )
                        SelectorDesplegable(
                            label = "Equipo a revisar (TAG)",
                            opciones = tagsSeleccionables,
                            seleccionActual = uiState.tagEquipo.takeIf { it in tagsSeleccionables }.orEmpty(),
                            onSeleccion = { viewModel.onTagEquipoSeleccionado(it) },
                            habilitado = tagsSeleccionables.isNotEmpty()
                        )
                        if (uiState.tagsDisponibles.isNotEmpty()) {
                            Text(
                                "Cada TAG corresponde a un protocolo. Puedes agregar varios equipos a la misma visita; se registrará un protocolo por equipo.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        ErrorCampoProtocolo(
                            uiState.mensajeErrorFormulario?.takeIf {
                                it.startsWith("Este equipo ya fue agregado") ||
                                    it.startsWith("Cierre la visita pendiente")
                            }
                        )
                        if (uiState.tagsDisponibles.isEmpty()) {
                            Text(
                                "Selecciona una instalación con equipos disponibles para continuar.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                    if (visitaEnCurso && tagsSeleccionables.isEmpty()) {
                        Text(
                            "Ya agregaste todos los equipos disponibles de esta instalación a la visita.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                if (pasoActual == 1) {
                    TarjetaSeccion(titulo = "2. DATOS DE LA VISITA") {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CampoSoloLectura(
                            etiqueta = "Fecha",
                            valor = uiState.fechaVisita,
                            modifier = Modifier.weight(1f)
                        )
                        CampoSoloLectura(
                            etiqueta = "Hora de inicio",
                            valor = uiState.horaInicio,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    ErrorCampoProtocolo(
                        uiState.mensajeErrorFormulario?.takeIf {
                            it.startsWith("La fecha u hora")
                        }
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = uiState.tempAmbiente,
                            onValueChange = { viewModel.onTempAmbienteCambia(it) },
                            label = { Text("T° Amb (°C) *") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            isError = uiState.mensajeErrorTemperatura != null,
                            supportingText = { ErrorCampoProtocolo(uiState.mensajeErrorTemperatura) },
                            enabled = !esCliente && !visitaEnCurso,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = uiState.humedadPct,
                            onValueChange = { viewModel.onHumedadPctCambia(it) },
                            label = { Text("Humedad (%) *") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            isError = uiState.mensajeErrorHumedad != null,
                            supportingText = { ErrorCampoProtocolo(uiState.mensajeErrorHumedad) },
                            enabled = !esCliente && !visitaEnCurso,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    if (esTecnico) {
                        CampoSoloLectura(
                            etiqueta = "Técnico responsable",
                            valor = uiState.tecnicoNombre
                        )
                    }
                    if (esIngenieria) {
                        OutlinedTextField(
                            value = uiState.ingenieroNombre,
                            onValueChange = viewModel::onIngenieroNombreCambia,
                            label = { Text("Ingeniero responsable") },
                            enabled = !visitaEnCurso,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    SelectorDesplegable(
                        label = "Tipo de visita",
                        opciones = listOf("SOLO PRUEBAS", "PRUEBAS Y MANTENIMIENTO"),
                        seleccionActual = uiState.tipoVisita,
                        onSeleccion = { viewModel.onTipoVisitaCambia(it) },
                        habilitado = !esCliente && !visitaEnCurso
                    )
                    if (uiState.tipoVisita.replace('_', ' ') == "PRUEBAS Y MANTENIMIENTO") {
                        OutlinedTextField(
                            value = uiState.descripcionMantenimiento,
                            onValueChange = { viewModel.onDescripcionMantenimientoCambia(it) },
                            label = { Text("Descripción del mantenimiento *") },
                            isError = uiState.mensajeErrorDescripcionMantenimiento != null,
                            supportingText = { ErrorCampoProtocolo(uiState.mensajeErrorDescripcionMantenimiento) },
                            enabled = !esCliente && !visitaEnCurso,
                            modifier = Modifier.fillMaxWidth(),
                            minLines = 2
                        )
                    }
                }

                TarjetaSeccion(titulo = "REALIZACIÓN DEL ENSAYO") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Pruebas realizadas", fontWeight = FontWeight.SemiBold)
                        Switch(
                            checked = uiState.pruebaRealizada,
                            onCheckedChange = { viewModel.onPruebaRealizadaCambia(it) },
                            enabled = !esCliente
                        )
                    }
                    if (!uiState.pruebaRealizada) {
                        OutlinedTextField(
                            value = uiState.motivoNoRealizada,
                            onValueChange = { viewModel.onMotivoNoRealizadaCambia(it) },
                            label = { Text("Motivo por el que no se realizó *") },
                            isError = uiState.errorMotivoNoRealizada != null,
                            supportingText = { ErrorCampoProtocolo(uiState.errorMotivoNoRealizada) },
                            enabled = !esCliente,
                            modifier = Modifier.fillMaxWidth(),
                            minLines = 2
                        )
                    }
                }

                TarjetaSeccion(titulo = "2. DATOS DEL EQUIPO (PLACA)") {
                    CampoSoloLectura(etiqueta = "Equipo seleccionado (TAG)", valor = uiState.tagEquipo)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CampoSoloLectura("Tipo", uiState.tipoEquipo, Modifier.weight(1f))
                        CampoSoloLectura("Marca", uiState.marcaEquipo, Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CampoSoloLectura("Modelo", uiState.modeloEquipo, Modifier.weight(1f))
                        CampoSoloLectura("Potencia", uiState.potenciaKva, Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CampoSoloLectura("Nº de serie", uiState.numeroSerieEquipo, Modifier.weight(1f))
                        CampoSoloLectura("Año", uiState.anoFabricacion, Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CampoSoloLectura("Tensiones", uiState.tensiones, Modifier.weight(1f))
                        CampoSoloLectura(
                            "Tap / Grupo",
                            "${uiState.tapPosition} / ${uiState.conexionGrupo}",
                            Modifier.weight(1f)
                        )
                    }
                }
                }

                if (pasoActual == 3) {
                TarjetaSeccion(titulo = "EVIDENCIA FOTOGRÁFICA DEL EQUIPO") {
                    Text(
                        "Toma una foto de la placa o del estado del equipo para adjuntarla al protocolo.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    BotonPrincipal(
                        texto = if (evidenciaEquipo == null) "Tomar foto del equipo" else "Volver a tomar foto",
                        onClick = {
                            if (Permisos.tiene(context, Permisos.CAMARA)) {
                                launcherCamaraEquipo.launch(null)
                            } else {
                                launcherPermisoCamara.launch(Permisos.CAMARA)
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        habilitado = !esCliente && !tecnicoSinAsignaciones
                    )
                    mensajePermisoCamara?.let {
                        Text(it, color = ErrorColor, style = MaterialTheme.typography.bodySmall)
                    }
                    evidenciaEquipo?.let { bytes ->
                        remember(bytes) { ConvertidorImagen.aBitmap(bytes)?.asImageBitmap() }?.let { imagen ->
                            Image(
                                bitmap = imagen,
                                contentDescription = "Evidencia fotográfica del equipo",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.fillMaxWidth().height(220.dp)
                            )
                        }
                    }
                }
                }

                if (pasoActual == 2) {
                if (uiState.pruebaRealizada) when (uiState.tipoEquipo) {
                    "Transformador" -> {
                        TarjetaSeccion(titulo = "3. RESISTENCIA DE AISLACIÓN (MΩ)") {
                            val opcionesInstAis = uiState.instrumentosDisponiblesAislacion.map { "${it.modelo} (${it.numeroSerie})" }
                            SelectorDesplegable(label = "Instrumento Megóhmetro", opciones = opcionesInstAis, seleccionActual = "${uiState.instrumentoAislacionSeleccionado.modelo} (${uiState.instrumentoAislacionSeleccionado.numeroSerie})", onSeleccion = { viewModel.onInstrumentoAislacionSeleccionado(it) }, habilitado = !esCliente)
                            ErrorCampoProtocolo(errorInstrumento(uiState.mensajeErrorFormulario, opcionesInstAis))
                            Spacer(modifier = Modifier.height(8.dp))

                            uiState.aislacionFilas.forEachIndexed { idx, fila ->
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    OutlinedTextField(value = fila.lectura1Min, onValueChange = { viewModel.onAislacionCambia(idx, it, fila.lectura10Min) }, label = { Text("${fila.devanado} 1m") }, enabled = !esCliente, modifier = Modifier.weight(1f))
                                    OutlinedTextField(value = fila.lectura10Min, onValueChange = { viewModel.onAislacionCambia(idx, fila.lectura1Min, it) }, label = { Text("10m") }, enabled = !esCliente, modifier = Modifier.weight(1f))
                                    Text(text = "IP: ${fila.ipCalculado}", modifier = Modifier.weight(0.5f), color = MaterialTheme.colorScheme.tertiary, fontWeight = FontWeight.SemiBold)
                                }
                                ErrorCampoProtocolo(
                                    errorMedicion(uiState.mensajeErrorMediciones, "Aislación ${fila.devanado}:")
                                )
                            }
                        }

                        TarjetaSeccion(titulo = "4. RELACIÓN DE TRANSFORMACIÓN (TTR)") {
                            val opcionesInstTtr = uiState.instrumentosDisponiblesTtr.map { "${it.modelo} (${it.numeroSerie})" }
                            SelectorDesplegable(label = "Instrumento TTR", opciones = opcionesInstTtr, seleccionActual = "${uiState.instrumentoTtrSeleccionado.modelo} (${uiState.instrumentoTtrSeleccionado.numeroSerie})", onSeleccion = { viewModel.onInstrumentoTtrSeleccionado(it) }, habilitado = !esCliente)
                            ErrorCampoProtocolo(errorInstrumento(uiState.mensajeErrorFormulario, opcionesInstTtr))
                            Spacer(modifier = Modifier.height(8.dp))

                            uiState.ttrFilas.forEachIndexed { idx, fila ->
                                OutlinedTextField(value = fila.relacionMedida, onValueChange = { viewModel.onTtrMedidaCambia(idx, it) }, label = { Text("Fase ${fila.fase} (Teórica: ${fila.relacionTeorica})") }, enabled = !esCliente, modifier = Modifier.fillMaxWidth())
                                ErrorCampoProtocolo(
                                    errorMedicion(uiState.mensajeErrorMediciones, "TTR ${fila.fase}:")
                                )
                            }
                        }

                        TarjetaSeccion(titulo = "5. RESISTENCIA DE DEVANADOS") {
                            val opcionesInstDev = uiState.instrumentosDisponiblesDevanados.map { "${it.modelo} (${it.numeroSerie})" }
                            SelectorDesplegable(label = "Instrumento Micro-ohmímetro", opciones = opcionesInstDev, seleccionActual = "${uiState.instrumentoDevanadosSeleccionado.modelo} (${uiState.instrumentoDevanadosSeleccionado.numeroSerie})", onSeleccion = { viewModel.onInstrumentoDevanadosSeleccionado(it) }, habilitado = !esCliente)
                            ErrorCampoProtocolo(errorInstrumento(uiState.mensajeErrorFormulario, opcionesInstDev))
                            Spacer(modifier = Modifier.height(8.dp))

                            uiState.devanadoFilas.forEachIndexed { idx, fila ->
                                Text("Devanado ${fila.devanado} (${fila.unidad})", fontWeight = FontWeight.Bold)
                                SelectorDesplegable(
                                    label = "Evaluación manual",
                                    opciones = listOf("APROBADO", "OBSERVADO", "RECHAZADO"),
                                    seleccionActual = fila.resultadoManual,
                                    onSeleccion = { viewModel.onDevanadoResultadoCambia(idx, it) },
                                    habilitado = !esCliente
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    OutlinedTextField(value = fila.faseU, onValueChange = { viewModel.onDevanadoCambia(idx, it, fila.faseV, fila.faseW) }, label = { Text("Fase U") }, enabled = !esCliente, modifier = Modifier.weight(1f))
                                    OutlinedTextField(value = fila.faseV, onValueChange = { viewModel.onDevanadoCambia(idx, fila.faseU, it, fila.faseW) }, label = { Text("Fase V") }, enabled = !esCliente, modifier = Modifier.weight(1f))
                                    OutlinedTextField(value = fila.faseW, onValueChange = { viewModel.onDevanadoCambia(idx, fila.faseU, fila.faseV, it) }, label = { Text("Fase W") }, enabled = !esCliente, modifier = Modifier.weight(1f))
                                }
                                ErrorCampoProtocolo(
                                    errorMedicion(
                                        uiState.mensajeErrorMediciones,
                                        "Devanado ${fila.devanado}:"
                                    )
                                )
                            }
                        }
                    }

                    "Celda MT", "Interruptor" -> {
                        TarjetaSeccion(titulo = "3. RESISTENCIA DE AISLACIÓN (MΩ)") {
                            val opcionesInstAis = uiState.instrumentosDisponiblesAislacion.map { "${it.modelo} (${it.numeroSerie})" }
                            SelectorDesplegable(label = "Instrumento Megóhmetro", opciones = opcionesInstAis, seleccionActual = "${uiState.instrumentoAislacionSeleccionado.modelo} (${uiState.instrumentoAislacionSeleccionado.numeroSerie})", onSeleccion = { viewModel.onInstrumentoAislacionSeleccionado(it) }, habilitado = !esCliente)
                            uiState.aislacionFilas.forEachIndexed { idx, fila ->
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    OutlinedTextField(value = fila.lectura1Min, onValueChange = { viewModel.onAislacionCambia(idx, it, fila.lectura10Min) }, label = { Text("${fila.devanado} 1m") }, enabled = !esCliente, modifier = Modifier.weight(1f))
                                    OutlinedTextField(value = fila.lectura10Min, onValueChange = { viewModel.onAislacionCambia(idx, fila.lectura1Min, it) }, label = { Text("10m") }, enabled = !esCliente, modifier = Modifier.weight(1f))
                                    Text(text = "IP: ${fila.ipCalculado}", modifier = Modifier.weight(0.5f), color = MaterialTheme.colorScheme.tertiary, fontWeight = FontWeight.SemiBold)
                                }
                                ErrorCampoProtocolo(
                                    errorMedicion(uiState.mensajeErrorMediciones, "Aislación ${fila.devanado}:")
                                )
                            }
                        }
                        TarjetaSeccion(titulo = "3. RESISTENCIA DE CONTACTOS (µΩ)") {
                            val opcionesInstDev = uiState.instrumentosDisponiblesDevanados.map { "${it.modelo} (${it.numeroSerie})" }
                            SelectorDesplegable(label = "Micro-ohmímetro", opciones = opcionesInstDev, seleccionActual = "${uiState.instrumentoDevanadosSeleccionado.modelo} (${uiState.instrumentoDevanadosSeleccionado.numeroSerie})", onSeleccion = { viewModel.onInstrumentoDevanadosSeleccionado(it) }, habilitado = !esCliente)
                            ErrorCampoProtocolo(errorInstrumento(uiState.mensajeErrorFormulario, opcionesInstDev))
                            uiState.contactosFilas.forEachIndexed { idx, fila ->
                                OutlinedTextField(value = fila.valorMedidoUohm, onValueChange = { viewModel.onContactoMedidoCambia(idx, it) }, label = { Text("${fila.polo} (Máx placa: ${if (fila.valorMaximoPlacaUohm > 0) fila.valorMaximoPlacaUohm else "sin dato"} µΩ)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), enabled = !esCliente, modifier = Modifier.fillMaxWidth())
                                ErrorCampoProtocolo(
                                    errorMedicion(uiState.mensajeErrorMediciones, "${fila.polo}:")
                                )
                            }
                        }
                    }

                    "Cable de poder" -> {
                        TarjetaSeccion(titulo = "3. RESISTENCIA DE AISLACIÓN (MΩ)") {
                            val opcionesInstAis = uiState.instrumentosDisponiblesAislacion.map { "${it.modelo} (${it.numeroSerie})" }
                            SelectorDesplegable(label = "Instrumento Megóhmetro", opciones = opcionesInstAis, seleccionActual = "${uiState.instrumentoAislacionSeleccionado.modelo} (${uiState.instrumentoAislacionSeleccionado.numeroSerie})", onSeleccion = { viewModel.onInstrumentoAislacionSeleccionado(it) }, habilitado = !esCliente)
                            ErrorCampoProtocolo(errorInstrumento(uiState.mensajeErrorFormulario, opcionesInstAis))
                            uiState.aislacionFilas.forEachIndexed { idx, fila ->
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    OutlinedTextField(value = fila.lectura1Min, onValueChange = { viewModel.onAislacionCambia(idx, it, fila.lectura10Min) }, label = { Text("${fila.devanado} 1m") }, enabled = !esCliente, modifier = Modifier.weight(1f))
                                    OutlinedTextField(value = fila.lectura10Min, onValueChange = { viewModel.onAislacionCambia(idx, fila.lectura1Min, it) }, label = { Text("10m") }, enabled = !esCliente, modifier = Modifier.weight(1f))
                                    Text(text = "IP: ${fila.ipCalculado}", modifier = Modifier.weight(0.5f), color = MaterialTheme.colorScheme.tertiary, fontWeight = FontWeight.SemiBold)
                                }
                                ErrorCampoProtocolo(
                                    errorMedicion(uiState.mensajeErrorMediciones, "Aislación ${fila.devanado}:")
                                )
                            }
                        }
                    }

                    "Relé de protección" -> {
                        TarjetaSeccion(titulo = "3. INYECCIÓN SECUNDARIA") {
                            val opcionesInstRele = uiState.instrumentosDisponiblesRele.map { "${it.modelo} (${it.numeroSerie})" }
                            SelectorDesplegable(label = "Instrumento de inyección", opciones = opcionesInstRele, seleccionActual = "${uiState.instrumentoReleSeleccionado.modelo} (${uiState.instrumentoReleSeleccionado.numeroSerie})", onSeleccion = { viewModel.onInstrumentoReleSeleccionado(it) }, habilitado = !esCliente)
                            ErrorCampoProtocolo(errorInstrumento(uiState.mensajeErrorFormulario, opcionesInstRele))
                            uiState.releFilas.forEachIndexed { idx, fila ->
                                OutlinedTextField(value = fila.corrienteMedidaA, onValueChange = { viewModel.onReleCorrienteMedidaCambia(idx, it) }, label = { Text("Corriente medida (A)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), enabled = !esCliente, modifier = Modifier.fillMaxWidth())
                                OutlinedTextField(value = fila.tiempoMedidoMs, onValueChange = { viewModel.onReleMedicionCambia(idx, it, fila.operaCorrectamente) }, label = { Text("Tiempo Medido (ms) - Esp: ${fila.tiempoEsperadoMs}") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), enabled = !esCliente, modifier = Modifier.fillMaxWidth())
                                ErrorCampoProtocolo(
                                    errorMedicion(uiState.mensajeErrorMediciones, "Relé ${fila.funcion}:")
                                )
                                Text(
                                    "Desviación máxima de corriente/tiempo: ${"%.2f".format(java.util.Locale.ROOT, fila.diferenciaTiempoPct)} %",
                                    style = MaterialTheme.typography.bodySmall
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    FilterChip(
                                        selected = fila.operaCorrectamente == true,
                                        onClick = { viewModel.onReleOperacionCambia(idx, true) },
                                        label = { Text("Operó") },
                                        enabled = !esCliente
                                    )
                                    FilterChip(
                                        selected = fila.operaCorrectamente == false,
                                        onClick = { viewModel.onReleOperacionCambia(idx, false) },
                                        label = { Text("No operó") },
                                        enabled = !esCliente
                                    )
                                }
                            }
                        }
                    }
                }

                TarjetaSeccion(titulo = "6. OBSERVACIONES") {
                    OutlinedTextField(
                        value = uiState.observaciones,
                        onValueChange = { viewModel.onObservacionesCambia(it) },
                        label = { Text("Observaciones de la prueba (ej: fuga de aceite)") },
                        enabled = !esCliente,
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 2
                    )
                }

                TarjetaSeccion(titulo = "7. FIRMAS / RECEPCIÓN CLIENTE") {
                    OutlinedTextField(
                        value = uiState.clienteRecibeNombre,
                        onValueChange = { viewModel.onClienteRecibeNombreCambia(it) },
                        label = { Text("Nombre Receptor *") },
                        isError = uiState.mensajeErrorNombreClienteRecibe != null,
                        supportingText = { ErrorCampoProtocolo(uiState.mensajeErrorNombreClienteRecibe) },
                        enabled = !esCliente && !visitaEnCurso,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = uiState.clienteRecibeRut,
                        onValueChange = { viewModel.onClienteRecibeRutCambia(it) },
                        label = { Text("RUT Receptor *") },
                        isError = uiState.errorRutClienteRecibe,
                        supportingText = { ErrorCampoProtocolo(uiState.mensajeErrorRutClienteRecibe) },
                        enabled = !esCliente && !visitaEnCurso,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = uiState.clienteRecibeCargo,
                        onValueChange = { viewModel.onClienteRecibeCargoCambia(it) },
                        label = { Text("Cargo Receptor *") },
                        isError = uiState.mensajeErrorCargoClienteRecibe != null,
                        supportingText = { ErrorCampoProtocolo(uiState.mensajeErrorCargoClienteRecibe) },
                        enabled = !esCliente && !visitaEnCurso,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                }

                if (pasoActual == 3) {
                if (usuarioActivo != null && !esCliente) {
                    if (uiState.protocolosPendientesVisita == 0) {
                        BotonPrincipal(
                            texto = "Registrar protocolo",
                            onClick = {
                                when {
                                    !viewModel.validarDatosVisita() -> pasoActual = 1
                                    !viewModel.validarMediciones() -> pasoActual = 2
                                    !viewModel.validarRecepcion() -> pasoActual = 2
                                    else -> confirmarRegistro = true
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                            habilitado = !tecnicoSinAsignaciones
                        )
                    } else {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            shape = MaterialTheme.shapes.medium
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    "VISITA EN PREPARACIÓN · ${uiState.protocolosPendientesVisita} EQUIPO(S)",
                                    fontWeight = FontWeight.Bold,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                                Text(
                                    uiState.tagsPendientesVisita.joinToString(" · "),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                                Text(
                                    "Agrega otro equipo o cierra la visita para registrar los protocolos.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                            }
                        }
                    }
                    BotonPrincipal(
                        texto = "Agregar equipo a la visita",
                        onClick = {
                            when {
                                !viewModel.validarDatosVisita() -> pasoActual = 1
                                !viewModel.validarMediciones() -> pasoActual = 2
                                !viewModel.validarRecepcion() -> pasoActual = 2
                                else -> confirmarAgregarEquipo = true
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        habilitado = !tecnicoSinAsignaciones &&
                            uiState.tagEquipo !in uiState.tagsPendientesVisita &&
                            tagsSeleccionables.isNotEmpty()
                    )
                    if (uiState.protocolosPendientesVisita > 0) {
                        BotonPrincipal(
                            texto = "Cerrar visita y registrar todo",
                            onClick = { confirmarCerrarVisita = true },
                            modifier = Modifier.fillMaxWidth(),
                            habilitado = !tecnicoSinAsignaciones
                        )
                    }
                }
                }

                if (pasoActual in 1..2) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        BotonSecundario(
                            texto = "Anterior",
                            onClick = { pasoActual -= 1 },
                            modifier = Modifier.weight(1f)
                        )
                        BotonPrincipal(
                            texto = "Siguiente",
                            onClick = {
                                val puedeContinuar = when (pasoActual) {
                                    1 -> viewModel.validarDatosVisita()
                                    2 -> viewModel.validarMediciones()
                                    else -> true
                                }
                                if (puedeContinuar) pasoActual += 1
                            },
                            modifier = Modifier.weight(1f),
                            habilitado = true
                        )
                    }
                } else if (pasoActual == 0) {
                    BotonPrincipal(
                        texto = "Comenzar registro",
                        onClick = {
                            if (uiState.idEquipo > 0L && uiState.tagsDisponibles.isNotEmpty()) {
                                pasoActual = 1
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        habilitado = uiState.idEquipo > 0L && uiState.tagsDisponibles.isNotEmpty()
                    )
                } else {
                    BotonSecundario(
                        texto = "Volver al paso anterior",
                        onClick = { pasoActual -= 1 },
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Spacer(Modifier.height(20.dp))
        }
    }
    }

    if (usuarioActivo != null && confirmarRegistro) {
        AlertDialog(
            onDismissRequest = { confirmarRegistro = false },
            title = { Text("Registrar protocolo") },
            text = { Text("¿Registrar el protocolo de ${uiState.tagEquipo} para ${uiState.instalacionNombre}?") },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmarRegistro = false
                        ejecutarConPermisoNotificaciones {
                            val registrado = viewModel.onRegistrarProtocolo(
                                usuarioActivo.idUsuario,
                                evidenciaEquipo = evidenciaEquipo
                            )
                            if (!registrado) {
                                val estadoActualizado = viewModel.uiState.value
                                pasoActual = if (
                                    estadoActualizado.mensajeErrorTemperatura != null ||
                                    estadoActualizado.mensajeErrorHumedad != null ||
                                    estadoActualizado.mensajeErrorDescripcionMantenimiento != null ||
                                    estadoActualizado.mensajeErrorFormulario?.startsWith("La fecha u hora") == true
                                ) {
                                    1
                                } else {
                                    2
                                }
                            }
                        }
                    }
                ) {
                    Text("Registrar")
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmarRegistro = false }) {
                    Text("Revisar")
                }
            }
        )
    }

    if (usuarioActivo != null && confirmarAgregarEquipo) {
        AlertDialog(
            onDismissRequest = { confirmarAgregarEquipo = false },
            title = { Text("Agregar equipo a la visita") },
            text = { Text("¿Agregar ${uiState.tagEquipo} a la visita OT-${uiState.otNumero}?") },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmarAgregarEquipo = false
                        val agregado = viewModel.onRegistrarProtocolo(
                            usuarioActivo.idUsuario,
                            agregarAVisita = true,
                            evidenciaEquipo = evidenciaEquipo
                        )
                        if (agregado) {
                            evidenciaEquipo = null
                            pasoActual = 0
                            val estadoActualizado = viewModel.uiState.value
                            estadoActualizado.tagsDisponibles
                                .firstOrNull { it !in estadoActualizado.tagsPendientesVisita }
                                ?.let(viewModel::onTagEquipoSeleccionado)
                        } else {
                            val estadoActualizado = viewModel.uiState.value
                            pasoActual = when {
                                estadoActualizado.mensajeErrorTemperatura != null ||
                                    estadoActualizado.mensajeErrorHumedad != null ||
                                    estadoActualizado.mensajeErrorDescripcionMantenimiento != null ||
                                    estadoActualizado.mensajeErrorFormulario?.startsWith("La fecha u hora") == true -> 1
                                else -> 2
                            }
                        }
                    }
                ) {
                    Text("Agregar")
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmarAgregarEquipo = false }) {
                    Text("Revisar")
                }
            }
        )
    }

    if (usuarioActivo != null && confirmarCerrarVisita) {
        AlertDialog(
            onDismissRequest = { confirmarCerrarVisita = false },
            title = { Text("Cerrar visita") },
            text = {
                Text(
                    "Se registrarán ${uiState.protocolosPendientesVisita} protocolo(s) " +
                        "y no podrás editar esta visita desde este formulario. ¿Continuar?"
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmarCerrarVisita = false
                        ejecutarConPermisoNotificaciones {
                            viewModel.cerrarVisita(usuarioActivo.idUsuario)
                        }
                    }
                ) {
                    Text("Cerrar y registrar")
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmarCerrarVisita = false }) {
                    Text("Seguir revisando")
                }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SelectorDesplegable(
    label: String,
    opciones: List<String>,
    seleccionActual: String,
    onSeleccion: (String) -> Unit,
    habilitado: Boolean
) {
    var expandido by remember { mutableStateOf(false) }
    ExposedDropdownMenuBox(expanded = expandido, onExpandedChange = { if (habilitado) expandido = it }) {
        OutlinedTextField(
            value = seleccionActual,
            onValueChange = {},
            readOnly = true,
            label = { Text(label) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expandido) },
            modifier = Modifier.fillMaxWidth().menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
        )
        ExposedDropdownMenu(expanded = expandido, onDismissRequest = { expandido = false }) {
            opciones.forEach { opcion ->
                DropdownMenuItem(
                    text = { Text(opcion) },
                    onClick = { onSeleccion(opcion); expandido = false }
                )
            }
        }
    }

}

@Composable
private fun CampoSoloLectura(
    etiqueta: String,
    valor: String,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier) {
        Text(
            text = etiqueta,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = valor.ifBlank { "Sin información" },
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun ErrorCampoProtocolo(error: String?) {
    AnimatedVisibility(
        visible = error != null,
        enter = fadeIn(tween(160)) + expandVertically(tween(180)),
        exit = fadeOut(tween(120)) + shrinkVertically(tween(160))
    ) {
        error?.let {
            Text(
                text = it,
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall
            )
        }
    }
}

private fun errorMedicion(error: String?, prefijo: String): String? =
    error?.takeIf { it.startsWith(prefijo) }

private fun errorInstrumento(error: String?, opciones: List<String>): String? {
    val instrumento = error
        ?.takeIf { it.startsWith("La calibración") }
        ?.substringAfter("instrumento ")
        ?.substringBefore(" (S/N:")
        ?: return null
    return error.takeIf { opciones.any { opcion -> opcion.startsWith(instrumento) } }
}