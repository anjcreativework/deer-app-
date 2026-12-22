package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.google.firebase.auth.FirebaseAuth
import com.google.android.gms.tasks.Tasks
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

private const val SURVEY_API = "https://deer-reward-api.asampathdk.workers.dev"

private data class SurveyApiItem(
    val id: String,
    val title: String,
    val description: String,
    val reward: String,
    val duration: String,
    val status: String
)

private suspend fun surveyApi(path: String, method: String = "GET", body: JSONObject? = null, auth: Boolean = true): JSONObject = withContext(Dispatchers.IO) {
    val connection = (URL(SURVEY_API + path).openConnection() as HttpURLConnection).apply {
        requestMethod = method
        connectTimeout = 15000
        readTimeout = 15000
        setRequestProperty("Accept", "application/json")
        if (body != null) {
            doOutput = true
            setRequestProperty("Content-Type", "application/json")
        }
        if (auth) {
            val user = FirebaseAuth.getInstance().currentUser ?: error("Please sign in again.")
            val token = Tasks.await(user.getIdToken(true)).token ?: error("Could not obtain Firebase sign-in token.")
            setRequestProperty("Authorization", "Bearer $token")
        }
    }
    try {
        if (body != null) connection.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }
        val code = connection.responseCode
        val stream = if (code in 200..299) connection.inputStream else connection.errorStream
        val text = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
        if (code !in 200..299) error("API error $code: ${text.take(240)}")
        if (text.isBlank()) JSONObject() else JSONObject(text)
    } finally { connection.disconnect() }
}

private fun JSONObject.arrayOrEmpty(key: String): JSONArray = optJSONArray(key) ?: JSONArray()
private fun JSONArray.toSurveyItems(): List<SurveyApiItem> = (0 until length()).mapNotNull { i ->
    optJSONObject(i)?.let { item ->
        SurveyApiItem(
            id = item.optString("survey_id", item.optString("client_id", item.optString("payout_id", "item-$i"))),
            title = item.optString("title", item.optString("company_name", "Survey")),
            description = item.optString("description", item.optString("contact_email", "")),
            reward = item.optString("user_reward_milli", "0"),
            duration = item.optString("estimated_minutes", "—"),
            status = item.optString("status", "pending")
        )
    }
}

@Composable
fun SurveyNetworkScreen(isOwner: Boolean, onBack: () -> Unit, onOpenAdminSurveyTools: () -> Unit = {}) {
    BackHandler(onBack = onBack)
    val scope = rememberCoroutineScope()
    var loading by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf("Loading survey network…") }
    var surveys by remember { mutableStateOf(emptyList<SurveyApiItem>()) }
    var clients by remember { mutableStateOf(emptyList<SurveyApiItem>()) }
    var payouts by remember { mutableStateOf(emptyList<SurveyApiItem>()) }
    var overview by remember { mutableStateOf(JSONObject()) }

    fun refresh() {
        scope.launch {
            loading = true
            message = "Loading…"
            try {
                if (isOwner) {
                    val me = surveyApi("/v1/admin/me")
                    val role = me.optString("role").takeIf { it.isNotBlank() }
                        ?: me.optJSONObject("admin")?.optString("role")?.takeIf { it.isNotBlank() }.orEmpty()
                    check(role == "owner" || role == "admin") { "Admin permission required. Current role: ${role.ifBlank { "not returned" }}" }
                    overview = surveyApi("/v1/admin/overview")
                    surveys = surveyApi("/v1/admin/surveys").arrayOrEmpty("surveys").toSurveyItems()
                    clients = surveyApi("/v1/admin/clients").arrayOrEmpty("clients").toSurveyItems()
                    payouts = surveyApi("/v1/admin/payouts").arrayOrEmpty("payouts").toSurveyItems()
                } else {
                    val response = surveyApi("/v1/surveys?country=LK", auth = false)
                    surveys = response.arrayOrEmpty("surveys").toSurveyItems()
                }
                message = if (surveys.isEmpty()) "No survey campaigns available yet." else "Updated successfully."
            } catch (e: Exception) {
                surveys = emptyList()
                clients = emptyList()
                payouts = emptyList()
                overview = JSONObject()
                val detail = e.message ?: "Could not load survey network."
                message = if (detail.contains("401") || detail.contains("UNAUTHORIZED", ignoreCase = true)) {
                    "Sign-in token was rejected. Please sign out, sign in again, then refresh."
                } else detail
            }
            loading = false
        }
    }
    LaunchedEffect(isOwner) { refresh() }

    Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back") }
                Column {
                    Text(if (isOwner) "A&J CREATIVE Survey Admin" else "DEER Survey Offers", style = MaterialTheme.typography.titleLarge)
                    Text(if (isOwner) "Owner dashboard · secured API" else "Cash rewards from verified surveys · Sri Lanka", style = MaterialTheme.typography.bodySmall)
                }
            }
            IconButton(onClick = { refresh() }, enabled = !loading) { Icon(Icons.Filled.Refresh, contentDescription = "Refresh") }
        }
        if (loading) CircularProgressIndicator()
        Text(message, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
        if (isOwner) {
            OutlinedButton(onClick = onOpenAdminSurveyTools, modifier = Modifier.fillMaxWidth()) { Text("Open Survey Management") }
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Survey network overview", style = MaterialTheme.typography.titleMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        SurveyOverviewMetric("Clients", overview.optInt("clients"), Modifier.weight(1f))
                        SurveyOverviewMetric("Pending clients", overview.optInt("pendingClients"), Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        SurveyOverviewMetric("Surveys", overview.optInt("surveys"), Modifier.weight(1f))
                        SurveyOverviewMetric("Pending surveys", overview.optInt("pendingSurveys"), Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        SurveyOverviewMetric("Responses", overview.optInt("responses"), Modifier.weight(1f))
                        SurveyOverviewMetric("Verified responses", overview.optInt("verifiedResponses"), Modifier.weight(1f))
                    }
                    SurveyOverviewMetric("Pending payouts", overview.optInt("pendingPayouts"), Modifier.fillMaxWidth())
                }
            }
            Text("Survey campaigns", style = MaterialTheme.typography.titleMedium)
            LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(surveys) { item ->
                    Card(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(item.title, style = MaterialTheme.typography.titleSmall)
                            Text("ID: ${item.id} · Status: ${item.status}", style = MaterialTheme.typography.bodySmall)
                            Text(item.description, style = MaterialTheme.typography.bodySmall)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(onClick = { review("/v1/admin/surveys/${item.id}/review", "approved", ::refresh, scope) { message = it } }) { Text("Approve") }
                                OutlinedButton(onClick = { review("/v1/admin/surveys/${item.id}/review", "rejected", ::refresh, scope) { message = it } }) { Text("Reject") }
                            }
                        }
                    }
                }
                item { Text("Client applications: ${clients.size}", style = MaterialTheme.typography.titleMedium) }
                items(clients) { item ->
                    Card(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(item.title, style = MaterialTheme.typography.titleSmall)
                            Text("${item.description} · ${item.status}", style = MaterialTheme.typography.bodySmall)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(onClick = { review("/v1/admin/clients/${item.id}/status", "approved", ::refresh, scope) { message = it } }) { Text("Approve") }
                                OutlinedButton(onClick = { review("/v1/admin/clients/${item.id}/status", "rejected", ::refresh, scope) { message = it } }) { Text("Reject") }
                            }
                        }
                    }
                }
                item { Text("Cash payout requests: ${payouts.size}", style = MaterialTheme.typography.titleMedium) }
                items(payouts) { item ->
                    Card(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("${item.id} · ${item.status}", style = MaterialTheme.typography.titleSmall)
                            Text("Payout review is manual. Mark paid only after bank transfer confirmation.", style = MaterialTheme.typography.bodySmall)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(onClick = { review("/v1/admin/payouts/${item.id}/review", "approved", ::refresh, scope) { message = it } }) { Text("Approve") }
                                OutlinedButton(onClick = { review("/v1/admin/payouts/${item.id}/review", "rejected", ::refresh, scope) { message = it } }) { Text("Reject") }
                            }
                        }
                    }
                }
            }
        } else {
            LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(surveys) { item ->
                    Card(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                            Text(item.title, style = MaterialTheme.typography.titleMedium)
                            Text(item.description, style = MaterialTheme.typography.bodyMedium)
                            Text("Estimated time: ${item.duration} minutes", style = MaterialTheme.typography.bodySmall)
                            Text("Cash reward: LKR ${((item.reward.toDoubleOrNull() ?: 0.0) / 1000.0).let { String.format(java.util.Locale.US, "%.2f", it) }}", style = MaterialTheme.typography.labelLarge)
                            Surface(color = MaterialTheme.colorScheme.secondaryContainer, shape = MaterialTheme.shapes.small) {
                                Text("Cash reward is credited only after verified completion. This feature is not yet enabled.", Modifier.padding(8.dp), style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            }
        }
        if (!isOwner) Text("Cash reward settlement and withdrawal remain disabled until server-side completion verification and payout testing are complete.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

private fun review(
    path: String,
    status: String,
    refresh: () -> Unit,
    scope: kotlinx.coroutines.CoroutineScope,
    onError: (String) -> Unit
) {
    scope.launch {
        try {
            surveyApi(path, "POST", JSONObject().put("status", status))
            refresh()
        } catch (e: Exception) {
            val detail = e.message ?: "Could not update this request."
            onError(if (detail.contains("401") || detail.contains("UNAUTHORIZED", ignoreCase = true)) {
                "Admin authorization failed. Sign in again and retry."
            } else detail)
        }
    }
}


@Composable
private fun SurveyOverviewMetric(label: String, value: Int, modifier: Modifier = Modifier) {
    Card(modifier) {
        Column(Modifier.padding(horizontal = 12.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(value.toString(), style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.primary)
            Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
