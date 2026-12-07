package main.cinemabookingrestapi.dto.booking;

import main.cinemabookingrestapi.entity.Booking;
import main.cinemabookingrestapi.entity.BookingStatus;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class CancelBookingResponse {
    private Long id;

    private LocalDateTime cancelledAt;

    private BookingStatus status;

    public CancelBookingResponse(Long id, LocalDateTime cancelledAt, BookingStatus status) {
        this.id = id;
        this.cancelledAt = cancelledAt;
        this.status = status;
    }

    public CancelBookingResponse() {
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public LocalDateTime getCancelledAt() {
        return cancelledAt;
    }

    public BookingStatus getStatus() {
        return status;
    }

    public void setCancelledAt(LocalDateTime cancelledAt) {
        this.cancelledAt = cancelledAt;
    }

    public void setStatus(BookingStatus status) {
        this.status = status;
    }

    public static CancelBookingResponse fromEntity(Booking booking) {
        CancelBookingResponse response = new CancelBookingResponse();

        response.setId(booking.getId());
        response.setCancelledAt(booking.getCancelledAt());
        response.setStatus(booking.getStatus());

        return response;
    }
}
