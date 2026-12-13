package com.example.proyectocarabinero.ui

import android.util.Patterns

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*

import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.*
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

import com.example.proyectocarabinero.R
import com.example.proyectocarabinero.viewmodel.MainViewModel

// ==========================
// VALIDACIONES
// ==========================

fun validateName(s: String): String? = when {

    s.isBlank() -> "Ingresa tu nombre"

    s.trim().length < 3 -> "Mínimo 3 caracteres"

    else -> null
}

fun validateEmail(s: String): String? = when {

    s.isBlank() -> "Ingresa tu correo"

    !Patterns.EMAIL_ADDRESS.matcher(s.trim()).matches() ->
        "Correo inválido"

    else -> null
}

fun validatePassword(s: String): String? = when {

    s.length < 12 ->
        "Mínimo 12 caracteres"

    s.toByteArray(Charsets.UTF_8).size > 72 ->
        "La contraseña es demasiado larga"

    else -> null
}

// ==========================
// CAMPO PERSONALIZADO
// ==========================

@Composable
fun AppTextField(
    value: String,
    onChange: (String) -> Unit,
    label: String,
    icon: ImageVector,
    error: String?,
    password: Boolean = false,
    keyboardType: KeyboardType = KeyboardType.Text,
    imeAction: ImeAction = ImeAction.Next
) {

    var visible by remember {
        mutableStateOf(false)
    }

    OutlinedTextField(

        value = value,

        onValueChange = onChange,

        label = {
            Text(label)
        },

        leadingIcon = {
            Icon(icon, null)
        },

        trailingIcon = if (password) {

            {
                IconButton(
                    onClick = { visible = !visible }
                ) {

                    Icon(
                        if (visible)
                            Icons.Default.VisibilityOff
                        else
                            Icons.Default.Visibility,

                        contentDescription =
                            "Mostrar u ocultar contraseña"
                    )
                }
            }

        } else null,

        visualTransformation =
            if (password && !visible)
                PasswordVisualTransformation()
            else
                VisualTransformation.None,

        keyboardOptions = KeyboardOptions(
            keyboardType = keyboardType,
            imeAction = imeAction
        ),

        isError = error != null,

        supportingText = {
            Text(error ?: " ")
        },

        singleLine = true,

        modifier = Modifier.fillMaxWidth()
    )
}

// ==========================
// ESCUDO Y ENCABEZADO
// ==========================

@Composable
private fun AuthHeader(
    title: String,
    subtitle: String
) {

    var visible by remember {
        mutableStateOf(false)
    }

    LaunchedEffect(Unit) {
        visible = true
    }

    AnimatedVisibility(

        visible = visible,

        enter = fadeIn() +
                slideInVertically { -it / 2 }

    ) {

        Column(
            horizontalAlignment =
                Alignment.CenterHorizontally
        ) {

            Image(
                painter = painterResource(R.drawable.escudo),
                contentDescription = "Escudo",
                modifier = Modifier.height(120.dp)
            )

            Spacer(Modifier.height(16.dp))

            Text(
                title,
                style = MaterialTheme.typography.headlineMedium
            )

            Text(
                subtitle,

                style = MaterialTheme.typography.bodyMedium,

                textAlign = TextAlign.Center,

                color =
                    MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

// ==========================
// CONTROL DE AUTENTICACIÓN
// ==========================

@Composable
fun SesionScreen(vm: MainViewModel) {

    if (vm.user != null && vm.requiereCambioPassword) {

        CambioPasswordScreen(vm)

    } else {

        LoginScreen(vm)
    }
}

// ==========================
// LOGIN REMOTO
// ==========================

@Composable
fun LoginScreen(vm: MainViewModel) {

    var email by remember {
        mutableStateOf("")
    }

    var pass by remember {
        mutableStateOf("")
    }

    var submitted by remember {
        mutableStateOf(false)
    }

    val emailErr = validateEmail(email)

    val passErr = if (pass.isBlank()) {
        "Ingresa tu contraseña"
    } else {
        null
    }

    Column(

        modifier = Modifier
            .fillMaxSize()
            .safeDrawingPadding()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),

        horizontalAlignment =
            Alignment.CenterHorizontally,

        verticalArrangement =
            Arrangement.Center

    ) {

        AuthHeader(
            "Proyecto carabinero",
            "Estudio, repaso y autoevaluación"
        )

        Spacer(Modifier.height(24.dp))

        AppTextField(

            value = email,

            onChange = {
                email = it
                vm.limpiarErrorAuth()
            },

            label = "Correo institucional",

            icon = Icons.Default.Email,

            error = if (submitted) emailErr else null,

            keyboardType = KeyboardType.Email
        )

        AppTextField(

            value = pass,

            onChange = {
                pass = it
                vm.limpiarErrorAuth()
            },

            label = "Contraseña",

            icon = Icons.Default.Lock,

            error = if (submitted) passErr else null,

            password = true,

            keyboardType = KeyboardType.Password,

            imeAction = ImeAction.Done
        )

        vm.errorAuth?.let {

            Text(
                it,
                color = MaterialTheme.colorScheme.error
            )
        }

        Spacer(Modifier.height(12.dp))

        Button(

            onClick = {

                submitted = true

                if (emailErr == null && passErr == null) {

                    vm.iniciarSesion(
                        email,
                        pass
                    )

                    pass = ""
                }
            },

            enabled = !vm.cargandoAuth,

            modifier = Modifier.fillMaxWidth()

        ) {

            if (vm.cargandoAuth) {

                CircularProgressIndicator(

                    modifier = Modifier.size(20.dp),

                    strokeWidth = 2.dp,

                    color = MaterialTheme.colorScheme.onPrimary
                )

                Spacer(Modifier.width(12.dp))

                Text("Conectando...")

            } else {

                Text("Iniciar sesión")
            }
        }

        Spacer(Modifier.height(12.dp))

        Text(

            "Utiliza las credenciales entregadas por la institución.",

            style = MaterialTheme.typography.bodySmall,

            textAlign = TextAlign.Center
        )

        if (vm.cargandoAuth) {

            Spacer(Modifier.height(8.dp))

            Text(
                "La primera conexión puede tardar un poco más.",
                style = MaterialTheme.typography.bodySmall,
                textAlign = TextAlign.Center
            )
        }
    }
}

// ==========================
// CONTRASEÑA INICIAL
// ==========================

@Composable
fun CambioPasswordScreen(vm: MainViewModel) {

    var actual by remember {
        mutableStateOf("")
    }

    var nueva by remember {
        mutableStateOf("")
    }

    var confirmar by remember {
        mutableStateOf("")
    }

    var submitted by remember {
        mutableStateOf(false)
    }

    val actualErr = if (actual.isBlank()) {
        "Ingresa tu contraseña actual"
    } else null

    val nuevaErr = when {

        nueva == actual ->
            "La contraseña debe ser diferente"

        else ->
            validatePassword(nueva)
    }

    val confirmarErr = if (confirmar != nueva) {
        "Las contraseñas no coinciden"
    } else null

    Column(

        modifier = Modifier
            .fillMaxSize()
            .safeDrawingPadding()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),

        horizontalAlignment =
            Alignment.CenterHorizontally,

        verticalArrangement =
            Arrangement.Center

    ) {

        AuthHeader(

            "Cambiar contraseña",

            "Por seguridad, debes cambiar tu contraseña inicial."
        )

        Spacer(Modifier.height(20.dp))

        Text(
            vm.user?.email ?: "",
            style = MaterialTheme.typography.titleMedium
        )

        Spacer(Modifier.height(16.dp))

        AppTextField(

            actual,
            {
                actual = it
                vm.limpiarErrorAuth()
            },
            "Contraseña actual",
            Icons.Default.Lock,
            if (submitted) actualErr else null,
            password = true,
            keyboardType = KeyboardType.Password
        )

        AppTextField(

            nueva,
            {
                nueva = it
                vm.limpiarErrorAuth()
            },
            "Nueva contraseña",
            Icons.Default.Lock,
            if (submitted) nuevaErr else null,
            password = true,
            keyboardType = KeyboardType.Password
        )

        AppTextField(

            confirmar,
            { confirmar = it },
            "Confirmar contraseña",
            Icons.Default.Lock,
            if (submitted) confirmarErr else null,
            password = true,
            keyboardType = KeyboardType.Password,
            imeAction = ImeAction.Done
        )

        vm.errorAuth?.let {

            Text(
                it,
                color = MaterialTheme.colorScheme.error
            )
        }

        Button(

            onClick = {

                submitted = true

                if (
                    actualErr == null &&
                    nuevaErr == null &&
                    confirmarErr == null
                ) {

                    vm.cambiarPasswordInicial(
                        actual,
                        nueva
                    )
                }
            },

            enabled = !vm.cargandoAuth,

            modifier = Modifier.fillMaxWidth()

        ) {

            if (vm.cargandoAuth) {

                CircularProgressIndicator(
                    modifier = Modifier.size(20.dp),
                    strokeWidth = 2.dp,
                    color = MaterialTheme.colorScheme.onPrimary
                )

                Spacer(Modifier.width(8.dp))
            }

            Text("Guardar contraseña")
        }

        TextButton(
            onClick = { vm.logout() },
            enabled = !vm.cargandoAuth
        ) {

            Text("Cerrar sesión")
        }
    }
}