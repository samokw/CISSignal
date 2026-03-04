package org.thoughtcrime.securesms.mediasend;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.Mock;
import org.mockito.junit.MockitoJUnitRunner;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

@RunWith(MockitoJUnitRunner.class)
public class CameraTimerTest {

    private CameraTimer subject;

    @Mock
    private CameraTimer.Listener listener;

    private FakeScheduler scheduler;

    @Before
    public void setUp() {
        scheduler = new FakeScheduler();
    }

    // TEST 1: Timer set to 0 should capture picture immediately with no countdown.
    @Test
    public void shutterZeroCapturesImmediately() {
        subject = new CameraTimer(0, listener, scheduler);

        boolean captureNow = subject.onShutterPressed();

        assertTrue(captureNow);
        assertFalse(subject.isRunning());
        verify(listener, never()).onCountdownStarted();
        verify(listener, never()).onCountdownTick(anyInt());
        verify(listener, never()).onCountdownFinished();
        verify(listener, never()).onCountdownCancelled();
    }

    // TEST 2: A non-zero timer should start a countdown instead of capturing immediately.
    @Test
    public void shutterWithTimerStartsCountdown() {
        subject = new CameraTimer(3, listener, scheduler);

        boolean captureNow = subject.onShutterPressed();

        assertFalse(captureNow);
        assertTrue(subject.isRunning());
        verify(listener, times(1)).onCountdownStarted();
        verify(listener, never()).onCountdownFinished();
    }

    // TEST 3: Verify countdown shows number changes (3,2,1) and then finishes.
    @Test
    public void countdownTicksThenFinishes() {
        subject = new CameraTimer(3, listener, scheduler);
        subject.onShutterPressed();

        final List<Integer> ticks = new ArrayList<>();
        doAnswer(invocation -> {
            ticks.add(invocation.getArgument(0));
            return null;
        }).when(listener).onCountdownTick(anyInt());

        // 3,2,1 ticks then one extra tick to trigger finish
        scheduler.tick(4);

        assertEquals(Arrays.asList(3, 2, 1), ticks);
        verify(listener, times(1)).onCountdownFinished();
        assertFalse(subject.isRunning());
    }

    // TEST 4: Pressing the shutter again should cancel the existing countdown and start a new one.
    @Test
    public void shutterPressedTwiceCancelsPreviousCountdown() {
        subject = new CameraTimer(5, listener, scheduler);

        subject.onShutterPressed();     // starts countdown (5s)
        subject.setTimerSeconds(3);
        subject.onShutterPressed();     // cancels previous, starts new (3s)

        verify(listener, times(1)).onCountdownCancelled();
        verify(listener, times(2)).onCountdownStarted();
        assertTrue(subject.isRunning());
    }

    // TEST 5: Should reject unsupported timer values.
    @Test(expected = IllegalArgumentException.class)
    public void constructorRejectsInvalidTimer() {
        new CameraTimer(7, listener, scheduler);
    }

    // FakeScheduler used to manually trigger timer ticks during tests.
    private static class FakeScheduler implements CameraTimer.Scheduler {
        private Runnable runnable;

        @Override
        public CameraTimer.Cancellable scheduleAtFixedRate(long initialDelayMs, long periodMs, Runnable tick) {
            this.runnable = tick;
            return () -> runnable = null;
        }

        void tick(int count) {
            for (int i = 0; i < count; i++) {
                if (runnable != null) {
                    runnable.run();
                }
            }
        }
    }
}