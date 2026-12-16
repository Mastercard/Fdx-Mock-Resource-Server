package com.mastercard.fdx.mock.dto;

import lombok.Getter;
import lombok.Setter;
import jakarta.persistence.Embeddable;
import com.fasterxml.jackson.annotation.JsonInclude;

@Getter
@Setter
@Embeddable
@JsonInclude(JsonInclude.Include.NON_NULL)
public class Currency {

	private Double currencyRate;
	private String currencyCode;
	private String originalCurrencyCode;
}
