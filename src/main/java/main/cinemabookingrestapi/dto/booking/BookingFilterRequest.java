package main.cinemabookingrestapi.dto.booking;

import main.cinemabookingrestapi.entity.BookingStatus;

import java.util.Objects;
import java.util.Optional;

public class BookingFilterRequest {
    private Optional<Long> customerId;
    private Optional<Long> screeningId;
    private Optional<BookingStatus> status;

    public BookingFilterRequest(Long customerId, Long screeningId, BookingStatus status) {
        this.customerId = Optional.ofNullable(customerId);
        this.screeningId = Optional.ofNullable(screeningId);
        this.status = Optional.ofNullable(status);
    }

    public Optional<Long> getCustomerId() {
        return customerId;
    }

    public Optional<Long> getScreeningId() {
        return screeningId;
    }

    public Optional<BookingStatus> getStatus() {
        return status;
    }

    public void setCustomerId(Optional<Long> customerId) {
        this.customerId = customerId;
    }

    public void setScreeningId(Optional<Long> screeningId) {
        this.screeningId = screeningId;
    }

    public void setStatus(Optional<BookingStatus> status) {
        this.status = status;
    }

    @Override
    public boolean equals(Object o) {
        if (o == null || getClass() != o.getClass()) return false;
        BookingFilterRequest that = (BookingFilterRequest) o;
        return Objects.equals(customerId, that.customerId) && Objects.equals(screeningId, that.screeningId) && Objects.equals(status, that.status);
    }

    @Override
    public int hashCode() {
        return Objects.hash(customerId, screeningId, status);
    }
}
