package eu.tintera.background.tasks

/**
 * Conditions a task waits for before it runs, built with [constraints].
 *
 * The top level holds what means the same on every platform. What exists on one platform only has its own section,
 * such as [android], which is set from common code like the rest and ignored on the other platforms.
 *
 * Not a data class on purpose: a new option is then a new builder property, which code compiled against an older
 * version keeps working with. A data class would change its constructor and `copy` with every new property.
 *
 * @property requiresNetwork the task runs only while a network connection is available.
 * @property requiresDeviceIdle the task runs only while the device is idle.
 * @property android options that apply on Android only.
 */
class Constraints internal constructor(
    val requiresNetwork: Boolean,
    val requiresDeviceIdle: Boolean,
    val android: AndroidConstraints,
) {
    override fun equals(other: Any?) = other is Constraints &&
        requiresNetwork == other.requiresNetwork &&
        requiresDeviceIdle == other.requiresDeviceIdle &&
        android == other.android

    override fun hashCode(): Int {
        var result = requiresNetwork.hashCode()
        result = 31 * result + requiresDeviceIdle.hashCode()
        result = 31 * result + android.hashCode()
        return result
    }

    override fun toString() =
        "Constraints(requiresNetwork=$requiresNetwork, requiresDeviceIdle=$requiresDeviceIdle, android=$android)"

    companion object {
        val NETWORK_REQUIRED = constraints { requiresNetwork = true }
        val EMPTY = constraints { }
    }
}

/**
 * Options of [Constraints] that apply on Android only; the other platforms ignore them. There are none yet, the
 * section is where Android-specific conditions (WorkManager's network request, for example) go.
 */
class AndroidConstraints internal constructor() {
    override fun equals(other: Any?) = other is AndroidConstraints

    override fun hashCode() = 0

    override fun toString() = "AndroidConstraints()"
}

@DslMarker
annotation class ConstraintsDsl

/**
 * Builds [Constraints]:
 *
 * ```
 * constraints {
 *     requiresNetwork = true
 *     android { … }
 * }
 * ```
 */
fun constraints(block: ConstraintsBuilder.() -> Unit): Constraints = ConstraintsBuilder().apply(block).build()

@ConstraintsDsl
class ConstraintsBuilder internal constructor() {

    /** See [Constraints.requiresNetwork]. */
    var requiresNetwork: Boolean = false

    /** See [Constraints.requiresDeviceIdle]. */
    var requiresDeviceIdle: Boolean = false

    private val android = AndroidConstraintsBuilder()

    /** Options that apply on Android only, see [AndroidConstraints]. Calling it again adds to what is set. */
    fun android(block: AndroidConstraintsBuilder.() -> Unit) {
        android.apply(block)
    }

    internal fun build() = Constraints(
        requiresNetwork = requiresNetwork,
        requiresDeviceIdle = requiresDeviceIdle,
        android = android.build(),
    )
}

@ConstraintsDsl
class AndroidConstraintsBuilder internal constructor() {
    internal fun build() = AndroidConstraints()
}
