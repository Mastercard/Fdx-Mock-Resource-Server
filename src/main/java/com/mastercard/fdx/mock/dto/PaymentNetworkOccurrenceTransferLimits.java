package com.mastercard.fdx.mock.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;

import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;

/** FDX v6.5 {@code PaymentNetworkOccurrenceTransferLimits}: per-transaction limits. */
@Getter
@Setter
@JsonIgnoreProperties(ignoreUnknown = true)
@JsonInclude(JsonInclude.Include.NON_NULL)
public class PaymentNetworkOccurrenceTransferLimits implements Serializable {

	@Serial
	private static final long serialVersionUID = -6214093057183652204L;

	private Double transferMaxAmount;
	private Double transferRemainingAmount;
}
