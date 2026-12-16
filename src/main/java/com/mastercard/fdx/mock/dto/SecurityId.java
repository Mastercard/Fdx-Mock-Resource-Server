package com.mastercard.fdx.mock.dto;

import com.mastercard.fdx.mock.enums.SecurityIdType;

import lombok.Getter;
import lombok.Setter;
import jakarta.persistence.Embeddable;
import jakarta.persistence.Enumerated;
import jakarta.persistence.EnumType;

import java.io.Serial;
import java.io.Serializable;

@Getter
@Setter
@Embeddable
public class SecurityId implements Serializable {

	@Serial
	private static final long serialVersionUID = 2120981650031173282L;

	private String id;
	@Enumerated(EnumType.STRING)
	private SecurityIdType idType;
}
