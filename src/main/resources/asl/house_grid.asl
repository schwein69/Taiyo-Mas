grid_status(connected).
active_mode(balanced).
current_weather(unknown).

loads(connected).
car(charging).
battery(ok).

/* =========================================================
   GESTIONE BLACKOUT/RIPRISTINO RETE ESTERNA (Planner STRIPS)
   ========================================================= */

+blackout_active
    <-  -+grid_status(blackout);
        .print("[HOUSE_GRID] ALLARME: Rilevato Blackout della rete elettrica esterna");
        .print("[HOUSE_GRID] Chiedo al Planner STRIPS come mettere il sistema in sicurezza...");

        planning.CalculatePlan("house_grid",
            ["grid_offline", "loads_connected", "car_charging", "battery_ok"],
            ["system_safe"],
            Plan);

        .print("[HOUSE_GRID] Piano calcolato dal Planner: ", Plan);

        !execute_plan(Plan);

        -+loads(disconnected);
        -+car(paused);
        .broadcast(tell, grid_status(blackout)).

+grid_connected
    <-  ?grid_status(S);
        if (S == blackout) {
            -+grid_status(connected);
            .print("[HOUSE_GRID] INFO: Rete elettrica ripristinata.");
            .print("[HOUSE_GRID] Chiedo al Planner STRIPS come ripristinare i servizi...");

            planning.CalculatePlan("house_grid",
                ["grid_connected", "loads_disconnected", "car_paused", "battery_ok"],
                ["loads_connected", "car_charging"],
                Plan);

            .print("[HOUSE_GRID] Piano di ripristino calcolato: ", Plan);
            !execute_plan(Plan);

            -+loads(connected);
            -+car(charging);
            .broadcast(tell, grid_status(connected));
        }.


+overload_risk : car(charging)
    <-  .print("[HOUSE_GRID] ATTENZIONE: Rilevato Sovraccarico");
        .print("[HOUSE_GRID] Chiedo al Planner STRIPS come bilanciare il carico...");

        planning.CalculatePlan("house_grid",
            ["overload_risk", "car_charging"],
            ["load_balanced"],
            Plan);

        .print("[HOUSE_GRID] Piano calcolato: ", Plan);
        !execute_plan(Plan);

        -+car(throttled);
        .broadcast(tell, system_status(balanced)).

-overload_risk : car(throttled) & grid_status(connected) & battery(ok)
    <-  .print("[HOUSE_GRID] INFO: Rischio sovraccarico rientrato. Ripristino i carichi.");

        planning.CalculatePlan("house_grid",
            ["grid_connected", "ev_throttled", "battery_ok"],
            ["car_charging"],
            Plan);

        .print("[HOUSE_GRID] Piano di ripristino calcolato: ", Plan);
        !execute_plan(Plan);

        -+car(charging).


+battery_status(critical)[source(A)] : not battery(low)
    <-  -battery(_);
        +battery(low);
        .print("[HOUSE_GRID] L'agente ", A, " segnala batteria in stato CRITICO.").

+battery_status(ok)[source(A)] : not battery(ok)
    <-  -battery(_);
        +battery(ok);
        .print("[HOUSE_GRID] L'agente ", A, " segnala batteria tornata a livelli normali.");
        !do_action(reconnect_loads).

// RICEZIONE METEO


+weather_status(W)[source(weather)]
    <-  -weather_status(_)[source(weather)];
        if (not current_weather(W)) {
            -current_weather(_);
            +current_weather(W);
            if (W == night & battery(low) & car(charging)) {
                .print("[HOUSE_GRID] ATTENZIONE: È notte e la batteria è in stato critico!");
                .print("[HOUSE_GRID] Chiedo al Planner STRIPS come proteggere l'accumulo...");

                planning.CalculatePlan("house_grid",
                    ["night_time", "battery_low", "car_charging"],
                    ["battery_protected"],
                    Plan);

                .print("[HOUSE_GRID] Piano calcolato: ", Plan);
                !execute_plan(Plan);

                -+car(paused);
            };
        }.


+!execute_plan([]).

+!execute_plan([Action | Tail])
    <-  !do_action(Action);
        !execute_plan(Tail).

-!execute_plan(_)
    <-  .print("[HOUSE_GRID] ERRORE: esecuzione del piano fallita, nessuna azione applicata.").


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

+!do_action(throttle_ev_charging)
    <- .print("      -> [Hardware] Limito la ricarica dell'auto per evitare il sovraccarico");
       throttle_ev_charging.

+!do_action(suspend_ev_for_night)
    <- .print("      -> [Hardware] Blocco totalmente l'auto per non prosciugare la batteria di notte.");
       pause_ev_charging.

+!do_action(force_grid_charging)
    <- .print("      -> [Hardware] Abilito il prelievo forzato dalla rete per la ricarica auto.");
       force_grid_charging.

+!do_action(set_selling_mode)
    <- .print("      -> [Hardware] Comando il sistema per passare alla VENDITA TOTALE (Selling Mode).");
       set_selling_mode.

+!do_action(Other)
    <- .print("[HOUSE_GRID] AVVISO: azione '", Other, "' non gestita localmente, ignorata.").

+system_mode(balanced) : active_mode(M) & M \== balanced
    <-  -+active_mode(balanced);
        .print("[HOUSE_GRID] STRATEGIA: Passaggio a modalità BALANCED.");
        .broadcast(tell, operation_mode(balanced)).

+system_mode(direct) : active_mode(M) & M \== direct
    <-  -+active_mode(direct);
        .print("[HOUSE_GRID] STRATEGIA: Passaggio a modalità DIRECT.");
        .broadcast(tell, operation_mode(direct)).

+system_mode(selling) : active_mode(M) & M \== selling
    <-  -+active_mode(selling);
        .print("[HOUSE_GRID] STRATEGIA: Passaggio a modalità SELLING.");
        .broadcast(tell, operation_mode(selling)).


+!protect_battery[source(battery)] : car(charging)
    <-  .print("[HOUSE_GRID] Richiesta da battery: libero potenza staccando i carichi non essenziali, per favorire la ricarica dell'auto in corso.");
        !do_action(disconnect_loads).

+!protect_battery[source(battery)] : not car(charging)
    <-  .print("[HOUSE_GRID] Richiesta da battery ricevuta, ma l'auto non è in ricarica: stacco i carichi non è necessario. La batteria resta comunque in standby per conto suo.").

+!force_ev_charge[source(car)] : grid_status(connected)
    <-  .print("[HOUSE_GRID] L'auto è in stato critico: attivo la ricarica prioritaria forzata dalla rete.");
        !do_action(force_grid_charging).

+!force_ev_charge[source(car)] : not grid_status(connected)
    <-  .print("[HOUSE_GRID] L'auto è in stato critico ma la rete non è disponibile: impossibile forzare la ricarica.").

+!cancel_force_ev_charge[source(car)]
    <-  .print("[HOUSE_GRID] L'auto non è più in stato critico: ripristino la gestione normale della ricarica.");
        !do_action(resume_ev_charging).

+car_is_full[source(car)]
    <-  .print("[HOUSE_GRID] L'auto è carica. Attivo modalità di Vendita!");
        !do_action(set_selling_mode).