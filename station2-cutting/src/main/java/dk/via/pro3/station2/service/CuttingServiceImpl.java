package dk.via.pro3.station2.service;

import dk.via.pro3.station2.dto.PartDTO;
import dk.via.pro3.station2.dto.TrayDTO;
import dk.via.pro3.station2.model.Part;
import dk.via.pro3.station2.model.Tray;
import dk.via.pro3.station2.repository.PartRepository;
import dk.via.pro3.station2.repository.TrayRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.List;

@Service
public class CuttingServiceImpl implements CuttingService {
    private final TrayRepository trayRepository;
    private final PartRepository partRepository;

    public CuttingServiceImpl(TrayRepository trayRepository, PartRepository partRepository) {
        this.trayRepository = trayRepository;
        this.partRepository = partRepository;
    }

    @Override
    public TrayDTO createTray(TrayDTO tray) {
        if (isBlank(tray.partType()) || tray.partType().length() > 255
                || tray.maxCapacityKg() == null || tray.maxCapacityKg().signum() <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Part type and a positive max capacity are required");
        }

        Tray entity = new Tray();
        entity.setPartType(normalize(tray.partType()));
        entity.setMaxCapacityKg(tray.maxCapacityKg());
        return toDTO(trayRepository.save(entity));
    }

    @Override
    public TrayDTO getTray(int trayId) {
        return trayRepository.findById(trayId).map(CuttingServiceImpl::toDTO).orElse(null);
    }

    @Override
    public List<TrayDTO> getAllTrays() {
        return trayRepository.findAll().stream().map(CuttingServiceImpl::toDTO).toList();
    }

    @Override
    public List<PartDTO> getPartsInTray(int trayId) {
        if (!trayRepository.existsById(trayId)) {
            return null;
        }
        return partRepository.findByTray_TrayId(trayId).stream().map(CuttingServiceImpl::toDTO).toList();
    }

    @Override
    @Transactional
    public TrayDTO closeTray(int trayId) {
        Tray tray = findTray(trayId);
        if (tray.isClosed()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Tray is already closed");
        }
        if (tray.getCurrentWeightKg().signum() == 0) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Cannot close an empty tray");
        }

        // published stays false, the TrayEventPublisher sends it later
        tray.setClosed(true);
        return toDTO(trayRepository.save(tray));
    }

    // transactional so the part and the new tray weight are saved together or not at all
    @Override
    @Transactional
    public PartDTO registerPart(PartDTO part) {
        if (isBlank(part.animalRegistrationNumber()) || part.animalRegistrationNumber().length() > 255
                || isBlank(part.partType()) || part.partType().length() > 255 || part.trayId() == null
                || part.weightKg() == null || part.weightKg().signum() <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Animal registration number, part type, positive weight and tray id are required");
        }

        Tray tray = findTray(part.trayId());
        if (tray.isClosed()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Tray is closed");
        }
        String partType = normalize(part.partType());
        if (!partType.equals(tray.getPartType())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Tray " + tray.getTrayId() + " only takes " + tray.getPartType());
        }
        BigDecimal newWeight = tray.getCurrentWeightKg().add(part.weightKg());
        if (newWeight.compareTo(tray.getMaxCapacityKg()) > 0) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Tray is full, only "
                    + tray.getMaxCapacityKg().subtract(tray.getCurrentWeightKg()) + " kg left");
        }

        Part entity = new Part();
        entity.setAnimalRegistrationNumber(part.animalRegistrationNumber().trim());
        entity.setPartType(partType);
        entity.setWeightKg(part.weightKg());
        entity.setTray(tray);
        Part saved = partRepository.save(entity);

        tray.setCurrentWeightKg(newWeight);
        tray.getParts().add(saved);
        trayRepository.save(tray);
        return toDTO(saved);
    }

    @Override
    public PartDTO getPart(int partId) {
        return partRepository.findById(partId).map(CuttingServiceImpl::toDTO).orElse(null);
    }

    @Override
    public List<PartDTO> getPartsByAnimal(String animalRegistrationNumber) {
        return partRepository.findByAnimalRegistrationNumber(animalRegistrationNumber).stream()
                .map(CuttingServiceImpl::toDTO).toList();
    }

    private Tray findTray(int trayId) {
        return trayRepository.findByTrayId(trayId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Tray " + trayId + " not found"));
    }

    private static boolean isBlank(String s) {
        return s == null || s.isBlank();
    }

    // "leg " and "LEG" should be the same type
    private static String normalize(String partType) {
        return partType.trim().toUpperCase();
    }

    private static TrayDTO toDTO(Tray tray) {
        return new TrayDTO(tray.getTrayId(), tray.getPartType(), tray.getMaxCapacityKg(),
                tray.getCurrentWeightKg(), tray.isClosed());
    }

    private static PartDTO toDTO(Part part) {
        return new PartDTO(part.getPartId(), part.getAnimalRegistrationNumber(), part.getPartType(),
                part.getWeightKg(), part.getTray().getTrayId());
    }
}
