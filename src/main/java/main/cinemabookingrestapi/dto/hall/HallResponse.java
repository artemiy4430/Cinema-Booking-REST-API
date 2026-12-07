package main.cinemabookingrestapi.dto.hall;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import main.cinemabookingrestapi.entity.Hall;

import java.util.Objects;

public class HallResponse {

    private Long id;

    @NotBlank
    private String name;

    @Min(value = 1, message = "рядов должно быть от 1 до 30")
    @Max(value = 30, message = "рядов должно быть от 1 до 30")
    private int rows;

    @Min(value = 1, message = "сидений должно быть от 1 до 30")
    @Max(value = 30, message = "сидений должно быть от 1 до 30")
    private int seatsPerRows;

    public HallResponse(Long id, String name, int rows, int seatsPerRows) {
        this.id = id;
        this.name = name;
        this.rows = rows;
        this.seatsPerRows = seatsPerRows;
    }

    public HallResponse() {
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public int getRows() {
        return rows;
    }

    public int getSeatsPerRows() {
        return seatsPerRows;
    }

    public void setName(String name) {
        this.name = name;
    }

    public void setRows(int rows) {
        this.rows = rows;
    }

    public void setSeatsPerRows(int seatsPerRows) {
        this.seatsPerRows = seatsPerRows;
    }

    @Override
    public boolean equals(Object o) {
        if (o == null || getClass() != o.getClass()) return false;
        HallResponse that = (HallResponse) o;
        return rows == that.rows && seatsPerRows == that.seatsPerRows && Objects.equals(name, that.name);
    }

    @Override
    public int hashCode() {
        return Objects.hash(name, rows, seatsPerRows);
    }

    public static HallResponse fromEntity(Hall hall) {
        HallResponse response = new HallResponse();

        response.setId(hall.getId());
        response.setName(hall.getName());
        response.setRows(hall.getRows());
        response.setSeatsPerRows(hall.getSeatsPerRow());

        return response;
    }
}
