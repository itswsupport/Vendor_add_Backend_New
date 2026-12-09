package com.repl.vendor.service;

import java.util.List;

import com.repl.vendor.constant.Status;
import com.repl.vendor.dto.request.ExistingDecisionRequest;
import com.repl.vendor.dto.response.VendorRequestSummary;

/** The budget controller's side of existing-vendor update requests. */
public interface ExistingVendorService {

	List<VendorRequestSummary> list(long approverCode, Status status);

	String decide(long requestId, ExistingDecisionRequest request);
}