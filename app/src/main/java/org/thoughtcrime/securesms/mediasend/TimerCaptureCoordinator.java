package org.thoughtcrime.securesms.mediasend;

import androidx.annotation.NonNull;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

public final class TimerCaptureCoordinator {

    public interface Scheduler {
        Cancellable scheduleAtFixedRate(long initialDelayMs, long periodMs, Runnable tick);
    }

    public interface Cancellable {
        void cancel();
    }

    public interface Listener {
        void onCountdownStarted();
        void onCountdownTick(int secondsLeft);
        void onCountdownFinished();
        void onCountdownCancelled();
    }

    private static final Set<Integer> ALLOWED_TIMER_SECONDS = new HashSet<>(Arrays.asList(0, 3, 5, 10));
    private static final long         INTERVAL_MS           = 1000;

    private final Listener  listener;
    private final Scheduler scheduler;

    private int         timerSeconds;
    private Cancellable activeCountdown;
    private int         secondsRemaining;

    public TimerCaptureCoordinator(int initialTimerSeconds, @NonNull Listener listener, @NonNull Scheduler scheduler) {
        if (!ALLOWED_TIMER_SECONDS.contains(initialTimerSeconds)) {
            throw new IllegalArgumentException("Invalid timer value: " + initialTimerSeconds);
        }
        this.timerSeconds = initialTimerSeconds;
        this.listener     = listener;
        this.scheduler    = scheduler;
    }

    public void setTimerSeconds(int seconds) {
        if (!ALLOWED_TIMER_SECONDS.contains(seconds)) {
            throw new IllegalArgumentException("Invalid timer value: " + seconds);
        }
        this.timerSeconds = seconds;
    }

    public int getTimerSeconds() {
        return timerSeconds;
    }

    public boolean isRunning() {
        return activeCountdown != null;
    }

    public void cancel() {
        if (activeCountdown != null) {
            activeCountdown.cancel();
            activeCountdown = null;
            listener.onCountdownCancelled();
        }
    }

    public boolean onShutterPressed() {
        cancel();

        if (timerSeconds == 0) {
            return true;
        }

        secondsRemaining = timerSeconds;
        listener.onCountdownStarted();

        activeCountdown = scheduler.scheduleAtFixedRate(0, INTERVAL_MS, this::tick);

        return false;
    }

    private void tick() {
        if (secondsRemaining > 0) {
            listener.onCountdownTick(secondsRemaining);
            secondsRemaining--;
        } else {
            if (activeCountdown != null) {
                activeCountdown.cancel();
                activeCountdown = null;
                listener.onCountdownFinished();
            }
        }
    }
}