package com.mastercard.fdx.mock.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;

import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;

/** FDX v6.5 {@code PaymentNetworkTimeframeTransferLimits}: limits for a day, week, month or year. */
@Getter
@Setter
@JsonIgnoreProperties(ignoreUnknown = true)
@JsonInclude(JsonInclude.Include.NON_NULL)
public class PaymentNetworkTimeframeTransferLimits implements Serializable {

	@Serial
	private static final long serialVersionUID = 3071385582310917620L;

	private String resetsOn;
	private Double transferMaxAmount;
	private Double transferRemainingAmount;
	private Integer maxOccurrence;
	private Integer remainingOccurrence;
}
