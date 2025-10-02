package com.defensepoint.resourceserver.repository;

import com.defensepoint.resourceserver.entity.Pincode;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

import java.sql.PreparedStatement;
import java.sql.Statement;
import java.util.List;
import java.util.Optional;

@Repository
public class PincodeRepository {

    private final JdbcTemplate jdbcTemplate;
    private final PincodeRowMapper rowMapper = new PincodeRowMapper();

    public PincodeRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public Pincode create(String pincode) throws DuplicateKeyException {
        final String sql = "INSERT INTO pincodes (pincode) VALUES (?)";
        KeyHolder kh = new GeneratedKeyHolder();
        jdbcTemplate.update(con -> {
            PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);
            ps.setString(1, pincode);
            return ps;
        }, kh);
        Number key = kh.getKey();
        return new Pincode(key != null ? key.intValue() : null, pincode);
    }

    public int update(Integer id, String pincode) throws DuplicateKeyException {
        final String sql = "UPDATE pincodes SET pincode = ? WHERE id = ?";
        return jdbcTemplate.update(sql, ps -> {
            ps.setString(1, pincode);
            ps.setInt(2, id);
        });
    }

    public Optional<Pincode> findById(Integer id) {
        final String sql = "SELECT id, pincode FROM pincodes WHERE id = ?";
        List<Pincode> list = jdbcTemplate.query(sql, rowMapper, id);
        return list.isEmpty() ? Optional.empty() : Optional.of(list.get(0));
    }

    public List<Pincode> findAll() {
        final String sql = "SELECT id, pincode FROM pincodes ORDER BY id ASC";
        return jdbcTemplate.query(sql, rowMapper);
    }

    public long count() {
        final String sql = "SELECT COUNT(*) FROM pincodes";
        Long c = jdbcTemplate.queryForObject(sql, Long.class);
        return c == null ? 0L : c;
    }

    public int deleteById(Integer id) {
        final String sql = "DELETE FROM pincodes WHERE id = ?";
        return jdbcTemplate.update(sql, id);
    }

    public List<Pincode> search(String query) {
        final String sql = "SELECT id, pincode FROM pincodes WHERE pincode LIKE ? ORDER BY id ASC";
        String pattern = "%" + query + "%";
        return jdbcTemplate.query(sql, rowMapper, pattern);
    }

    public boolean existsByPincode(String pincode) {
        final String sql = "SELECT 1 FROM pincodes WHERE pincode = ? LIMIT 1";
        List<Integer> res = jdbcTemplate.query(sql, (rs, rn) -> rs.getInt(1), pincode);
        return !res.isEmpty();
    }
}
