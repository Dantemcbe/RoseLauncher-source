















package org.cloudburstmc.netty;

import org.cloudburstmc.netty.util.BitQueue;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import java.util.ArrayDeque;
import java.util.Queue;
import java.util.concurrent.ThreadLocalRandom;

public class BitQueueTests {

    @Test
    public void testQueue() {
        Queue<Boolean> bits = new ArrayDeque<>();
        BitQueue queue = new BitQueue();

        for (int i = 0; i < 256; i++) {
            boolean value = ThreadLocalRandom.current().nextBoolean();
            queue.add(value);
            bits.add(value);
        }

        while (!queue.isEmpty() && !bits.isEmpty()) {
            boolean expected = bits.poll();
            boolean actual = queue.poll();
            Assertions.assertEquals(expected, actual, "Expected %s but got %s");
        }
        Assertions.assertTrue(queue.isEmpty() && bits.isEmpty(), "Queue is not empty");
    }
}
