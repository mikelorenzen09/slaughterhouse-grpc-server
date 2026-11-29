package dk.via.pro3.station2.controller;

import dk.via.pro3.station2.dto.PartDTO;
import dk.via.pro3.station2.dto.TrayDTO;
import dk.via.pro3.station2.service.CuttingService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/v1/trays")
public class TrayController {
    private final CuttingService cuttingService;

    public TrayController(CuttingService cuttingService) {
        this.cuttingService = cuttingService;
    }

    @PostMapping
    public ResponseEntity<TrayDTO> createTray(@RequestBody TrayDTO tray) {
        TrayDTO created = cuttingService.createTray(tray);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(created.trayId()).toUri();
        return ResponseEntity.created(location).body(created);
    }

    @GetMapping
    public List<TrayDTO> getAllTrays() {
        return cuttingService.getAllTrays();
    }

    @GetMapping("/{id}")
    public ResponseEntity<TrayDTO> getTray(@PathVariable int id) {
        TrayDTO tray = cuttingService.getTray(id);
        return tray == null ? ResponseEntity.notFound().build() : ResponseEntity.ok(tray);
    }

    @GetMapping("/{id}/parts")
    public ResponseEntity<List<PartDTO>> getPartsInTray(@PathVariable int id) {
        List<PartDTO> parts = cuttingService.getPartsInTray(id);
        return parts == null ? ResponseEntity.notFound().build() : ResponseEntity.ok(parts);
    }

    // POST and not PUT because closing is an action, it also sends the tray to the next station later
    @PostMapping("/{id}/close")
    public ResponseEntity<TrayDTO> closeTray(@PathVariable int id) {
        return ResponseEntity.ok(cuttingService.closeTray(id));
    }
}
