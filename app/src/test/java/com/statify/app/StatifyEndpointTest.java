package com.statify.app;

import org.junit.Test;
import java.util.EnumMap;
import java.util.Map;
import static org.junit.Assert.*;

public class StatifyEndpointTest {
    @Test public void onlyPublicCallablesUseTheExactHostingRoutes() {
        Map<StatifyEndpoint,String> paths = new EnumMap<>(StatifyEndpoint.class);
        paths.put(StatifyEndpoint.CURRENT_EDITION, "currentEdition");
        paths.put(StatifyEndpoint.DELETE_ACCOUNT, "deleteAccount");
        paths.put(StatifyEndpoint.GET_PROFILE, "getProfile");
        paths.put(StatifyEndpoint.PAUSE_HISTORY, "pauseHistory");
        paths.put(StatifyEndpoint.READ_ARTICLE, "readArticle");
        paths.put(StatifyEndpoint.RECORD_EVENT, "recordEvent");
        paths.put(StatifyEndpoint.REGISTER_DEVICE, "registerDevice");
        paths.put(StatifyEndpoint.REPORT_EDITION, "reportEdition");
        paths.put(StatifyEndpoint.REQUEST_TEST_NOTIFICATION, "requestTestNotification");
        paths.put(StatifyEndpoint.SEARCH_CITIES, "searchCities");
        paths.put(StatifyEndpoint.SET_TRAINING_CONSENT, "setTrainingConsent");
        paths.put(StatifyEndpoint.UNREGISTER_DEVICE, "unregisterDevice");
        paths.put(StatifyEndpoint.UPDATE_PREFERENCES, "updatePreferences");
        assertEquals(paths.size(), StatifyEndpoint.values().length);
        for (StatifyEndpoint endpoint : StatifyEndpoint.values()) {
            assertEquals("https://statify.today/api/" + paths.get(endpoint), endpoint.url.toExternalForm());
        }
    }

    @Test public void privacyAndContactUseTheSameSite() {
        assertEquals("https://statify.today/docs/privacy.html", StatifyEndpoint.PRIVACY);
        assertEquals("https://statify.today/docs/privacy.html#contact", StatifyEndpoint.CONTACT);
    }
}
