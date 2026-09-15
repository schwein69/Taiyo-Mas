+weather_status(sunny)
    <-  .print("Sunny");
        .send(panels, tell, weather(sunny));
        .send(house_grid, tell, weather_status(sunny)).

+weather_status(night)
    <-  .print("Night");
        .send(panels, tell, weather(night));
        .send(house_grid, tell, weather_status(night)).

+weather_status(foggy)
    <-  .print("Foggy");
        .send(panels, tell, weather(foggy));
        .send(house_grid, tell, weather_status(foggy)).

+weather_status(rainy)
    <-  .print("Rainy");
        .send(panels, tell, weather(rainy));
        .send(house_grid, tell, weather_status(rainy)).