package main.cinemabookingrestapi.dto.booking;

import main.cinemabookingrestapi.entity.Booking;
import main.cinemabookingrestapi.entity.BookingStatus;

import java.util.List;
import java.util.Objects;

public class BookingFilterResponse {
    private Long id;
    private Long customerId;
    private Long screeningId;
    private BookingStatus status;

    public BookingFilterResponse(Long id, Long customerId, Long screeningId, BookingStatus status) {
        this.id = id;
        this.customerId = customerId;
        this.screeningId = screeningId;
        this.status = status;
    }

    public BookingFilterResponse() {
    }

    public Long getId() {
        return id;
    }

    public Long getCustomerId() {
        return customerId;
    }

    public Long getScreeningId() {
        return screeningId;
    }

    public BookingStatus getStatus() {
        return status;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public void setCustomerId(Long customerId) {
        this.customerId = customerId;
    }

    public void setScreeningId(Long screeningId) {
        this.screeningId = screeningId;
    }

    public void setStatus(BookingStatus status) {
        this.status = status;
    }

    @Override
    public boolean equals(Object o) {
        if (o == null || getClass() != o.getClass()) return false;
        BookingFilterResponse that = (BookingFilterResponse) o;
        return Objects.equals(id, that.id) && Objects.equals(customerId, that.customerId) && Objects.equals(screeningId, that.screeningId) && status == that.status;
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, customerId, screeningId, status);
    }

    public static BookingFilterResponse fromEntity(Booking booking) {
        BookingFilterResponse response = new BookingFilterResponse();

        response.setId(booking.getId());
        response.setCustomerId(booking.getCustomerId());
        response.setScreeningId(booking.getScreeningId());
        response.setStatus(response.getStatus());

        return response;
    }

}
