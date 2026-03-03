package org.thoughtcrime.securesms.mediasend;

import org.junit.Test;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class CameraGridTest {

    private final FakeStore store = new FakeStore();

    @Test
    public void toggleFromFalseSavesTrue() {
        CameraGrid subject = new CameraGrid(false, store);

        subject.toggle();

        assertTrue(subject.isEnabled());
        assertTrue(store.saved);
    }

    @Test
    public void toggleFromTrueSavesFalse() {
        CameraGrid subject = new CameraGrid(true, store);

        subject.toggle();

        assertFalse(subject.isEnabled());
        assertFalse(store.saved);
    }

    @Test
    public void setEnabledTrueSavesTrue() {
        CameraGrid subject = new CameraGrid(false, store);

        subject.setEnabled(true);

        assertTrue(subject.isEnabled());
        assertTrue(store.saved);
    }

    private static class FakeStore implements CameraGrid.Store {
        private Boolean saved = null;

        @Override
        public void save(boolean enabled) {
            this.saved = enabled;
        }
    }
}