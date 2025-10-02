package com.defensepoint.resourceserver.service;

import com.defensepoint.resourceserver.dto.PincodeRequest;
import com.defensepoint.resourceserver.entity.Pincode;
import com.defensepoint.resourceserver.exception.ConflictException;
import com.defensepoint.resourceserver.exception.NotFoundException;
import com.defensepoint.resourceserver.repository.PincodeRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class PincodeService {

    private final PincodeRepository repository;

    public PincodeService(PincodeRepository repository) {
        this.repository = repository;
    }

    @Transactional
    public Pincode create(PincodeRequest req) {
        String normalized = normalize(req.getPincode());
        if (repository.existsByPincode(normalized)) {
            throw new ConflictException("pincode already exists");
        }
        return repository.create(normalized);
    }

    @Transactional
    public Pincode update(Integer id, PincodeRequest req) {
        Pincode existing = repository.findById(id).orElseThrow(() -> new NotFoundException("pincode not found"));
        String normalized = normalize(req.getPincode());

        if (!existing.getPincode().equals(normalized) && repository.existsByPincode(normalized)) {
            throw new ConflictException("pincode already exists");
        }

        int updated = repository.update(id, normalized);
        if (updated == 0) {
            throw new NotFoundException("pincode not found");
        }
        existing.setPincode(normalized);
        return existing;
    }

    @Transactional(readOnly = true)
    public List<Pincode> findAll() {
        return repository.findAll();
    }

    @Transactional(readOnly = true)
    public long count() {
        return repository.count();
    }

    @Transactional(readOnly = true)
    public Pincode findById(Integer id) {
        return repository.findById(id).orElseThrow(() -> new NotFoundException("pincode not found"));
    }

    @Transactional
    public void delete(Integer id) {
        int deleted = repository.deleteById(id);
        if (deleted == 0) throw new NotFoundException("pincode not found");
    }

    @Transactional(readOnly = true)
    public List<Pincode> search(String query) {
        String q = (query == null) ? "" : query.trim();
        if (q.isEmpty()) return repository.findAll();
        return repository.search(q.replace("%", "\\%"));
    }

    private String normalize(String pin) {
        String p = pin == null ? "" : pin.trim();
        if (!p.matches("^[0-9]{4,10}$")) {
            throw new IllegalArgumentException("pincode must be 4-10 digits");
        }
        return p;
    }
}
