package main.cinemabookingrestapi.repositories;

import main.cinemabookingrestapi.entity.Booking;
import main.cinemabookingrestapi.entity.BookingStatus;
import main.cinemabookingrestapi.repository.json.JsonBookingRepository;
import main.cinemabookingrestapi.repository.json.JsonMaxIdRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import tools.jackson.databind.json.JsonMapper;

import java.math.BigDecimal;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.*;

public class JsonBookingRepositoryTest {

    @TempDir
    Path tempDir;

    private JsonBookingRepository repository;
    private JsonMaxIdRepository maxIdRepository;

    @BeforeEach
    void setUp() {
        JsonMapper jsonMapper = new JsonMapper();

        Path maxIdsFile = tempDir.resolve("temp_max_ids.json");
        maxIdRepository = new JsonMaxIdRepository(jsonMapper, maxIdsFile.toString());

        Path file = tempDir.resolve("temp_bookings.json");
        repository = new JsonBookingRepository(jsonMapper, file.toString(), maxIdRepository);
    }

    @Test
    void getAll_shouldReturnEmptyList_whenFileDoesNotExist() {
        assertThat(repository.getAll()).isEmpty();
    }

    @Test
    void getAll_shouldReturnListOfBookings() {
        Booking booking1 = createBooking();
        Booking booking2 = new Booking(
                2L,
                2L,
                1L,
                List.of("B1", "B2"),
                new BigDecimal("600.00"),
                LocalDateTime.of(2026, 11, 10, 13, 0),
                null,
                BookingStatus.ACTIVE
        );

        repository.addBooking(booking1);
        repository.addBooking(booking2);

        List<Booking> bookings = repository.getAll();

        assertNotNull(bookings);
        assertEquals(2, bookings.size());
        assertEquals(1L, bookings.get(0).getId());
        assertEquals(2L, bookings.get(1).getId());
    }

    @Test
    void getById_shouldReturnEmptyOptional_whenBookingIsNotFound() {
        Long incorrectId = 12L;

        Optional<Booking> booking = repository.getById(incorrectId);

        assertNotNull(booking);
        assertTrue(booking.isEmpty());
    }

    @Test
    void getById_shouldReturnOptionalOfBooking() {
        Booking booking = createBooking();
        repository.addBooking(booking);

        Optional<Booking> bookingOptional = repository.getById(booking.getId());

        assertNotNull(bookingOptional);
        assertTrue(bookingOptional.isPresent());
        assertEquals(booking.getId(), bookingOptional.get().getId());
    }

    @Test
    void getByCustomerId_shouldReturnOptional() {
        List<Booking> bookings =  List.of(
                new Booking(
                        1L,
                        1L,
                        1L,
                        List.of("A1", "A2", "A3"),
                        BigDecimal.valueOf(120.00),
                        LocalDateTime.of(2026, 11, 15, 10, 0),
                        null,
                        BookingStatus.ACTIVE
                ),
                new Booking(
                        2L,
                        1L,
                        1L,
                        List.of("B1", "B2"),
                        BigDecimal.valueOf(80.00),
                        LocalDateTime.of(2026, 11, 15, 11, 30),
                        null,
                        BookingStatus.ACTIVE
                )
        );
        repository.addBooking(bookings.get(0));
        repository.addBooking(bookings.get(1));

        List<Booking> bookingsList = repository.getByCustomerID(bookings.get(0).getCustomerId());

        assertNotNull(bookingsList);
        assertFalse(bookingsList.isEmpty());
        assertEquals(2, bookingsList.size());
    }


    @Test
    void getByCustomerId_shouldReturnEmptyList() {
        Long incorrectCustomerId = 12L;

        List<Booking> bookingList = repository.getByCustomerID(incorrectCustomerId);

        assertNotNull(bookingList);
        assertTrue(bookingList.isEmpty());
    }

    @Test
    void getByScreeningId_shouldReturnListOfBookings() {
        List<Booking> bookings =  List.of(
                new Booking(
                        1L,
                        1L,
                        1L,
                        List.of("A1", "A2", "A3"),
                        BigDecimal.valueOf(120.00),
                        LocalDateTime.of(2026, 11, 15, 10, 0),
                        null,
                        BookingStatus.ACTIVE
                ),
                new Booking(
                        2L,
                        2L,
                        1L,
                        List.of("B1", "B2"),
                        BigDecimal.valueOf(80.00),
                        LocalDateTime.of(2026, 11, 15, 11, 30),
                        null,
                        BookingStatus.ACTIVE
                )
        );
        repository.addBooking(bookings.get(0));
        repository.addBooking(bookings.get(1));

        List<Booking> bookingList= repository.getByScreeningId(bookings.get(0).getScreeningId());

        assertNotNull(bookingList);
        assertFalse(bookingList.isEmpty());
        assertEquals(2, bookingList.size());
    }

    @Test
    void getByScreeningId_shouldReturnEmptyList() {
        Long incorrectScreeningId = 12L;

        List<Booking> bookingList = repository.getByScreeningId(incorrectScreeningId);

        assertNotNull(bookingList);
        assertTrue(bookingList.isEmpty());
    }

    @Test
    void addBooking_shouldGenerateIdAndAddEntityInFile() {
        Booking booking = createBooking();
        booking.setId(null);

        Booking addedBooking = repository.addBooking(booking);

        assertNotNull(addedBooking.getId());
        assertEquals(booking.getCustomerId(), addedBooking.getCustomerId());
        assertEquals(1, repository.getAll().size());

        Booking loadedBooking = repository.getById(addedBooking.getId()).orElseThrow();
        assertThat(loadedBooking).usingRecursiveComparison().isEqualTo(addedBooking);
    }


    @Test
    void cancelBooking_shouldReturnEmptyOptional_whenBookingIsNotFound() {
        Long incorrectId = 12L;
        Booking booking = createBooking();

        Optional<Booking> bookingOptional = repository.cancelBooking(incorrectId, booking);

        assertNotNull(bookingOptional);
        assertTrue(bookingOptional.isEmpty());
    }

    @Test
    void cancelBooking_shouldReturnEmptyOptional_whenIdIsZero() {
        Long incorrectId = 0L;
        Booking booking = createBooking();

        Optional<Booking> bookingOptional = repository.cancelBooking(incorrectId, booking);

        assertNotNull(bookingOptional);
        assertTrue(bookingOptional.isEmpty());
    }

    @Test
    void cancelBooking_shouldReturnOptionalOfBooking() {
        Booking booking = createBooking();
        repository.addBooking(booking);
        Booking updatedBooking = new Booking(
                1L,
                1L,
                1L,
                List.of("A1", "A2", "A3", "A4", "A5"),
                new BigDecimal("900.00"),
                LocalDateTime.of(2026, 11, 10, 12, 30),
                null,
                BookingStatus.ACTIVE
        );

        Optional<Booking> bookingOptional = repository.cancelBooking(booking.getId(), updatedBooking);

        assertNotNull(bookingOptional);
        assertTrue(bookingOptional.isPresent());
        assertEquals(updatedBooking.getId(), bookingOptional.get().getId());
    }

    private Booking createBooking() {
        return new Booking(
                1L,
                1L,
                1L,
                List.of("A1", "A2", "A3"),
                new BigDecimal("900.00"),
                LocalDateTime.of(2026, 11, 10, 12, 30),
                null,
                BookingStatus.ACTIVE
        );
    }
}