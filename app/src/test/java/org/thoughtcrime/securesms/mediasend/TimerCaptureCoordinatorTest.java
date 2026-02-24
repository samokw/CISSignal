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
public class TimerCaptureCoordinatorTest {

    private TimerCaptureCoordinator subject;

    @Mock
    private TimerCaptureCoordinator.Listener listener;

    private FakeScheduler scheduler;

    @Before
    public void setUp() {
        scheduler = new FakeScheduler();
    }

    // Verifies that onShutterPressed() returns true when the timer is set to 0.
    @Test
    public void onShutterPressed_noTimer_capturesImmediately() {
        subject = new TimerCaptureCoordinator(0, listener, scheduler);
        boolean captureNow = subject.onShutterPressed();
        assertTrue(captureNow);
        assertFalse(subject.isRunning());
        verify(listener, never()).onCountdownStarted();
    }

    // Verifies that onShutterPressed() returns false and starts a countdown when a timer is set.
    @Test
    public void onShutterPressed_withTimer_startsCountdown() {
        subject = new TimerCaptureCoordinator(3, listener, scheduler);
        boolean captureNow = subject.onShutterPressed();
        assertFalse(captureNow);
        assertTrue(subject.isRunning());
        verify(listener).onCountdownStarted();
    }

    // Verifies a 3-second countdown emits the correct ticks (3, 2, 1) and then finishes.
    @Test
    public void countdown_emitsCorrectTicksAndFinishes() {
        subject = new TimerCaptureCoordinator(3, listener, scheduler);
        subject.onShutterPressed();

        final List<Integer> ticks = new ArrayList<>();
        doAnswer(invocation -> {
            ticks.add(invocation.getArgument(0));
            return null;
        }).when(listener).onCountdownTick(anyInt());

        scheduler.tick(4);

        assertEquals(Arrays.asList(3, 2, 1), ticks);
        verify(listener).onCountdownFinished();
        assertFalse(subject.isRunning());
    }

    // Verifies that cancelling a running countdown stops it and calls onCountdownCancelled.
    @Test
    public void cancel_stopsCountdownAndNotifiesListener() {
        subject = new TimerCaptureCoordinator(5, listener, scheduler);
        subject.onShutterPressed();
        subject.cancel();
        assertFalse(subject.isRunning());
        verify(listener).onCountdownCancelled();
        verify(listener, never()).onCountdownFinished();
    }

    // Verifies that starting a new countdown will cancel any previously running countdown.
    @Test
    public void startNewCountdown_cancelsPrevious() {
        subject = new TimerCaptureCoordinator(5, listener, scheduler);
        subject.onShutterPressed();

        subject.setTimerSeconds(3);
        subject.onShutterPressed();

        verify(listener).onCountdownCancelled();
        verify(listener, times(2)).onCountdownStarted();
        assertTrue(subject.isRunning());
    }

    private static class FakeScheduler implements TimerCaptureCoordinator.Scheduler {
        private Runnable runnable;

        @Override
        public TimerCaptureCoordinator.Cancellable scheduleAtFixedRate(long initialDelayMs, long periodMs, Runnable tick) {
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