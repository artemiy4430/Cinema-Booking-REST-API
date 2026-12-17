package main.cinemabookingrestapi.repositories;

import main.cinemabookingrestapi.entity.Hall;
import main.cinemabookingrestapi.repository.json.JsonHallRepository;
import main.cinemabookingrestapi.repository.json.JsonMaxIdRepository;
import tools.jackson.databind.json.JsonMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.junit.jupiter.api.Assertions.*;

public class JsonHallRepositoryTest {

    @TempDir
    Path tempDir;

    private JsonHallRepository repository;
    private JsonMaxIdRepository maxIdRepository;

    @BeforeEach
    void setUp() {
        JsonMapper jsonMapper = new JsonMapper();

        Path maxIdsFile = tempDir.resolve("temp_max_ids.json");
        maxIdRepository = new JsonMaxIdRepository(jsonMapper, maxIdsFile.toString());

        Path file = tempDir.resolve("temp_halls.json");
        repository = new JsonHallRepository(jsonMapper, file.toString(), maxIdRepository);
    }

    @Test
    void getAll_shouldReturnEmptyList_whenFileDoesNotExist() {
        Path nonExistentFile = tempDir.resolve("non_existent_halls.json");
        JsonHallRepository emptyRepo = new JsonHallRepository(new JsonMapper(), nonExistentFile.toString(), maxIdRepository);

        assertDoesNotThrow(() -> Files.deleteIfExists(nonExistentFile));
        assertFalse(Files.exists(nonExistentFile));

        List<Hall> result = emptyRepo.getAll();

        assertNotNull(result);
        assertTrue(result.isEmpty());
    }

    @Test
    void getAll_shouldReturnListOfHalls() {
        Hall hall1 = createHall();
        Hall hall2 = new Hall(2L, "Blue Hall", 10, 15, true);

        repository.addHall(hall1);
        repository.addHall(hall2);

        List<Hall> halls = repository.getAll();

        assertNotNull(halls);
        assertEquals(2, halls.size());
        assertEquals(1L, halls.get(0).getId());
        assertEquals(2L, halls.get(1).getId());
    }

    @Test
    void getById_shouldReturnEmptyOptional_whenHallIsNotFound() {
        Long incorrectId = 12L;

        Optional<Hall> hall = repository.getById(incorrectId);

        assertNotNull(hall);
        assertTrue(hall.isEmpty());
    }

    @Test
    void getById_shouldReturnOptionalOfHall() {
        Hall hall = createHall();
        repository.addHall(hall);

        Optional<Hall> hallOptional = repository.getById(hall.getId());

        assertNotNull(hallOptional);
        assertTrue(hallOptional.isPresent());
        assertEquals(hall.getId(), hallOptional.get().getId());
    }

    @Test
    void addHall_shouldGenerateIdAndAddEntityInFile() {
        Hall hall = createHall();
        hall.setId(null);

        Hall addedHall = repository.addHall(hall);

        assertNotNull(addedHall.getId());
        assertEquals(hall.getName(), addedHall.getName());
        assertEquals(1, repository.getAll().size());

        Hall loadedHall = repository.getById(addedHall.getId()).orElseThrow();
        assertThat(loadedHall).usingRecursiveComparison().isEqualTo(addedHall);
    }

    @Test
    void updateHall_shouldReturnEmptyOptional_whenHallIsNotFound() {
        Long incorrectId = 12L;
        Hall hall = createHall();

        Optional<Hall> hallOptional = repository.updateHall(incorrectId, hall);

        assertNotNull(hallOptional);
        assertTrue(hallOptional.isEmpty());
    }

    @Test
    void updateHall_shouldReturnEmptyOptional_whenIdIsZero() {
        Long incorrectId = 0L;
        Hall hall = createHall();

        Optional<Hall> hallOptional = repository.updateHall(incorrectId, hall);

        assertNotNull(hallOptional);
        assertTrue(hallOptional.isEmpty());
    }

    @Test
    void updateHall_shouldReturnOptionalOfUpdatedHall() {
        Hall hall = createHall();
        repository.addHall(hall);

        Hall updatedHall = new Hall(
                hall.getId(),
                "VIP Red Hall",
                6,
                10,
                false
        );

        Optional<Hall> hallOptional = repository.updateHall(hall.getId(), updatedHall);

        assertNotNull(hallOptional);
        assertTrue(hallOptional.isPresent());
        assertEquals(updatedHall.getId(), hallOptional.get().getId());
        assertEquals(updatedHall.getName(), hallOptional.get().getName());

        List<Hall> hallsInFile = repository.readEntities();
        assertEquals(1, hallsInFile.size());
        Hall persisted = hallsInFile.get(0);
        assertEquals(hall.getId(), persisted.getId());
        assertEquals("VIP Red Hall", persisted.getName());
        assertEquals(6, persisted.getRows());
        assertEquals(10, persisted.getSeatsPerRow());
        assertFalse(persisted.isActive());
    }

    @Test
    void removeHall_shouldReturnFalse_whenHallIsNotPresent() {
        Long incorrectId = 12L;

        boolean result = repository.removeHall(incorrectId);

        assertFalse(result);
    }

    @Test
    void removeHall_shouldReturnTrue() {
        Hall hall = createHall();
        repository.addHall(hall);

        boolean result = repository.removeHall(hall.getId());

        assertTrue(result);
    }

    @Test
    void deleteHall_shouldRemoveHallFromFile() {
        Hall hall1 = repository.addHall(new Hall(null, "Red Hall", 10, 15, true));
        Hall hall2 = repository.addHall(new Hall(null, "Blue Hall", 8, 12, true));
        boolean deleted = repository.removeHall(hall1.getId());

        assertTrue(deleted);
        assertTrue(repository.getById(hall1.getId()).isEmpty());

        List<Hall> hallsInFile = repository.readEntities();
        assertEquals(1, hallsInFile.size());
        assertEquals(hall2.getId(), hallsInFile.get(0).getId());
    }

    @Test
    void getByName_shouldReturnHall_whenHallWithNameExists() {
        repository.addHall(new Hall(null, "Red Hall", 10, 15, true));
        repository.addHall(new Hall(null, "Blue Hall", 8, 12, true));

        Optional<Hall> result = repository.getByName("Red Hall");

        assertTrue(result.isPresent());
        assertEquals("Red Hall", result.get().getName());
        assertEquals(10, result.get().getRows());
    }

    @Test
    void getByName_shouldReturnEmptyOptional_whenHallDoesNotExist() {
        repository.addHall(new Hall(null, "Red Hall", 10, 15, true));

        Optional<Hall> result = repository.getByName("unknown name");

        assertTrue(result.isEmpty());
    }

    private Hall createHall() {
        return new Hall(1L, "Red Hall", 8, 12, true);
    }
}
