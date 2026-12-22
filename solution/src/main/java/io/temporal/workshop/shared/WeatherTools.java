// ABOUTME: The weather tools, twice over: how the model sees them, and how a call actually runs.
// Each call runs through an Activity stub, so every tool call is a Temporal Activity.
package io.temporal.workshop.shared;

import io.temporal.workshop.shared.Tool.Param;
import java.util.List;

public final class WeatherTools {

    private WeatherTools() {}

    /** What the model is told. It picks a tool by its description, so describe them well. */
    public static final List<Tool> DEFINITIONS = List.of(
            Tool.of("getIpAddress",
                    "Get the public IP address of the machine running the agent. Use it to work out where 'here' is."),
            Tool.of("getLocationInfo",
                    "Get city, region, country, latitude and longitude for an IP address.",
                    Param.string("ipAddress", "An IPv4 or IPv6 address")),
            Tool.of("getCoordinates",
                    "Get the latitude and longitude for a city name.",
                    Param.string("city", "The city name to look up")),
            Tool.of("getWeather",
                    "Get the current temperature in Fahrenheit, weather code and wind speed for a latitude/longitude pair.",
                    Param.number("latitude", "Latitude of the location"),
                    Param.number("longitude", "Longitude of the location")));

    /**
     * Runs one call the model made. {@code weather} is an Activity stub, so each case schedules an
     * Activity: a Worker runs it, and its result is recorded in the Workflow's history.
     */
    public static String run(WeatherActivities weather, ToolCall call) {
        return switch (call.name()) {
            case "getIpAddress" -> weather.getIpAddress();
            case "getLocationInfo" -> weather.getLocationInfo(call.string("ipAddress"));
            case "getCoordinates" -> weather.getCoordinates(call.string("city"));
            case "getWeather" -> weather.getWeather(call.number("latitude"), call.number("longitude"));
            default -> "There is no tool called " + call.name() + ".";
        };
    }
}
