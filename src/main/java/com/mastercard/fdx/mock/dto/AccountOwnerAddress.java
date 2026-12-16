package com.mastercard.fdx.mock.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonAlias;
import com.fasterxml.jackson.annotation.JsonInclude;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@JsonIgnoreProperties(ignoreUnknown = true)
@JsonInclude(JsonInclude.Include.NON_NULL)
public class AccountOwnerAddress {

	@JsonProperty("line1")
	private String line1;
	
	@JsonProperty("line2")
	private String line2;
	
	@JsonProperty("line3")
	private String line3;
	
	@JsonProperty("city")
	private String city;
	
	@JsonProperty("region")
	@JsonAlias("state")
	private String state;
	
	@JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
	private String zip;
	
	@JsonProperty("country")
	private String country;
	
	@JsonProperty("postalCode")
	private String postalCode;

	public String getPostalCode() {
		return postalCode == null ? zip : postalCode;
	}
	
}
