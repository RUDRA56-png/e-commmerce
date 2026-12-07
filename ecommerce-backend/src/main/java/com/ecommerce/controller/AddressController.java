package com.ecommerce.controller;

import com.ecommerce.dto.ShopDtos.*;
import com.ecommerce.service.AddressService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController @RequestMapping("/api/addresses")
public class AddressController {
    private final AddressService addresses;
    public AddressController(AddressService a) { addresses = a; }

    @GetMapping public List<AddressResponse> list() { return addresses.list(); }
    @PostMapping public ResponseEntity<AddressResponse> create(@Valid @RequestBody AddressRequest r) { return ResponseEntity.status(HttpStatus.CREATED).body(addresses.create(r)); }
    @PutMapping("/{id}") public AddressResponse update(@PathVariable Long id, @Valid @RequestBody AddressRequest r) { return addresses.update(id, r); }
    @PutMapping("/{id}/default") public AddressResponse makeDefault(@PathVariable Long id) { return addresses.setDefault(id); }
    @DeleteMapping("/{id}") public ResponseEntity<Void> delete(@PathVariable Long id) { addresses.delete(id); return ResponseEntity.noContent().build(); }
}
