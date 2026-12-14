package com.virtusa.dispute.auth.dto;

import java.util.List;

public record LoginResult(CustomerResponse customer, List<String> authorities) {}
