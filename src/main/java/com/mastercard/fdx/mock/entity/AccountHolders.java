package com.mastercard.fdx.mock.entity;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonInclude.Include;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.mastercard.fdx.mock.dto.BusinessCustomer;
import com.mastercard.fdx.mock.dto.DeliveryAddress;
import com.mastercard.fdx.mock.dto.TelephoneNumber;
import com.mastercard.fdx.mock.enums.AccountHolderRelationship;
import com.mastercard.fdx.mock.enums.BusinessOrConsumer;
import jakarta.persistence.Embeddable;
import jakarta.persistence.Embedded;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.io.Serial;
import java.io.Serializable;
import java.util.Calendar;
import java.util.List;

@Getter
@Setter
@Embeddable 
@JsonIgnoreProperties(ignoreUnknown = true)
@JsonInclude(Include.NON_NULL)
public class AccountHolders implements Serializable {

	@Serial
	private static final long serialVersionUID = -1648217302019372702L;

	@Enumerated(EnumType.STRING)
	private AccountHolderRelationship relationship;
	
	@JsonProperty("customerId")
	private String customerId;
	
	@JsonProperty("type")
	@Enumerated(EnumType.STRING)
	private BusinessOrConsumer type;
	
	@Embedded
	@JsonProperty("name") 
	private AccountHolderName customerName;

	@JsonProperty("businessCustomer")
	@JdbcTypeCode(SqlTypes.JSON)
	private BusinessCustomer businessCustomer;
	 
	@JsonProperty("dateOfBirth") 
	private String dateOfBirth;
	
	@JsonProperty("taxId") 
	private String taxId;
	
	@JsonProperty("taxIdCountry") 
	private String taxIdCountry;
	
	@JsonProperty("governmentId") 
	private String governmentId;
	
	@JsonProperty("customerStartDate")
	@JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd", timezone = "UTC")
	private Calendar customerStartDate;

	@JsonProperty("lastActivityDate") 
	private String lastActivityDate;

	@JsonProperty("emails")
	@JdbcTypeCode(SqlTypes.JSON)
	private List<String> emails;

	@JsonProperty("addresses")
	@JdbcTypeCode(SqlTypes.JSON)
	private List<DeliveryAddress> addresses;

	@JsonProperty("telephones")
	@JdbcTypeCode(SqlTypes.JSON)
	private List<TelephoneNumber> telephones;
}
