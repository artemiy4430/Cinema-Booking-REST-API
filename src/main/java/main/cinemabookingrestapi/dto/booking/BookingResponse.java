package main.cinemabookingrestapi.dto.booking;

import main.cinemabookingrestapi.entity.Booking;
import main.cinemabookingrestapi.entity.BookingStatus;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public class BookingResponse {
    private Long id;
    private Long customerId;
    private Long screeningId;
    private List<String> seats;
    private BigDecimal totalPrice;
    private LocalDateTime createAt;
    private BookingStatus status;

    public BookingResponse() {
    }

    public BookingResponse(Long id, Long customerId, Long screeningId, List<String> seats,
                           BigDecimal totalPrice, LocalDateTime createAt, BookingStatus status) {
        this.id = id;
        this.customerId = customerId;
        this.screeningId = screeningId;
        this.seats = seats;
        this.totalPrice = totalPrice;
        this.createAt = createAt;
        this.status = status;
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

    public List<String> getSeats() {
        return seats;
    }

    public BigDecimal getTotalPrice() {
        return totalPrice;
    }

    public LocalDateTime getCreateAt() {
        return createAt;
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

    public void setSeats(List<String> seats) {
        this.seats = seats;
    }

    public void setTotalPrice(BigDecimal totalPrice) {
        this.totalPrice = totalPrice;
    }

    public void setCreateAt(LocalDateTime createAt) {
        this.createAt = createAt;
    }

    public void setStatus(BookingStatus status) {
        this.status = status;
    }

    public static BookingResponse fromEntity(Booking booking) {
        return new BookingResponse(
                booking.getId(),
                booking.getCustomerId(),
                booking.getScreeningId(),
                booking.getSeats(),
                booking.getTotalPrice(),
                booking.getCreateAt(),
                booking.getStatus()
        );
    }
}