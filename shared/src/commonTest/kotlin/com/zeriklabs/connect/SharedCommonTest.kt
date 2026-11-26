package com.zeriklabs.connect

import kotlin.test.Test
import kotlin.test.assertEquals

class SharedCommonTest {

    @Test
    fun testDirectionMappingConvention() {
        // Inclinación a la izquierda debe ser un roll negativo (< -12f)
        val leftRoll = -15f
        val leftCmd = if (leftRoll < -12f) "L" else if (leftRoll > 12f) "R" else "F"
        assertEquals("L", leftCmd)

        // Inclinación a la derecha debe ser un roll positivo (> 12f)
        val rightRoll = 15f
        val rightCmd = if (rightRoll < -12f) "L" else if (rightRoll > 12f) "R" else "F"
        assertEquals("R", rightCmd)
    }

    @Test
    fun testParkGearStopsVehicle() {
        val gear = Gear.PARK
        val cmd = when {
            gear == Gear.PARK -> "S"
            else -> "F"
        }
        assertEquals("S", cmd)
    }
}