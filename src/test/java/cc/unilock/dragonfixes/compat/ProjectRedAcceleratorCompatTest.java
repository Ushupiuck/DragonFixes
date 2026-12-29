package cc.unilock.dragonfixes.compat;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import org.junit.Test;

public class ProjectRedAcceleratorCompatTest {

    public static final class Multipart {

        List<?> parts = Collections.emptyList();

        public List<?> jPartList() {
            return parts;
        }
    }

    public static final class Gate {

        int id;

        public int subID() {
            return id;
        }
    }

    @Test
    public void readsEachPublishedJavaListAndCurrentGateId() throws Throwable {
        ProjectRedAcceleratorCompat.Access access = new ProjectRedAcceleratorCompat.Access(Multipart.class, Gate.class);
        Multipart tile = new Multipart();
        assertFalse(access.containsProtectedGate(tile));
        Gate gate = new Gate();
        tile.parts = Arrays.asList(new Object(), gate);
        for (int id = 0; id < 256; id++) {
            gate.id = id;
            assertEquals(
                Arrays.asList(9, 10, 17, 18, 20, 21)
                    .contains(id),
                access.containsProtectedGate(tile));
        }
        gate.id = 17;
        tile.parts = Collections.emptyList();
        assertFalse(access.containsProtectedGate(tile));
    }
}
