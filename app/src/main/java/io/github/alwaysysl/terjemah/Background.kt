package io.github.alwaysysl.terjemah

import android.os.Handler
import android.os.Looper
import java.util.concurrent.Executors

/** Runs blocking work off the main thread and delivers the result back on it. */
object Background {
    private val executor = Executors.newCachedThreadPool()
    private val main = Handler(Looper.getMainLooper())

    fun <T> run(work: () -> T, done: (Result<T>) -> Unit) {
        executor.execute {
            val result = runCatching(work)
            main.post { done(result) }
        }
    }
}

/** One-line, user-facing description of a failure. */
fun Throwable.describe(): String = when (this) {
    is EngineChain.AllFailed -> errors.joinToString("\n") { (engine, e) -> "$engine: ${e.describe()}" }
    is java.net.UnknownHostException -> "tidak ada koneksi internet"
    is java.net.SocketTimeoutException -> "waktu habis (lebih dari 8 detik)"
    else -> message?.takeIf { it.isNotBlank() } ?: javaClass.simpleName
}
