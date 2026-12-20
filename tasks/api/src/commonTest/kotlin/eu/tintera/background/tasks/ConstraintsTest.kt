package eu.tintera.background.tasks

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

class ConstraintsTest {

    @Test
    fun emptyBuilderRequiresNothing() {
        val constraints = constraints { }

        assertFalse(constraints.requiresNetwork)
        assertFalse(constraints.requiresDeviceIdle)
        assertEquals(Constraints.EMPTY, constraints)
    }

    @Test
    fun builderSetsEachOption() {
        val constraints = constraints {
            requiresNetwork = true
            requiresDeviceIdle = true
        }

        assertTrue(constraints.requiresNetwork)
        assertTrue(constraints.requiresDeviceIdle)
    }

    // Constraints is no longer a data class, so equality is written by hand and has to cover every property.
    @Test
    fun equalityFollowsTheValues() {
        assertEquals(Constraints.NETWORK_REQUIRED, constraints { requiresNetwork = true })
        assertEquals(Constraints.NETWORK_REQUIRED.hashCode(), constraints { requiresNetwork = true }.hashCode())
        assertNotEquals(Constraints.NETWORK_REQUIRED, constraints { requiresDeviceIdle = true })
        assertNotEquals(
            constraints { requiresNetwork = true },
            constraints {
                requiresNetwork = true
                requiresDeviceIdle = true
            },
        )
    }

    @Test
    fun androidSectionIsPartOfEquality() {
        val unvalidated = constraints {
            requiresNetwork = true
            android { allowsUnvalidatedNetwork = true }
        }

        assertTrue(unvalidated.android.allowsUnvalidatedNetwork)
        assertTrue(unvalidated.requiresNetwork)
        assertNotEquals(Constraints.NETWORK_REQUIRED, unvalidated)
        assertFalse(Constraints.NETWORK_REQUIRED.android.allowsUnvalidatedNetwork)
    }

    @Test
    fun androidSectionAddsUp() {
        val constraints = constraints {
            android { allowsUnvalidatedNetwork = true }
            android { }
        }

        assertTrue(constraints.android.allowsUnvalidatedNetwork)
    }
}
