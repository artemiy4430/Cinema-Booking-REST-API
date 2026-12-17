package main.cinemabookingrestapi.service;

import main.cinemabookingrestapi.config.CinemaLock;
import main.cinemabookingrestapi.dto.booking.*;
import main.cinemabookingrestapi.entity.*;
import main.cinemabookingrestapi.exception.alreadyCancelled.BookingAlreadyCancelledException;
import main.cinemabookingrestapi.exception.inactive.InactiveCustomerException;
import main.cinemabookingrestapi.exception.inactive.InactiveHallException;
import main.cinemabookingrestapi.exception.inactive.InactiveScreeningException;
import main.cinemabookingrestapi.exception.notFound.BookingNotFoundException;
import main.cinemabookingrestapi.exception.notFound.CustomerNotFoundException;
import main.cinemabookingrestapi.exception.notFound.HallNotFoundException;
import main.cinemabookingrestapi.exception.notFound.ScreeningNotFoundException;
import main.cinemabookingrestapi.exception.screeningException.ScreeningAlreadyStartedException;
import main.cinemabookingrestapi.exception.seatException.DuplicateSeatException;
import main.cinemabookingrestapi.exception.seatException.InvalidSeatException;
import main.cinemabookingrestapi.exception.seatException.SeatAlreadyBookedException;
import main.cinemabookingrestapi.repository.BookingRepository;
import main.cinemabookingrestapi.repository.CustomerRepository;
import main.cinemabookingrestapi.repository.HallRepository;
import main.cinemabookingrestapi.repository.ScreeningRepository;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.*;

@Service
public class BookingService {
    private final BookingRepository bookingRepository;
    private final CustomerRepository customerRepository;
    private final ScreeningRepository screeningRepository;
    private final HallRepository hallRepository;
    private final Clock clock;
    private final CinemaLock cinemaLock;

    public BookingService(BookingRepository bookingRepository, CustomerRepository customerRepository,
                          ScreeningRepository screeningRepository, HallRepository hallRepository, Clock clock, CinemaLock cinemaLock) {
        this.bookingRepository = bookingRepository;
        this.customerRepository = customerRepository;
        this.screeningRepository = screeningRepository;
        this.hallRepository = hallRepository;
        this.clock = clock;
        this.cinemaLock = cinemaLock;
    }

    public List<BookingResponse> getAll() {
        return bookingRepository.getAll().stream().map(BookingResponse::fromEntity).toList();
    }

    public BookingResponse getById(Long id) {
        if (id == null || id < 1) {
            throw new IllegalArgumentException();
        }

        Booking booking = bookingRepository.getById(id).orElseThrow(() -> new BookingNotFoundException(id));
        return BookingResponse.fromEntity(booking);
    }

    public List<BookingResponse> getByCustomerId(Long customerId) {
        if (customerId == null || customerId < 1) {
            throw new IllegalArgumentException();
        }
        return bookingRepository.getByCustomerID(customerId).stream().map(BookingResponse::fromEntity).toList();
    }

    public List<BookingResponse> getByScreeningId(Long screeningId) {
        if (screeningId == null || screeningId < 1) {
            throw new IllegalArgumentException();
        }
        return bookingRepository.getByScreeningId(screeningId).stream().map(BookingResponse::fromEntity).toList();
    }

    public CreateBookingResponse addBooking(CreateBookingRequest request) {
        if (request == null) throw new IllegalArgumentException();
        if (request.getSeats() == null || request.getSeats().isEmpty()) {
            throw new IllegalArgumentException();
        }
        if (request.getSeats() != null && request.getSeats().size() > 6) {
            throw new IllegalArgumentException("Cannot book more than 6 seats per booking");
        }

        synchronized (cinemaLock) {

            Customer customer = customerRepository.getById(request.getCustomerId())
                    .orElseThrow(() -> new CustomerNotFoundException(request.getCustomerId()));
            Screening screening = screeningRepository.getById(request.getScreeningId())
                    .orElseThrow(() -> new ScreeningNotFoundException(request.getScreeningId()));

            if (!customer.isActive()) throw new InactiveCustomerException("Customer: "
                    + request.getCustomerId() + " is currently inactive");

            if (!screening.isActive()) throw new InactiveScreeningException("Screening: "
                    + request.getScreeningId() + " is currently inactive");

            if (!screening.getStartAt().isAfter(LocalDateTime.now(clock))) {
                throw new ScreeningAlreadyStartedException(screening.getStartAt());
            }

            Hall hall = hallRepository.getById(screening.getHallId())
                    .orElseThrow(() -> new HallNotFoundException(screening.getHallId()));

            if (!hall.isActive()) throw new InactiveHallException("Hall: "
                    + screening.getHallId() + " is currently inactive");

            if (request.getSeats() == null || request.getSeats().isEmpty() ||
                    !request.getSeats().stream().allMatch(s -> isSeatValidInHall(s, hall)))
                throw new InvalidSeatException();

            Set<String> seats = new HashSet<>(request.getSeats());

            if (seats.size() != request.getSeats().size()) {
                throw new DuplicateSeatException("the given reservation contains duplicate seats");
            }

            boolean isReserved = bookingRepository.getAll()
                    .stream()
                    .filter(b -> Objects.equals(b.getScreeningId(), request.getScreeningId())
                            && b.getStatus() == BookingStatus.ACTIVE)
                    .flatMap(b -> b.getSeats().stream())
                    .anyMatch(occupiedSeat -> request.getSeats().contains(occupiedSeat));

            if (isReserved) throw new SeatAlreadyBookedException();

            BigDecimal totalPrice = screening.getPrice()
                    .multiply(BigDecimal.valueOf(request.getSeats().size()));

            Booking booking = request.toEntity();

            booking.setTotalPrice(totalPrice);
            booking.setCreateAt(LocalDateTime.now(clock));
            booking.setStatus(BookingStatus.ACTIVE);

            Booking savedBooking = bookingRepository.addBooking(booking);

            return CreateBookingResponse.fromEntity(savedBooking);
        }
    }

    public CancelBookingResponse cancelBooking(Long bookingId) {

        synchronized (cinemaLock) {
            Booking booking = bookingRepository.getById(bookingId)
                    .orElseThrow(() -> new BookingNotFoundException(bookingId));

            if (booking.getStatus() == BookingStatus.CANCELLED)
                throw new BookingAlreadyCancelledException(booking);

            Screening screening = screeningRepository.getById(booking.getScreeningId())
                    .orElseThrow(() -> new ScreeningNotFoundException(booking.getScreeningId()));

            if (!screening.getStartAt().isAfter(LocalDateTime.now(clock)))
                throw new ScreeningAlreadyStartedException(screening.getStartAt());

            booking.setStatus(BookingStatus.CANCELLED);
            booking.setCancelledAt(LocalDateTime.now(clock));

            Booking updatedBooking = bookingRepository.cancelBooking(bookingId, booking)
                    .orElseThrow(() -> new BookingNotFoundException(bookingId));

            return CancelBookingResponse.fromEntity(updatedBooking);

        }
    }

    public List<BookingFilterResponse> getFilteredBooking(BookingFilterRequest request) {
        if (request == null) throw new IllegalArgumentException();
        List<Booking> bookings = bookingRepository.getAll();

        if (request.getCustomerId().isPresent() || request.getScreeningId().isPresent() || request.getStatus().isPresent()) {
            bookings = bookings.stream()
                    .filter(b -> request.getCustomerId().isEmpty()
                            || request.getCustomerId().get().equals(b.getCustomerId()))
                    .filter(b -> request.getScreeningId().isEmpty()
                            || request.getScreeningId().get().equals(b.getScreeningId()))
                    .filter(b -> request.getStatus().isEmpty() || request.getStatus().get() == b.getStatus())
                    .toList();
        }

        return bookings.stream().map(BookingFilterResponse::fromEntity).toList();
    }

    private boolean isSeatValidInHall(String seat, Hall hall) {
        if (seat == null || !seat.matches("^[A-Z]+[1-9]\\d*$")) {
            return false;
        }
        int i = 0;

        while (i < seat.length() && Character.isLetter(seat.charAt(i))) {
            i++;
        }
        String rowPart = seat.substring(0, i);
        int seatNumber;

        try {
            seatNumber = Integer.parseInt(seat.substring(i));
        } catch (NumberFormatException e) {
            return false;
        }

        if (seatNumber < 1 || seatNumber > hall.getSeatsPerRow()) {
            return false;
        }
        int rowNumber = 0;

        for (char c : rowPart.toCharArray()) {
            rowNumber = rowNumber * 26 + (c - 'A' + 1);
        }

        return rowNumber >= 1 && rowNumber <= hall.getRows();
    }

}
