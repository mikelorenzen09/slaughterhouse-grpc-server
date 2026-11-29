package dk.via.pro3.traceability.service;

import dk.via.pro3.traceability.messaging.AnimalRegisteredEvent;
import dk.via.pro3.traceability.messaging.ProductPackedEvent;
import dk.via.pro3.traceability.messaging.TrayClosedEvent;
import dk.via.pro3.traceability.model.TraceAnimal;
import dk.via.pro3.traceability.model.TracePart;
import dk.via.pro3.traceability.model.TraceProduct;
import dk.via.pro3.traceability.model.TraceTray;
import dk.via.pro3.traceability.repository.TraceAnimalRepository;
import dk.via.pro3.traceability.repository.TracePartRepository;
import dk.via.pro3.traceability.repository.TraceProductRepository;
import dk.via.pro3.traceability.repository.TraceTrayRepository;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class TraceabilityService {
    private final TraceAnimalRepository animals;
    private final TraceTrayRepository trays;
    private final TraceProductRepository products;
    private final TracePartRepository parts;

    public TraceabilityService(TraceAnimalRepository animals, TraceTrayRepository trays, TraceProductRepository products, TracePartRepository parts) {
        this.animals = animals; this.trays = trays; this.products = products; this.parts = parts;
    }

    @Transactional public void receiveAnimal(AnimalRegisteredEvent event) {
        if (animals.existsById(event.registrationNumber())) return;
        TraceAnimal animal = new TraceAnimal();
        animal.setRegistrationNumber(event.registrationNumber()); animal.setSpecies(event.species());
        animal.setWeightKg(event.weightKg()); animal.setArrivalDate(event.arrivalDate()); animal.setOrigin(event.origin());
        animals.save(animal);
    }

    @Transactional public void receiveTray(TrayClosedEvent event) {
        TraceTray tray = trays.findById(event.trayId()).orElseGet(TraceTray::new);
        tray.setTrayId(event.trayId()); tray.setPartType(event.partType()); tray.setMaxCapacityKg(event.maxCapacityKg());
        tray = trays.save(tray);
        for (TrayClosedEvent.PartInfo info : event.parts()) {
            TracePart part = parts.findById(info.partId()).orElseGet(TracePart::new); part.setPartId(info.partId()); part.setTray(tray);
            part.setAnimalRegistrationNumber(info.animalRegistrationNumber()); part.setPartType(event.partType()); part.setWeightKg(info.weightKg());
            parts.save(part);
        }
    }

    @Transactional public void receiveProduct(ProductPackedEvent event) {
        if (products.existsById(event.productId())) return;
        TraceProduct product = new TraceProduct(); product.setProductId(event.productId()); product.setProductType(event.productType());
        product.setName(event.name()); product.setPackagedDate(event.packagedDate()); product = products.save(product);
        for (ProductPackedEvent.PartInfo info : event.parts()) {
            TracePart part = parts.findById(info.partId()).orElseGet(TracePart::new);
            part.setPartId(info.partId()); part.setProduct(product); part.setAnimalRegistrationNumber(info.animalRegistrationNumber());
            part.setPartType(info.partType()); part.setWeightKg(info.weightKg());
            if (part.getTray() == null) {
                TraceTray tray = trays.findById(info.trayId()).orElseGet(() -> { TraceTray received = new TraceTray(); received.setTrayId(info.trayId()); received.setPartType(info.partType()); return trays.save(received); });
                part.setTray(tray);
            }
            parts.save(part);
        }
    }

    @Transactional(readOnly = true) public List<String> getAnimalsByProduct(int productId) {
        return products.existsById(productId) ? parts.findAnimalNumbersByProductId(productId) : List.of();
    }

    @Transactional(readOnly = true) public List<TraceProduct> getProductsByAnimal(String registrationNumber) {
        return parts.findProductsByAnimal(registrationNumber);
    }
}