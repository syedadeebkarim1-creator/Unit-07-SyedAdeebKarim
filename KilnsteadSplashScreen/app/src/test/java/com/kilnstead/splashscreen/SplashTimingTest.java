package com.kilnstead.splashscreen;

import org.junit.Test;

import static org.junit.Assert.assertEquals;

public class SplashTimingTest {

    @Test
    public void computeRemainingDelayMs_handlesInitialPartialOverdueAndClockSkew() {
        assertEquals(2000L, SplashActivity.computeRemainingDelayMs(1000L, 1000L, 2000L));
        assertEquals(750L, SplashActivity.computeRemainingDelayMs(1000L, 2250L, 2000L));
        assertEquals(0L, SplashActivity.computeRemainingDelayMs(1000L, 3000L, 2000L));
        assertEquals(0L, SplashActivity.computeRemainingDelayMs(1000L, 4500L, 2000L));
        // Clock skew where now < start should not extend delay beyond duration
        assertEquals(2000L, SplashActivity.computeRemainingDelayMs(5000L, 4000L, 2000L));
    }
}

