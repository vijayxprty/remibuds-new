package app.dailycare;

import org.json.JSONArray;
import org.json.JSONObject;
import org.junit.Test;

import java.util.Collections;
import static org.junit.Assert.*;

public class AlarmArtTest {
    @Test public void allCareFormsHaveTheMedicineCharacter() {
        for (String type : new String[]{"tablet","capsule","liquid","drops","cream","gel",
                "spray","inhaler","injection","patch","other","medicine"}) {
            assertEquals(type, AlarmArt.MEDICINE, AlarmArt.forRoutine(type, "walk"));
        }
    }

    @Test public void activityTypesHaveDistinctPosesEvenWithOutdatedArt() {
        assertEquals(AlarmArt.WATER, AlarmArt.forRoutine("water", "walk"));
        assertEquals(AlarmArt.MEAL, AlarmArt.forRoutine("meal", "water"));
        assertEquals(AlarmArt.WALK, AlarmArt.forRoutine("walk", "meal"));
        assertEquals(AlarmArt.HELLO, AlarmArt.forRoutine("todo", "meal"));
        assertEquals(AlarmArt.HELLO, AlarmArt.forRoutine("unknown", "medicine"));
    }

    @Test public void customActivityUsesTheChosenArtworkAndIgnoresUnexpectedPaths() {
        for (String type : new String[]{"custom", "outing"}) {
            assertEquals(AlarmArt.WATER, AlarmArt.forRoutine(type, "water"));
            assertEquals(AlarmArt.MEAL, AlarmArt.forRoutine(type, "meal"));
            assertEquals(AlarmArt.WALK, AlarmArt.forRoutine(type, "walk"));
            assertEquals(AlarmArt.EXERCISE, AlarmArt.forRoutine(type, "gym"));
            assertEquals(AlarmArt.EXERCISE, AlarmArt.forRoutine(type, "cycling"));
            assertEquals(AlarmArt.REST, AlarmArt.forRoutine(type, "rest"));
            assertEquals(AlarmArt.REST, AlarmArt.forRoutine(type, "sleep"));
            assertEquals(AlarmArt.HELLO, AlarmArt.forRoutine(type, "../somewhere"));
        }
    }

    @Test public void sharedAlarmIllustratesOnlyTheOutstandingActivities() throws Exception {
        String a = "m|2026-12-14|08:00", b = "w|2026-12-14|08:00";
        JSONObject s = new JSONObject().put("routines", new JSONArray()
                .put(new JSONObject().put("id", "m").put("type", "tablet"))
                .put(new JSONObject().put("id", "w").put("type", "walk")));
        JSONObject e = new JSONObject().put("type", "tablet")
                .put("occurrences", new JSONArray().put(a).put(b));
        assertEquals(AlarmArt.HELLO, AlarmArt.forAlarm(s, e, Collections.emptySet(), 100));
        assertEquals(AlarmArt.WALK, AlarmArt.forAlarm(s, e, Collections.singleton(a), 100));
        s.put("snoozes", new JSONObject().put(b, 200));
        assertEquals(AlarmArt.MEDICINE, AlarmArt.forAlarm(s, e, Collections.emptySet(), 100));
        assertEquals(AlarmArt.HELLO, AlarmArt.forAlarm(s, e, Collections.emptySet(), 201));
    }

    @Test public void earlierOccurrenceKeepsItsHistoricalPoseWithoutChangingTheRoutine() throws Exception {
        JSONObject r = new JSONObject().put("id", "a").put("type", "custom").put("art", "gym")
                .put("scheduleFrom", "2026-12-15")
                .put("scheduleVersions", new JSONArray().put(new JSONObject()
                        .put("from", "2026-12-01")
                        .put("snapshot", new JSONObject().put("type", "custom").put("art", "sleep"))));
        JSONObject s = new JSONObject().put("routines", new JSONArray().put(r));
        String before = s.toString();
        JSONObject e = new JSONObject().put("occurrences", new JSONArray().put("a|2026-12-14|22:00"));
        assertEquals(AlarmArt.REST, AlarmArt.forAlarm(s, e, Collections.emptySet(), 100));
        e.put("occurrences", new JSONArray().put("a|2026-12-15|22:00"));
        assertEquals(AlarmArt.EXERCISE, AlarmArt.forAlarm(s, e, Collections.emptySet(), 100));
        assertEquals(before, s.toString());
    }

    @Test public void legacyAlarmsWithoutRoutineDataFallBackToTheirType() throws Exception {
        JSONObject s = new JSONObject(), e = new JSONObject().put("type", "meal");
        assertEquals(AlarmArt.MEAL, AlarmArt.forAlarm(s, e, Collections.emptySet(), 100));
        e.put("occurrences", new JSONArray().put("legacy|2026-12-14|19:00"));
        assertEquals(AlarmArt.MEAL, AlarmArt.forAlarm(s, e, Collections.emptySet(), 100));
    }
}
