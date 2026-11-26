package mu.moristrails.feature.auth.presentation

import android.widget.Toast
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Landscape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import kotlinx.coroutines.launch
import mu.moristrails.BuildConfig

@Composable
fun LoginRoute(
    onRegister: () -> Unit,
    onForgot: () -> Unit,
    onSuccess: () -> Unit,
    viewModel: AuthViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    val context = LocalContext.current

    var email by rememberSaveable {
        mutableStateOf("")
    }

    var password by rememberSaveable {
        mutableStateOf("")
    }

    var remember by rememberSaveable {
        mutableStateOf(true)
    }

    LaunchedEffect(state.success) {
        if (state.success) {
            onSuccess()
        }
    }

    AuthScaffold(
        title = "Welcome back",
        subtitle = "Sign in to continue your Mauritius adventure.",
        state = state
    ) {

        if (!state.firebaseConfigured) {
            ConfigCard()
        }

        OutlinedTextField(
            value = email,
            onValueChange = {
                email = it
            },
            label = {
                Text("Email")
            },
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Email
            ),
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )

        OutlinedTextField(
            value = password,
            onValueChange = {
                password = it
            },
            label = {
                Text("Password")
            },
            visualTransformation =
                PasswordVisualTransformation(),
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment =
                Alignment.CenterVertically
        ) {

            Checkbox(
                checked = remember,
                onCheckedChange = {
                    remember = it
                }
            )

            Text("Remember me")

            Spacer(
                modifier = Modifier.weight(1f)
            )

            TextButton(
                onClick = onForgot
            ) {
                Text("Forgot password?")
            }
        }

        Button(
            onClick = {
                viewModel.login(
                    email = email,
                    password = password,
                    remember = remember
                )
            },
            enabled =
                !state.loading &&
                        state.firebaseConfigured,
            modifier =
                Modifier
                    .fillMaxWidth()
                    .height(52.dp)
        ) {
            Text("Sign in")
        }

        GoogleButton(
            enabled =
                !state.loading &&
                        state.firebaseConfigured,
            onToken = viewModel::googleToken,
            onError = { message ->

                Toast.makeText(
                    context,
                    message,
                    Toast.LENGTH_LONG
                ).show()
            }
        )

        TextButton(
            onClick = onRegister
        ) {
            Text(
                "New to MorisTrails? Create account"
            )
        }
    }
}

@Composable
fun RegisterRoute(
    onBack: () -> Unit,
    onSuccess: () -> Unit,
    viewModel: AuthViewModel = hiltViewModel()
) {
    val state by
    viewModel.state.collectAsStateWithLifecycle()

    var name by rememberSaveable {
        mutableStateOf("")
    }

    var email by rememberSaveable {
        mutableStateOf("")
    }

    var pass by rememberSaveable {
        mutableStateOf("")
    }

    var confirm by rememberSaveable {
        mutableStateOf("")
    }

    LaunchedEffect(state.success) {
        if (state.success) {
            onSuccess()
        }
    }

    AuthScaffold(
        title = "Create account",
        subtitle =
            "Plan, track and remember every trail.",
        state = state
    ) {

        if (!state.firebaseConfigured) {
            ConfigCard()
        }

        OutlinedTextField(
            value = name,
            onValueChange = {
                name = it
            },
            label = {
                Text("Full name")
            },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )

        OutlinedTextField(
            value = email,
            onValueChange = {
                email = it
            },
            label = {
                Text("Email")
            },
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Email
            ),
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )

        OutlinedTextField(
            value = pass,
            onValueChange = {
                pass = it
            },
            label = {
                Text("Password")
            },
            visualTransformation =
                PasswordVisualTransformation(),
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )

        OutlinedTextField(
            value = confirm,
            onValueChange = {
                confirm = it
            },
            label = {
                Text("Confirm password")
            },
            visualTransformation =
                PasswordVisualTransformation(),
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )

        Text(
            text =
                "Minimum 8 characters, one uppercase letter and one number.",
            style = MaterialTheme.typography.bodySmall
        )

        Button(
            onClick = {
                viewModel.register(
                    name = name,
                    email = email,
                    password = pass,
                    confirm = confirm
                )
            },
            enabled =
                !state.loading &&
                        state.firebaseConfigured,
            modifier =
                Modifier
                    .fillMaxWidth()
                    .height(52.dp)
        ) {
            Text("Create account")
        }

        TextButton(
            onClick = onBack
        ) {
            Text(
                "Already have an account? Sign in"
            )
        }
    }
}

@Composable
fun ForgotPasswordRoute(
    onBack: () -> Unit,
    viewModel: AuthViewModel = hiltViewModel()
) {
    val state by
    viewModel.state.collectAsStateWithLifecycle()

    var email by rememberSaveable {
        mutableStateOf("")
    }

    AuthScaffold(
        title = "Reset password",
        subtitle =
            "We will send a secure reset link to your email.",
        state = state
    ) {

        if (!state.firebaseConfigured) {
            ConfigCard()
        }

        OutlinedTextField(
            value = email,
            onValueChange = {
                email = it
            },
            label = {
                Text("Email")
            },
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Email
            ),
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )

        Button(
            onClick = {
                viewModel.reset(email)
            },
            enabled =
                !state.loading &&
                        state.firebaseConfigured,
            modifier =
                Modifier
                    .fillMaxWidth()
                    .height(52.dp)
        ) {
            Text("Send reset email")
        }

        TextButton(
            onClick = onBack
        ) {
            Text("Back to sign in")
        }
    }
}

@Composable
private fun AuthScaffold(
    title: String,
    subtitle: String,
    state: AuthUiState,
    content: @Composable ColumnScope.() -> Unit
) {
    Scaffold { padding ->

        Column(
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .verticalScroll(
                        rememberScrollState()
                    )
                    .padding(24.dp),
            horizontalAlignment =
                Alignment.CenterHorizontally,
            verticalArrangement =
                Arrangement.Center
        ) {

            Icon(
                imageVector =
                    Icons.Rounded.Landscape,
                contentDescription = null,
                modifier = Modifier.size(64.dp),
                tint =
                    MaterialTheme
                        .colorScheme
                        .primary
            )

            Spacer(
                modifier = Modifier.height(12.dp)
            )

            Text(
                text = title,
                style =
                    MaterialTheme
                        .typography
                        .headlineMedium,
                fontWeight = FontWeight.Bold
            )

            Text(
                text = subtitle,
                style =
                    MaterialTheme
                        .typography
                        .bodyMedium
            )

            Spacer(
                modifier = Modifier.height(24.dp)
            )

            Column(
                verticalArrangement =
                    Arrangement.spacedBy(12.dp),
                content = content
            )

            if (state.loading) {

                Spacer(
                    modifier =
                        Modifier.height(16.dp)
                )

                CircularProgressIndicator()
            }

            state.message?.let { message ->

                Spacer(
                    modifier =
                        Modifier.height(12.dp)
                )

                Text(
                    text = message,
                    color =
                        if (state.success) {
                            MaterialTheme
                                .colorScheme
                                .primary
                        } else {
                            MaterialTheme
                                .colorScheme
                                .error
                        }
                )
            }
        }
    }
}

@Composable
private fun ConfigCard() {

    Card(
        colors =
            CardDefaults.cardColors(
                containerColor =
                    MaterialTheme
                        .colorScheme
                        .errorContainer
            )
    ) {

        Text(
            text =
                "Firebase setup required. Add the four Firebase values to local.properties, enable Email/Password and Google providers in Firebase Console, then rebuild.",
            modifier = Modifier.padding(16.dp)
        )
    }
}

@Composable
private fun GoogleButton(
    enabled: Boolean,
    onToken: (String) -> Unit,
    onError: (String) -> Unit
) {
    val context = LocalContext.current

    val scope = rememberCoroutineScope()

    val credentialManager = remember {
        CredentialManager.create(context)
    }

    OutlinedButton(
        onClick = {

            if (
                BuildConfig
                    .GOOGLE_WEB_CLIENT_ID
                    .isBlank()
            ) {

                onError(
                    "Google Web Client ID is missing."
                )

                return@OutlinedButton
            }

            scope.launch {

                try {

                    val googleOption =
                        GetSignInWithGoogleOption
                            .Builder(
                                serverClientId =
                                    BuildConfig
                                        .GOOGLE_WEB_CLIENT_ID
                            )
                            .build()

                    val request =
                        GetCredentialRequest
                            .Builder()
                            .addCredentialOption(
                                googleOption
                            )
                            .build()

                    val response =
                        credentialManager
                            .getCredential(
                                context = context,
                                request = request
                            )

                    val credential =
                        response.credential

                    if (
                        credential
                                is CustomCredential &&
                        credential.type ==
                        GoogleIdTokenCredential
                            .TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
                    ) {

                        val googleCredential =
                            GoogleIdTokenCredential
                                .createFrom(
                                    credential.data
                                )

                        onToken(
                            googleCredential.idToken
                        )

                    } else {

                        onError(
                            "Unexpected Google credential type."
                        )
                    }

                } catch (
                    exception: Exception
                ) {

                    onError(
                        exception.message
                            ?: "Google sign-in failed."
                    )
                }
            }
        },
        enabled =
            enabled &&
                    BuildConfig
                        .GOOGLE_WEB_CLIENT_ID
                        .isNotBlank(),
        modifier =
            Modifier
                .fillMaxWidth()
                .height(52.dp)
    ) {

        Text(
            "Continue with Google"
        )
    }
}