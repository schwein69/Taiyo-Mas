current_weather(sunny).

!keep_deciding_weather.

+!keep_deciding_weather
    <-  .wait(3000);
        .random(R);
        ?pickWeatherFor(R, W);
        change_weather(W);
        -current_weather(_);
        +current_weather(W);
        !announce_weather(W);
        !keep_deciding_weather.

-!keep_deciding_weather
    <-  .print("Errore nel ciclo di decisione meteo, riprovo.");
        !keep_deciding_weather.

pickWeatherFor(R, sunny) :- R < 0.50.
pickWeatherFor(R, rainy) :- R >= 0.50 & R < 0.70.
pickWeatherFor(R, foggy) :- R >= 0.70 & R < 0.80.
pickWeatherFor(R, night) :- R >= 0.80.

+!announce_weather(sunny)
    <-  .print("Sunny");
        .send(panels, tell, weather(sunny));
        .send(house_grid, tell, weather_status(sunny)).

+!announce_weather(night)
    <-  .print("Night");
        .send(panels, tell, weather(night));
        .send(house_grid, tell, weather_status(night)).

+!announce_weather(foggy)
    <-  .print("Foggy");
        .send(panels, tell, weather(foggy));
        .send(house_grid, tell, weather_status(foggy)).

+!announce_weather(rainy)
    <-  .print("Rainy");
        .send(panels, tell, weather(rainy));
        .send(house_grid, tell, weather_status(rainy)).