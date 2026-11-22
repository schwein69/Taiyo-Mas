car_state(disconnected).
charge_level(ok).
grid_status(connected).
current_mode(balanced).

!keep_deciding_trips.

+!keep_deciding_trips
    <-  .wait(4000);
        ?tripDecisionChance(R);
        if (car_state(disconnected)) {
            if (car_soc(V) & V > 20 & R < 0.10) {
                trip_requested;
            } elif (R < 0.30) {
                plug_in_car;
            };
        } elif (car_state(connected) & R < 0.05) {
            .print("Decido di partire per un viaggio, interrompendo la ricarica in corso.");
            trip_requested;
        };
        !keep_deciding_trips.

tripDecisionChance(R) :- .random(R).

// ===== Physical plug state and charging goal =====

+car_plugged_in : not car_state(connected)
    <-  -car_state(_);
        +car_state(connected);
        .print("Auto collegata alla presa domestica.");
        !check_charging.

+car_plugged_in : car_state(connected)
    <-  true.

+car_unplugged : not car_state(disconnected)
    <-  -car_state(_);
        +car_state(disconnected);
        .print("Auto scollegata.");
        !do_action(reset_ev_override);
        .send(house_grid, tell, car_charging_status(paused));
        if (trip_requested) {
            .print("Viaggio in sospeso rilevato: avvio ora che l'auto è scollegata.");
            !do_action(simulate_trip);
        }.

+car_unplugged : car_state(disconnected)
    <-  true.


// ===== Trip request =====
// A trip can now start whether the car is plugged in or not. If it's
// plugged in and charging, this interrupts charging immediately
// (unplug), regardless of current SoC — leaving early is a normal
// thing a driver does, not tied to the 80% "charge complete" threshold.

+trip_requested : car_state(disconnected)
    <-  .print("Richiesta di viaggio ricevuta. Avvio simulazione del percorso...");
        !do_action(simulate_trip).

+trip_requested : car_state(connected)
    <-  .print("Richiesta di viaggio ricevuta: interrompo la ricarica per partire.");
        !do_action(stop_charging);
        !do_action(unplug_car_for_trip).


// ===== Battery level thresholds: critical < 15% | low 15-79% | ok >= 80% =====

+car_soc(V) : V < 15 & not charge_level(critical)
    <-  -charge_level(_);
        +charge_level(critical);
        .print("ALLARME: SoC critico (", V, "%)! Richiedo ricarica prioritaria forzata.");
        .send(house_grid, achieve, force_ev_charge).

+car_soc(V) : V >= 15 & V < 80 & not charge_level(low)
    <-  -charge_level(_);
        +charge_level(low);
        .print("Livello batteria auto al ", V, "%. Necessaria ricarica.");
        .send(house_grid, achieve, cancel_force_ev_charge);
        !check_charging.

+car_soc(V) : V >= 80 & not charge_level(ok)
    <-  -charge_level(_);
        +charge_level(ok);
        .print("Livello batteria auto al ", V, "%. Ricarica completata.");
        .send(house_grid, achieve, cancel_force_ev_charge);
        !do_action(stop_charging);
        !do_action(unplug_car);
        .send(house_grid, tell, car_is_full).

+car_soc(V)
    <-  true.


// ===== Reactions to other agents' messages =====

+grid_status(G)[source(A)]
    <-  -grid_status(_)[source(A)];
        if (not grid_status(G)) {
            -grid_status(_);
            +grid_status(G);
            if (G == blackout) {
                .print("Messaggio da ", A, ": BLACKOUT RILEVATO!");
                .print("Sospendo immediatamente la ricarica.");
                !do_action(stop_charging);
            } else {
                .print("Messaggio da ", A, ": Rete ripristinata.");
                !check_charging;
            };
        }.

+operation_mode(M)[source(house_grid)]
    <-  -operation_mode(_)[source(house_grid)];
        if (not current_mode(M)) {
            -current_mode(_);
            +current_mode(M);
            if (M == selling) {
                .print("House Grid avvisa: modalità SELLING.");
                .print("Metto in pausa la ricarica per favorire la vendita del solare in rete.");
                !do_action(stop_charging);
            } elif (M == eco) {
                .print("House Grid avvisa: modalità ECO. Ricarica solo da PV/batteria disponibile.");
                !check_charging;
            } elif (M == balanced) {
                .print("House Grid avvisa: modalità BALANCED. Riprendo la normale gestione.");
                !check_charging;
            };
        }.


// ===== Internal decision logic =====

+!check_charging : car_soc(_) & charge_level(V) & V \== low
    <- .print("Nessuna ricarica necessaria: SoC non nella fascia che la richiede.").

+!check_charging : car_soc(_) & charge_level(low) & not grid_status(connected)
    <- .print("Ricarica non possibile: rete non disponibile in questo momento.").

+!check_charging : car_soc(_) & charge_level(low) & grid_status(connected) & current_mode(selling)
    <- .print("Ricarica sospesa: modalità SELLING attiva, priorità alla vendita del solare.").

+!check_charging : car_soc(_) & charge_level(low) & grid_status(connected) & current_mode(M) & M \== selling
    <- .print("Avvio la ricarica intelligente.");
       !do_action(start_charging).

+!check_charging
    <-  true.


// ===== Hardware actions =====

+!do_action(start_charging)
    <- .print("[Hardware] Attivazione ricarica auto");
       resume_ev_charging;
       .send(house_grid, tell, car_charging_status(charging)).

+!do_action(stop_charging)
    <- .print("[Hardware] Sospensione ricarica auto");
       pause_ev_charging;
       .send(house_grid, tell, car_charging_status(paused)).

+!do_action(unplug_car)
    <- .print("[Hardware] Scollegamento automatico dell'auto (ricarica all'80% completata)");
       unplug_car.

+!do_action(unplug_car_for_trip)
    <- .print("Scollegamento anticipato: l'auto parte per un viaggio.");
       unplug_car.

+!do_action(simulate_trip)
    <- .print("[Hardware] Simulazione viaggio in corso, consumo batteria auto.");
       simulate_trip.

+!do_action(reset_ev_override)
    <- .print("[Hardware] Nessuna auto collegata: reset stato ricarica.");
       reset_ev_override.