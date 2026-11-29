package dk.via.pro3.station3.controller;

import dk.via.pro3.station3.dto.ProductDTO;
import dk.via.pro3.station3.dto.ProductRequest;
import dk.via.pro3.station3.service.PackingService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/v1/products")
public class ProductController {
    private final PackingService packingService;

    public ProductController(PackingService packingService) {
        this.packingService = packingService;
    }

    @PostMapping
    public ResponseEntity<ProductDTO> packProduct(@RequestBody ProductRequest request) {
        ProductDTO product = packingService.packProduct(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(product.productId()).toUri();
        return ResponseEntity.created(location).body(product);
    }

    @GetMapping
    public List<ProductDTO> getAllProducts() {
        return packingService.getAllProducts();
    }

    @GetMapping("/{id}")
    public ResponseEntity<ProductDTO> getProduct(@PathVariable int id) {
        ProductDTO product = packingService.getProduct(id);
        return product == null ? ResponseEntity.notFound().build() : ResponseEntity.ok(product);
    }

    @GetMapping("/animal/{registrationNumber}")
    public List<ProductDTO> getProductsByAnimal(@PathVariable String registrationNumber) {
        return packingService.getProductsByAnimal(registrationNumber);
    }
}
