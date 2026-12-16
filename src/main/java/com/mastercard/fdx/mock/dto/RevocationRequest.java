package com.mastercard.fdx.mock.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.mastercard.fdx.mock.enums.PartyType;
import com.mastercard.fdx.mock.enums.UpdateReason;

import lombok.Getter;
import lombok.Setter;

/** FDX v6.5 {@code RevocationRequest}. */
@Getter
@Setter
@JsonIgnoreProperties(ignoreUnknown = true)
@JsonInclude(JsonInclude.Include.NON_NULL)
public class RevocationRequest {

	private UpdateReason reason;
	private String otherReason;
	private PartyType initiator;
}
