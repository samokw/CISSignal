package org.thoughtcrime.securesms.mediasend;

import org.junit.Test;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class GridToggleStateTest {

    private final FakeStore store = new FakeStore();

    // Verifies that toggling the state from false to true also saves the new state.
    @Test
    public void toggle_fromFalse_savesTrue() {
        GridToggleState subject = new GridToggleState(false, store);
        subject.toggle();
        assertTrue(subject.isEnabled());
        assertTrue(store.saved);
    }

    // Verifies that toggling the state from true to false also saves the new state.
    @Test
    public void toggle_fromTrue_savesFalse() {
        GridToggleState subject = new GridToggleState(true, store);
        subject.toggle();
        assertFalse(subject.isEnabled());
        assertFalse(store.saved);
    }

    // Verifies that directly setting the state to true also saves the new state.
    @Test
    public void setEnabled_toTrue_savesTrue() {
        GridToggleState subject = new GridToggleState(false, store);
        subject.setEnabled(true);
        assertTrue(subject.isEnabled());
        assertTrue(store.saved);
    }

    private static class FakeStore implements GridToggleState.Store {
        private Boolean saved = null;
        @Override
        public void save(boolean enabled) {
            this.saved = enabled;
        }
    }
}