package com.example.moneynottam;

import org.junit.runner.RunWith;
import org.junit.runners.Suite;

/**
 * Master Test Suite for MoneyNootam application.
 * Runs all unit tests in a single execution for college software testing demo.
 */
@RunWith(Suite.class)
@Suite.SuiteClasses({
        CurrencyUtilsTest.class,
        DateUtilsTest.class,
        TransactionModelTest.class,
        AutoPayRuleModelTest.class,
        CategorySpendingModelTest.class,
        ChatMessageModelTest.class,
        FinanceBotEngineQueryTest.class
})
public class AllTestsSuite {
    // This class remains empty; it only serves as the test runner holder
}
