package com.zuekotv.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.zuekotv.app.ui.components.GlassButton
import com.zuekotv.app.ui.components.GlassFilterChip
import com.zuekotv.app.ui.components.GlassPanel
import com.zuekotv.app.ui.theme.ZuekoAmber
import com.zuekotv.app.ui.theme.ZuekoCyan
import com.zuekotv.app.ui.theme.ZuekoTextSecondary
import kotlinx.coroutines.delay

private enum class ProfilePinDialogMode { ENTER_KIDS, EXIT_KIDS, SET_PIN }

private data class PinDialogTexts(val title: String, val hint: String, val confirmLabel: String, val allowBlank: Boolean)

/**
 * v1.3.0 "Perfiles Rápidos Ultraligeros": Principal / Niños switch with an optional numeric exit PIN.
 * Pure UI: state lives in Room (`user_profile_state`) via the ViewModel; no extra screens or images.
 */
@Composable
fun QuickProfileSwitcher(
    isKids: Boolean,
    hasPin: Boolean,
    onEnterKids: (newPin: String) -> Unit,
    onExitKids: (pin: String) -> Boolean,
    onSetPin: (pin: String) -> Unit,
    modifier: Modifier = Modifier
) {
    var dialogMode by remember { mutableStateOf<ProfilePinDialogMode?>(null) }

    GlassPanel(modifier = modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp), extraOpacityBoost = 0.4f) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (isKids) "🧸 Perfil Niños activo" else "👤 Perfil Principal",
                    color = Color.White,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 14.sp
                )
                Text(
                    text = if (isKids) {
                        "Sin terror/adultos • listas, complementos y Ajustes bloqueados"
                    } else {
                        "Niños filtra contenido adulto/terror y bloquea borrar listas y Ajustes"
                    },
                    color = ZuekoTextSecondary,
                    fontSize = 11.sp,
                    maxLines = 2
                )
            }
            GlassFilterChip(
                label = "👤 Principal",
                selected = !isKids,
                onClick = {
                    if (isKids) {
                        if (hasPin) dialogMode = ProfilePinDialogMode.EXIT_KIDS else onExitKids("")
                    }
                }
            )
            GlassFilterChip(
                label = "🧸 Niños",
                selected = isKids,
                onClick = { if (!isKids) dialogMode = ProfilePinDialogMode.ENTER_KIDS }
            )
            if (!isKids) {
                GlassButton(
                    text = if (hasPin) "🔐 Cambiar PIN" else "🔐 PIN de salida",
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    onClick = { dialogMode = ProfilePinDialogMode.SET_PIN }
                )
            }
        }
    }

    dialogMode?.let { mode ->
        ProfilePinDialog(
            mode = mode,
            hasPin = hasPin,
            onConfirm = { pin ->
                when (mode) {
                    ProfilePinDialogMode.ENTER_KIDS -> {
                        onEnterKids(pin)
                        dialogMode = null
                    }
                    ProfilePinDialogMode.EXIT_KIDS -> if (onExitKids(pin)) dialogMode = null
                    ProfilePinDialogMode.SET_PIN -> {
                        onSetPin(pin)
                        dialogMode = null
                    }
                }
            },
            onDismiss = { dialogMode = null }
        )
    }
}

@Composable
private fun ProfilePinDialog(
    mode: ProfilePinDialogMode,
    hasPin: Boolean,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var pin by remember { mutableStateOf("") }
    val fieldFocus = remember { FocusRequester() }
    val pinValid = pin.length in 4..6 && pin.all { it.isDigit() }
    val texts = when (mode) {
        ProfilePinDialogMode.ENTER_KIDS -> if (hasPin) {
            PinDialogTexts("🧸 Activar perfil Niños", "Se usará tu PIN de salida actual.", "Activar Niños", true)
        } else {
            PinDialogTexts("🧸 Activar perfil Niños", "PIN opcional (4–6 dígitos) para poder salir. Déjalo vacío para no usar PIN.", "Activar Niños", true)
        }
        ProfilePinDialogMode.EXIT_KIDS -> PinDialogTexts("👤 Volver a Principal", "Escribe el PIN de salida.", "Salir de Niños", false)
        ProfilePinDialogMode.SET_PIN -> PinDialogTexts("🔐 PIN de salida de Niños", "4–6 dígitos. Vacío = quitar PIN.", "Guardar PIN", true)
    }
    val title = texts.title
    val hint = texts.hint
    val confirmLabel = texts.confirmLabel
    val canConfirm = pinValid || (texts.allowBlank && pin.isEmpty())
    val showField = !(mode == ProfilePinDialogMode.ENTER_KIDS && hasPin)

    LaunchedEffect(showField) {
        if (showField) {
            delay(120L)
            runCatching { fieldFocus.requestFocus() }
        }
    }

    Dialog(onDismissRequest = onDismiss) {
        GlassPanel(modifier = Modifier.widthIn(max = 420.dp), shape = RoundedCornerShape(20.dp), extraOpacityBoost = 0.6f) {
            Column(modifier = Modifier.padding(18.dp)) {
                Text(text = title, color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)
                Spacer(Modifier.height(6.dp))
                Text(text = hint, color = ZuekoTextSecondary, fontSize = 12.sp)
                if (showField) {
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = pin,
                        onValueChange = { v -> pin = v.filter { it.isDigit() }.take(6) },
                        singleLine = true,
                        label = { Text("PIN") },
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            focusedBorderColor = ZuekoCyan,
                            focusedLabelColor = ZuekoCyan
                        ),
                        modifier = Modifier.fillMaxWidth().focusRequester(fieldFocus)
                    )
                    if (pin.isNotEmpty() && !pinValid) {
                        Text(text = "Usa de 4 a 6 dígitos", color = ZuekoAmber, fontSize = 11.sp)
                    }
                }
                Spacer(Modifier.height(14.dp))
                Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) {
                    GlassButton(text = "Cancelar", onClick = onDismiss)
                    Spacer(Modifier.width(8.dp))
                    GlassButton(
                        text = confirmLabel,
                        accent = true,
                        enabled = canConfirm,
                        onClick = { onConfirm(pin) }
                    )
                }
            }
        }
    }
}
