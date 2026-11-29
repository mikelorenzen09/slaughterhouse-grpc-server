package dk.via.pro3.station3.service;

import dk.via.pro3.station3.dto.PartDTO;
import dk.via.pro3.station3.dto.ProductDTO;
import dk.via.pro3.station3.dto.ProductRequest;
import dk.via.pro3.station3.dto.TrayDTO;
import dk.via.pro3.station3.messaging.TrayClosedEvent;

import java.util.List;

public interface PackingService {
    boolean receiveTray(TrayClosedEvent event);
    TrayDTO getTray(int trayId);
    List<TrayDTO> getAllTrays();
    List<PartDTO> getAvailableParts(String partType);

    ProductDTO packProduct(ProductRequest request);
    ProductDTO getProduct(int productId);
    List<ProductDTO> getAllProducts();
    List<ProductDTO> getProductsByAnimal(String animalRegistrationNumber);
}
