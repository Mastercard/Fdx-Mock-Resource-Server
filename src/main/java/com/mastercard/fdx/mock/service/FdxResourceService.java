package com.mastercard.fdx.mock.service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;

import org.json.JSONArray;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.mastercard.fdx.mock.dto.AccountPaymentNetworkList;
import com.mastercard.fdx.mock.dto.Accounts;
import com.mastercard.fdx.mock.dto.PaymentNetworkLifecycleEvents;
import com.mastercard.fdx.mock.dto.RevocationRequest;
import com.mastercard.fdx.mock.dto.StatementsResponse;
import com.mastercard.fdx.mock.entity.AccountContact;
import com.mastercard.fdx.mock.entity.AccountDescriptor;
import com.mastercard.fdx.mock.entity.AccountPaymentNetwork;
import com.mastercard.fdx.mock.entity.PaymentNetworkLifecycleEvent;
import com.mastercard.fdx.mock.entity.Statement;
import com.mastercard.fdx.mock.enums.AccountPaymentNetworkStatus;
import com.mastercard.fdx.mock.enums.BankIdType;
import com.mastercard.fdx.mock.enums.PaymentNetworkIdentifierType;
import com.mastercard.fdx.mock.enums.PaymentNetworkType;
import com.mastercard.fdx.mock.enums.UpdateReason;
import com.mastercard.fdx.mock.exception.ApiException;
import com.mastercard.fdx.mock.exception.InvalidFdxQueryException;
import com.mastercard.fdx.mock.exception.FdxResourceException;
import com.mastercard.fdx.mock.dto.HateoasLink;
import com.mastercard.fdx.mock.repository.AccountsRepository;
import com.mastercard.fdx.mock.repository.ContactRepository;
import com.mastercard.fdx.mock.repository.PaymentNetworkLifecycleEventRepository;
import com.mastercard.fdx.mock.repository.PaymentNetworksRepository;
import com.mastercard.fdx.mock.repository.StatementRepository;
import com.mastercard.fdx.mock.repository.TransactionsRepository;
import com.mastercard.fdx.mock.transaction.dto.Transactions;
import com.mastercard.fdx.mock.transaction.dto.TransactionsDetails;
import com.mastercard.fdx.mock.utilities.JwtDecoderUtils;
import com.mastercard.fdx.mock.utilities.FdxDates;
import com.mastercard.fdx.mock.utilities.FdxPagination;

@Service
public class FdxResourceService {

	private static final ObjectMapper MAPPER = new ObjectMapper();
	private static final Set<BankIdType> DOMESTIC_BANK_ID_TYPES =
			EnumSet.of(BankIdType.US_ABA_NUMBER, BankIdType.CA_ROUTING_NUMBER);
	
	 @Autowired
	 AccountsRepository accountsRepository;
	 
	 @Autowired
	 TransactionsRepository transactionsRepository;
	 
	 @Autowired
	 ContactRepository contactRepository;
	 
	 @Autowired
	 PaymentNetworksRepository paymentNetworksRepository;

	 @Autowired
	 PaymentNetworkLifecycleEventRepository paymentNetworkLifecycleEventRepository;
	 
	 @Autowired StatementRepository statementRepository;
	 
	public Accounts getAccountsList(String authorization) {
		return getAccountsList(authorization, null, null, null, null, null);
	}

	public Accounts getAccountsList(String authorization, List<String> requestedAccountIds, String resultType,
									String pageKey, String offset, Integer limit) {
		List<? extends AccountDescriptor> accountList = null;

		List<String> list = getAccountsIdFromToken(authorization);
		accountList =  accountsRepository.findByAccountIds(list);
		Set<String> requestedIds = requestedAccountIds == null ? null : Set.copyOf(requestedAccountIds);
		String normalizedResultType = resultType == null ? "lightweight" : resultType;
		if (!normalizedResultType.equals("lightweight") && !normalizedResultType.equals("details")) {
			throw new InvalidFdxQueryException("400", "resultType must be lightweight or details");
		}
		List<AccountDescriptor> result = new ArrayList<>();
		if(Objects.nonNull(accountList)) {
			result = accountList.stream()
					.filter(account -> requestedIds == null || requestedIds.contains(account.getInstitutionAccountId()))
					.sorted(Comparator.comparing(AccountDescriptor::getInstitutionAccountId,
							Comparator.nullsLast(String::compareTo)))
					.map(account -> normalizedResultType.equals("details") ? account : descriptor(account))
					.collect(Collectors.toList());
		}
		FdxPagination pagination = FdxPagination.from(pageKey, offset, limit);
		Map<String, String> query = new LinkedHashMap<>();
		if (requestedAccountIds != null && !requestedAccountIds.isEmpty()) {
			query.put("accountIds", String.join(",", requestedAccountIds));
		}
		query.put("resultType", normalizedResultType);
		Accounts accounts = new Accounts();
		FdxPagination.Result<AccountDescriptor> page =
				pagination.apply(result, "/fdx/v6/accounts", query);
		accounts.setAccounts(new ArrayList<>(page.items()));
		accounts.setPage(page.page());
		accounts.setLinks(page.links());
		return accounts;
	}
	
	public ResponseEntity<AccountDescriptor> getAccountsDetails(String accountId) {
		return ResponseEntity.ok(requireAccount(accountId));
	}
	
	public AccountContact getContactsDetails(String accountId) {
		requireAccount(accountId);
		AccountContact contact = contactRepository.findByAccountId(accountId);
		if (contact == null) {
			throw new FdxResourceException(HttpStatus.NOT_FOUND, "1107", "Contact data not found");
		}
		return contact;
	}
	
	public Transactions getTransactions(String accountId) {
		return getTransactions(accountId, null, null, null, null, null);
	}

	public Transactions getTransactions(String accountId, String startDate, String endDate,
										String pageKey, String offset, Integer limit) {
		DateRange dateRange = parseDateRange(startDate, endDate);
		requireAccount(accountId);
		List<TransactionsDetails> allTransactions = transactionsRepository.findTransactionsByAccountId(accountId);
		// Total order (ending with the persistence key) keeps pages stable when timestamps/IDs repeat.
		List<TransactionsDetails> transactionsDetails = allTransactions
				.stream()
				.filter(transaction -> dateRange.includes(effectiveTimestamp(transaction)))
				.sorted(Comparator.comparing(FdxResourceService::effectiveTimestamp,
						Comparator.nullsLast(Comparator.naturalOrder()))
						.thenComparing(TransactionsDetails::getTransactionId,
								Comparator.nullsLast(String::compareTo))
						.thenComparingInt(TransactionsDetails::getId))
				.collect(Collectors.toList());
		FdxPagination pagination = FdxPagination.from(pageKey, offset, limit);
		Map<String, String> query = dateQuery(startDate, endDate);
		Transactions transactions = new Transactions();
		FdxPagination.Result<TransactionsDetails> page = pagination.apply(transactionsDetails,
				"/fdx/v6/accounts/" + accountId + "/transactions", query);
		transactions.setPage(page.page());
		transactions.setLinks(page.links());
		transactions.setTransactions(page.items());
		return transactions;
	}
	
	public AccountPaymentNetworkList getPaymentNetworksDetails(String accountId) {
		return getPaymentNetworksDetails(accountId, null, null, null);
	}

	public AccountPaymentNetworkList getPaymentNetworksDetails(String accountId, String pageKey,
															  String offset, Integer limit) {
		return getPaymentNetworksDetails(accountId, pageKey, offset, limit, null, null, null);
	}

	public AccountPaymentNetworkList getPaymentNetworksDetails(String accountId, String pageKey,
			String offset, Integer limit, String bankIdType, List<String> paymentNetworkTypes,
			List<String> identifierTypes) {
		requireAccount(accountId);
		Set<BankIdType> bankIdTypes = parseEnums(bankIdType == null ? null : List.of(bankIdType),
				BankIdType.class, "bankIdType");
		BankIdType requestedBankIdType = bankIdTypes == null ? null : bankIdTypes.iterator().next();
		Set<PaymentNetworkType> networkTypes = parseEnums(paymentNetworkTypes, PaymentNetworkType.class,
				"paymentNetworkTypes");
		Set<PaymentNetworkIdentifierType> idTypes = parseEnums(identifierTypes,
				PaymentNetworkIdentifierType.class, "identifierTypes");
		// When bankIdType is omitted, v6.5 defaults to the institution's domestic bank IDs.
		Predicate<AccountPaymentNetwork> bankIdMatches = network -> requestedBankIdType != null
				? requestedBankIdType == network.getBankIdType()
				: network.getBankIdType() == null || DOMESTIC_BANK_ID_TYPES.contains(network.getBankIdType());
		Predicate<AccountPaymentNetwork> identifierMatches = network -> idTypes == null
				|| idTypes.contains(network.getIdentifierType());
		List<AccountPaymentNetwork> all = paymentNetworksRepository.findByAccountId(accountId);
		if (networkTypes != null && (requestedBankIdType != null || idTypes != null)) {
			for (PaymentNetworkType networkType : networkTypes) {
				List<AccountPaymentNetwork> ofType = all.stream()
						.filter(network -> network.getType() == networkType).toList();
				if (!ofType.isEmpty() && ofType.stream().noneMatch(bankIdMatches.and(identifierMatches))) {
					throw new FdxResourceException(HttpStatus.UNPROCESSABLE_ENTITY, "422",
							"Unprocessable due to requested bankIdType or identifierType(s) not compatible with"
									+ " one or more of requested paymentNetworkType(s)");
				}
			}
		}
		List<AccountPaymentNetwork> list = all.stream()
				.filter(network -> networkTypes == null || networkTypes.contains(network.getType()))
				.filter(bankIdMatches)
				.filter(identifierMatches)
				.sorted(PAYMENT_NETWORK_ORDER)
				.collect(Collectors.toList());
		FdxPagination pagination = FdxPagination.forPaymentNetworks(pageKey, offset, limit);
		Map<String, String> query = new LinkedHashMap<>();
		if (bankIdType != null) query.put("bankIdType", bankIdType);
		if (paymentNetworkTypes != null) query.put("paymentNetworkTypes", String.join(",", paymentNetworkTypes));
		if (identifierTypes != null) query.put("identifierTypes", String.join(",", identifierTypes));
		AccountPaymentNetworkList accountPaymentNetworkLists = new AccountPaymentNetworkList();
		FdxPagination.Result<AccountPaymentNetwork> page = pagination.apply(list,
				"/fdx/v6/accounts/" + accountId + "/payment-networks", query);
		accountPaymentNetworkLists.setPage(page.page());
		accountPaymentNetworkLists.setLinks(page.links());
		accountPaymentNetworkLists.setPaymentNetworks(page.items());
		return accountPaymentNetworkLists;
	}

	private static final Comparator<AccountPaymentNetwork> PAYMENT_NETWORK_ORDER = Comparator
			.comparing((AccountPaymentNetwork network) -> network.getType() == null ? null : network.getType().name(),
					Comparator.nullsLast(String::compareTo))
			.thenComparing(AccountPaymentNetwork::getIdentifier, Comparator.nullsLast(String::compareTo))
			.thenComparingInt(AccountPaymentNetwork::getId);

	/** All payment networks (one per network type) that share the given paymentNetworkId. */
	public AccountPaymentNetworkList getPaymentNetwork(String accountId, String paymentNetworkId) {
		AccountPaymentNetworkList response = new AccountPaymentNetworkList();
		response.setPaymentNetworks(requirePaymentNetworks(accountId, paymentNetworkId));
		return response;
	}

	/**
	 * Revokes the payment network identifier across every network type it is issued on and records a
	 * lifecycle event for each one.
	 */
	@Transactional
	public void revokePaymentNetwork(String accountId, String paymentNetworkId, String requestBody) {
		List<AccountPaymentNetwork> networks = requirePaymentNetworks(accountId, paymentNetworkId);
		RevocationRequest request = parseRevocationRequest(requestBody);
		List<AccountPaymentNetwork> active = networks.stream()
				.filter(network -> network.getStatus() != AccountPaymentNetworkStatus.REVOKED).toList();
		if (active.isEmpty()) {
			throw new FdxResourceException(HttpStatus.CONFLICT, "409",
					"Payment network identifier is already revoked");
		}
		Instant now = Instant.now();
		for (AccountPaymentNetwork network : active) {
			network.setStatus(AccountPaymentNetworkStatus.REVOKED);
			PaymentNetworkLifecycleEvent event = new PaymentNetworkLifecycleEvent();
			event.setAccountId(accountId);
			event.setPaymentNetworkId(paymentNetworkId);
			event.setPaymentNetworkType(network.getType());
			event.setStatus(AccountPaymentNetworkStatus.REVOKED);
			event.setReason(request.getReason());
			event.setOtherReason(request.getOtherReason());
			event.setInitiator(request.getInitiator());
			event.setUpdatedTime(now);
			paymentNetworkLifecycleEventRepository.save(event);
		}
		paymentNetworksRepository.saveAll(active);
	}

	public PaymentNetworkLifecycleEvents getPaymentNetworkLifecycleEvents(String accountId, String paymentNetworkId) {
		requirePaymentNetworks(accountId, paymentNetworkId);
		return new PaymentNetworkLifecycleEvents(paymentNetworkLifecycleEventRepository
				.findByAccountIdAndPaymentNetworkIdOrderByIdAsc(accountId, paymentNetworkId));
	}

	private List<AccountPaymentNetwork> requirePaymentNetworks(String accountId, String paymentNetworkId) {
		requireAccount(accountId);
		List<AccountPaymentNetwork> networks = paymentNetworksRepository
				.findByAccountIdAndPaymentNetworkIdOrderByIdAsc(accountId, paymentNetworkId);
		if (networks == null || networks.isEmpty()) {
			throw new FdxResourceException(HttpStatus.NOT_FOUND, "1107", "Data not found for request parameters");
		}
		return networks;
	}

	private static RevocationRequest parseRevocationRequest(String body) {
		RevocationRequest request;
		try {
			request = StringUtils.hasText(body) ? MAPPER.readValue(body, RevocationRequest.class) : null;
		} catch (JsonProcessingException ex) {
			request = null;
		}
		if (request == null || request.getReason() == null || request.getInitiator() == null
				|| (request.getReason() == UpdateReason.OTHER && !StringUtils.hasText(request.getOtherReason()))) {
			throw new FdxResourceException(HttpStatus.BAD_REQUEST, "401", "Invalid Input");
		}
		return request;
	}
	
	public void validateTokenWithRequestAccountId(String authorization, String accountId) throws ApiException {
		List<String> list= getAccountsIdFromToken(authorization);
		boolean isAccountIdPresent =  list.contains(accountId);
		if(!isAccountIdPresent) {
			// Do not disclose existence of accounts outside the token's consent.
			throw new FdxResourceException(HttpStatus.NOT_FOUND, "701", "Account not found");
		}
	}

	private List<String> getAccountsIdFromToken(String authorization){
		List<String> list = new ArrayList<>();
		JSONArray accountIds = JwtDecoderUtils.getAccountIdsFromToken(authorization);
		if(Objects.nonNull(accountIds))
			for (int i = 0; i < accountIds.length() ; i++){
				list.add(accountIds.get(i).toString());
			}
		
		return list;
	}

	public ResponseEntity<StatementsResponse> getStatements(String accountId) {
		return getStatements(accountId, null, null, null, null, null);
	}

	public ResponseEntity<StatementsResponse> getStatements(String accountId, String startDate, String endDate,
															 String pageKey, String offset, Integer limit) {
		DateRange dateRange = parseDateRange(startDate, endDate);
		StatementsResponse statementsResponse = new StatementsResponse();
		requireAccount(accountId);
		
		List<Statement> allStatements = statementRepository.findStatementByAccountId(accountId);
		List<Statement> statement = allStatements.stream()
				.filter(item -> dateRange.includes(item.getStatementDate()))
				.sorted(Comparator.comparing(Statement::getStatementDate,
						Comparator.nullsLast(Comparator.reverseOrder()))
						.thenComparing(Statement::getStatementId, Comparator.nullsLast(String::compareTo))
						.thenComparingInt(Statement::getId))
				.collect(Collectors.toList());
		statement.forEach(item -> item.setLinks(List.of(new HateoasLink(
				"/fdx/v6/accounts/" + accountId + "/statements/" + item.getStatementId(),
				"GET", "self", List.of("application/pdf")))));
		FdxPagination pagination = FdxPagination.from(pageKey, offset, limit);
		FdxPagination.Result<Statement> page = pagination.apply(statement,
				"/fdx/v6/accounts/" + accountId + "/statements", dateQuery(startDate, endDate));
		statementsResponse.setStatements(page.items());
		statementsResponse.setPage(page.page());
		statementsResponse.setLinks(page.links());
		return new ResponseEntity<>(statementsResponse,HttpStatus.OK);
	}
	
	public ResponseEntity<Object> getStatementsByStatementId(String accountId,String statementId) {
		requireAccount(accountId);
		
		Statement statement = statementRepository.findStatementByAccountIdAndStatementId(accountId, statementId);
		if (statement == null) {
			throw new FdxResourceException(HttpStatus.NOT_FOUND, "1104", "Statement id not found for Account");
		}
		if ("PROCESSING".equals(statement.getStatus())) {
			throw new FdxResourceException(HttpStatus.BAD_REQUEST, "1300", "Statement is Processing");
		}
		if (statement.getFile() == null) {
			throw new FdxResourceException(HttpStatus.NOT_FOUND, "1108", "Statement file not available");
		}
		return ResponseEntity.ok().contentType(MediaType.APPLICATION_PDF).body(statement.getFile());
	}

	private AccountDescriptor requireAccount(String accountId) {
		AccountDescriptor account = accountsRepository.findByAccountId(accountId);
		if (account == null) {
			throw new FdxResourceException(HttpStatus.NOT_FOUND, "701", "Account not found");
		}
		return account;
	}

	private static void validateValues(List<String> values, Set<String> allowed, String name) {
		if (values != null && (values.isEmpty() || !allowed.containsAll(values))) {
			throw new InvalidFdxQueryException("400", "Invalid " + name);
		}
	}

	private static <E extends Enum<E>> Set<E> parseEnums(List<String> values, Class<E> type, String name) {
		if (values == null) {
			return null;
		}
		if (values.isEmpty()) {
			throw new InvalidFdxQueryException("400", "Invalid " + name);
		}
		Set<E> parsed = new LinkedHashSet<>();
		for (String value : values) {
			try {
				parsed.add(Enum.valueOf(type, value));
			} catch (IllegalArgumentException | NullPointerException ex) {
				throw new InvalidFdxQueryException("400", "Invalid " + name);
			}
		}
		return parsed;
	}

	public static AccountDescriptor descriptor(AccountDescriptor account) {
		AccountDescriptor result = new AccountDescriptor();
		result.setInstitutionAccountId(account.getInstitutionAccountId());
		result.setAccountCategory(account.getAccountCategory());
		result.setParentAccountId(account.getParentAccountId());
		result.setAccountType(account.getAccountType());
		result.setAccountNumber(account.getAccountNumber());
		result.setAccountNumberDisplay(account.getAccountNumberDisplay());
		result.setProductName(account.getProductName());
		result.setNickname(account.getNickname());
		result.setStatus(account.getStatus());
		result.setDescription(account.getDescription());
		result.setAccountOpenDate(account.getAccountOpenDate());
		result.setAccountCloseDate(account.getAccountCloseDate());
		result.setCurrency(account.getCurrency());
		return result;
	}

	private static Map<String, String> dateQuery(String startDate, String endDate) {
		Map<String, String> query = new LinkedHashMap<>();
		if (startDate != null) {
			query.put("startDate", startDate);
		}
		if (endDate != null) {
			query.put("endDate", endDate);
		}
		return query;
	}

	private static java.util.Calendar effectiveTimestamp(TransactionsDetails transaction) {
		return transaction.getPostedTimestamp() != null
				? transaction.getPostedTimestamp() : transaction.getTransactionTimestamp();
	}

	private static DateRange parseDateRange(String startDate, String endDate) {
		LocalDate[] range = FdxDates.parseRange(startDate, endDate);
		return range == null ? new DateRange(null, null) : new DateRange(range[0], range[1]);
	}

	private record DateRange(LocalDate start, LocalDate end) {

		private boolean includes(java.util.Calendar timestamp) {
			if (start == null || timestamp == null) {
				return start == null;
			}
			LocalDate date = Instant.ofEpochMilli(timestamp.getTimeInMillis()).atZone(ZoneOffset.UTC).toLocalDate();
			return !date.isBefore(start) && !date.isAfter(end);
		}
	}

}
