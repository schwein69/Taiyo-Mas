current_weather(sunny).


!keep_deciding_weather.

+!keep_deciding_weather
    <-  .wait(3000);
        pickRandomWeather(W);
        change_weather(W);
        !keep_deciding_weather.

pickRandomWeather(sunny) :- .random(R) & R < 0.25.
pickRandomWeather(rainy) :- .random(R) & R >= 0.25 & R < 0.5.
pickRandomWeather(foggy) :- .random(R) & R >= 0.5 & R < 0.75.
pickRandomWeather(night) :- .random(R) & R >= 0.75.

+weather_status(sunny)
    <-  -+current_weather(sunny);
        .print("[WEATHER] Sunny");
        .send(panels, tell, weather(sunny));
        .send(house_grid, tell, weather_status(sunny)).

+weather_status(night)
    <-  -+current_weather(night);
        .print("[WEATHER] Night");
        .send(panels, tell, weather(night));
        .send(house_grid, tell, weather_status(night)).

+weather_status(foggy)
    <-  -+current_weather(foggy);
        .print("[WEATHER] Foggy");
        .send(panels, tell, weather(foggy));
        .send(house_grid, tell, weather_status(foggy)).

+weather_status(rainy)
    <-  -+current_weather(rainy);
        .print("[WEATHER] Rainy");
        .send(panels, tell, weather(rainy));
        .send(house_grid, tell, weather_status(rainy)).