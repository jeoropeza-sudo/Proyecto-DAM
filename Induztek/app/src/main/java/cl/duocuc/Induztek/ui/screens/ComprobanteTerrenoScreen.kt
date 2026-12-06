package cl.duocuc.Induztek.ui.screens

import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import cl.duocuc.Induztek.model.EstadoProtocolo
import cl.duocuc.Induztek.model.Rol
import cl.duocuc.Induztek.model.Usuario
import cl.duocuc.Induztek.model.ProtocoloTerreno
import cl.duocuc.Induztek.data.ConvertidorImagen
import cl.duocuc.Induztek.permisos.Permisos
import cl.duocuc.Induztek.ui.components.LogoInduztek
import cl.duocuc.Induztek.ui.components.MarcaCompacta
import cl.duocuc.Induztek.ui.theme.Dimens
import cl.duocuc.Induztek.ui.theme.ErrorColor
import cl.duocuc.Induztek.ui.theme.Exito
import cl.duocuc.Induztek.viewmodel.ProtocoloViewModel
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ComprobanteTerrenoScreen(
    idProtocolo: Long,
    viewModel: ProtocoloViewModel,
    usuarioActivo: Usuario?,
    onVolver: () -> Unit
) {
    val context = LocalContext.current
    val errorLecturaRemota by viewModel.errorLecturaRemota.collectAsState()
    var protocolo by remember(idProtocolo) { mutableStateOf<ProtocoloTerreno?>(null) }
    var motivoRevision by remember(idProtocolo) { mutableStateOf("") }
    var mensajeRevision by remember(idProtocolo) { mutableStateOf<String?>(null) }
    var accionRevisionPendiente by remember { mutableStateOf<String?>(null) }
    var solicitudPermisoNotificacionesRealizada by rememberSaveable(idProtocolo) {
        mutableStateOf(false)
    }
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val esCliente = usuarioActivo?.rolCodigo.equals(
        Rol.CODIGO_CLIENTE,
        ignoreCase = true
    )
    val esIngenieria = usuarioActivo?.rolCodigo.equals(
        Rol.CODIGO_INGENIERO,
        ignoreCase = true
    ) || usuarioActivo?.rolCodigo.equals(
        Rol.CODIGO_JEFE_TECNICO,
        ignoreCase = true
    )
    val launcherPermisoNotificaciones = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { concedido ->
        if (!concedido) {
            scope.launch {
                val resultado = snackbarHostState.showSnackbar(
                    message = "Sin permiso no recibirás notificaciones de cambios de protocolo.",
                    actionLabel = "Abrir ajustes",
                    withDismissAction = true
                )
                if (resultado == SnackbarResult.ActionPerformed) {
                    Permisos.abrirAjustes(context)
                }
            }
        }
    }

    fun cambiarEstadoProtocolo(estadoNuevo: String) {
        val usuarioRevisor = usuarioActivo
        if (usuarioRevisor == null) {
            mensajeRevision = "Inicia sesión con un perfil autorizado para revisar el protocolo."
            return
        }

        val motivo = if (estadoNuevo == "FORMALIZADO") {
            "Aprobado y formalizado oficialmente"
        } else {
            motivoRevision.trim()
        }
        scope.launch {
            val protocoloActualizado = viewModel.cambiarEstadoProtocolo(
                idProtocolo,
                estadoNuevo,
                usuarioRevisor,
                motivo
            )
            if (protocoloActualizado == null || protocoloActualizado.estado != estadoNuevo) {
                mensajeRevision = when (estadoNuevo) {
                    "OBSERVADO" -> "No se observó el protocolo. Verifica que siga pendiente y que el motivo esté completo."
                    "ANULADO" -> "No se anuló el protocolo. Verifica que siga pendiente y que indicaste el motivo."
                    else -> "No se formalizó el protocolo. Verifica que siga pendiente de revisión."
                }
                return@launch
            }

            protocolo = protocoloActualizado
            mensajeRevision = null
            val mensajeConfirmacion = when (estadoNuevo) {
                "OBSERVADO" -> "Protocolo observado; el motivo quedó registrado."
                "ANULADO" -> "Protocolo anulado; el motivo quedó registrado."
                else -> "Protocolo formalizado correctamente."
            }
            snackbarHostState.showSnackbar(mensajeConfirmacion)
        }
    }

    LaunchedEffect(idProtocolo, usuarioActivo) {
        protocolo = viewModel.cargarDetalleProtocoloVisible(idProtocolo, usuarioActivo)
    }
    LaunchedEffect(idProtocolo, usuarioActivo, protocolo?.estado) {
        val estado = protocolo?.let { EstadoProtocolo.desdeCodigo(it.estado) }
        if (
            esIngenieria &&
            (estado == EstadoProtocolo.REGISTRADO_TERRENO ||
                estado == EstadoProtocolo.OBSERVADO) &&
            !solicitudPermisoNotificacionesRealizada &&
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !Permisos.tiene(context, Permisos.NOTIFICACIONES)
        ) {
            solicitudPermisoNotificacionesRealizada = true
            launcherPermisoNotificaciones.launch(Permisos.NOTIFICACIONES)
        }
    }
    LaunchedEffect(mensajeRevision) {
        mensajeRevision?.let {
            snackbarHostState.showSnackbar(it)
            mensajeRevision = null
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            CenterAlignedTopAppBar(
                navigationIcon = {
                    IconButton(onClick = onVolver) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Volver"
                        )
                    }
                },
                title = {
                    MarcaCompacta(subtitulo = "Acta de terreno", sobreFondoOscuro = true)
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    navigationIconContentColor = MaterialTheme.colorScheme.onPrimary,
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
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            val registro = protocolo
            if (errorLecturaRemota != null) {
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer,
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        errorLecturaRemota.orEmpty(),
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }
            if (registro == null) {
                Text(
                    "No se encontró el protocolo o no tienes permiso para consultarlo.",
                    color = MaterialTheme.colorScheme.error,
                    fontWeight = FontWeight.Bold
                )
            } else {
                val estado = EstadoProtocolo.desdeCodigo(registro.estado)
                val estadoVisible = when (estado) {
                    EstadoProtocolo.REGISTRADO_TERRENO, EstadoProtocolo.OBSERVADO -> "PENDIENTE DE FORMALIZACIÓN"
                    else -> estado.etiquetaTecnica.uppercase()
                }

                Surface(
                color = MaterialTheme.colorScheme.primaryContainer,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        LogoInduztek(sobreFondoOscuro = false, modifier = Modifier.size(76.dp))
                        Text("OT-${registro.numeroOt}", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onPrimaryContainer)
                    }
                    Text("Protocolo Nº: ${registro.numeroProtocolo}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onPrimaryContainer)

                    HorizontalDivider()

                    Surface(
                        color = MaterialTheme.colorScheme.tertiaryContainer,
                        shape = RoundedCornerShape(4.dp)
                    ) {
                        Text(
                            text = estadoVisible,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onTertiaryContainer
                        )
                    }
                }
            }

            FilaComprobante("Empresa Cliente", registro.clienteNombre)
            FilaComprobante("Instalación", registro.instalacionNombre)
            FilaComprobante("Tipo de visita", registro.tipoVisita.replace('_', ' '))
            FilaComprobante("Descripción de mantenimiento", registro.descripcionMantenimiento.orEmpty())
            FilaComprobante("Fecha y Hora", registro.fechaHora)
            FilaComprobante("Técnico a Cargo", registro.tecnicoNombre)
            if (registro.ingenieroNombre.isNotBlank()) {
                FilaComprobante("Ingeniero Responsable", registro.ingenieroNombre)
            }

            HorizontalDivider()

            Text("DATOS DEL EQUIPO PROBADO", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
            FilaComprobante("TAG Equipo", registro.tagEquipo)
            FilaComprobante("Tipo de equipo", registro.tipoEquipo)
            FilaComprobante("Marca / modelo", "${registro.marcaEquipo} / ${registro.modeloEquipo}")
            FilaComprobante("Nº de serie", registro.numeroSerieEquipo)
            FilaComprobante("Año de fabricación", registro.anoFabricacion)
            FilaComprobante("Potencia", registro.potenciaKva)
            FilaComprobante("Tensiones", registro.tensiones)
            FilaComprobante("Tap / grupo de conexión", "${registro.posicionTap} / ${registro.grupoConexion}")
            val evidencia = remember(registro.evidenciaEquipo) {
                registro.evidenciaEquipo?.let { ConvertidorImagen.aBitmap(it)?.asImageBitmap() }
            }
            evidencia?.let { imagen ->
                Text("EVIDENCIA FOTOGRÁFICA", fontWeight = FontWeight.Bold)
                Image(
                    bitmap = imagen,
                    contentDescription = "Evidencia fotográfica del equipo ${registro.tagEquipo}",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxWidth().heightIn(max = 320.dp)
                )
            }

            HorizontalDivider()

            Text("RESULTADO Y CONDICIONES", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
            FilaComprobante("Temperatura / Humedad", "${registro.temperaturaC} °C / ${registro.humedadPct} %")
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Resultado Evaluación:", fontWeight = FontWeight.Bold)
                Text(registro.resultadoGlobal, fontWeight = FontWeight.ExtraBold, color = if (registro.resultadoGlobal == "APROBADO") Exito else ErrorColor)
            }
            if (!registro.observaciones.isNullOrBlank()) {
                FilaComprobante("Observaciones", registro.observaciones)
            }
            if (!registro.motivoObservacion.isNullOrBlank()) {
                FilaComprobante("Motivo de observación", registro.motivoObservacion)
            }

            HorizontalDivider()

            Text("MEDICIONES Y RESULTADOS", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
            if (registro.mediciones.isEmpty()) {
                Text("No se registraron mediciones: ${registro.observaciones.orEmpty()}")
            } else {
                registro.mediciones.forEach { medicion ->
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Text("${medicion.tipoPrueba}: ${medicion.nombre}", fontWeight = FontWeight.Bold)
                            val valores = when (medicion.tipoPrueba) {
                                "AISLACION" -> "1 min: ${medicion.valor1} ${medicion.unidad}; 10 min: ${medicion.valor2} ${medicion.unidad}; IP: ${medicion.valor3}"
                                "TTR" -> "Teórica: ${medicion.referencia}; medida: ${medicion.valor1}; error: ${medicion.valor2}%"
                                "DEVANADOS" -> "Fase U: ${medicion.valor1}; V: ${medicion.valor2}; W: ${medicion.valor3} ${medicion.unidad}"
                                "CONTACTOS" -> "Medido: ${medicion.valor1} ${medicion.unidad}; máximo placa: ${medicion.referencia}; variación: ${medicion.valor2}%"
                                "RELE" -> "Ajuste: ${medicion.valor1} A; corriente: ${medicion.valor2} A; tiempo esperado: ${medicion.referencia} ms; medido: ${medicion.valor3} ms; operó: ${medicion.valor4}"
                                else -> listOf(medicion.valor1, medicion.valor2, medicion.valor3, medicion.valor4)
                                    .filter(String::isNotBlank).joinToString(" · ")
                            }
                            Text(valores, style = MaterialTheme.typography.bodySmall)
                            Text("Resultado: ${medicion.resultado}", fontWeight = FontWeight.SemiBold)
                            FilaComprobante("Instrumento", medicion.instrumento)
                        }
                    }
                }
            }

            HorizontalDivider()

            Text("CONSTANCIA DE RECEPCIÓN CLIENTE", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
            FilaComprobante("Nombre Receptor", registro.receptorNombre)
            FilaComprobante("RUT Receptor", registro.receptorRut)
            FilaComprobante("Cargo Receptor", registro.receptorCargo)
            FilaComprobante("Fecha y hora recepción", registro.fechaRecepcion)
            if (!registro.fechaFormalizacion.isNullOrBlank()) {
                FilaComprobante("Formalizado por", registro.usuarioFormalizaNombre.orEmpty())
                FilaComprobante("Fecha de formalización", registro.fechaFormalizacion)
            }

            HorizontalDivider()
            Text("HISTORIAL DE ESTADOS", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
            registro.historialEstados.forEach { evento ->
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        "${evento.estadoAnterior ?: "Nuevo"} → ${evento.estadoNuevo}",
                        fontWeight = FontWeight.SemiBold
                    )
                    val detalleEvento = if (esCliente) {
                        evento.fechaHora
                    } else {
                        "${evento.fechaHora} · ${evento.usuarioNombre}"
                    }
                    Text(detalleEvento, style = MaterialTheme.typography.bodySmall)
                    if (!evento.motivo.isNullOrBlank()) {
                        Text(evento.motivo, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }

            if (
                esIngenieria &&
                estado in setOf(EstadoProtocolo.REGISTRADO_TERRENO, EstadoProtocolo.OBSERVADO)
            ) {
                HorizontalDivider()
                Text("REVISIÓN DE INGENIERÍA", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                OutlinedTextField(
                    value = motivoRevision,
                    onValueChange = { motivoRevision = it },
                    label = { Text("Motivo de observación") },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 2,
                    supportingText = {
                        Text("Obligatorio para observar o anular; explica la razón del cambio.")
                    }
                )
                if (estado == EstadoProtocolo.REGISTRADO_TERRENO) {
                    Button(
                        onClick = { accionRevisionPendiente = "OBSERVADO" },
                        enabled = motivoRevision.isNotBlank(),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("OBSERVAR PROTOCOLO")
                    }
                }
                Button(
                    onClick = { accionRevisionPendiente = "FORMALIZADO" },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("FORMALIZAR PROTOCOLO")
                }
                Button(
                    onClick = { accionRevisionPendiente = "ANULADO" },
                    enabled = motivoRevision.isNotBlank(),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("ANULAR PROTOCOLO")
                }
                if (motivoRevision.isBlank() && estado in setOf(
                        EstadoProtocolo.REGISTRADO_TERRENO,
                        EstadoProtocolo.OBSERVADO
                    )
                ) {
                    Text(
                        "Escribe el motivo antes de observar o anular el protocolo.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            }

            Spacer(Modifier.height(10.dp))

            Button(onClick = onVolver, modifier = Modifier.fillMaxWidth()) {
                Text("VOLVER")
            }
        }
    }

    val accionConfirmada = accionRevisionPendiente
    if (accionConfirmada != null) {
        val tituloDialogo = when (accionConfirmada) {
            "OBSERVADO" -> "Observar protocolo"
            "ANULADO" -> "Anular protocolo"
            else -> "Formalizar protocolo"
        }
        val textoDialogo = when (accionConfirmada) {
            "OBSERVADO" -> "Se registrará el motivo y el protocolo quedará observado. ¿Continuar?"
            "ANULADO" -> "La anulación quedará registrada y no se podrá revertir desde esta pantalla. ¿Continuar?"
            else -> "Se aprobará y formalizará este protocolo. ¿Confirmas la acción?"
        }
        AlertDialog(
            onDismissRequest = { accionRevisionPendiente = null },
            title = { Text(tituloDialogo) },
            text = { Text(textoDialogo) },
            confirmButton = {
                TextButton(
                    onClick = {
                        accionRevisionPendiente = null
                        cambiarEstadoProtocolo(accionConfirmada)
                    }
                ) {
                    Text(if (accionConfirmada == "ANULADO") "Anular" else "Confirmar")
                }
            },
            dismissButton = {
                TextButton(onClick = { accionRevisionPendiente = null }) {
                    Text("Cancelar")
                }
            }
        )
    }
}

@Composable
private fun FilaComprobante(label: String, valor: String) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(valor.ifBlank { "-" }, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
    }
}