package org.thoughtcrime.securesms.mediasend;

import androidx.annotation.Nullable;

public final class GridToggleState {

    public interface Store {
        void save(boolean enabled);
    }

    private boolean enabled;
    private final Store store;

    public GridToggleState(boolean initialEnabled, @Nullable Store store) {
        this.enabled = initialEnabled;
        this.store = store;
    }

    public boolean isEnabled() {
        return enabled;
    }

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