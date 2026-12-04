package com.mangoad.comango;

import static org.junit.Assert.*;
import org.junit.Test;
import java.util.List;

@org.junit.runner.RunWith(org.robolectric.RobolectricTestRunner.class)
@org.robolectric.annotation.Config(sdk = 34)
public class StoreIndexTest {
    static final String J = "{\"results\":[{\"slug\":\"mango-pdf\",\"name\":\"مانجو PDF\",\"name_en\":\"Mango PDF\",\"url\":\"https://x.y/app/mango-pdf\",\"type\":\"app\"},"
        + "{\"slug\":\"dark-reader\",\"name\":\"وضع ليلي\",\"name_en\":\"Night\",\"url\":\"https://x.y/extension/dark-reader\",\"type\":\"extension\"},"
        + "{\"slug\":\"bad\",\"name\":\"x\",\"url\":\"http://x.y/bad\"}]}";
    @Test public void filters() {
        StoreIndex ix = StoreIndex.parse(J);
        assertEquals(2, ix.items.size());
        List<StoreIndex.Item> r = ix.search("مانجو", 5);
        assertEquals(1, r.size()); assertEquals("mango-pdf", r.get(0).slug);
        assertEquals("mango-pdf", ix.search("mang", 5).get(0).slug);
        assertEquals("extension", ix.search("ليلى", 5).get(0).type);
        assertTrue(ix.search("m", 5).isEmpty());
        assertTrue(StoreIndex.parse("garbage").items.isEmpty());
    }
}
