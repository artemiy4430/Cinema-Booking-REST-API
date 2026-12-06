package main.cinemabookingrestapi.repository;

import main.cinemabookingrestapi.entity.Booking;

import java.util.List;
import java.util.Optional;

public interface BookingRepository {

    List<Booking> getAll();

    Optional<Booking> getById(Long id);

    List<Booking> getByCustomerID(Long customerId);

    List<Booking> getByScreeningId(Long screeningId);

    Booking addBooking(Booking booking);

    Optional<Booking> cancelBooking(Long bookingId, Booking updatedBooking);
}
