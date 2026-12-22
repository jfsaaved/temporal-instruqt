// ABOUTME: The travel specialist's tools, as Temporal Activities - each one a network call.
// Used by the Java travel specialist in challenge 3; challenge 4 replaces it with Python.
package io.temporal.workshop.shared;

import io.temporal.activity.ActivityInterface;

@ActivityInterface
public interface TravelActivities {

    String getWikipediaSummary(String topic);

    String getCountryInfo(String country);
}
