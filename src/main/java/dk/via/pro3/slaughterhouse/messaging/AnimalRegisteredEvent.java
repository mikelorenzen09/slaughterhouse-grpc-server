package dk.via.pro3.slaughterhouse.messaging;

import java.math.BigDecimal;
import java.time.LocalDate;

public record AnimalRegisteredEvent(String registrationNumber, String species, BigDecimal weightKg, LocalDate arrivalDate, String origin) {}