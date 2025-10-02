package com.defensepoint.resourceserver.repository;

import com.defensepoint.resourceserver.entity.Pincode;
import org.springframework.jdbc.core.RowMapper;

import java.sql.ResultSet;
import java.sql.SQLException;

public class PincodeRowMapper implements RowMapper<Pincode> {
    @Override
    public Pincode mapRow(ResultSet rs, int rowNum) throws SQLException {
        Pincode p = new Pincode();
        p.setId(rs.getInt("id"));
        p.setPincode(rs.getString("pincode"));
        return p;
    }
}
