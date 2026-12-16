package com.mastercard.fdx.mock.entity;

import java.io.Serial;
import java.io.Serializable;
import java.util.Calendar;
import java.util.List;
import com.mastercard.fdx.mock.dto.HateoasLink;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonFormat;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Lob;
import jakarta.persistence.Table;
import jakarta.persistence.Transient;
import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "mock_statement")
@JsonInclude(JsonInclude.Include.NON_NULL)
public class Statement implements Serializable {

	@Serial
	private static final long serialVersionUID = -2785640884578001065L;

	@JsonIgnore
	@Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "contact_id")	
	private int id;
	
	private String accountId;
	private String statementId;

	@JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd", timezone = "UTC")
	private Calendar statementDate;
	private String description;
	private String status;
	@Transient
	private List<HateoasLink> links;
	
	@JsonIgnore
	@Lob
	private byte[] file;
}
