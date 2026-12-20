package eu.tintera.background.tasks.android

import androidx.work.NetworkType
import eu.tintera.background.tasks.Constraints
import eu.tintera.background.tasks.constraints
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * The invariant under test is a regression: device idle used to imply a network connection, so a
 * purely local idle task never ran offline. Each constraint has to stand on its own.
 */
class ConstraintsMappingTest {

    @Test
    fun noConstraintsRequireNothing() {
        val work = Constraints.EMPTY.toWorkConstraints()

        assertEquals(NetworkType.NOT_REQUIRED, work.requiredNetworkType)
        assertFalse(work.requiresDeviceIdle())
    }

    @Test
    fun deviceIdleDoesNotRequireNetwork() {
        val work = constraints { requiresDeviceIdle = true }.toWorkConstraints()

        assertEquals(NetworkType.NOT_REQUIRED, work.requiredNetworkType)
        assertTrue(work.requiresDeviceIdle())
    }

    @Test
    fun networkDoesNotRequireDeviceIdle() {
        val work = constraints { requiresNetwork = true }.toWorkConstraints()

        assertEquals(NetworkType.CONNECTED, work.requiredNetworkType)
        assertFalse(work.requiresDeviceIdle())
    }

    @Test
    fun bothConstraintsApplyTogether() {
        val work = constraints {
            requiresNetwork = true
            requiresDeviceIdle = true
        }.toWorkConstraints()

        assertEquals(NetworkType.CONNECTED, work.requiredNetworkType)
        assertTrue(work.requiresDeviceIdle())
    }

    // The unvalidated mapping itself needs `NetworkRequest`, which host tests cannot build; the decision that
    // leads to it is tested here instead.

    @Test
    fun networkIsValidatedByDefault() {
        assertEquals(NetworkConstraint.Validated, Constraints.NETWORK_REQUIRED.networkConstraint())
    }

    @Test
    fun unvalidatedNetworkIsAllowedOnRequest() {
        val constraints = constraints {
            requiresNetwork = true
            android { allowsUnvalidatedNetwork = true }
        }

        assertEquals(NetworkConstraint.Unvalidated, constraints.networkConstraint())
    }

    @Test
    fun allowingUnvalidatedNetworkDoesNotRequireNetwork() {
        val constraints = constraints {
            android { allowsUnvalidatedNetwork = true }
        }

        assertEquals(NetworkConstraint.NotRequired, constraints.networkConstraint())
        assertEquals(NetworkType.NOT_REQUIRED, constraints.toWorkConstraints().requiredNetworkType)
    }
}
