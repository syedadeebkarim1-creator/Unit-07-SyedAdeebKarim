package com.kilnstead.lifecyclelogger;

import org.junit.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public class LifecycleLogHelperTest {

    @Test
    public void formatEntry_includesSequenceCallbackAndDetail() {
        String line = LifecycleLogHelper.formatEntry(1, 0L, "onCreate", "counter=0");
        assertTrue(line.startsWith("#1 ["));
        assertTrue(line.contains("onCreate (counter=0)"));
    }

    @Test
    public void appendBounded_trimsOldestEntriesBeyondLimit() {
        List<String> entries = new ArrayList<>();
        LifecycleLogHelper.appendBounded(entries, "e1", 2);
        LifecycleLogHelper.appendBounded(entries, "e2", 2);
        LifecycleLogHelper.appendBounded(entries, "e3", 2);

        assertEquals(2, entries.size());
        assertEquals("e2", entries.get(0));
        assertEquals("e3", entries.get(1));
        assertEquals("e2\ne3", LifecycleLogHelper.joinEntries(entries));
    }
}

