package com.mastercard.fdx.mock.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;

import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;

/** FDX v6.5 {@code PaymentNetworkTransferLimits}: limits for one transfer direction. */
@Getter
@Setter
@JsonIgnoreProperties(ignoreUnknown = true)
@JsonInclude(JsonInclude.Include.NON_NULL)
public class PaymentNetworkTransferLimits implements Serializable {

	@Serial
	private static final long serialVersionUID = 1490336820146259815L;

	private PaymentNetworkTimeframeTransferLimits day;
	private PaymentNetworkTimeframeTransferLimits week;
	private PaymentNetworkTimeframeTransferLimits month;
	private PaymentNetworkTimeframeTransferLimits year;
	private PaymentNetworkOccurrenceTransferLimits transaction;
}
