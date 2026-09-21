package planning.plan

import planning.Proposition
import planning.StripsAction

object HouseGridPlan {
    val actions = setOf(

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
            name = "acknowledge_ev_already_safe",
            preconditions = setOf(Proposition("grid_offline"), Proposition("car_not_charging")),
            addEffects = setOf(Proposition("ev_safe")),
            deleteEffects = emptySet()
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

        StripsAction(
            name = "throttle_ev_charging",
            preconditions = setOf(Proposition("overload_risk"), Proposition("car_charging")),
            addEffects = setOf(Proposition("ev_throttled"), Proposition("load_balanced")),
            deleteEffects = setOf(Proposition("overload_risk"), Proposition("car_charging"))
        ),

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
            name = "acknowledge_charge_already_deferred",
            preconditions = setOf(Proposition("car_critical"), Proposition("grid_offline"), Proposition("loads_disconnected")),
            addEffects = setOf(Proposition("charge_deferred")),
            deleteEffects = emptySet()
        ),

        StripsAction(
            name = "revoke_priority_charge",
            preconditions = setOf(Proposition("priority_charge_active"), Proposition("car_recovered")),
            addEffects = setOf(Proposition("car_charging")),
            deleteEffects = setOf(Proposition("priority_charge_active"))
        ),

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
        ),

        StripsAction(
            name = "select_selling_mode",
            preconditions = setOf(Proposition("car_not_charging"), Proposition("battery_high")),
            addEffects = setOf(Proposition("preferred_mode_selling")),
            deleteEffects = emptySet()
        ),

        StripsAction(
            name = "select_eco_mode_weather",
            preconditions = setOf(Proposition("bad_weather")),
            addEffects = setOf(Proposition("preferred_mode_eco")),
            deleteEffects = emptySet()
        ),

        StripsAction(
            name = "select_eco_mode_night",
            preconditions = setOf(Proposition("night_time")),
            addEffects = setOf(Proposition("preferred_mode_eco")),
            deleteEffects = emptySet()
        ),

        StripsAction(
            name = "select_balanced_mode",
            preconditions = emptySet(),
            addEffects = setOf(Proposition("preferred_mode_balanced")),
            deleteEffects = emptySet()
        )
    )
}