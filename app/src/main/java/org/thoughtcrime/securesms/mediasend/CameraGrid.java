package org.thoughtcrime.securesms.mediasend;

import androidx.annotation.Nullable;

public final class CameraGrid {

    public interface Store {
        void save(boolean enabled);
    }

    private boolean enabled;
    private final Store store;

    public CameraGrid(boolean initialEnabled, @Nullable Store store) {
        this.enabled = initialEnabled;
        this.store = store;
    }

    public boolean isEnabled() {
        return enabled;
    }

    // Toggles the grid state
    public void toggle() {
        setEnabled(!enabled);
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
        if (store != null) {
            store.save(this.enabled);
        }
    }
}