package com.mochyy.mochymusic.ui.screens.settings.integrations

import android.content.Context
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.NavController
import com.mochyy.mochymusic.BuildConfig
import com.mochyy.mochymusic.constants.ArchivePoolKeyKey
import com.mochyy.mochymusic.module.DiagnosticStep
import com.mochyy.mochymusic.module.TrackQuery
import com.mochyy.mochymusic.module.pool.ArchivePoolClient
import com.mochyy.mochymusic.modules.SourceModules
import com.mochyy.mochymusic.sources.check.CheckResult
import com.mochyy.mochymusic.sources.check.CheckStatus
import com.mochyy.mochymusic.sources.check.poolDecryptCheck
import com.mochyy.mochymusic.sources.check.poolKeyCheck
import com.mochyy.mochymusic.sources.check.poolStatusChecks
import com.mochyy.mochymusic.sources.check.summarize
import com.mochyy.mochymusic.ui.component.SubSettingsScaffold
import com.mochyy.mochymusic.ui.screens.muzo.MuzoColors
import com.mochyy.mochymusic.utils.AppProxy
import com.mochyy.mochymusic.utils.dataStore
import com.mochyy.mochymusic.utils.get
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.Request
import javax.inject.Inject

const val SourceChecksRoute = "sources_settings/checks"

data class CheckGroup(val id: String, val title: String, val rows: List<CheckResult>, val running: Boolean)

@HiltViewModel
class SourceChecksViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val modules: SourceModules,
) : ViewModel() {
    private val _groups = MutableStateFlow<List<CheckGroup>>(emptyList())
    val groups: StateFlow<List<CheckGroup>> = _groups.asStateFlow()
    private val jobs = mutableMapOf<String, Job>()

    private val probe = TrackQuery(title = "Blinding Lights", artists = listOf("The Weeknd"), durationMs = 200_000, isrc = "USUG11904206")

    private fun poolKey(): String =
        context.dataStore[ArchivePoolKeyKey]?.takeIf { it.isNotBlank() } ?: BuildConfig.ARCHIVEPOOL_API_KEY

    private fun sourceIds(): List<String> =
        modules.entries.value.filter { com.mochyy.mochymusic.module.ModuleFeature.AudioSource in it.module.adds }
            .map { it.module.info.id }

    fun runAll() {
        _groups.value = listOf(CheckGroup(PoolGroup, "ArchivePool", emptyList(), false)) +
            sourceIds().map { CheckGroup(it, modules.nameOf(it), emptyList(), false) }
        run(PoolGroup)
        sourceIds().forEach(::run)
    }

    fun run(groupId: String) {
        jobs[groupId]?.cancel()
        update(groupId) { it.copy(rows = emptyList(), running = true) }
        jobs[groupId] = viewModelScope.launch {
            val rows = withContext(Dispatchers.IO) {
                if (groupId == PoolGroup) poolRows() else moduleRows(groupId)
            }
            update(groupId) { it.copy(rows = rows, running = false) }
        }
    }

    private fun update(groupId: String, change: (CheckGroup) -> CheckGroup) {
        _groups.value = _groups.value.map { if (it.id == groupId) change(it) else it }
    }

    private fun http(request: com.mochyy.mochymusic.module.HttpRequest): com.mochyy.mochymusic.module.HttpResponse {
        val builder = Request.Builder().url(request.url)
        request.headers.forEach { (k, v) -> builder.header(k, v) }
        AppProxy.sharedClient.newCall(builder.build()).execute().use { r ->
            return com.mochyy.mochymusic.module.HttpResponse(r.code, r.body.bytes())
        }
    }

    private fun poolRows(): List<CheckResult> {
        val client = ArchivePoolClient(http = ::http, apiKey = ::poolKey)
        val started = System.currentTimeMillis()
        val status = runCatching { client.status() }.getOrNull()
        val statusRows = status?.let { poolStatusChecks(it.map { c -> com.mochyy.mochymusic.sources.check.PoolCategoryView(c.service, c.kind, c.total, c.alive, c.health) }) }
            ?: listOf(CheckResult("pool.status", "Pool status", CheckStatus.FAIL, "archivepool.natune.workers.dev did not answer"))
        val feedStarted = System.currentTimeMillis()
        val feed = runCatching { client.accounts() }.getOrNull()
        val ms = System.currentTimeMillis() - feedStarted
        val keyed = poolKey().isNotBlank()
        val keyRow = poolKeyCheck(if (!keyed) null else feed?.code ?: -1).let { row ->
            if (keyed) row.copy(detail = row.detail + " · " + com.mochyy.mochymusic.sources.check.maskKey(poolKey())) else row
        }.copy(ms = ms)
        val decryptRow = poolDecryptCheck(feed?.code ?: -1, (feed?.qobuz?.size ?: 0) + (feed?.tidal?.size ?: 0), feed?.undecryptable ?: 0)
        return statusRows.map { it.copy(ms = it.ms.takeIf { v -> v > 0 } ?: (feedStarted - started)) } + keyRow + decryptRow
    }

    private suspend fun moduleRows(id: String): List<CheckResult> {
        val module = modules.module(id) ?: return listOf(CheckResult("$id.missing", modules.nameOf(id), CheckStatus.SKIP, "Not installed"))
        if (!modules.isEnabled(id)) return listOf(CheckResult("$id.off", modules.nameOf(id), CheckStatus.SKIP, "Switched off in Sources"))
        val rows = mutableListOf<CheckResult>()
        var last = System.currentTimeMillis()
        val report: (DiagnosticStep) -> Unit = { step ->
            val now = System.currentTimeMillis()
            if (step.ok != null) {
                rows += CheckResult(
                    id = "$id.${rows.size}",
                    label = step.name,
                    status = if (step.ok == true) CheckStatus.PASS else CheckStatus.FAIL,
                    detail = step.detail,
                    ms = now - last,
                )
            }
            last = now
        }
        runCatching { module.diagnose(probe, modules.playbackPicks(id, module), report) }
            .onFailure { rows += CheckResult("$id.error", "Error", CheckStatus.FAIL, it.message ?: it.javaClass.simpleName) }
        return rows.ifEmpty { listOf(CheckResult("$id.none", modules.nameOf(id), CheckStatus.WARN, "The source reported no steps")) }
    }

    companion object {
        const val PoolGroup = "archivepool"
    }
}

@Composable
fun SourceChecksScreen(navController: NavController, viewModel: SourceChecksViewModel = hiltViewModel()) {
    val groups by viewModel.groups.collectAsState()
    androidx.compose.runtime.LaunchedEffect(Unit) { if (groups.isEmpty()) viewModel.runAll() }
    val summary = summarize(groups.flatMap { it.rows })
    SubSettingsScaffold(
        title = "Source checks",
        onBack = { navController.navigateUp() },
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(16.dp), modifier = Modifier.padding(horizontal = 16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Text(
                    "${summary.pass} passed · ${summary.warn} warnings · ${summary.fail} failed · ${summary.skip} skipped",
                    color = MuzoColors.Muted,
                    fontSize = 13.sp,
                    modifier = Modifier.weight(1f),
                )
                Pill("Run all", onClick = viewModel::runAll)
            }
            groups.forEach { group ->
                Column(
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(MuzoColors.Field)
                        .animateContentSize()
                        .padding(vertical = 8.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) {
                        Text(group.title, color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                        Pill(if (group.running) "Checking…" else "Run", onClick = { viewModel.run(group.id) })
                    }
                    group.rows.forEach { row -> CheckRow(row) }
                }
            }
        }
    }
}

@Composable
private fun CheckRow(row: CheckResult) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(horizontal = 16.dp, vertical = 6.dp),
    ) {
        StatusChip(row.status)
        Column(Modifier.weight(1f)) {
            Text(row.label, color = Color.White, fontSize = 15.sp)
            if (row.detail.isNotBlank()) Text(row.detail, color = MuzoColors.Muted, fontSize = 13.sp)
        }
        if (row.ms > 0) Text("${row.ms} ms", color = MuzoColors.Muted, fontSize = 12.sp)
    }
}

@Composable
private fun StatusChip(status: CheckStatus) {
    val tint = when (status) {
        CheckStatus.PASS -> MaterialTheme.colorScheme.primary
        CheckStatus.WARN -> MaterialTheme.colorScheme.tertiary
        CheckStatus.FAIL -> MaterialTheme.colorScheme.error
        CheckStatus.SKIP -> MuzoColors.Muted
    }
    Text(
        status.name,
        color = tint,
        fontSize = 11.sp,
        fontWeight = FontWeight.Bold,
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(tint.copy(alpha = 0.16f))
            .padding(horizontal = 8.dp, vertical = 3.dp),
    )
}

@Composable
private fun Pill(text: String, onClick: () -> Unit) {
    Text(
        text,
        color = Color.White,
        fontSize = 14.sp,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(MuzoColors.Raised)
            .clickable(onClick = onClick)
            .heightIn(min = 44.dp)
            .padding(horizontal = 16.dp, vertical = 12.dp),
    )
}
