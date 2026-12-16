package com.mastercard.fdx.mock.dto;

import com.fasterxml.jackson.annotation.JsonInclude;

import lombok.Getter;
import lombok.Setter;

import java.util.List;

/** FDX v6.5 {@code Customers}. */
@Getter
@Setter
@JsonInclude(JsonInclude.Include.NON_NULL)
public class Customers {

	private Page page;
	private Links links;
	private List<Customer> customers;
}
