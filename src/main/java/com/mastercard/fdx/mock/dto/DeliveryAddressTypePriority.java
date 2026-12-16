package com.mastercard.fdx.mock.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.extern.slf4j.Slf4j;

/** FDX v6.5 {@code DeliveryAddressType}, with an internal display priority. */
@Slf4j
@Getter
@AllArgsConstructor
public enum DeliveryAddressTypePriority {

	MAILING(1, "MAILING"),
	BUSINESS(2, "BUSINESS"),
	HOME(3, "HOME"),
	DELIVERY(4, "DELIVERY");
	
	private int priority;
	private String type;
	
	public String getValue() {
		return type;
	}
	

	
}
