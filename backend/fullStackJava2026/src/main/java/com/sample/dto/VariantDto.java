package com.sample.dto;

import lombok.*;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class VariantDto {
    private Long id;
    private String languageCode;
    private String url;
    private Double fileSizeMb;
    private String format;
    private String formatGroup;
    private boolean lowBandwidth;
}
