grid_status(connected).
battery_state(ok).
current_mode(balanced).

// ===== State of Charge management =====

+battery_soc(V) : V >= 20 & not battery_state(ok)
    <-  -battery_state(_);
        +battery_state(ok);
        .print("SoC attuale: ", V, "% - Livello sicuro.");
        .send(house_grid, tell, battery_status(ok));
        !do_action(battery_resume).

+battery_soc(V) : V < 20 & not battery_state(critical)
    <-  -battery_state(_);
        +battery_state(critical);
        .print("ALLARME: SoC critico (", V, "%)! Proteggo l'accumulo residuo.");
        !do_action(battery_standby).

+battery_soc(_)
    <-  true.

+battery_flow(charging)    <- .print("Flusso: IN CARICA.").
+battery_flow(discharging) <- .print("Flusso: IN SCARICA.").
+battery_flow(idle)        <- .print("Flusso: FERMO.").


// ===== Grid status updates from other agents =====

+grid_status(G)[source(A)]
    <-  -grid_status(_)[source(A)];
        if (not grid_status(G)) {
            -grid_status(_);
            +grid_status(G);
            if (G == blackout) {
                .print("Messaggio da ", A, ": BLACKOUT RILEVATO.");
                .print("Entro in modalità STANDBY.");
                !do_action(battery_standby);
            } else {
                .print("Messaggio da ", A, ": Rete ripristinata.");
                .print("Ritorno operativa.");
                !do_action(battery_resume);
            };
        }.


// ===== Operating mode updates from house_grid =====

+operation_mode(M)[source(house_grid)]
    <-  -operation_mode(_)[source(house_grid)];
        if (not current_mode(M)) {
            -current_mode(_);
            +current_mode(M);
            if (M == selling) {
                .print("House Grid avvisa: modalità SELLING. Bypasso l'accumulo: solo il PV va in rete.");
                !do_action(battery_bypass);
            } elif (M == balanced) {
                .print("House Grid avvisa: modalità BALANCED. Opero normalmente.");
                !do_action(battery_resume);
            } elif (M == eco) {
                .print("House Grid avvisa: modalità ECO. Priorità all'autoconsumo, opero normalmente.");
                !do_action(battery_resume);
            };
        }.


// ===== Hardware actions =====

+!do_action(battery_standby)
    <-  .print("Batteria in STANDBY.");
        battery_standby.

+!do_action(battery_resume)
    <-  .print("Batteria operativa (RESUME).");
        battery_resume.

+!do_action(battery_bypass)
    <-  .print("Batteria bypassata (nessuna carica/scarica).");
        battery_bypass.

+!do_action(Other)
    <-  .print("AVVISO: azione '", Other, "' non gestita localmente, ignorata.").