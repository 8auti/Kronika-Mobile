package com.example.kronika.ui.auth

import android.app.Activity
import android.util.Patterns
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.coerceIn
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.kronika.core.preferences.rememberReducirAnimaciones
import com.example.kronika.ui.theme.BordeClaro
import com.example.kronika.ui.theme.FondoApp
import com.example.kronika.ui.theme.Naranja
import com.example.kronika.ui.theme.Rojo
import com.example.kronika.ui.theme.Superficie
import com.example.kronika.ui.theme.TextoOscuro
import com.example.kronika.ui.theme.TextoSecundario
import kotlin.random.Random
import kotlinx.coroutines.delay

private const val PREFS_AUTH = "kronika_auth"
private const val CLAVE_ULTIMO_EMAIL = "ultimo_email"

// Colores del grifo (los mismos de ic_splash_grifo) y texto sobre el fondo naranja
// Fondo de la zona superior: el Azul del tema (0xFF2797FF). Va fijo para que el texto blanco siempre se lea.
private val FondoLogin = Color(0xFF2797FF)
private val TextoSobreFondo = Color.White

private val GrifoOrejaTrasera = Color(0xFFF29427)
private val GrifoCuerpo = Color(0xFFFDB72C)
private val GrifoAntifaz = Color(0xFF85442B)
private val GrifoPanza = Color(0xFFFBE9C6)
private val GrifoPupila = Color(0xFF6B2F1E)
private val GrifoBoca = Color(0xFFC8413A)
private val GrifoLengua = Color(0xFFFF6F6F)

/** Trazos del grifo: los mismos pathData de res/drawable/ic_splash_grifo.xml, parseados una sola vez. */
private object TrazosGrifo {
    private fun p(d: String): Path = PathParser().parsePathString(d).toPath()

    val orejaTraseraIzq = p("M165 425 C80 380 40 300 55 245 C60 225 90 225 110 235 L265 310 Z")
    val orejaTraseraDer = p("M1085 425 C1170 380 1210 300 1195 245 C1190 225 1160 225 1140 235 L985 310 Z")
    val orejaIzq = p("M265 310 C170 305 130 250 112 190 C100 130 130 80 175 80 C210 80 250 115 300 155 L408 250 Z")
    val orejaDer = p("M985 310 C1080 305 1120 250 1138 190 C1150 130 1120 80 1075 80 C1040 80 1000 115 950 155 L842 250 Z")
    val cabeza = p("M30 735 C60 600 120 470 200 360 C300 260 400 240 410 250 C480 215 550 205 625 205 C700 205 770 215 845 250 C850 240 950 260 1050 360 C1130 470 1190 600 1222 735 C1230 760 1220 772 1190 772 C1185 900 1100 1000 980 1030 C940 1045 900 1045 860 1045 L390 1045 C350 1045 310 1040 270 1030 C150 1000 65 900 70 772 C40 772 25 760 30 735 Z")
    val antifazIzq = p("M120,620 a265,237 0 1,0 530,0 a265,237 0 1,0 -530,0 Z")
    val antifazDer = p("M600,620 a265,237 0 1,0 530,0 a265,237 0 1,0 -530,0 Z")
    val antifazPuente = p("M520 430 Q625 495 730 430 L730 720 L520 720 Z")
    val panza = p("M400 845 C360 890 350 940 365 965 C380 985 405 983 425 983 C400 1020 390 1060 400 1085 C420 1120 480 1130 525 1100 C545 1140 590 1175 625 1175 C660 1175 705 1140 725 1100 C770 1130 830 1120 850 1085 C860 1060 850 1020 825 983 C845 983 870 985 885 965 C900 940 890 890 850 845 L625 700 Z")
    val ojoIzq = p("M195,634 a175,175 0 1,0 350,0 a175,175 0 1,0 -350,0 Z")
    val ojoDer = p("M705,634 a175,175 0 1,0 350,0 a175,175 0 1,0 -350,0 Z")
    val pupilaIzq = p("M265,640 a125,125 0 1,0 250,0 a125,125 0 1,0 -250,0 Z")
    val pupilaDer = p("M737,640 a125,125 0 1,0 250,0 a125,125 0 1,0 -250,0 Z")
    val brilloIzq = p("M274,590 a48,48 0 1,0 96,0 a48,48 0 1,0 -96,0 Z")
    val brilloDer = p("M740,590 a48,48 0 1,0 96,0 a48,48 0 1,0 -96,0 Z")
    val pico = p("M515 760 C540 710 590 672 625 672 C660 672 710 710 738 760 C725 850 680 930 625 930 C570 930 528 850 515 760 Z")
    val boca = p("M537 775 L625 805 L716 775 C704 850 670 895 625 895 C580 895 548 850 537 775 Z")
    val lengua = p("M568 848 C582 818 668 818 684 848 C670 882 650 895 625 895 C600 895 582 882 568 848 Z")
}

/**
 * Inicio de sesión: arriba el fondo naranja con el grifo asomándose por detrás de la hoja blanca
 * (parpadea, mueve las orejas y mira a su aire); abajo, la hoja con el formulario.
 */
@Composable
fun LoginScreen(
    onLoginExitoso: () -> Unit,
    onIrARegistro: () -> Unit,
    onOlvideContrasena: () -> Unit,
    vm: AuthViewModel = viewModel()
) {
    val contexto = LocalContext.current
    val foco = LocalFocusManager.current
    val reducir = rememberReducirAnimaciones()
    val estado by vm.estado.collectAsStateWithLifecycle()

    var email by rememberSaveable {
        mutableStateOf(
            contexto.getSharedPreferences(PREFS_AUTH, 0).getString(CLAVE_ULTIMO_EMAIL, "").orEmpty()
        )
    }
    var password by rememberSaveable { mutableStateOf("") }
    var verPassword by rememberSaveable { mutableStateOf(false) }
    // Los errores de cada campo aparecen recién después del primer intento de entrar
    var intento by rememberSaveable { mutableStateOf(false) }

    val emailValido = Patterns.EMAIL_ADDRESS.matcher(email.trim()).matches()
    val errorEmail = if (intento && !emailValido) {
        if (email.isBlank()) "Ingresá tu email" else "El email no es válido"
    } else null
    val errorPassword = if (intento && password.isBlank()) "Ingresá tu contraseña" else null

    fun enviar() {
        intento = true
        if (!emailValido || password.isBlank()) return
        foco.clearFocus()
        vm.login(email, password) {
            contexto.getSharedPreferences(PREFS_AUTH, 0).edit()
                .putString(CLAVE_ULTIMO_EMAIL, email.trim()).apply()
            onLoginExitoso()
        }
    }

    // La cascada de entrada se hace una sola vez (no se repite al rotar la pantalla)
    var yaAnimo by rememberSaveable { mutableStateOf(false) }
    val animar = !reducir && !yaAnimo
    LaunchedEffect(Unit) {
        delay(1500)
        yaAnimo = true
    }

    val version = remember {
        runCatching { contexto.packageManager.getPackageInfo(contexto.packageName, 0).versionName }.getOrNull()
    }
    // Fondo oscuro arriba: íconos claros en la barra de estado (se restauran al salir)
    val vista = LocalView.current
    DisposableEffect(Unit) {
        val ventana = (vista.context as? Activity)?.window
        val control = ventana?.let { WindowCompat.getInsetsController(it, vista) }
        val anterior = control?.isAppearanceLightStatusBars
        control?.isAppearanceLightStatusBars = false
        onDispose { if (control != null && anterior != null) control.isAppearanceLightStatusBars = anterior }
    }
    val tecladoAbierto = WindowInsets.ime.getBottom(LocalDensity.current) > 0


    Box(
        Modifier
            .fillMaxSize()
            .background(FondoLogin)
    ) {
        Column(Modifier.fillMaxSize().imePadding()) {

            // ── Zona superior: título y búho asomándose
            BoxWithConstraints(
                Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .statusBarsPadding()
            ) {
                val altoTitulo = if (tecladoAbierto) 0.dp else 104.dp
                // El búho se ve hasta ~76 % de su alto; el resto queda detrás de la hoja
                val tam = ((maxHeight - altoTitulo) / 0.76f).coerceIn(110.dp, minOf(300.dp, maxWidth * 0.8f))

                if (!tecladoAbierto) {
                    Column(
                        Modifier.align(Alignment.TopCenter).padding(top = 20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Entrada(0, animar) {
                            Text("Kronika", fontSize = 40.sp, fontWeight = FontWeight.Bold, color = TextoSobreFondo)
                        }
                        Entrada(1, animar) {
                            Text(
                                "Tu aventura por la historia",
                                fontSize = 16.sp,
                                color = TextoSobreFondo.copy(alpha = 0.8f)
                            )
                        }
                    }
                }

                GrifoAsomado(
                    tam = tam,
                    animar = !reducir,
                    entrada = animar,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .offset(y = tam * 0.24f)
                )
            }

            // ── Hoja blanca con el formulario (tapa la parte de abajo del búho)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp))
                    .background(Superficie)
                    .navigationBarsPadding()
                    .verticalScroll(rememberScrollState())
                    .padding(start = 24.dp, end = 24.dp, top = 28.dp, bottom = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Entrada(2, animar, Modifier.fillMaxWidth()) {
                    Text(
                        "Iniciá sesión",
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextoOscuro,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                Spacer(Modifier.height(16.dp))

                Entrada(3, animar, Modifier.fillMaxWidth()) {
                    CampoLogin(
                        valor = email,
                        onCambio = { email = it },
                        etiqueta = "Email",
                        icono = Icons.Default.Email,
                        error = errorEmail,
                        habilitado = !estado.cargando,
                        teclado = KeyboardType.Email,
                        accion = ImeAction.Next,
                        onAccion = { foco.moveFocus(FocusDirection.Down) },
                    )
                }
                Spacer(Modifier.height(12.dp))
                Entrada(4, animar, Modifier.fillMaxWidth()) {
                    CampoLogin(
                        valor = password,
                        onCambio = { password = it },
                        etiqueta = "Contraseña",
                        icono = Icons.Default.Lock,
                        error = errorPassword,
                        habilitado = !estado.cargando,
                        teclado = KeyboardType.Password,
                        accion = ImeAction.Done,
                        onAccion = { enviar() },
                        esPassword = true,
                        visible = verPassword,
                        onAlternarVisible = { verPassword = !verPassword }
                    )
                }

                Entrada(5, animar, Modifier.fillMaxWidth()) {
                    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) {
                            TextButton(onClick = onOlvideContrasena, enabled = !estado.cargando) {
                                Text(
                                    "¿Olvidaste tu contraseña?",
                                    color = Naranja,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp
                                )
                            }
                        }

                        // Error que viene del servidor (credenciales, sin conexión…)
                        AnimatedVisibility(
                            visible = estado.error != null,
                            enter = fadeIn(tween(200)) + expandVertically(tween(250)),
                            exit = fadeOut(tween(150)) + shrinkVertically(tween(200))
                        ) {
                            CajaError(estado.error.orEmpty())
                        }

                        Spacer(Modifier.height(12.dp))
                        BotonAuth(texto = "Iniciar sesión", cargando = estado.cargando) { enviar() }

                        Spacer(Modifier.height(8.dp))
                        TextButton(onClick = onIrARegistro, enabled = !estado.cargando) {
                            Text(
                                buildAnnotatedString {
                                    withStyle(SpanStyle(color = TextoSecundario)) { append("¿No tenés cuenta? ") }
                                    withStyle(SpanStyle(color = Naranja, fontWeight = FontWeight.Bold)) { append("Registrate") }
                                },
                                fontSize = 15.sp
                            )
                        }
                    }
                }

                if (version != null) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "Versión $version",
                        color = TextoSecundario.copy(alpha = 0.7f),
                        fontSize = 12.sp
                    )
                }
            }
        }
    }
}

/** Aparece con un fundido y un leve deslizamiento hacia arriba, escalonado por [indice]. */
@Composable
private fun Entrada(
    indice: Int,
    animar: Boolean,
    modifier: Modifier = Modifier,
    contenido: @Composable () -> Unit
) {
    val progreso = remember { Animatable(if (animar) 0f else 1f) }
    LaunchedEffect(Unit) {
        if (animar) {
            delay(80L + indice * 70L)
            progreso.animateTo(1f, tween(380, easing = FastOutSlowInEasing))
        }
    }
    Box(
        modifier = modifier.graphicsLayer {
            alpha = progreso.value
            translationY = (1f - progreso.value) * 24.dp.toPx()
        },
        contentAlignment = Alignment.Center
    ) { contenido() }
}

// ─────────────────────────────────────────────────────────────────────────────
//  Grifo asomado
// ─────────────────────────────────────────────────────────────────────────────

/**
 * Grifo de Kronika dibujado con Canvas a partir de los mismos trazos de ic_splash_grifo. Sube desde atrás de la hoja,
 * flota, parpadea, mueve las orejas y mira a su aire.
 */
@Composable
private fun GrifoAsomado(
    tam: androidx.compose.ui.unit.Dp,
    animar: Boolean,
    entrada: Boolean,
    modifier: Modifier = Modifier
) {
    // Subida inicial con rebote
    val subida = remember { Animatable(if (entrada) 0f else 1f) }
    LaunchedEffect(Unit) {
        if (entrada) {
            delay(250)
            subida.animateTo(1f, spring(Spring.DampingRatioLowBouncy, Spring.StiffnessLow))
        }
    }

    // Flote suave
    val transicion = rememberInfiniteTransition(label = "buho")
    val flote by transicion.animateFloat(
        initialValue = 0f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(2600, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "flote"
    )

    // Parpadeo y orejas
    val parpadeo = remember { Animatable(0f) }
    val orejaIzq = remember { Animatable(0f) }
    val orejaDer = remember { Animatable(0f) }
    LaunchedEffect(animar) {
        if (!animar) return@LaunchedEffect
        while (true) {
            delay(Random.nextLong(2600, 5200))
            parpadeo.animateTo(1f, tween(70))
            parpadeo.animateTo(0f, tween(110))
            if (Random.nextInt(4) == 0) {
                delay(120)
                parpadeo.animateTo(1f, tween(70))
                parpadeo.animateTo(0f, tween(110))
            }
        }
    }
    LaunchedEffect(animar) {
        if (!animar) return@LaunchedEffect
        while (true) {
            delay(Random.nextLong(4000, 8000))
            val lado = if (Random.nextBoolean()) orejaIzq else orejaDer
            lado.animateTo(1f, tween(90))
            lado.animateTo(0f, spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessMedium))
        }
    }

    // Mira para cualquier lado de vez en cuando
    var vagaX by remember { mutableStateOf(0f) }
    var vagaY by remember { mutableStateOf(0f) }
    LaunchedEffect(animar) {
        if (!animar) return@LaunchedEffect
        while (true) {
            delay(Random.nextLong(1400, 3200))
            vagaX = (Random.nextFloat() * 2f - 1f) * 0.8f
            vagaY = (Random.nextFloat() * 2f - 1f) * 0.45f
        }
    }
    val espec = if (animar) tween<Float>(260, easing = FastOutSlowInEasing) else snap()
    val pupilaX by animateFloatAsState(vagaX, espec, label = "pupilaX")
    val pupilaY by animateFloatAsState(vagaY, espec, label = "pupilaY")

    Canvas(
        modifier = modifier
            .size(tam)
            .semantics { contentDescription = "El grifo de Kronika, asomándose" }
            .graphicsLayer {
                val bob = if (animar) (flote - 0.5f) * 8.dp.toPx() else 0f
                translationY = (1f - subida.value) * size.height * 0.5f + bob
            }
    ) {
        val k = size.minDimension / 1250f
        scale(k, k, pivot = Offset.Zero) {
            dibujarGrifo(
                parpadeo = parpadeo.value,
                pupilaX = pupilaX.coerceIn(-1f, 1f),
                pupilaY = pupilaY.coerceIn(-1f, 1f),
                orejaIzq = orejaIzq.value * 10f,
                orejaDer = orejaDer.value * 10f
            )
        }
    }
}

/** Dibuja el grifo en el espacio de 1250 × 1250 unidades de ic_splash_grifo (sin el centrado del splash). */
private fun DrawScope.dibujarGrifo(
    parpadeo: Float,
    pupilaX: Float,
    pupilaY: Float,
    orejaIzq: Float,
    orejaDer: Float
) {
    // Orejas: cada una gira un poco desde su base cuando "se mueve"
    rotate(-orejaIzq, pivot = Offset(265f, 310f)) {
        drawPath(TrazosGrifo.orejaTraseraIzq, GrifoOrejaTrasera)
        drawPath(TrazosGrifo.orejaIzq, GrifoCuerpo)
    }
    rotate(orejaDer, pivot = Offset(985f, 310f)) {
        drawPath(TrazosGrifo.orejaTraseraDer, GrifoOrejaTrasera)
        drawPath(TrazosGrifo.orejaDer, GrifoCuerpo)
    }

    drawPath(TrazosGrifo.cabeza, GrifoCuerpo)
    drawPath(TrazosGrifo.antifazIzq, GrifoAntifaz)
    drawPath(TrazosGrifo.antifazDer, GrifoAntifaz)
    drawPath(TrazosGrifo.antifazPuente, GrifoAntifaz)
    drawPath(TrazosGrifo.panza, GrifoPanza)

    // Ojos: el grupo se achata en vertical al parpadear (igual que en el splash animado)
    scale(scaleX = 1f, scaleY = 1f - 0.92f * parpadeo, pivot = Offset(625f, 634f)) {
        drawPath(TrazosGrifo.ojoIzq, Color.White)
        drawPath(TrazosGrifo.ojoDer, Color.White)
        // Las pupilas (y su brillo) se desplazan para mirar hacia los campos
        translate(left = pupilaX * 40f, top = pupilaY * 40f) {
            drawPath(TrazosGrifo.pupilaIzq, GrifoPupila)
            drawPath(TrazosGrifo.pupilaDer, GrifoPupila)
            drawPath(TrazosGrifo.brilloIzq, Color.White)
            drawPath(TrazosGrifo.brilloDer, Color.White)
        }
    }

    drawPath(TrazosGrifo.pico, GrifoCuerpo)
    drawPath(TrazosGrifo.boca, GrifoBoca)
    drawPath(TrazosGrifo.lengua, GrifoLengua)
}

// ─────────────────────────────────────────────────────────────────────────────
//  Campos
// ─────────────────────────────────────────────────────────────────────────────

@Composable
private fun CampoLogin(
    valor: String,
    onCambio: (String) -> Unit,
    etiqueta: String,
    icono: ImageVector,
    error: String?,
    habilitado: Boolean,
    teclado: KeyboardType,
    accion: ImeAction,
    onAccion: () -> Unit,
    esPassword: Boolean = false,
    visible: Boolean = false,
    onAlternarVisible: () -> Unit = {}
) {
    OutlinedTextField(
        value = valor,
        onValueChange = onCambio,
        label = { Text(etiqueta) },
        leadingIcon = { Icon(icono, contentDescription = null, modifier = Modifier.size(20.dp)) },
        trailingIcon = if (esPassword) {
            {
                TextButton(onClick = onAlternarVisible, enabled = habilitado) {
                    Text(
                        if (visible) "Ocultar" else "Mostrar",
                        color = Naranja,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                }
            }
        } else null,
        isError = error != null,
        supportingText = error?.let { { Text(it) } },
        singleLine = true,
        enabled = habilitado,
        shape = RoundedCornerShape(16.dp),
        keyboardOptions = KeyboardOptions(keyboardType = teclado, imeAction = accion),
        keyboardActions = KeyboardActions(onNext = { onAccion() }, onDone = { onAccion() }),
        visualTransformation = if (esPassword && !visible) PasswordVisualTransformation() else VisualTransformation.None,
        colors = OutlinedTextFieldDefaults.colors(
            focusedTextColor = TextoOscuro,
            unfocusedTextColor = TextoOscuro,
            disabledTextColor = TextoSecundario,
            focusedContainerColor = FondoApp,
            unfocusedContainerColor = FondoApp,
            disabledContainerColor = FondoApp,
            errorContainerColor = FondoApp,
            focusedBorderColor = Naranja,
            unfocusedBorderColor = BordeClaro,
            errorBorderColor = Rojo,
            focusedLabelColor = Naranja,
            unfocusedLabelColor = TextoSecundario,
            errorLabelColor = Rojo,
            cursorColor = Naranja,
            errorCursorColor = Rojo,
            focusedLeadingIconColor = Naranja,
            unfocusedLeadingIconColor = TextoSecundario,
            errorLeadingIconColor = Rojo,
            errorSupportingTextColor = Rojo
        ),
        modifier = Modifier.fillMaxWidth()
    )
}

/** Mensaje de error general (credenciales incorrectas, sin conexión…) con ícono, sobre fondo suave. */
@Composable
private fun CajaError(mensaje: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(Rojo.copy(alpha = 0.12f))
            .border(BorderStroke(1.dp, Rojo.copy(alpha = 0.35f)), RoundedCornerShape(12.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(Icons.Default.Warning, contentDescription = null, tint = Rojo, modifier = Modifier.size(20.dp))
        Text(mensaje, color = Rojo, fontSize = 14.sp, textAlign = TextAlign.Start, modifier = Modifier.weight(1f))
    }
}