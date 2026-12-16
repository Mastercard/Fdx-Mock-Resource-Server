package com.mastercard.fdx.mock.repository;

import com.mastercard.fdx.mock.entity.PaymentNetworkLifecycleEvent;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface PaymentNetworkLifecycleEventRepository extends JpaRepository<PaymentNetworkLifecycleEvent, Long> {

	List<PaymentNetworkLifecycleEvent> findByAccountIdAndPaymentNetworkIdOrderByIdAsc(String accountId,
			String paymentNetworkId);
}
