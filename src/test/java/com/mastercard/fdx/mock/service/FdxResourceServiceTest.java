package com.mastercard.fdx.mock.service;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.verify;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.TimeZone;

import com.mastercard.fdx.mock.exception.ApiException;
import com.mastercard.fdx.mock.exception.FdxResourceException;
import com.mastercard.fdx.mock.exception.InvalidFdxQueryException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.ResponseEntity;

import com.mastercard.fdx.mock.repository.AccountsRepository;
import com.mastercard.fdx.mock.repository.ContactRepository;
import com.mastercard.fdx.mock.repository.PaymentNetworkLifecycleEventRepository;
import com.mastercard.fdx.mock.repository.PaymentNetworksRepository;
import com.mastercard.fdx.mock.repository.StatementRepository;
import com.mastercard.fdx.mock.repository.TransactionsRepository;
import com.mastercard.fdx.mock.entity.AccountContact;
import com.mastercard.fdx.mock.entity.AccountDescriptor;
import com.mastercard.fdx.mock.entity.AccountPaymentNetwork;
import com.mastercard.fdx.mock.entity.PaymentNetworkLifecycleEvent;
import com.mastercard.fdx.mock.entity.Statement;
import com.mastercard.fdx.mock.enums.AccountPaymentNetworkStatus;
import com.mastercard.fdx.mock.enums.BankIdType;
import com.mastercard.fdx.mock.enums.PartyType;
import com.mastercard.fdx.mock.enums.PaymentNetworkIdentifierType;
import com.mastercard.fdx.mock.enums.PaymentNetworkType;
import com.mastercard.fdx.mock.enums.UpdateReason;
import com.mastercard.fdx.mock.config.ErrorConfig;
import com.mastercard.fdx.mock.dto.AccountPaymentNetworkList;
import com.mastercard.fdx.mock.dto.Accounts;
import com.mastercard.fdx.mock.dto.StatementsResponse;
import com.mastercard.fdx.mock.transaction.dto.Transactions;
import com.mastercard.fdx.mock.transaction.dto.TransactionsDetails;

@ExtendWith(MockitoExtension.class)
class FdxResourceServiceTest {


	@InjectMocks
	FdxResourceService fdxResourceService;

	@Mock
	AccountsRepository accountsRepository;

	@Mock
	TransactionsRepository transactionsRepository;

	@Mock
	ContactRepository contactRepository;

	@Mock
	PaymentNetworksRepository paymentNetworksRepository;

	@Mock
	PaymentNetworkLifecycleEventRepository paymentNetworkLifecycleEventRepository;

	@Mock
	StatementRepository statementRepository;

	@Mock
	ErrorConfig errorConfig;

	String authorization = "eyJraWQiOiI5OWJjMzNlZS1hMDRkLTRhODktOGFlMC01ZGViZDIxNDVhYWIiLCJ0eXAiOiJhdCtqd3QiLCJhbGciOiJQUzI1NiJ9.eyJzdWIiOiJmZHh1c2VyIiwiYXVkIjoiZGgtZmR4LWNsaWVudC1yZWdpc3RyYXItMiIsIm5iZiI6MTcxNjQ0NjIyNCwiYWNjb3VudF9pZCI6WyIzNzQ2MjcyIiwiMjAwMDEiXSwic2NvcGUiOlsiZmR4OnRyYW5zYWN0aW9uczpyZWFkIiwiZmR4OmFjY291bnRiYXNpYzpyZWFkIiwib3BlbmlkIiwiZmR4OmN1c3RvbWVycGVyc29uYWw6cmVhZCIsImZkeDphY2NvdW50ZGV0YWlsZWQ6cmVhZCIsImZkeDppbnZlc3RtZW50czpyZWFkIiwiZmR4OnBheW1lbnRzdXBwb3J0OnJlYWQiLCJmZHg6YWNjb3VudHBheW1lbnRzOnJlYWQiLCJmZHg6YmlsbHM6cmVhZCIsImZkeDppbWFnZXM6cmVhZCIsImZkeDpyZXdhcmRzOnJlYWQiLCJmZHg6dGF4OnJlYWQiLCJmZHg6c3RhdGVtZW50czpyZWFkIiwiZmR4OmN1c3RvbWVyY29udGFjdDpyZWFkIl0sImlzcyI6Imh0dHA6Ly9sb2NhbGhvc3Q6ODA4MCIsImV4cCI6MTcxNjQ0NjUyNCwiaWF0IjoxNzE2NDQ2MjI0LCJqdGkiOiIyNDRhOGUzMS03OThmLTRlNjYtYjRlNS0zN2YyYTk5NTE5YzQiLCJmZHhDb25zZW50SWQiOiJiNjg5ZjZjZS0wMjIwLTQ2ZjMtYTQ2Ny04N2MwNTgxYjNmNDkiLCJzaGFyaW5nX2V4cGlyZXNfYXQiOjE3NDc5ODIxNDF9.xAWldPhbzOwaJdDefFS8Wr3aeGXstsjmwlGXEJErRUcFdgJxiBvToTtrYUUlV6l5L1L3cr0ENSnIFmwjdp0pQdd1n0XBF39woMMx1_Q5Qbl-N_vf59gTssPRF_8ftqK7YTrhuLEcswrOvlvx0-OvvT_xVrFCwGYwnwu9_9Xazb13sP2CTmVuMuLOn93Sg8zt-lXTAx4iYrMtMf1pTZBRaiGDO7oROJ-1CRtX0_EeNbMNBfeA6-qE1YxnOgUkaY8j2xrJ7FXHNwHpFuA1KQrW38rCSWJGq9l8fl3jt45Z4NIjV-Unm7-QMsqOJ_BxH19f6mZ90aaF_ZJk03o-1CCj7g";


	@Test
	void testGetAccountsList() {
		when(accountsRepository.findByAccountIds(any())).thenReturn( listOfAccounts());
		Accounts response = fdxResourceService.getAccountsList(authorization);
		assertNotNull(response);
	}

	@Test
	void accountSearchFiltersRequestedAccountsAndDefaultsToLightweight() {
		when(accountsRepository.findByAccountIds(any())).thenReturn(listOfAccounts());

		Accounts response = fdxResourceService.getAccountsList(authorization, List.of("20001"),
				null, null, null, 10);

		assertEquals(1, response.getAccounts().size());
		AccountDescriptor descriptor = (AccountDescriptor) response.getAccounts().get(0);
		assertEquals("20001", descriptor.getInstitutionAccountId());
		assertEquals(null, descriptor.getCurrentBalance());
		assertEquals(1, response.getPage().getTotal());
	}

	private List<AccountDescriptor> listOfAccounts() {
		AccountDescriptor accountDescriptor = new AccountDescriptor();
		accountDescriptor.setAccountCategory("LOAN_ACCOUNT");accountDescriptor.setAccountType("LOAN");
		accountDescriptor.setAccountId(20001);accountDescriptor.setNickname("TEST NICKNAME");
		accountDescriptor.setAccountNumber("XXXXX5643");accountDescriptor.setAccountNumberDisplay("5643");
		accountDescriptor.setInstitutionAccountId("20001");accountDescriptor.setProductName("LOAN");
		List<AccountDescriptor> list = new ArrayList<>();
		list.add(accountDescriptor);
		return list;
	}

	@Test
	void testGetAccountsDetails() {
		when(accountsRepository.findByAccountId(any())).thenReturn(listOfAccounts().get(0));

		ResponseEntity<AccountDescriptor> response = fdxResourceService.getAccountsDetails("test");
		assertNotNull(response);
	}

	@Test
	void testGetContactDetails() {
		when(accountsRepository.findByAccountId(any())).thenReturn(listOfAccounts().get(0));
		AccountContact accountContact = new AccountContact();
		accountContact.setAccountId("testAccountId");
		when(contactRepository.findByAccountId(any())).thenReturn(accountContact);
		AccountContact response = fdxResourceService.getContactsDetails("testAccountId");
		assertNotNull(response);
	}

	@Test
	void testGetTransactiosDetails() {
		when(accountsRepository.findByAccountId(any())).thenReturn(listOfAccounts().get(0));
		List<TransactionsDetails> transactionsDetails = new ArrayList<>();
		TransactionsDetails details = new TransactionsDetails();
		details.setTransactionId("124555");
		transactionsDetails.add(details);
		when(transactionsRepository.findTransactionsByAccountId(any())).thenReturn(transactionsDetails);
		Transactions response = fdxResourceService.getTransactions("testAccountId");
		assertNotNull(response);
		assertEquals(1,response.getTransactions().size());
		assertEquals("124555",response.getTransactions().get(0).getTransactionId());
	}

	@Test
	void transactionsApplyInclusiveDateFiltersAndPageKeys() {
		when(accountsRepository.findByAccountId(any())).thenReturn(listOfAccounts().get(0));
		TransactionsDetails first = transaction("first", 2025, Calendar.JANUARY, 1);
		TransactionsDetails second = transaction("second", 2025, Calendar.JANUARY, 2);
		TransactionsDetails third = transaction("third", 2025, Calendar.JANUARY, 3);
		when(transactionsRepository.findTransactionsByAccountId("20001"))
				.thenReturn(List.of(third, first, second));

		Transactions firstPage = fdxResourceService.getTransactions("20001", "2025-01-02", "2025-01-03",
				null, null, 1);

		assertEquals(2, firstPage.getPage().getTotal());
		assertEquals("second", firstPage.getTransactions().get(0).getTransactionId());
		assertNotNull(firstPage.getPage().getNextPageKey());
		assertTrue(firstPage.getLinks().getNext().getHref().contains("startDate=2025-01-02"));

		Transactions secondPage = fdxResourceService.getTransactions("20001", "2025-01-02", "2025-01-03",
				firstPage.getPage().getNextPageKey(), null, 1);

		assertEquals("third", secondPage.getTransactions().get(0).getTransactionId());
		assertEquals(null, secondPage.getPage().getNextPageKey());
	}

	@Test
	void repeatedTransactionIdsAndTimestampsPageStablyRegardlessOfRepositoryOrder() {
		when(accountsRepository.findByAccountId(any())).thenReturn(listOfAccounts().get(0));
		TransactionsDetails a = transaction("dup", 2025, Calendar.JANUARY, 1);
		a.setId(1);
		TransactionsDetails b = transaction("dup", 2025, Calendar.JANUARY, 1);
		b.setId(2);
		TransactionsDetails pending = new TransactionsDetails();
		pending.setTransactionId("pending");
		pending.setTransactionTimestamp(date(2024, Calendar.DECEMBER, 31));
		pending.setId(3);
		when(transactionsRepository.findTransactionsByAccountId("20001"))
				.thenReturn(List.of(b, a, pending), List.of(a, pending, b), List.of(pending, b, a));

		List<Integer> seen = new ArrayList<>();
		String pageKey = null;
		do {
			Transactions page = fdxResourceService.getTransactions("20001", null, null, pageKey, null, 1);
			page.getTransactions().forEach(transaction -> seen.add(transaction.getId()));
			pageKey = page.getPage().getNextPageKey();
		} while (pageKey != null);

		// Effective (posted, else transaction) timestamp, then transactionId, then persistence key.
		assertEquals(List.of(3, 1, 2), seen);
	}

	@Test
	void transactionDateRangeRequiresBothDates() {
		InvalidFdxQueryException exception = assertThrows(InvalidFdxQueryException.class,
				() -> fdxResourceService.getTransactions("20001", "2025-01-01", null, null, null, null));

		assertEquals("703", exception.getCode());
	}

	@Test
	void testGetPaymentNetworksDetails() {
		when(accountsRepository.findByAccountId(any())).thenReturn(listOfAccounts().get(0));
		List<AccountPaymentNetwork> accountPaymentNetworks = new ArrayList<>();
		AccountPaymentNetwork details = new AccountPaymentNetwork();
		details.setBankId("1234");
		accountPaymentNetworks.add(details);
		when(paymentNetworksRepository.findByAccountId(any())).thenReturn(accountPaymentNetworks);
		AccountPaymentNetworkList response = fdxResourceService.getPaymentNetworksDetails("testAccountId");
		assertNotNull(response);
		assertEquals(1,response.getPaymentNetworks().size());
		assertEquals("1234",response.getPaymentNetworks().get(0).getBankId());
	}

	private static AccountPaymentNetwork network(String paymentNetworkId, PaymentNetworkType type,
			BankIdType bankIdType, PaymentNetworkIdentifierType identifierType, AccountPaymentNetworkStatus status) {
		AccountPaymentNetwork network = new AccountPaymentNetwork();
		network.setAccountId("10001");
		network.setPaymentNetworkId(paymentNetworkId);
		network.setType(type);
		network.setBankIdType(bankIdType);
		network.setIdentifierType(identifierType);
		network.setIdentifier(paymentNetworkId + "-identifier");
		network.setStatus(status);
		return network;
	}

	@Test
	void paymentNetworksAcceptIbanDefaultToDomesticBankIdsAndApply422PerSpec() {
		when(accountsRepository.findByAccountId("10001")).thenReturn(listOfAccounts().get(0));
		AccountPaymentNetwork ach = network("ach", PaymentNetworkType.US_ACH, BankIdType.US_ABA_NUMBER,
				PaymentNetworkIdentifierType.ACCOUNT_NUMBER, AccountPaymentNetworkStatus.ACTIVE);
		AccountPaymentNetwork swift = network("swift", PaymentNetworkType.SWIFT_WIRE, BankIdType.BIC,
				PaymentNetworkIdentifierType.IBAN, AccountPaymentNetworkStatus.ACTIVE);
		when(paymentNetworksRepository.findByAccountId("10001")).thenReturn(List.of(ach, swift));

		assertEquals(List.of(ach), fdxResourceService.getPaymentNetworksDetails("10001", null, null, null,
				null, null, null).getPaymentNetworks(), "omitted bankIdType defaults to domestic bank IDs");
		assertEquals(List.of(swift), fdxResourceService.getPaymentNetworksDetails("10001", null, null, null,
				"BIC", null, List.of("IBAN")).getPaymentNetworks());
		assertTrue(fdxResourceService.getPaymentNetworksDetails("10001", null, null, null, "BIC", null,
				List.of("TOKENIZED_ACCOUNT_NUMBER")).getPaymentNetworks().isEmpty(),
				"no 422 without requested paymentNetworkTypes");
		FdxResourceException incompatible = assertThrows(FdxResourceException.class,
				() -> fdxResourceService.getPaymentNetworksDetails("10001", null, null, null, null,
						List.of("US_ACH"), List.of("IBAN")));
		assertEquals(422, incompatible.getStatus().value());
		assertEquals("422", incompatible.getCode());
		assertEquals("400", assertThrows(InvalidFdxQueryException.class,
				() -> fdxResourceService.getPaymentNetworksDetails("10001", null, null, null, null, null,
						List.of("SORT_CODE"))).getCode());
	}

	@Test
	void revokingPaymentNetworkRevokesEveryNetworkTypeAndRecordsLifecycleEvents() {
		when(accountsRepository.findByAccountId("10001")).thenReturn(listOfAccounts().get(0));
		AccountPaymentNetwork ach = network("tok", PaymentNetworkType.US_ACH, BankIdType.US_ABA_NUMBER,
				PaymentNetworkIdentifierType.TOKENIZED_ACCOUNT_NUMBER, AccountPaymentNetworkStatus.ACTIVE);
		AccountPaymentNetwork rtp = network("tok", PaymentNetworkType.US_RTP, BankIdType.US_ABA_NUMBER,
				PaymentNetworkIdentifierType.TOKENIZED_ACCOUNT_NUMBER, AccountPaymentNetworkStatus.ACTIVE);
		when(paymentNetworksRepository.findByAccountIdAndPaymentNetworkIdOrderByIdAsc("10001", "tok"))
				.thenReturn(List.of(ach, rtp));

		fdxResourceService.revokePaymentNetwork("10001", "tok",
				"{\"reason\":\"SECURITY_EVENT\",\"initiator\":\"DATA_RECIPIENT\"}");

		assertEquals(AccountPaymentNetworkStatus.REVOKED, ach.getStatus());
		assertEquals(AccountPaymentNetworkStatus.REVOKED, rtp.getStatus());
		var events = org.mockito.ArgumentCaptor.forClass(PaymentNetworkLifecycleEvent.class);
		verify(paymentNetworkLifecycleEventRepository, org.mockito.Mockito.times(2)).save(events.capture());
		assertEquals(List.of(PaymentNetworkType.US_ACH, PaymentNetworkType.US_RTP),
				events.getAllValues().stream().map(PaymentNetworkLifecycleEvent::getPaymentNetworkType).toList());
		assertTrue(events.getAllValues().stream().allMatch(e -> e.getReason() == UpdateReason.SECURITY_EVENT
				&& e.getInitiator() == PartyType.DATA_RECIPIENT && e.getUpdatedTime() != null));

		FdxResourceException again = assertThrows(FdxResourceException.class, () -> fdxResourceService
				.revokePaymentNetwork("10001", "tok", "{\"reason\":\"USER_ACTION\",\"initiator\":\"INDIVIDUAL\"}"));
		assertEquals(409, again.getStatus().value());
	}

	@Test
	void revocationRejectsInvalidBodiesAndUnknownIdentifiers() {
		when(accountsRepository.findByAccountId("10001")).thenReturn(listOfAccounts().get(0));
		when(paymentNetworksRepository.findByAccountIdAndPaymentNetworkIdOrderByIdAsc("10001", "ach"))
				.thenReturn(List.of(network("ach", PaymentNetworkType.US_ACH, BankIdType.US_ABA_NUMBER,
						PaymentNetworkIdentifierType.ACCOUNT_NUMBER, AccountPaymentNetworkStatus.ACTIVE)));
		for (String body : new String[]{null, "", "not-json", "{\"initiator\":\"INDIVIDUAL\"}",
				"{\"reason\":\"USER_ACTION\"}", "{\"reason\":\"NOPE\",\"initiator\":\"INDIVIDUAL\"}",
				"{\"reason\":\"OTHER\",\"initiator\":\"INDIVIDUAL\"}"}) {
			FdxResourceException ex = assertThrows(FdxResourceException.class,
					() -> fdxResourceService.revokePaymentNetwork("10001", "ach", body), String.valueOf(body));
			assertEquals(400, ex.getStatus().value());
			assertEquals("401", ex.getCode());
		}
		when(paymentNetworksRepository.findByAccountIdAndPaymentNetworkIdOrderByIdAsc("10001", "missing"))
				.thenReturn(List.of());
		for (Runnable call : List.<Runnable>of(
				() -> fdxResourceService.getPaymentNetwork("10001", "missing"),
				() -> fdxResourceService.getPaymentNetworkLifecycleEvents("10001", "missing"),
				() -> fdxResourceService.revokePaymentNetwork("10001", "missing",
						"{\"reason\":\"USER_ACTION\",\"initiator\":\"INDIVIDUAL\"}"))) {
			FdxResourceException ex = assertThrows(FdxResourceException.class, call::run);
			assertEquals(404, ex.getStatus().value());
			assertEquals("1107", ex.getCode());
		}
	}

	@Test
	void testGetStatements() {
		List<Statement> list = new ArrayList<>();
		Statement statement = new Statement();
		statement.setAccountId("testAccountId");statement.setStatementId("testStatementId");
		statement.setStatus("AVAILABLE");
		list.add(statement);
		when(statementRepository.findStatementByAccountId(any())).thenReturn(list);
		when(accountsRepository.findByAccountId(any())).thenReturn(listOfAccounts().get(0));

		ResponseEntity<StatementsResponse> response = fdxResourceService.getStatements("testAccountId");
		assertNotNull(response);
		assertEquals("testStatementId", response.getBody().getStatements().get(0).getStatementId());
	}

	@Test
	void statementsApplyDateFiltersAndReturnEmptyPageWhenNoMatches() {
		Statement january = statement("january", 2025, Calendar.JANUARY, 15);
		Statement february = statement("february", 2025, Calendar.FEBRUARY, 15);
		when(accountsRepository.findByAccountId("20001")).thenReturn(listOfAccounts().get(0));
		when(statementRepository.findStatementByAccountId("20001")).thenReturn(List.of(january, february));

		ResponseEntity<StatementsResponse> response = fdxResourceService.getStatements("20001",
				"2025-01-01", "2025-01-31", null, null, 10);

		assertEquals(200, response.getStatusCode().value());
		assertEquals(1, response.getBody().getStatements().size());
		assertEquals("january", response.getBody().getStatements().get(0).getStatementId());

		when(statementRepository.findStatementByAccountId("20001")).thenReturn(List.of());
		ResponseEntity<StatementsResponse> emptyResponse = fdxResourceService.getStatements("20001",
				"2025-03-01", "2025-03-31", null, null, 10);
		assertEquals(200, emptyResponse.getStatusCode().value());
		assertTrue(emptyResponse.getBody().getStatements().isEmpty());
	}

	@Test
	void statementDateRangeRejectsReversedDates() {
		InvalidFdxQueryException exception = assertThrows(InvalidFdxQueryException.class,
				() -> fdxResourceService.getStatements("20001", "2025-02-01", "2025-01-01",
						null, null, null));

		assertEquals("703", exception.getCode());
	}

	@Test
	void testGetStatementsAccountNotFound() {
		when(accountsRepository.findByAccountId(any())).thenReturn(null);
		FdxResourceException ex = assertThrows(FdxResourceException.class,
				() -> fdxResourceService.getStatements("testAccountId"));
		assertEquals("701", ex.getCode());
		assertEquals(404, ex.getStatus().value());
	}


	@Test
	void testGetStatementsNotFound() {
		when(statementRepository.findStatementByAccountId(any())).thenReturn(List.of());
		when(accountsRepository.findByAccountId(any())).thenReturn(listOfAccounts().get(0));
		ResponseEntity<StatementsResponse> response = fdxResourceService.getStatements("testAccountId");
		assertNotNull(response);
		assertTrue(response.getStatusCode().is2xxSuccessful());
		assertTrue(response.getBody().getStatements().isEmpty());
	}


	@Test
	void testGetStatementsByStatementId() {
		Statement statement = new Statement();
		statement.setAccountId("testAccountId");statement.setStatementId("testStatementId");
		statement.setStatus("AVAILABLE");
		statement.setFile("%PDF-test".getBytes(java.nio.charset.StandardCharsets.UTF_8));
		when(statementRepository.findStatementByAccountIdAndStatementId(any(), any())).thenReturn(statement);
		when(accountsRepository.findByAccountId(any())).thenReturn(listOfAccounts().get(0));

		ResponseEntity<?> response = fdxResourceService.getStatementsByStatementId("testAccountId","testStatementId");
		assertNotNull(response);
		assertTrue(response.getStatusCode().is2xxSuccessful());
	}

	@Test
	void testGetStatementByStatementIdAccountNotFound() {

		when(accountsRepository.findByAccountId(any())).thenReturn(null);
		FdxResourceException ex = assertThrows(FdxResourceException.class,
				() -> fdxResourceService.getStatementsByStatementId("testAccountId","testStatementId"));
		assertEquals("701", ex.getCode());
		assertEquals(404, ex.getStatus().value());
	}


	@Test
	void testGetStatementByStatmentIdNotFound() {
		when(statementRepository.findStatementByAccountIdAndStatementId(any(), any())).thenReturn(null);
		when(accountsRepository.findByAccountId(any())).thenReturn(listOfAccounts().get(0));
		FdxResourceException ex = assertThrows(FdxResourceException.class,
				() -> fdxResourceService.getStatementsByStatementId("testAccountId","testStatementId"));
		assertEquals("1104", ex.getCode());
		assertEquals(404, ex.getStatus().value());
	}

	@Test
	void testValidateTokenWithRequestAccountIdEx(){
		assertThrows(FdxResourceException.class, () -> fdxResourceService.validateTokenWithRequestAccountId("testAccountId","testToken"));
	}

	@Test
	void testValidateTokenWithRequestAccountId() throws ApiException {
		assertDoesNotThrow(() -> fdxResourceService.validateTokenWithRequestAccountId(authorization,"20001"));
	}

	@Test
	void statementLookupIsScopedToRequestedAccount() {
		when(accountsRepository.findByAccountId("20001")).thenReturn(listOfAccounts().get(0));
		when(statementRepository.findStatementByAccountIdAndStatementId("20001", "40004")).thenReturn(null);

		FdxResourceException ex = assertThrows(FdxResourceException.class,
				() -> fdxResourceService.getStatementsByStatementId("20001", "40004"));
		assertEquals("1104", ex.getCode());
		verify(statementRepository).findStatementByAccountIdAndStatementId("20001", "40004");
	}

	@Test
	void allRelatedResourcesCheckAccountExistence() {
		List<Runnable> calls = List.of(
				() -> fdxResourceService.getAccountsDetails("missing"),
				() -> fdxResourceService.getContactsDetails("missing"),
				() -> fdxResourceService.getTransactions("missing"),
				() -> fdxResourceService.getPaymentNetworksDetails("missing"),
				() -> fdxResourceService.getStatements("missing"),
				() -> fdxResourceService.getStatementsByStatementId("missing", "statement"));
		for (Runnable call : calls) {
			FdxResourceException ex = assertThrows(FdxResourceException.class, call::run);
			assertEquals("701", ex.getCode());
			assertEquals(404, ex.getStatus().value());
		}
	}

	@Test
	void processingStatementAndMissingContactHaveStandardErrors() {
		when(accountsRepository.findByAccountId("20001")).thenReturn(listOfAccounts().get(0));
		Statement processing = new Statement();
		processing.setStatus("PROCESSING");
		when(statementRepository.findStatementByAccountIdAndStatementId("20001", "processing"))
				.thenReturn(processing);
		FdxResourceException ex = assertThrows(FdxResourceException.class,
				() -> fdxResourceService.getStatementsByStatementId("20001", "processing"));
		assertEquals("1300", ex.getCode());
		assertEquals(400, ex.getStatus().value());
		ex = assertThrows(FdxResourceException.class, () -> fdxResourceService.getContactsDetails("20001"));
		assertEquals("1107", ex.getCode());
		assertEquals(404, ex.getStatus().value());
	}

	private static TransactionsDetails transaction(String id, int year, int month, int day) {
		TransactionsDetails transaction = new TransactionsDetails();
		transaction.setTransactionId(id);
		transaction.setPostedTimestamp(date(year, month, day));
		return transaction;
	}

	private static Statement statement(String id, int year, int month, int day) {
		Statement statement = new Statement();
		statement.setAccountId("20001");
		statement.setStatementId(id);
		statement.setStatementDate(date(year, month, day));
		return statement;
	}

	private static Calendar date(int year, int month, int day) {
		Calendar calendar = Calendar.getInstance(TimeZone.getTimeZone("UTC"));
		calendar.clear();
		calendar.set(year, month, day);
		return calendar;
	}
}
