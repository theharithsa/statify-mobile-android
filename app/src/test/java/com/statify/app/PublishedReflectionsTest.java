package com.statify.app;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import org.junit.Test;
import static org.junit.Assert.*;

public final class PublishedReflectionsTest {
    private static final String ID="life-004", TITLE="A thought can visit tonight without moving in.";
    private static final String TEXT="A test paragraph.\n\nWhat do you notice?";
    private static final String SOURCE="https://www.gutenberg.org/ebooks/123";

    private static JSONObject catalog() throws JSONException {
        return new JSONObject().put(ID,new JSONObject().put("thought",TITLE).put("reviewed",true));
    }
    // Fixed output of the backend's published-reflections.test.js, including its public cache tag.
    private static JSONObject reply() throws JSONException {
        return new JSONObject().put("version",1).put("libraryVersion",1).put("removed",new JSONArray())
                .put("status","published").put("reviews",new JSONObject().put("editor","PASS").put("independent","PASS"))
                .put("contentDigest","27e9355f746fae68f53c7100f0bcd9e8579f72cdd825a79de056f2485f110869")
                .put("tag","c3a6ceb7433824a377c15b2d440b7633f4ba783e35aca786bad31e0290f8a80a")
                .put("reflections",catalog().put(ID,catalog().getJSONObject(ID)
                        .put("sourceUrl",SOURCE).put("reflection",TEXT)));
    }
    @Test public void exactReviewedPairUsesThePublicSourceAndTitleOnly() throws JSONException {
        PublishedReflections accepted=new PublishedReflections(reply(),catalog(),4,null);
        assertArrayEquals(new String[]{ID,TEXT,SOURCE},accepted.resolve(ID,TITLE,"original"));
        assertArrayEquals(new String[]{ID,"original"},accepted.resolve(ID,"different title","original"));
        assertArrayEquals(new String[]{"life-001","other"},accepted.resolve("life-001",TITLE,"other"));
    }
    @Test public void publishedRemovalWinsAndRollbackIsRejected() throws JSONException {
        PublishedReflections first=new PublishedReflections(reply(),catalog(),4,null);
        JSONObject drop=reply().put("version",2).put("removed",new JSONArray().put(ID))
                .put("reflections",new JSONObject())
                .put("contentDigest","7c7fe9e28cc3fa626a3a2c76bb047ef8d477de988a06db43b61c3d5060b33da7")
                .put("tag","a79781b484db01aafb7a7017dfc129888f071d17257d8ce49558c4c857dff62d");
        PublishedReflections current=new PublishedReflections(drop,catalog(),4,first);
        assertNull(current.resolve(ID,TITLE,"original"));
        assertThrows(JSONException.class,()->new PublishedReflections(reply(),catalog(),4,current));
    }
    @Test public void invalidDataCannotReplaceTheLastVerifiedSet() throws JSONException {
        PublishedReflections first=new PublishedReflections(reply(),catalog(),4,null);
        JSONObject held=reply();
        held.getJSONObject("reviews").put("independent","HOLD");
        JSONObject changed=reply();
        changed.getJSONObject("reflections").getJSONObject(ID).put("reflection","Different.\n\nStill reviewed?");
        JSONObject source=reply();
        source.getJSONObject("reflections").getJSONObject(ID).put("sourceUrl",SOURCE+"?user=private");
        for(JSONObject invalid:new JSONObject[]{held,changed,source,reply().put("private","extra"),
                reply().put("status","draft"),reply().put("tag",""),reply().put("libraryVersion",5)}) {
            assertThrows(JSONException.class,()->new PublishedReflections(invalid,catalog(),4,first));
        }
        assertArrayEquals(new String[]{ID,TEXT,SOURCE},first.resolve(ID,TITLE,"original"));
    }
}
