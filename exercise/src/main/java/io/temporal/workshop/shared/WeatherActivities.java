// ABOUTME: The weather agent's tools, as Temporal Activities - each one a network call.
// WeatherTools describes them to the model and maps the model's calls onto them.
package io.temporal.workshop.shared;

import io.temporal.activity.ActivityInterface;

@ActivityInterface
public interface WeatherActivities {

    String getIpAddress();

    String getLocationInfo(String ipAddress);

    String getCoordinates(String city);

    String getWeather(double latitude, double longitude);
}
