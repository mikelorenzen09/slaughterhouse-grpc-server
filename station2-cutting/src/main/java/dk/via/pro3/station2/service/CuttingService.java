package dk.via.pro3.station2.service;

import dk.via.pro3.station2.dto.PartDTO;
import dk.via.pro3.station2.dto.TrayDTO;

import java.util.List;

public interface CuttingService {
    TrayDTO createTray(TrayDTO tray);
    TrayDTO getTray(int trayId);
    List<TrayDTO> getAllTrays();
    List<PartDTO> getPartsInTray(int trayId);
    TrayDTO closeTray(int trayId);

    PartDTO registerPart(PartDTO part);
    PartDTO getPart(int partId);
    List<PartDTO> getPartsByAnimal(String animalRegistrationNumber);
}
