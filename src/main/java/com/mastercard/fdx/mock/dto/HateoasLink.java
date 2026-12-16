package com.mastercard.fdx.mock.dto;

import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class HateoasLink {
    private String href;
    private String action;
    private String rel;
    private List<String> types;
}
