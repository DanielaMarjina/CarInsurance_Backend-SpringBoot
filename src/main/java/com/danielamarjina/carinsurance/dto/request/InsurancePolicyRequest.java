package com.danielamarjina.carinsurance.dto.request;

import com.danielamarjina.carinsurance.enums.InsurancePackage;
import com.danielamarjina.carinsurance.validation.ValidInsurancePolicy;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;

@ValidInsurancePolicy
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class InsurancePolicyRequest {

    @NotNull(message = "Insurance package is required")
    @Schema(
            example = "BASIC"
    )
    private InsurancePackage insurancePackage;

    @NotNull(message = "Start Date is required")
    private LocalDate startDate;

    @NotNull(message = "End Date is required")
    private LocalDate endDate;

    @NotNull(message = "Paid Amount is required")
    @DecimalMin(value = "0.01", message = "Paid Amount cannot be 0 or lower")
    private BigDecimal paidAmount;


}
