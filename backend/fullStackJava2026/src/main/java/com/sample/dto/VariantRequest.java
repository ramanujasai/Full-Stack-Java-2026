package com.sample.dto;

import com.fasterxml.jackson.annotation.JsonAlias;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.*;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class VariantRequest {
    @NotBlank(message = "Language code is required")
    @Size(max = 16, message = "Language code must be at most 16 characters")
    @JsonAlias({"language_code", "language"})
    private String languageCode;

    @NotBlank(message = "Variant URL is required")
    @Size(max = 1000, message = "Variant URL must be at most 1000 characters")
    private String url;

    @DecimalMin(value = "0.0", message = "File size cannot be negative")
    @JsonAlias("file_size_mb")
    private Double fileSizeMb;

    @NotBlank(message = "Variant format is required")
    private String format;
}
