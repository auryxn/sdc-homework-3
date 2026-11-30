package org.threads.cinema;

import java.util.Arrays;
import java.util.concurrent.locks.Lock;
import java.util.concurrent.locks.ReentrantLock;

/**
 * Hall implementation that protects each seat with its own lock.
 * Group requests (all or nothing). Lock order acquisition, to avoid deadlocks,
 * is controlled by {@code orderedGroups} flag.
 */
class HallPerSeatLock extends Hall {
    private final boolean orderedGroups;
    private final Lock[] locks = new Lock[CinemaBooking.SEATS];

    /**
     * Creates a hall that acquires group locks seat-number ordering.
     */
    HallPerSeatLock() {
        this(false);
    }

    /**
     * Creates a per-seat-lock hall with the requested lock-order strategy.
     *
     * @param orderedGroups {@code true} to sort seats before acquiring locks
     */
    HallPerSeatLock(boolean orderedGroups) {
        this.orderedGroups = orderedGroups;
        for (int i = 0; i < locks.length; i++) {
            locks[i] = new ReentrantLock();
        }
    }

    /**
     * Books a single seat.
     *
     * @param seatNumber seat to book
     * @param customer customer name
     * @return true if seat is booked
     */
    @Override
    public boolean tryBook(int seatNumber, String customer) {
        locks[seatNumber].lock();
        try {
            return checkAndBook(seats[seatNumber], customer);
        } finally {
            locks[seatNumber].unlock();
        }
    }

    /**
     * Books a group of seats (all or nothing).
     * This method is used by a {@link CustomerGroupBooking} thread
     * that picks group different random seats per attempt.
     *
     * @param seatsToBook seat numbers to book
     * @param customer customer name
     * @return true if seats group is booked
     */
    @Override
    public boolean tryBook(int[] seatsToBook, String customer) {
        if (!validSeatGroup(seatsToBook)) {
            return false;
        }

        int[] order = seatsToBook.clone();
        if (orderedGroups) {
            Arrays.sort(order);
        }

        // Acquire all seat locks before checking anything, otherwise two
        // groups could each hold one seat and wait forever for the other.
        for (int seatNumber : order) {
            locks[seatNumber].lock();
        }
        try {
            CinemaBooking.sleepMs(1); // lookup of the whole group
            for (int seatNumber : order) {
                if (!seats[seatNumber].isFree()) {
                    return false;
                }
            }
            CinemaBooking.sleepMs(5); // one payment for the group
            for (int seatNumber : order) {
                seats[seatNumber].book(customer);
            }
            return true;
        } finally {
            for (int i = order.length - 1; i >= 0; i--) {
                locks[order[i]].unlock();
            }
        }
    }
}
