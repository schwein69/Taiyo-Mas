package planning.domain

import planning.Proposition
import planning.StripsAction

object HouseGridDomain {
    val actions = setOf(

        // ============ BLACKOUT ============

        StripsAction(
            name = "disconnect_loads",
            preconditions = setOf(Proposition("grid_offline"), Proposition("loads_connected")),
            addEffects = setOf(Proposition("loads_disconnected"), Proposition("house_safe")),
            deleteEffects = setOf(Proposition("loads_connected"))
        ),

        StripsAction(
            name = "pause_ev_charging",
            preconditions = setOf(Proposition("grid_offline"), Proposition("car_charging")),
            addEffects = setOf(Proposition("car_paused"), Proposition("ev_safe")),
            deleteEffects = setOf(Proposition("car_charging"))
        ),

        StripsAction(
            name = "activate_island_mode",
            preconditions = setOf(
                Proposition("grid_offline"),
                Proposition("house_safe"),
                Proposition("ev_safe"),
                Proposition("battery_ok")
            ),
            addEffects = setOf(Proposition("system_safe")),
            deleteEffects = emptySet()
        ),

        StripsAction(
            name = "activate_island_mode_low_battery",
            preconditions = setOf(
                Proposition("grid_offline"),
                Proposition("house_safe"),
                Proposition("ev_safe"),
                Proposition("battery_low")
            ),
            addEffects = setOf(Proposition("system_safe")),
            deleteEffects = emptySet()
        ),

        // ============ OVERLOAD / BAD WEATHER ============

        StripsAction(
            name = "throttle_ev_charging",
            preconditions = setOf(Proposition("overload_risk"), Proposition("car_charging")),
            addEffects = setOf(Proposition("ev_throttled"), Proposition("load_balanced")),
            deleteEffects = setOf(Proposition("overload_risk"), Proposition("car_charging"))
        ),

        // ============ NIGHT WITH LOW BATTERY ============

        StripsAction(
            name = "suspend_ev_for_night",
            preconditions = setOf(Proposition("night_time"), Proposition("battery_low"), Proposition("car_charging")),
            addEffects = setOf(Proposition("battery_protected"), Proposition("ev_paused")),
            deleteEffects = setOf(Proposition("car_charging"))
        ),

        StripsAction(
            name = "suspend_after_throttle",
            preconditions = setOf(Proposition("night_time"), Proposition("battery_low"), Proposition("ev_throttled")),
            addEffects = setOf(Proposition("battery_protected"), Proposition("ev_paused")),
            deleteEffects = setOf(Proposition("ev_throttled"))
        ),

        // ============ CAR CRITICAL-CHARGE REQUEST ============

        StripsAction(
            name = "grant_priority_charge",
            preconditions = setOf(Proposition("car_critical"), Proposition("grid_connected")),
            addEffects = setOf(Proposition("priority_charge_active"), Proposition("car_helped")),
            deleteEffects = setOf(Proposition("car_critical"))
        ),

        StripsAction(
            name = "defer_priority_charge",
            preconditions = setOf(
                Proposition("car_critical"),
                Proposition("grid_offline"),
                Proposition("loads_connected")
            ),
            addEffects = setOf(Proposition("loads_disconnected"), Proposition("charge_deferred")),
            deleteEffects = setOf(Proposition("loads_connected"))
        ),

        StripsAction(
            name = "revoke_priority_charge",
            preconditions = setOf(Proposition("priority_charge_active"), Proposition("car_recovered")),
            addEffects = setOf(Proposition("car_charging")),
            deleteEffects = setOf(Proposition("priority_charge_active"))
        ),

        // ============ HOUSE BATTERY PROTECTION ============

        StripsAction(
            name = "assist_battery_protection",
            preconditions = setOf(Proposition("battery_low"), Proposition("car_charging"), Proposition("loads_connected")),
            addEffects = setOf(Proposition("loads_disconnected"), Proposition("battery_assisted")),
            deleteEffects = setOf(Proposition("loads_connected"))
        ),

        StripsAction(
            name = "acknowledge_battery_protection",
            preconditions = setOf(Proposition("battery_low")),
            addEffects = setOf(Proposition("battery_acknowledged")),
            deleteEffects = emptySet()
        ),

        // ============ RESTORE ============

        StripsAction(
            name = "reconnect_loads",
            preconditions = setOf(Proposition("grid_connected"), Proposition("loads_disconnected")),
            addEffects = setOf(Proposition("loads_connected")),
            deleteEffects = setOf(Proposition("loads_disconnected"))
        ),

        StripsAction(
            name = "resume_ev_charging",
            preconditions = setOf(Proposition("grid_connected"), Proposition("battery_ok")),
            addEffects = setOf(Proposition("car_charging")),
            deleteEffects = setOf(Proposition("car_paused"), Proposition("ev_throttled"))
        )
    )
}