package com.kilnstead.layoutlab;

import org.junit.Test;

import static org.junit.Assert.assertEquals;

public class LayoutSelectionTest {

    @Test
    public void resolveLayoutResId_mapsAllFiveTypesAndFallsBackSafely() {
        assertEquals(R.layout.layout_linear, LayoutDemoActivity.resolveLayoutResId(LayoutDemoActivity.TYPE_LINEAR));
        assertEquals(R.layout.layout_relative, LayoutDemoActivity.resolveLayoutResId(LayoutDemoActivity.TYPE_RELATIVE));
        assertEquals(R.layout.layout_table, LayoutDemoActivity.resolveLayoutResId(LayoutDemoActivity.TYPE_TABLE));
        assertEquals(R.layout.layout_frame, LayoutDemoActivity.resolveLayoutResId(LayoutDemoActivity.TYPE_FRAME));
        assertEquals(R.layout.layout_constraint, LayoutDemoActivity.resolveLayoutResId(LayoutDemoActivity.TYPE_CONSTRAINT));

        // Safe fallback for null or unknown values
        assertEquals(R.layout.layout_linear, LayoutDemoActivity.resolveLayoutResId(null));
        assertEquals(R.layout.layout_linear, LayoutDemoActivity.resolveLayoutResId("unknown"));
    }
}

