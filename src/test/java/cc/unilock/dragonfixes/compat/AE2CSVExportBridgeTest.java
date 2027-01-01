package cc.unilock.dragonfixes.compat;

import static org.junit.Assert.assertEquals;

import java.util.concurrent.atomic.AtomicInteger;

import org.junit.Test;

public class AE2CSVExportBridgeTest {

    @Test
    public void onlyDeferTheCsvServiceAndStartEachWorkerOnce() {
        AtomicInteger starts = new AtomicInteger();
        class Worker extends Thread {

            @Override
            public void start() {
                starts.incrementAndGet();
            }
        }
        AE2CSVExportBridge.startOrDefer(new Worker(), "Other service");
        AE2CSVExportBridge.startOrDefer(new Worker(), "AE2 CSV Export");
        assertEquals(1, starts.get());
        AE2CSVExportBridge.startDeferred();
        AE2CSVExportBridge.startDeferred();
        assertEquals(2, starts.get());
        AE2CSVExportBridge.startOrDefer(new Worker(), "AE2 CSV Export");
        assertEquals(3, starts.get());
    }
}
