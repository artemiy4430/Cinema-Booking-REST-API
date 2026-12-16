package main.cinemabookingrestapi.service;

import main.cinemabookingrestapi.config.CinemaLock;
import main.cinemabookingrestapi.dto.hall.CreateHallRequest;
import main.cinemabookingrestapi.dto.hall.HallResponse;
import main.cinemabookingrestapi.dto.hall.UpdateHallRequest;
import main.cinemabookingrestapi.entity.Hall;
import main.cinemabookingrestapi.exception.alreadyExist.HallNameAlreadyExistsException;
import main.cinemabookingrestapi.exception.notFound.HallNotFoundException;
import main.cinemabookingrestapi.exception.isPresentException.HallIsPresentInScreeningException;
import main.cinemabookingrestapi.repository.HallRepository;
import main.cinemabookingrestapi.repository.ScreeningRepository;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

@Service
public class HallService {
    private final HallRepository hallRepository;
    private final ScreeningRepository screeningRepository;
    private final CinemaLock cinemaLock;

    public HallService(HallRepository hallRepository, ScreeningRepository screeningRepository, CinemaLock cinemaLock) {
        this.hallRepository = hallRepository;
        this.screeningRepository = screeningRepository;
        this.cinemaLock = cinemaLock;
    }

    public List<HallResponse> getAll() {
        return hallRepository.getAll().stream().map(HallResponse::fromEntity).toList();
    }

    public HallResponse getById(Long id) {
        if (id == null || id < 1) throw new IllegalArgumentException();

        Hall hall = hallRepository.getById(id)
                .orElseThrow(() -> new HallNotFoundException(id));

        return HallResponse.fromEntity(hall);
    }

    public HallResponse addHall(CreateHallRequest createHallRequest) {
        if (createHallRequest == null) throw new IllegalArgumentException();

        synchronized (cinemaLock) {

            if (hallRepository.getByName(createHallRequest.getName()).isPresent()) {
                throw new HallNameAlreadyExistsException(createHallRequest.getName());
            }

            Hall hall = hallRepository.addHall(createHallRequest.toEntity());

            return HallResponse.fromEntity(hall);
        }
    }

    public HallResponse updateHall(Long id, UpdateHallRequest updateHallRequest) {
        if (updateHallRequest == null) throw new IllegalArgumentException();

        synchronized (cinemaLock) {
            Hall hall = hallRepository.getById(id).orElseThrow(() -> new HallNotFoundException(id));

            boolean isPresentInScreening = screeningRepository.getAll().stream()
                    .anyMatch(s -> Objects.equals(s.getHallId(), id));

            if (isPresentInScreening) throw new HallIsPresentInScreeningException(hall.getId());

            boolean isNameTaken = hallRepository
                    .getAll()
                    .stream().anyMatch(h -> !Objects.equals(hall.getId(), h.getId())
                            && Objects.equals(h.getName(), updateHallRequest.getName()));

            if (isNameTaken) throw new HallNameAlreadyExistsException(updateHallRequest.getName());

            Hall newHall = hallRepository.updateHall(id, updateHallRequest.updateHall(hall))
                    .orElseThrow(IllegalArgumentException::new);

            return HallResponse.fromEntity(newHall);
        }
    }

    public List<HallResponse> filterHallByActive(Boolean isActive) {
        List<Hall> halls = hallRepository.getAll();

        if (isActive != null) {
          halls = halls.stream().filter(h -> h.isActive() == isActive).toList();
        }

        return halls.stream().map(HallResponse::fromEntity).toList();
    }

    public void removeHall(Long id) {
        if (id == null || id < 1) throw new IllegalArgumentException();

        synchronized (cinemaLock) {
            Hall hall = hallRepository.getById(id).orElseThrow(() -> new HallNotFoundException(id));

            hall.setActive(false);
            hallRepository.updateHall(id, hall);
        }
    }
}
