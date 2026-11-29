package dk.via.pro3.station3.service;

import dk.via.pro3.station3.dto.PartDTO;
import dk.via.pro3.station3.dto.ProductDTO;
import dk.via.pro3.station3.dto.ProductRequest;
import dk.via.pro3.station3.dto.TrayDTO;
import dk.via.pro3.station3.messaging.TrayClosedEvent;
import dk.via.pro3.station3.model.Part;
import dk.via.pro3.station3.model.Product;
import dk.via.pro3.station3.model.ProductType;
import dk.via.pro3.station3.model.Tray;
import dk.via.pro3.station3.repository.PartRepository;
import dk.via.pro3.station3.repository.ProductRepository;
import dk.via.pro3.station3.repository.TrayRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

@Service
public class PackingServiceImpl implements PackingService {
    private final TrayRepository trayRepository;
    private final PartRepository partRepository;
    private final ProductRepository productRepository;
    private final List<String> halfAnimalParts;

    public PackingServiceImpl(TrayRepository trayRepository, PartRepository partRepository,
                              ProductRepository productRepository,
                              @Value("${station3.half-animal.parts}") List<String> halfAnimalParts) {
        this.trayRepository = trayRepository;
        this.partRepository = partRepository;
        this.productRepository = productRepository;
        this.halfAnimalParts = halfAnimalParts.stream().map(PackingServiceImpl::normalize).sorted().toList();
    }

    @Override
    @Transactional
    public boolean receiveTray(TrayClosedEvent event) {
        validate(event);
        if (trayRepository.existsById(event.trayId())) {
            return false;
        }

        Tray tray = new Tray();
        tray.setTrayId(event.trayId());
        tray.setPartType(normalize(event.partType()));
        tray.setReceivedAt(LocalDateTime.now());
        for (TrayClosedEvent.PartInfo info : event.parts()) {
            Part part = new Part();
            part.setPartId(info.partId());
            part.setTray(tray);
            part.setAnimalRegistrationNumber(info.animalRegistrationNumber().trim());
            part.setPartType(tray.getPartType());
            part.setWeightKg(info.weightKg());
            tray.getParts().add(part);
        }
        trayRepository.save(tray);
        return true;
    }

    @Override
    @Transactional(readOnly = true)
    public TrayDTO getTray(int trayId) {
        return trayRepository.findById(trayId).map(PackingServiceImpl::toDTO).orElse(null);
    }

    @Override
    @Transactional(readOnly = true)
    public List<TrayDTO> getAllTrays() {
        return trayRepository.findAll().stream().map(PackingServiceImpl::toDTO).toList();
    }

    @Override
    public List<PartDTO> getAvailableParts(String partType) {
        List<Part> parts = isBlank(partType)
                ? partRepository.findByProductIsNullOrderByPartId()
                : partRepository.findByProductIsNullAndPartTypeOrderByPartId(normalize(partType));
        return parts.stream().map(PackingServiceImpl::toDTO).toList();
    }

    @Override
    @Transactional
    public ProductDTO packProduct(ProductRequest request) {
        ProductType type = parseType(request.productType());
        List<Integer> partIds = request.partIds();
        if (partIds == null || partIds.isEmpty() || partIds.stream().anyMatch(Objects::isNull)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "At least one part id is required");
        }
        if (new HashSet<>(partIds).size() != partIds.size()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "A part id is listed twice");
        }
        if (request.name() != null && request.name().length() > 255) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Name is longer than 255 characters");
        }

        List<Part> parts = partRepository.findByPartIdInOrderByPartId(partIds);
        if (parts.size() != partIds.size()) {
            Set<Integer> missing = new HashSet<>(partIds);
            parts.forEach(p -> missing.remove(p.getPartId()));
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Parts not found: " + missing);
        }
        List<Integer> taken = parts.stream().filter(p -> p.getProduct() != null).map(Part::getPartId).toList();
        if (!taken.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Parts already packed: " + taken);
        }
        checkRule(type, parts);

        Product product = new Product();
        product.setProductType(type);
        product.setName(isBlank(request.name()) ? defaultName(type, parts) : request.name().trim());
        product.setPackagedDate(LocalDate.now());
        product.setTotalWeightKg(parts.stream().map(Part::getWeightKg).reduce(BigDecimal.ZERO, BigDecimal::add));
        Product saved = productRepository.save(product);

        for (Part part : parts) {
            part.setProduct(saved);
            saved.getParts().add(part);
        }
        partRepository.saveAll(parts);
        return toDTO(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public ProductDTO getProduct(int productId) {
        return productRepository.findById(productId).map(PackingServiceImpl::toDTO).orElse(null);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ProductDTO> getAllProducts() {
        return productRepository.findAll().stream().map(PackingServiceImpl::toDTO).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<ProductDTO> getProductsByAnimal(String animalRegistrationNumber) {
        return productRepository.findDistinctByParts_AnimalRegistrationNumberOrderByProductId(animalRegistrationNumber)
                .stream().map(PackingServiceImpl::toDTO).toList();
    }

    private void checkRule(ProductType type, List<Part> parts) {
        List<String> types = parts.stream().map(Part::getPartType).sorted().toList();
        if (type == ProductType.SAME_TYPE && types.stream().distinct().count() > 1) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "A SAME_TYPE product takes one part type, got " + types.stream().distinct().toList());
        }
        if (type == ProductType.HALF_ANIMAL && !types.equals(halfAnimalParts)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "A half animal needs one of each: " + halfAnimalParts + ", got " + types);
        }
    }

    private static void validate(TrayClosedEvent event) {
        boolean valid = event != null && event.trayId() != null && !isBlank(event.partType())
                && event.partType().length() <= 255 && event.parts() != null && !event.parts().isEmpty()
                && event.parts().stream().allMatch(p -> p != null && p.partId() != null
                        && !isBlank(p.animalRegistrationNumber()) && p.animalRegistrationNumber().length() <= 255
                        && p.weightKg() != null && p.weightKg().signum() > 0);
        if (!valid) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Tray id, part type and at least one part with id, animal and positive weight are required");
        }
    }

    private static ProductType parseType(String productType) {
        try {
            return ProductType.valueOf(normalize(Objects.requireNonNull(productType)));
        } catch (IllegalArgumentException | NullPointerException e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Product type must be SAME_TYPE or HALF_ANIMAL");
        }
    }

    private static String defaultName(ProductType type, List<Part> parts) {
        return type == ProductType.HALF_ANIMAL ? "Half animal" : parts.getFirst().getPartType() + " package";
    }

    private static boolean isBlank(String s) {
        return s == null || s.isBlank();
    }

    private static String normalize(String s) {
        return s.trim().toUpperCase();
    }

    private static TrayDTO toDTO(Tray tray) {
        int available = (int) tray.getParts().stream().filter(p -> p.getProduct() == null).count();
        return new TrayDTO(tray.getTrayId(), tray.getPartType(), tray.getReceivedAt(), tray.getParts().size(), available);
    }

    private static PartDTO toDTO(Part part) {
        return new PartDTO(part.getPartId(), part.getTray().getTrayId(), part.getAnimalRegistrationNumber(),
                part.getPartType(), part.getWeightKg(),
                part.getProduct() == null ? null : part.getProduct().getProductId());
    }

    private static ProductDTO toDTO(Product product) {
        List<PartDTO> parts = new ArrayList<>();
        for (Part part : product.getParts()) {
            parts.add(toDTO(part));
        }
        List<Integer> trayIds = parts.stream().map(PartDTO::trayId).distinct().sorted().toList();
        List<String> animals = parts.stream().map(PartDTO::animalRegistrationNumber).distinct().sorted().toList();
        return new ProductDTO(product.getProductId(), product.getProductType().name(), product.getName(),
                product.getPackagedDate(), product.getTotalWeightKg(), trayIds, animals, parts);
    }
}
