package com.defensepoint.resourceserver.entity;

import java.util.Objects;

/**
 * Simple domain object.
 * We intentionally keep it POJO (no JPA) because we use JDBC.
 */
public class Pincode {
    private Integer id;
    private String pincode;

    public Pincode() {}

    public Pincode(Integer id, String pincode) {
        this.id = id;
        this.pincode = pincode;
    }

    public Integer getId() {
        return id;
    }

    public String getPincode() {
        return pincode;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public void setPincode(String pincode) {
        this.pincode = pincode;
    }

    @Override
    public String toString() {
        return "Pincode{id=" + id + ", pincode='***'}";
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Pincode)) return false;
        Pincode pincode1 = (Pincode) o;
        return Objects.equals(id, pincode1.id) &&
                Objects.equals(pincode, pincode1.pincode);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, pincode);
    }
}
