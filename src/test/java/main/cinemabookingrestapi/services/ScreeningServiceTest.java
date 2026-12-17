package main.cinemabookingrestapi.services;

import main.cinemabookingrestapi.config.CinemaLock;
import main.cinemabookingrestapi.dto.screening.CreateScreeningRequest;
import main.cinemabookingrestapi.dto.screening.ScreeningFilterRequest;
import main.cinemabookingrestapi.dto.screening.ScreeningResponse;
import main.cinemabookingrestapi.entity.*;
import main.cinemabookingrestapi.exception.inactive.InactiveHallException;
import main.cinemabookingrestapi.exception.inactive.InactiveMovieException;
import main.cinemabookingrestapi.exception.isPresentException.ScreeningIsPresentInBookingException;
import main.cinemabookingrestapi.exception.notFound.HallNotFoundException;
import main.cinemabookingrestapi.exception.notFound.MovieNotFoundException;
import main.cinemabookingrestapi.exception.notFound.ScreeningNotFoundException;
import main.cinemabookingrestapi.exception.screeningException.ScreeningAlreadyStartedException;
import main.cinemabookingrestapi.exception.screeningException.ScreeningTimeException;
import main.cinemabookingrestapi.repository.BookingRepository;
import main.cinemabookingrestapi.repository.HallRepository;
import main.cinemabookingrestapi.repository.MovieRepository;
import main.cinemabookingrestapi.repository.ScreeningRepository;
import main.cinemabookingrestapi.service.ScreeningService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.*;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class ScreeningServiceTest {

    @Mock
    private ScreeningRepository screeningRepository;

    @Mock
    private BookingRepository bookingRepository;

    @Mock
    private MovieRepository movieRepository;

    @Mock
    private HallRepository hallRepository;

    @Spy
    private Clock clock = Clock.fixed(Instant.parse("2026-11-25T10:00:00Z"), ZoneOffset.UTC);

    @Spy
    private CinemaLock cinemaLock = new CinemaLock();

    @InjectMocks
    private ScreeningService screeningService;

    @Test
    void getAll_shouldReturnEmptyList() {
        when(screeningRepository.getAll()).thenReturn(Collections.emptyList());

        List<ScreeningResponse> screenings = screeningService.getAll();

        assertNotNull(screenings);
        assertTrue(screenings.isEmpty());

        verify(screeningRepository).getAll();
    }

    @Test
    void getAll_shouldReturnListOfScreeningResponses() {
        List<Screening> screeningList = createList();

        when(screeningRepository.getAll()).thenReturn(screeningList);

        List<ScreeningResponse> screenings = screeningService.getAll();

        assertNotNull(screenings);
        assertEquals(3, screenings.size());
        assertEquals(1L, screenings.get(0).getId());
        assertEquals(screeningList.get(0).getMovieId(), screenings.get(0).getMovieId());
        assertEquals(screeningList.get(0).getHallId(), screenings.get(0).getHallId());

        verify(screeningRepository).getAll();
    }

    @Test
    void getById_shouldReturnScreeningResponse() {
        Screening screening = createScreening();

        when(screeningRepository.getById(1L)).thenReturn(Optional.of(screening));

        ScreeningResponse result = screeningService.getById(1L);

        assertNotNull(result);
        assertEquals(1L, result.getId());
        assertEquals(screening.getMovieId(), result.getMovieId());
        assertEquals(screening.getHallId(), result.getHallId());
        assertEquals(screening.getStartAt(), result.getStartTime());

        verify(screeningRepository).getById(1L);
    }

    @Test
    void getById_shouldThrowIllegalArgumentException_whenIdIsNull() {
        assertThrows(IllegalArgumentException.class, () -> screeningService.getById(null));

        verifyNoInteractions(screeningRepository);
    }

    @Test
    void getById_shouldThrowIllegalArgumentException_whenIdIsLessThanOne() {
        assertThrows(IllegalArgumentException.class, () -> screeningService.getById(0L));

        verifyNoInteractions(screeningRepository);
    }

    @Test
    void getById_shouldThrowScreeningNotFoundException_whenNotFound() {
        when(screeningRepository.getById(99L)).thenReturn(Optional.empty());

        assertThrows(ScreeningNotFoundException.class, () -> screeningService.getById(99L));

        verify(screeningRepository).getById(99L);
    }

    @Test
    void addScreening_shouldReturnScreeningResponse() {
        when(clock.getZone()).thenReturn(ZoneId.systemDefault());

        CreateScreeningRequest request = new CreateScreeningRequest(1L, 1L,
                LocalDateTime.of(2026, 11, 26, 14, 0),
                new BigDecimal("300.00"));
        Movie movie = createMovie();
        Hall hall = createHall();

        when(movieRepository.getById(request.getMovieId())).thenReturn(Optional.of(movie));
        when(hallRepository.getById(request.getHallId())).thenReturn(Optional.of(hall));
        when(screeningRepository.getAll()).thenReturn(Collections.emptyList());
        when(screeningRepository.addScreening(any(Screening.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        ScreeningResponse response = screeningService.addScreening(request);

        assertNotNull(response);
        assertTrue(movie.isActive());
        assertTrue(hall.isActive());

        verify(movieRepository).getById(anyLong());
        verify(hallRepository).getById(anyLong());
        verify(screeningRepository).getAll();

        ArgumentCaptor<Screening> screeningCaptor = ArgumentCaptor.forClass(Screening.class);

        verify(screeningRepository).addScreening(screeningCaptor.capture());
        Screening savedScreening = screeningCaptor.getValue();

        assertNotNull(savedScreening);
        assertTrue(savedScreening.isActive());
        assertEquals(savedScreening.getPrice(), response.getPrice());
        assertEquals(savedScreening.getMovieId(), response.getMovieId());
        assertEquals(savedScreening.getHallId(), response.getHallId());
        assertEquals(savedScreening.getStartAt(), response.getStartTime());
        assertEquals(savedScreening.getEndAt(), savedScreening.getStartAt().plusMinutes(movie.getDurationMinutes()));
    }

    @Test
    void addScreening_shouldThrowIllegalArgumentException_whenRequestIsNull() {
        assertThrows(IllegalArgumentException.class, () -> screeningService.addScreening(null));
        verifyNoInteractions(screeningRepository, movieRepository, hallRepository);
    }

    @Test
    void addScreening_shouldThrowMovieNotFoundException_whenMovieIdIsIncorrect() {
        CreateScreeningRequest request = new CreateScreeningRequest(12L, 1L,
                LocalDateTime.of(2026, 11, 26, 14, 0),
                new BigDecimal("300.00"));

        when(movieRepository.getById(request.getMovieId())).thenReturn(Optional.empty());

        assertThrows(MovieNotFoundException.class, () -> screeningService.addScreening(request));
    }

    @Test
    void addScreening_shouldThrowHallNotFoundException_whenHallIdIsIncorrect() {
        CreateScreeningRequest request = new CreateScreeningRequest(1L, 12L,
                LocalDateTime.of(2026, 11, 26, 14, 0),
                new BigDecimal("300.00"));
        Movie movie = createMovie();

        when(movieRepository.getById(request.getMovieId())).thenReturn(Optional.of(movie));
        when(hallRepository.getById(request.getHallId())).thenReturn(Optional.empty());

        assertThrows(HallNotFoundException.class, () -> screeningService.addScreening(request));
    }

    @Test
    void addScreening_shouldThrowInactiveMovieException_whenMovieIsInactive() {
        Movie movie = new Movie(
                1L,
                "Avatar",
                "Sci-Fi",
                162,
                12,
                BigDecimal.valueOf(300),
                false
        );
        CreateScreeningRequest request = new CreateScreeningRequest(1L, 12L,
                LocalDateTime.of(2026, 11, 26, 14, 0),
                new BigDecimal("300.00"));
        when(movieRepository.getById(request.getMovieId())).thenReturn(Optional.of(movie));

        assertThrows(InactiveMovieException.class, () -> screeningService.addScreening(request));

    }

    @Test
    void addScreening_shouldThrowInactiveHallException_whenHallIsInactive() {
        Movie movie = createMovie();
        Hall hall = new Hall(1L, "Red Hall", 8, 12, false);

        CreateScreeningRequest request = new CreateScreeningRequest(1L, 12L,
                LocalDateTime.of(2026, 11, 15, 14, 0),
                new BigDecimal("300.00"));
        when(movieRepository.getById(request.getMovieId())).thenReturn(Optional.of(movie));
        when(hallRepository.getById(request.getHallId())).thenReturn(Optional.of(hall));

        assertThrows(InactiveHallException.class, () -> screeningService.addScreening(request));
    }

    @Test
    void addScreening_shouldThrowScreeningAlreadyStartedException_whenScreeningHasAlreadyStarted() {
        CreateScreeningRequest request = new CreateScreeningRequest(1L, 1L,
                LocalDateTime.of(2026, 11, 15, 14, 0),
                new BigDecimal("300.00"));
        Movie movie = createMovie();
        Hall hall = createHall();

        when(movieRepository.getById(request.getMovieId())).thenReturn(Optional.of(movie));
        when(hallRepository.getById(request.getHallId())).thenReturn(Optional.of(hall));

        assertThrows(ScreeningAlreadyStartedException.class, () -> screeningService.addScreening(request));
    }

    @Test
    void addScreening_shouldThrowScreeningOverlappingException_whenScreeningOverlap() {
        CreateScreeningRequest request = new CreateScreeningRequest(1L, 1L,
                LocalDateTime.of(2026, 11, 27, 14, 0),
                new BigDecimal("300.00"));
        Movie movie = createMovie();
        Hall hall = createHall();
        List<Screening> screenings = new java.util.ArrayList<>(createList());

        screenings.add(new Screening(
                11L,
                11L,
                1L,
                LocalDateTime.of(2026, 11, 27, 14, 0),
                LocalDateTime.of(2026, 11, 27, 16, 42),
                new BigDecimal("300.00"),
                true));

        when(movieRepository.getById(request.getMovieId())).thenReturn(Optional.of(movie));
        when(hallRepository.getById(request.getHallId())).thenReturn(Optional.of(hall));
        when(screeningRepository.getAll()).thenReturn(screenings);

        assertThrows(ScreeningTimeException.class, () -> screeningService.addScreening(request));
    }

    @Test
    void addScreening_shouldThrowIllegalArgumentException_whenPriceIsNullOrNonPositive() {
        LocalDateTime futureStart = LocalDateTime.now(clock).plusHours(2);

        CreateScreeningRequest nullPriceRequest = new CreateScreeningRequest(1L, 1L, futureStart, null);
        CreateScreeningRequest zeroPriceRequest = new CreateScreeningRequest(1L, 1L, futureStart, BigDecimal.ZERO);
        CreateScreeningRequest negativePriceRequest = new CreateScreeningRequest(1L, 1L, futureStart, new BigDecimal("-10.00"));

        assertThrows(IllegalArgumentException.class, () -> screeningService.addScreening(nullPriceRequest));
        assertThrows(IllegalArgumentException.class, () -> screeningService.addScreening(zeroPriceRequest));
        assertThrows(IllegalArgumentException.class, () -> screeningService.addScreening(negativePriceRequest));

        verify(screeningRepository, never()).addScreening(any(Screening.class));
    }

    @Test
    void addScreening_shouldThrowScreeningAlreadyStartedException_whenStartTimeIsNow() {
        Movie movie = createMovie();
        Hall hall = createHall();
        LocalDateTime now = LocalDateTime.now(clock);

        CreateScreeningRequest request = new CreateScreeningRequest(movie.getId(), hall.getId(), now, new BigDecimal("300.00"));

        when(movieRepository.getById(movie.getId())).thenReturn(Optional.of(movie));
        when(hallRepository.getById(hall.getId())).thenReturn(Optional.of(hall));

        assertThrows(ScreeningAlreadyStartedException.class, () -> screeningService.addScreening(request));

        verify(screeningRepository, never()).addScreening(any(Screening.class));
    }

    @Test
    void addScreening_shouldReturnScreeningResponse_whenNewScreeningStartsExactlyWhenPreviousEnds() {
        Movie movie = createMovie();
        Hall hall = createHall();

        LocalDateTime existingStart = LocalDateTime.now(clock).plusHours(1);
        LocalDateTime existingEnd = existingStart.plusMinutes(120);

        Screening existing = new Screening(1L, movie.getId(), hall.getId(),
                existingStart, existingEnd, new BigDecimal("200.00"), true);

        CreateScreeningRequest request = new CreateScreeningRequest(movie.getId(), hall.getId(),
                existingEnd, new BigDecimal("250.00"));

        Screening saved = new Screening(2L, movie.getId(), hall.getId(),
                existingEnd, existingEnd.plusMinutes(120), new BigDecimal("250.00"), true);

        when(movieRepository.getById(movie.getId())).thenReturn(Optional.of(movie));
        when(hallRepository.getById(hall.getId())).thenReturn(Optional.of(hall));
        when(screeningRepository.getAll()).thenReturn(List.of(existing));
        when(screeningRepository.addScreening(any(Screening.class))).thenReturn(saved);

        ScreeningResponse response = screeningService.addScreening(request);

        assertNotNull(response);
        assertEquals(existingEnd, response.getStartTime());
        verify(screeningRepository).addScreening(any(Screening.class));
    }

    @Test
    void addScreening_shouldSucceed_whenOverlappingTimeIsInDifferentHall() {
        Long movieId = 1L;
        Long firstHallId = 1L;
        Long secondHallId = 2L;
        LocalDateTime existingStart = LocalDateTime.now().plusDays(1).withHour(14).withMinute(0).withSecond(0).withNano(0);
        LocalDateTime overlappingStart = existingStart.plusHours(1);

        Movie movie = new Movie(movieId, "Avatar", "Sci-Fi", 120, 12, BigDecimal.valueOf(30.00), true);
        Hall secondHall = new Hall(secondHallId, "Blue Hall", 10, 15, true);
        Screening existingScreeningInFirstHall = new Screening(10L, movieId, firstHallId, existingStart, existingStart.plusHours(2), BigDecimal.valueOf(200.0), true);

        CreateScreeningRequest request = new CreateScreeningRequest(movieId, secondHallId, overlappingStart,  BigDecimal.valueOf(200.0));

        when(movieRepository.getById(movieId)).thenReturn(Optional.of(movie));
        when(hallRepository.getById(secondHallId)).thenReturn(Optional.of(secondHall));
        when(screeningRepository.getAll()).thenReturn(List.of(existingScreeningInFirstHall));
        when(screeningRepository.addScreening(any(Screening.class))).thenAnswer(invocation -> {
            Screening s = invocation.getArgument(0);
            s.setId(11L);
            return s;
        });

        ScreeningResponse result = screeningService.addScreening(request);

        ArgumentCaptor<Screening> captor = ArgumentCaptor.forClass(Screening.class);
        verify(screeningRepository).addScreening(captor.capture());
        Screening savedScreening = captor.getValue();

        assertEquals(movieId, savedScreening.getMovieId());
        assertEquals(secondHallId, savedScreening.getHallId());
        assertEquals(overlappingStart, savedScreening.getStartAt());
        assertTrue(savedScreening.isActive());

        assertNotNull(result);
        assertEquals(11L, result.getId());
        assertEquals(movieId, result.getMovieId());
        assertEquals(secondHallId, result.getHallId());
        assertEquals(overlappingStart, result.getStartTime());
    }

    @Test
    void getFilteredScreenings_shouldThrowIllegalArgumentException_whenRequestIsNull() {
        assertThrows(IllegalArgumentException.class, () -> screeningService.getFilteredScreenings(null));

        verifyNoInteractions(screeningRepository);
    }

    @Test
    void getFilteredScreenings_shouldReturnAllScreenings_whenFilterIsEmpty() {
        List<Screening> screenings = createList();
        ScreeningFilterRequest request = new ScreeningFilterRequest(null, null, null, null);

        when(screeningRepository.getAll()).thenReturn(screenings);

        List<ScreeningResponse> response = screeningService.getFilteredScreenings(request);

        assertNotNull(response);
        assertEquals(3, response.size());

        verify(screeningRepository).getAll();
    }

    @Test
    void getFilteredScreenings_shouldFilterByMovieId_whenMovieIdIsProvided() {
        List<Screening> screenings = createList();
        ScreeningFilterRequest request = new ScreeningFilterRequest(1L, null, null, null);

        when(screeningRepository.getAll()).thenReturn(screenings);

        List<ScreeningResponse> response = screeningService.getFilteredScreenings(request);

        assertNotNull(response);
        assertEquals(1, response.size());
        assertEquals(1L, response.get(0).getMovieId());

        verify(screeningRepository).getAll();
    }

    @Test
    void getFilteredScreenings_shouldFilterByHallId_whenHallIdIsProvided() {
        List<Screening> screenings = createList();
        ScreeningFilterRequest request = new ScreeningFilterRequest(null, 2L, null, null);

        when(screeningRepository.getAll()).thenReturn(screenings);

        List<ScreeningResponse> response = screeningService.getFilteredScreenings(request);

        assertNotNull(response);
        assertEquals(1, response.size());
        assertEquals(2L, response.get(0).getHallId());

        verify(screeningRepository).getAll();
    }

    @Test
    void getFilteredScreenings_shouldFilterByStartAt_whenStartAtIsProvided() {
        List<Screening> screenings = createList();
        LocalDateTime targetTime = LocalDateTime.of(2026, 11, 26, 14, 0);
        ScreeningFilterRequest request = new ScreeningFilterRequest(null, null, targetTime, null);

        when(screeningRepository.getAll()).thenReturn(screenings);

        List<ScreeningResponse> response = screeningService.getFilteredScreenings(request);

        assertNotNull(response);
        assertEquals(1, response.size());
        assertEquals(targetTime, response.get(0).getStartTime());

        verify(screeningRepository).getAll();
    }

    @Test
    void getFilteredScreenings_shouldFilterByActive_whenActiveIsProvided() {
        List<Screening> screenings = createList();
        ScreeningFilterRequest request = new ScreeningFilterRequest(null, null, null, false);

        when(screeningRepository.getAll()).thenReturn(screenings);

        List<ScreeningResponse> response = screeningService.getFilteredScreenings(request);

        assertNotNull(response);
        assertEquals(1, response.size());
        assertEquals(3L, response.get(0).getMovieId());

        verify(screeningRepository).getAll();
    }

    @Test
    void removeScreening_shouldRemoveScreening() {
        Screening screening = createScreening();

        when(screeningRepository.getById(1L)).thenReturn(Optional.of(screening));

        screeningService.removeScreening(1L);

        verify(screeningRepository).getById(1L);
        verify(screeningRepository).removeScreening(1L);
    }

    @Test
    void removeScreening_shouldThrowIllegalArgumentException_whenIdIsNull() {
        assertThrows(IllegalArgumentException.class, () -> screeningService.removeScreening(null));

        verifyNoInteractions(screeningRepository);
    }

    @Test
    void removeScreening_shouldThrowIllegalArgumentException_whenIdIsLessThanOne() {
        assertThrows(IllegalArgumentException.class, () -> screeningService.removeScreening(0L));

        verifyNoInteractions(screeningRepository);
    }

    @Test
    void removeScreening_shouldThrowScreeningNotFoundException_whenNotFound() {
        when(screeningRepository.getById(99L)).thenReturn(Optional.empty());

        assertThrows(ScreeningNotFoundException.class, () -> screeningService.removeScreening(99L));

        verify(screeningRepository).getById(99L);
        verify(screeningRepository, never()).removeScreening(anyLong());
    }

    @Test
    void removeScreening_shouldThrowScreeningIsPresentInBooking_whenGivenScreeningIsPresentInBooking() {
        Screening screening = createScreening();
        List<Booking> bookings = createListBookings();

        when(screeningRepository.getById(screening.getId())).thenReturn(Optional.of(screening));
        when(bookingRepository.getAll()).thenReturn(bookings);

        assertThrows(ScreeningIsPresentInBookingException.class,
                () -> screeningService.removeScreening(screening.getId()));

        verify(screeningRepository).getById(screening.getId());
        verify(screeningRepository, never()).removeScreening(anyLong());
    }

    @Test
    void getAvailableSeats_shouldReturnFilteredSeats_whenActiveBookingsExist() {
        Screening screening = createScreening();
        Hall hall = createHall();
        Booking booking = createListBookings().get(0);
        booking.setStatus(BookingStatus.ACTIVE);
        booking.setSeats(List.of("A1", "A2"));

        when(screeningRepository.getById(screening.getId())).thenReturn(Optional.of(screening));
        when(hallRepository.getById(screening.getHallId())).thenReturn(Optional.of(hall));
        when(bookingRepository.getByScreeningId(screening.getId())).thenReturn(List.of(booking));

        int totalSeats = hall.getRows() * hall.getSeatsPerRow();
        List<String> seats = screeningService.getAvailableSeats(screening.getId());

        assertNotNull(seats);
        assertEquals(totalSeats - 2, seats.size());
        assertFalse(seats.contains("A1"));
        assertFalse(seats.contains("A2"));

        verify(screeningRepository).getById(screening.getId());
        verify(hallRepository).getById(screening.getHallId());
        verify(bookingRepository).getByScreeningId(screening.getId());
    }

    @Test
    void getAvailableSeats_shouldThrowIllegalArgumentException_whenIdIsNull() {
        assertThrows(IllegalArgumentException.class, () -> screeningService.getAvailableSeats(null));
        verifyNoInteractions(screeningRepository, hallRepository, bookingRepository);
    }

    @Test
    void getAvailableSeats_shouldThrowIllegalArgumentException_whenIdIsLessThanOne() {
        assertThrows(IllegalArgumentException.class, () -> screeningService.getAvailableSeats(0L));
        assertThrows(IllegalArgumentException.class, () -> screeningService.getAvailableSeats(-5L));
        verifyNoInteractions(screeningRepository, hallRepository, bookingRepository);
    }

    @Test
    void getAvailableSeats_shouldThrowScreeningNotFoundException_whenScreeningDoesNotExist() {
        Long screeningId = 1L;
        when(screeningRepository.getById(screeningId)).thenReturn(Optional.empty());

        assertThrows(ScreeningNotFoundException.class, () -> screeningService.getAvailableSeats(screeningId));

        verify(screeningRepository).getById(screeningId);
        verifyNoInteractions(hallRepository, bookingRepository);
    }

    @Test
    void getAvailableSeats_shouldThrowHallNotFoundException_whenHallDoesNotExist() {
        Screening screening = createScreening();
        when(screeningRepository.getById(screening.getId())).thenReturn(Optional.of(screening));
        when(hallRepository.getById(screening.getHallId())).thenReturn(Optional.empty());

        assertThrows(HallNotFoundException.class, () -> screeningService.getAvailableSeats(screening.getId()));

        verify(screeningRepository).getById(screening.getId());
        verify(hallRepository).getById(screening.getHallId());
        verifyNoInteractions(bookingRepository);
    }

    @Test
    void getAvailableSeats_shouldReturnAllSeats_whenNoBookingsExist() {
        Screening screening = createScreening();
        Hall hall = createHall();

        when(screeningRepository.getById(screening.getId())).thenReturn(Optional.of(screening));
        when(hallRepository.getById(screening.getHallId())).thenReturn(Optional.of(hall));
        when(bookingRepository.getByScreeningId(screening.getId())).thenReturn(List.of());

        List<String> seats = screeningService.getAvailableSeats(screening.getId());

        assertEquals(hall.getRows() * hall.getSeatsPerRow(), seats.size());
    }

    @Test
    void getAvailableSeats_shouldIgnoreCancelledBookings() {
        Screening screening = createScreening();
        Hall hall = createHall();

        Booking activeBooking = createListBookings().get(0);
        activeBooking.setStatus(BookingStatus.ACTIVE);
        activeBooking.setSeats(List.of("A1"));

        Booking cancelledBooking = createListBookings().get(0);
        cancelledBooking.setStatus(BookingStatus.CANCELLED);
        cancelledBooking.setSeats(List.of("A2"));

        when(screeningRepository.getById(screening.getId())).thenReturn(Optional.of(screening));
        when(hallRepository.getById(screening.getHallId())).thenReturn(Optional.of(hall));
        when(bookingRepository.getByScreeningId(screening.getId()))
                .thenReturn(List.of(activeBooking, cancelledBooking));

        List<String> seats = screeningService.getAvailableSeats(screening.getId());

        assertEquals(hall.getRows() * hall.getSeatsPerRow() - 1, seats.size());
        assertFalse(seats.contains("A1"));
        assertTrue(seats.contains("A2"));
    }


    private Screening createScreening() {
        return new Screening(
                1L,
                1L,
                1L,
                LocalDateTime.of(2026, 11, 25, 14, 0),
                LocalDateTime.of(2026, 11, 25, 16, 42),
                new BigDecimal("300.00"),
                true
        );
    }

    private Movie createMovie() {
        return new Movie(
                1L,
                "Avatar",
                "Sci-Fi",
                162,
                12,
                BigDecimal.valueOf(300),
                true
        );
    }

    private Hall createHall() {
        return new Hall(1L, "Red Hall", 8, 12, true);
    }

    private List<Screening> createList() {
        return List.of(
                new Screening(
                        1L,
                        1L,
                        1L,
                        LocalDateTime.of(2026, 11, 26, 14, 0),
                        LocalDateTime.of(2026, 11, 26, 16, 42),
                        new BigDecimal("300.00"),
                        true
                ),
                new Screening(
                        2L,
                        2L,
                        2L,
                        LocalDateTime.of(2026, 11, 16, 18, 0),
                        LocalDateTime.of(2026, 11, 16, 20, 32),
                        new BigDecimal("250.00"),
                        true
                ),
                new Screening(
                        3L,
                        3L,
                        3L,
                        LocalDateTime.of(2026, 11, 8, 12, 0),
                        LocalDateTime.of(2026, 11, 8, 14, 49),
                        new BigDecimal("280.00"),
                        false
                )
        );
    }

    private List<Booking> createListBookings() {
        return List.of(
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
    }
}