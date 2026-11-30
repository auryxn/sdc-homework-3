package org.threads.cinema;

/**
 * Hall implementation that synchronizes every booking with a global lock.
 */
class HallGlobalLock extends Hall {
    @Override
    public synchronized boolean tryBook(int seatNumber, String customer) {
        return checkAndBook(seats[seatNumber], customer);
    }

    @Override
    public synchronized boolean tryBook(int[] seatsToBook, String customer) {
        if (!validSeatGroup(seatsToBook)) {
            return false;
        }
        // The whole hall is locked, so the check and the booking cannot be
        // interleaved with another booking.
        CinemaBooking.sleepMs(1); // lookup of the whole group
        for (int seatNumber : seatsToBook) {
            if (!seats[seatNumber].isFree()) {
                return false;
            }
        }
        CinemaBooking.sleepMs(5); // one payment for the group
        for (int seatNumber : seatsToBook) {
            seats[seatNumber].book(customer);
        }
        return true;
    }
}
