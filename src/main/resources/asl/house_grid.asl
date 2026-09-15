grid_status(connected).
active_mode(balanced).
current_weather(unknown).

loads(connected).
car(charging).
battery(ok).
priority_charge(inactive).


world_fact(grid_offline)           :- grid_status(blackout).
world_fact(grid_connected)         :- grid_status(connected).
world_fact(loads_disconnected)     :- loads(disconnected).
world_fact(loads_connected)        :- loads(connected).
world_fact(car_charging)           :- car(charging).
world_fact(ev_throttled)           :- car(throttled).
world_fact(battery_ok)             :- battery(ok).
world_fact(battery_low)            :- battery(low).
world_fact(overload_risk)          :- overload_risk.
world_fact(night_time)             :- current_weather(night).
world_fact(car_critical)           :- car(critical).
world_fact(car_recovered)          :- car(recovered).
world_fact(priority_charge_active) :- priority_charge(active).

+!build_world_state(State)
    <-  .findall(Fact, world_fact(Fact), State).

/* =========================================================
   CAR CHARGING STATUS SYNC
   ========================================================= */

+car_charging_status(charging)[source(car)] : not car(charging)
    <-  -car(_);
        +car(charging);
        .print("L'agente car conferma: ricarica in corso.").

+car_charging_status(paused)[source(car)] : not car(paused)
    <-  -car(_);
        +car(paused);
        .print("L'agente car conferma: ricarica sospesa.").

/* =========================================================
   BLACKOUT / GRID RESTORE
   ========================================================= */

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

+overload_risk : car(charging)
    <-  .print("ATTENZIONE: Rilevato Sovraccarico");
        !build_world_state(State);
        .print("Stato reale rilevato: ", State);
        planning.CalculatePlan("house_grid", State, ["load_balanced"], Plan);
        .print("Piano calcolato: ", Plan);
        !execute_plan(Plan);
        -car(_);
        +car(throttled).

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
   BATTERY PROTECTION
   ========================================================= */

+battery_status(ok)[source(A)] : not battery(ok)
    <-  -battery(_);
        +battery(ok);
        .print("L'agente ", A, " segnala batteria tornata a livelli normali.");
        !do_action(reconnect_loads).

/* =========================================================
   WEATHER
   ========================================================= */

+weather_status(W)[source(weather)]
    <-  -weather_status(_)[source(weather)];
        if (not current_weather(W)) {
            -current_weather(_);
            +current_weather(W);
            if (W == night & battery(low) & car(charging)) {
                .print("ATTENZIONE: È notte e la batteria è in stato critico!");
                !build_world_state(State);
                .print("Stato reale rilevato: ", State);
                planning.CalculatePlan("house_grid", State, ["battery_protected"], Plan);
                .print("Piano calcolato: ", Plan);
                !execute_plan(Plan);
                -car(_);
                +car(paused);
            };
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

+!do_action(suspend_ev_for_night)
    <- .print("      -> [Hardware] Blocco totalmente l'auto per non prosciugare la batteria di notte.");
       pause_ev_charging.

+!do_action(suspend_after_throttle)
    <- .print("      -> [Hardware] Blocco totalmente l'auto (già limitata) per proteggere la batteria.");
       pause_ev_charging.

+!do_action(grant_priority_charge)
    <- .print("      -> [Hardware] Concedo ricarica prioritaria forzata all'auto.");
       force_grid_charging.

+!do_action(defer_priority_charge)
    <- .print("      -> [Hardware] Rete assente: stacco i carichi per proteggere la batteria mentre l'auto attende.");
       disconnect_loads.

+!do_action(revoke_priority_charge)
    <- .print("      -> [Hardware] Auto non più critica: revoco la ricarica prioritaria.");
       resume_ev_charging.

+!do_action(assist_battery_protection)
    <- .print("      -> [Hardware] Stacco i carichi non essenziali per assistere la batteria (auto in carica).");
       disconnect_loads.

+!do_action(acknowledge_battery_protection)
    <- .print("Nessuna azione fisica necessaria: l'auto non sta caricando.").

+!do_action(set_selling_mode)
    <- .print("      -> [Hardware] Comando il sistema per passare alla VENDITA TOTALE (Selling Mode).");
       set_selling_mode.

+!do_action(Other)
    <- .print("AVVISO: azione '", Other, "' non gestita localmente, ignorata.").

/* =========================================================
   OPERATING MODE STRATEGIES
   ========================================================= */

+system_mode(balanced) : active_mode(M) & M \== balanced
    <-  -active_mode(_);
        +active_mode(balanced);
        .print("STRATEGIA: Passaggio a modalità BALANCED.");
        .broadcast(tell, operation_mode(balanced)).

+system_mode(direct) : active_mode(M) & M \== direct
    <-  -active_mode(_);
        +active_mode(direct);
        .print("STRATEGIA: Passaggio a modalità DIRECT.");
        .broadcast(tell, operation_mode(direct)).

+system_mode(selling) : active_mode(M) & M \== selling
    <-  -active_mode(_);
        +active_mode(selling);
        .print("STRATEGIA: Passaggio a modalità SELLING.");
        .broadcast(tell, operation_mode(selling)).

/* =========================================================
   REQUESTS FROM OTHER AGENTS
   ========================================================= */

+!protect_battery(Status)[source(battery)]
    <-  -battery(_);
        if (Status == critical) { +battery(low); } else { +battery(ok); };
        .print("Richiesta da battery (stato: ", Status, "): valuto lo stato reale per decidere...");
        !build_world_state(State);
        .print("Stato reale rilevato: ", State);
        if (car(charging)) {
            planning.CalculatePlan("house_grid", State, ["battery_assisted"], Plan);
        } else {
            planning.CalculatePlan("house_grid", State, ["battery_acknowledged"], Plan);
        };
        .print("Piano calcolato: ", Plan);
        !execute_plan(Plan).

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
        !do_action(set_selling_mode).