grid_status(connected).
active_mode(balanced).
current_weather(unknown).

loads(connected).
car(paused).
battery(ok).
priority_charge(inactive).
last_evaluated_mode(none).

!evaluate_system_mode.
!keep_monitoring_grid.

+!keep_monitoring_grid
    <-  .wait(6000);
        ?blackoutDecisionChance(R);
        if (grid_status(connected) & R < 0.05 & not battery(critical)) {
            trigger_blackout;
        } elif (grid_status(blackout) & R < 0.4) {
            resolve_blackout;
        };
        !keep_monitoring_grid.

blackoutDecisionChance(R) :- .random(R).


world_fact(grid_offline)           :- grid_status(blackout).
world_fact(grid_connected)         :- grid_status(connected).
world_fact(loads_disconnected)     :- loads(disconnected).
world_fact(loads_connected)        :- loads(connected).
world_fact(car_charging)           :- car(charging).
world_fact(car_not_charging)       :- not car(charging).
world_fact(ev_throttled)           :- car(throttled).
world_fact(battery_ok)             :- battery(ok).
world_fact(battery_ok)             :- battery(high).
world_fact(battery_low)            :- battery(critical).
world_fact(battery_high)           :- battery(high).
world_fact(overload_risk)          :- overload_risk.
world_fact(night_time)             :- current_weather(night).
world_fact(bad_weather)            :- current_weather(rainy).
world_fact(bad_weather)            :- current_weather(foggy).
world_fact(car_critical)           :- car(critical).
world_fact(car_recovered)          :- car(recovered).
world_fact(priority_charge_active) :- priority_charge(active).

+!build_world_state(State)
    <-  .findall(Fact, world_fact(Fact), State).

/* =========================================================
   SYSTEM MODE SELECTION
   ========================================================= */

@[atomic]
+!evaluate_system_mode
    <-  !build_world_state(State);
        if (car(charging)) {
            if (.member(bad_weather, State) | .member(night_time, State)) {
                Goal = "preferred_mode_eco";
                DesiredMode = eco;
            } else {
                Goal = "preferred_mode_balanced";
                DesiredMode = balanced;
            };
        } else {
            if (battery(high)) {
                Goal = "preferred_mode_selling";
                DesiredMode = selling;
            } elif (.member(bad_weather, State)) {
                Goal = "preferred_mode_eco";
                DesiredMode = eco;
            } elif (.member(night_time, State)) {
                Goal = "preferred_mode_eco";
                DesiredMode = eco;
            } else {
                Goal = "preferred_mode_balanced";
                DesiredMode = balanced;
            };
        };
        if (not last_evaluated_mode(DesiredMode)) {
            -last_evaluated_mode(_);
            +last_evaluated_mode(DesiredMode);
            .print("Modalità preferita determinata: ", DesiredMode);
            planning.CalculatePlan("house_grid", State, [Goal], Plan);
            .print("Piano modalità calcolato: ", Plan);
            !execute_plan(Plan);
        }.

/* =========================================================
   CAR CHARGING STATUS SYNC
   ========================================================= */

+car_charging_status(charging)[source(car)] : not car(charging)
    <-  -car(_);
        +car(charging);
        .print("L'agente car conferma: ricarica in corso.");
        !evaluate_system_mode.

+car_charging_status(paused)[source(car)] : not car(paused)
    <-  -car(_);
        +car(paused);
        .print("L'agente car conferma: ricarica sospesa.");
        !evaluate_system_mode.

/* =========================================================
   BLACKOUT / GRID RESTORE
   ========================================================= */

@[atomic]
+blackout_active
    <-  -+grid_status(blackout);
        .print("ALLARME: Rilevato Blackout della rete elettrica esterna");
        !build_world_state(State);
        .print("Stato reale rilevato: ", State);
        planning.CalculatePlan("house_grid", State, ["system_safe"], Plan);
        .print("Piano calcolato dal Planner: ", Plan);
        !execute_plan(Plan);
        -loads(_);
        +loads(disconnected);
        -car(_);
        +car(paused);
        .broadcast(tell, grid_status(blackout)).

@[atomic]
+grid_connected
    <-  ?grid_status(S);
        if (S == blackout) {
            -+grid_status(connected);
            .print("INFO: Rete elettrica ripristinata.");
            !build_world_state(State);
            .print("Stato reale rilevato: ", State);
            planning.CalculatePlan("house_grid", State, ["loads_connected", "car_charging"], Plan);
            .print("Piano di ripristino calcolato: ", Plan);
            !execute_plan(Plan);
            -loads(_);
            +loads(connected);
            -car(_);
            +car(charging);
            .broadcast(tell, grid_status(connected));
        }.

/* =========================================================
   OVERLOAD RISK
   ========================================================= */

@[atomic]
+overload_risk : car(charging)
    <-  .print("ATTENZIONE: Rilevato Sovraccarico");
        !build_world_state(State);
        .print("Stato reale rilevato: ", State);
        planning.CalculatePlan("house_grid", State, ["load_balanced"], Plan);
        .print("Piano calcolato: ", Plan);
        !execute_plan(Plan);
        -car(_);
        +car(throttled).

@[atomic]
-overload_risk : car(throttled) & grid_status(connected) & battery(ok)
    <-  .print("INFO: Rischio sovraccarico rientrato. Ripristino i carichi.");
        !build_world_state(State);
        .print("Stato reale rilevato: ", State);
        planning.CalculatePlan("house_grid", State, ["car_charging"], Plan);
        .print("Piano di ripristino calcolato: ", Plan);
        !execute_plan(Plan);
        -car(_);
        +car(charging).

/* =========================================================
   BATTERY STATUS SYNC
   ========================================================= */

@[atomic]
+battery_status(S)[source(A)]
    <-  -battery_status(_)[source(A)];
        if (not battery(S)) {
            -battery(_);
            +battery(S);
            .print("L'agente ", A, " segnala batteria: ", S, ".");
            if (S \== critical) {
                !do_action(reconnect_loads);
            };
            !evaluate_system_mode;
        }.

/* =========================================================
   WEATHER
   ========================================================= */

+weather_status(W)[source(weather)]
    <-  -weather_status(_)[source(weather)];
        if (not current_weather(W)) {
            -current_weather(_);
            +current_weather(W);
            !evaluate_system_mode;
        }.

/* =========================================================
   PLAN EXECUTION
   ========================================================= */

+!execute_plan([]).

+!execute_plan([Action | Tail])
    <-  !do_action(Action);
        !execute_plan(Tail).

-!execute_plan(_)
    <-  .print("ERRORE: esecuzione del piano fallita, nessuna azione applicata.").

/* =========================================================
   HARDWARE ACTIONS
   ========================================================= */

+!do_action(disconnect_loads)
    <- .print("      -> [Hardware] Stacco i carichi non essenziali di casa.");
       disconnect_loads.

+!do_action(reconnect_loads)
    <- .print("      -> [Hardware] Riattacco i carichi domestici.");
       reconnect_loads.

+!do_action(pause_ev_charging)
    <- .print("      -> [Hardware] Sospendo la ricarica dell'auto elettrica per risparmiare energia.");
        pause_ev_charging.

+!do_action(resume_ev_charging)
    <- .print("      -> [Hardware] Riprendo la ricarica dell'auto elettrica.");
        resume_ev_charging.

+!do_action(activate_island_mode)
    <- .print("      -> [Hardware] Attivo Modalità a Isola. La casa è isolata e sicura.");
       activate_island_mode.

+!do_action(activate_island_mode_low_battery)
    <- .print("      -> [Hardware] Attivo Modalità a Isola (batteria già bassa, protetta separatamente).");
       activate_island_mode.

+!do_action(throttle_ev_charging)
    <- .print("      -> [Hardware] Limito la ricarica dell'auto per evitare il sovraccarico");
       throttle_ev_charging.

+!do_action(acknowledge_ev_already_safe)
    <- .print("Auto già non in carica: nessuna azione necessaria per la sua sicurezza.").

+!do_action(grant_priority_charge)
    <- .print("      -> [Hardware] Concedo ricarica prioritaria forzata all'auto.");
       force_grid_charging.

+!do_action(defer_priority_charge)
    <- .print("      -> [Hardware] Rete assente: stacco i carichi per proteggere la batteria mentre l'auto attende.");
       disconnect_loads.

+!do_action(acknowledge_charge_already_deferred)
    <- .print("Carichi già staccati: la richiesta dell'auto resta in attesa, nessuna azione ulteriore.").

+!do_action(revoke_priority_charge)
    <- .print("      -> [Hardware] Auto non più critica: revoco la ricarica prioritaria.");
       resume_ev_charging.

+!do_action(select_selling_mode)
    <- .print("      -> [Strategia] Seleziono modalità SELLING.");
       set_selling_mode.

+!do_action(select_eco_mode_weather)
    <- .print("      -> [Strategia] Seleziono modalità ECO (meteo avverso).");
       set_eco_mode.

+!do_action(select_eco_mode_night)
    <- .print("      -> [Strategia] Seleziono modalità ECO (notte).");
       set_eco_mode.

+!do_action(select_balanced_mode)
    <- .print("      -> [Strategia] Seleziono modalità BALANCED.");
       set_balanced_mode.

+!do_action(Other)
    <- .print("AVVISO: azione '", Other, "' non gestita localmente, ignorata.").

/* =========================================================
   OPERATING MODE LOOP-BACK
   ========================================================= */

+system_mode(balanced) : active_mode(M) & M \== balanced
    <-  -active_mode(_);
        +active_mode(balanced);
        .print("STRATEGIA CONFERMATA: BALANCED.");
        .broadcast(tell, operation_mode(balanced)).

+system_mode(eco) : active_mode(M) & M \== eco
    <-  -active_mode(_);
        +active_mode(eco);
        .print("STRATEGIA CONFERMATA: ECO.");
        .broadcast(tell, operation_mode(eco)).

+system_mode(selling) : active_mode(M) & M \== selling
    <-  -active_mode(_);
        +active_mode(selling);
        .print("STRATEGIA CONFERMATA: SELLING.");
        .broadcast(tell, operation_mode(selling)).

/* =========================================================
   REQUESTS FROM OTHER AGENTS
   ========================================================= */

@[atomic]
+!force_ev_charge[source(car)]
    <-  .print("L'auto è in stato critico: valuto lo stato reale...");
        -car(_);
        +car(critical);
        !build_world_state(State);
        .print("Stato reale rilevato: ", State);
        if (grid_status(connected)) {
            planning.CalculatePlan("house_grid", State, ["priority_charge_active"], Plan);
            !execute_plan(Plan);
            -priority_charge(_);
            +priority_charge(active);
        } else {
            planning.CalculatePlan("house_grid", State, ["charge_deferred"], Plan);
            !execute_plan(Plan);
        };
        .print("Piano calcolato: ", Plan).

@[atomic]
+!cancel_force_ev_charge[source(car)]
    <-  .print("L'auto non è più in stato critico.");
        -car(_);
        +car(recovered);
        if (priority_charge(active)) {
            !build_world_state(State);
            .print("Stato reale rilevato: ", State);
            planning.CalculatePlan("house_grid", State, ["car_charging"], Plan);
            .print("Piano calcolato: ", Plan);
            !execute_plan(Plan);
            -priority_charge(_);
            +priority_charge(inactive);
            -car(_);
            +car(charging);
        } else {
            .print("Nessuna ricarica prioritaria era attiva: nessuna revoca necessaria.");
            -car(_);
            +car(paused);
        }.

+car_is_full[source(car)]
    <-  .print("L'auto è carica. Attivo modalità di Vendita!");
        !evaluate_system_mode.