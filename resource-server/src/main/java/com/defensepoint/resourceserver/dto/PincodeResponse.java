package com.defensepoint.resourceserver.dto;

public class PincodeResponse {
    private Integer id;
    private String pincode;

    public PincodeResponse() {}

    public PincodeResponse(Integer id, String pincode) {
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
}
