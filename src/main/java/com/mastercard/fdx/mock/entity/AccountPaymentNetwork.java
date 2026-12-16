package com.mastercard.fdx.mock.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonInclude.Include;
import com.mastercard.fdx.mock.enums.AccountPaymentNetworkStatus;
import com.mastercard.fdx.mock.enums.BankIdType;
import com.mastercard.fdx.mock.enums.PaymentNetworkIdentifierType;
import com.mastercard.fdx.mock.enums.PaymentNetworkType;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.io.Serial;
import java.io.Serializable;

@Entity
@Table(name = "payment_networks")
@Getter
@Setter
@JsonIgnoreProperties(ignoreUnknown = true)
@JsonInclude(Include.NON_NULL)
public class AccountPaymentNetwork implements Serializable {

	@Serial
	private static final long serialVersionUID = -8342276781234148016L;

	@JsonIgnore
	@Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")	
	private int id;
	
	@JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
	private String accountId;
	private String paymentNetworkId;
	private String bankId;
	@Enumerated(EnumType.STRING)
	private BankIdType bankIdType;
	@Enumerated(EnumType.STRING)
	private AccountPaymentNetworkStatus status;
	private String identifier;
	@Enumerated(EnumType.STRING)
	private PaymentNetworkIdentifierType identifierType;
	@Enumerated(EnumType.STRING)
	private PaymentNetworkType type;
	private Boolean transferIn;
	private Boolean transferOut;
	private Boolean supportsRequestForPayment;
	@JdbcTypeCode(SqlTypes.JSON)
	private TransferLimits transferLimits;
	private String bankInstitutionId;
	private String bankTransitId;
}
