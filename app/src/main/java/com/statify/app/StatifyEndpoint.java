package com.statify.app;

import java.net.MalformedURLException;
import java.net.URL;

/** Only Statify-owned destinations. Publisher and attribution links keep their original URLs. */
enum StatifyEndpoint {
    CURRENT_EDITION("currentEdition"),
    DELETE_ACCOUNT("deleteAccount"),
    GET_PROFILE("getProfile"),
    PAUSE_HISTORY("pauseHistory"),
    READ_ARTICLE("readArticle"),
    RECORD_EVENT("recordEvent"),
    REGISTER_DEVICE("registerDevice"),
    REPORT_EDITION("reportEdition"),
    REQUEST_TEST_NOTIFICATION("requestTestNotification"),
    SEARCH_CITIES("searchCities"),
    SET_TRAINING_CONSENT("setTrainingConsent"),
    UNREGISTER_DEVICE("unregisterDevice"),
    UPDATE_PREFERENCES("updatePreferences");

    private static final String ORIGIN = "https://statify.today";
    static final String PRIVACY = ORIGIN + "/docs/privacy.html";
    static final String CONTACT = PRIVACY + "#contact";

    // The Hosting rules expose exactly these callable paths. No user input forms a URL.
    final URL url;

    StatifyEndpoint(String name) {
        try {
            url = new URL(ORIGIN + "/api/" + name);
        } catch (MalformedURLException error) {
            throw new AssertionError(error);
        }
    }
}
