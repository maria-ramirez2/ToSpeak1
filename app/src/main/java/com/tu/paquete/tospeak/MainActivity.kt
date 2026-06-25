package com.tu.paquete.tospeak

import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.speech.tts.Voice
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import java.util.Locale

// Paleta de colores basada en el requerimiento: Azul Rey
private val RoyalBlue = Color(0xFF4169E1)
private val LightBlueBackground = Color(0xFFF4F6FC)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val customColorScheme = lightColorScheme(
                primary = RoyalBlue,
                onPrimary = Color.White,
                primaryContainer = LightBlueBackground,
                outline = RoyalBlue
            )

            MaterialTheme(colorScheme = customColorScheme) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = LightBlueBackground
                ) {
                    TextToSpeechScreen()
                }
            }
        }
    }
}

@Stable
class TextToSpeechEngine(
    private val tts: TextToSpeech,
    val availableVoices: List<Voice>
) {
    fun speak(text: String, voice: Voice?) {
        voice?.let { tts.voice = it }
        tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, null)
    }
}

@Composable
fun rememberTextToSpeech(): TextToSpeechEngine? {
    val context = LocalContext.current
    var engineState by remember { mutableStateOf<TextToSpeechEngine?>(null) }

    val tts = remember {
        lateinit var ttsInstance: TextToSpeech
        ttsInstance = TextToSpeech(context) { status ->
            if (status == TextToSpeech.SUCCESS) {
                ttsInstance.setLanguage(Locale.getDefault())

                // CORRECCIÓN A: Se eliminó el filtro de red para listar TODOS los idiomas (locales y remotos)
                val voicesList = ttsInstance.voices?.toList()
                    ?.sortedBy { it.locale.getDisplayName(Locale.getDefault()) }
                    ?: emptyList()

                engineState = TextToSpeechEngine(ttsInstance, voicesList)
            }
        }
        ttsInstance
    }

    DisposableEffect(Unit) {
        onDispose {
            tts.stop()
            tts.shutdown()
        }
    }

    return engineState
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TextToSpeechScreen() {
    var textToSpeak by remember {
        mutableStateOf("Hola, escriba el texto a reproducir.")
    }

    val ttsEngine = rememberTextToSpeech()
    var selectedVoice by remember { mutableStateOf<Voice?>(null) }
    var isDropdownExpanded by remember { mutableStateOf(false) }

    LaunchedEffect(ttsEngine) {
        if (ttsEngine != null && selectedVoice == null && ttsEngine.availableVoices.isNotEmpty()) {
            val defaultLocale = Locale.getDefault().language
            selectedVoice = ttsEngine.availableVoices.firstOrNull { it.locale.language == defaultLocale }
                ?: ttsEngine.availableVoices.firstOrNull()
        }
    }

    // Centrado de la interfaz en pantalla
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth(0.85f)
                .wrapContentHeight(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {

            // 1. SELECTOR DE VOCES (Catálogo Completo)
            if (ttsEngine != null) {
                ExposedDropdownMenuBox(
                    expanded = isDropdownExpanded,
                    onExpandedChange = { isDropdownExpanded = !isDropdownExpanded },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedTextField(
                        value = selectedVoice?.let { voice ->
                            voice.locale.getDisplayName(Locale.getDefault())
                                .replaceFirstChar { if (it.isLowerCase()) it.titlecase(Locale.getDefault()) else it.toString() }
                        } ?: "Seleccione una voz",
                        onValueChange = {},
                        readOnly = true,
                        label = {
                            Text(
                                text = "Voz del Motor",
                                fontWeight = FontWeight.Bold, // Etiqueta en Negrita
                                color = RoyalBlue
                            )
                        },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = isDropdownExpanded) },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = RoyalBlue,
                            unfocusedBorderColor = RoyalBlue.copy(alpha = 0.6f)
                        ),
                        modifier = Modifier
                            .menuAnchor(type = ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                            .fillMaxWidth()
                    )

                    ExposedDropdownMenu(
                        expanded = isDropdownExpanded,
                        onDismissRequest = { isDropdownExpanded = false }
                    ) {
                        // CORRECCIÓN B: Se eliminó la restricción '.take(25)' para desplegar la totalidad de las voces
                        ttsEngine.availableVoices.forEach { voice ->
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = voice.locale.getDisplayName(Locale.getDefault())
                                            .replaceFirstChar { if (it.isLowerCase()) it.titlecase(Locale.getDefault()) else it.toString() }
                                    )
                                },
                                onClick = {
                                    selectedVoice = voice
                                    isDropdownExpanded = false
                                }
                            )
                        }
                    }
                }
            }

            // 2. CAJA DE TEXTO MULTILÍNEA (Ajustado a la mitad de la proporción visual)
            OutlinedTextField(
                value = textToSpeak,
                onValueChange = { textToSpeak = it },
                label = {
                    Text(
                        text = "Texto a reproducir",
                        fontWeight = FontWeight.Bold, // Etiqueta en Negrita
                        color = RoyalBlue
                    )
                },
                textStyle = TextStyle(fontWeight = FontWeight.Normal),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = RoyalBlue,
                    unfocusedBorderColor = RoyalBlue.copy(alpha = 0.6f),
                    focusedContainerColor = Color.White,
                    unfocusedContainerColor = Color.White
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(0.4f),
                singleLine = false
            )

            // 3. BOTÓN DE EJECUCIÓN (Azul Rey)
            Button(
                onClick = { ttsEngine?.speak(textToSpeak, selectedVoice) },
                colors = ButtonDefaults.buttonColors(
                    containerColor = RoyalBlue,
                    contentColor = Color.White,
                    disabledContainerColor = RoyalBlue.copy(alpha = 0.4f)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp),
                enabled = ttsEngine != null && textToSpeak.isNotBlank()
            ) {
                Text(
                    text = if (ttsEngine != null) "Ejecutar Audio" else "Inicializando voces...",
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}