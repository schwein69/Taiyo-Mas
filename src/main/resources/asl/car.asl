car_state(disconnected).
charge_level(ok).
grid_status(connected).
current_mode(balanced).

// GESTIONE COLLEGAMENTO FISICO E BATTERIA (SoC)

+car_plugged_in : not car_state(connected)
    <-  -car_state(_);
        +car_state(connected);
        .print("[CAR] Auto collegata alla presa domestica.");
        !check_charging.

+car_plugged_in : car_state(connected)
    <-  true.

+car_unplugged : not car_state(disconnected)
    <-  -car_state(_);
        +car_state(disconnected);
        .print("[CAR] Auto scollegata.");
        !do_action(reset_ev_override);
        if (trip_requested) {
            .print("[CAR] Viaggio in sospeso rilevato: avvio ora che l'auto è scollegata.");
            !do_action(simulate_trip);
        }.

+car_unplugged : car_state(disconnected)
    <-  true.


// GESTIONE RICHIESTA DI VIAGGIO DALLA GUI

+trip_requested : car_state(disconnected)
    <-  .print("[CAR] Richiesta di viaggio ricevuta. Avvio simulazione del percorso...");
        !do_action(simulate_trip).

+trip_requested : car_state(connected)
    <-  .print("[CAR] Richiesta di viaggio rifiutata: l'auto è ancora collegata alla presa. Scollegala prima di partire.").


// Gestione Livello Batteria (tre soglie: critical < 15% | low 15-79% | ok >= 80%)

+car_soc(V) : V < 15 & not charge_level(critical)
    <-  -charge_level(_);
        +charge_level(critical);
        .print("[CAR] ALLARME: SoC critico (", V, "%)! Richiedo ricarica prioritaria forzata.");
        .send(house_grid, achieve, force_ev_charge).

+car_soc(V) : V >= 15 & V < 80 & not charge_level(low)
    <-  -charge_level(_);
        +charge_level(low);
        .print("[CAR] Livello batteria auto al ", V, "%. Necessaria ricarica.");
        .send(house_grid, achieve, cancel_force_ev_charge);
        !check_charging.

+car_soc(V) : V >= 80 & not charge_level(ok)
    <-  -charge_level(_);
        +charge_level(ok);
        .print("[CAR] Livello batteria auto al ", V, "%. Ricarica completata.");
        .send(house_grid, achieve, cancel_force_ev_charge);
        !do_action(stop_charging);
        !do_action(unplug_car);
        .send(house_grid, tell, car_is_full).

+car_soc(V)
    <-  true.


// REAZIONE ALLE INFORMAZIONI DEGLI AGENTI

+grid_status(G)[source(A)]
    <-  -grid_status(_)[source(A)];
        if (not grid_status(G)) {
            -grid_status(_);
            +grid_status(G);
            if (G == blackout) {
                .print("[CAR] Messaggio da ", A, ": BLACKOUT RILEVATO!");
                .print("[CAR] Sospendo immediatamente la ricarica.");
                !do_action(stop_charging);
            } else {
                .print("[CAR] Messaggio da ", A, ": Rete ripristinata.");
                !check_charging;
            };
        }.

+operation_mode(M)[source(house_grid)]
    <-  -operation_mode(_)[source(house_grid)];
        if (not current_mode(M)) {
            -current_mode(_);
            +current_mode(M);
            if (M == selling) {
                .print("[CAR] House Grid avvisa: modalità SELLING.");
                .print("[CAR] Metto in pausa la ricarica per favorire la vendita del solare in rete.");
                !do_action(stop_charging);
            } elif (M == direct) {
                .print("[CAR] House Grid avvisa: modalità DIRECT.");
                !do_action(stop_charging);
            } elif (M == balanced) {
                .print("[CAR] House Grid avvisa: modalità BALANCED. Riprendo la normale gestione.");
                !check_charging;
            };
        }.


// LOGICA DI DECISIONE INTERNA

+!check_charging : charge_level(low) & grid_status(connected) & current_mode(M) & M \== selling & M \== direct & car_soc(_)
    <- .print("[CAR] Avvio la ricarica intelligente.");
       !do_action(start_charging).

+!check_charging
    <- .print("[CAR] Condizioni non adatte alla ricarica in questo momento.").


// AZIONI HARDWARE

+!do_action(start_charging)
    <- .print("      -> [Hardware] Attivazione ricarica auto");
       resume_ev_charging.

+!do_action(stop_charging)
    <- .print("      -> [Hardware] Sospensione ricarica auto");
       pause_ev_charging.

+!do_action(unplug_car)
    <- .print("      -> [Hardware] Scollegamento automatico dell'auto (ricarica all'80% completata)");
       unplug_car.

+!do_action(simulate_trip)
    <- .print("      -> [Hardware] Simulazione viaggio in corso, consumo batteria auto.");
       simulate_trip.

+!do_action(reset_ev_override)
    <- .print("      -> [Hardware] Nessuna auto collegata: reset stato ricarica.");
       reset_ev_override.