package com.mastercard.fdx.mock.controller;

import com.mastercard.fdx.mock.dto.AccountConsentResponse;
import com.mastercard.fdx.mock.entity.AccountConsent;
import com.mastercard.fdx.mock.dto.AccountListResponsePojo;
import com.mastercard.fdx.mock.service.AccountConsentService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/consent")
public class AccountConsentController {

	@Autowired
	AccountConsentService accountConsentService;

	/**
	 * Below API is called by the Auth server based on the logged-in user,
	 * to display the list of accounts that are available for consent.
	 * @param userId
	 * @param authorization
	 * @return
	 */
	@GetMapping("/accounts")
	public ResponseEntity<List<Map<String, Object>>> getAccountsByUserId(@RequestParam String userId,
															  @RequestHeader(value = "Authorization") String authorization){
		
		List<AccountListResponsePojo> list = accountConsentService.getAccountsByUserId(userId);
		// Internal consent-UI contract keeps its legacy shape; FDX v6.5 paging (totalElements) applies only to /fdx/v6.
		Map<String, Object> page = new LinkedHashMap<>();
		page.put("nextOffset", null);
		page.put("total", list.size());
		Map<String, Object> accounts = new LinkedHashMap<>();
		accounts.put("page", page);
		accounts.put("links", null);
		accounts.put("accounts", list);
		return new ResponseEntity<>(List.of(accounts), HttpStatus.OK);
		
	}

	/**
	 * Below API is called by the Auth server. Once the user selects the accounts and confirms the consent.
	 * Consent is stored with selected account-ids.
	 * @param consent
	 * @param authorization
	 * @return
	 */
	@PostMapping("")
	public ResponseEntity<AccountConsentResponse> registerConsent(@RequestBody AccountConsent consent,
																  @RequestHeader(value = "Authorization") String authorization){
		return new ResponseEntity<>(accountConsentService.saveConsentAccount(consent),HttpStatus.OK);
		
	}

	/**
	 * Below API is called by the Auth server when the flow is Amend consent, consent is updated for existing
	 * consent id. Consent is stored with selected account-ids.
	 * @param consent
	 * @param consentId
	 * @param authorization
	 * @return
	 */
	@PutMapping("/{consentId}")
	public ResponseEntity<AccountConsentResponse> updateConsent(@RequestBody AccountConsent consent,
																@PathVariable(name = "consentId") String consentId,
																@RequestHeader(value = "Authorization") String authorization){
		return new ResponseEntity<>(accountConsentService.updateConsentAccount(consent,consentId),HttpStatus.OK);
		
	}
	
	@GetMapping("/{consentId}")
	public ResponseEntity<AccountConsent> getConsent(@PathVariable(name = "consentId") String consentId,
													 @RequestHeader(value = "Authorization") String authorization) {
		return new ResponseEntity<>(accountConsentService.getConsent(consentId),HttpStatus.OK);
		
	}
}
