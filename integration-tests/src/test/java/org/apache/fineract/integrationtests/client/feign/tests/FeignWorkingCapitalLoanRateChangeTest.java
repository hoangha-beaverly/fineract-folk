/**
 * Licensed to the Apache Software Foundation (ASF) under one
 * or more contributor license agreements. See the NOTICE file
 * distributed with this work for additional information
 * regarding copyright ownership. The ASF licenses this file
 * to you under the Apache License, Version 2.0 (the
 * "License"); you may not use this file except in compliance
 * with the License. You may obtain a copy of the License at
 *
 * http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing,
 * software distributed under the License is distributed on an
 * "AS IS" BASIS, WITHOUT WARRANTIES OR CONDITIONS OF ANY
 * KIND, either express or implied. See the License for the
 * specific language governing permissions and limitations
 * under the License.
 */
package org.apache.fineract.integrationtests.client.feign.tests;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import org.apache.fineract.client.feign.util.CallFailedRuntimeException;
import org.apache.fineract.client.models.GetWorkingCapitalLoansLoanIdResponse;
import org.apache.fineract.client.models.WorkingCapitalLoanPeriodPaymentRateChangeData;
import org.apache.fineract.integrationtests.client.FeignIntegrationTest;
import org.apache.fineract.integrationtests.client.feign.helpers.FeignClientHelper;
import org.apache.fineract.integrationtests.client.feign.helpers.FeignWorkingCapitalLoanHelper;
import org.apache.fineract.integrationtests.client.feign.modules.WorkingCapitalLoanRequestBuilders;
import org.apache.fineract.integrationtests.common.Utils;
import org.apache.fineract.integrationtests.common.workingcapitalloanproduct.WorkingCapitalLoanProductHelper;
import org.apache.fineract.integrationtests.common.workingcapitalloanproduct.WorkingCapitalLoanProductTestBuilder;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

public class FeignWorkingCapitalLoanRateChangeTest extends FeignIntegrationTest {

    private FeignWorkingCapitalLoanHelper wcLoanHelper;
    private FeignClientHelper clientHelper;
    private WorkingCapitalLoanProductHelper productHelper;

    private Long clientId;

    private final List<Long> createdLoanIds = new ArrayList<>();
    private final List<Long> createdProductIds = new ArrayList<>();

    @BeforeAll
    void setupHelpers() {
        wcLoanHelper = new FeignWorkingCapitalLoanHelper(fineractClient());
        clientHelper = new FeignClientHelper(fineractClient());
        productHelper = new WorkingCapitalLoanProductHelper();
        clientId = clientHelper.createClient();
    }

    @AfterAll
    void cleanupEntities() {
        for (final Long loanId : createdLoanIds) {
            if (loanId == null) {
                continue;
            }
            try {
                wcLoanHelper.undoDisbursal(loanId, WorkingCapitalLoanRequestBuilders.undoDisbursal());
            } catch (final CallFailedRuntimeException ignored) {}
            try {
                wcLoanHelper.undoApproval(loanId, WorkingCapitalLoanRequestBuilders.emptyCommand());
            } catch (final CallFailedRuntimeException ignored) {}
            try {
                wcLoanHelper.delete(loanId);
            } catch (final CallFailedRuntimeException ignored) {}
        }
        createdLoanIds.clear();
        createdProductIds.clear();
    }

    @Test
    void testUpdateRateOnActiveLoan() {
        Long loanId = createAndDisburseLoan(BigDecimal.valueOf(5000), BigDecimal.valueOf(0.18));

        wcLoanHelper.updateRate(loanId, WorkingCapitalLoanRequestBuilders.updateRate(BigDecimal.valueOf(0.17)));

        GetWorkingCapitalLoansLoanIdResponse loan = wcLoanHelper.getLoanDetails(loanId);
        assertNotNull(loan);
        assertEquals(0, BigDecimal.valueOf(0.17).compareTo(loan.getPeriodPaymentRate()));
    }

    @Test
    void testRateChangeHistoryIsRecorded() {
        Long loanId = createAndDisburseLoan(BigDecimal.valueOf(5000), BigDecimal.valueOf(0.18));

        wcLoanHelper.updateRate(loanId, WorkingCapitalLoanRequestBuilders.updateRate(BigDecimal.valueOf(0.17)));

        List<WorkingCapitalLoanPeriodPaymentRateChangeData> history = wcLoanHelper.getRateChangeHistory(loanId);
        assertFalse(history.isEmpty(), "Rate change history should not be empty");

        WorkingCapitalLoanPeriodPaymentRateChangeData change = history.getFirst();
        assertEquals(0, BigDecimal.valueOf(0.18).compareTo(change.getPreviousRate()));
        assertEquals(0, BigDecimal.valueOf(0.17).compareTo(change.getNewRate()));
        assertFalse(change.getReversed());
    }

    @Test
    void testUndoRateChange() {
        Long loanId = createAndDisburseLoan(BigDecimal.valueOf(5000), BigDecimal.valueOf(0.18));

        wcLoanHelper.updateRate(loanId, WorkingCapitalLoanRequestBuilders.updateRate(BigDecimal.valueOf(0.17)));
        wcLoanHelper.undoRateChange(loanId);

        GetWorkingCapitalLoansLoanIdResponse loan = wcLoanHelper.getLoanDetails(loanId);
        assertEquals(0, BigDecimal.valueOf(0.18).compareTo(loan.getPeriodPaymentRate()));

        List<WorkingCapitalLoanPeriodPaymentRateChangeData> history = wcLoanHelper.getRateChangeHistory(loanId);
        assertFalse(history.isEmpty());
        assertTrue(history.getFirst().getReversed(), "Rate change should be reversed after undo");
    }

    @Test
    void testRateChangeNotAllowedOnNonActiveLoan() {
        Long productId = createProduct();
        String today = Utils.dateFormatter.format(Utils.getLocalDateOfTenant());
        Long loanId = submitAndTrack(clientId, productId, BigDecimal.valueOf(5000), BigDecimal.valueOf(0.18), today);

        CallFailedRuntimeException exception = wcLoanHelper.updateRateExpectingError(loanId,
                WorkingCapitalLoanRequestBuilders.updateRate(BigDecimal.valueOf(0.17)));
        assertTrue(exception.getStatus() >= 400,
                "Rate change on non-active loan should fail with 4xx status, got: " + exception.getStatus());
    }

    @Test
    void testMultipleRateChanges() {
        Long loanId = createAndDisburseLoan(BigDecimal.valueOf(5000), BigDecimal.valueOf(0.18));

        wcLoanHelper.updateRate(loanId, WorkingCapitalLoanRequestBuilders.updateRate(BigDecimal.valueOf(0.17)));
        wcLoanHelper.updateRate(loanId, WorkingCapitalLoanRequestBuilders.updateRate(BigDecimal.valueOf(0.15)));

        List<WorkingCapitalLoanPeriodPaymentRateChangeData> history = wcLoanHelper.getRateChangeHistory(loanId);
        assertEquals(2, history.size(), "Should have 2 rate change records");

        GetWorkingCapitalLoansLoanIdResponse loan = wcLoanHelper.getLoanDetails(loanId);
        assertEquals(0, BigDecimal.valueOf(0.15).compareTo(loan.getPeriodPaymentRate()));
    }

    @Test
    void testUndoNotAllowedWithMultipleActiveChanges() {
        Long loanId = createAndDisburseLoan(BigDecimal.valueOf(5000), BigDecimal.valueOf(0.18));

        wcLoanHelper.updateRate(loanId, WorkingCapitalLoanRequestBuilders.updateRate(BigDecimal.valueOf(0.17)));
        wcLoanHelper.updateRate(loanId, WorkingCapitalLoanRequestBuilders.updateRate(BigDecimal.valueOf(0.15)));

        CallFailedRuntimeException exception = wcLoanHelper.undoRateChangeExpectingError(loanId);
        assertTrue(exception.getStatus() >= 400,
                "Undo with multiple active changes should fail with 4xx status, got: " + exception.getStatus());

        GetWorkingCapitalLoansLoanIdResponse loan = wcLoanHelper.getLoanDetails(loanId);
        assertEquals(0, BigDecimal.valueOf(0.15).compareTo(loan.getPeriodPaymentRate()),
                "Rate should remain unchanged after failed undo");
    }

    private Long createAndDisburseLoan(BigDecimal principal, BigDecimal rate) {
        Long productId = createProduct();
        String today = Utils.dateFormatter.format(Utils.getLocalDateOfTenant());
        Long loanId = submitAndTrack(clientId, productId, principal, rate, today);

        wcLoanHelper.approve(loanId, WorkingCapitalLoanRequestBuilders.approve(today, principal, today));
        wcLoanHelper.disburse(loanId, WorkingCapitalLoanRequestBuilders.disburse(today, principal));

        return loanId;
    }

    private Long submitAndTrack(Long clientIdParam, Long productId, BigDecimal principal, BigDecimal rate, String date) {
        Long loanId = wcLoanHelper.submitApplication(
                WorkingCapitalLoanRequestBuilders.submitApplication(clientIdParam, productId, principal, rate, date, date));
        createdLoanIds.add(loanId);
        return loanId;
    }

    private Long createProduct() {
        String uniqueName = "WCL Rate " + Utils.uniqueRandomStringGenerator("", 8);
        String uniqueShortName = Utils.uniqueRandomStringGenerator("", 4);
        Long productId = productHelper
                .createWorkingCapitalLoanProduct(
                        new WorkingCapitalLoanProductTestBuilder().withName(uniqueName).withShortName(uniqueShortName).build())
                .getResourceId();
        createdProductIds.add(productId);
        return productId;
    }
}
