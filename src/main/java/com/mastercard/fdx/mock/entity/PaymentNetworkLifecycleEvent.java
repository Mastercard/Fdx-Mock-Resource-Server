package com.mastercard.fdx.mock.entity;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.mastercard.fdx.mock.enums.AccountPaymentNetworkStatus;
import com.mastercard.fdx.mock.enums.PartyType;
import com.mastercard.fdx.mock.enums.PaymentNetworkType;
import com.mastercard.fdx.mock.enums.UpdateReason;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import lombok.Getter;
import lombok.Setter;

import java.time.Instant;

/** FDX v6.5 {@code PaymentNetworkLifecycleEvent}: one status change of a payment network identifier. */
@Getter
@Setter
@Entity
@Table(name = "payment_network_lifecycle_events")
@JsonInclude(JsonInclude.Include.NON_NULL)
public class PaymentNetworkLifecycleEvent {

	@JsonIgnore
	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@JsonIgnore
	private String accountId;

	@JsonIgnore
	private String paymentNetworkId;

	@Enumerated(EnumType.STRING)
	private AccountPaymentNetworkStatus status;

	@Enumerated(EnumType.STRING)
	private UpdateReason reason;

	private String otherReason;

	@Enumerated(EnumType.STRING)
	private PartyType initiator;

	@JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd'T'HH:mm:ss.SSSXXX", timezone = "UTC")
	private Instant updatedTime;

	@Enumerated(EnumType.STRING)
	private PaymentNetworkType paymentNetworkType;
}
