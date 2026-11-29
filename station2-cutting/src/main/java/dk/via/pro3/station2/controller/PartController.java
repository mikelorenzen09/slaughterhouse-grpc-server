package dk.via.pro3.station2.controller;

import dk.via.pro3.station2.dto.PartDTO;
import dk.via.pro3.station2.service.CuttingService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/v1/parts")
public class PartController {
    private final CuttingService cuttingService;

    public PartController(CuttingService cuttingService) {
        this.cuttingService = cuttingService;
    }

    @PostMapping
    public ResponseEntity<PartDTO> registerPart(@RequestBody PartDTO part) {
        PartDTO registered = cuttingService.registerPart(part);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(registered.partId()).toUri();
        return ResponseEntity.created(location).body(registered);
    }

    @GetMapping("/{id}")
    public ResponseEntity<PartDTO> getPart(@PathVariable int id) {
        PartDTO part = cuttingService.getPart(id);
        return part == null ? ResponseEntity.notFound().build() : ResponseEntity.ok(part);
    }

    // which parts came from this animal, handy for a recall
    @GetMapping("/animal/{registrationNumber}")
    public List<PartDTO> getPartsByAnimal(@PathVariable String registrationNumber) {
        return cuttingService.getPartsByAnimal(registrationNumber);
    }
}
