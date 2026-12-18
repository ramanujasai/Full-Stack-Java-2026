package com.sample.dto;

import com.sample.entity.AccessibilityChecklist;
import lombok.*;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ChecklistDto {
    private boolean captionsOrTranscript;
    private boolean keyboardNavigation;
    private boolean altText;
    private boolean readableContrast;
    private boolean accessibleFormat;

    public static ChecklistDto fromEntity(AccessibilityChecklist entity) {
        if (entity == null) {
            return new ChecklistDto();
        }
        return ChecklistDto.builder()
                .captionsOrTranscript(entity.isCaptionsOrTranscript())
                .keyboardNavigation(entity.isKeyboardNavigation())
                .altText(entity.isAltText())
                .readableContrast(entity.isReadableContrast())
                .accessibleFormat(entity.isAccessibleFormat())
                .build();
    }

    public AccessibilityChecklist toEntity() {
        return AccessibilityChecklist.builder()
                .captionsOrTranscript(captionsOrTranscript)
                .keyboardNavigation(keyboardNavigation)
                .altText(altText)
                .readableContrast(readableContrast)
                .accessibleFormat(accessibleFormat)
                .build();
    }
}
