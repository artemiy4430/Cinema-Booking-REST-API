package main.cinemabookingrestapi.controller;

import jakarta.validation.Valid;
import main.cinemabookingrestapi.dto.screening.CreateScreeningRequest;
import main.cinemabookingrestapi.dto.screening.ScreeningFilterRequest;
import main.cinemabookingrestapi.dto.screening.ScreeningResponse;
import main.cinemabookingrestapi.service.ScreeningService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;

@RestController
@RequestMapping("api/screenings")
public class ScreeningController {

    private final ScreeningService screeningService;

    public ScreeningController(ScreeningService screeningService) {
        this.screeningService = screeningService;
    }

    @GetMapping
    public ResponseEntity<List<ScreeningResponse>> getScreenings(@RequestParam(required = false) Long movieId,
                                                                 @RequestParam(required = false) Long hallId,
                                                                 @RequestParam(required = false) LocalDateTime startAt,
                                                                 @RequestParam(required = false) Boolean isActive
    ) {
        ScreeningFilterRequest request = new ScreeningFilterRequest(movieId, hallId, startAt, isActive);

        List<ScreeningResponse> filterList = screeningService.getFilteredScreenings(request);

        return ResponseEntity.status(HttpStatus.OK).body(filterList);
    }

    @GetMapping("/{id}")
    public ResponseEntity<ScreeningResponse> getById(@PathVariable Long id) {
        return ResponseEntity.ok(screeningService.getById(id));
    }

    @GetMapping("/{id}/by-screenings")
    public ResponseEntity<List<String>> getAvailableSeats(@PathVariable Long id) {
        return ResponseEntity.ok(screeningService.getAvailableSeats(id));
    }

    @PostMapping
    public ResponseEntity<ScreeningResponse> addScreening(@Valid @RequestBody CreateScreeningRequest request) {
        ScreeningResponse response = screeningService.addScreening(request);

        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> removeScreening(@PathVariable Long id) {
        screeningService.removeScreening(id);

        return ResponseEntity.noContent().build();
    }
}
