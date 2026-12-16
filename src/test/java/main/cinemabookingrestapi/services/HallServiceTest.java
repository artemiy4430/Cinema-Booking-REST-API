package main.cinemabookingrestapi.services;

import main.cinemabookingrestapi.config.CinemaLock;
import main.cinemabookingrestapi.dto.hall.CreateHallRequest;
import main.cinemabookingrestapi.dto.hall.HallResponse;
import main.cinemabookingrestapi.dto.hall.UpdateHallRequest;
import main.cinemabookingrestapi.entity.Hall;
import main.cinemabookingrestapi.entity.Screening;
import main.cinemabookingrestapi.exception.alreadyExist.HallNameAlreadyExistsException;
import main.cinemabookingrestapi.exception.notFound.HallNotFoundException;
import main.cinemabookingrestapi.exception.isPresentException.HallIsPresentInScreeningException;
import main.cinemabookingrestapi.repository.HallRepository;
import main.cinemabookingrestapi.repository.ScreeningRepository;
import main.cinemabookingrestapi.service.HallService;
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
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class HallServiceTest {

    @Mock
    private HallRepository hallRepository;

    @Mock
    private ScreeningRepository screeningRepository;

    @InjectMocks
    private HallService hallService;

    @Spy
    private CinemaLock cinemaLock = new CinemaLock();

    @Test
    void getAll_shouldReturnEmptyList() {
        when(hallRepository.getAll()).thenReturn(Collections.emptyList());

        List<HallResponse> halls = hallService.getAll();

        assertNotNull(halls);
        assertTrue(halls.isEmpty());

        verify(hallRepository).getAll();
    }

    @Test
    void getAll_shouldReturnListOfHallResponses() {
        List<Hall> hallList = createList();

        when(hallRepository.getAll()).thenReturn(hallList);

        List<HallResponse> halls = hallService.getAll();

        assertNotNull(halls);
        assertEquals(hallList.size(), halls.size());
        assertEquals(1L, halls.get(0).getId());
        assertEquals(hallList.get(0).getName(), halls.get(0).getName());

        verify(hallRepository).getAll();
    }

    @Test
    void getById_shouldReturnHallResponse() {
        Hall hall = createHall();

        when(hallRepository.getById(1L)).thenReturn(Optional.of(hall));

        HallResponse result = hallService.getById(1L);

        assertNotNull(result);
        assertEquals(1L, result.getId());
        assertEquals("Red Hall", result.getName());
        assertEquals(hall.getRows(), result.getRows());
        assertEquals(hall.getSeatsPerRow(), result.getSeatsPerRows());

        verify(hallRepository).getById(1L);
    }

    @Test
    void getById_shouldThrowIllegalArgumentException_whenIdIsLessThanOne() {
        assertThrows(IllegalArgumentException.class, () -> hallService.getById(0L));

        verifyNoInteractions(hallRepository);
    }

    @Test
    void getById_shouldThrowIllegalArgumentException_whenIdIsNull() {
        assertThrows(IllegalArgumentException.class, () -> hallService.getById(null));

        verifyNoInteractions(hallRepository);
    }

    @Test
    void getById_shouldThrowHallNotFoundException_whenNotFound() {
        when(hallRepository.getById(12L)).thenReturn(Optional.empty());

        assertThrows(HallNotFoundException.class, () -> hallService.getById(12L));

        verify(hallRepository).getById(12L);
    }

    @Test
    void addHall_shouldReturnHallResponse() {
        CreateHallRequest request = new CreateHallRequest("IMAX Hall", 15, 25);

        when(hallRepository.addHall(any(Hall.class))).thenAnswer(invocation -> {
            Hall hall = invocation.getArgument(0);
            hall.setId(1L);
            return hall;
        });

        HallResponse result = hallService.addHall(request);

        ArgumentCaptor<Hall> captor = ArgumentCaptor.forClass(Hall.class);
        verify(hallRepository).addHall(captor.capture());
        Hall savedHall = captor.getValue();

        assertEquals("IMAX Hall", savedHall.getName());
        assertEquals(15, savedHall.getRows());
        assertEquals(25, savedHall.getSeatsPerRow());

        assertNotNull(result);
        assertEquals(1L, result.getId());
        assertEquals("IMAX Hall", result.getName());
        assertEquals(15, result.getRows());
        assertEquals(25, result.getSeatsPerRows());
    }

    @Test
    void addHall_shouldThrowIllegalArgumentException_whenRequestIsNull() {
        assertThrows(IllegalArgumentException.class, () -> hallService.addHall(null));

        verifyNoInteractions(hallRepository);
    }

    @Test
    void addHall_shouldThrowHallNameAlreadyExistsException_whenNameExists() {
        CreateHallRequest request = new CreateHallRequest("Red Hall", 8, 12);

        when(hallRepository.getByName("Red Hall")).thenReturn(Optional.of(createHall()));

        assertThrows(HallNameAlreadyExistsException.class, () -> hallService.addHall(request));

        verify(hallRepository).getByName("Red Hall");
        verify(hallRepository, never()).addHall(any(Hall.class));
    }

    @Test
    void updateHall_shouldReturnUpdatedHallResponse() {
        Long hallId = 1L;
        Hall existingHall = new Hall(hallId, "Old Hall", 10, 15, true);
        UpdateHallRequest request = new UpdateHallRequest("New Hall", 12, 20);

        when(hallRepository.getById(hallId)).thenReturn(Optional.of(existingHall));
        when(hallRepository.updateHall(anyLong(), any(Hall.class)))
                .thenAnswer(invocation -> Optional.of(invocation.getArgument(1)));

        HallResponse result = hallService.updateHall(hallId, request);

        ArgumentCaptor<Hall> captor = ArgumentCaptor.forClass(Hall.class);
        verify(hallRepository).updateHall(eq(hallId), captor.capture());
        Hall updatedEntity = captor.getValue();

        assertEquals("New Hall", updatedEntity.getName());
        assertEquals(12, updatedEntity.getRows());
        assertEquals(20, updatedEntity.getSeatsPerRow());
        assertTrue(updatedEntity.isActive());

        assertNotNull(result);
        assertEquals(hallId, result.getId());
        assertEquals("New Hall", result.getName());
        assertEquals(12, result.getRows());
        assertEquals(20, result.getSeatsPerRows());
    }

    @Test
    void updateHall_shouldUpdateSuccessfully_whenNameIsNotChanged() {
        Long hallId = 1L;
        Hall existingHall = new Hall(hallId, "Red Hall", 10, 15, true);
        UpdateHallRequest request = new UpdateHallRequest("Red Hall", 14, 18);

        when(hallRepository.getById(hallId)).thenReturn(Optional.of(existingHall));
        when(hallRepository.updateHall(anyLong(), any(Hall.class)))
                .thenAnswer(invocation -> Optional.of(invocation.getArgument(1)));

        HallResponse result = hallService.updateHall(hallId, request);

        ArgumentCaptor<Hall> captor = ArgumentCaptor.forClass(Hall.class);
        verify(hallRepository).updateHall(eq(hallId), captor.capture());
        Hall passedHall = captor.getValue();

        assertEquals(hallId, passedHall.getId());
        assertEquals("Red Hall", passedHall.getName());
        assertEquals(14, passedHall.getRows());
        assertEquals(18, passedHall.getSeatsPerRow());
        assertTrue(passedHall.isActive());

        assertNotNull(result);
        assertEquals(hallId, result.getId());
        assertEquals("Red Hall", result.getName());
        assertEquals(14, result.getRows());
        assertEquals(18, result.getSeatsPerRows());
    }

    @Test
    void updateHall_shouldThrowIllegalArgumentException_whenRequestIsNull() {
        assertThrows(IllegalArgumentException.class, () -> hallService.updateHall(1L, null));

        verifyNoInteractions(hallRepository);
    }

    @Test
    void updateHall_shouldThrowHallNotFoundException_whenHallNotFound() {
        UpdateHallRequest request = new UpdateHallRequest("Gold Hall", 10, 14);

        when(hallRepository.getById(99L)).thenReturn(Optional.empty());

        assertThrows(HallNotFoundException.class, () -> hallService.updateHall(99L, request));

        verify(hallRepository).getById(99L);
        verify(hallRepository, never()).updateHall(anyLong(), any(Hall.class));
    }

    @Test
    void updateHall_shouldThrowHallIsPresentInScreeningException_whenScreeningContainsGivenHall() {
        Hall hall = createHall();
        List<Screening> screenings = createScreeningList();
        UpdateHallRequest request = new UpdateHallRequest("Gold Hall", 10, 14);

        when(hallRepository.getById(1L)).thenReturn(Optional.of(hall));
        when(screeningRepository.getAll()).thenReturn(screenings);

        assertThrows(HallIsPresentInScreeningException.class, () -> hallService.updateHall(hall.getId(), request));

        verify(hallRepository).getById(1L);
        verify(screeningRepository).getAll();
        verify(hallRepository, never()).updateHall(anyLong(), any(Hall.class));
    }

    @Test
    void updateHall_shouldThrowHallNameAlreadyExistsException_whenNameIsTaken() {
        Hall existingHall = createHall();
        UpdateHallRequest request = new UpdateHallRequest("Blue Hall", 10, 14);

        when(hallRepository.getById(1L)).thenReturn(Optional.of(existingHall));
        when(hallRepository.getAll()).thenReturn(createList());

        assertThrows(HallNameAlreadyExistsException.class, () -> hallService.updateHall(1L, request));

        verify(hallRepository).getById(1L);
        verify(hallRepository).getAll();
        verify(hallRepository, never()).updateHall(anyLong(), any(Hall.class));
    }

    @Test
    void updateHall_shouldThrowIllegalArgumentException_whenRepositoryReturnsEmpty() {
        Hall existingHall = createHall();
        UpdateHallRequest request = new UpdateHallRequest("Gold Hall", 10, 14);

        when(hallRepository.getById(1L)).thenReturn(Optional.of(existingHall));
        when(hallRepository.getAll()).thenReturn(createList());
        when(hallRepository.updateHall(eq(1L), any(Hall.class))).thenReturn(Optional.empty());

        assertThrows(IllegalArgumentException.class, () -> hallService.updateHall(1L, request));

        verify(hallRepository).updateHall(eq(1L), any(Hall.class));
    }

    @Test
    void removeHall_shouldDeactivateHall() {
        Hall hall = createHall();

        when(hallRepository.getById(1L)).thenReturn(Optional.of(hall));

        hallService.removeHall(1L);

        ArgumentCaptor<Hall> hallCaptor = ArgumentCaptor.forClass(Hall.class);
        verify(hallRepository).getById(1L);
        verify(hallRepository).updateHall(eq(1L), hallCaptor.capture());

        assertFalse(hallCaptor.getValue().isActive());
    }

    @Test
    void removeHall_shouldThrowIllegalArgumentException_whenIdIsNull() {
        assertThrows(IllegalArgumentException.class, () -> hallService.removeHall(null));

        verifyNoInteractions(hallRepository);
    }

    @Test
    void removeHall_shouldThrowIllegalArgumentException_whenIdIsZero() {
        assertThrows(IllegalArgumentException.class, () -> hallService.removeHall(0L));

        verifyNoInteractions(hallRepository);
    }

    @Test
    void removeHall_shouldThrowHallNotFoundException_whenHallNotFound() {
        when(hallRepository.getById(99L)).thenReturn(Optional.empty());

        assertThrows(HallNotFoundException.class, () -> hallService.removeHall(99L));

        verify(hallRepository).getById(99L);
        verify(hallRepository, never()).updateHall(anyLong(), any(Hall.class));
    }

    @Test
    void filterHallByActive_shouldReturnAllHalls_whenIsActiveIsNull() {
        Hall activeHall = new Hall(1L, "Hall A", 10, 15, true);
        Hall inactiveHall = new Hall(2L, "Hall B", 8, 12, false);

        when(hallRepository.getAll()).thenReturn(List.of(activeHall, inactiveHall));

        List<HallResponse> result = hallService.filterHallByActive(null);

        assertNotNull(result);
        assertEquals(2, result.size());
        assertEquals(1L, result.get(0).getId());
        assertEquals(2L, result.get(1).getId());

        verify(hallRepository).getAll();
    }

    @Test
    void filterHallByActive_shouldReturnOnlyActiveHalls_whenIsActiveIsTrue() {
        Hall activeHall = new Hall(1L, "Hall A", 10, 15, true);
        Hall inactiveHall = new Hall(2L, "Hall B", 8, 12, false);

        when(hallRepository.getAll()).thenReturn(List.of(activeHall, inactiveHall));

        List<HallResponse> result = hallService.filterHallByActive(true);

        assertNotNull(result);
        assertEquals(1, result.size());
        assertEquals(1L, result.get(0).getId());
        assertEquals(activeHall.getName(), result.get(0).getName());

        verify(hallRepository).getAll();
    }

    @Test
    void filterHallByActive_shouldReturnOnlyInactiveHalls_whenIsActiveIsFalse() {
        Hall activeHall = new Hall(1L, "Hall A", 10, 15, true);
        Hall inactiveHall = new Hall(2L, "Hall B", 8, 12, false);

        when(hallRepository.getAll()).thenReturn(List.of(activeHall, inactiveHall));

        List<HallResponse> result = hallService.filterHallByActive(false);

        assertNotNull(result);
        assertEquals(1, result.size());
        assertEquals(2L, result.get(0).getId());
        assertEquals(inactiveHall.getName(), result.get(0).getName());

        verify(hallRepository).getAll();
    }

    @Test
    void filterHallByActive_shouldReturnEmptyList_whenRepositoryIsEmpty() {
        when(hallRepository.getAll()).thenReturn(List.of());

        List<HallResponse> result = hallService.filterHallByActive(true);

        assertNotNull(result);
        assertTrue(result.isEmpty());

        verify(hallRepository).getAll();
    }

    private Hall createHall() {
        return new Hall(1L, "Red Hall", 8, 12, true);
    }

    private List<Hall> createList() {
        return List.of(
                new Hall(
                        1L,
                        "Red Hall",
                        8,
                        12,
                        true
                ),
                new Hall(
                        2L,
                        "Blue Hall",
                        11,
                        10,
                        true
                ),
                new Hall(
                        3L,
                        "Purple Hall",
                        9,
                        12,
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
