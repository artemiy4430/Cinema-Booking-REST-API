package main.cinemabookingrestapi.controller;

import jakarta.validation.Valid;
import main.cinemabookingrestapi.dto.hall.CreateHallRequest;
import main.cinemabookingrestapi.dto.hall.HallResponse;
import main.cinemabookingrestapi.dto.hall.UpdateHallRequest;
import main.cinemabookingrestapi.entity.Hall;
import main.cinemabookingrestapi.service.HallService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("api/halls")
public class HallController {
    private final HallService hallService;

    public HallController(HallService hallService) {
        this.hallService = hallService;
    }

    @GetMapping
    public ResponseEntity<List<HallResponse>> getAll() {
        return ResponseEntity.ok(hallService.getAll());
    }

    @GetMapping("/{id}")
    public ResponseEntity<HallResponse> getById(@PathVariable Long id) {
        return ResponseEntity.ok(hallService.getById(id));
    }

    @GetMapping
    public ResponseEntity<List<HallResponse>> filterHallByActive(@RequestParam(required = false) Boolean isActive) {
        List<HallResponse> halls = hallService.filterHallByActive(isActive);

        return ResponseEntity.ok(halls);
    }

    @PostMapping
    public ResponseEntity<HallResponse> addHall(@Valid @RequestBody CreateHallRequest request) {
        HallResponse response = hallService.addHall(request);

        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @PutMapping("/{id}")
    public ResponseEntity<HallResponse> updateHall(@PathVariable Long id, @Valid @RequestBody UpdateHallRequest request) {
        HallResponse response = hallService.updateHall(id, request);

        return ResponseEntity.status(HttpStatus.ACCEPTED).body(response);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> removeHall(@PathVariable Long id) {
        hallService.removeHall(id);

        return ResponseEntity.noContent().build();
    }
}
