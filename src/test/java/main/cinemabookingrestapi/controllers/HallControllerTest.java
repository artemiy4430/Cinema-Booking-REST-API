package main.cinemabookingrestapi.controllers;

import main.cinemabookingrestapi.controller.HallController;
import main.cinemabookingrestapi.dto.hall.CreateHallRequest;
import main.cinemabookingrestapi.dto.hall.HallResponse;
import main.cinemabookingrestapi.dto.hall.UpdateHallRequest;
import main.cinemabookingrestapi.entity.Hall;
import main.cinemabookingrestapi.exception.alreadyExist.HallNameAlreadyExistsException;
import main.cinemabookingrestapi.exception.notFound.HallNotFoundException;
import main.cinemabookingrestapi.service.HallService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.util.Collections;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class HallControllerTest {

    @Mock
    private HallService hallService;

    @InjectMocks
    private HallController hallController;

    @Test
    void getAll_shouldReturnAllHalls() {
        List<HallResponse> expectedHalls = createListHalls().stream()
                .map(HallResponse::fromEntity)
                .toList();

        when(hallService.getAll()).thenReturn(expectedHalls);

        ResponseEntity<List<HallResponse>> response = hallController.getAll();

        assertNotNull(response);
        assertNotNull(response.getBody());
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isSameAs(expectedHalls);
        assertEquals(3, response.getBody().size());
        assertEquals(1L, response.getBody().get(0).getId());

        verify(hallService).getAll();
    }

    @Test
    void getAll_shouldReturnEmptyList_whenServiceReturnsEmptyList() {
        when(hallService.getAll()).thenReturn(Collections.emptyList());

        ResponseEntity<List<HallResponse>> response = hallController.getAll();

        assertNotNull(response);
        assertNotNull(response.getBody());
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertTrue(response.getBody().isEmpty());

        verify(hallService).getAll();
    }

    @Test
    void getById_shouldReturnOk_whenHallExists() {
        HallResponse hallResponse = HallResponse.fromEntity(createHall());

        when(hallService.getById(hallResponse.getId())).thenReturn(hallResponse);

        ResponseEntity<HallResponse> response = hallController.getById(hallResponse.getId());

        assertNotNull(response);
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isSameAs(hallResponse);

        verify(hallService).getById(hallResponse.getId());
    }

    @Test
    void getById_shouldThrowHallNotFoundException_whenHallDoesNotExist() {
        Long incorrectId = 99L;

        when(hallService.getById(incorrectId)).thenThrow(new HallNotFoundException(incorrectId));

        assertThrows(HallNotFoundException.class, () -> hallController.getById(incorrectId));

        verify(hallService).getById(incorrectId);
    }

    @Test
    void addHall_shouldReturnStatusCreatedAndHallResponse_whenRequestIsValid() {
        Long hallId = 1L;
        CreateHallRequest request = new CreateHallRequest("Green Hall", 10, 15);
        HallResponse expectedResponse = new HallResponse(hallId, "Green Hall", 10, 15);

        when(hallService.addHall(request)).thenReturn(expectedResponse);

        ResponseEntity<HallResponse> response = hallController.addHall(request);

        assertNotNull(response);
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(response.getBody()).isSameAs(expectedResponse);

        verify(hallService).addHall(request);
    }

    @Test
    void addHall_shouldThrowIllegalArgumentException_whenRequestIsNull() {
        when(hallService.addHall(null)).thenThrow(new IllegalArgumentException());

        assertThrows(IllegalArgumentException.class, () -> hallController.addHall(null));

        verify(hallService).addHall(null);
    }

    @Test
    void addHall_shouldThrowHallNameAlreadyExistsException_whenNameExists() {
        CreateHallRequest request = new CreateHallRequest("Red Hall", 8, 12);

        when(hallService.addHall(request)).thenThrow(new HallNameAlreadyExistsException(request.getName()));

        assertThrows(HallNameAlreadyExistsException.class, () -> hallController.addHall(request));

        verify(hallService).addHall(request);
    }

    @Test
    void updateHall_shouldReturnStatusAcceptedAndHallResponse_whenRequestIsValid() {
        Long hallId = 1L;
        UpdateHallRequest request = new UpdateHallRequest("Gold Hall", 10, 14);
        HallResponse expectedResponse = new HallResponse(hallId, "Gold Hall", 10, 14);

        when(hallService.updateHall(hallId, request)).thenReturn(expectedResponse);

        ResponseEntity<HallResponse> response = hallController.updateHall(hallId, request);

        assertNotNull(response);
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.ACCEPTED);
        assertThat(response.getBody()).isSameAs(expectedResponse);

        verify(hallService).updateHall(hallId, request);
    }

    @Test
    void updateHall_shouldThrowIllegalArgumentException_whenRequestIsNull() {
        Long hallId = 1L;

        when(hallService.updateHall(hallId, null)).thenThrow(new IllegalArgumentException());

        assertThrows(IllegalArgumentException.class, () -> hallController.updateHall(hallId, null));

        verify(hallService).updateHall(hallId, null);
    }

    @Test
    void updateHall_shouldThrowHallNotFoundException_whenHallDoesNotExist() {
        Long incorrectId = 99L;
        UpdateHallRequest request = new UpdateHallRequest("Gold Hall", 10, 14);

        when(hallService.updateHall(incorrectId, request)).thenThrow(new HallNotFoundException(incorrectId));

        assertThrows(HallNotFoundException.class, () -> hallController.updateHall(incorrectId, request));

        verify(hallService).updateHall(incorrectId, request);
    }

    @Test
    void updateHall_shouldThrowHallNameAlreadyExistsException_whenNameIsTaken() {
        Long hallId = 1L;
        UpdateHallRequest request = new UpdateHallRequest("Blue Hall", 10, 14);

        when(hallService.updateHall(hallId, request)).thenThrow(new HallNameAlreadyExistsException(request.getName()));

        assertThrows(HallNameAlreadyExistsException.class, () -> hallController.updateHall(hallId, request));

        verify(hallService).updateHall(hallId, request);
    }

    @Test
    void removeHall_shouldReturnNoContent_whenHallExists() {
        Long hallId = 1L;

        ResponseEntity<Void> response = hallController.removeHall(hallId);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NO_CONTENT);

        verify(hallService).removeHall(hallId);
    }

    @Test
    void removeHall_shouldThrowHallNotFoundException_whenHallDoesNotExist() {
        Long incorrectId = 99L;

        doThrow(new HallNotFoundException(incorrectId)).when(hallService).removeHall(incorrectId);

        assertThrows(HallNotFoundException.class, () -> hallController.removeHall(incorrectId));

        verify(hallService).removeHall(incorrectId);
    }

    @Test
    void filterHallByActive_shouldReturnOkAndAllHalls_whenIsActiveIsNull() {
        Hall activeHall = new Hall();
        activeHall.setId(1L);
        activeHall.setName("Hall A");
        activeHall.setActive(true);

        Hall inactiveHall = new Hall();
        inactiveHall.setId(2L);
        inactiveHall.setName("Hall B");
        inactiveHall.setActive(false);

        List<HallResponse> expectedHalls = List.of(
                HallResponse.fromEntity(activeHall),
                HallResponse.fromEntity(inactiveHall)
        );

        when(hallService.filterHallByActive(null)).thenReturn(expectedHalls);

        ResponseEntity<List<HallResponse>> response = hallController.filterHallByActive(null);

        assertNotNull(response);
        assertNotNull(response.getBody());
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isSameAs(expectedHalls);
        assertEquals(2, response.getBody().size());
        assertEquals(1L, response.getBody().get(0).getId());
        assertEquals(2L, response.getBody().get(1).getId());

        verify(hallService).filterHallByActive(null);
    }

    @Test
    void filterHallByActive_shouldReturnOkAndActiveHalls_whenIsActiveIsTrue() {
        Hall activeHall = new Hall();
        activeHall.setId(1L);
        activeHall.setName("Hall A");
        activeHall.setActive(true);

        List<HallResponse> expectedHalls = List.of(
                HallResponse.fromEntity(activeHall)
        );

        when(hallService.filterHallByActive(true)).thenReturn(expectedHalls);

        ResponseEntity<List<HallResponse>> response = hallController.filterHallByActive(true);

        assertNotNull(response);
        assertNotNull(response.getBody());
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isSameAs(expectedHalls);
        assertEquals(1, response.getBody().size());
        assertEquals(activeHall.getName(), response.getBody().get(0).getName());

        verify(hallService).filterHallByActive(true);
    }

    @Test
    void filterHallByActive_shouldReturnOkAndInactiveHalls_whenIsActiveIsFalse() {
        Hall inactiveHall = new Hall();
        inactiveHall.setId(2L);
        inactiveHall.setName("Hall B");
        inactiveHall.setActive(false);

        List<HallResponse> expectedHalls = List.of(
                HallResponse.fromEntity(inactiveHall)
        );

        when(hallService.filterHallByActive(false)).thenReturn(expectedHalls);

        ResponseEntity<List<HallResponse>> response = hallController.filterHallByActive(false);

        assertNotNull(response);
        assertNotNull(response.getBody());
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isSameAs(expectedHalls);
        assertEquals(1, response.getBody().size());
        assertEquals(inactiveHall.getName(), response.getBody().get(0).getName());

        verify(hallService).filterHallByActive(false);
    }

    @Test
    void filterHallByActive_shouldReturnOkAndEmptyList_whenNoHallsMatch() {
        List<HallResponse> expectedHalls = List.of();

        when(hallService.filterHallByActive(false)).thenReturn(expectedHalls);

        ResponseEntity<List<HallResponse>> response = hallController.filterHallByActive(false);

        assertNotNull(response);
        assertNotNull(response.getBody());
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isSameAs(expectedHalls);
        assertTrue(response.getBody().isEmpty());

        verify(hallService).filterHallByActive(false);
    }

    private Hall createHall() {
        return new Hall(1L, "Red Hall", 8, 12, true);
    }

    private List<Hall> createListHalls() {
        return List.of(
                new Hall(1L, "Red Hall", 8, 12, true),
                new Hall(2L, "Blue Hall", 11, 10, true),
                new Hall(3L, "Purple Hall", 9, 12, false)
        );
    }
}