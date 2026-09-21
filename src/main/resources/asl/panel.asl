inverter_state(active).
current_weather(unknown).
current_routing(balanced).
panel_cleanliness(clean).

+weather(W)[source(weather)]
    <-  -weather(_)[source(weather)];
        if (not current_weather(W)) {
            -current_weather(_);
            +current_weather(W);
            .print("Rilevato cambio meteo: ", W);
            !evaluate_weather_impact;
            produce_power;
            .send(battery, tell, pv_updated);
        }.

// ===== Autonomous weather-driven decisions =====

+!evaluate_weather_impact : current_weather(night)
    <-  if (inverter_state(active)) {
            .print("È notte: produzione nulla. Metto l'inverter in STANDBY.");
            -inverter_state(_);
            +inverter_state(standby);
            !do_action(panel_standby);
        };
        !do_action(set_efficiency_factor(0.0)).

+!evaluate_weather_impact : current_weather(W) & W \== night
    <-  if (W == rainy) {
            .print("Attenzione: produzione ridotta al 10% a causa della pioggia.");
            !do_action(set_efficiency_factor(0.1));
        } elif (W == foggy) {
            .print("Attenzione: produzione ridotta al 40% a causa della nebbia.");
            !do_action(set_efficiency_factor(0.4));
        } elif (W == sunny) {
            .print("Cielo sereno: produzione al massimo.");
            !do_action(set_efficiency_factor(1.0));
        };
        if (inverter_state(standby) & not grid_status(blackout)) {
            .print("È tornato il giorno e la rete è attiva: riaccendo l'inverter!");
            -inverter_state(_);
            +inverter_state(active);
            !do_action(panel_resume);
        }.

+!evaluate_weather_impact
    <-  true.

// ===== Energy flow routing (for logging/status only) =====

+pv_flow(combined_distribution) : not current_routing(hybrid)
    <-  -+current_routing(hybrid);
        .print("Distribuzione ibrida.").

+pv_flow(high_load_all_sources_to_house) : not current_routing(house_only)
    <-  -+current_routing(house_only);
        .print("Pannelli, batteria e rete alimentano la casa.").

+pv_flow(battery_full_surplus_to_grid) : not current_routing(house_and_grid)
    <-  -+current_routing(house_and_grid);
        .print("BATTERIA PIENA. Alimento la casa e immetto surplus in rete.").

+pv_flow(full_grid_injection) : not current_routing(grid_only)
    <-  -+current_routing(grid_only);
        .print("Immissione totale in rete.").

// ===== Reactions to other agents' messages =====

+grid_status(G)[source(A)]
    <-  -grid_status(_)[source(A)];
        if (not grid_status(G)) {
            -grid_status(_);
            +grid_status(G);
            if (G == blackout) {
                .print("L'agente ", A, " mi informa di non produrre. STANDBY.");
                -inverter_state(_);
                +inverter_state(standby);
                !do_action(panel_standby);
            } else {
                .print("L'agente ", A, " mi informa che la rete è tornata. Riprendo.");
                -inverter_state(_);
                +inverter_state(active);
                !do_action(panel_resume);
            };
        }.

+operation_mode(M)[source(house_grid)]
    <-  -operation_mode(_)[source(house_grid)];
        if (M == selling) {
            .print("House Grid avvisa: SELLING. Attivo immissione in rete!");
            !do_action(set_selling_mode);
        } elif (M == balanced) {
            .print("House Grid avvisa: BALANCED. Ripristino distribuzione.");
            !do_action(set_balanced_mode);
        } elif (M == eco) {
            .print("House Grid avvisa: ECO. Distribuzione invariata, priorità autoconsumo lato batteria/EV.");
            !do_action(set_eco_mode);
        }.

// ===== Panel cleanliness =====

+panel_dirty : not panel_cleanliness(dirty)
    <-  -panel_cleanliness(_);
        +panel_cleanliness(dirty);
        .print("Rilevato accumulo di sporco sui pannelli: efficienza ridotta del 20%. Pulizia consigliata.").

+panel_clean : not panel_cleanliness(clean)
    <-  -panel_cleanliness(_);
        +panel_cleanliness(clean);
        .print("Pannelli puliti: efficienza di conversione ripristinata al 100%.").

// ===== Hardware actions =====

+!do_action(panel_standby)
    <-  .print("Standby inverter fotovoltaico");
        panel_standby.

+!do_action(panel_resume)
    <-  .print("Ripristino inverter fotovoltaico");
        panel_resume.

+!do_action(set_efficiency_factor(F))
    <-  .print("Imposto fattore di efficienza produzione: ", F);
        set_efficiency_factor(F).

+!do_action(set_selling_mode)
    <-  .print("Imposto inverter su VENDITA TOTALE");
        set_selling_mode.

+!do_action(set_balanced_mode)
    <-  .print("Imposto inverter su MODALITÀ BILANCIATA");
        set_balanced_mode.

+!do_action(set_eco_mode)
    <-  .print("Imposto inverter su MODALITÀ ECO");
        set_eco_mode.