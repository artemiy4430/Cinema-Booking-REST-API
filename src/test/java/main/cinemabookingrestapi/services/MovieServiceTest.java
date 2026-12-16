package main.cinemabookingrestapi.services;

import main.cinemabookingrestapi.config.CinemaLock;
import main.cinemabookingrestapi.dto.movie.CreateMovieRequest;
import main.cinemabookingrestapi.dto.movie.MovieFilterRequest;
import main.cinemabookingrestapi.dto.movie.MovieResponse;
import main.cinemabookingrestapi.dto.movie.UpdateMovieRequest;
import main.cinemabookingrestapi.entity.Movie;
import main.cinemabookingrestapi.entity.Screening;
import main.cinemabookingrestapi.exception.alreadyExist.MovieAlreadyExistsException;
import main.cinemabookingrestapi.exception.isPresentException.MovieIsPresentInScreeningException;
import main.cinemabookingrestapi.exception.notFound.MovieNotFoundException;
import main.cinemabookingrestapi.repository.MovieRepository;
import main.cinemabookingrestapi.repository.ScreeningRepository;
import main.cinemabookingrestapi.service.MovieService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class MovieServiceTest {

    @Mock
    private MovieRepository movieRepository;

    @Mock
    private ScreeningRepository screeningRepository;

    @InjectMocks
    private MovieService movieService;

    @Spy
    private CinemaLock cinemaLock = new CinemaLock();

    @Test
    void getAll_shouldReturnEmptyList() {
        when(movieRepository.getAll()).thenReturn(Collections.emptyList());

        List<MovieResponse> movies = movieService.getAll();

        assertNotNull(movies);
        assertTrue(movies.isEmpty());

        verify(movieRepository).getAll();
    }

    @Test
    void getAll_shouldReturnListOfMovieResponses() {
        List<Movie> movieList = createList();

        when(movieRepository.getAll()).thenReturn(movieList);

        List<MovieResponse> movies = movieService.getAll();

        assertNotNull(movies);
        assertFalse(movies.isEmpty());
        assertEquals(3, movies.size());
        assertEquals("Avatar", movies.get(0).getTitle());
        assertEquals(movieList.get(0).getGenre(), movies.get(0).getGenre());
        assertEquals(movieList.get(0).getBasePrice(), movies.get(0).getBasePrice());

        verify(movieRepository).getAll();
    }

    @Test
    void getById_shouldReturnMovieResponse() {
        Movie movie = createMovie();

        when(movieRepository.getById(1L)).thenReturn(Optional.of(movie));

        MovieResponse result = movieService.getById(1L);

        assertNotNull(result);
        assertEquals(1L, result.getId());
        assertEquals("Avatar", result.getTitle());
        assertEquals(movie.getGenre(), result.getGenre());
        assertEquals(movie.getBasePrice(), result.getBasePrice());

        verify(movieRepository).getById(1L);
    }

    @Test
    void getById_shouldThrowIllegalArgumentException_whenIdIsLessThanOne() {
        assertThrows(IllegalArgumentException.class, () -> movieService.getById(0L));

        verifyNoInteractions(movieRepository);
    }

    @Test
    void getById_shouldThrowIllegalArgumentException_whenIdIsNull() {
        assertThrows(IllegalArgumentException.class, () -> movieService.getById(null));

        verifyNoInteractions(movieRepository);
    }

    @Test
    void getById_shouldThrowMovieNotFoundException_whenMovieNotFound() {
        when(movieRepository.getById(99L)).thenReturn(Optional.empty());

        assertThrows(MovieNotFoundException.class, () -> movieService.getById(99L));

        verify(movieRepository).getById(99L);
    }

    @Test
    void addMovie_shouldReturnMovieResponse() {
        CreateMovieRequest request = new CreateMovieRequest("Inception", "Sci-Fi", 148, 12, BigDecimal.valueOf(280));
        Movie savedMovie = new Movie(4L, "Inception", "Sci-Fi", 148, 12, BigDecimal.valueOf(280), true);

        when(movieRepository.getAll()).thenReturn(createList());
        when(movieRepository.addMovie(any(Movie.class))).thenReturn(savedMovie);

        MovieResponse response = movieService.addMovie(request);

        assertNotNull(response);
        assertEquals("Inception", response.getTitle());
        assertEquals("Sci-Fi", response.getGenre());

        ArgumentCaptor<Movie> movieCaptor = ArgumentCaptor.forClass(Movie.class);
        verify(movieRepository).getAll();
        verify(movieRepository).addMovie(movieCaptor.capture());

        Movie passedMovie = movieCaptor.getValue();

        verify(movieRepository).getAll();
        verify(movieRepository).addMovie(any(Movie.class));
        assertEquals("Inception", passedMovie.getTitle());
        assertEquals("Sci-Fi", passedMovie.getGenre());
        assertEquals(148, passedMovie.getDurationMinutes());
        assertEquals(12, passedMovie.getAgeRating());
        assertEquals(BigDecimal.valueOf(280), passedMovie.getBasePrice());
        assertTrue(passedMovie.isActive());
    }

    @Test
    void addMovie_shouldThrowIllegalArgumentException_whenRequestIsNull() {
        assertThrows(IllegalArgumentException.class, () -> movieService.addMovie(null));

        verifyNoInteractions(movieRepository);
    }

    @Test
    void addMovie_shouldThrowMovieAlreadyExistsException_whenTitleExists() {
        CreateMovieRequest request = new CreateMovieRequest("Avatar", "Sci-Fi", 162, 12, BigDecimal.valueOf(300));

        when(movieRepository.getAll()).thenReturn(createList());

        assertThrows(MovieAlreadyExistsException.class, () -> movieService.addMovie(request));

        verify(movieRepository).getAll();
        verify(movieRepository, never()).addMovie(any(Movie.class));
    }

    @Test
    void addMovie_shouldThrowIllegalArgumentException_whenRepositoryReturnsNull() {
        CreateMovieRequest request = new CreateMovieRequest("Inception", "Sci-Fi", 148, 12, BigDecimal.valueOf(280));

        when(movieRepository.getAll()).thenReturn(createList());
        when(movieRepository.addMovie(any(Movie.class))).thenReturn(null);

        assertThrows(IllegalArgumentException.class, () -> movieService.addMovie(request));

        verify(movieRepository).getAll();
        verify(movieRepository).addMovie(any(Movie.class));
    }

    @Test
    void updateMovie_shouldReturnUpdatedMovieResponse() {
        Long movieId = 1L;
        Movie existingMovie = new Movie(
                movieId,
                "Old Title",
                "Action",
                120,
                12,
                BigDecimal.valueOf(25.00),
                true
        );
        UpdateMovieRequest request = new UpdateMovieRequest(
                "New Title",
                "Drama",
                145,
                16,
                BigDecimal.valueOf(35.00)
        );

        when(movieRepository.getById(movieId)).thenReturn(Optional.of(existingMovie));
        when(movieRepository.updateMovie(anyLong(), any(Movie.class)))
                .thenAnswer(invocation -> Optional.of(invocation.getArgument(1)));

        MovieResponse result = movieService.updateMovie(movieId, request);

        ArgumentCaptor<Movie> captor = ArgumentCaptor.forClass(Movie.class);
        verify(movieRepository).updateMovie(eq(movieId), captor.capture());
        Movie updatedEntity = captor.getValue();

        assertEquals("New Title", updatedEntity.getTitle());
        assertEquals("Drama", updatedEntity.getGenre());
        assertEquals(145, updatedEntity.getDurationMinutes());
        assertEquals(16, updatedEntity.getAgeRating());
        assertEquals(BigDecimal.valueOf(35.00), updatedEntity.getBasePrice());
        assertTrue(updatedEntity.isActive());

        assertNotNull(result);
        assertEquals(movieId, result.getId());
        assertEquals("New Title", result.getTitle());
        assertEquals("Drama", result.getGenre());
        assertEquals(145, result.getDurationMinutes());
        assertEquals(16, result.getAgeRating());
        assertEquals(BigDecimal.valueOf(35.00), result.getBasePrice());
    }

    @Test
    void updateMovie_shouldThrowIllegalArgumentException_whenRequestIsNull() {
        assertThrows(IllegalArgumentException.class, () -> movieService.updateMovie(1L, null));

        verifyNoInteractions(movieRepository);
    }

    @Test
    void updateMovie_shouldThrowMovieIsPresentInScreeningException_whenDurationIsChangedInTheActiveMoviePresentInScreening() {
        UpdateMovieRequest request = new UpdateMovieRequest("Avatar 2", "Sci-Fi", 192, 12, BigDecimal.valueOf(350));
        Movie movie = createMovie();

        when(movieRepository.getById(movie.getId())).thenReturn(Optional.of(movie));
        when(movieRepository.getAll()).thenReturn(createList());
        when(screeningRepository.getAll()).thenReturn(createScreeningList());

        assertThrows(MovieIsPresentInScreeningException.class, () -> movieService.updateMovie(movie.getId(), request));

        verify(movieRepository).getById(anyLong());
        verify(movieRepository).getAll();
        verify(screeningRepository).getAll();
    }

    @Test
    void updateMovie_shouldThrowMovieNotFoundException_whenMovieNotFound() {
        UpdateMovieRequest request = new UpdateMovieRequest("Avatar 2", "Sci-Fi",
                192, 12, BigDecimal.valueOf(350));

        when(movieRepository.getById(99L)).thenReturn(Optional.empty());

        assertThrows(MovieNotFoundException.class, () -> movieService.updateMovie(99L, request));

        verify(movieRepository).getById(99L);
        verify(movieRepository, never()).updateMovie(anyLong(), any(Movie.class));
    }

    @Test
    void updateMovie_shouldThrowMovieNotFoundException_whenRepositoryReturnsEmpty() {
        Movie existingMovie = createMovie();
        UpdateMovieRequest request = new UpdateMovieRequest("Avatar 2", "Sci-Fi", 192,
                12, BigDecimal.valueOf(350));

        when(movieRepository.getById(1L)).thenReturn(Optional.of(existingMovie));
        when(movieRepository.updateMovie(eq(1L), any(Movie.class))).thenReturn(Optional.empty());

        assertThrows(MovieNotFoundException.class, () -> movieService.updateMovie(1L, request));

        verify(movieRepository).getById(1L);
        verify(movieRepository).updateMovie(eq(1L), any(Movie.class));
    }

    @Test
    void updateMovie_shouldThrowMovieAlreadyExistsException_whenTitleBelongsToAnotherMovie() {
        Movie movieToUpdate = new Movie(1L, "Avatar", "Sci-Fi", 162,
                12, BigDecimal.valueOf(300), true);
        Movie anotherMovie = new Movie(2L, "The Dark Knight", "Action", 152,
                16, BigDecimal.valueOf(250), true);
        UpdateMovieRequest request = new UpdateMovieRequest(
                "The Dark Knight", "Sci-Fi", 162, 12, BigDecimal.valueOf(300)
        );

        when(movieRepository.getById(1L)).thenReturn(Optional.of(movieToUpdate));
        when(movieRepository.getAll()).thenReturn(List.of(movieToUpdate, anotherMovie));

        assertThrows(MovieAlreadyExistsException.class, () -> movieService.updateMovie(1L, request));

        verify(movieRepository).getById(1L);
        verify(movieRepository).getAll();
        verify(movieRepository, never()).updateMovie(anyLong(), any(Movie.class));
    }

    @Test
    void removeMovie_shouldRemoveMovie() {
        Movie movie = createMovie();
        movie.setId(12L);

        when(movieRepository.getById(12L)).thenReturn(Optional.of(movie));
        when(screeningRepository.getAll()).thenReturn(createScreeningList());

        movieService.removeMovie(12L);

        verify(movieRepository).getById(12L);
        verify(screeningRepository).getAll();
        verify(movieRepository).removeMovie(12L);
    }

    @Test
    void removeMovie_shouldThrowIllegalArgumentException_whenIdIsNull() {
        assertThrows(IllegalArgumentException.class, () -> movieService.removeMovie(null));

        verifyNoInteractions(movieRepository);
    }

    @Test
    void removeMovie_shouldThrowIllegalArgumentException_whenIdIsLessThanOne() {
        assertThrows(IllegalArgumentException.class, () -> movieService.removeMovie(0L));

        verifyNoInteractions(movieRepository);
    }

    @Test
    void removeMovie_shouldThrowMovieNotFoundException_whenMovieNotFound() {
        when(movieRepository.getById(99L)).thenReturn(Optional.empty());

        assertThrows(MovieNotFoundException.class, () -> movieService.removeMovie(99L));

        verify(movieRepository).getById(99L);
        verify(movieRepository, never()).removeMovie(anyLong());
    }

    @Test
    void removeMovie_shouldThrowMovieIsPresentInScreeningException_whenGivenMovieIsBeingContainedInExistingScreening() {
        Movie movie = createMovie();

        when(movieRepository.getById(movie.getId())).thenReturn(Optional.of(movie));
        when(screeningRepository.getAll()).thenReturn(createScreeningList());

       assertThrows(MovieIsPresentInScreeningException.class, () -> movieService.removeMovie(movie.getId()));

        verify(movieRepository).getById(movie.getId());
        verify(screeningRepository).getAll();
    }


    @Test
    void getFilteredMovies_shouldReturnAllMovies_whenFilterIsEmpty() {
        List<Movie> movies = createList();

        MovieFilterRequest request = new MovieFilterRequest(null,
                null, null, null, null);

        when(movieRepository.getAll()).thenReturn(movies);

        List<MovieResponse> response = movieService.getFilteredMovies(request);

        assertNotNull(response);
        assertEquals(3, response.size());
        assertEquals("Avatar", response.get(0).getTitle());
        assertEquals("Action", response.get(1).getGenre());

        verify(movieRepository).getAll();
    }

    @Test
    void getFilteredMovies_shouldFilterByGenre_whenGenreIsProvided() {
        List<Movie> movies = createList();

        MovieFilterRequest request = new MovieFilterRequest("Sci-Fi",
                null, null, null, null);

        when(movieRepository.getAll()).thenReturn(movies);

        List<MovieResponse> response = movieService.getFilteredMovies(request);

        assertNotNull(response);
        assertEquals(1, response.size());
        assertEquals("Sci-Fi", response.get(0).getGenre());

        verify(movieRepository).getAll();
    }

    @Test
    void getFilteredMovies_shouldThrowIllegalArgumentException_whenRequestIsNull() {
        assertThrows(IllegalArgumentException.class, () -> movieService.getFilteredMovies(null));
    }

    @Test
    void getFilteredMovies_shouldFilterByActive_whenActiveIsProvided() {
        List<Movie> movies = createList();

        MovieFilterRequest request = new MovieFilterRequest(null,
                false, null, null, null);

        when(movieRepository.getAll()).thenReturn(movies);

        List<MovieResponse> response = movieService.getFilteredMovies(request);

        assertNotNull(response);
        assertEquals(1, response.size());
        assertEquals("Drama", response.get(0).getGenre());

        verify(movieRepository).getAll();
    }

    @Test
    void getFilteredMovies_shouldFilterByMinPrice_whenMinPriceIsProvided() {
        List<Movie> movies = createList();

        MovieFilterRequest request = new MovieFilterRequest(null,
                null, BigDecimal.valueOf(300), null, null);

        when(movieRepository.getAll()).thenReturn(movies);

        List<MovieResponse> response = movieService.getFilteredMovies(request);

        assertNotNull(response);
        assertEquals(1, response.size());
        assertEquals("Sci-Fi", response.get(0).getGenre());

        verify(movieRepository).getAll();
    }

    @Test
    void getFilteredMovies_shouldFilterByMaxPrice_whenMaxPriceIsProvided() {
        List<Movie> movies = createList();

        MovieFilterRequest request = new MovieFilterRequest(null,
                null, null, BigDecimal.valueOf(200), null);

        when(movieRepository.getAll()).thenReturn(movies);

        List<MovieResponse> response = movieService.getFilteredMovies(request);

        assertNotNull(response);
        assertEquals(1, response.size());
        assertEquals("Drama", response.get(0).getGenre());

        verify(movieRepository).getAll();
    }

    @Test
    void getFilteredMovies_shouldFilterByTitle_whenTitleIsProvided() {
        List<Movie> movies = createList();

        MovieFilterRequest request = new MovieFilterRequest(null,
                null, null, null, "Forrest Gump");

        when(movieRepository.getAll()).thenReturn(movies);

        List<MovieResponse> response = movieService.getFilteredMovies(request);

        assertNotNull(response);
        assertEquals(1, response.size());
        assertEquals("Drama", response.get(0).getGenre());

        verify(movieRepository).getAll();
    }

    @Test
    void getFilteredMovies_shouldFilterByTitleAndGenre_whenTitleAndGenreIsProvided() {
        List<Movie> movies = createList();

        MovieFilterRequest request = new MovieFilterRequest("Drama",
                null, null, null, "Forrest Gump");

        when(movieRepository.getAll()).thenReturn(movies);

        List<MovieResponse> response = movieService.getFilteredMovies(request);

        assertNotNull(response);
        assertEquals(1, response.size());
        assertEquals("Drama", response.get(0).getGenre());
        assertEquals("Forrest Gump", response.get(0).getTitle());

        verify(movieRepository).getAll();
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

    private List<Movie> createList() {
        return List.of(
                new Movie(
                        1L,
                        "Avatar",
                        "Sci-Fi",
                        162,
                        12,
                        BigDecimal.valueOf(300),
                        true
                ),
                new Movie(
                        2L,
                        "The Dark Knight",
                        "Action",
                        152,
                        16,
                        BigDecimal.valueOf(250),
                        true
                ),
                new Movie(
                        5L,
                        "Forrest Gump",
                        "Drama",
                        142,
                        16,
                        BigDecimal.valueOf(200),
                        false
                )
        );
    }

    private List<Screening> createScreeningList() {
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

}