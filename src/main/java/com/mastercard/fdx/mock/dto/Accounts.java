package com.mastercard.fdx.mock.dto;

import lombok.Getter;
import lombok.Setter;

import java.util.List;
import com.fasterxml.jackson.annotation.JsonInclude;

@Getter
@Setter
@JsonInclude(JsonInclude.Include.NON_NULL)
public class Accounts {

	private Page page;
	private Links links;
	// FDX descriptors/full account subtypes and the legacy internal consent UI descriptors.
	// Heterogeneous by design, so the element type stays Object; ScopedAccountResponseAdvice
	// only narrows to AccountDescriptor for the entries it actually filters.
	private List<Object> accounts;
}
