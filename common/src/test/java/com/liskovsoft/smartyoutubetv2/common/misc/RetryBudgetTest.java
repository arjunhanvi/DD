package com.liskovsoft.smartyoutubetv2.common.misc;

import org.junit.Test;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class RetryBudgetTest {
    @Test
    public void aDeadStreamStopsAfterTheLimit() {
        RetryBudget budget = new RetryBudget();
        for (int i = 0; i < RetryBudget.MAX_ATTEMPTS; i++) {
            assertTrue(budget.tryAgain("a", 0));
        }
        assertFalse(budget.tryAgain("a", 0));
        assertFalse(budget.tryAgain("a", 500));
    }

    @Test
    public void realProgressRefillsIt() {
        RetryBudget budget = new RetryBudget();
        for (int i = 0; i < 50; i++) {
            assertTrue(budget.tryAgain("a", i * 20_000L)); // hiccups along a long video
        }
    }

    @Test
    public void anotherVideoOrAskingAgainStartsOver() {
        RetryBudget budget = new RetryBudget();
        while (budget.tryAgain("a", 0)) { }
        assertTrue(budget.tryAgain("b", 0));
        while (budget.tryAgain("b", 0)) { }
        budget.reset();
        assertTrue(budget.tryAgain("b", 0));
    }

    @Test
    public void aLoadThatNeverAnswersIsRetriedOnce() {
        RetryBudget budget = new RetryBudget();
        assertTrue(budget.tryAgainAfterTimeout("a", 0));
        assertFalse(budget.tryAgainAfterTimeout("a", 0));
        budget.reset();
        assertTrue(budget.tryAgainAfterTimeout("a", 0));
    }
}
