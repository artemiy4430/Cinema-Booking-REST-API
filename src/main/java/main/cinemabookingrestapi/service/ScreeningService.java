package main.cinemabookingrestapi.service;

import main.cinemabookingrestapi.config.CinemaLock;
import main.cinemabookingrestapi.dto.screening.CreateScreeningRequest;
import main.cinemabookingrestapi.dto.screening.ScreeningFilterRequest;
import main.cinemabookingrestapi.dto.screening.ScreeningResponse;
import main.cinemabookingrestapi.entity.*;
import main.cinemabookingrestapi.exception.inactive.InactiveHallException;
import main.cinemabookingrestapi.exception.inactive.InactiveMovieException;
import main.cinemabookingrestapi.exception.isPresentException.ScreeningIsPresentInBookingException;
import main.cinemabookingrestapi.exception.notFound.BookingNotFoundException;
import main.cinemabookingrestapi.exception.notFound.HallNotFoundException;
import main.cinemabookingrestapi.exception.notFound.MovieNotFoundException;
import main.cinemabookingrestapi.exception.notFound.ScreeningNotFoundException;
import main.cinemabookingrestapi.exception.screeningException.ScreeningAlreadyStartedException;
import main.cinemabookingrestapi.exception.screeningException.ScreeningOverlapException;
import main.cinemabookingrestapi.repository.BookingRepository;
import main.cinemabookingrestapi.repository.HallRepository;
import main.cinemabookingrestapi.repository.MovieRepository;
import main.cinemabookingrestapi.repository.ScreeningRepository;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class ScreeningService {

    private final ScreeningRepository screeningRepository;
    private final BookingRepository bookingRepository;
    private final MovieRepository movieRepository;
    private final HallRepository hallRepository;
    private final CinemaLock cinemaLock;
    private final Clock clock;

    public ScreeningService(ScreeningRepository screeningRepository, BookingRepository bookingRepository, MovieRepository movieRepository,
                            HallRepository hallRepository, CinemaLock cinemaLock, Clock clock) {
        this.screeningRepository = screeningRepository;
        this.bookingRepository = bookingRepository;
        this.movieRepository = movieRepository;
        this.hallRepository = hallRepository;
        this.cinemaLock = cinemaLock;
        this.clock = clock;
    }

    public List<ScreeningResponse> getAll() {
        return screeningRepository.getAll().stream().map(ScreeningResponse::fromEntity).toList();
    }

    public ScreeningResponse getById(Long id) {
        if (id == null || id < 1) throw new IllegalArgumentException();

        Screening screening = screeningRepository
                .getById(id).orElseThrow(() -> new ScreeningNotFoundException(id));

        return ScreeningResponse.fromEntity(screening);
    }

    public ScreeningResponse addScreening(CreateScreeningRequest request) {
        if (request == null || request.getHallId() == null
                || request.getMovieId() == null || request.getStartAt() == null || request.getPrice() == null
                || request.getPrice().compareTo(BigDecimal.ZERO) <= 0) throw new IllegalArgumentException();

        synchronized (cinemaLock) {
            Movie movie = movieRepository
                    .getById(request.getMovieId()).orElseThrow(() -> new MovieNotFoundException(request.getMovieId()));

            if (!movie.isActive()) throw new InactiveMovieException("given movie is inactive");

            Hall hall = hallRepository.getById(request.getHallId())
                    .orElseThrow(() -> new HallNotFoundException(request.getHallId()));

            if (!hall.isActive()) throw new InactiveHallException("given hall is inactive");

            if (request.getStartAt().isBefore(LocalDateTime.now(clock)) || request.getStartAt().equals(LocalDateTime.now(clock)))
                throw new ScreeningAlreadyStartedException(request.getStartAt());

            LocalDateTime endAt = request.getStartAt().plusMinutes(movie.getDurationMinutes());
            List<Screening> screenings = screeningRepository.getAll();

            boolean isScreeningTimeOverlapping = screenings.stream()
                    .filter(Screening::isActive)
                    .filter(s -> Objects.equals(s.getHallId(), request.getHallId()))
                    .anyMatch(s -> s.getEndAt().isAfter(request.getStartAt()) && s.getStartAt().isBefore(endAt));

            if (isScreeningTimeOverlapping) throw new ScreeningOverlapException(request.getStartAt());

            Screening screening = request.toEntity();

            screening.setEndAt(endAt);
            screening.setActive(true);

            Screening savedScreening = screeningRepository.addScreening(screening);

            return ScreeningResponse.fromEntity(savedScreening);
        }
    }

    public List<ScreeningResponse> getFilteredScreenings(ScreeningFilterRequest request) {
        if (request == null) throw new IllegalArgumentException();
        List<Screening> screenings = screeningRepository.getAll();

        if (request.getHallId().isPresent() || request.getMovieId().isPresent()
                || request.getIsActive().isPresent() || request.getStartAt().isPresent()) {

            screenings = screenings.stream().filter(s -> request.getMovieId().isEmpty()
                            || Objects.equals(s.getMovieId(), request.getMovieId().get()))
                    .filter(s -> request.getHallId().isEmpty()
                            || Objects.equals(s.getHallId(), request.getHallId().get()))
                    .filter(s -> request.getStartAt().isEmpty()
                            || s.getStartAt().toLocalDate().isEqual(request.getStartAt().get().toLocalDate()))
                    .filter(s -> request.getIsActive().isEmpty()
                            || s.isActive() == request.getIsActive().get()).toList();
        }

        return screenings.stream().map(ScreeningResponse::fromEntity).toList();
    }

    public void removeScreening(Long id) {
        if (id == null || id < 1) throw new IllegalArgumentException();

        synchronized (cinemaLock) {
            Screening screening = screeningRepository.getById(id)
                    .orElseThrow(() -> new ScreeningNotFoundException(id));

            boolean isScreeningPresentInBooking = bookingRepository.getAll()
                    .stream().anyMatch(b -> Objects.equals(b.getScreeningId(), id));

            if (isScreeningPresentInBooking) throw new ScreeningIsPresentInBookingException(id);

            screeningRepository.removeScreening(id);
        }
    }

    public List<String> getAvailableSeats(Long id) {
        if (id == null || id < 1) throw new IllegalArgumentException();

        Screening screening = screeningRepository.getById(id).orElseThrow((() -> new ScreeningNotFoundException(id)));
        Hall hall = hallRepository.getById(screening.getHallId())
                .orElseThrow(() -> new HallNotFoundException(screening.getHallId()));
        Set<String> bookedSeats = bookingRepository.getByScreeningId(id).stream()
                .filter(b -> b.getStatus() == BookingStatus.ACTIVE)
                .flatMap(b -> b.getSeats().stream())
                .collect(Collectors.toSet());

        return generateSeats(hall).stream()
                .filter(seat -> !bookedSeats.contains(seat))
                .toList();
    }

    private List<String> generateSeats(Hall hall) {
        List<String> seats = new ArrayList<>();

        for (int i = 1; i <= hall.getRows(); i++) {
            String rowLabel = toRowLabel(i);

            for (int j = 1; j <= hall.getSeatsPerRow(); j++) {
                seats.add(rowLabel + j);
            }
        }
        return seats;
    }

    private String toRowLabel(int rowNumber) {
        StringBuilder sb = new StringBuilder();

        while (rowNumber > 0) {
            rowNumber--;
            char letter = (char) ('A' + (rowNumber % 26));
            sb.append(letter);
            rowNumber /= 26;
        }

        return sb.reverse().toString();
    }

}
