package dk.via.pro3.station3.controller;

import dk.via.pro3.station3.dto.TrayDTO;
import dk.via.pro3.station3.messaging.TrayClosedEvent;
import dk.via.pro3.station3.service.PackingService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/v1/trays")
public class TrayController {
    private final PackingService packingService;

    public TrayController(PackingService packingService) {
        this.packingService = packingService;
    }

    @PostMapping
    public ResponseEntity<TrayDTO> receiveTray(@RequestBody TrayClosedEvent event) {
        boolean created = packingService.receiveTray(event);
        TrayDTO tray = packingService.getTray(event.trayId());
        if (!created) {
            return ResponseEntity.ok(tray);
        }
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(tray.trayId()).toUri();
        return ResponseEntity.created(location).body(tray);
    }

    @GetMapping
    public List<TrayDTO> getAllTrays() {
        return packingService.getAllTrays();
    }

    @GetMapping("/{id}")
    public ResponseEntity<TrayDTO> getTray(@PathVariable int id) {
        TrayDTO tray = packingService.getTray(id);
        return tray == null ? ResponseEntity.notFound().build() : ResponseEntity.ok(tray);
    }
}
