package org.thoughtcrime.securesms.mediasend;

import org.junit.Test;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class CameraGridTest {

    private final FakeStore store = new FakeStore();

    // TEST 1: Toggling from disabled should enable the grid and keep that new state.
    @Test
    public void toggleFromFalseSavesTrue() {
        CameraGrid subject = new CameraGrid(false, store);

        subject.toggle();

        assertTrue(subject.isEnabled());
        assertTrue(store.saved);
    }

    // TEST 2: Toggling from enabled should disable the grid and keep that new state.
    @Test
    public void toggleFromTrueSavesFalse() {
        CameraGrid subject = new CameraGrid(true, store);

        subject.toggle();

        assertFalse(subject.isEnabled());
        assertFalse(store.saved);
    }

    // TEST 3: Directly setting the grid state should update the value and keep that new state.
    @Test
    public void setEnabledTrueSavesTrue() {
        CameraGrid subject = new CameraGrid(false, store);

        subject.setEnabled(true);

        assertTrue(subject.isEnabled());
        assertTrue(store.saved);
    }

    // FakeStore used to capture saved grid state during tests.
    private static class FakeStore implements CameraGrid.Store {
        private Boolean saved = null;

        @Override
        public void save(boolean enabled) {
            this.saved = enabled;
        }
    }
}