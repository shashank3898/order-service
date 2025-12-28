package com.tcs.ecom.paymentservice.service;

import java.math.BigDecimal;

import org.json.JSONObject;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import com.razorpay.RazorpayClient;
import com.razorpay.Utils;
import com.tcs.ecom.paymentservice.dto.PaymentCancelRequest;
import com.tcs.ecom.paymentservice.dto.PaymentRequest;
import com.tcs.ecom.paymentservice.dto.PaymentStatus;
import com.tcs.ecom.paymentservice.entity.Payment;
import com.tcs.ecom.paymentservice.exception.PaymentException;
import com.tcs.ecom.paymentservice.exception.PaymentNotFoundException;
import com.tcs.ecom.paymentservice.repository.PaymentRepository;

import jakarta.transaction.Transactional;

@Service
@Transactional
public class PaymentService {

	private final RazorpayClient client;
	private final RestTemplate restTemplate;
	private final PaymentRepository repository;

	@Value("${razorpay.key-secret}")
	private String razorpayKeySecret;

	public PaymentService(RazorpayClient client, RestTemplate restTemplate, PaymentRepository repository) {
		this.client = client;
		this.restTemplate = restTemplate;
		this.repository = repository;
	}

	public Payment createPayment(PaymentRequest request) throws Exception {

		JSONObject options = new JSONObject();
		options.put("amount", request.getAmount() * 100);
		options.put("currency", "INR");
		options.put("receipt", "txn_" + System.currentTimeMillis());
		var razorpayOrder = client.orders.create(options);

		Payment payment = new Payment();
		payment.setOrderId(request.getOrderId());
		payment.setAmount(BigDecimal.valueOf(request.getAmount()));
		payment.setStatus(PaymentStatus.CREATED);
		payment.setRazorpayOrderId(razorpayOrder.get("id"));
		return repository.save(payment);
	}

	public void cancelPayment(PaymentCancelRequest request) {
		
		Payment payment = repository.findByOrderId(request.getOrderId())
				.orElseThrow(() -> new RuntimeException("Payment not found"));

		payment.setStatus(PaymentStatus.CANCELLED);

		String url = "http://ORDER-SERVICE/orders/"+request.getOrderId()+"/cancel";
		restTemplate.put(url, null);

	}

	public void verifyAndMarkSuccess(String razorpayOrderId, String razorpayPaymentId, String razorpaySignature) {

		Payment payment = repository.findByRazorpayOrderId(razorpayOrderId)
				.orElseThrow(() -> new PaymentNotFoundException(razorpayOrderId));

		String payload = razorpayOrderId + "|" + razorpayPaymentId;

		try {
			boolean isValid = Utils.verifySignature(payload, razorpaySignature, razorpayKeySecret);
			if (!isValid) {
				throw new PaymentException("Invalid payment signature");
			}
		} catch (Exception e) {
			throw new PaymentException("Payment verification failed");
		}

		if (!payment.getStatus().canTransitionTo(PaymentStatus.SUCCESS)) {
			throw new PaymentException("Invalid payment state transition");
		}

		payment.setStatus(PaymentStatus.SUCCESS);
		payment.setRazorpayPaymentId(razorpayPaymentId);

		repository.save(payment);

		notifyOrderService(payment.getOrderId(), razorpayPaymentId);
	}

	private void notifyOrderService(Long orderId, String paymentId) {

		String url = "http://ORDER-SERVICE/orders/{id}/status?status=PAID&paymentId={pid}";
		restTemplate.put(url, null, orderId, paymentId);
	}

}
