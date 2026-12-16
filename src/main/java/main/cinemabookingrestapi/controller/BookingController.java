package main.cinemabookingrestapi.controller;

import jakarta.validation.Valid;
import main.cinemabookingrestapi.dto.booking.*;
import main.cinemabookingrestapi.dto.movie.MovieFilterRequest;
import main.cinemabookingrestapi.entity.Booking;
import main.cinemabookingrestapi.entity.BookingStatus;
import main.cinemabookingrestapi.service.BookingService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("api/bookings")
//http://localhost:8080/api/bookings
public class BookingController {
    private final BookingService bookingService;

    public BookingController(BookingService bookingService) {
        this.bookingService = bookingService;
    }

    @GetMapping
    public ResponseEntity<List<BookingFilterResponse>> getBookings(@RequestParam(required = false) Long customerId,
                                                                   @RequestParam(required = false) Long screeningId,
                                                                   @RequestParam(required = false) BookingStatus status) {
        BookingFilterRequest request = new BookingFilterRequest(customerId, screeningId, status);
        List<BookingFilterResponse> bookings = bookingService.getFilteredBooking(request);

        return ResponseEntity.ok(bookings);
    }

    @GetMapping("/{id}")
    public ResponseEntity<BookingResponse> getById(@PathVariable Long id) {
        return ResponseEntity.ok(bookingService.getById(id));
    }

    @GetMapping("/by-customer/{id}")
    public ResponseEntity<List<BookingResponse>> getByCustomerId(@PathVariable Long id) {
        return ResponseEntity.ok(bookingService.getByCustomerId(id));
    }

    @GetMapping("/by-screening/{id}")
    public ResponseEntity<List<BookingResponse>> getByScreeningId(@PathVariable Long id) {
        return ResponseEntity.ok(bookingService.getByScreeningId(id));
    }

    @PostMapping
    public ResponseEntity<CreateBookingResponse> addBooking(@Valid @RequestBody CreateBookingRequest request) {
        CreateBookingResponse response = bookingService.addBooking(request);

        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @PutMapping("/{id}")
    public ResponseEntity<CancelBookingResponse> cancelBooking(@PathVariable Long id) {
        CancelBookingResponse response = bookingService.cancelBooking(id);

        return ResponseEntity.status(HttpStatus.ACCEPTED).body(response);
    }
}
