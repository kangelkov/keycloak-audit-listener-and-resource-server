package com.defensepoint.resourceserver.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Request DTO for create/update. Validates early.
 */
public class PincodeRequest {

    @NotBlank(message = "pincode must not be blank")
    @Size(min = 4, max = 10, message = "pincode length must be between 4 and 10")
    @Pattern(regexp = "^[0-9]{4,10}$", message = "pincode must contain only digits")
    private String pincode;

    public PincodeRequest() {}

    public PincodeRequest(String pincode) {
        this.pincode = pincode;
    }

    public String getPincode() {
        return pincode;
    }

    public void setPincode(String pincode) {
        this.pincode = pincode != null ? pincode.trim() : null;
    }
}
