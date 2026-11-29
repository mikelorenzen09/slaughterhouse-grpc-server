package dk.via.pro3.station3.dto;

import java.util.List;

public record ProductRequest(String productType, String name, List<Integer> partIds) {
}
