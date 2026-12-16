package com.mastercard.fdx.mock.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.mastercard.fdx.mock.entity.AccountHolderName;

import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/** FDX v6.5 {@code BusinessCustomer}: only populated when the holder {@code type} is BUSINESS. */
@Getter
@Setter
@JsonIgnoreProperties(ignoreUnknown = true)
@JsonInclude(JsonInclude.Include.NON_NULL)
public class BusinessCustomer implements Serializable {

	@Serial
	private static final long serialVersionUID = 2905361745192034211L;

	private String name;
	private List<AccountHolderName> registeredAgents;
	private String registeredId;
	private IndustryCode industryCode;
	private Domicile domicile;

	@Getter
	@Setter
	@JsonIgnoreProperties(ignoreUnknown = true)
	@JsonInclude(JsonInclude.Include.NON_NULL)
	public static class IndustryCode implements Serializable {
		@Serial
		private static final long serialVersionUID = -4120558370611538215L;

		private String type;
		private String code;
	}

	@Getter
	@Setter
	@JsonIgnoreProperties(ignoreUnknown = true)
	@JsonInclude(JsonInclude.Include.NON_NULL)
	public static class Domicile implements Serializable {
		@Serial
		private static final long serialVersionUID = 7781924058361109472L;

		private String region;
		private String country;
	}
}
