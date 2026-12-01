package com.mochyy.mochymusic.sources.check

enum class CheckStatus { PASS, WARN, FAIL, SKIP }

data class CheckResult(
    val id: String,
    val label: String,
    val status: CheckStatus,
    val detail: String,
    val ms: Long = 0,
)

data class CheckSummary(val pass: Int, val warn: Int, val fail: Int, val skip: Int) {
    val overall: CheckStatus get() = when {
        fail > 0 -> CheckStatus.FAIL
        warn > 0 -> CheckStatus.WARN
        pass > 0 -> CheckStatus.PASS
        else -> CheckStatus.SKIP
    }
}

fun summarize(results: List<CheckResult>): CheckSummary = CheckSummary(
    pass = results.count { it.status == CheckStatus.PASS },
    warn = results.count { it.status == CheckStatus.WARN },
    fail = results.count { it.status == CheckStatus.FAIL },
    skip = results.count { it.status == CheckStatus.SKIP },
)

fun poolAccountsCheck(service: String, alive: Int?, total: Int?, healthy: Boolean?): CheckResult {
    val label = "${service.replaceFirstChar { it.uppercase() }} accounts"
    return when {
        alive == null -> CheckResult("pool.$service.accounts", label, CheckStatus.FAIL, "No answer from the pool")
        alive == 0 -> CheckResult(
            "pool.$service.accounts", label,
            if (healthy == false) CheckStatus.FAIL else CheckStatus.WARN,
            "0 alive" + (total?.let { " of $it" } ?: "") + if (healthy == false) " (pool reports down)" else "",
        )
        else -> CheckResult("pool.$service.accounts", label, CheckStatus.PASS, "$alive alive" + (total?.let { " of $it" } ?: ""))
    }
}

fun poolKeyCheck(httpCode: Int?): CheckResult = when (httpCode) {
    null -> CheckResult("pool.key", "Pool key", CheckStatus.SKIP, "No key set")
    200 -> CheckResult("pool.key", "Pool key", CheckStatus.PASS, "Accepted")
    401, 403 -> CheckResult("pool.key", "Pool key", CheckStatus.FAIL, "Rejected ($httpCode)")
    else -> CheckResult("pool.key", "Pool key", CheckStatus.WARN, "Unexpected answer ($httpCode)")
}

fun maskKey(key: String): String = if (key.length <= 8) "****" else key.take(6) + "…" + "*".repeat(4)

data class PoolCategoryView(val service: String, val kind: String, val total: Int, val alive: Int, val health: String)

fun poolStatusChecks(categories: List<PoolCategoryView>?, services: List<String> = listOf("tidal", "qobuz")): List<CheckResult> {
    if (categories == null) return listOf(CheckResult("pool.status", "ArchivePool status", CheckStatus.FAIL, "Pool did not answer /api/status"))
    val rows = mutableListOf(CheckResult("pool.status", "ArchivePool status", CheckStatus.PASS, "Reachable"))
    for (service in services) {
        val account = categories.firstOrNull { it.service == service && it.kind == "account" }
        rows += poolAccountsCheck(service, account?.alive, account?.total, account?.health?.let { it != "down" })
        val api = categories.firstOrNull { it.service == service && it.kind == "api" }
        rows += when {
            api == null || api.total == 0 -> CheckResult("pool.$service.api", "${service.replaceFirstChar { it.uppercase() }} API", CheckStatus.SKIP, "The pool lists no API instances")
            api.alive == 0 -> CheckResult("pool.$service.api", "${service.replaceFirstChar { it.uppercase() }} API", CheckStatus.FAIL, "0 alive of ${api.total} (${api.health})")
            else -> CheckResult("pool.$service.api", "${service.replaceFirstChar { it.uppercase() }} API", CheckStatus.PASS, "${api.alive} alive of ${api.total}")
        }
    }
    return rows
}

fun poolDecryptCheck(code: Int, accounts: Int, undecryptable: Int): CheckResult = when {
    code != 200 -> CheckResult("pool.decrypt", "Account payload", CheckStatus.SKIP, "Feed not available")
    undecryptable < 0 -> CheckResult("pool.decrypt", "Account payload", CheckStatus.FAIL, "Feed is not valid JSON")
    undecryptable > 0 -> CheckResult("pool.decrypt", "Account payload", CheckStatus.WARN, "$undecryptable field(s) could not be decrypted with this key")
    accounts == 0 -> CheckResult("pool.decrypt", "Account payload", CheckStatus.WARN, "Feed decrypted but holds no usable accounts")
    else -> CheckResult("pool.decrypt", "Account payload", CheckStatus.PASS, "$accounts account(s) decrypted")
}
