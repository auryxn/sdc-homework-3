package org.threads.cinema;

/**
 * Hall implementation without synchronization.
 * It demonstrates races in concurrent seat booking.
 */
class HallUnsafe extends Hall {
    @Override
    public boolean tryBook(int seatNumber, String customer) {
        return checkAndBook(seats[seatNumber], customer);
    }

    @Override
    public boolean tryBook(int[] seatsToBook, String customer) {
        if (!validSeatGroup(seatsToBook)) {
            return false;
        }
        // No synchronization: other threads may book a seat between our
        // successful check and the moment we mark it as taken.
        for (int seatNumber : seatsToBook) {
            if (!checkAndBook(seats[seatNumber], customer)) {
                return false; // some seats may already be booked - not all-or-nothing
            }
        }
        return true;
    }
}
