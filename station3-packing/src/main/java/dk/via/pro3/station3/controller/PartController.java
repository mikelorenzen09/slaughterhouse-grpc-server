package dk.via.pro3.station3.controller;

import dk.via.pro3.station3.dto.PartDTO;
import dk.via.pro3.station3.service.PackingService;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/parts")
public class PartController {
    private final PackingService packingService;

    public PartController(PackingService packingService) {
        this.packingService = packingService;
    }

    @GetMapping("/available")
    public List<PartDTO> getAvailableParts(@RequestParam(required = false) String partType) {
        return packingService.getAvailableParts(partType);
    }
}
