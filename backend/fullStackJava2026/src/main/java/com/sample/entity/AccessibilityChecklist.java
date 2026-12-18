package com.sample.entity;

import jakarta.persistence.Embeddable;
import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Embeddable
public class AccessibilityChecklist {
    private boolean captionsOrTranscript;
    private boolean keyboardNavigation;
    private boolean altText;
    private boolean readableContrast;
    private boolean accessibleFormat;

    public boolean allVerified() {
        return captionsOrTranscript && keyboardNavigation && altText && readableContrast && accessibleFormat;
    }
}
