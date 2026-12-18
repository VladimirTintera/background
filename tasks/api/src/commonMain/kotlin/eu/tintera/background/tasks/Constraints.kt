package eu.tintera.background.tasks

/**
 * Conditions a task waits for before it runs.
 *
 * @property requiresNetwork the task runs only while a network connection is available.
 * @property requiresDeviceIdle the task runs only while the device is idle.
 * @property allowsUnvalidatedNetwork with [requiresNetwork], a network the platform has not validated is enough.
 * Android counts a network as connected for background work only once it has checked that the network reaches the
 * internet (`NET_CAPABILITY_VALIDATED`). A closed network, such as a hospital Wi-Fi with an on-premise server and no
 * way out, never passes that check, so a task that only talks to a server inside that network would wait forever.
 * With this flag the task runs on any connected network, validated or not. It takes effect on Android 9 (API 28)
 * and newer; older Android versions and the other platforms do not tell validated networks apart and behave as with
 * [requiresNetwork] alone. Without [requiresNetwork] it has no effect.
 */
data class Constraints(
    val requiresNetwork: Boolean = false,
    val requiresDeviceIdle: Boolean = false,
    val allowsUnvalidatedNetwork: Boolean = false,
) {
    companion object {
        val NETWORK_REQUIRED = Constraints(requiresNetwork = true)
        val EMPTY = Constraints()
    }
}
