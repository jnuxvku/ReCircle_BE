package com.recircle.post;

import com.fasterxml.jackson.annotation.JsonFormat;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalTime;
import java.util.List;

/** Body of POST /posts. The position must be in or around Da Nang. {@code windowFrom} and {@code windowTo} replace {@code windowIdx} when both are sent. */
public record NewPost(
        @NotBlank @Size(max = 120) String title,
        @Size(max = 1000) String desc,
        @NotNull Category cat,
        @NotNull Material material,
        @NotNull @DecimalMin("0.01") @DecimalMax("500") Double kg,
        @NotNull @Min(1) @Max(9999) Integer qty,
        @NotNull @Min(0) @Max(2) Integer windowIdx,
        @JsonFormat(pattern = "HH:mm") LocalTime windowFrom,
        @JsonFormat(pattern = "HH:mm") LocalTime windowTo,
        @NotNull Boolean door,
        @NotBlank @Size(max = 100) String area,
        @NotBlank @Size(max = 200) String address,
        @NotNull @DecimalMin("15.8") @DecimalMax("16.3") Double lat,
        @NotNull @DecimalMin("107.8") @DecimalMax("108.5") Double lng,
        @Size(max = 5) List<String> photos) {}
