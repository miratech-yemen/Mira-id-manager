package com.miratechye.miramanager.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.miratechye.miramanager.core.network.LoginRequest
import com.miratechye.miramanager.core.network.ManagerApiClient
import com.miratechye.miramanager.core.security.ManagerSession
import com.miratechye.miramanager.core.security.ManagerSessionStore
import com.miratechye.miramanager.ui.theme.CrimsonErr
import com.miratechye.miramanager.ui.theme.GoldPrimary
import com.miratechye.miramanager.ui.theme.ObsidianBg
import com.miratechye.miramanager.ui.theme.ObsidianCard
import com.miratechye.miramanager.ui.theme.ObsidianSurface
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject

@Composable
fun LoginScreen(
    apiClient: ManagerApiClient,
    sessionStore: ManagerSessionStore,
    onLoginSuccess: (ManagerSession) -> Unit
) {
    val scope = rememberCoroutineScope()
    var serverUrl by remember { mutableStateOf(sessionStore.loadSession().serverUrl) }
    var username by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }
    var isLoading by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(ObsidianBg, ObsidianSurface, ObsidianBg)))
            .padding(20.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(84.dp)
                    .clip(CircleShape)
                    .background(GoldPrimary.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.AdminPanelSettings,
                    contentDescription = null,
                    tint = GoldPrimary,
                    modifier = Modifier.size(46.dp)
                )
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "MIRA ID MANAGER",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = GoldPrimary
                )
                Text(
                    text = "بوابة إدارة الجهة والفروع — سلطة الخادم المركزي",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Surface(
                color = ObsidianCard,
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.30f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedTextField(
                        value = username,
                        onValueChange = {
                            username = it
                            errorMsg = null
                        },
                        label = { Text("اسم المستخدم أو البريد") },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.Person,
                                contentDescription = null,
                                tint = GoldPrimary
                            )
                        },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = password,
                        onValueChange = {
                            password = it
                            errorMsg = null
                        },
                        label = { Text("كلمة المرور") },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.Lock,
                                contentDescription = null,
                                tint = GoldPrimary
                            )
                        },
                        trailingIcon = {
                            IconButton(onClick = { showPassword = !showPassword }) {
                                Icon(
                                    imageVector = if (showPassword) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                    contentDescription = null
                                )
                            }
                        },
                        visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = serverUrl,
                        onValueChange = { serverUrl = it },
                        label = { Text("رابط الخادم المركزي (API)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    if (!errorMsg.isNullOrBlank()) {
                        Surface(
                            color = CrimsonErr.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = errorMsg.orEmpty(),
                                color = CrimsonErr,
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }

                    Button(
                        enabled = !isLoading && username.isNotBlank() && password.isNotBlank(),
                        onClick = {
                            scope.launch {
                                isLoading = true
                                errorMsg = null
                                val cleanUrl = serverUrl.trim().trimEnd('/')
                                apiClient.updateCredentials(cleanUrl, "")

                                val res = withContext(Dispatchers.IO) {
                                    runCatching {
                                        apiClient.api.login(
                                            LoginRequest(
                                                username = username.trim(),
                                                password = password,
                                                deviceId = sessionStore.getOrCreateDeviceId()
                                            )
                                        )
                                    }
                                }

                                val resp = res.getOrNull()
                                val body = resp?.body()
                                val token = (body?.token ?: body?.data?.token).orEmpty().trim()
                                val user = body?.data

                                if (resp?.isSuccessful == true && token.isNotBlank()) {
                                    apiClient.updateCredentials(cleanUrl, token, null)
                                    val permResp = withContext(Dispatchers.IO) {
                                        runCatching { apiClient.api.getMyPermissions() }.getOrNull()?.body()
                                    }
                                    val perms = permResp?.data?.permissions.orEmpty()
                                    val roles = permResp?.data?.roleCodes.orEmpty()
                                    val hasManagerScope = perms.contains("*") ||
                                        roles.any {
                                            it.contains("ADMIN", true) ||
                                                it.contains("MANAGER", true) ||
                                                it.contains("OWNER", true) ||
                                                it.contains("SUPERVISOR", true)
                                        }

                                    if (!hasManagerScope && permResp?.success == true) {
                                        apiClient.updateCredentials(cleanUrl, "")
                                        errorMsg = "هذا الحساب لا يملك صلاحية إدارية من الخادم للدخول إلى تطبيق المدير."
                                    } else {
                                        val finalBranch = permResp?.data?.branchId
                                        sessionStore.saveSession(
                                            token = token,
                                            username = (user?.username ?: body?.username)
                                                ?.ifBlank { username.trim() }
                                                ?: username.trim(),
                                            displayName = (user?.displayName ?: body?.displayName ?: user?.username ?: body?.username)
                                                ?.ifBlank { username.trim() }
                                                ?: username.trim(),
                                            roleName = (user?.role ?: body?.role)
                                                ?.ifBlank { "مدير" }
                                                ?: "مدير",
                                            serverUrl = cleanUrl,
                                            branchId = finalBranch
                                        )
                                        onLoginSuccess(sessionStore.loadSession())
                                    }
                                } else {
                                    val errBody = runCatching { resp?.errorBody()?.string() }.getOrNull()
                                    val parsedErr = runCatching {
                                        if (!errBody.isNullOrBlank()) {
                                            JSONObject(errBody).optString("message").takeIf { it.isNotBlank() }
                                        } else {
                                            null
                                        }
                                    }.getOrNull()
                                    errorMsg = body?.message
                                        ?: parsedErr
                                        ?: res.exceptionOrNull()?.message
                                        ?: "تعذر تسجيل الدخول — تحقق من البيانات"
                                }
                                isLoading = false
                            }
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = GoldPrimary,
                            contentColor = Color(0xFF0A101D)
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                    ) {
                        if (isLoading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(22.dp),
                                color = Color(0xFF0A101D),
                                strokeWidth = 2.5.dp
                            )
                        } else {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text("دخول المدير الآمن", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}
