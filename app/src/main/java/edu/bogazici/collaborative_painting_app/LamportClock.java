package edu.bogazici.collaborative_painting_app;

/**
 * Implements a Lamport logical clock for maintaining causality in a distributed system.
 * Each instance of this class represents a local clock that can be incremented (ticked)
 * and updated based on timestamps received from other processes to ensure that
 * events are ordered consistently across the system.
 */
public class LamportClock {
    private long clock = 0;

    /**
     * Increments the local Lamport clock before an event (e.g., sending a message).
     * This ensures that the current event's timestamp is strictly greater than the previous one.
     * @return The new, incremented clock value to include in the message or event.
     */
    public synchronized long tick() {
        return ++clock;
    }

    /**
     * Updates the local Lamport clock upon receiving a message or observing an event
     * with a timestamp from another process. The clock is updated to be the maximum
     * of its current value and the received timestamp, plus one.
     * This adheres to the Lamport clock's rule: clock = max(local_clock, received_timestamp) + 1.
     * @param receivedTime The timestamp from the received message or observed event.
     */
    public synchronized void update(long receivedTime) {
        clock = Math.max(clock, receivedTime) + 1;
    }

    /**
     * Returns the current value of the Lamport clock.
     * @return The current clock value.
     */
    public synchronized long getTime() {
        return clock;
    }
}