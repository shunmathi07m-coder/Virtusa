package com.virtusa.dispute.controller;

import com.virtusa.dispute.dto.DisputeRequest;
import com.virtusa.dispute.entity.Dispute;
import com.virtusa.dispute.entity.DisputeStatus;
import com.virtusa.dispute.exception.DuplicateReferenceException;
import com.virtusa.dispute.exception.DisputeNotFoundException;
import com.virtusa.dispute.exception.GlobalExceptionHandler;
import com.virtusa.dispute.service.DisputeService;
import com.virtusa.dispute.workflow.WorkflowActor;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.math.BigDecimal;
import java.util.List;
import java.util.stream.Stream;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class DisputeControllerTest {

    @Mock
    private DisputeService disputeService;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(new DisputeController(disputeService))
                .setControllerAdvice(new GlobalExceptionHandler())
                .defaultRequest(get("/").principal(customerPrincipal()))
                .build();
    }

    @Test
    void createsDispute() throws Exception {
        when(disputeService.createDispute(any(DisputeRequest.class), any())).thenReturn(dispute());

        mockMvc.perform(post("/api/disputes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validCreateRequest()))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.referenceNo").value("REF-100"));

        verify(disputeService).createDispute(any(DisputeRequest.class), any());
    }

    @Test
    void retrievesAllDisputes() throws Exception {
        when(disputeService.getDisputesForCustomer("customer@example.test"))
                .thenReturn(List.of(dispute()));

        mockMvc.perform(get("/api/disputes"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].referenceNo").value("REF-100"));

        verify(disputeService).getDisputesForCustomer("customer@example.test");
    }

    @Test
    void allowsStaffToListAllDisputes() throws Exception {
        when(disputeService.getAllDisputes()).thenReturn(List.of(dispute()));

        mockMvc.perform(get("/api/disputes").principal(staffPrincipal()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].referenceNo").value("REF-100"));

        verify(disputeService).getAllDisputes();
    }

    @Test
    void retrievesDisputeById() throws Exception {
        when(disputeService.getDisputeByIdForCustomer(1L, "customer@example.test"))
                .thenReturn(dispute());

        mockMvc.perform(get("/api/disputes/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.referenceNo").value("REF-100"));

        verify(disputeService).getDisputeByIdForCustomer(1L, "customer@example.test");
    }

    @Test
    void returnsNotFoundForMissingDisputeId() throws Exception {
        when(disputeService.getDisputeByIdForCustomer(99L, "customer@example.test"))
                .thenThrow(new DisputeNotFoundException("99"));

        mockMvc.perform(get("/api/disputes/99"))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.title").value("Not Found"))
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.detail").value("Dispute not found: 99"));
    }

    @Test
    void updatesStatusUsingPut() throws Exception {
        when(disputeService.updateStatus(1L, DisputeStatus.RESOLVED, analystActor()))
                .thenReturn(dispute());

        mockMvc.perform(put("/api/disputes/1/status")
                        .principal(staffPrincipal())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"RESOLVED\"}"))
                .andExpect(status().isOk());

        verify(disputeService).updateStatus(1L, DisputeStatus.RESOLVED, analystActor());
    }

    @Test
    void returnsNotFoundWhenUpdatingMissingDispute() throws Exception {
        when(disputeService.updateStatus(99L, DisputeStatus.RESOLVED, analystActor()))
                .thenThrow(new DisputeNotFoundException("99"));

        mockMvc.perform(put("/api/disputes/99/status")
                        .principal(staffPrincipal())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"RESOLVED\"}"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("Dispute not found: 99"));
    }

    @Test
    void returnsNotFoundWhenPatchingMissingDisputeWithSameProblemDetail() throws Exception {
        when(disputeService.updateStatus(99L, DisputeStatus.RESOLVED, analystActor()))
                .thenThrow(new DisputeNotFoundException("99"));

        mockMvc.perform(patch("/api/disputes/99/status")
                        .principal(staffPrincipal())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"RESOLVED\"}"))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.title").value("Not Found"))
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.detail").value("Dispute not found: 99"));
    }

    @Test
    void preservesStatusUpdateUsingPatch() throws Exception {
        when(disputeService.updateStatus(1L, DisputeStatus.RESOLVED, analystActor()))
                .thenReturn(dispute());

        mockMvc.perform(patch("/api/disputes/1/status")
                        .principal(staffPrincipal())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"RESOLVED\"}"))
                .andExpect(status().isOk());

        verify(disputeService).updateStatus(1L, DisputeStatus.RESOLVED, analystActor());
    }

    @Test
    void searchesByReferenceNumberPath() throws Exception {
        when(disputeService.findByReferenceNoForCustomer("REF-100", "customer@example.test"))
                .thenReturn(dispute());

        mockMvc.perform(get("/api/disputes/reference/REF-100"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.referenceNo").value("REF-100"));

        verify(disputeService).findByReferenceNoForCustomer("REF-100", "customer@example.test");
    }

    @Test
    void returnsNotFoundWhenReferenceNumberDoesNotExist() throws Exception {
        when(disputeService.findByReferenceNoForCustomer("REF-404", "customer@example.test"))
                .thenThrow(new DisputeNotFoundException("REF-404"));

        mockMvc.perform(get("/api/disputes/reference/REF-404"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("Dispute not found: REF-404"));
    }

    @Test
    void preservesReferenceNumberQuerySearch() throws Exception {
        when(disputeService.findByReferenceNoForCustomer("REF-100", "customer@example.test"))
                .thenReturn(dispute());

        mockMvc.perform(get("/api/disputes/search").param("referenceNo", "REF-100"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.referenceNo").value("REF-100"));

        verify(disputeService).findByReferenceNoForCustomer("REF-100", "customer@example.test");
    }

    @Test
    void returnsNotFoundWhenQueryReferenceDoesNotExist() throws Exception {
        when(disputeService.findByReferenceNoForCustomer("REF-404", "customer@example.test"))
                .thenThrow(new DisputeNotFoundException("REF-404"));

        mockMvc.perform(get("/api/disputes/search").param("referenceNo", "REF-404"))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.title").value("Not Found"))
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.detail").value("Dispute not found: REF-404"));
    }

    @Test
    void deletesDispute() throws Exception {
        mockMvc.perform(delete("/api/disputes/1"))
                .andExpect(status().isNoContent());

        verify(disputeService).deleteDispute(1L);
    }

    @Test
    void returnsNotFoundWhenDeletingMissingDispute() throws Exception {
        doThrow(new DisputeNotFoundException("99"))
                .when(disputeService).deleteDispute(99L);

        mockMvc.perform(delete("/api/disputes/99"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("Dispute not found: 99"));
    }

    @Test
    void returnsConflictForDuplicateReferenceWithoutDatabaseDetails() throws Exception {
        when(disputeService.createDispute(any(DisputeRequest.class), any()))
                .thenThrow(new DuplicateReferenceException());

        mockMvc.perform(post("/api/disputes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validCreateRequest()))
                .andExpect(status().isConflict())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.title").value("Conflict"))
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.detail")
                        .value("A dispute with this reference number already exists."))
                .andExpect(content().string(not(containsString("database detail"))));
    }

    @ParameterizedTest
    @MethodSource("invalidCreateRequests")
    void rejectsInvalidCreateRequest(String requestBody, String field) throws Exception {
        mockMvc.perform(post("/api/disputes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.detail").value("Request validation failed"))
                .andExpect(jsonPath("$.errors." + field).exists());

        verifyNoInteractions(disputeService);
    }

    @Test
    void rejectsMissingRequiredCreateFields() throws Exception {
        mockMvc.perform(post("/api/disputes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.referenceNo").exists())
                .andExpect(jsonPath("$.errors.transactionId").exists())
                .andExpect(jsonPath("$.errors.amount").exists())
                .andExpect(jsonPath("$.errors.reason").exists());

        verifyNoInteractions(disputeService);
    }

    @Test
    void rejectsInvalidStatus() throws Exception {
        mockMvc.perform(put("/api/disputes/1/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"NOT_A_STATUS\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.title").value("Bad Request"))
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.detail")
                        .value("Request body is invalid or contains an unsupported value"));

        verifyNoInteractions(disputeService);
    }

    @Test
    void rejectsUnknownStatusUsingPatchWithSameProblemDetail() throws Exception {
        mockMvc.perform(patch("/api/disputes/1/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"NOT_A_STATUS\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.title").value("Bad Request"))
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.detail")
                        .value("Request body is invalid or contains an unsupported value"));

        verifyNoInteractions(disputeService);
    }

    @Test
    void rejectsNullStatus() throws Exception {
        mockMvc.perform(patch("/api/disputes/1/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":null}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("Request validation failed"))
                .andExpect(jsonPath("$.errors.status").exists());

        verifyNoInteractions(disputeService);
    }

    @Test
    void rejectsMalformedJsonWithoutExposingParserDetails() throws Exception {
        mockMvc.perform(post("/api/disputes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"referenceNo\":"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.detail")
                        .value("Request body is invalid or contains an unsupported value"))
                .andExpect(content().string(not(containsString("JsonParseException"))));

        verifyNoInteractions(disputeService);
    }

    @Test
    void returnsProblemDetailForMissingSearchQueryParameter() throws Exception {
        mockMvc.perform(get("/api/disputes/search"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.detail")
                        .value("Required parameter 'referenceNo' is missing"));

        verifyNoInteractions(disputeService);
    }

    @Test
    void rejectsInvalidPathId() throws Exception {
        mockMvc.perform(get("/api/disputes/not-a-number"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("Invalid value for parameter 'id'"));

        verifyNoInteractions(disputeService);
    }

    static Stream<Arguments> invalidCreateRequests() {
        return Stream.of(
                Arguments.of(createRequest(" ", "Customer", "TX-100", "25.00", "Reason"), "referenceNo"),
                Arguments.of(createRequest("R".repeat(65), "Customer", "TX-100", "25.00", "Reason"), "referenceNo"),
                Arguments.of(createRequest("REF-100", "Customer", " ", "25.00", "Reason"), "transactionId"),
                Arguments.of(createRequest("REF-100", "Customer", "T".repeat(129), "25.00", "Reason"), "transactionId"),
                Arguments.of(createRequest("REF-100", "Customer", "TX-100", "0", "Reason"), "amount"),
                Arguments.of(createRequest("REF-100", "Customer", "TX-100", "100000000000000000", "Reason"), "amount"),
                Arguments.of(createRequest("REF-100", "Customer", "TX-100", "25.999", "Reason"), "amount"),
                Arguments.of(createRequest("REF-100", "Customer", "TX-100", "25.00", " "), "reason"),
                Arguments.of(createRequest("REF-100", "Customer", "TX-100", "25.00", "R".repeat(2001)), "reason"));
    }

    private static String validCreateRequest() {
        return createRequest("Customer", "TX-100", "25.00", "Reason");
    }

    private static String createRequest(
            String customerName, String transactionId, String amount, String reason) {
        return createRequest("REF-100", customerName, transactionId, amount, reason);
    }

    private static String createRequest(
            String referenceNo, String customerName, String transactionId, String amount, String reason) {
        return "{\"referenceNo\":\"" + referenceNo + "\","
                + "\"customerName\":\"" + customerName + "\","
                + "\"transactionId\":\"" + transactionId + "\","
                + "\"amount\":" + amount + ","
                + "\"reason\":\"" + reason + "\"}";
    }

    private static Dispute dispute() {
        return new Dispute(
                "REF-100", "Customer", "TX-100", new BigDecimal("25.00"), "Reason");
    }

    private static UsernamePasswordAuthenticationToken customerPrincipal() {
        return UsernamePasswordAuthenticationToken.authenticated(
                "customer@example.test", null, List.of(new SimpleGrantedAuthority("ROLE_CUSTOMER")));
    }

    private static UsernamePasswordAuthenticationToken staffPrincipal() {
        return UsernamePasswordAuthenticationToken.authenticated(
                "analyst@example.test", null, List.of(new SimpleGrantedAuthority("ROLE_ANALYST")));
    }

    private static WorkflowActor analystActor() {
        return new WorkflowActor("analyst@example.test", java.util.Set.of("ROLE_ANALYST"));
    }
}
