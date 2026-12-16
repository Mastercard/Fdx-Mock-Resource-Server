package com.mastercard.fdx.mock.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.mastercard.fdx.mock.enums.TelephoneNetwork;
import com.mastercard.fdx.mock.enums.TelephoneNumberPurpose;

import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;

@Getter
@Setter
@JsonIgnoreProperties(ignoreUnknown = true)
@JsonInclude(JsonInclude.Include.NON_NULL)
public class TelephoneNumber implements Serializable {

	@Serial
	private static final long serialVersionUID = 8139286700243032207L;

	@JsonProperty("type")
	private TelephoneNumberPurpose type;
	
	@JsonProperty("country")
	private String country;
	
	@JsonProperty("number")
	private String number;

	@JsonProperty("network")
	private TelephoneNetwork network;

	@JsonProperty("primary")
	private Boolean primary;
}
