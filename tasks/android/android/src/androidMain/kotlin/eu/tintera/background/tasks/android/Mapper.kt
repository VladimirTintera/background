package eu.tintera.background.tasks.android

import android.net.NetworkCapabilities
import android.net.NetworkRequest
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.WorkInfo
import eu.tintera.background.tasks.Constraints
import eu.tintera.background.tasks.ExistingTaskPolicy
import eu.tintera.background.tasks.State

/** The network a task waits for, before it is turned into WorkManager terms. */
internal enum class NetworkConstraint { NotRequired, Validated, Unvalidated }

internal fun Constraints.networkConstraint() = when {
    !requiresNetwork -> NetworkConstraint.NotRequired
    android.allowsUnvalidatedNetwork -> NetworkConstraint.Unvalidated
    else -> NetworkConstraint.Validated
}

internal fun Constraints.toWorkConstraints(): androidx.work.Constraints {
    val builder = androidx.work.Constraints.Builder().setRequiresDeviceIdle(requiresDeviceIdle)
    when (networkConstraint()) {
        NetworkConstraint.NotRequired -> builder.setRequiredNetworkType(NetworkType.NOT_REQUIRED)
        NetworkConstraint.Validated -> builder.setRequiredNetworkType(NetworkType.CONNECTED)
        // WorkManager applies the request on API 28+ and falls back to CONNECTED below, where JobScheduler
        // accepts only a network type and every type implies a validated network.
        NetworkConstraint.Unvalidated ->
            builder.setRequiredNetworkRequest(unvalidatedNetworkRequest(), NetworkType.CONNECTED)
    }
    return builder.build()
}

/**
 * What JobScheduler asks for with `NETWORK_TYPE_ANY`, minus `NET_CAPABILITY_VALIDATED`: internet capability, VPNs
 * allowed. A Wi-Fi without a route out keeps the internet capability, it only never gets validated.
 */
private fun unvalidatedNetworkRequest(): NetworkRequest = NetworkRequest.Builder()
    .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    .removeCapability(NetworkCapabilities.NET_CAPABILITY_NOT_VPN)
    .build()

internal fun ExistingTaskPolicy.toWorkPolicy() = when (this) {
    ExistingTaskPolicy.Keep -> ExistingWorkPolicy.KEEP
    ExistingTaskPolicy.Append -> ExistingWorkPolicy.APPEND_OR_REPLACE
    ExistingTaskPolicy.Replace -> ExistingWorkPolicy.REPLACE
}

internal fun WorkInfo.State.toState() = when (this) {
    WorkInfo.State.BLOCKED -> State.Blocked
    WorkInfo.State.ENQUEUED -> State.Enqueued
    WorkInfo.State.RUNNING -> State.Running
    WorkInfo.State.SUCCEEDED -> State.Succeeded
    WorkInfo.State.CANCELLED -> State.Cancelled
    WorkInfo.State.FAILED -> State.Failed
}

internal fun State.toWorkState() = when (this) {
    State.Enqueued -> WorkInfo.State.ENQUEUED
    State.Blocked -> WorkInfo.State.BLOCKED
    State.Running -> WorkInfo.State.RUNNING
    State.Cancelled -> WorkInfo.State.CANCELLED
    State.Succeeded -> WorkInfo.State.SUCCEEDED
    State.Failed -> WorkInfo.State.FAILED
}