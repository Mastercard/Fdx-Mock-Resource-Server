package com.mastercard.fdx.mock.entity;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonInclude.Include;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.mastercard.fdx.mock.dto.PaymentNetworkTransferLimits;

import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;

/** FDX v6.5 {@code TransferLimits}: amount limits for incoming and outgoing transfers. */
@Getter
@Setter
@JsonIgnoreProperties(ignoreUnknown = true)
@JsonInclude(Include.NON_NULL)
public class TransferLimits implements Serializable {

	@Serial
	private static final long serialVersionUID = -8742075060209746668L;

	@JsonProperty("out")
	private PaymentNetworkTransferLimits outgoing;

	@JsonProperty("in")
	private PaymentNetworkTransferLimits incoming;
}
