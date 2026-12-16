package com.mastercard.fdx.mock.dto;

import lombok.Getter;
import lombok.Setter;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonAlias;
import com.fasterxml.jackson.annotation.JsonInclude;

import java.io.Serial;
import java.io.Serializable;

@Getter
@Setter
@JsonInclude(JsonInclude.Include.NON_NULL)
public class Page implements Serializable {

	@Serial
	private static final long serialVersionUID = 7586660968389909319L;

	private String nextOffset;
	private String nextPageKey;
	@JsonProperty("totalElements")
	@JsonAlias("total")
	private Integer total;
}
