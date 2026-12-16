package com.mastercard.fdx.mock.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.mastercard.fdx.mock.entity.AccountHolderName;
import com.mastercard.fdx.mock.enums.AccountHolderRelationship;
import com.mastercard.fdx.mock.enums.BusinessOrConsumer;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;

/** FDX v6.5 {@code Customer} (Person + Contacts + customer fields). */
@Getter
@Setter
@JsonInclude(JsonInclude.Include.NON_NULL)
public class Customer {

	private String customerId;
	private BusinessOrConsumer type;
	private AccountHolderName name;
	private BusinessCustomer businessCustomer;
	@JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd", timezone = "UTC")
	private Calendar customerStartDate;
	private String lastActivityDate;
	private String dateOfBirth;
	private String taxId;
	private String taxIdCountry;
	private String governmentId;
	private List<String> emails;
	private List<DeliveryAddress> addresses;
	private List<TelephoneNumber> telephones;
	private List<AccountRelationship> accounts = new ArrayList<>();

	/** FDX v6.5 {@code CustomerToAccountRelationship}. */
	@Getter
	@Setter
	@NoArgsConstructor
	@AllArgsConstructor
	@JsonInclude(JsonInclude.Include.NON_NULL)
	public static class AccountRelationship {
		private String accountId;
		private List<HateoasLink> links;
		private AccountHolderRelationship relationship;
	}
}
