package com.defensepoint.resourceserver.resource;

import com.defensepoint.resourceserver.dto.PincodeRequest;
import com.defensepoint.resourceserver.dto.PincodeResponse;
import com.defensepoint.resourceserver.entity.Pincode;
import com.defensepoint.resourceserver.service.PincodeService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.util.Assert;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.List;
import java.util.stream.Collectors;

/*
Task 1: Implement API endpoints (JDBC + H2)
 */

@RestController
@RequestMapping("/api")
public class PincodeResource {

    private final PincodeService service;

    public PincodeResource(PincodeService service) {
        this.service = service;
    }

    @PostMapping("/pincode")
    public ResponseEntity<PincodeResponse> create(@Valid @RequestBody PincodeRequest request) {
        Pincode created = service.create(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(created.getId())
                .toUri();
        return ResponseEntity.created(location).body(new PincodeResponse(created.getId(), created.getPincode()));
    }

    @PutMapping("/pincode/{id}")
    public ResponseEntity<PincodeResponse> update(@PathVariable("id") Integer id,
                                                  @Valid @RequestBody PincodeRequest request) {
        Assert.notNull(id, "id must not be null");
        Pincode updated = service.update(id, request);
        return ResponseEntity.ok(new PincodeResponse(updated.getId(), updated.getPincode()));
    }

    @GetMapping("/pincode")
    public List<PincodeResponse> getAll() {
        return service.findAll().stream()
                .map(p -> new PincodeResponse(p.getId(), p.getPincode()))
                .collect(Collectors.toList());
    }

    @GetMapping("/pincode/count")
    public long count() {
        return service.count();
    }

    @GetMapping("/pincode/{id}")
    public PincodeResponse getOne(@PathVariable("id") Integer id) {
        Pincode p = service.findById(id);
        return new PincodeResponse(p.getId(), p.getPincode());
    }

    @DeleteMapping("/pincode/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable("id") Integer id) {
        service.delete(id);
    }

    @GetMapping("/pincode/search")
    public List<PincodeResponse> search(@RequestParam("query") String query) {
        return service.search(query).stream()
                .map(p -> new PincodeResponse(p.getId(), p.getPincode()))
                .collect(Collectors.toList());
    }
}
