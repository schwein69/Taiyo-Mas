grid_status(connected).
battery_state(ok).
current_mode(balanced).

/* =========================
   GESTIONE STATO DI CARICA (SoC)
   ========================= */

+battery_soc(V) : V >= 20 & not battery_state(ok)
    <-  -+battery_state(ok);
        .print("[BATTERY] SoC attuale: ", V, "% - Livello sicuro.");
        .send(house_grid, tell, battery_status(ok));
        !do_action(battery_resume).

+battery_soc(V) : V < 20 & not battery_state(critical)
    <-  -+battery_state(critical);
        .print("[BATTERY] ALLARME: SoC critico (", V, "%)! Proteggo l'accumulo residuo.");
        .send(house_grid, tell, battery_status(critical));
        !do_action(battery_standby);
        .print("      [Richiesta] Chiedo a house_grid di ridurre i consumi in mia vece.");
        .send(house_grid, achieve, protect_battery).

+battery_soc(_)
    <-  true.

/* =========================
   GESTIONE DEL FLUSSO ENERGETICO
   ========================= */

+battery_flow(charging)    <- .print("[BATTERY] Flusso: IN CARICA.").
+battery_flow(discharging) <- .print("[BATTERY] Flusso: IN SCARICA.").
+battery_flow(idle)        <- .print("[BATTERY] Flusso: FERMO.").

/* =========================
   REAZIONE ALLA RETE
   ========================= */

+grid_status(blackout)[source(A)]
    <-  -+grid_status(blackout);
        .print("[BATTERY] Messaggio da ", A, ": BLACKOUT RILEVATO.");
        .print("[BATTERY] Entro in modalità STANDBY.");
        !do_action(battery_standby).

+grid_status(connected)[source(A)]
    <-  -+grid_status(connected);
        .print("[BATTERY] Messaggio da ", A, ": Rete ripristinata.");
        .print("[BATTERY] Ritorno operativa.");
        !do_action(battery_resume).

/* =========================
   REAZIONE ALLE STRATEGIE
   ========================= */

+operation_mode(direct)[source(house_grid)] : not current_mode(direct)
    <-  -+current_mode(direct);
        .print("[BATTERY] House Grid avvisa: modalità DIRECT. Entro in standby.");
        !do_action(battery_standby).

+operation_mode(balanced)[source(house_grid)] : not current_mode(balanced)
    <-  -+current_mode(balanced);
        .print("[BATTERY] House Grid avvisa: modalità BALANCED. Torno operativa.");
        !do_action(battery_resume).

+operation_mode(selling)[source(house_grid)] : not current_mode(selling)
    <-  -+current_mode(selling);
        .print("[BATTERY] House Grid avvisa: modalità SELLING. Pronta a scaricare verso la rete.");
        !do_action(battery_resume).

/* =========================
   AZIONI HARDWARE LOCALI
   ========================= */

+!do_action(battery_standby)
    <-  .print("      -> [Hardware] Batteria in STANDBY.");
        battery_standby.

+!do_action(battery_resume)
    <-  .print("      -> [Hardware] Batteria operativa .");
        battery_resume.

+!do_action(Other)
    <-  .print("[BATTERY] AVVISO: azione '", Other, "' non gestita localmente, ignorata.").