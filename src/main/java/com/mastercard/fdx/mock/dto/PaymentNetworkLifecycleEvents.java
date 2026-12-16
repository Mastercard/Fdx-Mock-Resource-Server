package com.mastercard.fdx.mock.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.mastercard.fdx.mock.entity.PaymentNetworkLifecycleEvent;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.List;

/** FDX v6.5 {@code PaymentNetworkLifecycleEvents}. */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class PaymentNetworkLifecycleEvents {

	private List<PaymentNetworkLifecycleEvent> events;
}
