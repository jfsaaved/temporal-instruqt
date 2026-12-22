// ABOUTME: The travel specialist's tools: how the model sees them, and how a call runs.
// Used by the Java travel specialist in challenge 3; challenge 4 replaces it with Python.
package io.temporal.workshop.shared;

import io.temporal.workshop.shared.Tool.Param;
import java.util.List;

public final class TravelTools {

    private TravelTools() {}

    public static final List<Tool> DEFINITIONS = List.of(
            Tool.of("getWikipediaSummary",
                    "Get a Wikipedia summary for a city, country, region, circuit or landmark.",
                    Param.string("topic", "Article title, e.g. \"Monaco\" or \"Suzuka Circuit\"")),
            Tool.of("getCountryInfo",
                    "Get country background: capital, currencies, languages, region and timezones.",
                    Param.string("country", "Country name, e.g. \"Japan\"")));

    public static String run(TravelActivities travel, ToolCall call) {
        return switch (call.name()) {
            case "getWikipediaSummary" -> travel.getWikipediaSummary(call.string("topic"));
            case "getCountryInfo" -> travel.getCountryInfo(call.string("country"));
            default -> "There is no tool called " + call.name() + ".";
        };
    }
}
