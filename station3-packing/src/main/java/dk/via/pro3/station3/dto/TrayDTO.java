package dk.via.pro3.station3.dto;

import java.time.LocalDateTime;

public record TrayDTO(Integer trayId,
                      String partType,
                      LocalDateTime receivedAt,
                      int partCount,
                      int availablePartCount) {
}
